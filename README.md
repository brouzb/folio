# Folio – Private Photo Viewer

[![Android CI](https://github.com/brouzb/folio/actions/workflows/android-ci.yml/badge.svg)](https://github.com/brouzb/folio/actions/workflows/android-ci.yml)
![Min SDK](https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0)-3DDC84?logo=android&logoColor=white)
![Target SDK](https://img.shields.io/badge/Target%20SDK-36%20(Android%2016)-3DDC84?logo=android&logoColor=white)
![Offline](https://img.shields.io/badge/Network-100%25%20Offline-0A84FF)
![License](https://img.shields.io/badge/License-MIT-blue)

**Hand your phone to anyone without worrying about snooping.**

Folio is a lightweight, 100% offline, zero-copy locked photo viewer for Android. Select photos directly inside the app or share any number of photos from Google Photos, Samsung Gallery, or Files, and hand your phone over safely. If the guest attempts to leave the viewer, your phone locks automatically.

---

## Key Features

- **Zero-Copy Streaming Architecture:** Photos are streamed directly from `content://` URIs via Coil with on-the-fly downsampling (`RGB_565`, no disk cache). Open hundreds of photos instantly with zero file duplication and a constant low-RAM footprint (smooth even on 2 GB RAM devices).
- **Zero Internet & Zero Storage Permissions:** Folio never requests `INTERNET` or media storage permissions. Photos are selected via the system **Android Photo Picker** or Android's native **Share Sheet**.
- **Multi-Layer Guest Lockdown:**
  - **Screen Pinning (Lock Task Mode):** Keeps Folio pinned on screen.
  - **Instant Device Lock (`DevicePolicyManager`):** Immediately locks the screen via `<force-lock />` if a guest presses Home, Recents, Power, unpins, or when the session timer expires.
  - **Back Navigation & Screenshot Blocking:** Disables Back navigation and enables `FLAG_SECURE` to block screenshots and hide previews in Recents.
- **Notification Shield (Optional DND):** Temporarily enables Do Not Disturb during guest sessions so incoming Telegram, WhatsApp, and SMS banners stay hidden—without reading any notification content—and restores your previous DND state automatically when the session ends.
- **Safe Owner Exit:** Unlock and exit cleanly without locking your phone using Biometrics (Fingerprint/Face), Device PIN/Pattern, or an optional PBKDF2-hashed in-app Backup PIN with brute-force rate limiting.
- **Easy Uninstall:** Includes a one-tap **Deactivate Device Admin** option inside Settings so you can uninstall Folio effortlessly at any time.
- **Clean, Minimal UI:** Built with Jetpack Compose and Material 3 with Dark, Light, and System themes, plus smooth pinch-to-zoom and double-tap zoom.

---

## Privacy & Permissions

Folio is engineered with strict least-privilege principles:

| Permission / Capability | Required? | Purpose |
|---|---|---|
| `INTERNET` | **Not requested** | Completely offline; zero telemetry, analytics, or network calls. |
| `READ_MEDIA_IMAGES` / Storage | **Not requested** | Uses Android Photo Picker & temporary Share Sheet URI grants only. |
| `USE_BIOMETRIC` | Declared | Verifies the device owner for a safe exit from guest mode. |
| `BIND_DEVICE_ADMIN` (`force-lock` only) | Optional (Recommended) | Locks the screen immediately if a guest attempts to exit or the timer expires. |
| `ACCESS_NOTIFICATION_POLICY` | Optional | Suppresses notification banners via DND during viewing; cannot read messages. |

See [PRIVACY.md](PRIVACY.md) for the full Privacy Policy.

---

## How It Works

1. **Configure Security (One-Time):** Open **Setup Status** to enable Device Admin, check system App Pinning, and optionally grant Do Not Disturb access.
2. **Choose Photos:** Tap **Select Photos** inside Folio, or select photos in any gallery app and share them to **Folio**.
3. **Hand Over Your Phone:** Guests can swipe and zoom only through the selected photos.
4. **Exit Safely:** Tap the lock button and authenticate with your fingerprint, face, or PIN to return to your phone normally.

---

## Tech Stack

- **Language:** Kotlin 2.0
- **UI:** Jetpack Compose, Material 3, Edge-to-Edge Insets
- **Image Loading:** Coil 2 (zero disk cache, memory-capped, EXIF-aware)
- **Persistence:** Jetpack DataStore Preferences
- **Security:** AndroidX Biometric, DevicePolicyManager, LockTask API, PBKDF2WithHmacSHA256
- **Build:** Android Gradle Plugin 8.13.2, Gradle 9.5.0, Compile/Target SDK 36, Min SDK 24

---

## Building from Source

### Prerequisites
- JDK 17 or JDK 21
- Android SDK with **API 36 (Android 16)** and **Build Tools 36.0.0**

### Build Commands

```bash
# Clone the repository
git clone https://github.com/brouzb/folio.git
cd folio

# Build Debug APK
./gradlew assembleDebug

# Build Release APK (R8 minified & resource-shrunk)
./gradlew assembleRelease
```

On Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

---

## Uninstalling Folio

If you enabled **Device Admin**, open **Folio > Settings > Deactivate Device Admin** first, then uninstall the app normally from Android.

---

## Contributing & Security

- Found a bug or OEM-specific quirk (Samsung One UI, Xiaomi HyperOS, Pixel)? Please open an issue with your device model and Android version.
- Read [CONTRIBUTING.md](CONTRIBUTING.md) and [SECURITY.md](SECURITY.md) before submitting PRs or security reports.

## License

Licensed under the [MIT License](LICENSE).