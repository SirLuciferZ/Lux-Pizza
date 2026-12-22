pluginManagement {
    repositories {
        // Huawei Cloud mirror of Google Maven. dl.google.com returns 404 for artifacts on this network.
        maven(url = "https://repo.huaweicloud.com/repository/maven/") {
            content {
                includeGroupByRegex("androidx\\..*")
                includeGroupByRegex("com\\.android.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven(url = "https://repo.huaweicloud.com/repository/maven/") {
            content {
                includeGroupByRegex("androidx\\..*")
                includeGroupByRegex("com\\.android.*")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "LUX"
include(":app")
