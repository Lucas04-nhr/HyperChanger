// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.app.Application
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.query.FindMethod
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.query.matchers.MethodMatcher
import java.lang.reflect.Modifier
import java.util.function.BooleanSupplier

internal class Camera67LeicaUiHooks(
    private val module: XposedModule,
    private val enabled: BooleanSupplier,
) {
    private data class Gate(val owner: String, val name: String)

    private var gate: Gate? = null
    private var finished = false
    private var pending: XposedInterface.HookHandle? = null

    @Synchronized
    fun install(apk: String, loader: ClassLoader) {
        if (finished || !enabled.getAsBoolean()) return
        runCatching {
            val target = gate ?: resolve(apk).also { gate = it }
            val owner = try {
                Class.forName(target.owner, false, loader)
            } catch (_: ClassNotFoundException) {
                if (pending == null) awaitApplication(loader, apk)
                return
            }
            val method = owner.getDeclaredMethod(target.name)
            check(Modifier.isStatic(method.modifiers) && method.returnType == Boolean::class.javaPrimitiveType)
            module.hook(method).setPriority(XposedInterface.PRIORITY_HIGHEST)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .setId("camera67:leica-ui")
                .intercept { chain -> if (enabled.getAsBoolean()) true else chain.proceed() }
            finished = true
            HookModuleLogger.log(module, ModuleLog.INFO, "LeicaUnlocker", "Camera 6.7 Leica UI: $method")
        }.onFailure {
            finished = true
            HookModuleLogger.log(module, ModuleLog.WARN, "LeicaUnlocker", "Camera 6.7 Leica UI unavailable", it)
        }
        clearPending()
    }

    private fun clearPending() {
        runCatching { pending?.unhook() }.onFailure {
            HookModuleLogger.log(module, ModuleLog.WARN, "LeicaUnlocker", "Cannot remove camera loader callback", it)
        }
        pending = null
    }

    @Synchronized
    private fun applicationReady(apk: String, app: Application) {
        install(apk, app.classLoader)
        if (!finished) {
            finished = true
            clearPending()
            HookModuleLogger.log(module, ModuleLog.WARN, "LeicaUnlocker",
                "Camera 6.7 Leica UI gate unavailable in application loader: $gate")
        }
    }

    // CameraAppImpl (classes.dex) directly uses the classes4.dex feature owner in onCreate.
    private fun awaitApplication(loader: ClassLoader, apk: String) {
        val app = Class.forName("com.android.camera.CameraAppImpl", false, loader)
        pending = module.hook(app.getDeclaredMethod("onCreate"))
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .setId("camera67:leica-ui-loader").intercept { chain ->
                applicationReady(apk, chain.thisObject as Application)
                chain.proceed()
            }
    }

    private fun resolve(apk: String): Gate {
        System.loadLibrary("dexkit")
        val bridge = DexKitBridge.create(apk)
        try {
            val matches = bridge.findMethod(FindMethod.create().matcher(
                MethodMatcher.create().paramCount(0).returnType(Boolean::class.javaPrimitiveType!!)
                    .addUsingString("LCC", StringMatchType.Equals)
                    .addInvoke("Ljava/lang/String;->equals(Ljava/lang/Object;)Z"),
            )).filter { method ->
                val fields = method.usingFields.map { it.field }
                Modifier.isStatic(method.modifiers) && fields.size == 2 &&
                    fields.map { it.typeName }.toSet() == setOf("java.lang.String", "boolean") &&
                    fields[0].className == fields[1].className
            }
            val match = matches.singleOrNull() ?: error("Expected one LCC theme gate, found ${matches.size}")
            return Gate(match.className, match.name)
        } finally {
            bridge.close()
        }
    }
}
