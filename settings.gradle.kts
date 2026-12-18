// Gradle'ın kütüphaneleri hangi depolardan indireceğini söyler (Hafta 7 - Lesson 4: Repositories)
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

rootProject.name = "SehirRehberi"
include(":app")
