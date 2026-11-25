import com.android.build.api.dsl.LibraryExtension
import com.romulomga.referenceapp.buildlogic.configureLibrary
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** Um módulo de biblioteca Android do app (o esqueleto ainda não tem um; o `:benchmarks` é de teste, com plugin próprio). */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")

            extensions.configure<LibraryExtension> { configureLibrary(this) }
        }
    }
}
