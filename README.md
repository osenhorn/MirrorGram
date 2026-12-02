<p align="right">English · <a href="README.es.md">Español</a></p>

<div align="center">

<img src="Logo.png" width="120" alt="MirrorGram icon">

# MirrorGram

Back up and browse your files using a private Telegram channel as storage.

[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/osenhorn/MirrorGram?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/osenhorn/MirrorGram/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/osenhorn/MirrorGram/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/osenhorn/MirrorGram/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## Contents

- [About](#about) · [Features](#features) · [Screenshots](#screenshots)
- **Install**: [Windows](#windows) · [Installing side by side](#installing-side-by-side)
- [Requirements](#requirements) · [Getting started](#getting-started) · [Packaging the app]
- [Bringing existing files in](#bringing-existing-files-in) · [Good to know](#good-to-know)
- [Architecture](#architecture) · [Security model](#security-model) · [Headless uploader](#headless-uploader) · [Testing](#testing)
- [Contributing](#contributing) · [License](#license)

---

## About

**MirrorGram** is a fork of the original [TeleDrive](https://github.com/Mahmud0808/TeleDrive) project by Mahmud0808. It stores your files in a private Telegram channel on your own account. There is no MirrorGram server and no account to create with us. The app keeps a local index so browsing and search stay fast and work offline.

MirrorGram is a Windows desktop app written with Kotlin Multiplatform and Compose Multiplatform. A single shared codebase provides the storage engine, encryption, transfers and the entire UI; the desktop module adds the window, Windows shell integration and packaging.

## Features

- **No file size limit**: a 20 GB video is one file in the app, whatever Telegram caps a message at
- **Encryption**: optional AES-256-GCM for file bodies, names, captions and the folder tree
- **File management**: folders, favorites, hidden and archived items, trash and bulk actions
- **Streaming**: video and audio play straight from Telegram with seeking, encrypted files included
- **Previews**: images, PDFs, text and ZIP contents open inline
- **Multiple drives**: separate channels for personal, work or photos on one account
- **Deduplication**: identical bytes are never uploaded twice
- **Transfers**: parallel queue with pause and resume
- **Virtual drive**: mount your MirrorGram files as a Windows drive letter
- **Sync modes**: choose "Full sync" (bidirectional) or "Backup only" (upload only)
- **Recovery**: reinstall, sign in, enter your passphrase, and the whole drive is back

## Screenshots

<div align="center">
<img src=".github/screenshots/1.png" width="24%" alt="Home"> <img src=".github/screenshots/2.png" width="24%" alt="Files"> <img src=".github/screenshots/3.png" width="24%" alt="Gallery"> <img src=".github/screenshots/4.png" width="24%" alt="Settings">
</div>

## Install

### Windows

Download `MirrorGram <version>.msi` from the [releases page](https://github.com/osenhorn/MirrorGram/releases) and run it. It installs per user with no admin prompt, adds Start menu and desktop shortcuts, and uninstalls from Windows Settings. The version is part of the product and shortcut name, for example `MirrorGram 1.0.1`.

### Installing side by side

Every release has its own Windows product identity: the installer name and the WiX `UpgradeCode` are derived from `appVersion` in [`gradle/libs.versions.toml`](gradle/libs.versions.toml). This means a new version installs **alongside** the previous one instead of upgrading and removing it. Both versions can be installed at once, and each has its own Start menu and desktop shortcut. Launching one version does not block the other: the single-instance lock is scoped to that version's data directory.

Each version also gets its own data directory:

```text
%APPDATA%\MirrorGram\<version>\
├── files\          # Room databases, DataStore preferences, wrapped keys, TDLib state
└── cache\          # Thumbnails, partial downloads and logs
```

A fresh version therefore starts with an empty local index: sign in with your own API credentials, and the files in your Telegram channel are discovered again on the first sync. The older version keeps using `%APPDATA%\MirrorGram\<old version>\` with its existing session, keys and cache, so it keeps working. The default virtual-drive folder is also versioned (`%APPDATA%\MirrorGram\<version>\Drive`); a folder you picked yourself in the app is left exactly where you put it. Your files in Telegram are never duplicated or moved by an upgrade.

Installing the **same** version again re-installs that version in place and keeps its own directory intact. Uninstalling one version from Windows Settings does not touch another version's data.

## Requirements

- 64-bit Windows 10 or newer
- A Telegram account
- Your own Telegram API credentials, free from [my.telegram.org](https://my.telegram.org) under *API development tools*

To get credentials: sign in at [my.telegram.org](https://my.telegram.org), open *API development tools*, and fill in an app name and short name. Anything sensible works, and the platform and description do not matter. The page then shows an **api_id** and an **api_hash**, which is what MirrorGram asks for on first launch.

You enter the API ID and hash at runtime and they are stored encrypted on device. They are never bundled into the app, written to logs, or sent anywhere except Telegram. Because they are yours rather than shared, your usage is never pooled with anyone else's, and a rate limit on someone else cannot affect you.

## Getting started

On Windows:

```bash
./gradlew :desktop:run
```

Then in the app:

1. Enter your API ID and hash.
2. Sign in, either by phone number and login code, or by choosing **Sign in by QR code**. If Telegram is installed on the same machine, the QR step offers a **Confirm in Telegram** button instead, so nothing needs scanning.
3. Choose the folders to back up.
4. Optionally enable **Encrypt uploads** and set a recovery passphrase.

The build uses the Windows TDLight native and bundles the Windows libVLC from the win64 archive, so no native toolchain or separate VLC installation is needed. The app can still fall back to a VLC installed under *Program Files*, and finally to your browser/default player for previews.

### Packaging the app

jpackage does the packaging, and the Android Studio runtime does not ship it. Point the build at a full JDK with a `desktopJavaHome` property in your global `%USERPROFILE%\.gradle\gradle.properties`, then:

```bash
./gradlew :desktop:packageMsi           # Windows MSI installer
./gradlew :desktop:createDistributable  # Portable app folder
```

Both tasks bundle a jlink'ed JVM runtime, the TDLight native and libVLC. The MSI gets a versioned product name, Start menu group and `UpgradeCode` as described above. Compile tasks require Windows; no macOS or Linux targets exist.

## Bringing existing files in

Already have files sitting in a channel, a group, or Saved Messages? Forward them into the drive MirrorGram created and they appear in the app after the next sync. Forwarding happens on Telegram's servers, so nothing is downloaded or uploaded again, and files of any size come across in seconds.

Select the messages in the Telegram app, forward them to your MirrorGram channel, then refresh in MirrorGram.

What to expect for forwarded files:

- Only messages sent **as documents** are picked up. A photo or video sent the normal way was compressed by Telegram into a media message, and those are skipped. Forward the original file version instead.
- **Captions are replaced.** MirrorGram stores each file's name, folder and flags in the caption, so the first rename, move or trash overwrites whatever text the message carried.
- **No checksum is recorded**, since the file is never read locally. Duplicate detection cannot match forwarded files, so uploading the same file later creates a second copy.
- Files land at the drive root and stay unencrypted, because they were already stored that way. Move them into folders in the app afterwards.

## Architecture

Kotlin Multiplatform with Clean Architecture and MVVM. The dependency rule is `presentation -> domain <- data`, with `core` shared by both sides. No TDLib type leaves `core/telegram`.

```text
shared/               # KMP: storage engine, crypto, sync, transfers
├── commonMain/           # core, data, domain
├── jvmCommonMain/        # shared JVM implementation
└── desktopMain/          # tdlight client, DPAPI-side glue, desktop schedulers
ui/                   # KMP: every screen, theme and string resource
├── commonMain/           # compose resources
├── jvmCommonMain/        # the entire presentation layer
└── desktopMain/          # desktop theme and platform seams
desktop/              # Windows shell: window, packaging, streaming bridge
```

Stack: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3 Expressive, Koin, Room KMP, DataStore, Paging 3, Coil, TDLib and tdlight.

## Security model

| Layer | What is protected |
| --- | --- |
| On device | Room and TDLib databases sealed with a random key wrapped by Windows DPAPI. Thumbnails and caches AES-GCM encrypted by default. |
| In Telegram | With encryption on, the channel holds only sealed bytes, random file names, encrypted captions and an encrypted folder tree. |
| Key custody | Content keys are random, wrapped by the DPAPI-protected master key, and never leave the device unwrapped. |
| Recovery | The content key is backed up to your channel, sealed with your passphrase (PBKDF2, 310k iterations). Restoring it on another Windows machine unlocks everything. |

Someone who reads the channel without your key learns only the file count, sizes and timestamps. The passphrase has no reset path, which is the point, so set a hint when you create it and keep the passphrase out of the hint.

## Good to know

- A file past Telegram's per-file cap is stored as several messages, so opening it in the Telegram app shows the parts rather than the whole file. Only MirrorGram puts it back together.
- Streaming authenticates the frames it plays, not the whole file. Downloading verifies everything, so use it when integrity matters more than starting fast.
- Telegram cannot rename a document inside a sent message, so a rename updates the caption manifest, which is what a rebuild reads.
- TDLib cannot resume a single upload, so pausing one that fits in one message restarts it. A split upload resumes at the last completed part, and downloads always resume.
- Because versions install side by side, signing in again after upgrading is expected: credentials and local state are per-version, while your files stay in Telegram.

## Headless uploader

For unattended servers, `MirrorGram.exe` can run without a window as a Windows Service. It watches a spool folder, calls the same backup engine as the UI and uploads to Telegram in the background, surviving logoff and reboot. See [docs/HEADLESS.md](docs/HEADLESS.md) and the scripts in `scripts/headless/`.

## Testing

```bash
./gradlew :desktop:test :shared:desktopTest :ui:desktopTest
```

These cover the DI graph, crypto, key backup, query building, backup decisions and the platform seams. Run them on Windows.

## Contributing

Issues and pull requests are welcome. Keep the dependency rule intact, match the surrounding code style, and add tests for changes in the domain or crypto packages of `shared/`.

## License

[Apache License 2.0](LICENSE).

TDLib is BSL-1.0 and is used here through the tdlight Java wrapper.

---

<div align="center">
<sub>MirrorGram is an independent project, not affiliated with or endorsed by Telegram.</sub>
</div>