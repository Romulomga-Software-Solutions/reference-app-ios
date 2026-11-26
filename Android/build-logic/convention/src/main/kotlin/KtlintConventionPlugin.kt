import com.romulomga.referenceapp.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.JavaExec
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.register

/**
 * O estilo do código, o mesmo do `CoreKit-Android/ktlint.gradle` (o `.editorconfig` da raiz manda), com a versão no
 * catálogo. `ktlint` confere e entra no `check`; `ktlintFormat` corrige.
 */
class KtlintConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val ktlint = configurations.create("ktlint")

            dependencies {
                add(ktlint.name, libs.findLibrary("ktlint-cli").get())
            }

            val check = tasks.register<JavaExec>("ktlint") {
                group = "verification"
                description = "Check Kotlin code style."
                classpath = ktlint
                mainClass.set("com.pinterest.ktlint.Main")
                args("src/**/*.kt")

                // Sem entradas e saídas declaradas a tarefa rodava sempre, mesmo sem nada mudado.
                inputs.files(fileTree("src") { include("**/*.kt") }, rootProject.file(".editorconfig")).withPropertyName("sources")

                val marker = layout.buildDirectory.file("ktlint/ok")

                outputs.file(marker)
                doLast { marker.get().asFile.writeText("") }
            }

            pluginManager.withPlugin("base") { tasks.named("check") { dependsOn(check) } }

            // O classpath do ktlint do catálogo, gravado uma vez: o hook do Claude Code (.claude/hooks/post_edit.py) roda
            // o ktlint direto, só no arquivo editado, em ~1 s, sem passar pelo Gradle.
            tasks.register("ktlintClasspath") {
                group = "verification"
                description = "Write the ktlint classpath for running it on one file."
                val output = layout.buildDirectory.file("ktlint/classpath.txt")
                val files = ktlint
                outputs.file(output)
                doLast { output.get().asFile.writeText(files.joinToString(java.io.File.pathSeparator) { it.absolutePath }) }
            }

            tasks.register<JavaExec>("ktlintFormat") {
                group = "formatting"
                description = "Fix Kotlin code style deviations."
                classpath = ktlint
                mainClass.set("com.pinterest.ktlint.Main")
                args("-F", "src/**/*.kt")
                jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
            }
        }
    }
}
