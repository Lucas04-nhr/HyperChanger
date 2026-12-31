// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo

internal enum class CameraVersionCompatibility {
    FULL_68, LEICA_67, UNSUPPORTED;

    val supportsLeicaUi get() = this != UNSUPPORTED
    val supportsCameraFeatures get() = this == FULL_68

    companion object {
        private fun classify(info: PackageInfo?): CameraVersionCompatibility = when {
            info == null || info.packageName != CameraModuleConfig.TARGET_PACKAGE -> UNSUPPORTED
            info.versionName == RequiredVersions.CAMERA_VERSION_NAME &&
                info.longVersionCode == RequiredVersions.CAMERA_VERSION_CODE -> FULL_68
            info.versionName == "6.7.000710.0" && info.longVersionCode == 670007100L -> LEICA_67
            else -> UNSUPPORTED
        }

        fun installed(context: Context) = runCatching {
            classify(context.packageManager.getPackageInfo(CameraModuleConfig.TARGET_PACKAGE, 0))
        }.getOrDefault(UNSUPPORTED)

        // PackageLoaded can run before an Application exists. Inspect the APK in this process.
        @JvmStatic
        fun forApk(info: ApplicationInfo): CameraVersionCompatibility {
            if (info.packageName != CameraModuleConfig.TARGET_PACKAGE) return UNSUPPORTED
            return runCatching {
                val thread = Class.forName("android.app.ActivityThread")
                val current = thread.getMethod("currentActivityThread").invoke(null)
                val context = thread.getMethod("getSystemContext").invoke(current) as Context
                classify(context.packageManager.getPackageArchiveInfo(info.sourceDir, 0))
            }.getOrDefault(UNSUPPORTED)
        }
    }
}
