# MirrorGram headless uploader (Windows service)

Use this when a separate backup script produces files and needs them uploaded to a Telegram
drive **after logoff** and **after a reboot**, with no interactive user logged in.

## Gerenciar pelo aplicativo (recomendado)

No Windows, abra **Configurações → Unattended service** e escolha:

- **Desktop app** — modo normal, sem serviço.
- **Background service (unattended)** — modo deste documento.

A tela mostra o status do serviço, o caminho que o script de backup deve usar e oferece os botões:

| Botão | Ação |
|---|---|
| Install service | Cria a conta local, pastas, junction, ACLs e o serviço; pede elevação via UAC |
| Sign in to Telegram as the service account | Cifra `api_hash` e sessão sob a conta de serviço |
| Start / Stop / Uninstall | Controla o serviço |
| Open scripts folder | Abre os scripts incluídos no MSI |

A senha da conta de serviço é usada apenas no momento da instalação/login e nunca é gravada nas
preferências. Os scripts `install-worker.ps1` e `provision-worker.ps1` continuam disponíveis como
método alternativo (administração remota sem interface) e **já vêm dentro do instalador**, em
`app/resources/scripts/headless/`.

## Why a service instead of a mapped drive

A Windows mapped drive (`net use`, `subst`) belongs to a logon session. It disappears on logoff,
does not reconnect without a logon, and is invisible to a service in Session 0. The MirrorGram
"virtual drive" is a folder, not a mounted volume, so the stable object is a **path**.

This design replaces the drive letter with a persistent junction and runs a real Windows Service:

```text
backup script → C:\MirrorGramDrive (junction, persists across logoff/reboot)
                      ↓
              C:\ProgramData\MirrorGram\Drive (spool)
                      ↓ FileSystemWatcher + 15 min safety poll
              MirrorGram.exe --headless --watch  (Windows Service, auto-start)
                      ↓ BackupRepositoryImpl.startBackup()
              Telegram (same manifest, split and retry as the desktop app)
```

The uploader calls the **existing backup engine**. It does not use the Bot API, so large files are
split correctly, captions/manifests stay compatible and the local index is updated.

## Requirements

- Windows 10/11, 64-bit, an account in the local **Administrators** group.
- The MirrorGram MSI installed (the `MirrorGram.exe` from the install directory).
- Telegram `api_id` / `api_hash` from [my.telegram.org](https://my.telegram.org).

## Install

From an **elevated** PowerShell prompt:

```powershell
cd C:\Nelson\Programacao\TeleDrive\scripts\headless

.\install-worker.ps1 `
  -ExePath 'C:\Program Files\MirrorGram 1.0.1\MirrorGram.exe'
```

The script:

1. Creates a least-privilege local account `MGUploaderSvc` (never SYSTEM, never Administrators).
2. Creates `C:\ProgramData\MirrorGram\Drive` (spool) and `C:\ProgramData\MirrorGram\worker`
   (isolated DB/preferences/session for the service).
3. Creates the persistent junction `C:\MirrorGramDrive` → spool with `mklink /J`.
4. Grants only the service account and your backup user write access.
5. Registers `MirrorGramWorker` as an auto-start service with restart-on-failure.
6. Sets `MIRRORGRAM_DATA_DIR` on the service so its data never depends on a user profile path.

If the service does not start, open `secpol.msc → Local Policies → User Rights Assignment →
Log on as a service` and add `MGUploaderSvc`, then `sc start MirrorGramWorker`.

## Provision the Telegram session (once)

```powershell
.\provision-worker.ps1 `
  -ExePath 'C:\Program Files\MirrorGram 1.0.1\MirrorGram.exe'
```

It runs `--provision` **as the service account**, asks for `api_id`, `api_hash`, phone number,
login code and (if needed) the 2FA password, selects or creates a drive channel, and registers
`C:\MirrorGramDrive` as that drive's backup folder.

The credentials are encrypted with `DataProtectionScope.CurrentUser` **under the service
account**. A blob created by your interactive admin account cannot be reused here — that is why
provisioning must run as `MGUploaderSvc`. After provisioning:

```powershell
Restart-Service MirrorGramWorker
```

## Point the backup script at the spool

Change the destination from `Z:\...` to `C:\MirrorGramDrive` and write atomically:

```powershell
$inbox = 'C:\MirrorGramDrive'
$tmp   = Join-Path $inbox ('~incoming\' + [guid]::NewGuid().ToString('N') + '.part')
$final = Join-Path $inbox $relativePath

New-Item -ItemType Directory -Force -Path (Split-Path $tmp) | Out-Null
Copy-Item -LiteralPath $source -Destination $tmp -Force
Move-Item -LiteralPath $tmp -Destination $final -Force   # the watcher reacts to this rename
```

Files ending in `.part` and the `~incoming` folder are ignored by the watcher, so a partially
written file is never uploaded.

## Verify

```powershell
sc query MirrorGramWorker
Get-EventLog -LogName System -Source 'Service Control Manager' -Newest 20
```

Then:

1. Log off. Wait two minutes. Log back in and check that a file dropped in the spool reached
   Telegram.
2. Reboot. `sc query MirrorGramWorker` must show `RUNNING`.
3. `Stop-Process -Name MirrorGram -Force` — the service must come back within 10–60 seconds.

## Monitor from outside the server

On an unmonitored third-party server the upload itself is the heartbeat. Alert when:

- the spool keeps growing and no new files appear in the Telegram channel;
- the service stops or its account gets disabled;
- the Telegram session expires (the worker logs the authentication error).

Do not rely on auto-logon or on a mapped drive to keep the pipeline alive.

## CLI reference

```text
MirrorGram --headless --inbox <path> [--once] [--data-dir <path>]
            [--poll-minutes <n>] [--debounce-ms <n>]
            [--drain-timeout-min <n>] [--auth-timeout-s <n>]

MirrorGram --provision --inbox <path> [--data-dir <path>]
            [--api-id <id> --api-hash <hash>]
            [--phone <number> --code <code> [--password <2fa>]]
            [--channel-label <name>]
```

- `--headless` watches forever; `--once` scans, drains the queue and exits.
- `--data-dir` is for isolation. `MIRRORGRAM_DATA_DIR` works too.
- Omitted credentials and login codes are prompted on stdin (password input is masked).

## Optional: WinSW

`scripts/headless/MirrorGramWorker.xml` is a drop-in WinSW service definition with rotated logs
and configurable restart delays. Use it instead of `sc.exe` if you prefer an XML service spec.
