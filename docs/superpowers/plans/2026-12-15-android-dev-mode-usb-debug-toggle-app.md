# Android 17 Dev Mode & USB Debugging Toggle App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a native Android Jetpack Compose app targeting Android 17 that uses `libsu` and content provider CLI commands (`content call`) to toggle Developer Options and USB Debugging on rooted devices.

**Architecture:** Single-activity Jetpack Compose app with `RootShellManager` for robust `libsu` execution and settings manipulation via Android content provider CLI and `system_server` context fallbacks.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, `com.topjohnwu.superuser:libsu`.

## Global Constraints

- Target Android 17 (SDK 37 / latest preview floor).
- Direct root execution via `libsu` without requiring Termux at runtime.
- Multi-strategy command execution (`content call` -> `system_server` context -> full path `settings`).

---

## File Structure

- Create: `app/build.gradle.kts` — Dependencies (`libsu`, Compose, Material 3).
- Create: `app/src/main/AndroidManifest.xml` — App manifest with appropriate permissions and root configuration.
- Create: `app/src/main/java/com/toggle/devmode/RootShellManager.kt` — Root execution and setting getter/setter manager.
- Create: `app/src/main/java/com/toggle/devmode/MainActivity.kt` — Jetpack Compose UI with live status cards and toggles.

---

### Task 1: Project Scaffolding & Dependencies

**Files:**
- Create: `app/build.gradle.kts`
- Test: `app/src/androidTest/java/com/toggle/devmode/RootShellManagerTest.kt`

**Interfaces:**
- Consumes: None
- Produces: `RootShellManager` stub

- [ ] **Step 1: Create build.gradle.kts with libsu and Compose dependencies**

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.toggle.devmode"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.toggle.devmode"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    
    // libsu for root shell management
    implementation("com.topjohnwu.superuser:libsu-core:5.2.2")
    implementation("com.topjohnwu.superuser:libsu-io:5.2.2")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.02.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
```

- [ ] **Step 2: Commit build setup**

```bash
git add app/build.gradle.kts
git commit -m "feat: add build.gradle.kts with libsu and compose dependencies"
```

---

### Task 2: RootShellManager Implementation

**Files:**
- Create: `app/src/main/java/com/toggle/devmode/RootShellManager.kt`

**Interfaces:**
- Consumes: `libsu`
- Produces: `RootShellManager` with `isRootAvailable()`, `getSetting(key: String): String`, `setSetting(key: String, value: String): Boolean`

- [ ] **Step 1: Implement RootShellManager.kt**

```kotlin
package com.toggle.devmode

import com.topjohnwu.superuser.Shell
import java.util.Scanner

object RootShellManager {

    init {
        Shell.enableVerboseLogging = false
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(10)
        )
    }

    fun isRootAvailable(): Boolean {
        return Shell.getShell().isRoot
    }

    fun getSetting(key: String): String {
        // Method 1: Content provider (Android 14/15/16)
        val result1 = Shell.cmd("content call --uri content://settings/global --method GET_global --arg '$key'").exec()
        if (result1.isSuccess) {
            for (line in result1.out) {
                if (line.contains("value=")) {
                    val match = Regex("value=([^,}]+)").find(line)
                    match?.groups?.get(1)?.value?.let { return it }
                }
            }
        }

        // Method 2: system_server context
        val result2 = Shell.cmd("su --context u:r:system_server:s0 -c 'settings get global $key'").exec()
        if (result2.isSuccess && result2.out.isNotEmpty()) {
            val valStr = result2.out[0].trim()
            if (valStr.isNotEmpty() && valStr != "null") return valStr
        }

        // Method 3: Full path settings binary
        val result3 = Shell.cmd("/system/bin/settings get global $key").exec()
        if (result3.isSuccess && result3.out.isNotEmpty()) {
            val valStr = result3.out[0].trim()
            if (valStr.isNotEmpty() && valStr != "null") return valStr
        }

        return "0"
    }

    fun setSetting(key: String, value: String): Boolean {
        // Method 1: Content provider PUT
        val r1 = Shell.cmd("content call --uri content://settings/global --method PUT_global --arg '$key' --extra value:s:$value").exec()
        if (r1.isSuccess) return true

        // Method 2: system_server context
        val r2 = Shell.cmd("su --context u:r:system_server:s0 -c 'settings put global $key $value'").exec()
        if (r2.isSuccess) return true

        // Method 3: Full path settings binary
        val r3 = Shell.cmd("/system/bin/settings put global $key $value").exec()
        return r3.isSuccess
    }
}
```

- [ ] **Step 2: Commit RootShellManager**

```bash
git add app/src/main/java/com/toggle/devmode/RootShellManager.kt
git commit -m "feat: implement RootShellManager with multi-strategy fallback"
```

---

### Task 3: Jetpack Compose UI & MainActivity

**Files:**
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/toggle/devmode/MainActivity.kt`

**Interfaces:**
- Consumes: `RootShellManager`
- Produces: Functional Android 17 UI application

- [ ] **Step 1: Create AndroidManifest.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <application
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="Dev Mode Toggle"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.Material3.DayNight.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.Material3.DayNight.NoActionBar">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>

</manifest>
```

- [ ] **Step 2: Implement MainActivity.kt**

```kotlin
package com.toggle.devmode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                ToggleScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToggleScreen() {
    val coroutineScope = rememberCoroutineScope()
    var isRooted by remember { mutableStateOf(false) }
    var devOptionsEnabled by remember { mutableStateOf(false) }
    var usbDebugEnabled by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Checking root access...") }

    fun refreshState() {
        coroutineScope.launch(Dispatchers.IO) {
            val rooted = RootShellManager.isRootAvailable()
            isRooted = rooted
            if (rooted) {
                val dev = RootShellManager.getSetting("development_settings_enabled") == "1"
                val usb = RootShellManager.getSetting("adb_enabled") == "1"
                withContext(Dispatchers.Main) {
                    devOptionsEnabled = dev
                    usbDebugEnabled = usb
                    statusMessage = "Root active"
                }
            } else {
                withContext(Dispatchers.Main) {
                    statusMessage = "Error: Root access denied or unavailable"
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshState()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Android 17 Dev Toggle") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = statusMessage,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (isRooted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )

            if (isRooted) {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Developer Options", fontWeight = FontWeight.Bold)
                            Switch(
                                checked = devOptionsEnabled,
                                onCheckedChange = { checked ->
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val newVal = if (checked) "1" else "0"
                                        RootShellManager.setSetting("development_settings_enabled", newVal)
                                        refreshState()
                                    }
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("USB Debugging", fontWeight = FontWeight.Bold)
                            Switch(
                                checked = usbDebugEnabled,
                                onCheckedChange = { checked ->
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val newVal = if (checked) "1" else "0"
                                        RootShellManager.setSetting("adb_enabled", newVal)
                                        refreshState()
                                    }
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = { refreshState() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Refresh Status")
                }
            }
        }
    }
}
```

- [ ] **Step 3: Commit MainActivity and Manifest**

```bash
git add app/src/main/AndroidManifest.xml app/src/main/java/com/toggle/devmode/MainActivity.kt
git commit -m "feat: implement Android 17 Compose UI and manifest"
```
