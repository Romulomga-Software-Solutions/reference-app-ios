import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.Lint
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Android Lint com aviso como erro, olhando também o que o módulo usa dos outros (`checkDependencies`), com relatório
 * SARIF para quem quiser ler fora da máquina. As regras do DSKit-Android entram pelo `lintChecks(libs.dskit.lint)` do
 * módulo.
 */
class LintConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.withPlugin("com.android.application") {
                extensions.configure<ApplicationExtension> { lint(Lint::configure) }
            }

            pluginManager.withPlugin("com.android.library") {
                extensions.configure<LibraryExtension> { lint(Lint::configure) }
            }
        }
    }
}

private fun Lint.configure() {
    warningsAsErrors = true
    abortOnError = true
    checkDependencies = true
    xmlReport = true
    sarifReport = true

    // "Há uma versão mais nova" depende do dia: atualizar dependência é decisão, não erro de build.
    disable += listOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
}
