package com.toggle.devmode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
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
    var mockLocationEnabled by remember { mutableStateOf(false) }
    var isDevExpanded by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Checking root access...") }

    val fakeGpsPackage = "com.theappninjas.fakegpsjoystick"

    fun refreshState() {
        coroutineScope.launch(Dispatchers.IO) {
            val rooted = RootShellManager.isRootAvailable()
            isRooted = rooted
            if (rooted) {
                val dev = RootShellManager.getSetting("development_settings_enabled") == "1"
                val usb = RootShellManager.getSetting("adb_enabled") == "1"
                val mockLoc = dev && RootShellManager.isMockLocationEnabled(fakeGpsPackage)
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
                                Text("Developer Options", fontWeight = FontWeight.Bold, fontSize = 16.sp)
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Mock Location App", fontWeight = FontWeight.Medium)
                                    Text("Fake GPS Joystick", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                }
                                Switch(
                                    checked = mockLocationEnabled,
                                    enabled = devOptionsEnabled,
                                    onCheckedChange = { checked ->
                                        mockLocationEnabled = checked
                                        coroutineScope.launch(Dispatchers.IO) {
                                            RootShellManager.setMockLocationApp(fakeGpsPackage, checked)
                                        }
                                    }
                                )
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
                        Text("USB Debugging", fontWeight = FontWeight.Bold, fontSize = 16.sp)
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
