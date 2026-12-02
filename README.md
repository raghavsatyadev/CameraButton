<div align="center">

# 📸 CameraButton

**Turn your Wear OS watch into a Bluetooth camera shutter for your phone — with zero companion app installed on the phone.**

Your watch pairs as a standard Bluetooth remote and triggers your phone's own camera app, keeping full native camera quality, lenses, and modes.

[![Latest Release](https://img.shields.io/github/v/release/raghavsatyadev/CameraButton?style=flat-square&label=Release&color=2563eb)](https://github.com/raghavsatyadev/CameraButton/releases/latest)
[![Platform](https://img.shields.io/badge/Platform-Wear%20OS%203%2B-0f766e?style=flat-square)](#how-to-use)
[![No Phone App](https://img.shields.io/badge/Phone%20App-Not%20Required-16a34a?style=flat-square)](#what-it-does)
[![License: MIT](https://img.shields.io/badge/License-MIT-f59e0b?style=flat-square)](LICENSE)

</div>

<p align="center">
  <img src="docs/remote.png" width="200" alt="Watch remote shutter screen">
  <img src="docs/devices.png" width="200" alt="Connected phone list">
  <img src="docs/settings.png" width="200" alt="Shutter key settings">
</p>

---

## What It Does

- **One-tap shutter &amp; self-timer:** Snap immediately or use a 3-, 5-, or 10-second countdown.
- **Works with any camera app:** Pick whichever key your phone's camera responds to (*Volume Up*, *Volume Down*, *Enter*, or *Space*).
- **Stays ready:** Keeps the Bluetooth link alive in the background, with an optional keep-screen-on toggle for group shots.

## How to Use

1. Install the APK from **[Releases](../../releases)** on your watch (Wear OS 3+).
2. Open **CameraButton**, tap **Pair**, and pair with your watch from your phone's Bluetooth settings.
3. Open your phone's camera app and tap the shutter button on your watch.

> [!NOTE]
> If your phone connects and disconnects right away, forget the pairing on both devices and pair again while CameraButton is open.

**Set up by an AI agent:** every setting lives in one JSON file that an agent can read or push over adb. See **[Settings for AI agents](docs/agent-settings.md)** and the [settings schema](docs/settings.schema.json).

---

## Support

<div align="center">

<a href="https://raghavsatyadev.github.io/donate/">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raghavsatyadev.github.io/donate/card-dark.png">
    <img src="https://raghavsatyadev.github.io/donate/card-light.png" width="720" alt="Support my work: scan the QR or copy the UPI ID satyadev@goaxb">
  </picture>
</a>

</div>

```text
satyadev@goaxb
```

<div align="center">

Outside India:

[![Sponsor on GitHub](https://img.shields.io/badge/Sponsor_on-GitHub-ea4aaa?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/raghavsatyadev)

</div>

## License

Licensed under the [MIT License](LICENSE).
