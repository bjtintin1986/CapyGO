# CapyGO · Capy for Android

[![Release](https://img.shields.io/badge/release-v1.2.1-blue.svg)](https://github.com/bjtintin1986/CapyGO/releases)
[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](LICENSE-GPLv3)
[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-green.svg)](LICENSE-APACHE)
[![License: MIT](https://img.shields.io/badge/license-MIT-yellow.svg)](LICENSE-MIT)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-lightgrey.svg)](#)

[简体中文](README.md) | English

> Capy for Android: native Kotlin + Jetpack Compose, putting your Capy projects, threads and messages in your pocket.
> Email-code sign-in, automatic org activation and API-key issuing, project/thread lists, live message exchange and interrupt, new thread with model choice.

```
[CapyGO]  com.capy.android · v1.2.1
[Auth]    Clerk email_code → org touch → Capy API Key
[API]     https://api.capy.ai/api/v1
```

---

## Contents

- [1. What is this](#1-what-is-this)
- [2. Overview](#2-overview)
- [3. Features](#3-features)
- [4. Screenshots](#4-screenshots)
- [5. Install & run](#5-install--run)
- [6. Build](#6-build)
- [7. License](#7-license)
- [8. Disclaimer](#8-disclaimer)

---

## 1. What is this

CapyGO is the **Android client for the Capy platform**. It calls Capy's public API (`https://api.capy.ai/api/v1`) directly, signs in with Clerk's email code, automatically issues and stores a `Capy Android` API key on the device, and then lets you manage your Capy threads from the phone:

- **Sign in**: email → code → verify → auto-activate org → issue API key → thread list
- **Browse**: filter threads by project, see status (working / waiting / idle / failed / archived) and timestamps
- **Chat**: message bubbles and tool calls, send a message (interrupts the current turn), stop a run, rename a thread
- **New thread**: pick a project and model (default or explicit), send the first message to create it

## 2. Overview

| Item | Value |
| --- | --- |
| App name | CapyGO |
| Package | `com.capy.android` |
| Version | v1.2.1 |
| Platform | Android 8.0+ (minSdk 26, targetSdk 34) |
| Stack | Kotlin 1.9.24 · Jetpack Compose (Material 3) · OkHttp 4 |
| Sign-in | Email code (Clerk) + manual API key fallback |
| Data API | Capy public API `/api/v1` |

## 3. Features

- **Email-code sign-in**
  - Clerk frontend API: `sign_ins` → `prepare_first_factor(email_code)` → `attempt_first_factor`
  - Touches the org session, then issues a `capy_` API key via `/app/orgs/{org}/api-keys`
  - The API key stays in the device's `SharedPreferences`; no third-party server is involved
- **Thread list**
  - Projects are fetched automatically and switchable at the top
  - Cards show a status badge, relative time and a letter avatar
  - Auto-refresh every 8 seconds
- **Thread detail**
  - User / Capy / tool-call message styles, auto-scroll to bottom
  - Composer sends with `interrupt`; running or waiting threads can be stopped with one tap
  - Rename support, polling every 2 seconds
- **New thread**
  - Pick a project and a model (list from `/api/v1/models`)
  - Creates with an idempotent `requestId` and opens the thread
- **UI**
  - Light/dark theme (warm brown palette), rounded cards, adaptive "C" logo, portrait and landscape

## 4. Screenshots

See the snapshots under `app/src/test/snapshots/images/` and the Chinese README tables.

## 5. Install & run

Build the debug APK (or grab the release asset) and install with `adb install -r app-debug.apk`.
Open CapyGO, sign in with your email code, and pick a project.

## 6. Build

```bash
echo "sdk.dir=/path/to/android-sdk" > local.properties
gradle assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

## 7. License

Triple-licensed: **GPL-3.0-or-later / Apache-2.0 / MIT** — all three apply simultaneously (not a choice):

- [GPL-3.0-or-later](LICENSE-GPLv3)
- [Apache License 2.0](LICENSE-APACHE)
- [MIT License](LICENSE-MIT)

Copyright © 2026 bjtintin1986

## 8. Disclaimer

CapyGO is an unofficial client for Capy and is not affiliated with Capy. Accounts, data and costs resulting from its use are the user's own responsibility.
