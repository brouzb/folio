# Contributing to Folio

Contributions, OEM compatibility reports, and security improvements are welcome!

## Guidelines
1. **Preserve Core Principles:**
   - Never introduce `INTERNET` or broad storage permissions.
   - Keep image loading strictly zero-copy (no disk caching or photo duplication).
   - Keep Device Admin scoped exclusively to `<force-lock />`.
2. **Code Style:** Follow standard Kotlin & Jetpack Compose conventions and keep UI strings in `strings.xml`.
3. **Testing:** Before submitting a Pull Request, verify that both `./gradlew assembleDebug` and `./gradlew assembleRelease` succeed cleanly, and test lockdown behavior on a physical Android device when modifying `SessionGuard`, `GalleryActivity`, or `DndController`.