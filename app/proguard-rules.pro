# مبهم‌سازی و بهینه‌سازی R8 برای جلوگیری از مهندسی معکوس نسخه انتشار (Release)
-optimizationpasses 3
-allowaccessmodification
-repackageclasses 'o'
-renamesourcefileattribute SourceFile

# حذف کامل لاگ‌های دیباگ و اطلاعات داخلی در نسخه Release
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
    public static int e(...);
}

# حفظ کلاس‌های پایگاه داده Room، مدل‌ها، enumها و سرویس‌های ضروری در R8
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.Dao *;
}
-keep class com.example.data.db.** { *; }
-keep class com.example.data.model.** { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class com.example.ParrotYarApp { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.notifications.ReminderReceiver { *; }
-keep class com.example.notifications.ReminderBootAndTimeReceiver { *; }
-keep class com.example.security.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
