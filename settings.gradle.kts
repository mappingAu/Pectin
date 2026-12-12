pluginManagement {
    repositories {
        // Fast mirrors first (China network); the canonical repositories remain
        // as fallbacks so builds still work outside this network.
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
        google()
        mavenCentral()
    }
}

rootProject.name = "Pectin"

include(":app")
include(":core:designsystem")
include(":core:adblock")
include(":core:data")
include(":core:browser")
