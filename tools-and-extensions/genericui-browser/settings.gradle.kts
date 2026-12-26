pluginManagement {
    fun realBuildDir(path: String): String =
        file(path).let { if (it.exists()) it.toPath().toRealPath().toString() else path }

    includeBuild(realBuildDir("../../../lib/knode/jest/gradle-plugin"))
    includeBuild(realBuildDir("../../../lib/knode/npm-gradle-plugin"))
    includeBuild(realBuildDir("../../../lib/knode"))
    includeBuild(realBuildDir("../../.."))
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

rootProject.name = "genericui-browser"

fun realBuildDir(path: String): String =
    file(path).let { if (it.exists()) it.toPath().toRealPath().toString() else path }

includeBuild(realBuildDir("../../../lib/knode"))
includeBuild(realBuildDir("../../.."))
includeBuild(realBuildDir("../../../lib/NJS"))
