// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads from the log which hooks each process installed, so that the troubleshooting page can name the
 * one that does not fit the ROM. No Android imports, so the JVM unit tests cover it.
 */
final class HookLog {
    /** A line of "logcat -v threadtime": the process id and the message. */
    private static final Pattern LINE =
            Pattern.compile("^\\S+\\s+\\S+\\s+(\\d+)\\s+\\d+\\s+[A-Z]\\s+HyperChanger\\s*: (.*)$");
    private static final Pattern MODULE = Pattern.compile("^\\[HyperChanger\\]\\[([^\\]]+)] (.+)$");
    private static final Pattern RESULT = Pattern.compile("^([\\w.]+(?::\\w+)?): (.+) (installed|failed)$");
    private static final Pattern THROWABLE = Pattern.compile("^[\\w.$]+(?:Exception|Error)\\b.*");

    private HookLog() {}

    /**
     * The hooks by process name, with an empty error for those that are installed. Holds only what the
     * latest run of each process logged.
     */
    static Map<String, Map<String, String>> parse(String log) {
        Map<String, Map<String, String>> found = new LinkedHashMap<>();
        Map<String, String> pids = new HashMap<>();
        // The failure that the next line may explain, because the exception follows the message
        Map<String, String> failed = null;
        String failedName = null;
        String failedPid = null;
        for (String line : log.split("\\r?\\n")) {
            Matcher module = MODULE.matcher(line);
            if (module.matches()) {
                String text = module.group(2);
                boolean failure = text.startsWith("Could not install ") || text.startsWith("Failed to install ") || text.endsWith(" failed");
                if (failure || text.startsWith("Installed ") || text.contains(" installed")) {
                    String name = text.replaceFirst("^(Could not install |Failed to install |Installed )", "")
                            .replaceFirst(" (installed|failed).*", "");
                    found.computeIfAbsent(module.group(1), key -> new LinkedHashMap<>()).put(name, failure ? "failed" : "");
                }
                continue;
            }
            Matcher match = LINE.matcher(line);
            if (!match.matches()) continue;
            String pid = match.group(1);
            String message = match.group(2);
            if (failed != null && pid.equals(failedPid) && THROWABLE.matcher(message).matches()) {
                failed.put(failedName, message);
                failed = null;
                continue;
            }
            Matcher result = RESULT.matcher(message);
            if (!result.matches()) continue;
            String process = result.group(1);
            if (!pid.equals(pids.put(process, pid))) found.put(process, new LinkedHashMap<>());
            Map<String, String> hooks = found.get(process);
            String name = result.group(2);
            failed = null;
            if (result.group(3).equals("installed")) {
                hooks.put(name, "");
            } else {
                hooks.put(name, "failed");
                failed = hooks;
                failedName = name;
                failedPid = pid;
            }
        }
        return found;
    }
}
