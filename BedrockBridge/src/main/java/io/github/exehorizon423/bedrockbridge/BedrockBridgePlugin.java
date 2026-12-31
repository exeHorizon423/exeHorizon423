package io.github.exehorizon423.bedrockbridge;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public final class BedrockBridgePlugin extends JavaPlugin implements TabExecutor {
    private static final String PREFIX = "[BedrockBridge] ";
    private static final List<String> SUBCOMMANDS = List.of("status", "update", "tune", "reload");

    private final AtomicBoolean restartNeeded = new AtomicBoolean();
    private final AtomicBoolean busy = new AtomicBoolean();
    private File stateFile;
    private YamlConfiguration state;
    private Installer installer;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        stateFile = new File(getDataFolder(), "state.yml");
        state = YamlConfiguration.loadConfiguration(stateFile);
        installer = new Installer(this);

        PluginCommand command = getCommand("bedrockbridge");
        if (command != null) {
            command.setExecutor(this);
            command.setTabCompleter(this);
        }

        getLogger().info("Bundles Geyser and Floodgate by the GeyserMC project (MIT license). See THIRD_PARTY_NOTICES.md in the jar.");

        boolean checkUpdates = getConfig().getBoolean("check-updates", true);
        if (getConfig().getBoolean("auto-install", true)) {
            Bukkit.getScheduler().runTaskAsynchronously(this,
                    () -> runSetup(Bukkit.getConsoleSender(), checkUpdates));
        }
        long hours = getConfig().getLong("check-interval-hours", 24);
        if (checkUpdates && hours > 0) {
            long ticks = hours * 60L * 60L * 20L;
            Bukkit.getScheduler().runTaskTimerAsynchronously(this,
                    () -> runSetup(Bukkit.getConsoleSender(), true), ticks, ticks);
        }
    }

    // ---------------------------------------------------------------- setup

    private void runSetup(CommandSender to, boolean checkUpdates) {
        if (!busy.compareAndSet(false, true)) {
            say(to, "A check is already running, please wait.");
            return;
        }
        try {
            List<Installer.Result> results = installer.run(checkUpdates);
            boolean changed = false;
            for (Installer.Result result : results) {
                say(to, result.component().displayName + ": " + describe(result));
                if (result.status() == Installer.Status.INSTALLED
                        || result.status() == Installer.Status.UPDATE_STAGED) {
                    changed = true;
                }
            }
            if (changed) {
                restartNeeded.set(true);
            }
            saveState();

            if (getConfig().getBoolean("geyser-tuning.enabled", true)) {
                say(to, "Geyser config: " + tuneGeyser());
            }
            if (restartNeeded.get()) {
                say(to, "RESTART THE SERVER to load the new/updated plugins.");
            }
        } finally {
            busy.set(false);
        }
    }

    private String tuneGeyser() {
        File pluginsDir = getDataFolder().getParentFile();
        boolean floodgatePresent = Bukkit.getPluginManager().getPlugin("floodgate") != null
                || new File(pluginsDir, Component.FLOODGATE.managedJar).isFile();
        boolean floodgateAuth = getConfig().getBoolean("geyser-tuning.floodgate-auth", true) && floodgatePresent;
        boolean clonePort = getConfig().getBoolean("geyser-tuning.clone-java-port", false);
        return GeyserTuner.apply(pluginsDir, floodgateAuth, clonePort);
    }

    private static String describe(Installer.Result result) {
        return switch (result.status()) {
            case INSTALLED -> "installed " + result.detail();
            case UPDATE_STAGED -> "update " + result.detail() + " prepared, applies after restart";
            case UP_TO_DATE -> "up to date (" + result.detail() + ")";
            case EXTERNAL -> result.detail();
            case DISABLED -> result.detail();
            case FAILED -> "FAILED - " + result.detail();
        };
    }

    private static void say(CommandSender to, String message) {
        to.sendMessage(PREFIX + message);
    }

    // ---------------------------------------------------------------- state

    void rememberVersion(Component component, String version) {
        synchronized (this) {
            state.set(component.configKey + ".version", version);
        }
    }

    private void saveState() {
        synchronized (this) {
            try {
                state.save(stateFile);
            } catch (IOException e) {
                getLogger().warning("Could not save state.yml: " + e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------- commands

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "status" -> status(sender);
            case "update" -> {
                say(sender, "Checking for updates...");
                Bukkit.getScheduler().runTaskAsynchronously(this, () -> runSetup(sender, true));
            }
            case "tune" -> Bukkit.getScheduler().runTaskAsynchronously(this,
                    () -> say(sender, "Geyser config: " + tuneGeyser()));
            case "reload" -> {
                reloadConfig();
                say(sender, "Config reloaded.");
            }
            default -> {
                say(sender, "Usage: /" + label + " [status|update|tune|reload]");
                return false;
            }
        }
        return true;
    }

    private void status(CommandSender sender) {
        say(sender, "Server: " + Bukkit.getVersion());
        File pluginsDir = getDataFolder().getParentFile();
        for (Component component : Component.values()) {
            Plugin loaded = Bukkit.getPluginManager().getPlugin(component.pluginName);
            boolean jarPresent = new File(pluginsDir, component.managedJar).isFile();
            String loadedText = loaded == null
                    ? "not loaded"
                    : "running " + loaded.getPluginMeta().getVersion();
            String fileText = jarPresent ? "jar installed by BedrockBridge" : "no jar from BedrockBridge";
            say(sender, component.displayName + ": " + loadedText + " | " + fileText);
        }
        if (restartNeeded.get()) {
            say(sender, "A restart is needed to load new or updated plugins.");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String typed = args[0].toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String sub : SUBCOMMANDS) {
            if (sub.startsWith(typed)) {
                matches.add(sub);
            }
        }
        return matches;
    }
}
