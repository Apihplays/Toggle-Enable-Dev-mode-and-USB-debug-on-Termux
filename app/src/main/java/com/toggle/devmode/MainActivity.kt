package com.toggle.devmode

import android.os.Bundle
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppItem(val packageName: String, val appName: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val darkTheme = isSystemInDarkTheme()
            val colorScheme = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                }
                darkTheme -> darkColorScheme()
                else -> lightColorScheme()
            }
            MaterialTheme(colorScheme = colorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ToggleScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToggleScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("prefs", android.content.Context.MODE_PRIVATE) }
    var targetPackage by remember { mutableStateOf(prefs.getString("target_package", "com.theappninjas.fakegpsjoystick") ?: "com.theappninjas.fakegpsjoystick") }
    var manualInput by remember { mutableStateOf(targetPackage) }

    val coroutineScope = rememberCoroutineScope()
    var isRooted by remember { mutableStateOf(false) }
    var devOptionsEnabled by remember { mutableStateOf(false) }
    var usbDebugEnabled by remember { mutableStateOf(false) }
    var mockLocationEnabled by remember { mutableStateOf(false) }
    var isDevExpanded by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Checking root access...") }

    fun refreshState() {
        coroutineScope.launch(Dispatchers.IO) {
            val rooted = RootShellManager.isRootAvailable()
            isRooted = rooted
            if (rooted) {
                val dev = RootShellManager.getSetting("development_settings_enabled") == "1"
                val usb = RootShellManager.getSetting("adb_enabled") == "1"
                val mockLoc = dev && RootShellManager.isMockLocationEnabled(targetPackage)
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

    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("RootDev & Spoof") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (isRooted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = statusMessage,
                    modifier = Modifier.padding(12.dp),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isRooted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
                )
            }

            if (isRooted) {
                // Card 1: Developer Options (Expandable)
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { isDevExpanded = !isDevExpanded },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("⚙️ Developer Options", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(if (isDevExpanded) "▲" else "▼", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                            }
                            Switch(
                                checked = devOptionsEnabled,
                                onCheckedChange = { checked ->
                                    devOptionsEnabled = checked
                                    if (!checked) mockLocationEnabled = false
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val newVal = if (checked) "1" else "0"
                                        RootShellManager.setSetting("development_settings_enabled", newVal)
                                    }
                                }
                            )
                        }

                        if (isDevExpanded) {
                            HorizontalDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("📍 Mock Location App", fontWeight = FontWeight.Medium)
                                        Text(targetPackage, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                    }
                                    Switch(
                                        checked = mockLocationEnabled,
                                        enabled = devOptionsEnabled,
                                        onCheckedChange = { checked ->
                                            mockLocationEnabled = checked
                                            coroutineScope.launch(Dispatchers.IO) {
                                                RootShellManager.setMockLocationApp(targetPackage, checked)
                                            }
                                        }
                                    )
                                }

                                Text("Popular Mock Apps (Tap to Select):", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val popularApps = listOf(
                                        "Joystick" to "com.theappninjas.fakegpsjoystick",
                                        "Lexa" to "com.lexa.fakegps",
                                        "Emulator" to "com.incorporateapps.fakegps.fre"
                                    )
                                    popularApps.forEach { (label, pkg) ->
                                        FilterChip(
                                            selected = targetPackage == pkg,
                                            onClick = {
                                                targetPackage = pkg
                                                prefs.edit().putString("target_package", targetPackage).apply()
                                                manualInput = pkg
                                                refreshState()
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar("Target set: $label")
                                                }
                                            },
                                            label = { Text(label, fontSize = 11.sp) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = manualInput,
                                    onValueChange = { manualInput = it },
                                    label = { Text("Custom Package Name") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )

                                Button(
                                    onClick = {
                                        targetPackage = manualInput.trim()
                                        prefs.edit().putString("target_package", targetPackage).apply()
                                        refreshState()
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Package saved: $targetPackage")
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.End),
                                    enabled = manualInput.isNotBlank()
                                ) {
                                    Text("Save Custom Package")
                                }
                            }
                        }
                    }
                }

                // Card 2: USB Debugging
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔌 USB Debugging", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Switch(
                            checked = usbDebugEnabled,
                            onCheckedChange = { checked ->
                                usbDebugEnabled = checked
                                coroutineScope.launch(Dispatchers.IO) {
                                    val newVal = if (checked) "1" else "0"
                                    RootShellManager.setSetting("adb_enabled", newVal)
                                }
                            }
                        )
                    }
                }

                // Preset Macro Buttons (Spoof On / Reset Off)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            devOptionsEnabled = true
                            usbDebugEnabled = true
                            mockLocationEnabled = true
                            coroutineScope.launch(Dispatchers.IO) {
                                RootShellManager.setSetting("development_settings_enabled", "1")
                                RootShellManager.setSetting("adb_enabled", "1")
                                RootShellManager.setMockLocationApp(targetPackage, true)
                            }
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("🚀 Spoof Mode Activated!")
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("🚀 Spoof On")
                    }

                    Button(
                        onClick = {
                            devOptionsEnabled = false
                            usbDebugEnabled = false
                            mockLocationEnabled = false
                            coroutineScope.launch(Dispatchers.IO) {
                                RootShellManager.setMockLocationApp(targetPackage, false)
                                RootShellManager.setSetting("adb_enabled", "0")
                                RootShellManager.setSetting("development_settings_enabled", "0")
                            }
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("⏏️ Reset All Disabled")
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
                    ) {
                        Text("⏏️ Reset Off")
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
