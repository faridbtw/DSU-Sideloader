<p align="center">
  <img src="docs/assets/stock-icon-rounded.svg" alt="Original blue DSU Sideloader icon" width="112" height="112">
</p>

<h1 align="center">DSU Sideloader</h1>

<p align="center">
  Install and boot compatible Generic System Images with Android Dynamic System Updates.
</p>

<p align="center">
  <a href="https://github.com/faridbtw/DSU-Sideloader/releases/latest/download/Dsu-Sideloader.apk"><img src="docs/assets/download.svg" alt="Download Dsu-Sideloader.apk" width="200" height="48"></a>
</p>

<p align="center">
  Android 10+ &nbsp;·&nbsp;
  <a href="https://github.com/faridbtw/DSU-Sideloader/releases">Release notes</a> &nbsp;·&nbsp;
  <a href="#get-started">Get started</a> &nbsp;·&nbsp;
  <a href="https://github.com/faridbtw/DSU-Sideloader/issues">Issues</a>
</p>

## Features

| Browse and install | Appearance and diagnostics |
| --- | --- |
| **Image library**<br>Choose a folder to browse detected images, or use **Browse file** to pick one directly. | **Material and Miuix**<br>Switch interfaces and set light, dark, or AMOLED mode, with optional Monet colors. |
| **Installation controls**<br>Choose an operation mode, adjust userdata size, and follow installation progress. | **Diagnostics**<br>Check SELinux status and open **Settings → App logs** to view or export session logs. |

## Get started

1. Install the APK and grant access to your image folder.
2. Select an image from the library or tap **Browse file**. The app supports `.img`, `.gz`, and `.xz` files. Android 11 and newer also support DSU `.zip` packages.
3. Set a custom userdata size in **Installation options** if needed, then tap **Install** and confirm.
4. When installation finishes, boot the image from the app or Android’s DSU notification.

A compatible GSI, dynamic partitions, and usually an unlocked bootloader are required. Device and image compatibility determine whether installation and boot succeed. A normal reboot returns to the original system unless sticky mode is enabled.

<details>
<summary><strong>Updating from another version</strong></summary>

The public APK is a size-optimized release. It uses the same signing certificate as this fork’s earlier APKs so you can update in place. The original upstream app uses a different key. Back up anything you need before replacing it. The upstream in-app updater is disabled in this fork. Download updates from this repository’s [Releases](https://github.com/faridbtw/DSU-Sideloader/releases).

</details>

<details>
<summary><strong>Operation modes</strong></summary>

**Automatic** selects the best available mode. You can also choose a mode under **Settings → Operation mode**. Applying a choice restarts the app to reconnect its service. Unavailable modes fall back to ADB. The active mode appears below the selector. Changes are locked during installation.

| Mode | Available behavior |
| --- | --- |
| **ADB** | Prepares the image and supplies the command for Android’s DSU installer. |
| **Shizuku** | Starts the system installer without a separate PC command. |
| **Root** | Adds DSU controls and access to the optional experimental built-in installer. |
| **System / Root + System** | Uses the upstream privileged integration for additional features. |

The built-in installer is off by default. The SELinux check runs `getenforce` in a verified root shell and only reads the current status.

See the [upstream guide](docs/UPSTREAM.md#operation-modes) for device requirements and limitations.

</details>

## Boot diagnostics

If a GSI fails to boot, return to your original Android system and open **Settings → App logs → Collect boot logs**. The summary shows which OS is running, the DSU slot state, and possible failures with their log sources. Tap **View logs** to read the report or **Save logs** to export it. Some ports write their own boot logs under `/metadata/gsi`. These files can survive several attempts, so check the filename and timestamp. The report includes available reboot reasons and the last reboot requested from DSU Sideloader. With root access, it also checks pstore, `/proc/last_kmsg`, Android’s DropBox archive, and retained logcat. A reboot before Android starts may leave only boot metadata. [Android boot logging](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/BootReceiver.java) · [Linux pstore](https://docs.kernel.org/admin-guide/ramoops.html)

## Credits

Maintained by [faridbtw](https://github.com/faridbtw), based on [VegaBobo/DSU-Sideloader](https://github.com/VegaBobo/DSU-Sideloader). Original blue icon and upstream design by [WSTxda](https://github.com/WSTxda).

The appearance controls reference [KowSU Pro](https://github.com/KOWX712/KernelSU), independently implemented using [Miuix](https://github.com/miuix-kotlin-multiplatform/miuix) (Apache 2.0) and [MaterialKolor](https://github.com/jordond/MaterialKolor) (MIT). Thanks to the upstream contributors and translators.

<p align="center">
  <a href="LICENSE">Apache License 2.0</a> &nbsp;·&nbsp;
  <a href="docs/DEVELOPMENT.md">Developer guide</a> &nbsp;·&nbsp;
  <a href="docs/UPSTREAM.md">Upstream documentation</a>
</p>
