# btManage for Android

Shows the battery of your Bluetooth devices: in the application, in notifications and in a home screen widget. Earbuds get a level for each bud and the case. Kotlin, Jetpack Compose and Glance; the device list, the history and the parsing come from the Rust core.

Android 8.0 (API 26) or later, on phones, tablets and Android TV. On a TV the application is in the row of applications on the home screen and is driven with the remote: the arrows move a highlight from control to control, the centre button presses, Back goes back. The content keeps clear of the edges of the picture and does not grow wider than a readable column. Android TV has no home screen widgets, so the widget and its panel are absent there.

**Barely run on a device.** On the maintainer's phone the paired devices are listed, but AirPods have shown no levels so far, in 0.2.0 and in 0.3.0; the cause is not known. Version 0.4.0 reads the advertisements more carefully, no longer depends on the name of the pairing, and reports much more under Settings, About, Diagnostics: that text is what a report of a missing level needs. Everything added in 0.3.0 and 0.4.0 was written without a compiler and without a phone at hand. Expect rough edges; what is known to be open is in [TODO.md](TODO.md).

## Download latest build
AFTV Downloader download code: `4681560`

AFTV Downloader download link: http://aftv.news/4681560

Github download Link: https://github.com/fhnb16/btManage-android/releases/latest/download/btManage-android.apk


## What it does

