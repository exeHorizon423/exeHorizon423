package io.github.exehorizon423.bedrockbridge;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Makes a few small, line-based edits to Geyser's config.yml. Comments and layout stay untouched,
 * and a backup is kept the first time we change the file.
 */
final class GeyserTuner {
    private static final Pattern AUTH_TYPE = Pattern.compile("^(\\s*)auth-type:\\s*([A-Za-z_-]+)(\\s*#.*)?$");
    private static final Pattern CLONE_PORT = Pattern.compile("^(\\s*)clone-remote-port:\\s*(true|false)(\\s*#.*)?$");

    private GeyserTuner() {
    }

    /** @return a human-readable summary of what happened. */
    static String apply(File pluginsDir, boolean floodgateAuth, boolean cloneJavaPort) {
        File config = new File(new File(pluginsDir, "Geyser-Spigot"), "config.yml");
        if (!config.isFile()) {
            return "Geyser has not created its config yet. Restart the server once, then run /bedrockbridge tune.";
        }
        try {
            List<String> lines = new ArrayList<>(Files.readAllLines(config.toPath(), StandardCharsets.UTF_8));
            List<String> notes = new ArrayList<>();
            boolean changed = false;
            boolean sawAuth = false;
            boolean sawClone = false;

            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                if (floodgateAuth && !sawAuth) {
                    Matcher m = AUTH_TYPE.matcher(line);
                    if (m.matches()) {
                        sawAuth = true;
                        if (!m.group(2).equalsIgnoreCase("floodgate")) {
                            lines.set(i, m.group(1) + "auth-type: floodgate" + nullToEmpty(m.group(3)));
                            notes.add("auth-type -> floodgate");
                            changed = true;
                        }
                        continue;
                    }
                }
                if (!sawClone) {
                    Matcher m = CLONE_PORT.matcher(line);
                    if (m.matches()) {
                        sawClone = true;
                        String wanted = Boolean.toString(cloneJavaPort);
                        if (!m.group(2).equals(wanted)) {
                            lines.set(i, m.group(1) + "clone-remote-port: " + wanted + nullToEmpty(m.group(3)));
                            notes.add("clone-remote-port -> " + wanted);
                            changed = true;
                        }
                    }
                }
            }

            if (floodgateAuth && !sawAuth) {
                notes.add("could not find 'auth-type' in Geyser's config; please set it to floodgate by hand");
            }
            if (!changed) {
                return notes.isEmpty() ? "Geyser config already fine, nothing changed." : String.join("; ", notes);
            }

            Path backup = new File(config.getParentFile(), "config.yml.bedrockbridge.bak").toPath();
            if (!Files.exists(backup)) {
                Files.copy(config.toPath(), backup, StandardCopyOption.COPY_ATTRIBUTES);
            }
            Files.write(config.toPath(), lines, StandardCharsets.UTF_8);
            return "Updated Geyser config (" + String.join(", ", notes) + "). Restart the server to apply.";
        } catch (IOException e) {
            return "Could not edit Geyser config: " + e.getMessage();
        }
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
