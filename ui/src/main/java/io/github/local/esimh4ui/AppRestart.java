// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package io.github.local.esimh4ui;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/** Rebuilds the UI task without terminating services or the hosting process. */
public final class AppRestart {
    public interface EntryPoint {
        ComponentName restartComponent();
    }

    private AppRestart() {}

    public static void restart(Context context) {
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        ComponentName component = launch == null ? null : launch.getComponent();
        if (component == null && context.getApplicationContext() instanceof EntryPoint entry) {
            component = entry.restartComponent();
        }
        if (component == null) return;
        Intent restart = Intent.makeRestartActivityTask(component);
        restart.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        context.startActivity(restart);
        if (context instanceof Activity) {
            ((Activity) context).overridePendingTransition(0, 0);
        }
    }
}
