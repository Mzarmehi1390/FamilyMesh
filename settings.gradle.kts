pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "FamilyMesh"
include(":app", ":core:common", ":core:storage", ":core:designsystem", ":core:identity", ":core:crypto", ":core:transport", ":core:messaging")
