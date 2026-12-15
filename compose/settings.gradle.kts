pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "compose-raven"

include(
    ":compose-raven-native",
    ":compose-raven-ui",
    ":compose-raven-foundation",
    ":compose-raven-material-icons-core",
    ":compose-raven-material-icons-extended",
    ":compose-raven-vulkan",
    ":compose-raven-opengl",
    ":compose-raven-map",
    ":compose-raven-lottie",
    ":compose-raven-navigation3",
    ":compose-raven-decompose",
    ":compose-raven-circuit",
    ":compose-raven-xml",
    ":compose-raven-ui-test",
    ":compose-raven-test",
    ":raven-mcp",
    ":compose-raven-mcp",
    ":samples:animations",
    ":samples:hello",
    ":samples:carousel",
    ":samples:plot",
    ":samples:charts",
    ":samples:icons",
    ":samples:diff-view",
    ":samples:web-view",
    ":samples:map",
    ":samples:lottie",
    ":samples:navigation",
    ":samples:sqlite-browser",
    ":samples:pdf",
    ":samples:git-history",
    ":samples:studio",
    ":samples:blocks",
    ":samples:board",
    ":samples:sketch",
    ":samples:music",
    ":samples:components",
    ":samples:editor",
    ":samples:effects",
    ":samples:viewport-opengl",
    ":samples:viewport-vulkan",
    ":samples:glass",
    ":samples:notepad",
    ":samples:notes",
    ":samples:overlay",
    ":samples:resources",
    ":samples:resources-embedded",
    ":samples:themes",
    ":samples:workspace",
    ":samples:xml-translator",
    ":samples:xml-examples",
    ":tools:raven-xml2compose",
    ":spikes:nested-frames",
    ":spikes:maps",
    ":spikes:navigation3",
    ":spikes:decompose",
    ":spikes:voyager",
    ":spikes:circuit",
    ":spikes:thorvg",
)

// The navigation modules live together in navigation/, their Gradle paths kept.
project(":compose-raven-navigation3").projectDir = file("navigation/compose-raven-navigation3")
project(":compose-raven-decompose").projectDir = file("navigation/compose-raven-decompose")
project(":compose-raven-circuit").projectDir = file("navigation/compose-raven-circuit")

// Voyager publishes no Linux or Windows variants: its module is built on macOS only.
if (System.getProperty("os.name").startsWith("Mac")) {
    include(":compose-raven-voyager")
    project(":compose-raven-voyager").projectDir = file("navigation/compose-raven-voyager")
}
