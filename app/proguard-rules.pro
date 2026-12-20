-dontwarn io.github.libxposed.api.**
-dontwarn io.github.libxposed.service.**
-dontwarn sun.misc.Unsafe

-adaptresourcefilecontents META-INF/xposed/java_init.list

-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep @interface io.github.shintokosei.opusetta.ScncLicenseGuard { *; }
-keep class io.github.shintokosei.opusetta.LicenseNotice { *; }
-keep,allowobfuscation,allowoptimization @io.github.shintokosei.opusetta.ScncLicenseGuard class *

-keep public class io.github.shintokosei.opusetta.hook.ModuleHook {
    public <init>();
    public void onPackageReady(...);
    public boolean onHotReloading(...);
    public void onHotReloaded(...);
}
-keep public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}
-keep class io.github.libxposed.service.XposedProvider { *; }
-keep class io.github.libxposed.service.HookedProcess { *; }
-keep class io.github.libxposed.service.HookedProcess$* { *; }
-keep class io.github.libxposed.service.IXposedService { *; }
-keep class io.github.libxposed.service.IXposedService$** { *; }
-keep class io.github.libxposed.service.IXposedScopeCallback { *; }
-keep class io.github.libxposed.service.IXposedScopeCallback$** { *; }
-keep class io.github.libxposed.service.IHotReloadCallback { *; }
-keep class io.github.libxposed.service.IHotReloadCallback$** { *; }
