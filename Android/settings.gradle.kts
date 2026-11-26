pluginManagement {
    // Os convention plugins do app (`referenceapp.*`): a configuração de build mora lá, não nos módulos.
    includeBuild("build-logic")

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

rootProject.name = "ReferenceApp"

// DSKit e CoreKit como submódulos numa tag, compilados junto (como os pacotes SPM no iOS).
includeBuild("DSKit-Android")
includeBuild("CoreKit-Android")

include(":app")
include(":architecture")
include(":benchmarks")
