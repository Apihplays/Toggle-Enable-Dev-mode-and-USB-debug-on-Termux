# Mock Location App Automation Feature - Design Spec

## Overview
Add a suboption under Developer Options in the Android 17 toggle app to enable/automate setting `com.theappninjas.fakegpsjoystick` as the system mock location app using root shell commands (`appops` and `secure settings`).

## Architecture & Components
- **`RootShellManager`**: Add helper methods to query and set mock location app permissions (`appops set` and `settings put secure mock_location_app`).
- **`MainActivity` (Compose UI)**: Add a toggle switch card for Mock Location automation targeting `com.theappninjas.fakegpsjoystick`.

## Execution Details
- **Enable**:
  1. `appops set com.theappninjas.fakegpsjoystick android:mock_location allow`
  2. `settings put secure mock_location_app com.theappninjas.fakegpsjoystick`
- **Disable**:
  1. `appops set com.theappninjas.fakegpsjoystick android:mock_location ignore`
  2. `settings put secure mock_location_app ""`

## Error Handling
- Handle missing package or root command failure gracefully with status feedback.
