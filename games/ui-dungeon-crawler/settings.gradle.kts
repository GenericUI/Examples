pluginManagement {
    includeBuild("../../../lib/knode/jest/gradle-plugin")
    includeBuild("../../../lib/knode")
    includeBuild("../../..")
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

plugins {
    id("com.nexustools.genericui.settings")
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

rootProject.name = "ui-dungeon-crawler"
includeBuild("../../../lib/knode")
includeBuild("../../..")
