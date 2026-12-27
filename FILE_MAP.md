# Folio — Project File Map

Comprehensive mapping of all source files in the project, their responsibilities, and where to make future modifications.

---

## 1. Quick Change Guide

| I want to change... | Edit this file |
|---|---|
| **App colors & theme palette** | `app/src/main/java/com/folio/app/ui/theme/Color.kt` |
| **Typography & font scaling** | `app/src/main/java/com/folio/app/ui/theme/Type.kt` |
| **Card / button corner radii** | `app/src/main/java/com/folio/app/ui/theme/Shape.kt` |
| **App icon (vector / adaptive)** | `app/src/main/res/drawable/ic_launcher_foreground.xml` and `ic_launcher_monochrome.xml` |
| **Icon background color** | `app/src/main/res/values/colors.xml` (`ic_launcher_background`) |
| **Lock behavior & lockdown trigger** | `app/src/main/java/com/folio/app/core/session/SessionGuard.kt` & `core/lock/ScreenLocker.kt` |
| **Screen pinning logic** | `app/src/main/java/com/folio/app/core/lock/PinningController.kt` |
| **Device Admin policy** | `app/src/main/res/xml/device_admin.xml` & `core/lock/GuestDeviceAdminReceiver.kt` |
| **Owner exit authentication (biometric / PIN)** | `app/src/main/java/com/folio/app/core/auth/OwnerAuthenticator.kt` & `PinStore.kt` |
| **Countdown timer duration & ticking** | `app/src/main/java/com/folio/app/core/session/SessionTimer.kt` |
| **Photo import & downscaling logic** | `app/src/main/java/com/folio/app/core/storage/ImageImporter.kt` |
| **Session photo storage / deletion** | `app/src/main/java/com/folio/app/core/storage/SessionStorage.kt` |
| **DataStore preferences & settings keys** | `app/src/main/java/com/folio/app/data/SettingsRepository.kt` & `SettingsModel.kt` |
| **Gallery viewer UI & gestures (zoom/pan)** | `app/src/main/java/com/folio/app/ui/gallery/GalleryScreen.kt` & `ZoomableImage.kt` |
| **HUD overlays & page indicator pill** | `app/src/main/java/com/folio/app/ui/gallery/GalleryOverlay.kt` & `ui/components/PagePill.kt` |
| **Home screen UI & diagnostics** | `app/src/main/java/com/folio/app/ui/home/HomeScreen.kt` & `HomeViewModel.kt` |
| **Security setup & onboarding checklist** | `app/src/main/java/com/folio/app/ui/onboarding/OnboardingScreen.kt` |
| **Settings screen options & slider** | `app/src/main/java/com/folio/app/ui/settings/SettingsScreen.kt` & `SettingsViewModel.kt` |
| **String resources & labels** | `app/src/main/res/values/strings.xml` |
| **Manifest, activities & permissions** | `app/src/main/AndroidManifest.xml` |
| **Dependencies & Gradle versions** | `gradle/libs.versions.toml` & `app/build.gradle.kts` |

---

## 2. Complete File Directory

### Root & Build Configuration
- `build.gradle.kts`: Root Gradle build configuration with plugin aliases.
- `settings.gradle.kts`: Plugin management, dependency repositories, and root project definition (`Folio`).
- `gradle.properties`: JVM arguments, AndroidX flags, and daemon network configuration.
- `gradle/libs.versions.toml`: Centralized Gradle Version Catalog for dependencies and plugins.
- `app/build.gradle.kts`: Android application build configuration, targetSdk 35, minSdk 24, Compose, R8 shrink rules, and dependencies.
- `app/proguard-rules.pro`: Optimization and keep rules for R8 release builds.

### Application & Activity Entry Points
- `app/src/main/java/com/folio/app/FolioApp.kt`: Application class initializing Coil cache limits and cleaning up stale sessions on startup.
- `app/src/main/java/com/folio/app/MainActivity.kt`: Hosts the main Navigation-Compose graph (Home, Settings, Onboarding) and applies theme dynamically.
- `app/src/main/java/com/folio/app/ShareReceiverActivity.kt`: Translucent share target handling `ACTION_SEND` and `ACTION_SEND_MULTIPLE`, copying images, and launching viewer.
- `app/src/main/java/com/folio/app/GalleryActivity.kt`: Full-screen locked viewer host enforcing `FLAG_SECURE`, `FLAG_KEEP_SCREEN_ON`, session guard, and owner exit.

### Core Architecture (`com.folio.app.core`)

