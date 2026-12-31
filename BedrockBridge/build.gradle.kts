plugins {
    java
}

group = "io.github.exehorizon423"
version = "2.0.0"

repositories {
    mavenCentral()
    maven(url = "https://repo.papermc.io/repository/maven-public/") {
        name = "papermc"
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.1.build.+")
    // Paper ships Gson at runtime; we only need it at compile time.
    compileOnly("com.google.code.gson:gson:2.11.0")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.processResources {
    // Geyser, Floodgate and their licenses are placed in ./bundled by the CI workflow (see .github/workflows).
    from("bundled") {
        into("bundled")
    }
    from("THIRD_PARTY_NOTICES.md")
    inputs.property("version", project.version)
    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}

tasks.jar {
    archiveFileName.set("BedrockBridge.jar")
}
