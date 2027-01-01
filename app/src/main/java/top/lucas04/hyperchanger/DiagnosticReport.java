// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger;

import android.content.Context;
import android.os.Build;
import java.util.Map;

/** Never include arbitrary preferences, package labels, exception messages or root command output. */
final class DiagnosticReport {
    private DiagnosticReport() {}

    static String create(Context app) {
        StringBuilder out = new StringBuilder();
        line(out, "HyperChanger", BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")");
        line(out, "Commit", BuildConfig.BUILD_COMMIT);
        line(out, "Android API", Build.VERSION.SDK_INT);
        line(out, "Device", Build.MANUFACTURER + " " + Build.MODEL);
        line(out, "Architecture", String.join(", ", Build.SUPPORTED_ABIS));
        line(out, "HyperOS", HookSupportKt.systemProperty("ro.mi.os.version.incremental"));
        ModuleStatus status = ModuleStatus.read(app);
        line(out, "Framework", status.frameworkType);
        line(out, "Framework API", status.frameworkApi);
        line(out, "Connected", status.connected);
        line(out, "Master switch", status.enabled);
        line(out, "Scope readable", status.scopeKnown);
        line(out, "Previously observed outside scope", status.previousOutside.size());
        line(out, "Unexpected scope entries", status.outside.size());
        line(out, "Hook fingerprint", BuildConfig.HOOK_FINGERPRINT);
        line(out, "Possibly stale processes", status.outdated.size());
        line(out, "Failed processes", status.failed.size());
        status.versions.forEach((pkg, version) -> line(out, pkg, version + (!status.scopeKnown ? "" :
                status.missing.contains(pkg) ? " not selected" : " selected")));
        for (Map.Entry<Troubleshooting.Step, Troubleshooting.State> check
                : Troubleshooting.evaluate(TroubleshootActivity.facts(status)).entrySet()) {
            line(out, check.getKey().name(), check.getValue());
        }
        return out.toString();
    }

    private static void line(StringBuilder out, String label, Object value) {
        out.append(label).append(": ").append(value).append('\n');
    }
}
