# Clock ScreenSaver

<div align="center">
  <a href="https://play.google.com/store/apps/details?id=dev.witec.clockscreensaver">
    <img src="store-assets/feature-graphic-1024x500.png" alt="Clock ScreenSaver — Your time. Your style." width="100%">
  </a>
  <br><br>
  <a href="https://play.google.com/store/apps/details?id=dev.witec.clockscreensaver">
    <img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="80">
  </a>
  <a href="https://github.com/slimani-dev/clock-screensaver-native/releases/latest">
    <img src="https://img.shields.io/badge/Download-APK-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Download the APK from GitHub Releases" height="60">
  </a>
</div>

A native Android application providing a highly customizable digital clock screensaver, targeting Android 8.0 (API 26) and up. Designed to act as a nightstand or desk clock while charging, with built-in OLED burnout protection.

This is the native Android port of [clock-screensaver](https://github.com/slimani-dev/clock-screensaver). It is completely free and open source, with no ads, analytics, tracking, accounts, or network data collection.

## Download

- [Google Play](https://play.google.com/store/apps/details?id=dev.witec.clockscreensaver) — recommended for automatic updates.
- [GitHub Releases](https://github.com/slimani-dev/clock-screensaver-native/releases/latest) — direct APK download.

Enjoying the app? A [review on Google Play](https://play.google.com/store/apps/details?id=dev.witec.clockscreensaver&reviewId=0) helps others find it. Feedback and ideas are welcome at contact@witec.dev.

## Features

- **Dual Launch Mechanisms**:
    - **System Integrated (Daydream)**: Supports the official Android screensaver framework. Selectable under `Settings > Display > Screen saver`.
    - **Auto-Launch Fallback**: A built-in mechanism that can automatically launch the clock when power is connected, ensuring compatibility even on devices where the system screensaver settings are hidden by the manufacturer.
- **High Customizability**:
    - **Independent Sizing**: Separately adjust the size of hours, minutes, colon spacing, and seconds.
    - **Typography**: Choose from over 35 bundled digital, LED, and monospaced fonts (including Orbitron, VT323, and Nova Mono).
    - **Date Display**: Optional date line with its own font and margin settings.
    - **Themes**: Switch between Dark, Light, and System modes.
- **Burn-in Protection**: A sophisticated "Burnout Protection" algorithm that uses circular motion to prevent static image retention on OLED displays. Fully adjustable drift radius and cycle time.
- **Real-time Preview**: Configure your clock with immediate visual feedback using the integrated live settings sidebar.

## Setup & Building

1.  **Open in Android Studio**: Import the project into Android Studio (2024.2.1+ recommended).
2.  **Gradle Sync**: Ensure the project is synced. It targets SDK 37 and requires a minimum of API 26.
3.  **Build**: Run `./gradlew assembleDebug` or use the "Run" button in Android Studio to deploy to your device.

## Usage

### Activating the System Screensaver
1.  Open the app and tap **"SYSTEM DAYDREAM"** (or go to device `Settings > Display > Screen saver`).
2.  Select **"Clock ScreenSaver"**.
3.  Choose **"When to start"** (e.g., While charging).

### Manual Fullscreen Mode
Tap the **"Launch Fullscreen"** button in the app sidebar to start the clock manually at any time. Tapping the screen or pressing back will exit the mode.

### Troubleshooting Hidden Settings
On some devices (like certain Xiaomi or Samsung builds), the screensaver menu might be hidden. You can force enable it via ADB:

```bash
adb shell settings put secure screensaver_enabled 1
adb shell settings put secure screensaver_component 'dev.witec.clockscreensaver/.ClockDreamService'
adb shell settings put secure screensaver_activate_on_sleep 1
adb shell settings put secure screensaver_activate_on_dock 1
```

Alternatively, simply enable the **"AUTO CHARGE"** toggle inside the app settings to use the built-in fallback launcher.

## Privacy

Clock ScreenSaver does not collect, transmit, sell, or share user data. Display preferences are stored only on the device. See the [Privacy Policy](PRIVACY.md) for details.

## Terms

Use of the app is subject to the [Terms and Conditions](TERMS.md).

## License

Clock ScreenSaver is open-source software licensed under the [MIT License](LICENSE).
