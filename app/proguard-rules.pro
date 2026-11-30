# Reglas ProGuard para YouTube Feed Manager
-keep class com.ytfeedmanager.app.data.local.** { *; }
-keepclassmembers class * {
    @androidx.room.Entity *;
}
