package io.github.exehorizon423.bedrockbridge;

import org.bukkit.Bukkit;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Downloads, verifies and updates the managed plugins. Blocking: run it off the main thread. */
final class Installer {
    enum Status { INSTALLED, UPDATE_STAGED, UP_TO_DATE, EXTERNAL, DISABLED, FAILED }

    record Result(Component component, Status status, String detail) {
    }

    private final BedrockBridgePlugin plugin;

    Installer(BedrockBridgePlugin plugin) {
        this.plugin = plugin;
    }

    List<Result> run(boolean checkUpdates) {
        List<Result> results = new ArrayList<>();
        for (Component component : Component.values()) {
            results.add(handle(component, checkUpdates));
        }
        return results;
    }

    private Result handle(Component component, boolean checkUpdates) {
        if (!plugin.getConfig().getBoolean("components." + component.configKey, true)) {
            return new Result(component, Status.DISABLED, "turned off in config.yml");
        }
        File pluginsDir = plugin.getDataFolder().getParentFile();
        File managed = new File(pluginsDir, component.managedJar);
        try {
            if (!managed.isFile()) {
                if (isInstalledByUser(component, pluginsDir)) {
                    return new Result(component, Status.EXTERNAL, "already installed by you, left untouched");
                }
                Release stored = store(component, component.fetchLatest(), managed.toPath());
                plugin.rememberVersion(component, stored.version());
                return new Result(component, Status.INSTALLED, stored.version());
            }
            if (!checkUpdates) {
                return new Result(component, Status.UP_TO_DATE, "installed");
            }

            Release latest = component.fetchLatest();
            if (Http.hash(managed.toPath(), latest.hashAlgorithm()).equalsIgnoreCase(latest.hash())) {
                plugin.rememberVersion(component, latest.version());
                return new Result(component, Status.UP_TO_DATE, latest.version());
            }

            // Bukkit swaps files from the update folder in on the next start, so we never
            // overwrite a jar that is currently loaded.
            Path updateDir = Bukkit.getUpdateFolderFile().toPath();
            Files.createDirectories(updateDir);
            Path staged = updateDir.resolve(component.managedJar);
            if (Files.isRegularFile(staged)
                    && Http.hash(staged, latest.hashAlgorithm()).equalsIgnoreCase(latest.hash())) {
                return new Result(component, Status.UPDATE_STAGED, latest.version() + " (already downloaded)");
            }
            Release stored = store(component, latest, staged);
            return new Result(component, Status.UPDATE_STAGED, stored.version());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Result(component, Status.FAILED, "interrupted");
        } catch (Exception e) {
            return new Result(component, Status.FAILED, e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    /** True if a jar or loaded plugin for this component exists that we did not install. */
    private boolean isInstalledByUser(Component component, File pluginsDir) {
        if (Bukkit.getPluginManager().getPlugin(component.pluginName) != null) {
            return true;
        }
        File[] files = pluginsDir.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".jar"));
        if (files == null) {
            return false;
        }
        for (File file : files) {
            String name = file.getName().toLowerCase(Locale.ROOT);
            for (String prefix : component.jarPrefixes) {
                if (name.startsWith(prefix)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Downloads a release to a temp file, verifies its checksum, then moves it into place.
     * If the checksum does not match (the "latest" build may have changed mid-download),
     * it asks for the latest release again and retries once.
     */
    private Release store(Component component, Release release, Path target) throws IOException, InterruptedException {
        Path tmpDir = plugin.getDataFolder().toPath().resolve("tmp");
        Files.createDirectories(tmpDir);
        Path tmp = tmpDir.resolve(component.managedJar + ".part");
        Release current = release;
        for (int attempt = 0; attempt < 2; attempt++) {
            Http.download(current.url(), tmp);
            String actual = Http.hash(tmp, current.hashAlgorithm());
            if (actual.equalsIgnoreCase(current.hash())) {
                move(tmp, target);
                return current;
            }
            Files.deleteIfExists(tmp);
            if (attempt == 0) {
                current = component.fetchLatest();
            }
        }
        throw new IOException("checksum mismatch for " + component.displayName + " (download refused)");
    }

    private static void move(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