#### `core/auth/`
- `OwnerAuthenticator.kt`: Manages `BiometricPrompt` with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL`, API 24-29 device credential fallback, and in-app PIN fallback.
- `PinStore.kt`: Handles PBKDF2 with salt hashing (12,000 iterations) and verification for the in-app backup PIN.

#### `core/lock/`
- `GuestDeviceAdminReceiver.kt`: `DeviceAdminReceiver` declaring strictly force-lock permissions.
- `ScreenLocker.kt`: Executes `DevicePolicyManager.lockNow()`, checks admin status, and creates the admin activation intent.
- `PinningController.kt`: Handles `startLockTask()`, `stopLockTask()`, checks lock task mode, and opens system security settings.

#### `core/session/`
- `SessionGuard.kt`: Watchdog monitoring `onStop()`, user exit attempts, and timeouts to trigger immediate device lockdown and image wiping.
- `SessionTimer.kt`: Lifecycle-bound coroutine countdown timer emitting remaining time every second.
- `SessionManager.kt`: In-memory metadata manager querying session image files.

#### `core/storage/`
- `ImageImporter.kt`: Extracts URIs from intents, reads EXIF orientation, and downscales images to longest side ≤ 2048px into private storage.
- `SessionStorage.kt`: Handles session directory creation (`filesDir/session/`), file retrieval, and atomic session wiping.

### Data Layer (`com.folio.app.data`)
- `SettingsModel.kt`: Preferences data classes and `ThemePreference` enum (`DARK`, `LIGHT`, `SYSTEM`).
- `SettingsRepository.kt`: Jetpack DataStore implementation persisting preferences reactively.

### User Interface (`com.folio.app.ui`)

#### `ui/theme/`
- `Color.kt`: Light and dark color palettes adhering to iOS system colors.
- `Type.kt`: Typography specifications using system Roboto with iOS weight hierarchy.
- `Shape.kt`: Inset card corners, pill shapes, and button radii.
- `Theme.kt`: Material3 theme providing light/dark switching and `LocalExtendedColors`.

#### `ui/components/`
- `IosCard.kt`: Inset grouped card container.
- `IosSwitch.kt`: Smooth spring-animated iOS toggle switch.
- `IosSlider.kt`: Smooth slider with live value readout.
- `LargeTitle.kt`: Bold iOS-styled large navigation title header.
- `PagePill.kt`: Translucent photo counter badge ("3 of 12") and countdown timer.
- `StatusRow.kt`: Inset grouped list item with icons, status checkmarks, and chevrons.

#### `ui/home/`
- `HomeScreen.kt`: Home landing screen displaying security status, how it works guide, and settings entry.
- `HomeViewModel.kt`: Emits security readiness state (Admin, Pinning, Screen Lock).

#### `ui/onboarding/`
- `OnboardingScreen.kt`: Step-by-step checklist for configuring Device Admin, App Pinning, and Screen Lock.
- `SetupStepCard.kt`: Individual onboarding card with status indicators and action buttons.

#### `ui/settings/`
- `SettingsScreen.kt`: Grouped preferences for theme, timer slider, screenshot blocking, and backup PIN.
- `SettingsComponents.kt`: Section headers and theme selection rows.
- `PinSetupDialog.kt`: Secure numeric PIN creation and confirmation dialog.
- `SettingsViewModel.kt`: ViewModel exposing settings StateFlow and mutation methods.

#### `ui/gallery/`
- `GalleryScreen.kt`: Locked HorizontalPager viewer with auto-hiding HUD controls.
- `ZoomableImage.kt`: Pinch-to-zoom, double-tap zoom, and panning with gesture pass-through at 1x.
- `GalleryOverlay.kt`: Floating overlay with exit lock button and admin warning banner.

### Resources (`app/src/main/res/`)
- `drawable/ic_launcher_foreground.xml`: Adaptive icon foreground (gallery frame with keyhole & sun).
- `drawable/ic_launcher_monochrome.xml`: Themed icon monochrome vector for Android 13+.
- `mipmap-anydpi-v26/ic_launcher.xml` & `ic_launcher_round.xml`: Adaptive icon definition.
- `mipmap-*/ic_launcher.png` & `ic_launcher_round.png`: Legacy raster mipmaps (mdpi to xxxhdpi) for API 24-25.
- `values/colors.xml`: Primary brand background color `#1D4ED8`.
- `values/strings.xml`: 100% US English strings with friendly American phrasing.
- `values/themes.xml`: Activity window themes and translucent overlay style.
- `xml/device_admin.xml`: Security policy requesting only `<force-lock/>`.
