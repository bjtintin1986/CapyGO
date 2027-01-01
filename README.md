# CapyGO · Capy 安卓客户端

[![Release](https://img.shields.io/badge/release-v1.2.1-blue.svg)](https://github.com/bjtintin1986/CapyGO/releases)
[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](LICENSE-GPLv3)
[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-green.svg)](LICENSE-APACHE)
[![License: MIT](https://img.shields.io/badge/license-MIT-yellow.svg)](LICENSE-MIT)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-lightgrey.svg)](#)

简体中文 | [English](README.en.md)

> Capy 的安卓客户端：原生 Kotlin + Jetpack Compose，把 Capy 的项目、会话与消息收发装进口袋。
> 支持**邮箱验证码登录**、**自动激活组织并签发 API Key**、**项目/会话列表**、**会话实时收发与打断**、**新建会话（可选模型）**。

```
[CapyGO]  com.capy.android · v1.2.1
[Auth]    Clerk email_code → org touch → Capy API Key
[API]     https://api.capy.ai/api/v1
```

---

## 目录

- [一、这是什么](#一这是什么)
- [二、软件介绍](#二软件介绍)
- [三、核心能力](#三核心能力)
- [四、界面预览](#四界面预览)
- [五、安装与运行](#五安装与运行)
- [六、构建](#六构建)
- [七、许可证](#七许可证)
- [八、免责声明](#八免责声明)

---

## 一、这是什么

CapyGO 是 **Capy 平台的安卓客户端**。它直接调用 Capy 官方公开 API（`https://api.capy.ai/api/v1`），配合 Clerk 邮箱验证码登录完成身份认证，自动为本机签发并保存一枚名为 `Capy Android` 的 API Key，随后即可在手机上管理自己的 Capy 会话。

- **登录**：输入邮箱 → 收验证码 → 验证并登录 → 自动激活组织 → 签发 API Key → 进入会话列表
- **浏览**：按项目筛选会话，查看状态（工作中 / 等待中 / 空闲 / 失败 / 已归档）与更新时间
- **对话**：查看消息气泡与工具调用记录，发送消息（打断当前轮）、停止执行、重命名会话
- **新建**：选择项目与模型（默认或指定），发送首条消息创建全新会话

## 二、软件介绍

| 项目 | 说明 |
| --- | --- |
| 应用名 | CapyGO |
| 包名 | `com.capy.android` |
| 版本 | v1.2.1 |
| 平台 | Android 8.0+（minSdk 26，targetSdk 34） |
| 语言/框架 | Kotlin 1.9.24 · Jetpack Compose（Material 3）· OkHttp 4 |
| 登录方式 | 邮箱验证码（Clerk）+ 手动 API Key 兜底 |
| 数据接口 | Capy 公开 API `/api/v1` |

## 三、核心能力

- **邮箱验证码登录**
  - 调用 Clerk Frontend API：`sign_ins` → `prepare_first_factor(email_code)` → `attempt_first_factor`
  - 自动用 `session touch` 激活组织，再取 session token 调 `/app/orgs/{org}/api-keys` 签发 `capy_` 开头的 API Key
  - API Key 仅保存在本机 `SharedPreferences`，不经过任何第三方服务器
- **会话列表**
  - 自动拉取项目列表，多项目时顶部切换
  - 会话卡片显示状态徽标、相对时间与首字母头像
  - 首页每 8 秒自动刷新
- **会话详情**
  - 用户 / Capy / 工具调用三种消息样式，自动滚动到底部
  - 输入栏发送消息（`interrupt` 投递），工作中/等待中的会话可一键停止
  - 支持重命名、每 2 秒自动轮询
- **新建会话**
  - 选择项目与模型（模型列表来自 `/api/v1/models`）
  - 携带 `requestId` 幂等令牌创建并直接进入会话
- **界面**
  - 自适应亮/暗主题（暖棕色系）
  - 圆角卡片、气泡与输入栏，自适应图标「C」Logo
  - 横竖屏均可用

## 四、界面预览

| 登录页 | 会话列表 | 会话聊天页 |
| --- | --- | --- |
| ![登录](app/src/test/snapshots/images/com.capy.android_ScreenshotTest_loginScreen.png) | ![首页](app/src/test/snapshots/images/com.capy.android_ScreenshotTest_homeScreen.png) | ![会话](app/src/test/snapshots/images/com.capy.android_ScreenshotTest_threadScreen.png) |

## 五、安装与运行

1. 前往 Releases 下载最新的 `app-debug.apk`（或按下方「构建」自行编译）
2. 将 APK 传到安卓手机并安装（允许「安装未知来源应用」）
3. 打开 CapyGO：
   - 输入注册 Capy 的邮箱 → 点击「发送验证码」
   - 填写邮箱收到的 6 位验证码 → 点击「验证并登录」
   - 登录成功后直接进入会话列表
   - 也可展开「使用 API Key 登录」手动粘贴一枚 `capy_` Key

> 调试版 APK 与正式版行为一致；正式版需使用自己的签名证书打包。

## 六、构建

环境要求：JDK 17、Gradle 8.7、Android SDK 34（`platform-tools`、`platforms;android-34`、`build-tools;34.0.0`）。

```bash
echo "sdk.dir=/path/to/android-sdk" > local.properties
gradle assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

界面截图由 [Paparazzi](https://github.com/cashapp/paparazzi) 在 JVM 上渲染，无需模拟器：

```bash
gradle recordPaparazziDebug
# 快照输出：app/src/test/snapshots/images/
```

工程结构：

```
app/src/main/java/com/capy/android/
├── MainActivity.kt    # Compose 界面（登录 / 首页 / 会话 / 组件）
├── AppViewModel.kt    # 状态与动作（登录、会话列表、消息、重命名）
├── Api.kt             # Clerk 登录 + Capy /app 与 /api/v1 接口封装
└── Store.kt           # 本机偏好（API Key / 邮箱 / 当前项目）
```

## 七、许可证

本项目采用 **GPL-3.0-or-later / Apache-2.0 / MIT** 三重许可，三项许可同时适用、必须同时遵守（不是任选其一）：

- [GNU General Public License v3.0 or later (GPL-3.0-or-later)](LICENSE-GPLv3)
- [Apache License 2.0](LICENSE-APACHE)
- [MIT License](LICENSE-MIT)

Copyright © 2026 bjtintin1986

## 八、免责声明

- 本项目为第三方开源客户端，与 Capy 官方无隶属关系，也未获官方背书。
- 使用本软件产生的账号、数据与费用由使用者自行承担。
- 登录与 API 调用依赖 Capy / Clerk 的公开接口，接口变更可能导致部分功能暂时不可用。
