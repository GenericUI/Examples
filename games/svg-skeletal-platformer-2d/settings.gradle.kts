pluginManagement {
    fun realBuildDir(path: String): String =
        file(path).let { if (it.exists()) it.toPath().toRealPath().toString() else path }

    includeBuild(realBuildDir("../../../lib/knode/jest/gradle-plugin"))
    includeBuild(realBuildDir("../../../lib/knode"))
    includeBuild(realBuildDir("../../.."))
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

rootProject.name = "svg-skeletal-platformer-2d"
fun realBuildDir(path: String): String =
    file(path).let { if (it.exists()) it.toPath().toRealPath().toString() else path }

includeBuild(realBuildDir("../../../lib/knode"))
includeBuild(realBuildDir("../../.."))
