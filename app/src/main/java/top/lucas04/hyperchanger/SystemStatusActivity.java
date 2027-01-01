// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
// Adapted from DeviceStatusActivity.java of Hyper eSIM.

package top.lucas04.hyperchanger;

import android.os.Build;
import java.util.List;

/** The phone, the module and the versions of the apps that it changes; opened from the settings tab. */
public final class SystemStatusActivity extends InfoPageActivity {
    @Override
    String pageTitle() {
        return getString(R.string.row_status);
    }

    @Override
    List<Section> load() {
        ModuleStatus status = ModuleStatus.read(this);
        String framework = status.framework == null ? getString(R.string.hooks_inactive) : status.framework;
        Section device = new Section(getString(R.string.section_device))
                .line(getString(R.string.info_device), Build.MANUFACTURER + " " + Build.MODEL, null, false)
                .line(getString(R.string.info_android),
                        getString(R.string.info_android_value, Build.VERSION.RELEASE, Build.VERSION.SDK_INT), null, true)
                .line(getString(R.string.info_build), Build.DISPLAY, null, true);
        Section module = new Section(getString(R.string.section_module))
                .line(getString(R.string.info_module), AboutInfo.versionName(this), null, true)
                .line(getString(R.string.info_framework), framework, null, false)
                .line(getString(R.string.ts_step_module), getString(status.enabled ? R.string.ts_ok : R.string.ts_failed), status.enabled, false);
        Section apps = new Section(getString(R.string.section_app_versions));
        status.versions.forEach((pkg, version) -> apps.line(ModuleStatus.title(pkg), version.toString(), null, true));
        return List.of(scope(this, status), device, module, apps);
    }

    static Section scope(android.content.Context context, ModuleStatus status) {
        Section section = new Section(context.getString(R.string.ts_step_app_scope));
        for (String pkg : status.previousOutside) {
            section.line(context.getString(R.string.scope_removed), pkg, false, true);
        }
        if (!status.scopeKnown) return section.note(context.getString(R.string.scope_unknown));
        for (String pkg : status.outside) {
            section.line(context.getString(R.string.scope_warning), pkg, false, true);
        }
        for (String process : status.outdated) {
            section.line(context.getString(R.string.hooks_outdated), process, false, true);
        }
        for (String process : status.failed) {
            section.line(context.getString(R.string.hooks_failed), process, false, true);
        }
        if (!status.targetsKnown) section.line(context.getString(R.string.info_hooks), context.getString(R.string.info_reading_failed), false, false);
        section.note(context.getString(R.string.scope_optional));
        for (String pkg : status.missing) section.line(ModuleStatus.title(pkg), pkg, null, true);
        if (section.lines.isEmpty()) section.line(context.getString(R.string.ts_step_app_scope), context.getString(R.string.ts_ok), true, false);
        return section;
    }
}
