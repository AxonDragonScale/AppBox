/** Created by Ronak on 05/30/26 */
package com.axondragonscale.cardy.ui.common

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axondragonscale.cardy.emv.CardNetwork
import com.axondragonscale.cardy.ui.theme.AmexBlue
import com.axondragonscale.cardy.ui.theme.AmexBlueEnd
import com.axondragonscale.cardy.ui.theme.CardyTheme
import com.axondragonscale.cardy.ui.theme.ChipClassicEnd
import com.axondragonscale.cardy.ui.theme.ChipClassicStart
import com.axondragonscale.cardy.ui.theme.ChipDiamondEnd
import com.axondragonscale.cardy.ui.theme.ChipDiamondStart
import com.axondragonscale.cardy.ui.theme.ChipGridEnd
import com.axondragonscale.cardy.ui.theme.ChipGridStart
import com.axondragonscale.cardy.ui.theme.ChipGroove
import com.axondragonscale.cardy.ui.theme.DiscoverOrange
import com.axondragonscale.cardy.ui.theme.DiscoverOrangeEnd
import com.axondragonscale.cardy.ui.theme.JcbRed
import com.axondragonscale.cardy.ui.theme.JcbRedEnd
import com.axondragonscale.cardy.ui.theme.MastercardOrange
import com.axondragonscale.cardy.ui.theme.MastercardRed
import com.axondragonscale.cardy.ui.theme.RupayTeal
import com.axondragonscale.cardy.ui.theme.RupayTealEnd
import com.axondragonscale.cardy.ui.theme.UnionPayNavy
import com.axondragonscale.cardy.ui.theme.UnionPayNavyEnd
import com.axondragonscale.cardy.ui.theme.UnknownGray
import com.axondragonscale.cardy.ui.theme.UnknownGrayEnd
import com.axondragonscale.cardy.ui.theme.VisaBlue
import com.axondragonscale.cardy.ui.theme.VisaBlueEnd

private const val PAYMENT_CARD_ASPECT_RATIO = 85.60f / 53.98f

@Composable
fun PaymentCard(
    modifier: Modifier = Modifier,
    network: CardNetwork,
    pan: String?,
    expiry: String?,
    maskPan: Boolean = false,
) {
    val gradient = getNetworkGradient(network)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(PAYMENT_CARD_ASPECT_RATIO)
            .clip(RoundedCornerShape(20.dp))
            .background(brush = gradient)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            EmvChip(variant = chipVariantFor(network))

            Text(
                text = network.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = formatPanForDisplay(pan, maskPan),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 25.sp,
                    letterSpacing = 0.8.sp,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "VALID THRU",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.44.sp,
                    ),
                    color = Color.White.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = expiry ?: "--/--",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color.White,
                )
            }
        }
    }
}

private fun chipVariantFor(network: CardNetwork): Int = when (network) {
    CardNetwork.MASTERCARD, CardNetwork.MAESTRO, CardNetwork.JCB -> 1
    CardNetwork.RUPAY, CardNetwork.DISCOVER -> 2
    else -> 0
}

@Composable
private fun EmvChip(
    modifier: Modifier = Modifier,
    variant: Int,
) {
    when (variant) {
        0 -> ClassicEmvChip(modifier)
        1 -> GridEmvChip(modifier)
        else -> DiamondEmvChip(modifier)
    }
}

@Composable
private fun ClassicEmvChip(modifier: Modifier = Modifier) {
    EmvChipCanvas(
        colors = listOf(ChipClassicStart, ChipClassicEnd),
        modifier = modifier,
    ) { w, h ->
        moveTo(w / 2, 0f)
        lineTo(w / 2, h)
        moveTo(0f, h / 2)
        lineTo(w, h / 2)

        moveTo(0f, h * 0.27f)
        lineTo(w * 0.28f, h * 0.27f)
        quadraticTo(w * 0.36f, h * 0.27f, w * 0.36f, h * 0.36f)
        lineTo(w / 2, h * 0.42f)
        moveTo(w, h * 0.27f)
        lineTo(w * 0.72f, h * 0.27f)
        quadraticTo(w * 0.64f, h * 0.27f, w * 0.64f, h * 0.36f)
        lineTo(w / 2, h * 0.42f)

        moveTo(0f, h * 0.73f)
        lineTo(w * 0.28f, h * 0.73f)
        quadraticTo(w * 0.36f, h * 0.73f, w * 0.36f, h * 0.64f)
        lineTo(w / 2, h * 0.58f)
        moveTo(w, h * 0.73f)
        lineTo(w * 0.72f, h * 0.73f)
        quadraticTo(w * 0.64f, h * 0.73f, w * 0.64f, h * 0.64f)
        lineTo(w / 2, h * 0.58f)
    }
}

