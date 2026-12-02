<#
.SYNOPSIS
Signs in to Telegram as the service account and binds the spool folder to the drive.

.DESCRIPTION
Run from an elevated PowerShell prompt AFTER install-worker.ps1. The sign-in runs as the same
Windows account as the service, so DPAPI protects api_hash and the Telegram session under that
identity and the service can decrypt them after every logoff and reboot.

.EXAMPLE
.\provision-worker.ps1 -ExePath 'C:\Program Files\MirrorGram 1.0.1\MirrorGram.exe'
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$ExePath,

    [string]$ServiceAccount = 'MGUploaderSvc',

    [string]$DrivePath = 'C:\MirrorGramDrive',

    [string]$DataDir = 'C:\ProgramData\MirrorGram\worker',

    [string]$ChannelLabel = 'MirrorGram Backup'
)

$ErrorActionPreference = 'Stop'

if (-not (Test-Path -LiteralPath $ExePath)) {
    throw "MirrorGram executable not found: $ExePath"
}
if (-not (Test-Path -LiteralPath $DrivePath)) {
    throw "Spool junction not found: $DrivePath. Run install-worker.ps1 first."
}

$credential = Get-Credential -UserName ".\$ServiceAccount" `
    -Message "Password of the MirrorGram service account"

$arguments = @(
    '--provision',
    "--inbox `"$DrivePath`"",
    "--data-dir `"$DataDir`"",
    "--channel-label `"$ChannelLabel`""
)

Write-Host @'

The provisioner will ask for:
  - Telegram api_id and api_hash (from https://my.telegram.org)
  - phone number, then the login code sent by Telegram
  - the 2FA password, if your account has one

Nothing is logged. The credentials are encrypted with DPAPI under the service account.
'@

$p = Start-Process -FilePath $ExePath -ArgumentList $arguments `
    -Credential $credential -Wait -PassThru

if ($p.ExitCode -ne 0) {
    throw "Provisioning failed with exit code $($p.ExitCode)"
}

Write-Host @'

Provisioning complete. Restart the service so it picks up the new settings:
  Restart-Service MirrorGramWorker
'@
