// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger;

import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.libxposed.api.XposedModule;

public final class GalleryModule extends XposedModule {
    private static final String TAG = "Gallery";
    private volatile SharedPreferences preferences;
    private final GalleryWatermarkHooks watermarkHooks = new GalleryWatermarkHooks(this, () -> preferences);
    private final MediaEditorHooks mediaEditorHooks = new MediaEditorHooks(this, () -> preferences);
    /** Gallery class loaders are not safe to hook while ActivityThread is binding. */
    private volatile boolean galleryWatermarkHooksScheduled;
    private final Set<Class<?>> galleryWatermarkManagers = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryWatermarkCapabilityClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryWatermarkUsageClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryWatermarkRestrictionClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryModernWatermarkClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryModernCapabilityClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryWatermarkFragmentClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryAiUnlockClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryAiProviderClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryLimitationPredicateClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryWatermarkFilterClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryWatermarkSupportedListClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryCloudWatermarkMakerClasses = ConcurrentHashMap.newKeySet();
    /** MediaEditor watermark EXIF/parameter validators (o80.j in 2.10.40). */
    private final Set<Class<?>> galleryWatermarkExifClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryWatermarkDataLoaderClasses = ConcurrentHashMap.newKeySet();
    private final Set<Class<?>> galleryWatermarkAvailabilityClasses = ConcurrentHashMap.newKeySet();
    /** Cloud watermark config filter (version/device/time restrictions). */
    private final Set<Class<?>> galleryWatermarkConfigFilterClasses = ConcurrentHashMap.newKeySet();
    /** Final per-item parameter/device restriction result (w60.x0). */
    private final Set<Class<?>> galleryWatermarkSelectionRestrictionClasses = ConcurrentHashMap.newKeySet();
    /** New 2.10.40 capability/brand gate (p382nt.C11802a). */
    private final Set<Class<?>> galleryWatermarkBrandCapabilityClasses = ConcurrentHashMap.newKeySet();
    /** Classes found by structural watermark signatures (survives obfuscation/package moves). */
    private final Set<Class<?>> galleryGenericWatermarkClasses = ConcurrentHashMap.newKeySet();
    /** Device capability helpers used by the watermark catalog. */
    private final Set<Class<?>> galleryWatermarkDeviceClasses = ConcurrentHashMap.newKeySet();
    /** Additional device predicates used by the 2.10.40 watermark feature dex. */
    private final Set<Class<?>> galleryWatermarkDevicePredicateClasses = ConcurrentHashMap.newKeySet();
    /** Per-item kl0 predicates (version/device/region filters) in newer dexes. */
    private final Set<Class<?>> galleryWatermarkItemPredicateClasses = ConcurrentHashMap.newKeySet();
    /** k0.g() may run before the feature-dex predicate hooks are installed. */
    private final Set<Class<?>> galleryWatermarkInitClasses = ConcurrentHashMap.newKeySet();
    private volatile boolean galleryWatermarkClassLoadHookInstalled;
    private volatile boolean galleryWatermarkJsonHookInstalled;

    @Override
    public void onModuleLoaded(@NonNull ModuleLoadedParam param) {
        String process = param.getProcessName();
        int suffix = process.indexOf(':');
        if (!GalleryModuleConfig.isGalleryPackage(suffix < 0 ? process : process.substring(0, suffix))) {
            detach();
            return;
        }
        try {
            preferences = getRemotePreferences("settings");
        } catch (RuntimeException error) {
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Gallery preferences unavailable", error);
        }
    }

    @Override
    public void onPackageLoaded(@NonNull PackageLoadedParam param) {
        if (!HookModuleSafety.enter(this, param.getPackageName())) return;
        if (preferences == null || !GalleryModuleConfig.isGalleryPackage(param.getPackageName())) return;
        install(param.getApplicationInfo(), param.getDefaultClassLoader());
    }

    @Override
    public void onPackageReady(@NonNull PackageReadyParam param) {
        if (!HookModuleSafety.enter(this, param.getPackageName())) return;
        if (preferences == null || !GalleryModuleConfig.isGalleryPackage(param.getPackageName())) return;
        install(param.getApplicationInfo(), param.getClassLoader());
    }

    private void install(android.content.pm.ApplicationInfo info, ClassLoader loader) {
        if (!OsCompatibility.areHooksAllowed()) return;
        if (MediaEditorHooks.matches(info)) {
            if (watermarksEnabled()) watermarkHooks.installWatermarkHooks(loader, true);
            mediaEditorHooks.install(loader);
        } else if (watermarksEnabled() || paletteEnabled()) {
            installGalleryWatermarkHooksForChain(loader);
        }
    }

    private boolean watermarksEnabled() {
        return preferences.getBoolean(GalleryModuleConfig.KEY_GALLERY_ALL_WATERMARKS, true);
    }

    private boolean paletteEnabled() {
        return preferences.getBoolean(GalleryModuleConfig.KEY_GALLERY_PALETTE_UNLOCKED, false);
    }

    private void installGalleryWatermarkHooks(ClassLoader classLoader) {
        if (paletteEnabled()) installGalleryAiUnlockHooks(classLoader);
        if (!watermarksEnabled()) return;
        watermarkHooks.installWatermarkHooks(classLoader);
        installGalleryWatermarkExifBypass(classLoader);
        installGalleryWatermarkDeviceBypass(classLoader);
        // The catalog is assembled lazily in a feature dex. These hooks
        // only set the manager's own skip-filter flag and preserve all
        // original return values, so they are safe during UI layout.
        installGalleryWatermarkFilterBypass(classLoader);
        installGalleryWatermarkInitBypass(classLoader);
        installCloudWatermarkMakerBypass(classLoader);
        installGalleryWatermarkDataLoaderHook(classLoader);
        installGalleryWatermarkAvailabilityHook(classLoader);
        installGalleryWatermarkBrandCapabilityHook(classLoader);
        installGalleryWatermarkItemPredicateHooks(classLoader);
        installGalleryWatermarkConfigFilterHook(classLoader);
        installGalleryWatermarkSelectionRestrictionHook(classLoader);
        installGalleryWatermarkJsonLimitationHook();
    }

