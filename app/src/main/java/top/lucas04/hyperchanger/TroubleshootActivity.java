// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
// Adapted from TroubleshootActivity.java of Hyper eSIM.

package top.lucas04.hyperchanger;

import android.os.Bundle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import top.lucas04.hyperchanger.Troubleshooting.State;
import top.lucas04.hyperchanger.Troubleshooting.Step;

/**
 * Checks everything the module depends on in order and says how to fix the first problem. It also lists
 * the hooks that do not fit the installed versions of the apps.
 */
public final class TroubleshootActivity extends InfoPageActivity {
    private final LogExport logExport = new LogExport(this);
    /** Guards against parallel root checks; touched on the UI thread only. */
    private boolean readingLog;
    /** The log lines of the hooks; null until they were read with root. */
    private volatile String hookLog;

    @Override
    String pageTitle() {
        return getString(R.string.row_troubleshoot);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        readLog();
    }

    @Override
    void refresh(boolean pulled) {
        super.refresh(pulled);
        // Not on every resume: a root prompt pauses the page, so a refusal would ask again at once.
        if (pulled) readLog();
    }

    static Troubleshooting.Facts facts(ModuleStatus status) {
        Troubleshooting.Facts facts = new Troubleshooting.Facts();
        facts.hyperOs = HookSupportKt.isHyperOs();
        facts.moduleActive = status.connected && status.enabled;
        facts.appsInScope = status.scopeKnown && status.outside.isEmpty();
        facts.hooksCurrent = status.targetsKnown && status.outdated.isEmpty() && status.failed.isEmpty();
        return facts;
    }

    @Override
    List<Section> load() {
        ModuleStatus status = ModuleStatus.read(this);
        Map<Step, State> states = Troubleshooting.evaluate(facts(status));
        List<Section> out = new ArrayList<>();
        out.add(SystemStatusActivity.scope(this, status));
        out.add(new Section(getString(R.string.ts_section_next))
                .note(getString(remedy(Troubleshooting.nextProblem(states))))
                .primaryAction(getString(R.string.ts_export_logs), logExport::export));

        Section steps = new Section(getString(R.string.ts_section_steps));
        for (Map.Entry<Step, State> entry : states.entrySet()) {
            State state = entry.getValue();
            steps.line(getString(stepName(entry.getKey())), getString(stateName(state)),
                    state == State.OK ? Boolean.TRUE : state == State.FAILED ? Boolean.FALSE : null, false);
        }
        out.add(steps);
        out.add(hooks());
        return out;
    }

    private Section hooks() {
        Section section = new Section(getString(R.string.ts_section_hooks));
        String log = hookLog;
        if (log == null) return section.note(getString(R.string.ts_hooks_need_root));
        Map<String, Map<String, String>> found = HookLog.parse(log);
        if (found.isEmpty()) return section.note(getString(R.string.ts_hooks_none));
        boolean failed = false;
        for (Map.Entry<String, Map<String, String>> process : found.entrySet()) {
            failed |= addHooks(section, process.getKey(), process.getValue());
        }
        return section.note(getString(failed ? R.string.ts_hooks_note : R.string.ts_hooks_source));
    }

    /** Adds how many hooks of a process are installed and one line per failure. */
    private boolean addHooks(Section section, String process, Map<String, String> results) {
        List<Line> failures = new ArrayList<>();
        results.forEach((name, error) -> {
            if (!error.isEmpty()) failures.add(new Line(name, error, false, true));
        });
        section.line(process,
                getString(R.string.ts_hooks_count, results.size() - failures.size(), results.size()),
                failures.isEmpty(), false);
        section.lines.addAll(failures);
        return !failures.isEmpty();
    }

    /** Reads the log with root in the background, then updates the page. */
    private void readLog() {
        if (readingLog) return;
        readingLog = true;
        runInBackground(() -> {
            hookLog = HookSupportKt.hookMessages(getApplicationContext());
            runOnUiThread(() -> {
                readingLog = false;
                if (isFinishing() || isDestroyed()) return;
                if (hookLog == null) toast(R.string.ts_root_failed);
                refresh(false);
            });
        });
    }

    private static int remedy(Step step) {
        if (step == null) return R.string.ts_all_ok;
        switch (step) {
            case SYSTEM:
                return R.string.ts_fix_system;
            case MODULE:
                return R.string.ts_fix_module;
            case APP_SCOPE:
                return R.string.ts_fix_app_scope;
            default:
                return R.string.ts_fix_hooks;
        }
    }

    private static int stepName(Step step) {
        switch (step) {
            case SYSTEM:
                return R.string.ts_step_system;
            case MODULE:
                return R.string.ts_step_module;
            case APP_SCOPE:
                return R.string.ts_step_app_scope;
            default:
                return R.string.info_hooks;
        }
    }

    private static int stateName(State state) {
        switch (state) {
            case OK:
                return R.string.ts_ok;
            case FAILED:
                return R.string.ts_failed;
            default:
                return R.string.ts_blocked;
        }
    }
}
