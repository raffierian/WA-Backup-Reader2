pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); maven { url = uri("https://repo1.maven.org/maven2"); content { includeGroup("org.bouncycastle") } }; mavenCentral() } }
rootProject.name = "WA Backup Reader"
include(":app")
