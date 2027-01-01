// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger

import android.content.Context
import android.content.SharedPreferences
import io.github.libxposed.service.XposedService
import org.json.JSONObject

internal const val CAMERA_PREFERENCE_GROUP = "settings"
private const val CAMERA_INITIALIZED = "initialized"
internal const val CAMERA_LEICA_UI = "camera_67_leica_ui"

internal fun migrateCameraLeicaUi(read: (String) -> Boolean?): Boolean =
    read(CAMERA_LEICA_UI) ?: (read(LEGACY_CAMERA_MASTER) == true && read(LEGACY_LEICA_UI) == true)

internal fun SharedPreferences.cameraLeicaEnabled(): Boolean = migrateCameraLeicaUi { key ->
    if (contains(key)) getBoolean(key, false) else null
}

data class CameraSettings(
    val leicaUi: Boolean = false,
    val galleryAllWatermarks: Boolean = true,
    val galleryPaletteUnlocked: Boolean = false,
    val mediaEditorAllFilters: Boolean = false,
    val mediaEditorAppearance: MediaEditorAppearanceSettings = MediaEditorAppearanceSettings(),
    val customWatermarkModel: String = "",
    val watermark: GalleryWatermarkSettings = GalleryWatermarkSettings(),
    val paletteFilter: String = "自然",
    val paletteTone: Float = 0f,
    val paletteColor: Float = 0f,
    val paletteIntensity: Float = 1f,
    val paletteExposure: Float = 0f,
    val paletteContrast: Float = 1f,
    val paletteSaturation: Float = 1f,
    val paletteWarmth: Float = 0f,
    val skinToneProtection: Boolean = true,
    val skinToneProtectionAmount: Float = .65f,
)

class CameraSettingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val local = appContext.getSharedPreferences(CAMERA_PREFERENCE_GROUP, Context.MODE_PRIVATE)
    var settings: CameraSettings = local.toCameraSettings()
        private set

    fun reload() {
        settings = local.toCameraSettings()
    }

    fun syncRemote(service: XposedService) {
        val remote = service.getRemotePreferences(CAMERA_PREFERENCE_GROUP)
        if (remote.contains(CAMERA_INITIALIZED)) {
            val stored = remote.toCameraSettings()
            // An offline edit or preset import may already have migrated the local switch.
            settings = if (local.contains(CAMERA_LEICA_UI) && !remote.contains(CAMERA_LEICA_UI)) {
                stored.copy(leicaUi = settings.leicaUi)
            } else stored
        }
        if (!remote.contains(CAMERA_INITIALIZED) || !remote.contains(CAMERA_LEICA_UI)) {
            remote.writeCameraSettings(settings)
        }
        local.writeCameraSettings(settings)
    }

    fun update(service: XposedService?, transform: (CameraSettings) -> CameraSettings) {
        settings = transform(settings)
        local.writeCameraSettings(settings)
        service?.getRemotePreferences(CAMERA_PREFERENCE_GROUP)?.writeCameraSettings(settings)
    }
}

internal fun SharedPreferences.toCameraSettings() = CameraSettings(
    leicaUi = cameraLeicaEnabled(),
    galleryAllWatermarks = getBoolean(GalleryModuleConfig.KEY_GALLERY_ALL_WATERMARKS, true),
    galleryPaletteUnlocked = getBoolean(GalleryModuleConfig.KEY_GALLERY_PALETTE_UNLOCKED, false),
    mediaEditorAllFilters = readMediaEditorAllFilters(),
    mediaEditorAppearance = readMediaEditorAppearance(),
    customWatermarkModel = getString(GalleryModuleConfig.KEY_CUSTOM_WATERMARK_MODEL, "")?.trim()?.take(64) ?: "",
    watermark = readGalleryWatermarkSettings(),
    paletteFilter = getString("palette_filter", "自然") ?: "自然",
    paletteTone = getFloat("palette_tone", 0f).coerceIn(-1f, 1f),
    paletteColor = getFloat("palette_color", 0f).coerceIn(-1f, 1f),
    paletteIntensity = getFloat("palette_intensity", 1f).coerceIn(0f, 1f),
    paletteExposure = getFloat("palette_exposure", 0f).coerceIn(-1f, 1f),
    paletteContrast = getFloat("palette_contrast", 1f).coerceIn(0f, 2f),
    paletteSaturation = getFloat("palette_saturation", 1f).coerceIn(0f, 1.8f),
    paletteWarmth = getFloat("palette_warmth", 0f).coerceIn(-1f, 1f),
    skinToneProtection = getBoolean("palette_skin_protection", true),
    skinToneProtectionAmount = getFloat("palette_skin_protection_amount", .65f).coerceIn(0f, 1f),
)

private fun SharedPreferences.writeCameraSettings(value: CameraSettings) {
    edit()
        .also { editor -> retiredCameraKeys.forEach { editor.remove(it) } }
        .putBoolean(CAMERA_INITIALIZED, true)
        .putBoolean(CAMERA_LEICA_UI, value.leicaUi)
        .putBoolean(GalleryModuleConfig.KEY_GALLERY_ALL_WATERMARKS, value.galleryAllWatermarks)
        .putBoolean(GalleryModuleConfig.KEY_GALLERY_PALETTE_UNLOCKED, value.galleryPaletteUnlocked)
        .writeMediaEditorAllFilters(value.mediaEditorAllFilters)
        .writeMediaEditorAppearance(value.mediaEditorAppearance)
        .putString(GalleryModuleConfig.KEY_CUSTOM_WATERMARK_MODEL, value.customWatermarkModel.trim().take(64))
        .writeGalleryWatermarkSettings(value.watermark)
        .putString("palette_filter", value.paletteFilter)
        .putFloat("palette_tone", value.paletteTone.coerceIn(-1f, 1f))
        .putFloat("palette_color", value.paletteColor.coerceIn(-1f, 1f))
        .putFloat("palette_intensity", value.paletteIntensity.coerceIn(0f, 1f))
        .putFloat("palette_exposure", value.paletteExposure.coerceIn(-1f, 1f))
        .putFloat("palette_contrast", value.paletteContrast.coerceIn(0f, 2f))
        .putFloat("palette_saturation", value.paletteSaturation.coerceIn(0f, 1.8f))
        .putFloat("palette_warmth", value.paletteWarmth.coerceIn(-1f, 1f))
        .putBoolean("palette_skin_protection", value.skinToneProtection)
        .putFloat("palette_skin_protection_amount", value.skinToneProtectionAmount.coerceIn(0f, 1f))
        .apply()
}

internal fun completeCameraFeaturePreset(values: JSONObject) {
    val enabled = migrateCameraLeicaUi { key ->
        if (values.has(key)) values.optJSONObject(key)?.opt("value") == true else null
    }
    retiredCameraKeys.forEach { values.remove(it) }
    values.put(CAMERA_LEICA_UI, JSONObject().put("type", "boolean").put("value", enabled))
    completeGalleryWatermarkPreset(values)
    completeMediaEditorPreset(values)
}