    /**
     * Bypass the photo-parameter checks introduced in MediaEditor 2.10.40.
     * o80.j.x/y validate EXIF fields and o80.j.a is the aggregate validator
     * that produces the "未识别到拍摄参数" error for ordinary images.
     */
    private boolean installGalleryWatermarkExifBypass(ClassLoader classLoader) {
        try {
            Class<?> validator = Class.forName("o80.j", false, classLoader);
            if (!galleryWatermarkExifClasses.add(validator)) {
                return true;
            }
            int installed = 0;
            for (Method candidate : validator.getDeclaredMethods()) {
                String name = candidate.getName();
                Class<?> returnType = candidate.getReturnType();
                if (!isBooleanReturn(returnType)) {
                    continue;
                }
                int count = candidate.getParameterCount();
                // 2.10.40.4.8 is emitted by JADX as m17672x/m17673y and
                // m17674a, while the runtime DEX names may still be x/y/a.
                // Match both forms and keep the final aggregate validator
                // open so images without Leica EXIF remain usable.
                if (("x".equals(name) || "y".equals(name)
                        || "m17672x".equals(name) || "m17673y".equals(name)) && count == 1
                        && Modifier.isStatic(candidate.getModifiers())) {
                    candidate.setAccessible(true);
                    hook(candidate)
                            .setPriority(PRIORITY_HIGHEST)
                            .setId("gallery_watermark_exif_" + name)
                            .intercept(chain -> watermarksEnabled()
                                    ? Boolean.TRUE : chain.proceed());
                    installed++;
                } else if (("a".equals(name) || "m17674a".equals(name)) && count == 2
                        && !Modifier.isStatic(candidate.getModifiers())) {
                    candidate.setAccessible(true);
                    hook(candidate)
                            .setPriority(PRIORITY_HIGHEST)
                            .setId("gallery_watermark_param_validator")
                            .intercept(chain -> watermarksEnabled()
                                    ? Boolean.TRUE : chain.proceed());
                    installed++;
                }
            }
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark EXIF bypass installed: " + installed);
            return installed > 0;
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (RuntimeException | LinkageError error) {
            galleryWatermarkExifClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark EXIF bypass", error);
            return false;
        }
    }

    /** bv0.a.i()/m3791i() is the explicit lhasa device capability gate. */
    private boolean installGalleryWatermarkDeviceBypass(ClassLoader classLoader) {
        try {
            Class<?> device = Class.forName("bv0.a", false, classLoader);
            if (!galleryWatermarkDeviceClasses.add(device)) {
                return true;
            }
            Method isLhasa = null;
            for (String name : new String[]{"i", "m3791i"}) {
                try {
                    Method candidate = device.getDeclaredMethod(name);
                    if (Modifier.isStatic(candidate.getModifiers())
                            && candidate.getParameterCount() == 0
                            && isBooleanReturn(candidate.getReturnType())) {
                        isLhasa = candidate;
                        break;
                    }
                } catch (NoSuchMethodException ignored) {
                    // Try the JADX-generated name below.
                }
            }
            if (isLhasa == null) {
                return false;
            }
            isLhasa.setAccessible(true);
            hook(isLhasa)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_watermark_device_lhasa")
                    .intercept(chain -> watermarksEnabled()
                            ? Boolean.TRUE : chain.proceed());
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark device capability bypass installed");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (RuntimeException | LinkageError error) {
            galleryWatermarkDeviceClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark device bypass", error);
            return false;
        }
    }

    /**
     * C11802a is the 2.10.40 feature-dex capability table.  Its methods are
     * static boolean predicates, and several of them are consulted before any
     * catalog item is created.  Keep the original class and resources intact,
     * but expose every category when the explicit all-watermarks option is on.
     */
    private boolean installGalleryWatermarkBrandCapabilityHook(ClassLoader classLoader) {
        try {
            Class<?> capability = resolveFirstClass(classLoader, "p382nt.C11802a", "nt.a");
            if (!galleryWatermarkBrandCapabilityClasses.add(capability)) {
                return true;
            }
            int installed = 0;
            for (Method method : capability.getDeclaredMethods()) {
                if (!Modifier.isStatic(method.getModifiers())
                        || method.getParameterCount() > 1
                        || !isBooleanReturn(method.getReturnType())) {
                    continue;
                }
                // The one-argument variants receive the EXIF parameter object;
                // zero-argument variants are brand/device capability checks.
                if (method.getParameterCount() == 1
                        && !method.getParameterTypes()[0].getName().contains("C12495b")
                        && !method.getParameterTypes()[0].getName().contains("pc.b")) {
                    continue;
                }
                method.setAccessible(true);
                hook(method)
                        .setPriority(PRIORITY_HIGHEST)
                        .setId("gallery_watermark_brand_capability_" + method.getName())
                        .intercept(chain -> watermarksEnabled()
                                ? Boolean.TRUE : chain.proceed());
                installed++;
            }
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark brand capability hooks installed: " + installed);
            return installed > 0;
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (RuntimeException | LinkageError error) {
            galleryWatermarkBrandCapabilityClasses.removeIf(
                    type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark brand capability hooks", error);
            return false;
        }
    }

    /** Install per-item version/device/region predicates, including renamed
     * Kotlin lambda classes in future feature dexes. */
    private boolean installGalleryWatermarkItemPredicateHooks(ClassLoader classLoader) {
        String[] names = {
                "kl0.C9119a0", "kl0.C9146o", "kl0.C9154s", "kl0.C9156t",
                "kl0.C9157u", "kl0.C9158v", "kl0.C9159w", "kl0.C9160x",
                "kl0.C9161y", "kl0.C9162z", "kl0.t", "kl0.u", "kl0.v",
                "kl0.w", "kl0.x", "kl0.y", "kl0.z", "kl0.a0"
        };
        int installed = 0;
        for (String name : names) {
            try {
                if (installGalleryWatermarkItemPredicateHook(
                        Class.forName(name, false, classLoader))) {
                    installed++;
                }
            } catch (ClassNotFoundException ignored) {
                // Feature classes are loaded lazily and are handled by the
                // class-load observer below.
            }
        }
        if (installed > 0) {
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark item predicate hooks installed: " + installed);
        }
        return installed > 0;
    }

    private boolean installGalleryWatermarkItemPredicateHook(Class<?> type) {
        if (type == null || !type.getName().startsWith("kl0.")
                || !galleryWatermarkItemPredicateClasses.add(type)) {
            return false;
        }
        int count = 0;
        try {
            for (Class<?> current = type; current != null; current = current.getSuperclass()) {
                for (Method method : current.getDeclaredMethods()) {
                    if (!isBooleanReturn(method.getReturnType()) || method.getParameterCount() != 1) {
                        continue;
                    }
                    String parameterName = method.getParameterTypes()[0].getName();
                    if (!(parameterName.startsWith("com.xiaomi.cam.watermark.")
                            || parameterName.endsWith("C4104a"))) {
                        continue;
                    }
                    method.setAccessible(true);
                    hook(method)
                            .setPriority(PRIORITY_HIGHEST)
                            .setId("gallery_watermark_item_predicate_"
                                    + type.getName().replace('.', '_') + "_" + method.getName())
                            .intercept(chain -> watermarksEnabled()
                                    ? Boolean.FALSE : chain.proceed());
                    count++;
                }
            }
            if (count == 0) {
                galleryWatermarkItemPredicateClasses.remove(type);
            }
            return count > 0;
        } catch (RuntimeException | LinkageError error) {
            galleryWatermarkItemPredicateClasses.remove(type);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install watermark item predicate hook: " + type, error);
            return false;
        }
    }

    private void installGalleryAiUnlockHooks(ClassLoader classLoader) {
        installGalleryAiGateHooks(classLoader);
        try {
            Class<?> provider = Class.forName("com.miui.mediaeditor.provider.AiActionProvider", false, classLoader);
            if (!galleryAiProviderClasses.add(provider)) return;
            for (String name : new String[]{"m7213a", "a"}) {
                try {
                    Method actionSupport = provider.getDeclaredMethod(name, String.class);
                    actionSupport.setAccessible(true);
                    hook(actionSupport)
                            .setPriority(PRIORITY_HIGHEST)
                            .setId("gallery_ai_action_support_" + name)
                            .intercept(chain -> paletteEnabled() && isAiAction(chain.getArg(0))
                                    ? Boolean.TRUE : chain.proceed());
                    return;
                } catch (NoSuchMethodException ignored) {
                    // Try the other known name.
                }
            }
        } catch (ClassNotFoundException ignored) {
            // The provider may be loaded from the feature dex later.
        } catch (RuntimeException | LinkageError error) {
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery AI provider hook", error);
        }
    }

    private boolean isAiAction(Object value) {
        if (!(value instanceof String action)) {
            return false;
        }
        return action.contains("/photo/auto-beauty]")
                || action.contains("/photo/face-beauty]")
                || action.contains("/photo/face-beauty-acne]")
                || action.contains("/photo/face-beauty-skin]")
                || action.contains("/photo/face-shape]")
                || action.contains("/photo/face-shape-extra]")
                || action.contains("/photo/body-beauty]")
                || action.contains("/photo/body-beauty-slim]")
                || action.contains("/photo/body-beauty-extra]")
                || action.contains("/photo/virtualization-portrait]")
                || action.contains("/photo/magic-sky]")
                || action.contains("/photo/reflection-eliminate]")
                || action.contains("/photo/super-portrait]")
                || action.contains("/photo/image-quality-restoration]")
                || action.contains("/photo/ai-cloud-function]")
                || action.contains("/photo/ai-cloud-function-super-editor]")
                || action.contains("/photo/hsl]")
                || action.contains("/photo/enhance]")
                || action.contains("/photo/de-noise]")
                || action.contains("/photo/posterize]")
                || action.contains("/photo/enhance-extra]")
                || action.contains("/photo/beautification]");
    }

    /** Static feature gates used by the 2.10.40 AI menu and provider APIs. */
    private boolean installGalleryAiGateHooks(ClassLoader classLoader) {
        int installed = 0;
        for (String className : new String[]{
                "p179ft.C6418f", "p179ft.C6411b0", "p179ft.C6420g", "p179ft.C6423h0",
                "ft.f", "ft.b0", "ft.g", "ft.h0"
        }) {
            try {
                Class<?> type = Class.forName(className, false, classLoader);
                if (!galleryAiUnlockClasses.add(type)) {
                    installed++;
                    continue;
                }
                for (Method method : type.getDeclaredMethods()) {
                    if (!Modifier.isStatic(method.getModifiers())
                            || method.getParameterCount() != 0
                            || method.getReturnType() != boolean.class) {
                        continue;
                    }
                    method.setAccessible(true);
                    hook(method)
                            .setPriority(PRIORITY_HIGHEST)
                            .setId("gallery_ai_gate_" + className.replace('.', '_') + "_" + method.getName())
                            .intercept(chain -> paletteEnabled()
                                    ? Boolean.TRUE : chain.proceed());
                    installed++;
                }
            } catch (ClassNotFoundException ignored) {
                // Feature dex classes are loaded lazily.
            } catch (RuntimeException | LinkageError error) {
                galleryAiUnlockClasses.removeIf(type -> type.getClassLoader() == classLoader);
                HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery AI gate hook: " + className, error);
            }
        }
        if (installed > 0) {
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery AI gate hooks installed: " + installed);
        }
        return installed > 0;
    }

    /**
     * The cloud catalog is normalized before it reaches kl0.k0.  In 2.10.40
     * this pass is w60.r0.a(C2114c, List), emitted as
     * C16644r0.m22218a by JADX.  It removes entries using version, device,
     * region, time and support-list checks, so bypassing the later menu
     * predicates alone still leaves the catalog incomplete.
     */
    private boolean installGalleryWatermarkConfigFilterHook(ClassLoader classLoader) {
        int installed = 0;
        for (String className : new String[]{"w60.r0", "w60.C16644r0"}) {
            try {
                Class<?> type = Class.forName(className, false, classLoader);
                if (!galleryWatermarkConfigFilterClasses.add(type)) {
                    continue;
                }
                for (Method method : type.getDeclaredMethods()) {
                    if (!Modifier.isStatic(method.getModifiers())
                            || method.getParameterCount() != 2
                            || !List.class.isAssignableFrom(method.getParameterTypes()[1])
                            || method.getParameterTypes()[0] != method.getReturnType()) {
                        continue;
                    }
                    String methodName = method.getName();
                    if (!("a".equals(methodName) || "m22218a".equals(methodName)
                            || methodName.startsWith("m"))) {
                        continue;
                    }
                    method.setAccessible(true);
                    hook(method)
                            .setPriority(PRIORITY_HIGHEST)
                            .setId("gallery_watermark_config_filter_"
                                    + type.getName().replace('.', '_') + "_" + methodName)
                            .intercept(chain -> {
                                Object config = chain.getArg(0);
                                if (watermarksEnabled()
                                        && config != null) {
                                    return config;
                                }
                                return chain.proceed();
                            });
                    installed++;
                }
                if (installed == 0) {
                    galleryWatermarkConfigFilterClasses.remove(type);
                }
            } catch (ClassNotFoundException ignored) {
                // The watermark feature dex is loaded lazily.
            } catch (RuntimeException | LinkageError error) {
                HookModuleLogger.log(this, ModuleLog.WARN, TAG,
                        "Unable to install Gallery watermark config filter hook: " + className,
                        error);
            }
        }
        if (installed > 0) {
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark config filter hook installed: " + installed);
        }
        return installed > 0;
    }

    /**
     * Bypass the final item validation used when a watermark is selected.
     * C16656x0.m22225a (runtime name w60.x0.a) returns
     * AbstractC5396a.b(photo_editor_gallery_frame_no_exif_v2) when any
     * required EXIF field, model, or device capability is absent.  Returning
     * the library's success singleton keeps the normal render path intact and
     * removes the "unrecognized shooting parameters" rejection for every
     * watermark type.
     */
    private boolean installGalleryWatermarkSelectionRestrictionHook(ClassLoader classLoader) {
        for (String className : new String[]{"w60.C16656x0", "w60.x0"}) {
            try {
                Class<?> checker = Class.forName(className, false, classLoader);
                if (!galleryWatermarkSelectionRestrictionClasses.add(checker)) {
                    continue;
                }
                Method target = null;
                for (Method method : checker.getDeclaredMethods()) {
                    if (!Modifier.isStatic(method.getModifiers())
                            || method.getParameterCount() != 4
                            || !method.getReturnType().getName().startsWith("e70.")) {
                        continue;
                    }
                    String name = method.getName();
                    if ("a".equals(name) || "m22225a".equals(name) || name.startsWith("m")) {
                        target = method;
                        break;
                    }
                }
                if (target == null) {
                    galleryWatermarkSelectionRestrictionClasses.remove(checker);
                    continue;
                }
                Object success = findSuccessResult(target.getReturnType(), classLoader);
                if (success == null) {
                    galleryWatermarkSelectionRestrictionClasses.remove(checker);
                    HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Watermark selection success result is unavailable");
                    continue;
                }
                target.setAccessible(true);
                hook(target)
                        .setPriority(PRIORITY_HIGHEST)
                        .setId("gallery_watermark_selection_restriction_"
                                + checker.getName().replace('.', '_'))
                        .intercept(chain -> watermarksEnabled()
                                ? success : chain.proceed());
                HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark selection restriction bypass installed: "
                        + checker.getName());
                return true;
            } catch (ClassNotFoundException ignored) {
                // Feature dex may be loaded after the editor starts.
            } catch (RuntimeException | LinkageError error) {
                HookModuleLogger.log(this, ModuleLog.WARN, TAG,
                        "Unable to install Gallery watermark selection restriction hook: "
                                + className, error);
            }
        }
        return false;
    }

    private static Object findSuccessResult(Class<?> resultType, ClassLoader classLoader) {
        for (Class<?> nested : resultType.getDeclaredClasses()) {
            for (Field field : nested.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())
                        || !resultType.isAssignableFrom(field.getType())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object value = field.get(null);
                    if (value != null) {
                        return value;
                    }
                } catch (IllegalAccessException | RuntimeException ignored) {
                    // Try another nested result holder.
                }
            }
        }
        for (String name : new String[]{"e70.AbstractC5396a$a", "e70.a$a"}) {
            try {
                Class<?> holder = Class.forName(name, false, classLoader);
                for (Field field : holder.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers())
                            || !resultType.isAssignableFrom(field.getType())) {
                        continue;
                    }
                    field.setAccessible(true);
                    Object value = field.get(null);
                    if (value != null) {
                        return value;
                    }
                }
            } catch (ClassNotFoundException | IllegalAccessException | RuntimeException ignored) {
                // Continue with the structural result lookup.
            }
        }
        return null;
    }

    /** HyperCeiler's generic cloud-data bypass: the editor stores time/device
     * restrictions under a JSON object named "limitation". Returning null for
     * that optional node leaves the watermark definition and bitmap paths
     * untouched while preventing the menu builder from dropping the item. */
    private void installGalleryWatermarkJsonLimitationHook() {
        if (galleryWatermarkJsonHookInstalled) {
            return;
        }
        synchronized (this) {
            if (galleryWatermarkJsonHookInstalled) {
                return;
            }
            try {
                Class<?> jsonObject = Class.forName("org.json.JSONObject", false, null);
                Method optJSONObject = jsonObject.getDeclaredMethod("optJSONObject", String.class);
                optJSONObject.setAccessible(true);
                hook(optJSONObject)
                        .setPriority(PRIORITY_HIGHEST)
                        .setId("gallery_watermark_json_limitation_bypass")
                        .intercept(chain -> {
                            if (watermarksEnabled()
                                    && chain.getArg(0) instanceof String key
                                    && key.toLowerCase(java.util.Locale.ROOT).contains("limitation")) {
                                return null;
                            }
                            return chain.proceed();
                        });
                galleryWatermarkJsonHookInstalled = true;
                HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark JSON limitation hook installed");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark JSON limitation hook", error);
            }
        }
    }

    /**
     * 2.10.40 moved the old bt.k gate into several tiny synthetic helpers.
     * They are evaluated while the watermark feature catalog is assembled,
     * before kl0.k0 receives the list.  Hooking only bv0.a.i therefore leaves
     * the catalog empty on devices which are not in Xiaomi's allow-list.
     */
    private boolean installGalleryWatermarkDevicePredicateHooks(ClassLoader classLoader) {
        int installed = 0;
        for (String className : new String[]{"bt.k", "ft.d0", "ft.j0", "k30.f", "ah0.c"}) {
            try {
                Class<?> type = Class.forName(className, false, classLoader);
                if (!galleryWatermarkDevicePredicateClasses.add(type)) {
                    installed++;
                    continue;
                }
                for (Method method : type.getDeclaredMethods()) {
                    method.setAccessible(true);
                    if ("bt.k".equals(className) && "a".equals(method.getName())
                            && method.getParameterCount() == 0 && method.getReturnType() == boolean.class) {
                        hook(method).setPriority(PRIORITY_HIGHEST)
                                .setId("gallery_watermark_bt_k")
                                .intercept(chain -> watermarksEnabled()
                                        ? Boolean.TRUE : chain.proceed());
                        installed++;
                    } else if (("ft.d0".equals(className) || "ft.j0".equals(className))
                            && "a".equals(method.getName()) && method.getParameterCount() == 0
                            && method.getReturnType() == boolean.class) {
                        hook(method).setPriority(PRIORITY_HIGHEST)
                                .setId("gallery_watermark_device_" + className.replace('.', '_'))
                                .intercept(chain -> watermarksEnabled()
                                        ? Boolean.TRUE : chain.proceed());
                        installed++;
                    } else if (("k30.f".equals(className) || "ah0.c".equals(className))
                            && "c".equals(method.getName()) && method.getParameterCount() == 0
                            && method.getReturnType() == Object.class) {
                        hook(method).setPriority(PRIORITY_HIGHEST)
                                .setId("gallery_watermark_device_lambda_" + className.replace('.', '_'))
                                .intercept(chain -> {
                                    if (!watermarksEnabled()) {
                                        return chain.proceed();
                                    }
                                    // These Kotlin lambdas use case 0 for
                                    // construction and the default branch for
                                    // the device allow-list Boolean.
                                    try {
                                        Field selector = type.getDeclaredField(
                                                "k30.f".equals(className) ? "f33812a" : "f765a");
                                        selector.setAccessible(true);
                                        if (selector.getInt(chain.getThisObject()) != 0) {
                                            return Boolean.TRUE;
                                        }
                                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                                        return Boolean.TRUE;
                                    }
                                    return chain.proceed();
                                });
                        installed++;
                    }
                }
            } catch (ClassNotFoundException ignored) {
                // Feature classes are loaded lazily; retry from the class-load hook.
            } catch (RuntimeException | LinkageError error) {
                HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install watermark device predicate hook: " + className, error);
            }
        }
        if (installed > 0) {
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark device predicate hooks installed: " + installed);
        }
        return installed > 0;
    }

    /**
     * MediaEditor 2.10.x moved the final watermark filtering into kl0's
     * Kotlin predicate classes. Each predicate returns true when an item is
     * invalid (device, region, theme, system properties or name length).
     * Returning false here keeps the complete catalog visible.
     */
    private boolean installGalleryLimitationPredicateHooks(ClassLoader classLoader) {
        int installed = 0;
        for (String className : new String[]{
                "kl0.t", "kl0.v", "kl0.u", "kl0.s", "kl0.w", "kl0.x", "kl0.y", "kl0.z", "kl0.a0"
        }) {
            try {
                Class<?> predicate = Class.forName(className, false, classLoader);
                if (!galleryLimitationPredicateClasses.add(predicate)) {
                    installed++;
                    continue;
                }
                Method test = findBooleanPredicateMethod(predicate);
                if (test == null) {
                    throw new NoSuchMethodException("boolean predicate method in " + className);
                }
                test.setAccessible(true);
                hook(test)
                        .setPriority(PRIORITY_HIGHEST)
                        .setId("gallery_watermark_limit_" + className.replace('.', '_'))
                        .intercept(chain -> {
                            if (watermarksEnabled()) {
                                return Boolean.FALSE;
                            }
                            return chain.proceed();
                        });
                installed++;
            } catch (ClassNotFoundException ignored) {
                // Watermark feature dex is loaded lazily; the class-load hook retries it.
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                galleryLimitationPredicateClasses.removeIf(type -> type.getClassLoader() == classLoader);
                HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install watermark limitation hook: " + className, error);
            }
        }
        if (installed > 0) {
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark limitation predicate hooks installed: " + installed);
        }
        return installed == 9;
    }

    /**
     * k0.c() returns the server-side supported_watermark_list.  The stock
     * manager feeds that list into kl0.t and removes every catalog entry not
     * present in it.  For the explicit all-watermarks switch the local catalog
     * is already bundled in the APK, so this list must not act as a hard gate.
     */
    private boolean installGalleryWatermarkSupportedListBypass(ClassLoader classLoader) {
        try {
            Class<?> manager = resolveFirstClass(classLoader, "kl0.k0", "kl0.AbstractC9139k0");
            if (!galleryWatermarkSupportedListClasses.add(manager)) {
                return true;
            }
            Method supported = findMethod(manager, new String[]{"c", "m14230c"}, 0, null);
            if (supported == null) {
                throw new NoSuchMethodException("supported watermark list");
            }
            supported.setAccessible(true);
            // Do not replace this with an empty list: kl0.t treats an empty
            // supported list as "nothing is supported" and removes the whole
            // catalog when its predicate hook is not yet installed. Keep the
            // original list and bypass kl0.t itself instead.
            hook(supported)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_watermark_supported_list_passthrough")
                    .intercept(chain -> chain.proceed());
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark supported-list bypass installed (kl0.k0.c)");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryWatermarkSupportedListClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark supported-list bypass", error);
            return false;
        }
    }

    /** CloudWatermarkMaker.l(boolean) is the real initialization entry. Set
     * k0's skip-filter flag before it invokes h()/g(), covering feature
     * classloaders where the abstract-manager hook is installed too late. */
    private boolean installCloudWatermarkMakerBypass(ClassLoader classLoader) {
        try {
            Class<?> maker = Class.forName(
                    "com.miui.mediaeditor.photo.watermask.CloudWatermarkMaker", false, classLoader);
            if (!galleryCloudWatermarkMakerClasses.add(maker)) {
                return true;
            }
            Method init = findMethod(maker, new String[]{"l", "m7180l"}, 1, boolean.class);
            if (init == null) {
                throw new NoSuchMethodException("watermark manager init");
            }
            init.setAccessible(true);
            hook(init)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_cloud_watermark_init_bypass")
                    .intercept(chain -> {
                        if (watermarksEnabled()) {
                            try {
                                Class<?> manager = resolveFirstClass(classLoader, "kl0.m0", "kl0.C9143m0");
                                Object instance = findStaticSingleton(manager);
                                Field skip = findWatermarkBypassField(manager);
                                if (instance != null && skip != null) {
                                    skip.setAccessible(true);
                                    skip.setBoolean(instance, true);
                                }
                            } catch (ReflectiveOperationException | RuntimeException ignored) {
                                // k0.g()/b() hooks remain as fallback.
                            }
                        }
                        return chain.proceed();
                    });
            installCloudWatermarkItemVersionBypass(maker, classLoader);
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "CloudWatermarkMaker initialization bypass installed");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryCloudWatermarkMakerClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install CloudWatermarkMaker initialization bypass", error);
            return false;
        }
    }

    /**
     * CloudWatermarkMaker.k rejects templates whose metadata declares a
     * manager version newer than Xiaomi's hard-coded 2.13 runtime.  The
     * renderer bundled in the editor can still consume those templates, so
     * recover the real catalog item after the stock method returns null.
     */
    private void installCloudWatermarkItemVersionBypass(Class<?> maker, ClassLoader classLoader) {
        try {
            Class<?> item = resolveFirstClass(classLoader, "com.xiaomi.cam.watermark.C4104a");
            Method target = null;
            for (Class<?> current = maker; current != null && target == null; current = current.getSuperclass()) {
                for (Method method : current.getDeclaredMethods()) {
                    Class<?>[] params = method.getParameterTypes();
                    if (method.getReturnType() == item && params.length == 2
                            && params[0] == byte[].class && params[1] == boolean.class) {
                        target = method;
                        break;
                    }
                }
            }
            if (target == null) {
                return;
            }
            target.setAccessible(true);
            hook(target)
                    .setPriority(PRIORITY_LOWEST)
                    .setId("gallery_cloud_watermark_item_version_bypass")
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        if (result != null || !watermarksEnabled()) {
                            return result;
                        }
                        try {
                            Class<?> manager = resolveFirstClass(classLoader, "kl0.m0", "kl0.C9143m0");
                            Object managerObject = findStaticSingleton(manager);
                            if (managerObject == null) {
                                return null;
                            }
                            Method decode = findMethodByReturnAndParams(manager, String.class, byte[].class);
                            if (decode == null) {
                                return null;
                            }
                            decode.setAccessible(true);
                            String id = (String) decode.invoke(managerObject, chain.getArg(0));
                            if (id == null || id.isEmpty()) {
                                return null;
                            }
                            Method lookup = findMethod(manager, new String[]{"e", "m14232e"}, 1, String.class);
                            if (lookup == null) {
                                return null;
                            }
                            lookup.setAccessible(true);
                            return lookup.invoke(managerObject, id);
                        } catch (ReflectiveOperationException | RuntimeException ignored) {
                            return null;
                        }
                    });
        } catch (ClassNotFoundException | RuntimeException | LinkageError ignored) {
            // Optional on older editor builds.
        }
    }

    private static Method findMethodByReturnAndParams(Class<?> type, Class<?> returnType,
                                                       Class<?>... params) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getReturnType() != returnType) {
                    continue;
                }
                Class<?>[] actual = method.getParameterTypes();
                if (actual.length != params.length) {
                    continue;
                }
                boolean matches = true;
                for (int i = 0; i < params.length; i++) {
                    if (actual[i] != params[i]) {
                        matches = false;
                        break;
                    }
                }
                if (matches) {
                    return method;
                }
            }
        }
        return null;
    }

    /**
     * The 2.10.40 manager (kl0.k0) removes invalid watermark items in one
     * centralized pass. Bypass that pass when the all-watermarks switch is on;
     * this remains effective even if a feature dex loads before its predicate
     * classes and avoids relying on obfuscated predicate signatures.
     */
    private boolean installGalleryWatermarkFilterBypass(ClassLoader classLoader) {
        try {
            Class<?> manager = resolveFirstClass(classLoader, "kl0.k0", "kl0.AbstractC9139k0");
            if (!galleryWatermarkFilterClasses.add(manager)) {
                return true;
            }
            Method filter = findMethod(manager, new String[]{"b", "m14229b"}, 1, boolean.class);
            if (filter == null) {
                throw new NoSuchMethodException("watermark filter");
            }
            filter.setAccessible(true);
            hook(filter)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_watermark_filter_bypass")
                    .intercept(chain -> {
                        if (watermarksEnabled()) {
                            Field bypass = findWatermarkBypassField(manager);
                            if (bypass != null) {
                                try {
                                    bypass.setAccessible(true);
                                    bypass.setBoolean(chain.getThisObject(), true);
                                } catch (IllegalAccessException | RuntimeException ignored) {
                                    // Predicate hooks below still cover the pass.
                                }
                            }
                        }
                        return chain.proceed();
                    });
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark catalog filter bypass installed (kl0.k0.b)");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryWatermarkFilterClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark catalog filter bypass", error);
            return false;
        }
    }

    /**
     * Prevent the manager's one-shot initData() pass from deleting catalog
     * entries before the runtime predicate hooks become available.  In
     * MediaEditor 2.10.40, k0.g() calls b(true) immediately after loading the
     * catalog; setting f34772k makes b() return without filtering.  This is
     * deliberately done only while the all-watermarks switch is enabled.
     */
    private boolean installGalleryWatermarkInitBypass(ClassLoader classLoader) {
        try {
            Class<?> manager = resolveFirstClass(classLoader, "kl0.k0", "kl0.AbstractC9139k0");
            if (!galleryWatermarkInitClasses.add(manager)) {
                return true;
            }
            Method init = findMethod(manager, new String[]{"g", "m14234g"}, 0, null);
            if (init == null) {
                throw new NoSuchMethodException("watermark data init");
            }
            init.setAccessible(true);
            Field bypass = findWatermarkBypassField(manager);
            if (bypass == null) {
                throw new NoSuchFieldException("watermark filter bypass flag");
            }
            bypass.setAccessible(true);
            hook(init)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_watermark_init_bypass")
                    .intercept(chain -> {
                        if (watermarksEnabled()) {
                            try {
                                bypass.setBoolean(chain.getThisObject(), true);
                            } catch (IllegalAccessException | RuntimeException ignored) {
                                // The b(boolean) hook below remains active.
                            }
                        }
                        return chain.proceed();
                    });
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark init filter bypass installed (kl0.k0.g)");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryWatermarkInitClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark init filter bypass", error);
            return false;
        }
    }

    private void installGalleryWatermarkHooksForChain(ClassLoader classLoader) {
        ClassLoader current = classLoader;
        int depth = 0;
        while (current != null && depth++ < 8) {
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Trying Gallery watermark hooks in ClassLoader " + current);
            installGalleryWatermarkHooks(current);
            current = current.getParent();
        }
        // Feature dexes are loaded on demand. Install the class-load observer
        // only after the application has bound its first activity; callbacks
        // are restricted to watermark packages and never mutate UI lists.
        scheduleGalleryWatermarkHooksForChain(classLoader);
    }

    /**
     * PackageLoaded/PackageReady can run from LoadedApk's class-loader setup,
     * before ActivityThread has finished binding the application. Installing
     * a global ClassLoader hook there can interfere with framework services.
     * Defer the gallery-only hooks until the main loop has completed binding.
     */
    private void scheduleGalleryWatermarkHooksForChain(ClassLoader classLoader) {
        if (galleryWatermarkHooksScheduled) {
            return;
        }
        synchronized (this) {
            if (galleryWatermarkHooksScheduled) {
                return;
            }
            galleryWatermarkHooksScheduled = true;
        }
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                if (!OsCompatibility.areHooksAllowed() || (!watermarksEnabled() && !paletteEnabled())) {
                    return;
                }
                installDeferredGalleryWatermarkManagerHook();
                installGalleryWatermarkHooksForChain(classLoader);
                // Feature classes may already have been resolved before the
                // class-load observer was installed. Retry resolution while
                // the editor is starting, without touching its adapters.
                for (long delay : new long[]{250L, 750L, 1500L, 3000L, 5000L}) {
                    new Handler(Looper.getMainLooper()).postDelayed(
                            () -> installGalleryWatermarkHooksForChain(classLoader), delay);
                }
            } catch (RuntimeException | LinkageError error) {
                HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Deferred Gallery watermark hooks failed", error);
            }
        }, 1500L);
    }

    /**
     * MediaEditor 2.10.39.x moved all photo-watermark checks into the
     * watermark feature module. Keep the cloud catalog intact and make the
     * render capability check succeed when the all-watermarks preference is on.
     */
    private boolean installModernGalleryWatermarkHooks(ClassLoader classLoader) {
        try {
            Class<?> configClass = Class.forName(
                    "com.miui.mediaeditor.photo.watermark.model.cloudwatermark.CloudWatermarkConfigData",
                    false,
                    classLoader
            );
            Class<?> f0Class = Class.forName("xy.f0", false, classLoader);
            if (!galleryModernWatermarkClasses.add(f0Class)) {
                return true;
            }

            Method filter = f0Class.getDeclaredMethod("a", configClass, List.class);
            filter.setAccessible(true);
            hook(filter)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_modern_cloud_watermark_filter")
                    .intercept(chain -> {
                        if (watermarksEnabled()
                                && chain.getArg(0) != null) {
                            // f0.a removes entries by device, region, version,
                            // time window, and name length. Return the source
                            // object so every cloud template reaches the menu.
                            return chain.getArg(0);
                        }
                        return chain.proceed();
                    });

            Class<?> j0Class = Class.forName("xy.j0", false, classLoader);
            Method capability = findModernCapabilityMethod(j0Class);
            if (capability == null) {
                throw new NoSuchMethodException("xy.j0.a capability method");
            }
            capability.setAccessible(true);
            Object supported = findModernWatermarkSuccess(classLoader);
            if (supported == null) {
                throw new IllegalStateException("Modern watermark success result is unavailable");
            }
            hook(capability)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_modern_watermark_capability")
                    .intercept(chain -> {
                        if (watermarksEnabled()) {
                            return supported;
                        }
                        return chain.proceed();
                    });
            galleryModernCapabilityClasses.add(j0Class);

            Class<?> serviceClass = Class.forName("xy.d", false, classLoader);
            Class<?> renderDataClass = Class.forName("nx.g", false, classLoader);
            Class<?> verificationClass = Class.forName("yr.e$b", false, classLoader);
            Field verificationField = verificationClass.getDeclaredField("f54669a");
            verificationField.setAccessible(true);
            Object verificationSuccess = verificationField.get(null);
            Method verify = serviceClass.getDeclaredMethod("b", renderDataClass);
            verify.setAccessible(true);
            hook(verify)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_modern_watermark_render_capability")
                    .intercept(chain -> {
                        if (watermarksEnabled()) {
                            return verificationSuccess;
                        }
                        return chain.proceed();
                    });

            Class<?> photoInfoClass = Class.forName("w8.b", false, classLoader);
            Class<?> displayConfigClass = Class.forName("m00.g", false, classLoader);
            Method availability;
            try {
                availability = Class.forName("xy.i", false, classLoader).getDeclaredMethod(
                        "e", Map.class, photoInfoClass,
                        Class.forName("m00.k", false, classLoader), displayConfigClass);
            } catch (NoSuchMethodException missingAvailability) {
                availability = findWatermarkAvailabilityMethod(Class.forName("xy.i", false, classLoader));
                if (availability == null) {
                    throw missingAvailability;
                }
            }
            availability.setAccessible(true);
            hook(availability)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_modern_watermark_availability")
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        if (watermarksEnabled()) {
                            forceWatermarkItemsAvailable(chain.getArg(0));
                        }
                        return result;
                    });

            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Modern MediaEditor watermark hooks installed (xy.f0/xy.j0/xy.d/xy.i)");
            return true;
        } catch (ClassNotFoundException error) {
            galleryModernWatermarkClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Modern watermark classes not ready in " + classLoader + ": " + error.getMessage());
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryModernWatermarkClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install modern MediaEditor watermark hooks", error);
            return false;
        }
    }

    /** Installs the EXIF/model result hook independently of the cloud catalog. */
    private boolean installModernWatermarkCapabilityOnly(ClassLoader classLoader) {
        try {
            Class<?> j0Class = Class.forName("xy.j0", false, classLoader);
            if (!galleryModernCapabilityClasses.add(j0Class)) {
                return true;
            }
            Method capability = findModernCapabilityMethod(j0Class);
            if (capability == null) {
                galleryModernCapabilityClasses.remove(j0Class);
                return false;
            }
            capability.setAccessible(true);
            Object supported = findModernWatermarkSuccess(classLoader);
            if (supported == null) {
                galleryModernCapabilityClasses.remove(j0Class);
                return false;
            }
            hook(capability)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_modern_watermark_capability_only")
                    .intercept(chain -> watermarksEnabled()
                            ? supported : chain.proceed());
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Modern watermark capability-only hook installed (xy.j0.a)");
            return true;
        } catch (ClassNotFoundException error) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryModernCapabilityClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install capability-only watermark hook", error);
            return false;
        }
    }

    private Method findModernCapabilityMethod(Class<?> j0Class) {
        for (Method method : j0Class.getDeclaredMethods()) {
            if ("a".equals(method.getName())
                    && Modifier.isStatic(method.getModifiers())
                    && method.getParameterTypes().length == 4
                    && "dz.a".equals(method.getReturnType().getName())) {
                method.setAccessible(true);
                return method;
            }
        }
        return null;
    }

    private Method findWatermarkAvailabilityMethod(Class<?> type) {
        for (Method method : type.getDeclaredMethods()) {
            if ("e".equals(method.getName())
                    && Modifier.isStatic(method.getModifiers())
                    && method.getParameterTypes().length == 4
                    && Map.class.isAssignableFrom(method.getParameterTypes()[0])) {
                method.setAccessible(true);
                return method;
            }
        }
        return null;
    }

    private Object findModernWatermarkSuccess(ClassLoader classLoader)
            throws ClassNotFoundException, ReflectiveOperationException {
        Class<?> resultBase = Class.forName("dz.a", false, classLoader);
        try {
            Class<?> named = Class.forName("dz.a$C0282a", false, classLoader);
            for (Field field : named.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())
                        && resultBase.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    Object value = field.get(null);
                    if (value != null) {
                        return value;
                    }
                }
            }
        } catch (ClassNotFoundException ignored) {
            // Obfuscation can rename the singleton class in another build.
        }
        for (Class<?> nested : resultBase.getDeclaredClasses()) {
            if (nested == null || nested.getName().endsWith(".b")) {
                continue;
            }
            for (Field field : nested.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())
                        && resultBase.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    Object value = field.get(null);
                    if (value != null) {
                        return value;
                    }
                }
            }
        }
        return null;
    }

    private boolean installGalleryWatermarkFragmentHook(ClassLoader classLoader) {
        try {
            Class<?> fragment = Class.forName(
                    "com.miui.mediaeditor.photo.watermark.PhotoWatermarkFragment",
                    false,
                    classLoader
            );
            if (!galleryWatermarkFragmentClasses.add(fragment)) {
                return true;
            }
            Method click = fragment.getDeclaredMethod("G0", fragment, int.class);
            click.setAccessible(true);
            hook(click)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_watermark_fragment_click")
                    .intercept(chain -> {
                        if (watermarksEnabled()) {
                            // The feature module may be loaded lazily after the
                            // fragment appears. Re-run resolution at click time.
                            installModernGalleryWatermarkHooks(fragment.getClassLoader());
                            installModernWatermarkCapabilityOnly(fragment.getClassLoader());
                        }
                        return chain.proceed();
                    });
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark fragment click hook installed");
            return true;
        } catch (ClassNotFoundException error) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryWatermarkFragmentClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark fragment click hook", error);
            return false;
        }
    }

    private void forceWatermarkItemsAvailable(Object map) {
        if (!(map instanceof Map<?, ?> watermarkMap)) {
            return;
        }
        for (Object value : watermarkMap.values()) {
            if (!(value instanceof Iterable<?> items)) {
                continue;
            }
            for (Object item : items) {
                if (item == null) {
                    continue;
                }
                try {
                    Field available = null;
                    for (Class<?> type = item.getClass(); type != null; type = type.getSuperclass()) {
                        for (String fieldName : new String[]{"f17713d", "f15804d", "available", "isAvailable"}) {
                            try {
                                Field candidate = type.getDeclaredField(fieldName);
                                if (candidate.getType() == boolean.class || candidate.getType() == Boolean.class) {
                                    available = candidate;
                                    break;
                                }
                            } catch (NoSuchFieldException ignored) {
                                // Continue through intermediate item implementations.
                            }
                        }
                        if (available != null) {
                            break;
                        }
                    }
                    if (available == null) {
                        continue;
                    }
                    available.setAccessible(true);
                    available.setBoolean(item, true);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // Some local item implementations inherit through an
                    // intermediate class; their normal availability remains.
                }
            }
        }
    }

    private boolean installGalleryWatermarkCapabilityHooks(ClassLoader classLoader) {
        try {
            // In MediaEditor 2.10.37.9, zn.a.g/h/i are the renamed equivalents of
            // the three feature gates modified by the 2.4.0.4.3 reference build.
            Class<?> capabilityClass = Class.forName("zn.a", false, classLoader);
            if (!galleryWatermarkCapabilityClasses.add(capabilityClass)) {
                return true;
            }

            int installed = 0;
            for (String methodName : new String[]{"g", "h", "i"}) {
                Method gate = capabilityClass.getDeclaredMethod(methodName);
                gate.setAccessible(true);
                hook(gate)
                        .setPriority(PRIORITY_HIGHEST)
                        .setId("gallery_watermark_capability_" + methodName)
                        .intercept(chain -> {
                            if (watermarksEnabled()) {
                                return Boolean.TRUE;
                            }
                            return chain.proceed();
                        });
                installed++;
            }
            HookModuleLogger.log(this,
                    ModuleLog.INFO,
                    TAG,
                    "Gallery watermark capability hooks installed: " + installed + " (zn.a.g/h/i)"
            );
            return installed == 3;
        } catch (ClassNotFoundException error) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryWatermarkCapabilityClasses.removeIf(
                    capabilityClass -> capabilityClass.getClassLoader() == classLoader
            );
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark capability hooks", error);
            return false;
        }
    }

    private boolean installGalleryWatermarkUsageHook(ClassLoader classLoader) {
        try {
            // MediaEditor 2.10.37.9 rejects a visible watermark in vy.m0.a when
            // the source photo lacks one of its device/EXIF/cloud parameters.
            Class<?> checker = Class.forName("vy.m0", false, classLoader);
            if (!galleryWatermarkUsageClasses.add(checker)) {
                return true;
            }
            Class<?> itemClass = Class.forName("fz.d", false, classLoader);
            Class<?> photoInfoClass = Class.forName("v8.b", false, classLoader);
            Class<?> configClass = Class.forName("k00.g", false, classLoader);
            Method check = checker.getDeclaredMethod(
                    "a",
                    itemClass,
                    String.class,
                    photoInfoClass,
                    configClass
            );
            check.setAccessible(true);

            Class<?> successClass = Class.forName("bz.a$a", false, classLoader);
            Field successField = successClass.getDeclaredField("a");
            successField.setAccessible(true);
            Object success = successField.get(null);
            if (success == null) {
                throw new IllegalStateException("Watermark success result is null");
            }

            hook(check)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_watermark_usage_restrictions")
                    .intercept(chain -> {
                        if (watermarksEnabled()) {
                            return success;
                        }
                        return chain.proceed();
                    });
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark usage restriction hook installed (vy.m0.a)");
            return true;
        } catch (ClassNotFoundException error) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryWatermarkUsageClasses.removeIf(
                    usageClass -> usageClass.getClassLoader() == classLoader
            );
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark usage restriction hook", error);
            return false;
        }
    }

    /**
     * MediaEditor 2.4.x performs the final device/EXIF/model restriction in
     * vg.t.a before a watermark item is selected. The reference modified APK
     * bypasses this exact result branch, so return the library's success value
     * while the all-watermarks preference is enabled.
     */
    private boolean installGalleryWatermarkRestrictionHook(ClassLoader classLoader) {
        try {
            Class<?> checker = Class.forName("vg.t", false, classLoader);
            if (!galleryWatermarkRestrictionClasses.add(checker)) {
                return true;
            }
            Class<?> itemClass = Class.forName("Fg.b", false, classLoader);
            Class<?> photoInfoClass = Class.forName("S3.b", false, classLoader);
            Class<?> contextClass = Class.forName("p286kh.e", false, classLoader);
            Method check = checker.getDeclaredMethod(
                    "a",
                    itemClass,
                    String.class,
                    photoInfoClass,
                    contextClass
            );
            check.setAccessible(true);

            Class<?> successClass = Class.forName("Bg.a$C0013a", false, classLoader);
            Field successField = successClass.getDeclaredField("f675a");
            successField.setAccessible(true);
            Object success = successField.get(null);
            if (success == null) {
                throw new IllegalStateException("Watermark restriction success result is null");
            }

            hook(check)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_watermark_legacy_restrictions")
                    .intercept(chain -> {
                        if (watermarksEnabled()) {
                            return success;
                        }
                        return chain.proceed();
                    });
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark restriction hook installed (vg.t.a)");
            return true;
        } catch (ClassNotFoundException error) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryWatermarkRestrictionClasses.removeIf(
                    restrictionClass -> restrictionClass.getClassLoader() == classLoader
            );
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark restriction hook", error);
            return false;
        }
    }

    private boolean installGalleryWatermarkManagerHook(ClassLoader classLoader) {
        try {
            Class<?> manager = Class.forName("tb0.o0", false, classLoader);
            if (!galleryWatermarkManagers.add(manager)) {
                return true;
            }
            Method filterData = manager.getDeclaredMethod("b", boolean.class);
            filterData.setAccessible(true);
            hook(filterData)
                    .setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_all_watermark_limitations")
                    .intercept(chain -> {
                        if (watermarksEnabled()) {
                            // Keep the original return type/value. Older builds
                            // use this method for both filtering and catalog
                            // loading, so returning null can empty the menu.
                            return chain.proceed();
                        }
                        return chain.proceed();
                    });
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery all-watermark limitation hook installed");
            return true;
        } catch (ClassNotFoundException error) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryWatermarkManagers.removeIf(manager -> manager.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery all-watermark limitation hook", error);
            return false;
        }
    }

    private void installDeferredGalleryWatermarkManagerHook() {
        if (galleryWatermarkClassLoadHookInstalled) {
            return;
        }
        synchronized (this) {
            if (galleryWatermarkClassLoadHookInstalled) {
                return;
            }
            try {
                Method loadClass = ClassLoader.class.getDeclaredMethod("loadClass", String.class, boolean.class);
                loadClass.setAccessible(true);
                hook(loadClass)
                        .setPriority(PRIORITY_HIGHEST)
                        .setId("gallery_dynamic_watermark_manager_load2")
                        .intercept(chain -> {
                            Object loadedClass = chain.proceed();
                            installDeferredWatermarkClass(loadedClass, chain.getArg(0));
                            return loadedClass;
                        });

                Method loadClassSimple = ClassLoader.class.getDeclaredMethod("loadClass", String.class);
                loadClassSimple.setAccessible(true);
                hook(loadClassSimple)
                        .setPriority(PRIORITY_HIGHEST)
                        .setId("gallery_dynamic_watermark_manager_load1")
                        .intercept(chain -> {
                            Object loadedClass = chain.proceed();
                            installDeferredWatermarkClass(loadedClass, chain.getArg(0));
                            return loadedClass;
                        });

                try {
                    Class<?> baseDex = Class.forName("dalvik.system.BaseDexClassLoader", false, null);
                    Method findClass = baseDex.getDeclaredMethod("findClass", String.class);
                    findClass.setAccessible(true);
                    hook(findClass)
                            .setPriority(PRIORITY_HIGHEST)
                            .setId("gallery_dynamic_watermark_manager_find")
                            .intercept(chain -> {
                                Object loadedClass = chain.proceed();
                                installDeferredWatermarkClass(loadedClass, chain.getArg(0));
                                return loadedClass;
                            });
                } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                    HookModuleLogger.log(this, ModuleLog.INFO, TAG, "BaseDexClassLoader.findClass hook unavailable");
                }
                galleryWatermarkClassLoadHookInstalled = true;
                HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery dynamic watermark manager hook installed");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery dynamic watermark manager hook", error);
            }
        }
    }

    private void installDeferredWatermarkClass(Object loadedClass, Object name) {
        if (!(loadedClass instanceof Class<?> loaded) || !(name instanceof String className)) {
            return;
        }
        ClassLoader loader = loaded.getClassLoader();
        if ((className.startsWith("p179ft.") || className.startsWith("ft.")) && paletteEnabled()) {
            installGalleryAiGateHooks(loader);
        } else if (className.equals("com.miui.mediaeditor.provider.AiActionProvider") && paletteEnabled()) {
            installGalleryAiUnlockHooks(loader);
        }
        if ("xy.f0".equals(className) || "xy.j0".equals(className)
                || "xy.d".equals(className) || "xy.i".equals(className)) {
            if (!watermarksEnabled()) return;
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Watermark class loaded: " + className + " via " + loader);
            installModernGalleryWatermarkHooks(loader);
            if ("xy.j0".equals(className)) {
                installModernWatermarkCapabilityOnly(loader);
            }
        } else if ("sm0.l".equals(className) || "sm0.C14349l".equals(className)
                || "eo0.b".equals(className) || "mm0.a".equals(className)) {
            if (!watermarksEnabled()) return;
            // The model renderer is loaded from the editor feature dex after
            // PackageReady. Install the same final text boundary hook in that
            // loader so the stock catalog/template remains intact.
            watermarkHooks.installWatermarkHooks(loader);
        } else if ("tb0.o0".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkManagerHook(loader);
        } else if ("zn.a".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkCapabilityHooks(loader);
        } else if ("vy.m0".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkUsageHook(loader);
        } else if ("vg.t".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkRestrictionHook(loader);
        } else if ("com.miui.mediaeditor.photo.watermark.PhotoWatermarkFragment".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkFragmentHook(loader);
        } else if ("com.miui.mediaeditor.photo.watermask.CloudWatermarkMaker".equals(className)
                || className.endsWith(".CloudWatermarkMaker")) {
            if (!watermarksEnabled()) return;
            installCloudWatermarkMakerBypass(loader);
        } else if ("o80.j".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkExifBypass(loader);
        } else if ("bv0.a".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkDeviceBypass(loader);
        } else if ("p382nt.C11802a".equals(className) || "nt.a".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkBrandCapabilityHook(loader);
        } else if ("w60.r0".equals(className) || "w60.C16644r0".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkConfigFilterHook(loader);
        } else if ("w60.x0".equals(className) || "w60.C16656x0".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkSelectionRestrictionHook(loader);
        }
        if ("a70.C0082b".equals(className) || "a70.b".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkDataLoaderHook(loader);
        }
        if ("w60.m".equals(className) || "w60.C16633m".equals(className)
                || "w60.C16633m0".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkAvailabilityHook(loader);
        }
        if (className.startsWith("o80.")) {
            if (!watermarksEnabled()) return;
            installGenericWatermarkExifHook(loaded);
        }
        if ("bt.k".equals(className) || "ft.d0".equals(className)
                || "ft.j0".equals(className) || "k30.f".equals(className)
                || "ah0.c".equals(className)) {
            if (!watermarksEnabled()) return;
            installGalleryWatermarkDevicePredicateHooks(loader);
        }
        if (className.startsWith("kl0.")) {
            if (!watermarksEnabled()) return;
            installGalleryLimitationPredicateHooks(loader);
            installGalleryWatermarkItemPredicateHook(loaded);
            installGalleryWatermarkFilterBypass(loader);
            installGalleryWatermarkSupportedListBypass(loader);
            installGalleryWatermarkInitBypass(loader);
            installCloudWatermarkMakerBypass(loader);
            installGenericWatermarkManagerHook(loaded);
        }
    }

    /**
     * Structural fallback for renamed manager classes. The MediaEditor
     * manager has an ArrayList catalog, several boolean state fields, and a
     * one-boolean void filtering method. The skip flag is deliberately
     * selected by its stable trailing "k" field shape, avoiding assumptions
     * about JADX's generated class/method names.
     */
    private void installGenericWatermarkManagerHook(Class<?> type) {
        if (type == null || !type.getName().startsWith("kl0.")) {
            return;
        }
        try {
            Class<?> managerType = null;
            for (Class<?> current = type; current != null; current = current.getSuperclass()) {
                if (findIterableField(current) != null && countBooleanFields(current) >= 3) {
                    managerType = current;
                    break;
                }
            }
            if (managerType == null || !galleryGenericWatermarkClasses.add(managerType)) {
                return;
            }
            type = managerType;
            Field skip = null;
            int boolFields = 0;
            for (Class<?> current = type; current != null; current = current.getSuperclass()) {
                for (Field field : current.getDeclaredFields()) {
                    if (field.getType() == boolean.class || field.getType() == Boolean.class) {
                        boolFields++;
                        if ("k".equals(field.getName()) || field.getName().endsWith("k")) {
                            skip = field;
                        }
                    }
                }
            }
            Field catalog = findIterableField(type);
            if (skip == null || catalog == null || boolFields < 3) {
                return;
            }
            skip.setAccessible(true);
            Method filter = null;
            Method init = null;
            for (Class<?> current = type; current != null; current = current.getSuperclass()) {
                for (Method method : current.getDeclaredMethods()) {
                    if (method.getReturnType() == void.class && method.getParameterCount() == 1
                            && method.getParameterTypes()[0] == boolean.class && filter == null) {
                        filter = method;
                    } else if (method.getReturnType() == void.class && method.getParameterCount() == 0
                            && init == null && !Modifier.isStatic(method.getModifiers())) {
                        init = method;
                    }
                }
            }
            if (filter == null) {
                return;
            }
            final Field bypass = skip;
            Method filterMethod = filter;
            filterMethod.setAccessible(true);
            hook(filterMethod).setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_watermark_generic_filter_" + type.getName().replace('.', '_'))
                    .intercept(chain -> {
                        if (watermarksEnabled()) {
                            try {
                                bypass.setBoolean(chain.getThisObject(), true);
                            } catch (IllegalAccessException | RuntimeException ignored) {
                                // Keep the original path if a vendor runtime
                                // prevents reflective field access.
                            }
                        }
                        return chain.proceed();
                    });
            if (init != null && init != filterMethod) {
                init.setAccessible(true);
                hook(init).setPriority(PRIORITY_HIGHEST)
                        .setId("gallery_watermark_generic_init_" + type.getName().replace('.', '_'))
                        .intercept(chain -> {
                            if (watermarksEnabled()) {
                                try {
                                    bypass.setBoolean(chain.getThisObject(), true);
                                } catch (IllegalAccessException | RuntimeException ignored) {
                                    // Filter hook remains active.
                                }
                            }
                            return chain.proceed();
                        });
            }
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Generic Gallery watermark manager hook installed: " + type.getName());
        } catch (RuntimeException | LinkageError error) {
            galleryGenericWatermarkClasses.remove(type);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install generic Gallery watermark manager hook", error);
        }
    }

    private static int countBooleanFields(Class<?> type) {
        int count = 0;
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (field.getType() == boolean.class || field.getType() == Boolean.class) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Structural fallback for the EXIF validator when its package/class is renamed. */
    private void installGenericWatermarkExifHook(Class<?> type) {
        if (type == null || !galleryWatermarkExifClasses.add(type)
                || !watermarksEnabled()) {
            return;
        }
        try {
            int installed = 0;
            for (Method method : type.getDeclaredMethods()) {
                if (!isBooleanReturn(method.getReturnType())) {
                    continue;
                }
                int count = method.getParameterCount();
                boolean candidate = (Modifier.isStatic(method.getModifiers()) && count == 1
                        && looksLikeExifParameter(method.getParameterTypes()[0]))
                        || (!Modifier.isStatic(method.getModifiers()) && count == 2
                        && looksLikeExifParameter(method.getParameterTypes()[0]));
                if (!candidate) {
                    continue;
                }
                method.setAccessible(true);
                hook(method)
                        .setPriority(PRIORITY_HIGHEST)
                        .setId("gallery_watermark_generic_exif_" + type.getName().replace('.', '_')
                                + "_" + method.getName())
                        .intercept(chain -> watermarksEnabled()
                                ? Boolean.TRUE : chain.proceed());
                installed++;
            }
            if (installed > 0) {
                HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Generic Gallery watermark EXIF hooks installed: "
                        + type.getName() + " (" + installed + ")");
            }
        } catch (RuntimeException | LinkageError error) {
            galleryWatermarkExifClasses.remove(type);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install generic Gallery watermark EXIF hook", error);
        }
    }

    /**
     * Final cloud-watermark data loader. It must run first so the render data
     * object is populated, then its boolean result can be relaxed for photos
     * without matching model/EXIF metadata.
     */
    private boolean installGalleryWatermarkDataLoaderHook(ClassLoader classLoader) {
        try {
            Class<?> loader = resolveFirstClass(classLoader, "a70.b", "a70.C0082b");
            Class<?> info = resolveFirstClass(classLoader, "i70.d", "i70.AbstractC7785d");
            Class<?> exif = resolveFirstClass(classLoader, "pc.b", "p434pc.C12495b");
            Method target = null;
            for (Method method : loader.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (Modifier.isStatic(method.getModifiers())
                        && isBooleanReturn(method.getReturnType())
                        && ((params.length == 4 && params[1] == exif && params[3] == info)
                        || (params.length == 2 && params[0] == info))) {
                    target = method;
                    break;
                }
            }
            if (target == null) {
                throw new NoSuchMethodException("watermark data loader");
            }
            if (!galleryWatermarkDataLoaderClasses.add(loader)) {
                return true;
            }
            target.setAccessible(true);
            hook(target).setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_watermark_data_loader_success")
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        return watermarksEnabled()
                                ? Boolean.TRUE : result;
                    });
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark data-loader result hook installed");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryWatermarkDataLoaderClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark data-loader hook", error);
            return false;
        }
    }

    /** Mark generated cloud-watermark entries as available after the stock
     * visibility pass has evaluated device and parameter predicates. */
    private boolean installGalleryWatermarkAvailabilityHook(ClassLoader classLoader) {
        try {
            Class<?> helper = resolveFirstClass(classLoader, "w60.m", "w60.C16633m", "w60.C16633m0");
            Class<?> exif = resolveFirstClass(classLoader, "pc.b", "p434pc.C12495b");
            Class<?> location = resolveFirstClass(classLoader, "o80.m", "o80.C11989m");
            Class<?> locationData = resolveFirstClass(classLoader, "o80.h", "o80.C11984h");
            Method target = null;
            for (Method method : helper.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (Modifier.isStatic(method.getModifiers()) && method.getReturnType() == void.class
                        && params.length == 4 && Map.class.isAssignableFrom(params[0])
                        && params[1] == exif && params[2] == location && params[3] == locationData) {
                    target = method;
                    break;
                }
            }
            if (target == null) {
                throw new NoSuchMethodException("watermark availability pass");
            }
            if (!galleryWatermarkAvailabilityClasses.add(helper)) {
                return true;
            }
            target.setAccessible(true);
            hook(target).setPriority(PRIORITY_HIGHEST)
                    .setId("gallery_watermark_availability_success")
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        if (watermarksEnabled()) {
                            forceWatermarkItemsAvailable(chain.getArg(0));
                        }
                        return result;
                    });
            HookModuleLogger.log(this, ModuleLog.INFO, TAG, "Gallery watermark availability hook installed");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            galleryWatermarkAvailabilityClasses.removeIf(type -> type.getClassLoader() == classLoader);
            HookModuleLogger.log(this, ModuleLog.WARN, TAG, "Unable to install Gallery watermark availability hook", error);
            return false;
        }
    }

    private static boolean looksLikeExifParameter(Class<?> type) {
        if (type == null || type.isPrimitive()) {
            return false;
        }
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getReturnType() == String.class && method.getParameterCount() == 1
                        && method.getParameterTypes()[0] == String.class) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isBooleanReturn(Class<?> type) {
        return type == boolean.class || type == Boolean.class;
    }

    private static Class<?> resolveFirstClass(ClassLoader loader, String... names)
            throws ClassNotFoundException {
        ClassNotFoundException last = null;
        for (String name : names) {
            try {
                return Class.forName(name, false, loader);
            } catch (ClassNotFoundException error) {
                last = error;
            }
        }
        throw last == null ? new ClassNotFoundException("watermark class") : last;
    }

    /** Find the Kotlin lambda bridge used by both old and new feature dexes. */
    private static Method findBooleanPredicateMethod(Class<?> type) {
        Method fallback = null;
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getParameterCount() != 1 || !isBooleanReturn(method.getReturnType())) {
                    continue;
                }
                if ("mo339g".equals(method.getName()) || "g".equals(method.getName())) {
                    return method;
                }
                if (fallback == null) {
                    fallback = method;
                }
            }
        }
        return fallback;
    }

    private static Method findMethod(
            Class<?> type,
            String[] names,
            int parameterCount,
            Class<?> exactParameter
    ) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getParameterCount() != parameterCount) {
                    continue;
                }
                if (exactParameter != null
                        && (parameterCount != 1 || method.getParameterTypes()[0] != exactParameter)) {
                    continue;
                }
                for (String name : names) {
                    if (name.equals(method.getName())) {
                        return method;
                    }
                }
            }
        }
        return null;
    }

    private static Field findBooleanField(Class<?> type, String... preferredNames) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (String name : preferredNames) {
                try {
                    Field field = current.getDeclaredField(name);
                    if (field.getType() == boolean.class || field.getType() == Boolean.class) {
                        return field;
                    }
                } catch (NoSuchFieldException ignored) {
                    // Continue through the manager hierarchy.
                }
            }
        }
        return null;
    }

    private static Field findWatermarkBypassField(Class<?> type) {
        Field preferred = findBooleanField(type, "f37743k", "f34772k", "k");
        if (preferred != null) {
            return preferred;
        }
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if ((field.getType() == boolean.class || field.getType() == Boolean.class)
                        && ("k".equals(field.getName()) || field.getName().endsWith("k"))) {
                    return field;
                }
            }
        }
        return null;
    }

    private static Object findStaticSingleton(Class<?> type) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) || !type.isAssignableFrom(field.getType())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    return field.get(null);
                } catch (IllegalAccessException | RuntimeException ignored) {
                    // Try another static manager field.
                }
            }
        }
        return null;
    }

    private static Field findIterableField(Class<?> type) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                Class<?> fieldType = field.getType();
                if (Iterable.class.isAssignableFrom(fieldType)
                        || Collection.class.isAssignableFrom(fieldType)) {
                    return field;
                }
            }
        }
        return null;
    }
}
