pluginManagement {
    includeBuild("../../../lib/knode/jest/gradle-plugin")
    includeBuild("../../../lib/knode")
    includeBuild("../../..")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("com.nexustools.genericui.settings")
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "code-editor-and-regex-tester"

includeBuild("../../../lib/knode")
includeBuild("../../..")
