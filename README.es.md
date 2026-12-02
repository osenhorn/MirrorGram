<p align="right"><a href="README.md">English</a> · Español</p>

<div align="center">

<img src="Logo.png" width="120" alt="Icono de MirrorGram">

# MirrorGram

Guarda tus archivos en un canal privado de Telegram de tu propia cuenta.

[![Windows](https://img.shields.io/badge/Windows-10%2B-0078D4?style=for-the-badge&logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0id2hpdGUiPjxwYXRoIGQ9Ik0wIDMuNDQ5IDkuNzUgMi4xdjkuNDUxSDB6bTEwLjk0OS0xLjUwMUwyNCAwdjExLjRIMTAuOTQ5ek0wIDEyLjZoOS43NXY5LjQ1MUwwIDIwLjY5OXptMTAuOTQ5IDBIMjRWMjRsLTEzLjA1MS0xLjgwMXoiLz48L3N2Zz4%3D)](#requisitos)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Release](https://img.shields.io/github/v/release/osenhorn/MirrorGram?style=for-the-badge&logo=github&logoColor=white&color=1F883D)](https://github.com/osenhorn/MirrorGram/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/osenhorn/MirrorGram/total?style=for-the-badge&logo=github&logoColor=white&color=D97706)](https://github.com/osenhorn/MirrorGram/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)
<br><br>
<a href="https://www.buymeacoffee.com/DrDisagree"><img src="https://raw.githubusercontent.com/Mahmud0808/ColorBlendr/master/.github/resources/bmc-button.png" width="30%" alt="Buy me a coffee" /></a>
</div>

---

## Contenido

- [Acerca de](#acerca-de) · [Características](#características) · [Capturas](#capturas)
- **Instalación**: [Windows](#windows) · [Instalación paralela](#instalación-paralela)
- [Requisitos](#requisitos) · [Primeros pasos](#primeros-pasos) · [Empaquetado](#empaquetado)
- [Incorporar archivos existentes](#incorporar-archivos-existentes) · [Buenas prácticas](#buenas-prácticas)
- [Arquitectura](#arquitectura) · [Modelo de seguridad](#modelo-de-seguridad) · [Cargador sin interfaz](#cargador-sin-interfaz) · [Pruebas](#pruebas)
- [Contribuir](#contribuir) · [Licencia](#licencia)

---

## Acerca de

**MirrorGram** es un fork del proyecto original [TeleDrive](https://github.com/Mahmud0808/TeleDrive) de Mahmud0808. Guarda tus archivos en un canal privado de Telegram de tu propia cuenta. No hay servidor de MirrorGram ni cuenta que crear con nosotros. La app mantiene un índice local para que la navegación y la búsqueda sean rápidas y funcionen sin conexión.

MirrorGram es una aplicación de escritorio para Windows escrita con Kotlin Multiplatform y Compose Multiplatform. Una única base de código compartida provee el motor de almacenamiento, cifrado, transferencias y toda la interfaz; el módulo de escritorio añade la ventana, la integración con el shell de Windows y el empaquetado.

## Características

- **Sin límite de tamaño de archivo**: un vídeo de 20 GB es un solo archivo en la app, sea cual sea el límite de mensaje de Telegram
- **Cifrado**: opcional AES-256-GCM para cuerpos, nombres, pies de foto y árbol de carpetas
- **Gestión de archivos**: carpetas, favoritos, elementos ocultos y archivados, papelera y acciones en lote
- **Streaming**: vídeo y audio se reproducen directo desde Telegram con búsqueda, archivos cifrados incluidos
- **Previsualizaciones**: imágenes, PDFs, texto y contenido de ZIP se abren en línea
- **Múltiples unidades**: canales separados para personal, trabajo o fotos en una cuenta
- **Deduplicación**: bytes idénticos nunca se suben dos veces
- **Transferencias**: cola paralela con pausa y reanudación
- **Unidad virtual**: monta tus archivos de MirrorGram como una letra de unidad de Windows
- **Modos de sincronización**: elige "Sincronización completa" (bidireccional) o "Solo backup" (solo subida)
- **Recuperación**: reinstala, accede, introduce tu frase de paso y la unidad vuelve completa

## Capturas

<div align="center">
<img src=".github/screenshots/1.png" width="24%" alt="Inicio"> <img src=".github/screenshots/2.png" width="24%" alt="Archivos"> <img src=".github/screenshots/3.png" width="24%" alt="Galería"> <img src=".github/screenshots/4.png" width="24%" alt="Ajustes">
</div>

## Instalación

### Windows

Descarga `MirrorGram <versión>.msi` desde la [página de releases](https://github.com/osenhorn/MirrorGram/releases) y ejecútala. Se instala por usuario sin pedir administrador, añade accesos directos al menú Inicio y al escritorio, y se desinstala desde Configuración de Windows. La versión forma parte del nombre del producto y del acceso directo, por ejemplo `MirrorGram 1.0.1`.

### Instalación paralela

Cada versión tiene su propia identidad de producto Windows: el nombre del instalador y el `UpgradeCode` de WiX se derivan de `appVersion` en [`gradle/libs.versions.toml`](gradle/libs.versions.toml). Esto significa que una nueva versión se instala **junto a** la anterior en lugar de actualizar y eliminar la anterior. Ambas versiones pueden estar instaladas a la vez, y cada una tiene su propio grupo en el menú Inicio y acceso directo en el escritorio. Ejecutar una versión no bloquea la otra: el bloqueo de instancia única se limita al directorio de datos de esa versión.

Cada versión también obtiene su propio directorio de datos:

```text
%APPDATA%\MirrorGram\<versión>\
├── files\          # Bases de datos Room, preferencias DataStore, claves envueltas, estado TDLib
└── cache\          # Miniaturas, descargas parciales y logs
```

Una versión nueva empieza con un índice local vacío: accede con tus propias credenciales API y los archivos de tu canal de Telegram se descubren de nuevo en la primera sincronización. La versión anterior sigue usando `%APPDATA%\MirrorGram<versión anterior>\` con su sesión, claves y caché existentes, así que sigue funcionando. La carpeta de unidad virtual por defecto también tiene versión (`%APPDATA%\MirrorGram\<versión>\Drive`); una carpeta que elijas tú en la app se queda exactamente donde la pusiste. Tus archivos en Telegram nunca se duplican ni se mueven al actualizar.

Instalar la **misma** versión otra vez reinstala esa versión en su lugar y mantiene su directorio intacto. Desinstalar una versión desde Configuración de Windows no toca los datos de otra versión.

## Requisitos

- Windows 10 de 64 bits o superior
- Una cuenta de Telegram
- Tus propias credenciales API de Telegram, gratis en [my.telegram.org](https://my.telegram.org) bajo *API development tools*

Para obtener credenciales: accede a [my.telegram.org](https://my.telegram.org), abre *API development tools* y rellena un nombre de app y nombre corto. Cualquier cosa sensata sirve, y la plataforma y descripción no importan. La página muestra entonces un **api_id** y un **api_hash**, que es lo que MirrorGram pide al primer arranque.

Introduces el API ID y hash en tiempo de ejecución y se guardan cifrados en el dispositivo. Nunca se incluyen en la app, se escriben en logs, ni se envían a ningún sitio excepto Telegram. Al ser tuyas en lugar de compartidas, tu uso nunca se mezcla con el de nadie más, y un límite de tasa en otro usuario no te afecta.

## Primeros pasos

En Windows:

```bash
./gradlew :desktop:run
```

Luego en la app:

1. Introduce tu API ID y hash.
2. Accede, ya sea por número de teléfono y código de acceso, o eligiendo **Acceder por código QR**. Si Telegram está instalado en la misma máquina, el paso QR ofrece un botón **Confirmar en Telegram**, así que no hace falta escanear nada.
3. Elige las carpetas a respaldar.
4. Opcionalmente activa **Cifrar subidas** y pon una frase de paso de recuperación.

La build usa el nativo Windows de TDLight y empaqueta libVLC del archivo win64, así que no hace falta toolchain nativo ni instalación aparte de VLC. La app puede caer a un VLC instalado en *Program Files*, y por último a tu navegador/reproductor por defecto para previsualizaciones.

### Empaquetado

jpackage hace el empaquetado, y el runtime de Android Studio no lo trae. Apunta la build a un JDK completo con la propiedad `desktopJavaHome` en tu `%USERPROFILE%\.gradle\gradle.properties` global, luego:

```bash
./gradlew :desktop:packageMsi           # Instalador MSI Windows
./gradlew :desktop:createDistributable  # Carpeta de app portable
```

Ambas tareas empaquetan un runtime JVM con jlink, el nativo TDLight y libVLC. El MSI obtiene nombre de producto versionado, grupo de menú Inicio y `UpgradeCode` como se describe arriba. Las tareas de compilación requieren Windows; no hay objetivos macOS ni Linux.

## Incorporar archivos existentes

¿Ya tienes archivos en un canal, un grupo o Mensajes guardados? Reenviálos a la unidad que creó MirrorGram y aparecen en la app tras la siguiente sincronización. El reenvío ocurre en los servidores de Telegram, así que nada se descarga ni sube de nuevo, y archivos de cualquier tamaño cruzan en segundos.

Selecciona los mensajes en la app de Telegram, reenvíalos a tu canal MirrorGram, luego actualiza en MirrorGram.

Qué esperar de archivos reenviados:

- Solo se captan mensajes enviados **como documentos**. Una foto o vídeo enviado normalmente fue comprimido por Telegram en un mensaje multimedia, y esos se ignoran. Reenvía la versión original del archivo.
- **Los pies de foto se reemplazan.** MirrorGram guarda el nombre, la carpeta y las banderas en el pie de foto, así que el primer renombrado, movimiento o papelera sobrescribe el texto que llevaba el mensaje.
- **No se registra checksum**, porque el archivo nunca se lee localmente. La detección de duplicados no puede emparejar archivos reenviados, así que subir el mismo archivo luego crea una segunda copia.
- Los archivos llegan a la raíz de la unidad y quedan sin cifrar, porque así se guardaron. Muévelos a carpetas en la app después.

## Arquitectura

Kotlin Multiplatform con Clean Architecture y MVVM. La regla de dependencia es `presentation -> domain <- data`, con `core` compartido por ambos lados. Ningún tipo de TDLib sale de `core/telegram`.

```text
shared/               # KMP: motor de almacenamiento, crypto, sincronización, transferencias
├── commonMain/           # core, data, domain
├── jvmCommonMain/        # implementación JVM compartida
└── desktopMain/          # cliente tdlight, pegamento DPAPI, schedulers de escritorio
ui/                   # KMP: todas las pantallas, tema y recursos de strings
├── commonMain/           # recursos compose
├── jvmCommonMain/        # capa de presentación completa
└── desktopMain/          # tema de escritorio y costuras de plataforma
desktop/              # Shell Windows: ventana, empaquetado, puente streaming
```

Stack: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3 Expressive, Koin, Room KMP, DataStore, Paging 3, Coil, TDLib y tdlight.

## Modelo de seguridad

| Capa | Qué se protege |
| --- | --- |
| En el dispositivo | Bases de datos Room y TDLib selladas con una clave aleatoria envuelta por DPAPI de Windows. Miniaturas y cachés cifrados AES-GCM por defecto. |
| En Telegram | Con el cifrado activado, el canal solo contiene bytes sellados, nombres de archivo aleatorios, pies de foto cifrados y árbol de carpetas cifrado. |
| Custodia de claves | Las claves de contenido son aleatorias, envueltas por la clave maestra protegida por DPAPI, y nunca salen del dispositivo sin envolver. |
| Recuperación | La clave de contenido se respalda en tu canal, sellada con tu frase de paso (PBKDF2, 310k iteraciones). Restaurarla en otra máquina Windows desbloquea todo. |

Alguien que lea el canal sin tu clave solo ve el recuento de archivos, tamaños y marcas de tiempo. La frase de paso no tiene ruta de reseteo, que es el objetivo, así que pon una pista al crearla y mantén la frase fuera de la pista.

## Buenas prácticas

- Un archivo que supera el límite por archivo de Telegram se guarda como varios mensajes, así que abrirlo en la app de Telegram muestra las partes en lugar del archivo completo. Solo MirrorGram lo vuelve a unir.
- El streaming autentica los frames que reproduce, no el archivo completo. Descargar verifica todo, úsalo cuando la integridad importe más que empezar rápido.
- Telegram no puede renombrar un documento dentro de un mensaje enviado, así que un renombrado actualiza el manifiesto del pie de foto, que es lo que lee una reconstrucción.
- TDLib no puede reanudar una subida simple, así que pausar una que quepa en un mensaje la reinicia. Una subida partida reanuda en la última parte completada, y las descargas siempre reanudan.
- Como las versiones se instalan en paralelo, volver a acceder tras actualizar es normal: credenciales y estado local son por versión, mientras tus archivos siguen en Telegram.

## Cargador sin interfaz

En servidores sin supervisión, `MirrorGram.exe` puede ejecutarse sin ventana como servicio de Windows. Vigila una carpeta de entrada, usa el mismo motor de backup que la interfaz y sube los archivos a Telegram en segundo plano, sobreviviendo a cierres de sesión y reinicios. Consulta [docs/HEADLESS.md](docs/HEADLESS.md) y los scripts en `scripts/headless/`.

## Pruebas

```bash
./gradlew :desktop:test :shared:desktopTest :ui:desktopTest
```

Cubren el grafo DI, crypto, backup de claves, construcción de consultas, decisiones de backup y costuras de plataforma. Ejecútalas en Windows.

## Contribuir

Issues y pull requests son bienvenidos. Mantén la regla de dependencia intacta, sigue el estilo del código circundante, y añade pruebas para cambios en los paquetes domain o crypto de `shared/`.

## Licencia

[Apache License 2.0](LICENSE).

TDLib es BSL-1.0 y se usa aquí a través del wrapper Java tdlight.

---

<div align="center">
<sub>MirrorGram es un proyecto independiente, no afiliado ni respaldado por Telegram.</sub>
</div>