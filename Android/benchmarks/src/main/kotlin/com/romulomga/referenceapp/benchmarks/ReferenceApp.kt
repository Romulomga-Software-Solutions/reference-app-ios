package com.romulomga.referenceapp.benchmarks

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

/**
 * O app medido: as variantes do plugin (`nonMinifiedRelease`, `benchmarkRelease`) ganham o sufixo `.benchmark` no
 * convention plugin, para nunca substituírem o app de loja no celular de teste.
 */
const val PACKAGE = "com.romulomga.referenceapp.benchmark"

/** O quanto esperar por uma tela: a primeira abertura cria o banco, e Feriados e Bancos vão à rede. */
private const val TIMEOUT_MILLIS = 10_000L

/** As abas, pelo rótulo da barra (`strings.xml` do app), na ordem do `TopLevelDestination`. */
enum class Tab(val label: String) {
    ITEMS("Itens"),
    HOLIDAYS("Feriados"),
    BANKS("Bancos"),
    SETTINGS("Ajustes")
}

/** Abre o app e espera as abas (o banco aberto): a raiz da aba Itens, com o título e o rótulo da barra. */
fun MacrobenchmarkScope.openApp() {
    pressHome()
    startActivityAndWait()

    waitForTab(Tab.ITEMS)
}

/** Toca a aba e espera a raiz dela: o título, nunca o conteúdo, que depende da rede. */
fun MacrobenchmarkScope.openTab(tab: Tab) {
    val item = checkNotNull(device.wait(Until.findObject(By.text(tab.label)), TIMEOUT_MILLIS)) { "a barra não mostrou ${tab.label}" }

    item.click()

    waitForTab(tab)
}

private fun MacrobenchmarkScope.waitForTab(tab: Tab) {
    val title = when (tab) {
        Tab.HOLIDAYS -> By.textStartsWith("Feriados de")
        else -> By.text(tab.label)
    }

    // Com o rótulo da barra, o título da raiz é o segundo texto igual (Feriados tem o ano no título).
    val expected = if (tab == Tab.HOLIDAYS) 1 else 2

    check(device.wait(Until.hasObject(title), TIMEOUT_MILLIS)) { "a aba ${tab.label} não abriu" }

    check(waitUntil { device.findObjects(title).size >= expected }) { "a raiz da aba ${tab.label} não apareceu" }

    device.waitForIdle()
}

private fun waitUntil(condition: () -> Boolean): Boolean {
    val deadline = System.currentTimeMillis() + TIMEOUT_MILLIS

    while (System.currentTimeMillis() < deadline) {
        if (condition()) return true

        Thread.sleep(100)
    }

    return false
}
