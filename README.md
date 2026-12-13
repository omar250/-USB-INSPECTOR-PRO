# USB INSPECTOR PRO

**Advanced Android USB Device Detection & Diagnostics**

USB INSPECTOR PRO is a native Android application for identifying, inspecting, and diagnosing USB devices connected through USB OTG.

## Planned Features

- Automatic detection when a USB device is connected or disconnected.
- Display USB Vendor ID (VID) and Product ID (PID).
- Show manufacturer and product names when the device provides them.
- Inspect USB device descriptors, configurations, interfaces, and endpoints.
- Display USB class, subclass, and protocol information.
- Show connection, permission, and device availability status.
- Identify common device categories where the available USB descriptors support identification.
- Support compatible USB Serial devices, including ESP32 and Arduino boards.
- Maintain a local connection history.
- Export diagnostic reports.
- Arabic and English interface.
- Offline-first operation for basic inspection.

## Device Information and Limitations

The app will display information that Android and the connected USB device actually expose, such as:

- USB identifiers and descriptors.
- Manufacturer and product strings, when available.
- USB class and interface information.
- Connection and permission status.
- Serial communication details for supported devices and protocols.

**Hardware details such as the exact internal processor, firmware version, temperature, or chipset are not universally available through standard Android USB Host APIs.** These details can only be shown when the connected device exposes them through a supported protocol. Unknown values will be clearly marked as unavailable rather than guessed.

## Requirements

- Android 8.0 or later (initial target).
- A phone or tablet with USB Host / OTG support.
- A compatible OTG adapter or cable.
- No root access required.

## Privacy

- No root access required.
- Basic USB inspection is designed to work offline.
- USB permissions are requested through Android's standard permission system.
- No unnecessary collection of personal data is intended.

## Technology

- Native Android development.
- Kotlin.
- Android USB Host API.
- Gradle.
- GitHub Actions for automated Android builds.

## Project Status

Early development. Features will be implemented and validated incrementally on real Android devices and USB hardware.

## License

License to be determined.
