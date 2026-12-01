<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="120" height="120" alt="Never Sleep 图标" />
  <h1>Never Sleep</h1>
  <p>适用于 HyperOS 4 的 LSPosed 模块，为 OLED 屏幕设备解锁系统原生的 <strong>「永不 / Never」</strong> 自动息屏常亮选项，并支持无操作定时降至最低亮度防烧屏且不锁屏。</p>

  <p>
    <strong>简体中文</strong> | <a href="README_EN.md">English</a>
  </p>

  <p>
    <img src="https://img.shields.io/badge/HyperOS-4-blue" alt="HyperOS 4" />
    <img src="https://img.shields.io/badge/LSPosed-2.2.1%2B-green" alt="LSPosed 2.2.1+" />
    <img src="https://img.shields.io/badge/License-MIT-orange" alt="MIT License" />
  </p>
</div>

---

## 功能特性

- **无损解锁原生「永不」选项**：在 **设置 → 锁屏 → 自动息屏（Sleep）** 中恢复系统原本内置的 **永不 / Never（`2147483647`）** 选项，完整保留系统多语言翻译，同时不影响企业策略（`DevicePolicyManager`）限制。
- **防烧屏定时降至最低亮度（不锁屏）**：开启后，在「永不息屏」状态下到达设定的无操作时间（15 秒 ～ 30 分钟可选），自动将屏幕亮度降至硬件最低值以保护 OLED 面板且保持不锁屏；轻触屏幕即刻恢复原亮度。
- **轻量纯净**：纯 Java 编写，零后台常驻服务，基于系统原生 `PowerManagerService` 状态机实现。
- **简洁配套界面**：实时查看当前 `screen_off_timeout`，一键直达锁屏设置页，右上角支持随时切换 **跟随系统 / 简体中文 / English**。

## 实现原理

1. **解锁「永不」选项（`com.android.settings`）**：HyperOS 4 的 `array/screen_timeout_entries` 与 `array/screen_timeout_values` 资源本身就包含 **「永不 / Never」（`2147483647`）**，但 `KeyguardTimeoutDropDownPreference` 的 `IS_OLED` 字段会在 OLED 屏幕上把最大上限截断为 `0x7ffffffe`（`2147483646`）。模块在 `disableUnusableTimeouts()` 执行前将 `IS_OLED` 设为 `false`，从而恢复原生选项。
2. **防烧屏定时降亮度（`android` 系统框架）**：
   - Hook `PowerManagerService.getScreenDimDurationLocked(long)`：当系统处于「永不息屏」且启用本功能时，将 Dim 时长调整为 `screenOffTimeout - delayMs`，使系统在无操作满 `delayMs` 后原生进入 `POLICY_DIM` 状态而不息屏锁屏；
   - Hook `DisplayDimModifier.getBrightnessAdjusted(...)`：在进入 Dim 时将目标亮度直接降至硬件最低亮度 `mScreenBrightnessMinimumConfig`，轻触屏幕即由系统原生恢复原亮度。

## 环境要求

- 小米 **HyperOS 4**（已在 `OS4.0.3.0.XOACNXM` / Android 17 实机验证）
- **LSPosed**（已在 `v2.2.1` 验证）

## 安装与使用

1. 安装 **Never Sleep** APK。
2. 打开 **LSPosed 管理器 → 模块**，启用 **Never Sleep**。
3. 勾选作用域：
   - 必选：**设置（`com.android.settings`）**（解锁「永不」选项）；
   - 可选：**系统框架（`android`）**（如需使用「防烧屏定时降亮度」功能）。
4. 强行停止「设置」应用（勾选了「系统框架」后需**重启手机一次**生效）。
5. 进入 **设置 → 锁屏 → 自动息屏（Lock screen settings → Sleep）**，选择 **永不 / Never**；在 **Never Sleep** 应用中可按需开启并设置「防烧屏定时降亮度」。

## 源码编译

```bash
# 在 local.properties 中配置你的 Android SDK 路径
# sdk.dir=/path/to/Android/Sdk

gradle assembleRelease
```

编译产物位于 `app/build/outputs/apk/release/app-release.apk`。

## 注意事项

OLED 屏幕长时间显示静态画面可能存在烧屏风险，建议搭配「防烧屏定时降亮度」功能使用。

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
