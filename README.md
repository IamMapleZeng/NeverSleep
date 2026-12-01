<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="120" height="120" alt="Never Sleep Icon" />
  <h1>Never Sleep</h1>
  <p>An LSPosed module for HyperOS 4 that unlocks the native <strong>"Never"</strong> screen timeout option on OLED devices.</p>

  <p>
    <strong>English</strong> | <a href="README_ZH.md">简体中文</a>
  </p>

  <p>
    <img src="https://img.shields.io/badge/HyperOS-4-blue" alt="HyperOS 4" />
    <img src="https://img.shields.io/badge/LSPosed-2.2.1%2B-green" alt="LSPosed 2.2.1+" />
    <img src="https://img.shields.io/badge/License-MIT-orange" alt="MIT License" />
  </p>
</div>

---

## Features

- **Unlocks Native "Never" Option**: Restores the hidden **Never (`2147483647`)** timeout entry in **Lock screen settings → Sleep** while preserving system localizations and enterprise `DevicePolicyManager` limits.
- **Lightweight & Zero-Bloat**: Pure Java implementation with minimal footprint and only hooks `com.android.settings`.
- **Clean Companion UI**: View your current active `screen_off_timeout`, jump directly to Lock screen settings, and switch in-app language (Follow System / 简体中文 / English) from the top-right button.

## How It Works

On HyperOS 4 (`com.android.settings`), the system arrays `array/screen_timeout_entries` and `array/screen_timeout_values` already include `"Never"` (`2147483647`). However, `com.android.settings.KeyguardTimeoutDropDownPreference` checks `ro.vendor.display.type` / `ro.display.type` in its static `IS_OLED` flag and caps the maximum selectable timeout to `0x7ffffffe` (`2147483646`) inside `disableUnusableTimeouts()`, hiding only the `"Never"` entry.

**Never Sleep** hooks `KeyguardTimeoutDropDownPreference.disableUnusableTimeouts()` (with fallback support for `KeyguardTimeoutListPreference`) and sets `IS_OLED = false` before filtering runs.

## Requirements

- Xiaomi device running **HyperOS 4** (tested on `OS4.0.3.0.XOACNXM` / Android 17)
- **LSPosed** (tested on v2.2.1)

## Installation & Usage

1. Install the **Never Sleep** APK.
2. Open **LSPosed Manager → Modules** and enable **Never Sleep**.
3. Ensure **Settings (`com.android.settings`)** is checked in the module scope (pre-configured via `xposedscope`).
4. Force stop **Settings** (or reboot your device).
5. Go to **Settings → Lock screen → Sleep** and select **Never**.

## Building from Source

```bash
# Configure Android SDK path in local.properties
# sdk.dir=/path/to/Android/Sdk

gradle assembleRelease
```

The compiled APK will be generated at `app/build/outputs/apk/release/app-release.apk`.

## Disclaimer

Keeping an OLED display lit on static content for extended periods may cause screen burn-in. Use responsibly.

## License

This project is licensed under the [MIT License](LICENSE).
