package com.axondragonscale.cardy.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.axondragonscale.cardy.nfc.NfcManager
import com.axondragonscale.cardy.nfc.NfcReaderMode
import com.axondragonscale.cardy.ui.detail.DetailScreen
import com.axondragonscale.cardy.ui.home.HomeScreen
import com.axondragonscale.cardy.ui.home.HomeVM
import com.axondragonscale.cardy.ui.settings.SettingsScreen
import com.axondragonscale.cardy.ui.vault.VaultScreen
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/** Created by Ronak on 05/30/26 */
@Composable
fun CardyApp(modifier: Modifier = Modifier) {
    val activity = LocalActivity.current as FragmentActivity
    val homeVM: HomeVM = koinViewModel(viewModelStoreOwner = activity)
    val nfcManager: NfcManager = koinInject()
    val backStack = rememberNavBackStack(Route.Home)

    NfcReaderEffect(
        activity = activity,
        nfcManager = nfcManager,
        isReadingPage = backStack.lastOrNull() == Route.Home,
        onTag = homeVM::readTag,
    )

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Route.Home> {
                HomeScreen(onNavigate = { backStack.add(it) })
            }
            entry<Route.CardDetail> { key ->
                DetailScreen(
                    cardId = key.cardId,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<Route.Vault> {
                VaultScreen(
                    onNavigate = { backStack.add(it) },
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<Route.Settings> {
                SettingsScreen(onBack = { backStack.removeLastOrNull() })
            }
        },
    )
}

@Composable
private fun NfcReaderEffect(
    activity: FragmentActivity,
    nfcManager: NfcManager,
    isReadingPage: Boolean,
    onTag: (android.nfc.Tag) -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(lifecycle, activity, nfcManager, isReadingPage) {
        val mode = if (isReadingPage) NfcReaderMode.Read(onTag) else NfcReaderMode.Suppress
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> nfcManager.enableReaderMode(activity, mode)
                Lifecycle.Event.ON_PAUSE -> nfcManager.disableReaderMode(activity)
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            nfcManager.enableReaderMode(activity, mode)
        }

        onDispose {
            nfcManager.disableReaderMode(activity)
            lifecycle.removeObserver(observer)
        }
    }
}
