// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
// Adapted from Onboarding.java of Hyper eSIM.

package top.lucas04.hyperchanger;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.io.IOException;
import java.util.List;
import top.lucas04.hyperchanger.InfoPageActivity.Section;

/**
 * The first-run pages: what they say and whether the user agreed to the legal and privacy
 * statement. {@link MainActivity} opens {@link OnboardingActivity} until then, so the app makes no
 * network request before. The hooks do not check the agreement; withdrawing it turns their
 * master switch off.
 */
final class Onboarding {
    /** The wizard's start page. */
    static final int STEP_START = 0;
    static final int STEP_WELCOME = 1;
    static final int STEP_LEGAL = 2;
    static final int STEP_SETUP = 3;
    /** The wizard's finish page. */
    static final int STEP_DONE = 4;

    /** Raise it when the statement changes in a way users have to agree to again. */
    private static final int STATEMENT_VERSION = 1;
    private static final String PREFS = "onboarding";
    private static final String KEY_ACCEPTED_VERSION = "accepted_statement_version";
    private static volatile Context application;

    static void initialize(Context context) {
        application = context.getApplicationContext();
        ConsentSettings.reconcile(application, isAccepted(application));
    }

    static void requireNetworkConsent() throws IOException {
        Context app = application;
        if (app == null || !isAccepted(app)) throw new IOException("Network consent required");
    }

    private Onboarding() {}

    static boolean isAccepted(Context context) {
        return prefs(context).getInt(KEY_ACCEPTED_VERSION, 0) >= STATEMENT_VERSION;
    }

    static void accept(Context context) {
        prefs(context).edit().putInt(KEY_ACCEPTED_VERSION, STATEMENT_VERSION).apply();
        ConsentSettings.reconcile(context.getApplicationContext(), true);
    }

    static void withdraw(Activity activity) {
        Context app = activity.getApplicationContext();
        ConsentSettings.rememberMaster(app);
        prefs(app).edit().remove(KEY_ACCEPTED_VERSION).apply();
        try {
            UpdateChecker.cancelDownload(activity);
        } catch (RuntimeException e) {
            android.util.Log.w("HyperChanger", "Could not cancel the update download", e);
        }
        new Thread(() -> {
            boolean off = ConsentSettings.applyMaster(app, false);
            new Handler(Looper.getMainLooper()).post(() -> {
                Toast.makeText(app, off ? R.string.consent_withdrawn : R.string.consent_withdrawn_hooks_on,
                        Toast.LENGTH_LONG).show();
                for (ActivityManager.AppTask task : app.getSystemService(ActivityManager.class).getAppTasks()) {
                    task.finishAndRemoveTask();
                }
            });
        }, "HyperChanger-Withdraw").start();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static String title(Context context, int step) {
        return context.getString(step == STEP_LEGAL ? R.string.legal_title
                : step == STEP_SETUP ? R.string.onboarding_setup_title : R.string.onboarding_welcome_title);
    }

    /** The cards of the welcome and setup steps. */
    static List<Section> sections(Context context, int step) {
        if (step == STEP_SETUP) {
            return List.of(
                    section(context, R.string.onboarding_scope_title, R.string.onboarding_scope_text),
                    section(context, R.string.onboarding_restart_title, R.string.onboarding_restart_text),
                    section(context, R.string.onboarding_versions_title, R.string.onboarding_versions_text));
        }
        return List.of(
                section(context, R.string.onboarding_about_title, R.string.onboarding_about_text),
                section(context, R.string.onboarding_need_title, R.string.onboarding_need_text),
                section(context, R.string.onboarding_original_title, R.string.onboarding_original_text));
    }

    /** The legal and privacy statement; the About page shows it too ({@link LegalActivity}). */
    static List<Section> legal(Context context) {
        String[] titles = context.getResources().getStringArray(R.array.statement_titles);
        String[] notes = context.getResources().getStringArray(R.array.statement_notes);
        List<Section> sections = new java.util.ArrayList<>();
        for (int i = 0; i < titles.length; i++) sections.add(new Section(titles[i]).note(notes[i]));
        return sections;
    }

    private static Section section(Context context, int title, int text) {
        return new Section(context.getString(title)).note(context.getString(text));
    }
}
