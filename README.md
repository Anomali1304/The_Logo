# The Logo

<p align="center">
  <a href="https://www.android.com/"><img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Platform" /></a>
  <a href="https://developer.android.com/compose"><img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="UI" /></a>
  <a href="https://m3.material.io/"><img src="https://img.shields.io/badge/Material%20You-Material%203-757575?style=for-the-badge&logo=materialdesign&logoColor=white" alt="Material 3" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge" alt="License" /></a>
</p>

**The Logo** is a native Android application built with Kotlin and Jetpack Compose designed for MediaTek (`MTK`) devices. It allows users to inspect, edit, convert, and flash boot splash screen containers (`logo.img`) directly on their Android devices.

---

## Overview & Architecture

MediaTek devices store device boot logos, recovery warning screens, and low-battery charging animations inside a specialized binary block partition commonly named `logo.img`. 

This application parses the proprietary binary structure, decompresses compressed frame payloads via zlib, maps raw pixel data into displayable bitmaps, and packages modified frames back into a verified, flashable image container.

---

## Key Features

- **MediaTek Logo Container Parser**: Validates magic headers, parses image offset tables, and handles multi-frame display resolution entries automatically.
- **Visual Screen Editor & Zoom Preview**: Inspect individual screen frames with a fullscreen pinch-to-zoom preview, apply Fill/Fit/Stretch modes, replace screens via Files or Gallery, revert edited frames to original, or save extracted screens as PNGs.
- **Root Partition Flasher**: Directly discover single (`logo`) or dual A/B (`logo_a`, `logo_b`) block partitions with active slot highlighting and one-tap flashing to Slot A, Slot B, or Both Slots.
- **Safety & Verification**: Computes SHA-256 hashes and verifies zlib integrity before saving or flashing binaries. Includes partition backup, export, and one-tap restore options.
- **Modern UI / UX**: Built entirely with Jetpack Compose following Material 3 (Material You) guidelines with responsive layouts, real-time background blur, and predictive back navigation.

---

## Requirements

- **Android Version**: Android 7.0 (API 24) or higher
- **Target File / Device**: A MediaTek (`MTK`) `logo.img` container file
- **Root Access (`su`)**: Optional — required only when loading from or flashing directly to device block partitions

---

## How It Works

1. **Loading**: Open an existing `logo.img` file via Storage Access Framework (SAF) or load directly from your device's block partition using root access (`su`).
2. **Inspecting & Editing**: Browse extracted screen frames, tap any screen to view a zoomable fullscreen preview, save any screen as a PNG, or replace frames with your own images.
3. **Rebuilding**: The app recompresses updated images back into the MTK format, recomputes offsets and total payload sizes, and trims padding safely.
4. **Flashing & Verification**: Flash the resulting image to your target slot(s) with SHA-256 checksum verification and reboot when ready.

---

## Credits

Special thanks to:
- <a href="https://t.me/ilfaraketik1"><img src="https://cdn.simpleicons.org/telegram/24A1DE" width="16" height="16" alt="Telegram" valign="middle" /> <strong>R Sanchez</strong></a>
- <a href="https://t.me/jesterface12"><img src="https://cdn.simpleicons.org/telegram/24A1DE" width="16" height="16" alt="Telegram" valign="middle" /> <strong>Jester</strong></a>
- <a href="https://t.me/K4TX1"><img src="https://cdn.simpleicons.org/telegram/24A1DE" width="16" height="16" alt="Telegram" valign="middle" /> <strong>K4T</strong></a>

---

## Disclaimer

Flashing partition images using root access (`su` / `dd`) modifies system boot storage directly. Always keep a verified backup of your original partition before proceeding with any flash operations.

---

## License

This project is licensed under the [MIT License](LICENSE).
