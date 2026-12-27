# Privacy Policy for Folio – Private Photo Viewer

**Last Updated:** December 2026

Folio is built with a strict privacy-first, offline-only architecture.

## 1. No Data Collection
Folio does **not** collect, store, transmit, share, or sell any personal data, photos, usage analytics, crash logs, or device identifiers.

## 2. 100% Offline Operation
Folio does **not** request the `INTERNET` permission and cannot connect to any server or third-party service.

## 3. Zero-Copy Photo Access
Folio does **not** request storage or media library permissions (`READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`). Photos are accessed exclusively through temporary, user-initiated URI grants provided by the Android Photo Picker or the Android Share Sheet. Folio never copies your photos to disk, disables disk caching, and clears in-memory image caches and URI references immediately when a viewing session ends.

## 4. Device Permissions Explained
- **Biometrics (`USE_BIOMETRIC`):** Used solely on-device via Android's system authentication prompt to verify the phone owner when exiting guest mode. Folio never accesses biometric data.
- **Device Administrator (`BIND_DEVICE_ADMIN` – `force-lock` only):** Optional. Used strictly to lock the device screen (`DevicePolicyManager.lockNow()`) if a guest attempts to exit the viewer or when the session timer expires. Folio does not request wipe, password-reset, or any other admin policies. You can disable it anytime via **Settings > Deactivate Device Admin**.
- **Do Not Disturb Access (`ACCESS_NOTIFICATION_POLICY`):** Optional. Used solely to temporarily suppress notification banners during an active guest session and automatically restore your previous Do Not Disturb settings afterward. Folio cannot read or access notification text or contents.

## 5. Local Preferences
App preferences (theme, timer duration, toggles, and optional salted PBKDF2 backup PIN hash) are stored strictly locally on your device with Android cloud backup disabled (`android:allowBackup="false"`).

## 6. Contact
If you have questions regarding this Privacy Policy, please open an issue in this repository.