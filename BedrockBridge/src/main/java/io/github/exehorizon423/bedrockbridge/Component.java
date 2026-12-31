package io.github.exehorizon423.bedrockbridge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.List;

/**
 * The plugins BedrockBridge sets up.
 * Geyser and Floodgate (by the GeyserMC project, MIT license) are bundled inside this jar at build time.
 * ViaVersion is downloaded when the server starts.
 */
enum Component {
    GEYSER("geyser", "Geyser", "Geyser-Spigot", "Geyser-Spigot.jar", true,
            List.of("geyser-spigot", "geyser-paper")),
    FLOODGATE("floodgate", "Floodgate", "floodgate", "floodgate-spigot.jar", true,
            List.of("floodgate")),
    VIAVERSION("viaversion", "ViaVersion", "ViaVersion", "ViaVersion.jar", false,
            List.of("viaversion"));

    final String configKey;
    final String displayName;
    /** Name the plugin registers with the server (plugin.yml "name"). */
    final String pluginName;
    /** File name used in the plugins folder. */
    final String managedJar;
    /** True if the jar ships inside BedrockBridge (resource "bundled/&lt;managedJar&gt;"). */
    final boolean bundled;
    /** Lower-case file name prefixes that mean "someone already installed this". */
    final List<String> jarPrefixes;

    Component(String configKey, String displayName, String pluginName, String managedJar,
              boolean bundled, List<String> jarPrefixes) {
        this.configKey = configKey;
        this.displayName = displayName;
        this.pluginName = pluginName;
        this.managedJar = managedJar;
        this.bundled = bundled;
        this.jarPrefixes = jarPrefixes;
    }

    /** Latest release from the network. Only for components that are not bundled. */
    Release fetchLatest() throws IOException, InterruptedException {
        if (this != VIAVERSION) {
            throw new IllegalStateException(displayName + " is bundled and is never downloaded");
        }
        return modrinth("viaversion");
    }

    /** Modrinth API: newest release of a project. */
    private static Release modrinth(String slug) throws IOException, InterruptedException {
        JsonArray versions = Http.getJson("https://api.modrinth.com/v2/project/" + slug + "/version").getAsJsonArray();
        for (JsonElement element : versions) {
            JsonObject version = element.getAsJsonObject();
            if (!version.has("version_type") || !"release".equals(version.get("version_type").getAsString())) {
                continue;
            }
            JsonObject chosen = null;
            for (JsonElement fileElement : version.getAsJsonArray("files")) {
                JsonObject file = fileElement.getAsJsonObject();
                if (file.has("primary") && file.get("primary").getAsBoolean()) {
                    chosen = file;
                    break;
                }
                if (chosen == null) {
                    chosen = file;
                }
            }
            if (chosen == null) {
                continue;
            }
            String sha512 = chosen.getAsJsonObject("hashes").get("sha512").getAsString();
            return new Release(version.get("version_number").getAsString(),
                    chosen.get("url").getAsString(), "SHA-512", sha512);
        }
        throw new IOException("No release found on Modrinth for " + slug);
    }
}
