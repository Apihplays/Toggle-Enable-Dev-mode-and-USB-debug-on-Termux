#!/bin/bash

while true; do
  # Check current state
  dev_mode=$(su -c 'settings get global development_settings_enabled')
  usb_debug=$(su -c 'settings get global adb_enabled')

  echo "Current State:"
  echo "Developer Mode: $dev_mode"
  echo "USB Debugging: $usb_debug"

  echo "1. Toggle Developer Mode"
  echo "2. Toggle USB Debugging"
  echo "3. Enable Both"
  echo "4. Disable Both"
  echo "5. Exit"
  read -r choice

  case $choice in
    1)
      if [ "$dev_mode" = "1" ]; then
        su -c 'settings put global development_settings_enabled 0'
        echo "Developer Mode disabled."
      else
        su -c 'settings put global development_settings_enabled 1'
        echo "Developer Mode enabled."
      fi
      ;;
    2)
      if [ "$usb_debug" = "1" ]; then
        su -c 'settings put global adb_enabled 0'
        echo "USB Debugging disabled."
      else
        su -c 'settings put global adb_enabled 1'
        echo "USB Debugging enabled."
      fi
      ;;
    3)
      su -c 'settings put global development_settings_enabled 1'
      su -c 'settings put global adb_enabled 1'
      echo "Developer Mode and USB Debugging enabled."
      ;;
    4)
      su -c 'settings put global development_settings_enabled 0'
      su -c 'settings put global adb_enabled 0'
      echo "Developer Mode and USB Debugging disabled."
      ;;
    5)
      echo "Exiting."
      break
      ;;
    *)
      echo "Invalid choice. Try again."
      ;;
  esac
  echo
done
