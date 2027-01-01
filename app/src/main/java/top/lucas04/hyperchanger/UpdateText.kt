// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger

internal object UpdateText {
    @JvmStatic fun snackOpenLinkFailed() = tr("app_snack_open_link_failed", "没有可以打开此链接的应用")
    @JvmStatic fun updateDownloadSaved(value: String?) = tr("app_update_download_saved", "更新包已保存至 %s").replace("%s", value.orEmpty())
    @JvmStatic fun updateAvailable(value: String?) = tr("app_update_available", "发现更新：%s").replace("%s", value.orEmpty())
    @JvmStatic fun updateDetails(value: String?) = tr("app_update_details", "在 %s 查看详情").replace("%s", value.orEmpty())
    @JvmStatic fun updateChangelog() = tr("app_update_changelog", "更新内容")
    @JvmStatic fun updateNotificationChannel() = tr("app_update_notification_channel", "更新下载")
    @JvmStatic fun updatePause() = tr("app_update_pause", "暂停")
    @JvmStatic fun updateResume() = tr("app_update_resume", "继续")
    @JvmStatic fun updatePaused() = tr("app_update_paused", "下载已暂停")
    @JvmStatic fun updateCancelled() = tr("app_update_cancelled", "下载已取消")
    @JvmStatic fun updateReady() = tr("app_update_ready", "更新已就绪，点按安装")
    @JvmStatic fun updateNotificationRequired() = tr("app_update_notification_required", "请在系统设置中允许通知，然后重新检查更新，以使用下载控制并安装")
    @JvmStatic fun updateDownload() = tr("app_update_download", "下载")
    @JvmStatic fun updateInstall() = tr("app_update_install", "安装")
    @JvmStatic fun updateBackground() = tr("app_update_background", "后台下载")
    @JvmStatic fun updateChecking() = tr("app_update_checking", "正在检查更新…")
    @JvmStatic fun updateCurrent() = tr("app_update_current", "暂无更新的版本")
    @JvmStatic fun updateDownloadStarted() = tr("app_update_download_started", "下载中...")
    @JvmStatic fun updateFailed(value: String?) = tr("app_update_failed", "检查更新或下载失败：%s").replace("%s", value.orEmpty())
    @JvmStatic fun changelogFile() = when (tr("app_update_language", "zh-CN")) {
        "zh-Hant" -> "CHANGELOG.zh-TW.md"
        "ja" -> "CHANGELOG.ja.md"
        "en" -> "CHANGELOG.md"
        else -> "CHANGELOG.zh-CN.md"
    }
}
