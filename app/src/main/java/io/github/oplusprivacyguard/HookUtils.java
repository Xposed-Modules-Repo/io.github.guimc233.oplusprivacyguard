package io.github.oplusprivacyguard;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * Shared reflection and throttled logging helpers for package hooks.
 */
public final class HookUtils {

    private static final String TAG = "OplusPrivacyGuard";
    private static final ConcurrentHashMap<String, AtomicInteger> HIT_COUNTS = new ConcurrentHashMap<>();

    private HookUtils() {
    }

    public static void log(String message) {
        XposedBridge.log("[" + TAG + "] " + message);
    }

    private static void logHit(String key, String detail) {
        AtomicInteger counter = HIT_COUNTS.get(key);
        if (counter == null) {
            AtomicInteger created = new AtomicInteger(0);
            AtomicInteger existing = HIT_COUNTS.putIfAbsent(key, created);
            counter = existing != null ? existing : created;
        }
        int n = counter.incrementAndGet();
        if (n <= 3 || n % 50 == 0) {
            log("Blocked (" + n + "): " + detail);
        }
    }

    public static void replaceAllWithNull(ClassLoader cl, String className, String... methodNames) {
        replaceAllWithConstant(cl, className, null, methodNames);
    }

    public static void replaceAllWithConstant(
            ClassLoader cl,
            String className,
            final Object constant,
            String... methodNames
    ) {
        if (cl == null || className == null || methodNames == null) {
            return;
        }
        try {
            Class<?> clazz = XposedHelpers.findClassIfExists(className, cl);
            if (clazz == null) {
                log("Class not found (skip): " + className);
                return;
            }
            for (final String methodName : methodNames) {
                try {
                    final String key = className + "#" + methodName;
                    Set<XC_MethodHook.Unhook> unhooks = XposedBridge.hookAllMethods(
                            clazz,
                            methodName,
                            new XC_MethodReplacement() {
                                @Override
                                protected Object replaceHookedMethod(MethodHookParam param) {
                                    logHit(key, key + " -> " + String.valueOf(constant));
                                    return constant;
                                }
                            }
                    );
                    if (unhooks == null || unhooks.isEmpty()) {
                        log("No methods matched (skip): " + key);
                    }
                } catch (Throwable t) {
                    log("Hook failed on " + className + "#" + methodName + ": " + t);
                }
            }
        } catch (Throwable t) {
            log("Find class failed for " + className + ": " + t);
        }
    }

    public static void replaceMethodsBySignature(
            ClassLoader cl,
            String className,
            Class<?> returnType,
            Class<?>[] paramTypes,
            final Object constant,
            final String label
    ) {
        if (cl == null || className == null || paramTypes == null) {
            return;
        }
        try {
            Class<?> clazz = XposedHelpers.findClassIfExists(className, cl);
            if (clazz == null) {
                log("Class not found (skip): " + className);
                return;
            }
            int hooked = 0;
            for (final Method method : clazz.getDeclaredMethods()) {
                try {
                    if (returnType != null && !returnType.equals(method.getReturnType())) {
                        continue;
                    }
                    if (!Arrays.equals(method.getParameterTypes(), paramTypes)) {
                        continue;
                    }
                    final String key = className + "#" + label + ":" + method.getName();
                    XposedBridge.hookMethod(
                            method,
                            new XC_MethodReplacement() {
                                @Override
                                protected Object replaceHookedMethod(MethodHookParam param) {
                                    logHit(key, className + "#" + method.getName() + " [" + label + "] -> " + String.valueOf(constant));
                                    return constant;
                                }
                            }
                    );
                    hooked++;
                } catch (Throwable t) {
                    log("Hook failed on " + className + "#" + method.getName() + ": " + t);
                }
            }
            if (hooked == 0) {
                log("No methods matched signature [" + label + "] in " + className);
            }
        } catch (Throwable t) {
            log("Signature scan failed for " + className + ": " + t);
        }
    }
}
