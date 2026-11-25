import androidx.baselineprofile.gradle.consumer.BaselineProfileConsumerExtension
import androidx.baselineprofile.gradle.producer.BaselineProfileProducerExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.romulomga.referenceapp.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * O baseline profile, dos dois lados (o plugin `androidx.baselineprofile` de cada um):
 * - **no app:** o `profileinstaller`, o perfil gerado que entra no release (`src/release/generated/baselineProfiles/`,
 *   no git) e o startup profile (`dexLayoutOptimization`). O perfil só é gerado sob demanda, num aparelho:
 *   `./gradlew :app:generateReleaseBaselineProfile`; o build de loja usa o arquivo que está no git.
 * - **no `:benchmarks`:** os geradores e as medições rodam no aparelho conectado, não num emulador gerenciado.
 *
 * As variantes que o plugin cria (`nonMinifiedRelease` para gerar, `benchmarkRelease` para medir) copiam o release, não
 * são depuráveis e ganham o sufixo `.benchmark`: instaladas no celular de teste, nunca substituem o app de loja.
 */
class BaselineProfileConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("androidx.baselineprofile")

            pluginManager.withPlugin("com.android.application") {
                // O plugin cria os dois tipos no `finalizeDsl` dele, copiando o release: o sufixo vem depois, no nosso.
                extensions.configure<ApplicationAndroidComponentsExtension> {
                    finalizeDsl { android ->
                        android.buildTypes
                            .filter { it.name.startsWith(BENCHMARK) || it.name.startsWith(NON_MINIFIED) }
                            .forEach { it.applicationIdSuffix = SUFFIX }
                    }
                }

                extensions.configure<BaselineProfileConsumerExtension> {
                    automaticGenerationDuringBuild = false
                    dexLayoutOptimization = true
                }

                dependencies {
                    add("implementation", libs.findLibrary("androidx-profileinstaller").get())
                }
            }

            pluginManager.withPlugin("com.android.test") {
                extensions.configure<BaselineProfileProducerExtension> {
                    useConnectedDevices = true
                }
            }
        }
    }
}

private const val BENCHMARK = "benchmark"

private const val NON_MINIFIED = "nonMinified"

private const val SUFFIX = ".benchmark"
