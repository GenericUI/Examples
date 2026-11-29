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

rootProject.name = "skeletal-arena-3d"
includeBuild("../../../lib/knode")
includeBuild("../../..")
