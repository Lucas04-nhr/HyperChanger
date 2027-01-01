// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
// Adapted from ModuleLogExporter.java of Hyper eSIM.

package top.lucas04.hyperchanger;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.IOException;
import java.io.OutputStream;
import java.io.FileInputStream;
import android.content.Context;

/** Publishes the same filtered archive as the log viewer. */
final class ModuleLogExporter {
    static final class Export {
        final String path;
        /** False without root: the hooks run in other processes, whose log this app cannot read. */
        final boolean hasModuleLog;

        private Export(String path, boolean hasModuleLog) {
            this.path = path;
            this.hasModuleLog = hasModuleLog;
        }
    }

    private ModuleLogExporter() {}

    /** Blocks: it reads the log with root. */
    static Export export(Context app) throws IOException {
        LogArchive archive = ModuleLogEnvironmentKt.prepareLogArchive(app);
        String name = archive.getFile().getName();
        ContentResolver resolver = app.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, name);
        values.put(MediaStore.Downloads.MIME_TYPE, "application/zip");
        values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        values.put(MediaStore.Downloads.IS_PENDING, 1);
        Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IOException("Could not create Download entry");
        try {
            try (OutputStream output = resolver.openOutputStream(uri)) {
                if (output == null) throw new IOException("Could not open Download entry");
                try (FileInputStream input = new FileInputStream(archive.getFile())) {
                    input.transferTo(output);
                }
            }
            values.clear();
            values.put(MediaStore.Downloads.IS_PENDING, 0);
            if (resolver.update(uri, values, null, null) != 1) {
                throw new IOException("Could not publish Download entry");
            }
            return new Export(Environment.DIRECTORY_DOWNLOADS + "/" + name, archive.getRefreshed());
        } catch (IOException | RuntimeException e) {
            try {
                resolver.delete(uri, null, null);
            } catch (RuntimeException cleanupError) {
                e.addSuppressed(cleanupError);
            }
            throw e;
        }
    }
}
