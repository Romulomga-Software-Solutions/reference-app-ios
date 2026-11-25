package com.romulomga.referenceapp.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation3.runtime.NavKey
import com.romulomga.referenceapp.di.AppModule
import com.romulomga.referenceapp.feature.holidays.navigation.HolidaysKey
import com.romulomga.referenceapp.feature.items.navigation.ItemEditorKey
import com.romulomga.referenceapp.feature.items.navigation.ItemListKey
import io.github.romulomga.corekit.compose.navigation.Navigator
import io.github.romulomga.corekit.compose.navigation.ReceiveDeepLinks
import io.github.romulomga.corekit.compose.navigation.rememberNavigationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * O caminho de um link, com as peças do app: a caixa do `AppModule`, as abas do `TopLevelDestination` e a
 * `ItemEditorKey` dizendo onde mora. A casca aqui é a da `MainTabs` sem as telas (que pedem o Hilt): a navegação e o
 * `ReceiveDeepLinks`. A `MainActivity` (que entrega o `dataString` à caixa) não roda nos testes.
 */
@RunWith(RobolectricTestRunner::class)
class DeepLinksTest {
    @get:Rule
    val compose = createComposeRule()

    private val links = AppModule.links()

    private val opened = mutableListOf<NavKey>()

    private lateinit var navigator: Navigator

    @Test
    fun aLinkThatArrivesBeforeTheTabsOpensTheEditorOnTheItemsRoot() {
        links.open(link(FIRST))

        compose.setContent { Shell() }
        compose.waitForIdle()

        assertEquals(listOf<NavKey>(ItemEditorKey(FIRST)), opened)
        compose.runOnIdle {
            assertEquals(ItemListKey, navigator.state.topLevelKey)
            assertEquals(listOf(ItemListKey, ItemEditorKey(FIRST)), navigator.state.currentStack.toList())
        }
    }

    @Test
    fun aLinkWithTheAppOpenGoesToTheItemsTabAndReplacesWhatWasStacked() {
        compose.setContent { Shell() }
        compose.runOnIdle {
            navigator.navigate(ItemEditorKey(SECOND))
            navigator.navigateToTopLevel(HolidaysKey)
        }

        links.open(link(FIRST))
        compose.waitForIdle()

        compose.runOnIdle {
            assertEquals(ItemListKey, navigator.state.topLevelKey)
            assertEquals(listOf(ItemListKey, ItemEditorKey(FIRST)), navigator.state.currentStack.toList())
        }
    }

    @Test
    fun theSameLinkTwiceOpensOneEditor() {
        compose.setContent { Shell() }

        links.open(link(FIRST))
        compose.waitForIdle()
        links.open(link(FIRST))
        compose.waitForIdle()

        compose.runOnIdle {
            assertEquals(listOf(ItemListKey, ItemEditorKey(FIRST)), navigator.state.currentStack.toList())
        }
    }

    @Test
    fun aRecreatedShellDoesNotOpenTheLinkAgain() {
        val tester = StateRestorationTester(compose)

        links.open(link(FIRST))
        tester.setContent { Shell() }
        compose.waitForIdle()

        tester.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        assertEquals(listOf<NavKey>(ItemEditorKey(FIRST)), opened)
        assertNull(links.heldLink.value)
        compose.runOnIdle {
            assertEquals(listOf(ItemListKey, ItemEditorKey(FIRST)), navigator.state.currentStack.toList())
        }
    }

    @Test
    fun anAddressThatIsNotARouteChangesNothing() {
        compose.setContent { Shell() }

        assertFalse(links.open("referenceapp://bank/001"))
        compose.waitForIdle()

        assertEquals(emptyList<NavKey>(), opened)
        compose.runOnIdle { assertEquals(listOf<NavKey>(ItemListKey), navigator.state.currentStack.toList()) }
    }

    @Composable
    private fun Shell() {
        val state = rememberNavigationState(startKey = ItemListKey, topLevelKeys = TopLevelDestination.keys)
        val shell = remember(state) { Navigator(state) }

        navigator = shell

        ReceiveDeepLinks(links) { key ->
            opened += key
            shell.open(key)
        }
    }

    private fun link(id: String) = "referenceapp://item/$id"

    private companion object {
        const val FIRST = "0f8fad5b-d9cb-469f-a165-70867728950e"
        const val SECOND = "7c9e6679-7425-40de-944b-e07fc1f90ae7"
    }
}
