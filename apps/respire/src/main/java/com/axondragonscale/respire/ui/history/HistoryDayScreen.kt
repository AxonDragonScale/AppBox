package com.axondragonscale.respire.ui.history

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.commons.collectWithLifecycle
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.SubPageHeader
import com.axondragonscale.respire.ui.component.WaterLogRow
import com.axondragonscale.respire.ui.component.sheet.ConfirmSheet
import com.axondragonscale.respire.ui.component.sheet.WaterAmountKind
import com.axondragonscale.respire.ui.component.sheet.WaterAmountSheet
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalDate
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun HistoryDayScreen(
    modifier: Modifier = Modifier,
    date: LocalDate,
    onBack: () -> Unit = {},
) {
    val viewModel: HistoryDayVM = koinViewModel { parametersOf(date) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    viewModel.uiEffect.collectWithLifecycle { effect ->
        when (effect) {
            HistoryDayUiEffect.NavigateBack -> onBack()
        }
    }

    HistoryDayScreen(
        modifier = modifier,
        uiState = uiState,
        onBack = onBack,
        onEvent = viewModel::onEvent,
    )
}

@Composable
private fun HistoryDayScreen(
    modifier: Modifier = Modifier,
    uiState: HistoryDayUiState,
    onBack: () -> Unit,
    onEvent: (HistoryDayUiEvent) -> Unit,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ground)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        SubPageHeader(
            title = uiState.title,
            support = "What was recorded that day.",
            backContentDescription = "Back to History",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = Dimens.screenPadding, end = Dimens.screenPadding, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "WATER", style = RespireTextStyles.label, color = colors.inkMuted)
                uiState.waterTotal?.let { total ->
                    Text(text = total, style = RespireTextStyles.data, color = colors.inkMuted)
                }
            }

            DayCard {
                if (uiState.water.isEmpty()) {
                    Text(
                        text = "No water logged yet.",
                        style = RespireTextStyles.body,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    uiState.water.forEachIndexed { index, entry ->
                        WaterLogRow(
                            time = entry.time,
                            amount = entry.amount,
                            onEdit = { onEvent(HistoryDayUiEvent.EditWater(entry.id, entry.amountMl, entry.time)) },
                            onDelete = { onEvent(HistoryDayUiEvent.DeleteWater(entry.id)) },
                        )
                        if (index < uiState.water.lastIndex) {
                            HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
                        }
                    }
                }
            }

            HistoryActionButton(
                label = "Add water",
                onClick = { onEvent(HistoryDayUiEvent.AddWater) },
            )

            Text(text = "PRACTICES", style = RespireTextStyles.label, color = colors.inkMuted)

            DayCard {
                if (uiState.practices.isEmpty()) {
                    Text(
                        text = "No practices recorded.",
                        style = RespireTextStyles.body,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    uiState.practices.forEachIndexed { index, entry ->
                        PracticeEntryRow(
                            entry = entry,
                            onDelete = {
                                onEvent(HistoryDayUiEvent.DeletePractice(entry.kind, entry.logIds))
                            },
                        )
                        if (index < uiState.practices.lastIndex) {
                            HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
                        }
                    }
                }
            }

            HistoryActionButton(
                modifier = Modifier.padding(top = 8.dp),
                label = "Delete day",
                onClick = { onEvent(HistoryDayUiEvent.DeleteDay) },
            )
        }
    }

    HistoryDayOverlay(
        uiState = uiState,
        onEvent = onEvent,
    )
}

@Composable
private fun DayCard(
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
            .padding(horizontal = 16.dp),
    ) {
        content()
    }
}