- **Devices.** Every paired device, grouped into connected, nearby and the rest, with its level. Earbuds that are not paired with the phone but advertise nearby are listed too.
- **Strangers' earbuds stay out.** Earbuds broadcast their levels to anyone, and an advertisement does not say whose earbuds sent it. Only paired devices are listed unless "Show earbuds of others nearby" is on; a device can also be hidden from its page.
- **Removing a device** from Android's pairings, from its page. Android allows that only to system apps from Android 13 on, so it goes through Shizuku or root there.
- **Sending a file** over Bluetooth, through Android's own Bluetooth sharing.
- **Sharing with other btManage** on the same Wi-Fi network, the Windows and Linux applications included (the Share tab): the devices find each other on their own and pair once by a six-digit code; then files and text go both ways, and received files can be opened or passed on. Items come only from paired devices, only while taking is on, and also with the application closed. Nothing is encrypted yet.
- **The share menu**: btManage shows in Android's share menu; files and text go to a paired btManage on the network, a device heard but not paired is paired there by its code, and "A browser" offers the files on the page below.
- **A page for browsers** (Share, Browser): an iPhone, a Mac or any computer without btManage opens `http://<phone>:8080/<key>` and takes the files offered on the phone, or sends files and text to it. The key in the address keeps out devices that only guess the port; the page is plain HTTP and runs while it is switched on.
- **On a device page**: send it a file or text over Bluetooth; find it by its signal, with a rough distance and whether it grows closer; make Fast Pair earbuds play a sound.
- **Detailed log** (Settings, About): everything the application hears and does, in a file that goes out through the share menu with the diagnostics.
- **Developer mode**: a console for raw commands to a device over GATT, RFCOMM (serial ports, AT commands), the hands-free link and the AirPods protocol, with templates, and a list of the GATT services and characteristics of a device.
- **Adding a device.** "Add a device" under the list searches for devices nearby that are ready to pair and asks Android to pair with the one you tap. Android shows its own dialog for the code or the confirmation.
- **Noise control** for AirPods that have it: off, noise cancellation, transparency, adaptive, and conversation awareness, on the device page. It goes over Apple's own accessory protocol (AAP), which also brings levels in steps of 1 %. Android has no public way to open that channel, and on most phones a fault in Android's Bluetooth stack keeps it from working; it is fixed in Android 17, on Pixel phones from Android 16 QPR3 and on recent OnePlus, OPPO and realme phones. Where it fails, the page says so and what would help. Shizuku does not. Over the same channel the AirPods give their model number and firmware.
- **Device page.** Connect or disconnect, send sound and calls to a connected audio device (Android refuses ordinary apps that; through Shizuku or root it works), batteries, an estimate of the time left, a chart of the last 24 hours, type, maker, model, address, profiles, the audio codec in use, firmware, signal.
- **Notifications.** A quiet ongoing one with the current levels; alerts when your headphones connect and when a battery runs low.
- **Widget.** The levels of up to four devices on the home screen. Configured in the application's settings: how many devices and which, layout (side by side, stacked, grid), detail (one level, or each battery), background (solid, translucent, none), theme and accent colour. Android gives a widget no way to blur the wallpaper behind it, so there is no blur option. A tap on the widget opens a panel over the lower half of the home screen: the connected devices with their levels, a button that opens the application and one that searches for a new device. The panel rises from the bottom edge and sinks back on a tap above it, on Back, or when pulled down by its top. Behind the panel itself, and nowhere else, the home screen is blurred and shaded, on Android 12 and later where the phone allows window blur; without blur the panel is all but opaque.
- **Four designs.** Material You, Android's own look, with colours from the wallpaper on Android 12 and later. Fluent, the look of the Windows application: grey surfaces, bordered cards, toggle switches, combo boxes, the Windows type sizes. Android 4.3 (Holo): the action bar, tabs over a blue line, the ON/OFF switch, spinners, lists under headers in capitals. Android 2.1: the narrow title bar, grey gradient buttons and tabs, tick boxes, the orange highlight. Material You uses the Material 3 components; the other three draw their own controls. The widget follows the choice.
- **Three tabs**, Devices, Share and Settings; a swipe to the side moves between them.
- **Settings**, on four tabs. General: notifications and their threshold, start with the phone, extended access (Shizuku, root). Appearance: design, theme, accent colour (the system's, or Bluetooth blue). Widget. About: updates, versions, diagnostics.
- **Updates.** Looks at the GitHub releases of this repository when the application opens and once a day in the background. A newer release is downloaded, checked against the SHA-256 GitHub reports, and handed to Android's package installer, without a trip to the browser. See [Updates](#updates) for what Android asks the user.

A background service does the watching. It keeps scanning with the screen off and starts with the phone unless switched off in the settings.

## Where the levels come from

| Device | Source |
|---|---|
| AirPods, Beats | Bluetooth LE advertisements: left, right, case, in steps of 10 %. Where the phone's Bluetooth stack allows Apple's accessory protocol, the same over that channel in steps of 1 % |
| Fast Pair earbuds | Bluetooth LE advertisements |
| Headsets and headphones | The level Android holds for a connected device; the broadcast Android sends when it changes; the battery events a headset sends over its hands-free link (`+IPHONEACCEV`, `+XEVENT`, the hands-free battery indicator) |
| Bluetooth LE mice, keyboards, remotes | The level Android holds; where it holds none, the GATT Battery Service is read directly |
| Controllers and everything else | The level Android holds for a connected device |
| Earbuds of many makers (Fast Pair: Pixel Buds, Sony, JBL, Nothing, OnePlus and others) | With Shizuku or root: Android's own record of the device, which holds a level for each earbud and the case, and the maker, model and firmware |
| Headphones of Sony, Samsung (Galaxy Buds), Nothing and CMF, Soundcore, Pixel Buds, Huawei and Honor, OnePlus and OPPO, Bose, JBL, Jabra, EarFun, 1MORE, SOUNDPEATS, Sennheiser, Dell, Fairphone, Cambridge Audio, Moondrop, QCY, Skullcandy, Baseus | The maker's own protocol, while the headphones are connected: a level for each earbud and the case, and their settings (see below) |

Android keeps that last record for the devices that told it, mostly through Fast Pair; it is what Android's own Bluetooth settings show. Only privileged callers may read it, so the application reads it through Shizuku or root, once a minute while a device is connected, and only with access already given.

## Makers' protocols

Most headphones have settings only their maker's application reaches: noise cancelling and its strength, ambient sound, sound presets and the bands of an equalizer of one's own (Sony, Bose, Nothing, 1MORE, OnePlus, Huawei, Jabra, Samsung Buds3 and Buds4, 32 Soundcore models, Baseus), ear detection, two devices at once, touch controls. While a pair is connected, btManage opens the link its maker's application uses, the serial port, an L2CAP channel or a Bluetooth LE service, and shows the levels and the settings it finds on the device page, under the maker's name. What to send and how to read the answers is the core's (`btManage-core`, module `vendor`); this application only carries the bytes (`service/VendorLink.kt`, `service/GattPipe.kt`). Switched off with "Talk to headphones directly" in the settings.

Covered: Sony, Samsung Galaxy Buds, Nothing and CMF, Soundcore, Pixel Buds, Huawei and Honor, OnePlus and OPPO, Bose, JBL (the Harman families, protocol 4 and the Airoha models), Jabra (GNP and GAIA models), EarFun, 1MORE, SOUNDPEATS, Sennheiser, Dell and Fairphone (Airoha and GAIA), Cambridge Audio Melomania, Moondrop, QCY (levels from their broadcast, settings over Bluetooth LE, JieLi models included), Skullcandy (the Airoha models), Baseus (132 models over the serial port or Bluetooth LE). **None of it has been tried on headphones yet**; the modules follow open descriptions and captures and are tested only against those. Not covered: Audio-Technica, Skullcandy's other models, the six Baseus models whose Bluetooth LE layout is found by discovery, and others; see [TODO.md](TODO.md).

Whether a device is connected comes from Android's profile services (audio, hands-free, input, hearing aid, LE Audio, GATT), with the connection broadcasts and a call outside the public interface as further witnesses.

The scan for advertisements is restarted every twenty minutes, because Android stops delivering to a scan that runs for half an hour. In the background it carries filters, which Android demands for a scan that survives the screen going off, and listens sparingly; while the application is on screen it takes everything and listens all the time. The message with the levels is looked for in the advertising packet as it came off the air, not in Android's reading of it.

Android does not tell applications the product identifier of a paired device, so the levels AirPods broadcast are matched to the pairing in one of three ways: by a name with "AirPods" or "Beats" in it; by the product identifier the accessory gives over its hands-free link (`+XAPL`), once it has connected while the application was running; or by the service only Apple's accessories offer, which marks the pairing as an Apple accessory of a model not known. Levels that match no pairing are listed as a device of their own, under "Nearby".

## Connecting, disconnecting and the codec

Android has no public call for connecting or disconnecting a paired device, and from Android 13 it tells only privileged applications the audio codec. The buttons on a device page try, in this order:

1. The calls an ordinary application could use before Android 12.
2. [Shizuku](https://shizuku.rikka.app/), if it is running. The first time, Shizuku asks whether btManage may use it.
3. Root, if "Use root access" is switched on under Settings, General.

With Shizuku or root the application starts a small part of itself (`elevated/Helper.kt`) as the shell user or as root, and that part asks Android to connect or disconnect. The codec is read from `dumpsys bluetooth_manager` the same way. Without either, the page says so and offers Android's Bluetooth settings.

None of the three paths has been run on a device.

## Updates

The application updates itself from the releases of this repository. Android has the last word on installing, so the first update takes two answers from the user:

1. **Letting btManage install apps.** The application opens Android's own screen for it ("Install unknown apps") the first time an update is found, and when "Download and install updates on their own" is switched on.
2. **Confirming the installation**, in Android's dialog. If the application is not on screen at that moment, a notification leads to the dialog.

From Android 12 on, Android lets an application update itself without the second question once it has done so before, so later updates go through silently. Before Android 12 every update is confirmed.

Android refuses an update that is not signed with the same key as the installed application, whatever the application itself checks.

In the background an update is downloaded only over a connection that is not metered. With automatic installation switched off, or without the right to install, the user gets a notification that a newer version exists and installs it from the banner in the application.

## Build

Needs JDK 17 or later, the Android SDK with an NDK, Rust (stable) and the btManage-core repository checked out next to this one:

```
btManage-core/
btManage-android/
```

One-time setup for the Rust part:

```
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo install cargo-ndk
```

```
./gradlew :app:assembleDebug
```

The `cargoNdkBuild` task (`app/build.gradle.kts`) builds the core for three ABIs into `app/src/main/jniLibs` before the application is packaged. Properties, in `gradle.properties` or with `-P`:

| Property | Meaning |
|---|---|
| `btmanage.versionName` | Version of the application. CI overrides it |
| `btmanage.versionCode` | Version code; must grow with every release. CI passes the run number |
| `btmanage.coreDir` | Where the core is checked out |
| `btmanage.skipRust=true` | Package without the core, for work on the Kotlin side alone. The application then starts and says the core is missing |
| `btmanage.updateRepository` | `owner/repository` whose releases are checked for updates |

## Signing

Release builds are signed with your own key. The key never enters the repository: the build reads it from the environment.

| Variable | Meaning |
|---|---|
| `BTM_KEYSTORE_FILE` | Path to the keystore (`.jks`, `.keystore` or `.p12`) |
| `BTM_KEYSTORE_PASSWORD` | Password of the keystore |
| `BTM_KEY_ALIAS` | Alias of the key inside it |
| `BTM_KEY_PASSWORD` | Password of the key; leave unset if it is the keystore's |

With these set, `./gradlew :app:assembleRelease` produces a signed `app/build/outputs/apk/release/app-release.apk`. Without them the release APK is unsigned and cannot be installed.

### On GitHub

In the repository: **Settings → Secrets and variables → Actions → New repository secret**. Add:

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | The keystore file as base64 text, see below |
| `ANDROID_KEYSTORE_PASSWORD` | Password of the keystore |
| `ANDROID_KEY_ALIAS` | Alias of the key |
| `ANDROID_KEY_PASSWORD` | Password of the key, if it differs from the keystore's |
| `CORE_REPO_TOKEN` | Fine-grained token with read access to the contents of btManage-core |

To turn the keystore into text, in PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\path\to\my.keystore")) | Set-Clipboard
```

or on Linux and macOS: `base64 -w0 my.keystore`. Paste the result as the value of `ANDROID_KEYSTORE_BASE64`.

If you do not remember the alias: `keytool -list -v -keystore my.keystore` prints it.

Once the secrets are there, every build is a signed release build. Without `ANDROID_KEYSTORE_BASE64` the workflow falls back to a debug build, named `…-debug.apk`.

Keep the same key for good. Android only installs an update over an application signed with the same key, and a debug build cannot be updated to a release build or back.

## CI and releases

`.github/workflows/build.yml` builds the APK on every push. A release carries it twice: as `btManage-android-<version>.apk`, and as `btManage-android.apk`, so that `https://github.com/<owner>/btManage-android/releases/latest/download/btManage-android.apk` always gives the newest. A push to `main` or `master` also publishes a release: the version is `btmanage.versionName` from `gradle.properties`, with a fourth number appended when that version has been released before. Pushing a tag `v1.2.3` releases exactly that version. Pull requests from forks are skipped, since they do not receive secrets.
