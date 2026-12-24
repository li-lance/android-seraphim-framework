package com.seraphim.android.pokemon

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.seraphim.android.core.framework.FailureMode
import com.seraphim.android.core.navigation.PokemonNavDisplay
import com.seraphim.android.core.navigation.rememberPokemonNavigator
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.ui.components.PokemonLoadingDialog
import com.seraphim.android.core.ui.components.PokemonPageLoading
import com.seraphim.android.core.ui.components.PokemonPageState
import com.seraphim.android.core.ui.components.PokemonStateAction
import com.seraphim.android.core.ui.components.PokemonStateView
import com.seraphim.android.pokemon.fixture.Catalog
import com.seraphim.android.pokemon.fixture.CatalogIntent
import com.seraphim.android.pokemon.fixture.CatalogViewModel
import com.seraphim.android.pokemon.fixture.PokemonDetail
import com.seraphim.android.pokemon.fixture.PokemonDetailViewModel
import com.seraphim.android.pokemon.fixture.TestCatalog
import com.seraphim.pokemon.bootstrap.PokemonPage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@RunWith(AndroidJUnit4::class)
class PokemonNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val catalog = TestCatalog()
    private val details = mutableListOf<PokemonDetailViewModel>()
    private val di = koinApplication {
        modules(
            module {
                viewModel { CatalogViewModel(catalog) }
                viewModel { (name: String) -> PokemonDetailViewModel(name).also(details::add) }
            },
        )
    }

    @After
    fun close() {
        di.close()
    }

    @Test
    fun typedArgumentsAndStateBelongToEachEntryUntilPopped() {
        catalog.answer(PokemonPage(listOf("pikachu", "squirtle")))
        renderGraph()
        click("pikachu")
        click("Select pikachu")
        click("Open squirtle")
        shown("Select squirtle")
        compose.runOnIdle { assertEquals(2, details.size) }

        compose.activityRule.scenario.recreate()
        renderGraph()
        shown("Select squirtle")
        pressBack()
        shown("Selected pikachu")
        shown("Clicks 1")
        compose.runOnIdle {
            assertEquals(2, details.size)
            assertTrue(details.last().cleared)
            assertFalse(details.first().cleared)
        }

        pressBack()
        shown("pikachu")
        compose.runOnIdle {
            assertTrue(details.first().cleared)
            assertEquals(1, catalog.calls.size)
        }
        click("pikachu")
        shown("Select pikachu")
        shown("Clicks 0")
        compose.runOnIdle { assertEquals(3, details.size) }
    }

    @Test
    fun savedStackRecreatesDetailFromItsArgumentWithAFreshViewModelStore() {
        val restoration = StateRestorationTester(compose)
        catalog.answer(PokemonPage(listOf("pikachu")))
        restoration.setContent {
            val owner = remember {
                object : ViewModelStoreOwner {
                    override val viewModelStore = ViewModelStore()
                }
            }
            DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { TestGraph() }
        }
        click("pikachu")
        click("Select pikachu")
        shown("Selected pikachu")
        restoration.emulateSavedInstanceStateRestore()
        // The key and rememberSaveable count survive. The in-memory selection does not.
        shown("Select pikachu")
        shown("Clicks 1")
        compose.runOnIdle {
            assertEquals(2, details.size)
            assertTrue(details.first().cleared)
        }
    }

    @Test
    fun pageFailureCanRetryAndRefreshFailureKeepsDataUntilSuccessfulEmptyResult() {
        renderGraph()
        shown("Loading page")
        shown("Navigation")
        catalog.answer(PokemonPage(emptyList(), "connection"))
        shown("Page failed")
        click("Retry")
        shown("Loading page")
        catalog.answer(PokemonPage(listOf("pikachu")))
        click("Refresh")
        shown("Refreshing")
        pressBack()
        shown("Refreshing")
        catalog.answer(PokemonPage(emptyList(), "timeout"))
        compose.onNodeWithText("Refreshing").assertDoesNotExist()
        shown("pikachu")
        click("Retry refresh")
        shown("Refreshing")
        catalog.answer(PokemonPage(emptyList()))
        shown("Empty")
        compose.onNodeWithText("pikachu").assertDoesNotExist()
        compose.onNodeWithText("Retry refresh").assertDoesNotExist()
        val first = CatalogIntent.Read(0, 20, refresh = false)
        val refresh = CatalogIntent.Read(20, 10, refresh = true)
        compose.runOnIdle { assertEquals(listOf(first, first, refresh, refresh), catalog.calls) }
    }

    private fun shown(label: String) = compose.onNodeWithText(label).assertIsDisplayed()

    private fun click(label: String) {
        shown(label).performClick()
    }

    private fun pressBack() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.waitForIdle()
    }

    // Reinstall the same composition after Activity recreation, without retaining the navigator.
    private fun renderGraph() {
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent { TestGraph() }
        }
    }

    @Composable
    private fun TestGraph() {
        KoinIsolatedContext(di) {
            PokemonTheme(darkTheme = false) {
                val navigator = rememberPokemonNavigator(Catalog)
                PokemonNavDisplay(navigator, Modifier.fillMaxSize().safeDrawingPadding()) {
                    entry<Catalog> {
                        val model = koinViewModel<CatalogViewModel>()
                        TestList(model) { name -> navigator.navigate(PokemonDetail(name)) }
                    }
                    entry<PokemonDetail> { route ->
                        val model =
                            koinViewModel<PokemonDetailViewModel> { parametersOf(route.name) }
                        TestDetail(model) { navigator.navigate(PokemonDetail("squirtle")) }
                    }
                }
            }
        }
    }

    @Composable
    private fun TestList(model: CatalogViewModel, open: (String) -> Unit) {
        val state by model.uiState.collectAsStateWithLifecycle()
        val failure = state.content.failedCall?.onFailure
        val retry = { model.dispatch(CatalogIntent.Retry) }
        Column {
            Text("Navigation")
            when {
                state.pageRequests.isNotEmpty() -> PokemonPageLoading("Loading page")

                failure == FailureMode.ShowErrorPage -> PokemonStateView(
                    PokemonPageState.Error(
                        title = "Page failed",
                        retry = PokemonStateAction("Retry", retry),
                    ),
                )

                else -> {
                    val names = state.content.names.value
                    if (names != null && names.isEmpty()) Text("Empty")
                    names?.forEach { name ->
                        Button({ open(name) }) { Text(name) }
                    }
                    Button({ model.dispatch(CatalogIntent.Read(20, 10, true)) }) { Text("Refresh") }
                    if (failure == FailureMode.KeepContent) {
                        Button(retry) { Text("Retry refresh") }
                    }
                }
            }
            if (state.dialogRequests.isNotEmpty()) PokemonLoadingDialog("Refreshing")
        }
    }

    @Composable
    private fun TestDetail(model: PokemonDetailViewModel, openNext: () -> Unit) {
        val state by model.uiState.collectAsStateWithLifecycle()
        var clicks by rememberSaveable { mutableStateOf(0) }
        val detail = state.content
        Column {
            Button({
                model.dispatch(!detail.selected)
                clicks++
            }) {
                val action = if (detail.selected) "Selected" else "Select"
                Text("$action ${detail.name}")
            }
            Text("Clicks $clicks")
            if (detail.name == "pikachu") {
                Button(openNext) { Text("Open squirtle") }
            }
        }
    }
}
