<div align="center">

# CameraButton

**Use your Wear OS watch as a Bluetooth camera shutter for your phone, without installing any app on the phone.**

Your watch pairs as a standard Bluetooth shutter remote and triggers your phone's built-in camera app, keeping all of your phone's lenses and camera modes.

[![Latest Release](https://img.shields.io/github/v/release/raghavsatyadev/CameraButton?style=flat-square&label=Release&color=3b4cca)](https://github.com/raghavsatyadev/CameraButton/releases/latest)
[![Platform](https://img.shields.io/badge/Platform-Wear%20OS%203%2B-1b6b46?style=flat-square)](#how-to-use)
[![License: MIT](https://img.shields.io/badge/License-MIT-d97706?style=flat-square)](LICENSE)

[Download Watch APK](https://github.com/raghavsatyadev/CameraButton/releases/latest)

</div>

<p align="center">
  <img src="docs/onboarding.png" width="28%" alt="First-run setup asking how you shoot">
  <img src="docs/remote.png" width="28%" alt="Shutter screen with Connect, self-timer and settings buttons">
</p>

## In action

<p align="center">
  <img src="docs/media/demo.gif" alt="CameraButton Wear OS demo switching timer and opening shutter settings" width="260" />
</p>

---

## What It Does

- **Setup for the way you shoot:** On first launch, pick Quick Solo, Group Timer or Hands-Free to set starting defaults. You can run the setup guide again from Settings.
- **Instant shot or self-timer:** Take a photo right away or start a 3, 5, or 10 second countdown on your wrist.
- **Works with your phone's own camera:** Sends the key your camera app already listens for (*Volume Up*, *Volume Down*, *Enter*, or *Space*).
- **Ready for group photos:** Holds the Bluetooth connection in the background and includes an optional keep-screen-on switch while framing shots.
- **Light or dark:** The Appearance switch in Settings changes the theme with a circular reveal.

## How to Use

1. Download the watch APK from **[Releases](https://github.com/raghavsatyadev/CameraButton/releases/latest)** and install it on your Wear OS 3+ watch.
2. Open **CameraButton** on your watch, tap **Connect**, and pair the watch from your phone's Bluetooth settings if it is not paired yet.
3. Open any camera app on your phone and tap the orange shutter button on your watch.

The latest release can be older than `master`, so it may not yet include everything described here.

> [!NOTE]
> If your phone connects and drops right away, forget the Bluetooth pairing on both your phone and watch, then pair again while CameraButton is open on the watch.

## Permissions

- **Nearby devices (Bluetooth):** pairs the watch with your phone and sends the shutter key.
- **Notifications and foreground service:** keeps the Bluetooth link alive while the app is in the background.
- **Internet and install apps (GitHub APK only):** lets the app update itself from GitHub Releases.

Crash logs are optional and stay on the watch.

<details>
<summary>For developers</summary>

Build the debug watch APK:

```bash
git clone https://github.com/raghavsatyadev/CameraButton.git
cd CameraButton
./gradlew :wear:assembleDevDebug
```

Every setting is stored in a single JSON file that can be read or pushed over `adb`. See [docs/agent-settings.md](docs/agent-settings.md) and [docs/settings.schema.json](docs/settings.schema.json).

</details>

---

## Support

My apps and tools are free and open source. If one saves you time, you can support the work:

| India (UPI) | International (GitHub Sponsors) |
| :---: | :---: |
| <a href="https://raghavsatyadev.github.io/donate/"><img src="https://raghavsatyadev.github.io/donate/upi-qr.png" width="136" alt="UPI QR code for satyadev@goaxb" /></a><br />`satyadev@goaxb` · [Open donate page](https://raghavsatyadev.github.io/donate/) | [![Sponsor on GitHub](https://img.shields.io/badge/Sponsor_on_GitHub-raghavsatyadev-1b6b46?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/raghavsatyadev)<br />One-time or monthly via GitHub Sponsors |

## License

Licensed under the [MIT License](LICENSE).
