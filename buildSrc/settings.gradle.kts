// 参考 animeko buildSrc/settings.gradle.kts
// 引用父项目的 libs.versions.toml

rootProject.name = "animePlayer-buildSrc"

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}
