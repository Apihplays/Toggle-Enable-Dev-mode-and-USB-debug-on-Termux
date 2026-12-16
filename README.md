# RootDev & Spoof 🚀📱

> A modern, lightning-fast native Android Jetpack Compose application designed for Android 17 (and Android 14–16) that empowers rooted devices to toggle **Developer Options**, **USB Debugging**, and automate **Mock Location** (GPS Spoofing) with zero friction.

---

## ✨ Key Features

1. **⚙️ Expandable Developer Options & USB Debugging Toggles**
   - Clean Material 3 UI featuring two main switches: **Developer Options** and **USB Debugging**.
   - Expand the Developer Options card to reveal advanced suboptions.
2. **📍 Searchable Mock Location App Picker**
   - Automatically queries user-installed apps (`pm list packages -3`) filtering for location-capable apps.
   - Live search bar to find and select apps instantly (e.g. *Fake GPS Joystick*).
   - Also supports manual custom package name entry with persistent `SharedPreferences` saving.
3. **🚀 Preset Macro Profiles ("Spoof On" / "Reset Off")**
   - **Spoof On**: Enables Developer Options, USB Debugging, and sets your Mock Location target in one single tap.
   - **Reset Off**: Fully disables and resets all dev options and mock locations instantly.
4. **🛡️ 3-Tier SELinux Root Fallback Strategy**
   - Bypasses strict Android 14/15/16/17 SELinux global settings restrictions seamlessly via:
     1. Content Provider CLI (`content call --uri content://settings/global ...`)
     2. `system_server` SELinux context execution (`su --context u:r:system_server:s0 ...`)
     3. Full-path binary fallback (`/system/bin/settings ...`)
5. **🎨 Material You Dynamic Color & Polish**
   - Wallpaper-aware dynamic color theming for Android 12+.
   - Smooth optimistic UI updates (0ms perceived latency on switch toggles) with live Snackbar feedback.

---

## 📱 App Preview

<p align="center">
  <img src="docs/screenshot-main.png" alt="Main Screen (Collapsed)" width="45%"/>
  <img src="docs/screenshot-live.png" alt="Expanded Developer Options with Mock Location & Searchable Picker" width="45%"/>
</p>
<p align="center">
  <em>Left: Main screen with Developer Options & USB Debugging toggles and preset macros. <br/>
  Right: Expanded Developer Options showing the Mock Location App toggle and searchable installed package picker.</em>
</p>

---

## 🏗️ Architecture & Tech Stack

- **Platform**: Android 17 (compileSdk / targetSdk 35, minSdk 30).
- **UI Framework**: Jetpack Compose + Material 3.
- **Root Management**: `com.topjohnwu.superuser:libsu` (5.2.2).
- **Language**: Kotlin 1.9+ with Coroutines.

---

## 📂 Project Structure

```text
├── app/
│   ├── src/main/java/com/toggle/devmode/
│   │   ├── MainActivity.kt         # Jetpack Compose UI, Material You, Searchable Picker, Macros
│   │   └── RootShellManager.kt     # libsu root execution & 3-tier SELinux settings fallbacks
│   └── src/main/AndroidManifest.xml # App manifest & configuration
├── docs/superpowers/                 # Design specs and implementation plans
├── AGENTS.md                         # Technical agent development guidelines
└── README.md
```

---

## 🛠️ How It Works (Workflow)

```mermaid
graph TD
    A[App Launch] --> B{Root Available?}
    B -->|Yes| C[Load Saved Target Package & UI State]
    B -->|No| D[Show Root Access Error Card]
    C --> E[User Toggles Switch / Macro]
    E --> F[Optimistic UI Update (Instant)]
    F --> G[RootShellManager Multi-Strategy Execution]
    G --> H[Settings Updated via Content Provider / su]
```

---

## 📥 Installation & Building

1. Clone the repository:
   ```bash
   git clone https://github.com/Apihplays/Toggle-Enable-Dev-mode-and-USB-debug-on-Termux.git
   ```
2. Build the debug APK using Gradle:
   ```bash
   gradle assembleDebug
   ```
3. Install on your connected rooted device:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

---

## 📜 License

MIT License — Built with precision for advanced Android power users.
