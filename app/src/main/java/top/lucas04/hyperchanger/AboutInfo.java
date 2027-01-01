// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * What the About page shows: version, repository and authors.
 *
 * <p>The nightly workflow writes {@code assets/about/about.json} and the contributors' avatars
 * (.github/scripts/about_info.sh). A build without them (a local build) falls back to the project
 * repository, maintainer and upstream author, without avatars.
 */
public final class AboutInfo {
    private static final String TAG = "HyperChangerAbout";
    private static final String ASSET_DIR = "about/";
    private static final String GITHUB = "https://github.com/";
    static final String PROJECT_REPO = "Lucas04-nhr/HyperChanger";
    private static final String MAINTAINER = "Lucas04-nhr";
    private static final String UPSTREAM = "ColdP";

    public static final class Person {
        public final boolean upstream;
        public final String login;
        public String name;
        public final String url;
        public Bitmap avatar;

        private Person(String login) {
            this.login = login;
            upstream = UPSTREAM.equals(login);
            name = login;
            url = GITHUB + login + (upstream ? "/HyperChanger" : "");
        }
    }

    public String versionName = "—";
    public long versionCode;
    public String repo = PROJECT_REPO;
    public String repoUrl = GITHUB + PROJECT_REPO;
    public String commit;
    public final List<Person> people = new ArrayList<>();

    /** "1.0.0 (1000)" */
    public String versionText() {
        return versionName + " (" + versionCode + ")";
    }

    /** The first 7 characters of the commit, or null for a build without the workflow data. */
    public String shortCommit() {
        if (commit == null || commit.isEmpty()) return null;
        return commit.length() > 7 ? commit.substring(0, 7) : commit;
    }

    public String commitUrl() {
        return repoUrl + "/commit/" + commit;
    }

    /** The app's version name, for the settings row (no workflow data needed). */
    public static String versionName(Context ctx) {
        try {
            return ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName;
        } catch (Throwable e) {
            return null;
        }
    }

    /** Reads the version and the workflow data; call it off the main thread (it decodes images). */
    public static AboutInfo load(Context ctx) {
        AboutInfo info = new AboutInfo();
        info.commit = BuildConfig.BUILD_COMMIT;
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            info.versionName = pi.versionName;
            info.versionCode = pi.getLongVersionCode();
        } catch (Throwable e) {
            Log.w(TAG, "Could not read the version", e);
        }

        JSONObject json = null;
        try (InputStream in = ctx.getAssets().open(ASSET_DIR + "about.json")) {
            json = new JSONObject(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (Throwable e) {
            Log.i(TAG, "No about.json (local build): " + e.getClass().getSimpleName());
        }
        if (json != null) {
            info.repo = json.optString("repository", info.repo);
            info.repoUrl = json.optString("url", GITHUB + info.repo);
            info.commit = json.optString("commit", info.commit);
        }
        JSONArray contributors = json != null ? json.optJSONArray("contributors") : null;
        info.people.add(readPerson(ctx, contributors, MAINTAINER));
        info.people.add(readPerson(ctx, contributors, UPSTREAM));
        return info;
    }

    private static Person readPerson(Context ctx, JSONArray contributors, String login) {
        Person person = new Person(login);
        for (int i = 0; contributors != null && i < contributors.length(); i++) {
            JSONObject entry = contributors.optJSONObject(i);
            if (entry == null || !login.equalsIgnoreCase(entry.optString("login"))) continue;
            String name = entry.optString("name");
            if (!person.upstream && !name.isEmpty()) person.name = name;
            String avatar = entry.optString("avatar");
            if (!avatar.isEmpty()) person.avatar = readBitmap(ctx, ASSET_DIR + avatar);
            break;
        }
        return person;
    }

    private static Bitmap readBitmap(Context ctx, String path) {
        try (InputStream in = ctx.getAssets().open(path)) {
            return BitmapFactory.decodeStream(in);
        } catch (Throwable e) {
            Log.w(TAG, "Could not read " + path, e);
            return null;
        }
    }
}
