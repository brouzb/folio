# Changelog

All notable changes to **Folio** will be documented in this file.

## [1.0.0] - 2026-12-27
### Added
- Zero-copy direct `content://` URI photo viewer supporting unlimited shared photos with constant low-RAM usage.
- Permissionless **Select Photos** launch via Android Photo Picker alongside Android Share Sheet support (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`).
- Multi-layer guest session guard: Screen Pinning, Device Admin (`force-lock` only), Back blocking, `FLAG_SECURE`, and configurable session countdown timer.
- Optional **Hide Notifications** shield using temporary Do Not Disturb with automatic state restoration (including crash recovery).
- Owner authentication via Biometrics / Device Credentials plus optional PBKDF2-hashed Backup PIN with lockout protection.
- One-tap **Deactivate Device Admin** inside Settings for hassle-free uninstalls.
- Dark, Light, and System themes with Jetpack Compose Material 3 UI.
- Full Android 16 (API 36) target and compile SDK compliance.