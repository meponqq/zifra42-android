pluginManagement {
    // Плагины AGP и Kotlin Compose скачиваются из Google и Maven Central.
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
    // Все зависимости объявляются в модулях, а не в отдельных repositories.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "zifra42-android"
// Единственный Android-модуль на этом этапе. feature-модули не выделять,
// пока в них нет самостоятельной границы или повторного использования.
include(":app")
