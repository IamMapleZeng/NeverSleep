<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="120" height="120" alt="Never Sleep 图标" />
  <h1>Never Sleep</h1>
  <p>适用于 HyperOS 4 的 LSPosed 模块，为 OLED 屏幕设备解锁系统原生的 <strong>「永不 / Never」</strong> 自动息屏常亮选项。</p>

  <p>
    <a href="README.md">English</a> | <strong>简体中文</strong>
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
- **轻量纯净**：纯 Java 编写，仅作用于 `com.android.settings`，无后台常驻服务。
- **简洁配套界面**：可实时查看当前生效的 `screen_off_timeout`，一键直达系统锁屏设置页，并支持通过右上角图标按钮实时切换 **跟随系统 / 简体中文 / English**。

## 实现原理

在 HyperOS 4 的系统设置（`com.android.settings`）中，`array/screen_timeout_entries` 与 `array/screen_timeout_values` 资源本身就包含 **「永不 / Never」（`2147483647`）**。

但在 `com.android.settings.KeyguardTimeoutDropDownPreference` 中，静态字段 `IS_OLED` 会检测 `ro.vendor.display.type` / `ro.display.type` 是否为 `oled`；当检测到 OLED 屏幕时，`disableUnusableTimeouts()` 会将最大可选上限截断为 `0x7ffffffe`（`2147483646`），恰好把 `2147483647` 过滤掉。

**Never Sleep** 通过 Hook `KeyguardTimeoutDropDownPreference.disableUnusableTimeouts()`（同时兼容旧版 `KeyguardTimeoutListPreference`），在过滤逻辑执行前将 `IS_OLED` 设为 `false`，从而恢复原生「永不」常亮选项。

## 环境要求

- 小米 **HyperOS 4**（已在 `OS4.0.3.0.XOACNXM` / Android 17 实机验证）
- **LSPosed**（已在 `v2.2.1` 验证）

## 安装与使用

1. 安装 **Never Sleep** APK。
2. 打开 **LSPosed 管理器 → 模块**，启用 **Never Sleep**。
3. 确认作用域已勾选 **设置（`com.android.settings`）**（模块已通过 `xposedscope` 默认推荐勾选）。
4. 强行停止「设置」应用（或在最近任务划掉后重新打开，必要时重启手机）。
5. 进入 **设置 → 锁屏 → 自动息屏（Lock screen settings → Sleep）**，选择 **永不 / Never** 即可保持屏幕常亮。

## 源码编译

```bash
# 在 local.properties 中配置你的 Android SDK 路径
# sdk.dir=/path/to/Android/Sdk

gradle assembleRelease
```

编译产物位于 `app/build/outputs/apk/release/app-release.apk`。

## 注意事项

OLED 屏幕长时间显示静态画面可能存在烧屏风险，请合理使用常亮功能。

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
