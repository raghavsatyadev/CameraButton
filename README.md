<div align="center">

<img src="wear/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="96" alt="CameraButton icon" />

# CameraButton

**Use your Wear OS watch as a Bluetooth camera shutter for your phone, with no app on the phone.**

Your watch pairs as a standard Bluetooth remote and presses a key in your phone's built-in camera app, keeping all lenses and modes.

[![Latest Release](https://img.shields.io/github/v/release/raghavsatyadev/CameraButton?style=flat-square&label=Release&color=3b4cca)](https://github.com/raghavsatyadev/CameraButton/releases/latest)
[![Platform](https://img.shields.io/badge/Platform-Wear%20OS%203%2B-1b6b46?style=flat-square)](#install)
[![License: MIT](https://img.shields.io/badge/License-MIT-d97706?style=flat-square)](LICENSE)

[Download Watch APK](https://github.com/raghavsatyadev/CameraButton/releases/latest)

</div>

<p align="center">
  <img src="docs/onboarding.png" width="28%" alt="Three-step setup guide showing Shoot from your wrist">
  <img src="docs/remote.png" width="28%" alt="Shutter screen with Connect button, Solo timer pill and settings gear">
  <img src="docs/settings.png" width="28%" alt="Settings screen with Appearance Dark theme switch and Paired phones">
</p>

## In Action

<p align="center">
  <img src="docs/media/demo.gif" width="260" alt="CameraButton Wear OS recording cycling the timer, opening Settings and viewing Phones" />
</p>

---

## Install

1. Download the watch APK from **[Releases](https://github.com/raghavsatyadev/CameraButton/releases/latest)** and install it on your Wear OS 3+ watch.
   v2.0.9 ships ABI-split APKs with no universal APK: pick `arm64-v8a` or `armeabi-v7a` for most watches (`x86` or `x86_64` for emulators).
2. Open **Camera Button** on your watch. Walk through the three-step setup guide (*Shoot from your wrist*, *Link your phone*, *Take a photo*) or tap **Skip**.
3. Tap **Connect**, then **Pair**, and pair the watch from your phone's Bluetooth settings.
4. Open any camera app on your phone and tap the red shutter button (or press a hardware side button) on your watch.

Tip: You can keep CameraButton updated alongside other GitHub-released apps with [ReleaseDeck](https://github.com/raghavsatyadev/ReleaseDeck).

> [!NOTE]
> If your phone connects and drops right away, forget the Bluetooth pairing on both your phone and watch, then pair again while Camera Button is open on the watch.

## What It Does

- **No phone app needed:** advertises as a Bluetooth consumer-control and keyboard HID device directly to your phone.
- **Instant shot or self-timer:** tap **Solo** to cycle between off, `3s`, `5s`, and `10s`. The watch vibrates on each tick and lets you tap the shutter again to cancel.
- **Side button shutter:** programmable hardware buttons (`KEYCODE_STEM_1`, `KEYCODE_STEM_2`, `KEYCODE_STEM_3`) also fire the shutter.
- **Four shutter keys:** pick *Volume up*, *Volume down*, *Enter*, or *Space* to match your camera app.
- **Paired phones screen:** connect, switch, pair new phones (`120 s` discoverable prompt), disconnect, or long-press to unpair.
- **Battery-friendly background timeout:** disconnects after 45 seconds in the background instead of keeping a foreground service or ongoing notification.
- **Keep screen on:** optional switch keeps the watch awake while connected to a phone.
- **Dark or light theme:** the **Dark theme** switch under *Appearance* in Settings changes the palette with a circular reveal.
- **Settings and diagnostics:** Settings includes *Appearance*, *Paired phones*, *Shutter key*, *Self-timer*, *Screen*, *Re-run Setup Guide*, and *Diagnostics & Logs* (optional on-watch crash logs plus *Report bug* to open a prefilled GitHub issue on your paired phone).
- **Self-update (GitHub builds):** `GitRelease` and `DevDebug` builds check GitHub Releases for updates. The Play flavor omits the updater and package-install permissions.

## Privacy & Permissions

No accounts, ads, or analytics. Crash logs are off by default and stay on the watch unless you choose *Report bug*.

- **Nearby devices (Bluetooth):** pairs the watch with your phone and sends the shutter key (`BLUETOOTH_CONNECT`, `BLUETOOTH_ADVERTISE`; legacy `BLUETOOTH`/`BLUETOOTH_ADMIN` on Android 11 and older).
- **Wake lock:** keeps the CPU awake during a self-timer countdown when the screen is off.
- **Internet and install packages (`GitRelease` and `DevDebug` only):** checks and installs updates from GitHub Releases. `ProdRelease` removes `REQUEST_INSTALL_PACKAGES` and `REQUEST_DELETE_PACKAGES`.

<details>
<summary>Build from source &amp; developer notes</summary>

Build the debug watch APK (on Windows, add `--no-daemon -Pkotlin.compiler.execution.strategy=in-process` to avoid detached Java console windows):

```bash
git clone https://github.com/raghavsatyadev/CameraButton.git
cd CameraButton
./gradlew :wear:assembleDevDebug
```

All user settings except `onboardingCompleted` can be exported or imported as JSON over `adb`. See [docs/agent-settings.md](docs/agent-settings.md) and [docs/settings.schema.json](docs/settings.schema.json).

</details>

---

## Related Projects

- [ReleaseDeck](https://github.com/raghavsatyadev/ReleaseDeck): Tracks and updates GitHub-released apps on Android and desktop.
- [AppKit](https://github.com/raghavsatyadev/AppKit): Shared Kotlin and Compose Multiplatform modules used by CameraButton.

## Support

My apps and tools are free and open source. If one saves you time, you can support the work:

| India (UPI) | International (GitHub Sponsors) |
| :---: | :---: |
| <a href="https://raghavsatyadev.github.io/donate/"><img src="https://raghavsatyadev.github.io/donate/upi-qr.png" width="136" alt="UPI QR code for satyadev@goaxb" /></a><br />`satyadev@goaxb` · [Open donate page](https://raghavsatyadev.github.io/donate/) | [![Sponsor on GitHub](https://img.shields.io/badge/Sponsor_on_GitHub-raghavsatyadev-1b6b46?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/raghavsatyadev)<br />One-time or monthly via GitHub Sponsors |

## License

Licensed under the [MIT License](LICENSE).
