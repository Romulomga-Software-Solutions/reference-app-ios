import io.github.takahirom.roborazzi.RoborazziExtension
import com.romulomga.referenceapp.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Capturas das telas com o Roborazzi, no Robolectric (sem emulador), com o Accessibility Test Framework junto, pelo
 * `screenshot-testing` do DSKit-Android; aqui fica o que o app ainda põe (o plugin e a atividade vazia do debug). As
 * imagens ficam em `screenshots/` do módulo, no git: gravar com `recordRoborazziDebug` e conferir com
 * `verifyRoborazziDebug`, no Mac (o Linux desenha a fonte diferente, a mesma razão do DSKit-Android). O
 * `testDebugUnitTest` comum não compara pixel, mas o ATF falha em erro do mesmo jeito.
 */
class RoborazziConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("io.github.takahirom.roborazzi")

            extensions.configure<RoborazziExtension> {
                outputDir.set(layout.projectDirectory.dir("screenshots"))
            }

            dependencies {
                // O ajudante do DSKit (`DSScreenshotTest`, `captureDSScreen`), que traz Robolectric, Roborazzi e o ATF.
                add("testImplementation", libs.findLibrary("dskit-screenshot-testing").get())

                // A `ComponentActivity` vazia onde o teste desenha a tela: só no debug, nunca no APK de loja.
                add("debugImplementation", libs.findLibrary("compose-ui-test-manifest").get())
            }
        }
    }
}
