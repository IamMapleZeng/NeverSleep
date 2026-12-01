<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="120" height="120" alt="Never Sleep Icon" />
  <h1>Never Sleep</h1>
  <p>An LSPosed module for HyperOS 4 that unlocks the native <strong>"Never"</strong> screen timeout option on OLED devices, with optional anti-burn-in idle dimming to minimum brightness without locking.</p>

  <p>
    <a href="README.md">简体中文</a> | <strong>English</strong>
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
- **Anti-Burn-in Idle Dim (No Lock)**: When set to "Never", automatically dims the display to its hardware minimum brightness after a configurable idle delay (15s – 30m) without locking or turning off the screen. Touching the screen instantly restores original brightness.
- **Lightweight & Native**: Pure Java with zero background services, powered directly by Android's `PowerManagerService` state machine.
- **Clean Companion UI**: View your active `screen_off_timeout`, configure idle dim delay, jump to Lock screen settings, and switch language (Follow System / 简体中文 / English) from the top-right button.

## How It Works

1. **Unlock "Never" (`com.android.settings`)**: HyperOS 4's `array/screen_timeout_entries` and `array/screen_timeout_values` already include `"Never"` (`2147483647`), but `KeyguardTimeoutDropDownPreference` caps the timeout to `0x7ffffffe` when `IS_OLED` is `true`. The module sets `IS_OLED = false` before `disableUnusableTimeouts()` runs.
2. **Anti-Burn-in Idle Dim (`android` System Framework)**:
   - Hooks `PowerManagerService.getScreenDimDurationLocked(long)` so that when "Never" is active and Idle Dim is enabled, dim duration is set to `screenOffTimeout - delayMs`, entering native `POLICY_DIM` after `delayMs` of inactivity without locking.
   - Hooks `DisplayDimModifier.getBrightnessAdjusted(...)` to clamp dimmed brightness down to `mScreenBrightnessMinimumConfig` (hardware minimum).

## Requirements

- Xiaomi device running **HyperOS 4** (tested on `OS4.0.3.0.XOACNXM` / Android 17)
- **LSPosed** (tested on v2.2.1)

## Installation & Usage

1. Install the **Never Sleep** APK.
2. Open **LSPosed Manager → Modules** and enable **Never Sleep**.
3. Configure module scope:
   - Required: **Settings (`com.android.settings`)** (unlocks "Never")
   - Optional: **System Framework (`android`)** (required for Anti-Burn-in Idle Dim)
4. Force stop **Settings** (or **reboot once** after enabling System Framework).
5. Go to **Settings → Lock screen → Sleep** and select **Never**, then configure Anti-Burn-in Idle Dim in the **Never Sleep** app.

## Building from Source

```bash
# Configure Android SDK path in local.properties
# sdk.dir=/path/to/Android/Sdk

gradle assembleRelease
```

The compiled APK will be generated at `app/build/outputs/apk/release/app-release.apk`.

## Disclaimer

Keeping an OLED display lit on static content for extended periods may cause screen burn-in. Consider enabling Anti-Burn-in Idle Dim for prolonged sessions.

## License

This project is licensed under the [MIT License](LICENSE).
