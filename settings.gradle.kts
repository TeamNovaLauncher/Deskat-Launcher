pluginManagement {
    plugins { id("org.jetbrains.compose") version "1.7.3" }
    repositories { gradlePluginPortal(); mavenCentral() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { mavenCentral() }
}
rootProject.name = "DeskatLauncher"
include(":core", ":windows")
