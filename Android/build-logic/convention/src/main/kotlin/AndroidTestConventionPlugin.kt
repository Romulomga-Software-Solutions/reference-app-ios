import com.android.build.api.dsl.TestExtension
import com.romulomga.referenceapp.buildlogic.configureTest
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** Um módulo de teste num aparelho (`com.android.test`), como o `:benchmarks`: SDKs, Java e Kotlin. */
class AndroidTestConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.test")

            extensions.configure<TestExtension> { configureTest(this) }
        }
    }
}
