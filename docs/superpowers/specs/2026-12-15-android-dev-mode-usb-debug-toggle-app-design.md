# Android 17 Dev Mode & USB Debugging Toggle App - Design Spec

## Overview
A modern Jetpack Compose native Android application targeting Android 17, designed to toggle Developer Options (`development_settings_enabled`) and USB Debugging (`adb_enabled`) on rooted devices using `libsu` and Android content provider CLI (`content call`) to bypass SELinux restrictions.

## Architecture
- **UI Layer**: Jetpack Compose (`MainActivity`, Material 3 UI with dynamic theme).
- **Domain/Root Layer**: `RootShellManager` utilizing `libsu` (`com.topjohnwu.superuser:libsu`) for robust root shell execution.
- **Settings Controller**: Executes robust shell commands addressing Android 14/15/16 SELinux context requirements via content provider method calls (`content call --uri content://settings/global ...`).

## Components & Data Flow
1. **Root Check**: Verified on app startup. If root is unavailable, displays a blocking denial card.
2. **State Synchronizer**: Polls or refreshes settings state (`development_settings_enabled`, `adb_enabled`) on resume and toggle action.
3. **Execution Pipeline**:
   - GET: Content provider lookup (`GET_global`) with fallbacks to `system_server` context `settings get`.
   - PUT: Content provider mutation (`PUT_global`) with fallbacks.

## Error Handling & Edge Cases
- Root denied / Magisk/KernelSU prompt rejected -> Show clear error state.
- Null/empty setting responses -> Default to `0` (OFF).
- SELinux restriction blocks -> Automatic fallback through multiple execution strategies.
