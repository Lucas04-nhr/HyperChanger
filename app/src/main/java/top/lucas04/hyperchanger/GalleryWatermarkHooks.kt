// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger

import android.content.SharedPreferences
import android.os.Build
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.function.Supplier
import java.io.File

internal class GalleryWatermarkHooks(
    private val module: XposedModule,
    private val preferences: Supplier<SharedPreferences?>,
) {
    private val installed = mutableSetOf<Method>()

    private fun enabled() = preferences.get()?.getBoolean(GalleryModuleConfig.KEY_GALLERY_ALL_WATERMARKS, true) == true

    @JvmOverloads
    fun installWatermarkHooks(loader: ClassLoader, isMediaEditor21043: Boolean = false) {
        if (!enabled()) return
        val identitySources = if (isMediaEditor21043) listOf("go0.b") else listOf("eo0.b")
        for (name in identitySources) optional("watermark-identity:$name") {
            val source = Class.forName(name, false, loader).getDeclaredMethod("a")
            val pair = source.returnType.getDeclaredConstructor(Any::class.java, Any::class.java)
            hook(source, "watermark-identity") { result, _, _ ->
                val model = customWatermarkModel()
                if (model.isBlank()) result
                else pair.newInstance(watermarkBrand(), nativeWatermarkSeries())
            }
        }
        // These methods update BOTH the logo image selector and model text.
        // Keep the native resource paths/colors; only pass the selected identity.
        val templateSelectors = if (isMediaEditor21043) listOf("om0.a" to "F")
            else listOf("mm0.a" to "F")
        for ((name, method) in templateSelectors) {
            optional("watermark-template:$name") {
                val target = Class.forName(name, false, loader).getDeclaredMethod(
                    method, String::class.java, String::class.java, Boolean::class.javaPrimitiveType,
                )
                synchronized(installed) {
                    if (target !in installed) {
                        module.hook(target).setPriority(XposedInterface.PRIORITY_HIGHEST)
                            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                            .setId("gallery:watermark-template:$name")
                            .intercept { chain ->
                                val args = runCatching {
                                    val model = customWatermarkModel()
                                    if (!enabled() || model.isBlank()) null else chain.args.toTypedArray().also {
                                        it[0] = watermarkBrand()
                                        it[1] = nativeWatermarkSeries()
                                    }
                                }.getOrNull()
                                if (args == null) chain.proceed() else chain.proceed(args)
                            }
                        installed.add(target)
                        log("Installed watermark-template: $target")
                    }
                }
            }
        }
        if (isMediaEditor21043) {
            optional("editor-watermark-model-view-2.10.43") {
                installWatermarkModelView(loader, "um0.l", "um0.h", "ml0.s0", "d", "getId", "editor-watermark-model-view-2.10.43")
            }
            return
        }
        optional("editor-watermark-model-view") {
            installWatermarkModelView(loader, "sm0.l", "sm0.h", "kl0.p0", "e", "getId", "editor-watermark-model-view")
        }
    }

    private val watermarkSuffixSlots = java.util.WeakHashMap<Any, Boolean>()
    private val watermarkLeicaSlots = java.util.WeakHashMap<Any, Boolean>()
    private val watermarkSuffixMargins = java.util.WeakHashMap<Any, Float>()

    private fun installWatermarkModelView(
        loader: ClassLoader, viewName: String, layoutName: String, translatorName: String,
        parseMethod: String, idMethod: String, hookId: String,
    ) {
        val view = Class.forName(viewName, false, loader)
        val update = view.getDeclaredMethod(
            "o", String::class.java, String::class.java,
            Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType,
        )
        val getId = view.getMethod(idMethod)
        val setText = view.getMethod("n", String::class.java)
        // B retains the original template format after @model=; A is text_upper.
        val format = view.getDeclaredField("B").apply { isAccessible = true }
        val uppercase = view.getDeclaredField("A").apply { isAccessible = true }
        val margin = view.getField("e")
        fun render(obj: Any) {
            if (!enabled()) return
            val selected = customWatermarkModel()
            if (selected.isBlank()) return
            val pattern = format.get(obj) as? String ?: return
            val brand = watermarkBrand()
            val text = splitGalleryWatermarkModel(
                watermarkSeries(), galleryWatermarkSuffixMask(preferences.get(), brand),
            )
            val separateSuffix = synchronized(watermarkSuffixSlots) { watermarkSuffixSlots[obj] == true }
            val rendered = renderGalleryWatermarkModel(pattern, brand, text, uppercase.getBoolean(obj), separateSuffix, synchronized(watermarkLeicaSlots) { watermarkLeicaSlots[obj] == true })
            if (pattern.contains("@{versionName}") && !pattern.contains("@{series}")) {
                synchronized(watermarkSuffixMargins) {
                    val original = watermarkSuffixMargins.getOrPut(obj) { margin.getFloat(obj) }
                    margin.setFloat(obj, if (text.suffix.isNotEmpty() && separateSuffix) maxOf(original, 8f) else original)
                }
            }
            // An empty suffix produces no native text/outline. Leave enable flags,
            // font references, rect_params and layout spacing owned by the template.
            setText.invoke(obj, rendered.ifBlank { "" })
            val id = getId.invoke(obj) as? String
            reportWatermark("$hookId:$id:$rendered", "Watermark text rendered: view=$hookId, id=$id, text=$rendered")
        }
        hook(update, hookId) { result, obj, _ ->
            if (obj != null) render(obj)
            result
        }
        // Resolve siblings only after the native parser has created the whole row.
        // Some editor templates contain versionName in BOTH model and suffix views.
        // Keep the original B format intact so live preference changes stay reversible.
        val layout = Class.forName(layoutName, false, loader)
        val children = layout.getDeclaredField("k").apply { isAccessible = true }
        val parse = layout.getDeclaredMethod(
            parseMethod, org.json.JSONObject::class.java, Class.forName(translatorName, false, loader),
        )
        synchronized(installed) {
            if (parse !in installed) {
                val translatorPath = Class.forName(translatorName, false, loader).declaredFields
                    .first { it.type == String::class.java }.apply { isAccessible = true }
                module.hook(parse).setId("gallery:$hookId-layout")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept { chain ->
                        var added = false
                        val modified = runCatching {
                            if (!enabled()) return@runCatching null
                            val selected = selectedWatermarkIdentity()
                            val split = splitGalleryWatermarkModel(selected.model, galleryWatermarkSuffixMask(preferences.get(), selected.brand))
                            if (!split.hasLeica) return@runCatching null
                            val directory = File(translatorPath.get(chain.getArg(1)) as String).parentFile?.canonicalFile ?: return@runCatching null
                            val app = Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null) as? android.app.Application
                                ?: return@runCatching null
                            val allowed = listOfNotNull(File(app.applicationInfo.dataDir), app.getExternalFilesDir(null))
                                .any { directory.path.startsWith(it.canonicalPath + File.separator) }
                            if (!allowed) return@runCatching null
                            val config = org.json.JSONObject(File(directory, "config.json").readText())
                            val row = chain.getArg(0) as org.json.JSONObject
                            val rows = row.optJSONArray("childViews") ?: return@runCatching null
                            val main = (0 until rows.length()).mapNotNull { rows.optJSONObject(it) }
                                .firstOrNull { it.optString("text").contains("@{series}") } ?: return@runCatching null
                            val font = config.optJSONObject("wmRes")?.optJSONObject("fonts")?.optJSONObject(main.optString("font_ref"))
                                ?: return@runCatching null
                            val size = font.optDouble("size", 30.0).toFloat().takeIf { it.isFinite() && it > 0f } ?: return@runCatching null
                            val color = font.optString("color", "@foreground=0")
                            val index = color.takeIf { it.startsWith("@foreground=") }?.substringAfter('=')?.toIntOrNull()
                            val backgrounds = config.optJSONObject("wmRes")?.optJSONArray("background")
                            if (index != null && (backgrounds == null || (0 until backgrounds.length()).any {
                                    index !in 0 until (backgrounds.optJSONObject(it)?.optJSONArray("foreground")?.length() ?: 0)
                                })) return@runCatching null
                            val changed = addGalleryLeicaSuffix(row, split.byLeica, size, color) ?: return@runCatching null
                            if (split.byLeica) GalleryWatermarkGlyph.materialize(directory)
                            chain.args.toTypedArray().also { it[0] = changed; added = true }
                        }.onFailure { log("$hookId by Leica layout: $it") }.getOrNull()
                        val result = if (modified == null) chain.proceed() else chain.proceed(modified)
                        runCatching {
                            if (!enabled()) return@runCatching
                            val models = (children.get(chain.thisObject) as? List<*>)?.filterNotNull()?.filter(view::isInstance).orEmpty()
                            val hasSuffix = models.any {
                                val pattern = format.get(it) as? String ?: ""
                                pattern.contains("@{versionName}") && !pattern.contains("@{series}")
                            }
                            synchronized(watermarkSuffixSlots) { models.forEach { watermarkSuffixSlots[it] = hasSuffix } }
                            synchronized(watermarkLeicaSlots) { models.forEach { watermarkLeicaSlots[it] = added } }
                            models.forEach(::render)
                        }.onFailure { log("$hookId layout rendering: $it") }
                        result
                    }
                installed.add(parse)
            }
        }
    }

    private val reportedWatermarks = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private fun reportWatermark(key: String, message: String) {
        if (reportedWatermarks.add(key)) log(message)
    }

    private fun selectedWatermarkIdentity() = resolveGalleryWatermarkIdentity(
        preferences.get()?.getString(GALLERY_WATERMARK_BRAND, "").orEmpty(),
        preferences.get()?.getString(GalleryModuleConfig.KEY_CUSTOM_WATERMARK_MODEL, "").orEmpty(),
        gallerySystemMarketName(), Build.BRAND,
    )
    // The stock image selector treats one exact Ultra identity as a full composite
    // logo. Our separate nodes own model + suffixes, so never select that composite.
    private fun nativeWatermarkSeries() = selectedWatermarkIdentity().model
        .replace(Regex("\\s+by\\s+Leica$", RegexOption.IGNORE_CASE), "")
    private fun customWatermarkModel() = selectedWatermarkIdentity().fullName
    private fun watermarkBrand() = selectedWatermarkIdentity().brand.uppercase(java.util.Locale.ROOT)
    private fun watermarkSeries() = selectedWatermarkIdentity().model

    private fun hook(method: Method, id: String, transform: (Any?, Any?, List<Any?>) -> Any?) {
        synchronized(installed) {
            if (method in installed) return
            check(!Modifier.isAbstract(method.modifiers)) { "Abstract watermark gate: $method" }
            method.isAccessible = true
            module.hook(method).setPriority(XposedInterface.PRIORITY_HIGHEST)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .setId("gallery:$id:${method.declaringClass.name}")
                .intercept { chain ->
                    val result = chain.proceed()
                    if (!enabled()) return@intercept result
                    // Installation/transform failure must not rerun the original.
                    runCatching { transform(result, chain.thisObject, chain.args) }
                        .onFailure { log("$id failed: ${it.javaClass.simpleName}") }.getOrDefault(result)
                }
            installed.add(method)
            log("Installed $id: ${method.toGenericString()}")
        }
    }

    private inline fun optional(id: String, block: () -> Unit) {
        runCatching(block).onFailure { log("$id unavailable: $it") }
    }

    private fun log(message: String) {
        HookModuleLogger.log(module, ModuleLog.INFO, "GalleryWatermark", message)
    }
}
