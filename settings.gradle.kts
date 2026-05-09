pluginManagement {
    repositories {
        google()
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

rootProject.name = "kajian-transcriber"

include(":app")
include(":core:data")
include(":core:ui")
include(":feature:recorder")
include(":feature:asr")
include(":feature:transcript")
include(":feature:library")
