pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "HEIDER-CCTV"

include(":app")
include(":core:database")
include(":core:security")
include(":core:onvif")
include(":core:rtsp-player")
include(":core:recording")
include(":core:motion")
include(":core:notifications")
include(":core:ptz")
include(":core:audio")
include(":core:remote-access")
include(":feature:cameras")
include(":feature:settings")
