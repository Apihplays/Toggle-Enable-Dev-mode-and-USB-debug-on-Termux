package com.toggle.devmode

import com.topjohnwu.superuser.Shell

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

    fun isMockLocationEnabled(packageName: String): Boolean {
        val result = Shell.cmd("settings get secure mock_location_app").exec()
        if (result.isSuccess && result.out.isNotEmpty()) {
            val value = result.out[0].trim()
            return value.contains(packageName)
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

    fun getInstalledPackages(): List<String> {
        val result = Shell.cmd("pm list packages -3").exec()
        val packages = mutableListOf<String>()
        if (result.isSuccess) {
            for (line in result.out) {
                if (line.startsWith("package:")) {
                    packages.add(line.removePrefix("package:").trim())
                }
            }
        }
        return packages.sorted()
    }
}