@Composable
private fun GridEmvChip(modifier: Modifier = Modifier) {
    EmvChipCanvas(
        colors = listOf(ChipGridStart, ChipGridEnd),
        modifier = modifier,
    ) { w, h ->
        moveTo(w / 2, 0f)
        lineTo(w / 2, h)
        for (fraction in listOf(0.25f, 0.5f, 0.75f)) {
            moveTo(0f, h * fraction)
            lineTo(w, h * fraction)
        }
        moveTo(w * 0.23f, 0f)
        lineTo(w * 0.23f, h * 0.25f)
        moveTo(w * 0.77f, 0f)
        lineTo(w * 0.77f, h * 0.25f)
        moveTo(w * 0.23f, h * 0.75f)
        lineTo(w * 0.23f, h)
        moveTo(w * 0.77f, h * 0.75f)
        lineTo(w * 0.77f, h)
    }
}

@Composable
private fun DiamondEmvChip(modifier: Modifier = Modifier) {
    EmvChipCanvas(
        colors = listOf(ChipDiamondStart, ChipDiamondEnd),
        modifier = modifier,
    ) { w, h ->
        moveTo(0f, h / 2)
        lineTo(w, h / 2)
        moveTo(w * 0.38f, 0f)
        lineTo(w * 0.38f, h * 0.34f)
        lineTo(w / 2, h * 0.43f)
        lineTo(w * 0.62f, h * 0.34f)
        lineTo(w * 0.62f, 0f)
        moveTo(w * 0.38f, h)
        lineTo(w * 0.38f, h * 0.66f)
        lineTo(w / 2, h * 0.57f)
        lineTo(w * 0.62f, h * 0.66f)
        lineTo(w * 0.62f, h)
        moveTo(0f, h * 0.25f)
        lineTo(w * 0.38f, h * 0.25f)
        moveTo(w * 0.62f, h * 0.25f)
        lineTo(w, h * 0.25f)
        moveTo(0f, h * 0.75f)
        lineTo(w * 0.38f, h * 0.75f)
        moveTo(w * 0.62f, h * 0.75f)
        lineTo(w, h * 0.75f)
    }
}

@Composable
private fun EmvChipCanvas(
    colors: List<Color>,
    modifier: Modifier,
    grooves: Path.(width: Float, height: Float) -> Unit,
) {
    Canvas(
        modifier = modifier
            .size(width = 46.dp, height = 35.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Brush.linearGradient(colors)),
    ) {
        val width = size.width
        val height = size.height
        val path = Path().apply { grooves(width, height) }
        drawPath(
            path = path,
            color = ChipGroove,
            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

fun getNetworkGradient(network: CardNetwork): Brush = when (network) {
    CardNetwork.VISA -> Brush.linearGradient(listOf(VisaBlue, VisaBlueEnd))
    CardNetwork.MASTERCARD,
    CardNetwork.MAESTRO -> Brush.linearGradient(listOf(MastercardRed, MastercardOrange))
    CardNetwork.RUPAY -> Brush.linearGradient(listOf(RupayTeal, RupayTealEnd))
    CardNetwork.AMEX -> Brush.linearGradient(listOf(AmexBlue, AmexBlueEnd))
    CardNetwork.DISCOVER -> Brush.linearGradient(listOf(DiscoverOrange, DiscoverOrangeEnd))
    CardNetwork.JCB -> Brush.linearGradient(listOf(JcbRed, JcbRedEnd))
    CardNetwork.UNIONPAY -> Brush.linearGradient(listOf(UnionPayNavy, UnionPayNavyEnd))
    CardNetwork.UNKNOWN -> Brush.linearGradient(listOf(UnknownGray, UnknownGrayEnd))
}

private fun formatPanForDisplay(pan: String?, maskPan: Boolean): String {
    if (pan == null) return "•••• •••• •••• ••••"
    if (maskPan) return "•••• •••• •••• ${pan.takeLast(4)}"
    return pan.chunked(4).joinToString(" ")
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PaymentCardPreview() {
    CardyTheme {
        PaymentCard(
            network = CardNetwork.VISA,
            pan = "4111111111111111",
            expiry = "12/27",
        )
    }
}
