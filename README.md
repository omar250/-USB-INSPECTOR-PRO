# USB INSPECTOR PRO

**Native Android USB / OTG inspection utility**

Version: **1.1.0** · Package: `com.omar250.usbinspector` · Minimum Android: **8.0 (API 26)**

USB INSPECTOR PRO is an offline-first Android application for viewing USB devices connected to a phone or tablet through USB Host / OTG. It does not require root access.

## Implemented in version 1.1.0

- Lists USB devices currently attached to the phone.
- Refreshes the device list on USB attach and detach broadcasts, with a manual scan button as a fallback.
- Displays VID, PID, manufacturer and product strings when supplied by the device.
- Displays device class, subclass, protocol, USB version, interface count and device path.
- Requests access using Android's native USB permission dialog.
- Inspects interfaces and endpoint direction, transfer type and maximum packet size.
- Arabic and English UI resources; Android's selected app language controls the displayed language.
- Works without an internet connection for the inspection features above.

## Important hardware limitations

Android's standard USB Host API does **not** reveal every device's internal chipset, CPU, firmware, temperature, or board model. These values are not guessed. They require a device-specific protocol and, in some cases, vendor documentation.

This version displays USB descriptors only. It does not yet implement serial-terminal communication, ESP32 flashing, Arduino uploading, USB storage browsing, protocol sniffing, or a persistent connection-history database.

## Requirements

- Android 8.0 or newer.
- A phone with USB Host / OTG support.
- A suitable OTG adapter and a compatible USB device.
- No root access.

## Build

GitHub Actions builds a debug APK automatically on pushes to `main`.

1. Open the repository's **Actions** tab.
2. Select the latest **Android CI** run.
3. Wait for the run to complete successfully.
4. Download the `USB-INSPECTOR-PRO-debug` artifact.

The debug APK is signed with Android's debug key and is suitable for testing. It is not a Play Store release build.

## Test checklist

- Connect and disconnect a USB mouse or keyboard.
- Connect a USB flash drive through OTG.
- Connect an ESP32 or Arduino board that exposes a USB interface.
- Verify that VID/PID and interface descriptors match the connected device.
- Confirm Android displays the permission prompt when required.

Actual device support depends on the phone's USB Host implementation, OTG power budget, cable, and the connected device.

## Privacy

- No root access.
- No network permission is required for basic inspection.
- USB access is controlled by Android's permission dialog.
- Device descriptors are displayed locally.

## Technology

Kotlin · Native Android · Android USB Host API · Gradle · GitHub Actions
