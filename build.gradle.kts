plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.3.0"
}

group = "com.yourname"
version = "1.2.0"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // Target IDE — use Community to keep the sandbox lightweight.
        // Switch to intellijIdeaUltimate("2024.1") if you need Ultimate-only APIs.
        intellijIdeaCommunity("2024.1")

        // Bundled Java plugin — required for JavaFileType, Java PSI, and Java module APIs.
        bundledPlugin("com.intellij.java")
    }
}

intellijPlatform {

    pluginConfiguration {
        ideaVersion {
            // Minimum IDE build the plugin supports (2024.1 = build 241).
            sinceBuild = "241"
            // Allow installation on current 2026.1 IDE builds (IU-261.*).
            untilBuild = "261.*"
        }
    }
}
