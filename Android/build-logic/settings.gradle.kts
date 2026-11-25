dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }

    // O mesmo catálogo do app: a versão de cada plugin e de cada ferramenta mora num lugar só.
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"

include(":convention")
