package com.axondragonscale.respire.ui.today

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.rememberReminderPermissionAsk
import com.axondragonscale.respire.ui.component.Banner
import com.axondragonscale.respire.ui.component.HydrationCard
import com.axondragonscale.respire.ui.component.ModePill
import com.axondragonscale.respire.ui.component.PracticeCard
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.Spacing
import com.axondragonscale.respire.ui.theme.respire
import org.koin.androidx.compose.koinViewModel

@Composable
fun TodayScreen(modifier: Modifier = Modifier) {
    val viewModel: TodayVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val askPermission = rememberReminderPermissionAsk(
        notificationsAsked = uiState.notificationsAsked,
        onNotificationsAsked = { viewModel.onEvent(TodayUiEvent.NotificationsAsked) },
        onResult = { viewModel.onEvent(TodayUiEvent.Refresh) },
    )

    val notice = uiState.notice
    LaunchedEffect(notice) {
        if (notice == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "${notice.amountMl} ml logged",
            actionLabel = "Undo",
            duration = SnackbarDuration.Short,
        )
        viewModel.onEvent(
            if (result == SnackbarResult.ActionPerformed) {
                TodayUiEvent.Undo(notice.id)
            } else {
                TodayUiEvent.DismissNotice
            },
        )
    }

    TodayScreen(
        modifier = modifier,
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onEvent = { event ->
            when (event) {
                TodayUiEvent.AllowNotifications -> askPermission(ReminderPermission.Notifications)
                else -> viewModel.onEvent(event)
            }
        },
    )
}

@Composable
private fun TodayScreen(
    modifier: Modifier = Modifier,
    uiState: TodayUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (TodayUiEvent) -> Unit,
) {
    val colors = MaterialTheme.respire

    Box(modifier = modifier.fillMaxSize().background(colors.ground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding),
        ) {
            Spacer(Modifier.height(20.dp))
            Text(text = "Respire", style = RespireTextStyles.display, color = colors.ink)
            Spacer(Modifier.height(Spacing.sm))
            ModePill(text = uiState.pill)
            Spacer(Modifier.height(Spacing.md))

            uiState.banner?.let { banner ->
                Banner(
                    title = banner.title,
                    body = banner.body,
                    action = banner.action,
                    onAction = { onEvent(banner.fix) },
                )
                Spacer(Modifier.height(Spacing.sm))
            }

            HydrationCard(
                total = uiState.water.total,
                goal = uiState.water.goal,
                progress = uiState.water.progress,
                quickAdds = uiState.water.quickAdds,
                onQuickAdd = { onEvent(TodayUiEvent.QuickAdd(it)) },
            )
            Spacer(Modifier.height(Spacing.md))

            uiState.practices.forEach { practice ->
                PracticeCard(
                    title = practice.kind.label,
                    count = practice.count,
                    meta = practice.meta,
                    progress = practice.progress,
                    done = practice.done,
                )
                Spacer(Modifier.height(Spacing.md))
            }
            Spacer(Modifier.height(Spacing.lg))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

private val PreviewState = TodayUiState(
    pill = "Work · next 14:20",
    water = HydrationUi(
        total = "1.4 L",
        goal = "Goal 2.0 L",
        progress = 0.7f,
        quickAdds = listOf(250, 500, 750),
    ),
    practices = listOf(
        PracticeUi(
            kind = PracticeKind.EYE_BREAK,
            count = "3 of 6",
            meta = "Next 14:20 · look 20 feet away for 20 seconds",
            progress = 0.5f,
            done = false,
        ),
        PracticeUi(
            kind = PracticeKind.DESK_BODY,
            count = "1 of 6",
            meta = "Next 15:00 · neck and shoulders, 30 s",
            progress = 1f / 6,
            done = false,
        ),
        PracticeUi(
            kind = PracticeKind.BREATHING,
            count = "12 min",
            meta = "Not scheduled",
            progress = 1f,
            done = true,
        ),
        PracticeUi(
            kind = PracticeKind.WIND_DOWN,
            count = "21:30",
            meta = "3 steps · breathe, neck, dim the lights",
            progress = 0f,
            done = false,
        ),
    ),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TodayScreenPreview() {
    RespireTheme {
        TodayScreen(
            uiState = PreviewState,
            snackbarHostState = remember { SnackbarHostState() },
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TodayScreenBannerPreview() {
    RespireTheme {
        TodayScreen(
            uiState = PreviewState.copy(banner = TodayBanner.NotificationsOff),
            snackbarHostState = remember { SnackbarHostState() },
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TodayScreenQuietPreview() {
    RespireTheme {
        TodayScreen(
            uiState = PreviewState.copy(
                pill = "Quiet hours · next Mon 09:00",
                practices = listOf(
                    PracticeUi(
                        kind = PracticeKind.EYE_BREAK,
                        count = "27 of 27",
                        meta = "Look 20 feet away for 20 seconds",
                        progress = 1f,
                        done = true,
                    ),
                    PracticeUi(
                        kind = PracticeKind.DESK_BODY,
                        count = "9 of 9",
                        meta = "Jaw release, 20 s",
                        progress = 1f,
                        done = true,
                    ),
                    PracticeUi(
                        kind = PracticeKind.BREATHING,
                        count = "",
                        meta = "Not scheduled",
                        progress = 0f,
                        done = false,
                    ),
                    PracticeUi(
                        kind = PracticeKind.WIND_DOWN,
                        count = "21:30",
                        meta = "3 steps · breathe, neck, dim the lights",
                        progress = 1f,
                        done = true,
                    ),
                ),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onEvent = {},
        )
    }
}
