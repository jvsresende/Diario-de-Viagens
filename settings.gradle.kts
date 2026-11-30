// Define onde o Gradle busca os plugins (como o Android Gradle Plugin)
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

// Define onde o Gradle busca as bibliotecas usadas no aplicativo
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MeuDiarioDeViagens"
include(":app")
