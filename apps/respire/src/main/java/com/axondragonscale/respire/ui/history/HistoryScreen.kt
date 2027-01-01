package com.axondragonscale.respire.ui.history

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.respire.ui.component.EmptyState
import com.axondragonscale.respire.ui.component.ObjectGlyph
import com.axondragonscale.respire.ui.component.ObjectKind
import com.axondragonscale.respire.ui.component.RespireIcons
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.Spacing
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalDate
import org.koin.androidx.compose.koinViewModel

@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier,
    onOpenDay: (LocalDate) -> Unit = {},
    onGoToNow: () -> Unit = {},
) {
    val viewModel: HistoryVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HistoryScreen(
        modifier = modifier,
        uiState = uiState,
        onEvent = { event ->
            when (event) {
                is HistoryUiEvent.OpenDay -> onOpenDay(event.date)
                HistoryUiEvent.GoToNow -> onGoToNow()
            }
        },
    )
}

@Composable
private fun HistoryScreen(
    modifier: Modifier = Modifier,
    uiState: HistoryUiState,
    onEvent: (HistoryUiEvent) -> Unit,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ground)
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Dimens.screenPadding, top = 20.dp, end = Dimens.screenPadding, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = "History", style = RespireTextStyles.masthead, color = colors.ink)
            Text(text = "Your days, not a score.", style = RespireTextStyles.body, color = colors.inkMuted)
        }

        when {
            uiState.isEmpty -> EmptyHistory(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                onGoToNow = { onEvent(HistoryUiEvent.GoToNow) },
            )

            uiState.days.isNotEmpty() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = Dimens.screenPadding, end = Dimens.screenPadding, bottom = Dimens.screenPadding),
            ) {
                HistoryCard {
                    uiState.days.forEachIndexed { index, day ->
                        HistoryDayRow(
                            day = day,
                            onClick = { onEvent(HistoryUiEvent.OpenDay(day.date)) },
                        )
                        if (index < uiState.days.lastIndex) {
                            HorizontalDivider(
                                color = colors.rule,
                                thickness = Dimens.rule,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHistory(
    modifier: Modifier = Modifier,
    onGoToNow: () -> Unit,
) {
    Column(
        modifier = modifier
            .padding(start = Dimens.screenPadding, end = Dimens.screenPadding, bottom = 80.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyState(
            title = "Nothing recorded yet.",
            body = "Your days will appear here once you log water or finish a session.",
        )
        Spacer(Modifier.height(Spacing.lg))
        HistoryActionButton(
            label = "Go to Now",
            onClick = onGoToNow,
        )
    }
}

@Composable
private fun HistoryCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.respire
    val shape = RoundedCornerShape(Dimens.radiusCard)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(Dimens.rule, colors.rule, shape)
            .padding(vertical = 8.dp),
    ) {
        content()
    }
}

@Composable
private fun HistoryDayRow(
    modifier: Modifier = Modifier,
    day: HistoryDayUi,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val rowModifier = modifier
        .fillMaxWidth()
        .then(
            if (day.recorded) {
                Modifier.clickable(role = Role.Button, onClick = onClick)
            } else {
                Modifier
            },
        )
        .padding(horizontal = 16.dp, vertical = 16.dp)

    Column(
        modifier = rowModifier,
        verticalArrangement = Arrangement.spacedBy(if (day.recorded) Spacing.md else Spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = day.title,
                style = RespireTextStyles.bodyStrong,
                color = if (day.recorded) colors.ink else colors.inkMuted,
            )
            if (day.recorded) {
                Icon(
                    imageVector = RespireIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (day.recorded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                day.metrics.forEach { metric ->
                    HistoryMetricRow(metric = metric)
                }
            }
        } else {
            Text(text = "Nothing recorded", style = RespireTextStyles.meta, color = colors.inkMuted)
        }
    }
}

@Composable
private fun HistoryMetricRow(
    modifier: Modifier = Modifier,
    metric: HistoryMetricUi,
) {
    val colors = MaterialTheme.respire

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1.3f),
        ) {
            ObjectGlyph(kind = metric.glyph)
            HistoryFittedText(
                text = metric.label,
                style = RespireTextStyles.meta,
                color = colors.inkMuted,
                modifier = Modifier.weight(1f),
                minFontSize = 9.sp,
            )
        }
        HistoryFittedText(
            text = metric.value,
            style = RespireTextStyles.data,
            color = colors.ink,
            modifier = Modifier.weight(1f),
            minFontSize = 8.sp,
            textAlign = TextAlign.End,
        )
    }
}

private val PreviewRecorded = HistoryUiState(
    loaded = true,
    days = listOf(
        HistoryDayUi(
            date = LocalDate(2027, 1, 12),
            title = "Thu 12",
            recorded = true,
            metrics = listOf(
                HistoryMetricUi("Water", "1.9 of 2.0 L", ObjectKind.Glass),
                HistoryMetricUi("Eye breaks", "5 of 6", ObjectKind.Window),
                HistoryMetricUi("Body resets", "3 of 4", ObjectKind.Figure),
                HistoryMetricUi("Breathing", "6 min", ObjectKind.Lantern),
                HistoryMetricUi("Wind-down", "Done", ObjectKind.Lamp),
            ),
        ),
        HistoryDayUi(
            date = LocalDate(2027, 1, 11),
            title = "Wed 11",
            recorded = true,
            metrics = listOf(
                HistoryMetricUi("Water", "1.2 of 2.0 L", ObjectKind.Glass),
                HistoryMetricUi("Eye breaks", "3 of 6", ObjectKind.Window),
                HistoryMetricUi("Body resets", "2 of 4", ObjectKind.Figure),
                HistoryMetricUi("Breathing", "4 min", ObjectKind.Lantern),
            ),
        ),
        HistoryDayUi(date = LocalDate(2027, 1, 10), title = "Tue 10", recorded = false),
        HistoryDayUi(date = LocalDate(2027, 1, 9), title = "Mon 09", recorded = false),
        HistoryDayUi(
            date = LocalDate(2027, 1, 8),
            title = "Sun 08",
            recorded = true,
            metrics = listOf(
                HistoryMetricUi("Water", "2.0 of 2.0 L", ObjectKind.Glass),
            ),
        ),
    ),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HistoryScreenPreview() {
    RespireTheme {
        HistoryScreen(uiState = PreviewRecorded, onEvent = {})
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HistoryEmptyPreview() {
    RespireTheme {
        HistoryScreen(uiState = HistoryUiState(loaded = true), onEvent = {})
    }
}
