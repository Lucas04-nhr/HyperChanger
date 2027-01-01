// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger

import android.content.SharedPreferences
import org.json.JSONObject

internal const val GALLERY_XIAOMI_WATERMARK_SUFFIX = "camera_xiaomi_watermark_suffix"
internal const val GALLERY_WATERMARK_SUFFIXES = "camera_watermark_suffixes"
internal const val GALLERY_WATERMARK_BRAND = "camera_watermark_brand"

data class GalleryWatermarkSettings(val xiaomiSuffix: Boolean = false, val suffixes: Int = 0, val brand: String = "")

/** Used for both the local settings and the existing remote settings group. */
internal fun SharedPreferences.readGalleryWatermarkSettings() = GalleryWatermarkSettings(
    suffixes = galleryWatermarkSuffixMask(this, android.os.Build.BRAND),
    brand = getString(GALLERY_WATERMARK_BRAND, "")?.trim()?.take(32).orEmpty(),
    xiaomiSuffix = getBoolean(GALLERY_XIAOMI_WATERMARK_SUFFIX, false),
)

internal fun SharedPreferences.Editor.writeGalleryWatermarkSettings(value: GalleryWatermarkSettings): SharedPreferences.Editor =
    putInt(GALLERY_WATERMARK_SUFFIXES, value.suffixes and 31)
        .putString(GALLERY_WATERMARK_BRAND, value.brand.trim().take(32))
        .putBoolean(GALLERY_XIAOMI_WATERMARK_SUFFIX, value.xiaomiSuffix)

internal fun completeGalleryWatermarkPreset(values: JSONObject) {
    val enabled = values.optJSONObject(GALLERY_XIAOMI_WATERMARK_SUFFIX)?.getBoolean("value") ?: false
    values.put(GALLERY_XIAOMI_WATERMARK_SUFFIX, JSONObject().put("type", "boolean").put("value", enabled))
    val suffixes = values.optJSONObject(GALLERY_WATERMARK_SUFFIXES)?.getInt("value")
        ?: if (enabled || android.os.Build.BRAND.equals("redmi", true)) 15 else 0
    values.put(GALLERY_WATERMARK_SUFFIXES, JSONObject().put("type", "int").put("value", suffixes and 31))
    val brand = values.optJSONObject(GALLERY_WATERMARK_BRAND)?.getString("value").orEmpty().trim().take(32)
    values.put(GALLERY_WATERMARK_BRAND, JSONObject().put("type", "string").put("value", brand))
}

internal fun galleryWatermarkSuffixMask(prefs: SharedPreferences?, brand: String): Int =
    if (prefs?.contains(GALLERY_WATERMARK_SUFFIXES) == true) prefs.getInt(GALLERY_WATERMARK_SUFFIXES, 0) and 31
    else if (prefs?.getBoolean(GALLERY_XIAOMI_WATERMARK_SUFFIX, false) == true || brand.equals("REDMI", true)) 15 else 0
