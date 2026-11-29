package io.github.guimc233.oplusprivacyguard.hooks.systemserver

import io.github.guimc233.oplusprivacyguard.HookContext
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Method

/**
 * Pure-reflection hooking helpers for `system_server` targets without loading DexKit.
 */
internal object SystemServerReflect {

    fun hookVoidMethods(
        ctx: HookContext,
        className: String,
        label: String,
        methodNames: Set<String>,
        paramCount: Int? = null,
    ) {
        hookMethodsByName(
            ctx = ctx,
            className = className,
            label = label,
            methodNames = methodNames,
            paramCount = paramCount,
            returnType = Void.TYPE,
        ) { method, chain ->
            ctx.notifyBlocked(
                "${ctx.packageName}#$label:${method.declaringClass.name}#${method.name}",
                "${method.declaringClass.simpleName}#${method.name} [$label] -> void",
                chain.args,
            )
            null
        }
    }

    fun hookConstantMethods(
        ctx: HookContext,
        className: String,
        label: String,
        methodNames: Set<String>,
        constant: Any?,
        paramCount: Int? = null,
        returnType: Class<*>? = null,
    ) {
        hookMethodsByName(
            ctx = ctx,
            className = className,
            label = label,
            methodNames = methodNames,
            paramCount = paramCount,
            returnType = returnType,
        ) { method, chain ->
            ctx.notifyBlocked(
                "${ctx.packageName}#$label:${method.declaringClass.name}#${method.name}",
                "${method.declaringClass.simpleName}#${method.name} [$label] -> $constant",
                chain.args,
            )
            constant
        }
    }

    fun hookMethodsByName(
        ctx: HookContext,
        className: String,
        label: String,
        methodNames: Set<String>,
        paramCount: Int? = null,
        returnType: Class<*>? = null,
        handle: (Method, XposedInterface.Chain) -> Any?,
    ) {
        val targets = runCatching {
            val clazz = Class.forName(className, false, ctx.classLoader)
            clazz.declaredMethods.filter { method ->
                !method.isSynthetic &&
                    !method.isBridge &&
                    method.name in methodNames &&
                    (paramCount == null || method.parameterCount == paramCount) &&
                    (returnType == null || method.returnType == returnType)
            }
        }.onFailure {
            ctx.logWarn("Class inspection failed [$label] $className")
        }.getOrNull() ?: return

        if (targets.isEmpty()) {
            ctx.logWarn("No methods matched [$label] on $className")
            return
        }

        var count = 0
        for (method in targets) {
            if (ctx.hookMethodDirect(label, method) { chain -> handle(method, chain) }) {
                count++
            }
        }
        ctx.logInfo("Hooked $count/${targets.size} method(s) [$label]")
    }
}
