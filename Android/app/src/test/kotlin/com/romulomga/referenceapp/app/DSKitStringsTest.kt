package com.romulomga.referenceapp.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * O padrão do DSKit é inglês, e o app é só pt-BR: cada texto do DSKit tem a cópia em português no app
 * (`res/values/dskit_strings.xml`). Uma string nova do DSKit sem a cópia falha aqui.
 */
class DSKitStringsTest {
    @Test
    fun everyDSKitStringHasItsPortugueseCopy() {
        val dskit = names(File("../DSKit-Android/components/src/main/res/values/strings.xml"))
        val app = names(File("src/main/res/values/dskit_strings.xml"))

        assertEquals(dskit, app)
    }

    private fun names(file: File): Set<String> = Regex("""<string name="(\w+)"""").findAll(file.readText()).map {
        it.groupValues[1]
    }.toSet()
}