@Composable
private fun PracticeEntryRow(
    modifier: Modifier = Modifier,
    entry: PracticeEntryUi,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val detailStyle = RespireTextStyles.data.copy(fontSize = 12.sp, lineHeight = 16.sp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = entry.label, style = RespireTextStyles.body, color = colors.ink)
            Text(text = entry.detail, style = detailStyle, color = colors.inkMuted)
        }
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .widthIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onDelete)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Delete",
                style = RespireTextStyles.meta.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun HistoryDayOverlay(
    uiState: HistoryDayUiState,
    onEvent: (HistoryDayUiEvent) -> Unit,
) {
    val title = uiState.title
    when (val sheet = uiState.sheet) {
        HistoryDaySheet.None -> Unit

        HistoryDaySheet.AddWater -> WaterAmountSheet(
            kind = WaterAmountKind.HistoryAdd,
            initialAmountMl = 300,
            support = "For $title.",
            onDismiss = { onEvent(HistoryDayUiEvent.DismissSheet) },
            onConfirm = { onEvent(HistoryDayUiEvent.ConfirmAddWater(it)) },
        )

        is HistoryDaySheet.EditWater -> WaterAmountSheet(
            kind = WaterAmountKind.HistoryEdit,
            initialAmountMl = sheet.amountMl,
            support = "$title at ${sheet.time}.",
            onDismiss = { onEvent(HistoryDayUiEvent.DismissSheet) },
            onConfirm = { onEvent(HistoryDayUiEvent.ConfirmEditWater(sheet.id, it)) },
        )

        is HistoryDaySheet.DeleteWater -> ConfirmSheet(
            title = "Delete this glass?",
            body = "This logged glass will be removed from $title. This can't be undone.",
            primaryLabel = "Delete glass",
            onPrimary = { onEvent(HistoryDayUiEvent.ConfirmDeleteWater(sheet.id)) },
            quietLabel = "Keep it",
            onQuiet = { onEvent(HistoryDayUiEvent.DismissSheet) },
        )

        is HistoryDaySheet.DeletePractice -> ConfirmSheet(
            title = "Delete this entry?",
            body = "This recorded practice entry will be removed from $title. This can't be undone.",
            primaryLabel = "Delete entry",
            onPrimary = { onEvent(HistoryDayUiEvent.ConfirmDeletePractice(sheet.logIds)) },
            quietLabel = "Keep it",
            onQuiet = { onEvent(HistoryDayUiEvent.DismissSheet) },
        )

        HistoryDaySheet.DeleteDay -> ConfirmSheet(
            title = "Delete $title?",
            body = "Every entry recorded on this day will be removed. This can't be undone.",
            primaryLabel = "Delete day",
            onPrimary = { onEvent(HistoryDayUiEvent.ConfirmDeleteDay) },
            quietLabel = "Keep it",
            onQuiet = { onEvent(HistoryDayUiEvent.DismissSheet) },
        )
    }
}



/** Quiet action that stays at least 160dp wide but grows with its label at large font scales. */
@Composable
internal fun HistoryActionButton(
    modifier: Modifier = Modifier,
    label: String,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val textWidth = remember(label, measurer, density) {
        measurer.measure(text = label, style = RespireTextStyles.bodyStrong).size.width
    }
    val buttonWidth = maxOf(160.dp, with(density) { textWidth.toDp() } + 48.dp)
    Box(modifier = modifier.width(buttonWidth)) {
        QuietButton(label = label, onClick = onClick)
    }
}

/** One stable line that scales down to fit instead of wrapping a metric mid-word. */
@Composable
internal fun HistoryFittedText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSize: TextUnit = 8.sp,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        textAlign = textAlign,
        autoSize = TextAutoSize.StepBased(
            minFontSize = minFontSize,
            maxFontSize = style.fontSize,
            stepSize = 0.25.sp,
        ),
    )
}

private val PreviewDay = HistoryDayUiState(
    date = LocalDate(2027, 1, 12),
    title = "Thu 12",
    loaded = true,
    waterTotal = "1.9 of 2.0 L",
    water = listOf(
        WaterEntryUi(id = 1, time = "09:20", amount = "500 ml", amountMl = 500),
        WaterEntryUi(id = 2, time = "11:05", amount = "650 ml", amountMl = 650),
        WaterEntryUi(id = 3, time = "14:10", amount = "750 ml", amountMl = 750),
    ),
    practices = listOf(
        PracticeEntryUi(PracticeKind.EYE_BREAK, "Eye breaks", "5 of 6 done", listOf(10)),
        PracticeEntryUi(PracticeKind.DESK_BODY, "Body resets", "3 of 4 done", listOf(11)),
        PracticeEntryUi(PracticeKind.BREATHING, "Breathing", "6 min", listOf(12)),
        PracticeEntryUi(PracticeKind.WIND_DOWN, "Wind-down", "Done", listOf(13)),
    ),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HistoryDayScreenPreview() {
    RespireTheme {
        HistoryDayScreen(uiState = PreviewDay, onBack = {}, onEvent = {})
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HistoryDayEmptyPreview() {
    RespireTheme {
        HistoryDayScreen(
            uiState = HistoryDayUiState(date = LocalDate(2027, 1, 11), title = "Wed 11", loaded = true),
            onBack = {},
            onEvent = {},
        )
    }
}
