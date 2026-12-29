pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        mavenCentral()
        // Huawei HMS repository (Wear Engine SDK). Content-filtered to
        // com.huawei.* so existing dependencies never query it and the
        // build is unaffected while the SDK dependency stays disabled.
        // The https form of the codelab's developer.huawei.com/repo/ is
        // not yet verified against current official docs; confirm before
        // enabling the dependency.
        maven {
            url = uri("https://developer.huawei.com/repo/")
            content {
                includeGroupByRegex("com\\.huawei.*")
            }
        }
    }
}

rootProject.name = "WristRoute"
include(":app", ":wear")
