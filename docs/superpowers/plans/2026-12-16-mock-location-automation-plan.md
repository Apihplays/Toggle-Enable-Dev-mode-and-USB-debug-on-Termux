# Mock Location App Automation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a suboption under Developer Options in the Android 17 toggle app to automate setting `com.theappninjas.fakegpsjoystick` as the system mock location app via root shell commands (`appops` and `secure settings`).

**Architecture:** Extend `RootShellManager` with mock location query and mutation methods, and update `MainActivity` Compose UI with a dedicated toggle card.

**Tech Stack:** Kotlin, Jetpack Compose, `libsu`.

## Global Constraints

- Target Android 17 / SDK 35 environment.
- Direct root shell execution via `libsu`.
- Exact package target: `com.theappninjas.fakegpsjoystick`.

---

## File Structure

- Modify: `app/src/main/java/com/toggle/devmode/RootShellManager.kt` — Add mock location get/set helpers.
- Modify: `app/src/main/java/com/toggle/devmode/MainActivity.kt` — Add Mock Location App toggle UI.

---

### Task 1: RootShellManager Mock Location Methods

**Files:**
- Modify: `app/src/main/java/com/toggle/devmode/RootShellManager.kt`

**Interfaces:**
- Consumes: `libsu` Shell
- Produces: `isMockLocationEnabled(packageName: String): Boolean`, `setMockLocationApp(packageName: String, enable: Boolean): Boolean`

- [ ] **Step 1: Add mock location methods to RootShellManager.kt**

```kotlin
    fun isMockLocationEnabled(packageName: String): Boolean {
        val result = Shell.cmd("settings get secure mock_location_app").exec()
        if (result.isSuccess && result.out.isNotEmpty()) {
            return result.out[0].trim() == packageName
        }
        return false
    }

    fun setMockLocationApp(packageName: String, enable: Boolean): Boolean {
        val mode = if (enable) "allow" else "ignore"
        val appVal = if (enable) packageName else ""
        
        val r1 = Shell.cmd("appops set $packageName android:mock_location $mode").exec()
        val r2 = Shell.cmd("settings put secure mock_location_app $appVal").exec()
        
        return r1.isSuccess && r2.isSuccess
    }
```

- [ ] **Step 2: Commit RootShellManager updates**

```bash
git add app/src/main/java/com/toggle/devmode/RootShellManager.kt
git commit -m "feat: add mock location app helpers to RootShellManager"
```

---

### Task 2: MainActivity Mock Location Toggle UI

**Files:**
- Modify: `app/src/main/java/com/toggle/devmode/MainActivity.kt`

**Interfaces:**
- Consumes: `RootShellManager.isMockLocationEnabled`, `RootShellManager.setMockLocationApp`
- Produces: Functional Mock Location toggle switch in UI

- [ ] **Step 1: Update MainActivity.kt to include Mock Location card and state**

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToggleScreen() {
    val coroutineScope = rememberCoroutineScope()
    var isRooted by remember { mutableStateOf(false) }
    var devOptionsEnabled by remember { mutableStateOf(false) }
    var usbDebugEnabled by remember { mutableStateOf(false) }
    var mockLocationEnabled by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Checking root access...") }

    val fakeGpsPackage = "com.theappninjas.fakegpsjoystick"

    fun refreshState() {
        coroutineScope.launch(Dispatchers.IO) {
            val rooted = RootShellManager.isRootAvailable()
            isRooted = rooted
            if (rooted) {
                val dev = RootShellManager.getSetting("development_settings_enabled") == "1"
                val usb = RootShellManager.getSetting("adb_enabled") == "1"
                val mockLoc = RootShellManager.isMockLocationEnabled(fakeGpsPackage)
                withContext(Dispatchers.Main) {
                    devOptionsEnabled = dev
                    usbDebugEnabled = usb
                    mockLocationEnabled = mockLoc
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mock Location App", fontWeight = FontWeight.Bold)
                                Text("Fake GPS Joystick", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                            }
                            Switch(
                                checked = mockLocationEnabled,
                                onCheckedChange = { checked ->
                                    coroutineScope.launch(Dispatchers.IO) {
                                        RootShellManager.setMockLocationApp(fakeGpsPackage, checked)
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

- [ ] **Step 2: Commit MainActivity updates**

```bash
git add app/src/main/java/com/toggle/devmode/MainActivity.kt
git commit -m "feat: add mock location app toggle UI for Fake GPS Joystick"
```
