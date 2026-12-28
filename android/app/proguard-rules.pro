# Project-specific ProGuard rules for OpenCode Go for Android.
# Glance, WorkManager and kotlinx.serialization ship their own consumer rules.

# Tink (via security-crypto) references optional annotation types at compile time only.
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

# Glance instantiates ActionCallback classes via reflection; keep the no-arg constructor.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { public <init>(); }
