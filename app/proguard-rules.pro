# R8 / ProGuard rules for Folio

# Keep DeviceAdminReceiver registered in AndroidManifest.xml
-keep class com.folio.app.core.lock.GuestDeviceAdminReceiver { *; }

# Keep enum reflection used by SettingsRepository (ThemePreference.valueOf)
-keepclassmembers enum com.folio.app.data.ThemePreference {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# AndroidX Biometric, DataStore, Lifecycle, Compose, and Coil provide
# their own consumer ProGuard rules inside their AAR artifacts.
# Strip verbose/debug logging calls in release builds to avoid any data leakage.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}