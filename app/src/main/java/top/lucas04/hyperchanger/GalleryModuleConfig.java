// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger;

final class GalleryModuleConfig {
    static final String GALLERY_PACKAGE = "com.miui.gallery";
    static final String GALLERY_PLUGIN_PACKAGE = "com.hyper.gallery.plugin";
    static final String MEDIA_EDITOR_PACKAGE = "com.miui.mediaeditor";
    static final String KEY_GALLERY_ALL_WATERMARKS = "gallery_all_watermarks";
    static final String KEY_GALLERY_PALETTE_UNLOCKED = "gallery_palette_unlocked";
    static final String KEY_CUSTOM_WATERMARK_MODEL = "camera_custom_watermark_model";

    private GalleryModuleConfig() {}

    static boolean isGalleryPackage(String name) {
        return GALLERY_PACKAGE.equals(name) || GALLERY_PLUGIN_PACKAGE.equals(name) || MEDIA_EDITOR_PACKAGE.equals(name);
    }
}
