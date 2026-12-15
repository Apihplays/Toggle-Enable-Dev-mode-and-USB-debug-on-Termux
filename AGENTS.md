# AGENTS.md — Android 17 Dev Mode & USB Debugging Toggle App

## Tech Stack & Environment
- **Platform**: Android 17 (compileSdk / targetSdk 37, minSdk 30).
- **Language**: Kotlin 1.9+ with coroutines.
- **UI**: Jetpack Compose + Material 3.
- **Root / Privilege Escalation**: `com.topjohnwu.superuser:libsu` (5.2.2).

## Architecture & Core Modules
- [RootShellManager.kt](app/src/main/java/com/toggle/devmode/RootShellManager.kt): Manages `libsu` root shell sessions and multi-strategy global settings queries/mutations.
- [MainActivity.kt](app/src/main/java/com/toggle/devmode/MainActivity.kt): Jetpack Compose single-activity interface with reactive state flows for Developer Options (`development_settings_enabled`) and USB Debugging (`adb_enabled`).
- [AndroidManifest.xml](app/src/main/AndroidManifest.xml): App manifest configuration.

## SELinux & Android 14+ / 17 Mitigation Strategies
`RootShellManager` implements a 3-tier fallback strategy to bypass strict Android SELinux sandbox restrictions on global settings:
1. **Content Provider CLI**: `content call --uri content://settings/global --method [GET|PUT]_global ...`
2. **System Server Context**: `su --context u:r:system_server:s0 -c 'settings [get|put] global ...'`
3. **Full-path Binary**: `/system/bin/settings [get|put] global ...`

## Contribution Rules
- Surgical changes only.
- Preserve multi-strategy root fallbacks.
- Follow Kotlin & Compose conventions.
