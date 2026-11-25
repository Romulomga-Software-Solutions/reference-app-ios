import com.android.build.api.dsl.ApplicationExtension
import com.romulomga.referenceapp.buildlogic.configureApplication
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** O módulo do app: SDKs, Java e Kotlin. O que é só do app (applicationId, build types, assinatura) fica no módulo. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")

            extensions.configure<ApplicationExtension> { configureApplication(this) }
        }
    }
}
