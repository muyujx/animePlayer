pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
    }
}

dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositories {
        mavenCentral()
    }
}

rootProject.name = "animePlayer"
include(":app:android")
include(":app:desktop")
include(":app:shared:ui-foundation")
include(":app:shared:ui-home")
include(":app:shared:ui-player")
include(":app:shared:application")
include(":app:shared:video-player")
include(":app:shared:datasource-bangumi")
include(":app:shared:favorite")
include(":utils:logging")
include(":utils:serialization")
include(":utils:coroutines")
