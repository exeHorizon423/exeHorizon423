package io.github.exehorizon423.bedrockbridge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.List;

/** The third-party plugins BedrockBridge manages. */
enum Component {
    GEYSER("geyser", "Geyser", "Geyser-Spigot", "Geyser-Spigot.jar",
            List.of("geyser-spigot", "geyser-paper")) {
        @Override
        Release fetchLatest() throws IOException, InterruptedException {
            return geyserMc("geyser");
        }
    },
    FLOODGATE("floodgate", "Floodgate", "floodgate", "floodgate-spigot.jar",
            List.of("floodgate")) {
        @Override
        Release fetchLatest() throws IOException, InterruptedException {
            return geyserMc("floodgate");
        }
    },
    VIAVERSION("viaversion", "ViaVersion", "ViaVersion", "ViaVersion.jar",
            List.of("viaversion")) {
        @Override
        Release fetchLatest() throws IOException, InterruptedException {
            return modrinth("viaversion");
        }
    };

    final String configKey;
    final String displayName;
    /** Name the plugin registers with the server (plugin.yml "name"). */
    final String pluginName;
    /** File name we use when we install it ourselves. */
    final String managedJar;
    /** Lower-case file name prefixes that mean "someone already installed this". */
    final List<String> jarPrefixes;

    Component(String configKey, String displayName, String pluginName, String managedJar, List<String> jarPrefixes) {
        this.configKey = configKey;
        this.displayName = displayName;
        this.pluginName = pluginName;
        this.managedJar = managedJar;
        this.jarPrefixes = jarPrefixes;
    }

    abstract Release fetchLatest() throws IOException, InterruptedException;

    /** GeyserMC download API (Geyser and Floodgate). */
    private static Release geyserMc(String project) throws IOException, InterruptedException {
        String base = "https://download.geysermc.org/v2/projects/" + project + "/versions/latest/builds/latest";
        JsonObject info = Http.getJson(base).getAsJsonObject();
        JsonObject spigot = info.getAsJsonObject("downloads").getAsJsonObject("spigot");
        String sha256 = spigot.get("sha256").getAsString();
        String build = info.has("build") ? "build " + info.get("build").getAsString() : "latest";
        String version = info.has("version") ? info.get("version").getAsString() + " " : "";
        return new Release(version + build, base + "/downloads/spigot", "SHA-256", sha256);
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
