import com.romulomga.referenceapp.buildlogic.configureKotlin
import org.gradle.api.Plugin
import org.gradle.api.Project

/** Um módulo Kotlin puro (regras sem Android, como o `:rules` do Homer). */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")

            configureKotlin()
        }
    }
}
