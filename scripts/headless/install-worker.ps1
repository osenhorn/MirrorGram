<#
.SYNOPSIS
Installs the MirrorGram headless uploader as a Windows Service under a dedicated local account.

.DESCRIPTION
Run from an elevated PowerShell prompt on the backup server. Creates the spool, the persistent
junction the backup script writes to, the service account, and the auto-start service.

.EXAMPLE
.\install-worker.ps1 -ExePath 'C:\Program Files\MirrorGram 1.0.1\MirrorGram.exe'
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$ExePath,

    [string]$ServiceAccount = 'MGUploaderSvc',

    [string]$Inbox = 'C:\ProgramData\MirrorGram\Drive',

    [string]$DrivePath = 'C:\MirrorGramDrive',

    [string]$DataDir = 'C:\ProgramData\MirrorGram\worker',

    [string]$BackupUser = "$env:COMPUTERNAME\$env:USERNAME"
)

$ErrorActionPreference = 'Stop'

function Assert-Admin {
    $principal = New-Object Security.Principal.WindowsPrincipal(
        [Security.Principal.WindowsIdentity]::GetCurrent()
    )
    if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
        throw 'Run this script from an ELEVATED PowerShell prompt.'
    }
}

Assert-Admin

if (-not (Test-Path -LiteralPath $ExePath)) {
    throw "MirrorGram executable not found: $ExePath"
}

$password = Read-Host -AsSecureString "Password for local account '$ServiceAccount'"
$passwordBstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($password)
$plainPassword = [Runtime.InteropServices.Marshal]::PtrToStringUni($passwordBstr)

# --- Local service account ---------------------------------------------------
$existing = Get-LocalUser -Name $ServiceAccount -ErrorAction SilentlyContinue
if ($null -eq $existing) {
    New-LocalUser -Name $ServiceAccount -Password $password `
        -PasswordNeverExpires -AccountNeverExpires | Out-Null
    Write-Host "Created local account $ServiceAccount"
} else {
    Set-LocalUser -Name $ServiceAccount -Password $password | Out-Null
    Write-Host "Updated password of $ServiceAccount"
}

# Least privilege: only Users, never Administrators.
Add-LocalGroupMember -Group 'Users' -Member $ServiceAccount -ErrorAction SilentlyContinue | Out-Null

# --- Spool, data directory and persistent junction --------------------------
foreach ($path in @($Inbox, $DataDir)) {
    New-Item -ItemType Directory -Force -Path $path | Out-Null
}

if (-not (Test-Path -LiteralPath $DrivePath)) {
    & cmd.exe /c "mklink /J `"$DrivePath`" `"$Inbox`""
    if ($LASTEXITCODE -ne 0) { throw "Failed to create junction $DrivePath" }
} else {
    Write-Host "Junction already exists: $DrivePath"
}

icacls $Inbox /grant "${ServiceAccount}:(OI)(CI)M" | Out-Null
icacls $Inbox /grant "${BackupUser}:(OI)(CI)M" | Out-Null
icacls $DataDir /grant "${ServiceAccount}:(OI)(CI)F" | Out-Null
icacls $DataDir /inheritance:r | Out-Null

# --- Service ----------------------------------------------------------------
$serviceName = 'MirrorGramWorker'
$arguments = "--headless --inbox `"$DrivePath`" --data-dir `"$DataDir`" --watch"
$binPath = "`"$ExePath`" $arguments"

if (Get-Service -Name $serviceName -ErrorAction SilentlyContinue) {
    Stop-Service -Name $serviceName -Force -ErrorAction SilentlyContinue
    & sc.exe delete $serviceName | Out-Null
    Start-Sleep -Seconds 2
}

& sc.exe create $serviceName binPath= $binPath start= auto `
    obj= ".\$ServiceAccount" password= $plainPassword | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'sc create failed' }

# Services do not inherit machine environment; set it on the service itself.
New-ItemProperty -Path "HKLM:\SYSTEM\CurrentControlSet\Services\$serviceName" `
    -Name 'Environment' -PropertyType MultiString `
    -Value @("MIRRORGRAM_DATA_DIR=$DataDir") -Force | Out-Null

& sc.exe failure $serviceName reset= 86400 `
    actions= 'restart/10000/restart/60000/restart/60000' | Out-Null

& sc.exe start $serviceName | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Warning @'
Service did not start. Check:
  secpol.msc -> Local Policies -> User Rights Assignment -> Log on as a service
and add the account, then run: sc start MirrorGramWorker
'@
}

[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordBstr)
$plainPassword = $null

Write-Host @'

Installed. Verify with:
  sc query MirrorGramWorker
  schtasks /query /tn "MirrorGram Uploader" /v /fo list

Point the backup script at:
  C:\MirrorGramDrive
It must write to a .part file first and then rename it atomically.

Next step: run .\provision-worker.ps1 to sign in to Telegram under the service account.
'@
