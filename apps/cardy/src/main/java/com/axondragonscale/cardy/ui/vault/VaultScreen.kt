/** Created by Ronak on 05/30/26 */
package com.axondragonscale.cardy.ui.vault

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.axondragonscale.cardy.database.entity.CardEntity
import com.axondragonscale.cardy.emv.CardNetwork
import com.axondragonscale.cardy.security.BiometricAuthManager
import com.axondragonscale.cardy.ui.Route
import com.axondragonscale.cardy.ui.common.CardyAppBar
import com.axondragonscale.cardy.ui.common.CardyDialog
import com.axondragonscale.cardy.ui.common.PaymentCard
import com.axondragonscale.cardy.ui.theme.CardyTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun VaultScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
) {
    val viewModel: VaultVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val biometricAuthManager: BiometricAuthManager = koinInject()
    val context = LocalContext.current

    // Only ask for biometric auth once per app session
    LaunchedEffect(Unit) {
        if (biometricAuthManager.isSessionAuthenticated) {
            viewModel.onEvent(VaultUiEvent.Authenticated)
            return@LaunchedEffect
        }

        val activity = context as? FragmentActivity
        if (activity != null && biometricAuthManager.canAuthenticate(activity)) {
            biometricAuthManager.authenticate(
                activity = activity,
                title = "Unlock Vault",
                subtitle = "Verify your identity to view saved cards",
            ) { result ->
                when (result) {
                    is BiometricAuthManager.AuthResult.Success -> {
                        biometricAuthManager.markSessionAuthenticated()
                        viewModel.onEvent(VaultUiEvent.Authenticated)
                    }
                    is BiometricAuthManager.AuthResult.Error ->
                        viewModel.onEvent(VaultUiEvent.AuthFailed(result.message))
                    is BiometricAuthManager.AuthResult.Unavailable -> {
                        biometricAuthManager.markSessionAuthenticated()
                        viewModel.onEvent(VaultUiEvent.Authenticated)
                    }
                }
            }
        } else {
            biometricAuthManager.markSessionAuthenticated()
            viewModel.onEvent(VaultUiEvent.Authenticated)
        }
    }

    VaultScreen(
        modifier = modifier,
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onCardClick = { navController.navigate(Route.CardDetail(it)) },
        onBack = { navController.popBackStack() },
    )
}

@Composable
private fun VaultScreen(
    modifier: Modifier = Modifier,
    uiState: VaultUiState,
    onEvent: (VaultUiEvent) -> Unit,
    onCardClick: (Long) -> Unit = {},
    onBack: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        CardyAppBar(
            title = "Vault",
            onBack = onBack,
        )

        if (!uiState.isAuthenticated) {
            LockScreen(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                error = uiState.authError,
            )
        } else if (uiState.cards.isEmpty()) {
            EmptyVaultState(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(uiState.cards, key = { it.id }) { card ->
                    SavedCardTile(
                        card = card,
                        onClick = { onCardClick(card.id) },
                        onDelete = { onEvent(VaultUiEvent.DeleteCard(card.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LockScreen(
    modifier: Modifier = Modifier,
    error: String?,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Vault Locked",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Authenticate to view saved cards",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun EmptyVaultState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.CreditCard,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No saved cards",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Tap a card to read it, then save it here",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedCardTile(
    modifier: Modifier = Modifier,
    card: CardEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val network = CardNetwork.fromName(card.network)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showDeleteDialog = true },
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PaymentCard(
            network = network,
            pan = card.lastFourDigits,
            expiry = card.expiry,
            maskPan = true,
        )
        Text(
            text = card.label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (showDeleteDialog) {
        CardyDialog(
            title = "Delete Card",
            message = "Are you sure you want to delete \"${card.label}\"?",
            confirmLabel = "Delete",
            confirmColor = MaterialTheme.colorScheme.error,
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VaultScreenLockedPreview() {
    CardyTheme {
        VaultScreen(
            uiState = VaultUiState(isAuthenticated = false),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VaultScreenEmptyPreview() {
    CardyTheme {
        VaultScreen(
            uiState = VaultUiState(isAuthenticated = true, cards = emptyList()),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VaultScreenWithCardsPreview() {
    CardyTheme {
        VaultScreen(
            uiState = VaultUiState(
                isAuthenticated = true,
                cards = listOf(
                    CardEntity(
                        id = 1,
                        label = "Visa - 4111",
                        network = "VISA",
                        lastFourDigits = "4111",
                        expiry = "12/27",
                        timestamp = 0L,
                        encryptedData = byteArrayOf(),
                    ),
                    CardEntity(
                        id = 2,
                        label = "Mastercard - 4444",
                        network = "MASTERCARD",
                        lastFourDigits = "4444",
                        expiry = "03/26",
                        timestamp = 0L,
                        encryptedData = byteArrayOf(),
                    ),
                ),
            ),
            onEvent = {},
        )
    }
}
