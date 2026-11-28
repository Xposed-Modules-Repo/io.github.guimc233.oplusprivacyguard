# R8 Renamer: repackage and obfuscate internal classes/methods/fields
-repackageclasses 'o'
-allowaccessmodification

# libxposed API 102: allow R8 to obfuscate MainHook and rewrite META-INF/xposed/java_init.list
-dontwarn io.github.libxposed.annotation.**
-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}

# Shizuku private newProcess accessed via reflection for scope app force-stop
-keepclassmembers class rikka.shizuku.Shizuku {
    private static rikka.shizuku.ShizukuRemoteProcess newProcess(java.lang.String[], java.lang.String[], java.lang.String);
}
