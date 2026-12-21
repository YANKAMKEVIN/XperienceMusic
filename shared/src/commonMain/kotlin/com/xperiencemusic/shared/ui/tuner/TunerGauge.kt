package com.xperiencemusic.shared.ui.tuner

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.xperiencemusic.music.tuner.TunerSession
import com.xperiencemusic.shared.presentation.tuner.TunerUiState
import com.xperiencemusic.shared.ui.theme.Radius
import com.xperiencemusic.shared.ui.theme.Sizes

private val GAUGE_HEIGHT = 72.dp
private val MAJOR_TICK_INSET = 10.dp
private val MINOR_TICK_INSET = 24.dp
private val LINE_INSET = 4.dp
/** Keeps the needle's round cap inside the gauge at ±50 cents. */
private val NEEDLE_MARGIN = 8.dp
private val NEEDLE_WIDTH = 6.dp

/** Graduations every 10 cents, longer every 25: the gauge spans ±50 cents. */
private const val TICKS = 10
private const val MAJOR_EVERY = 5

/**
 * Horizontal tuner gauge: the green band in the middle is "in tune" (±5 cents), the needle shows how
 * far the string is (left = too low, right = too high). [position] is -1..1, null hides the needle.
 */
@Composable
fun TunerGauge(position: Float?, isInTune: Boolean, description: String, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(position ?: 0f, label = "tuner-needle")
    val track = MaterialTheme.colorScheme.outline
    val zone = MaterialTheme.colorScheme.tertiary.copy(alpha = if (isInTune) 0.6f else 0.3f)
    val needle = if (isInTune) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
    val center = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier.fillMaxWidth().height(GAUGE_HEIGHT).semantics { contentDescription = description }) {
        val bandFraction = (TunerSession.ENTER_TUNE_CENTS / TunerUiState.GAUGE_RANGE_CENTS).toFloat()
        val bandWidth = size.width * bandFraction
        drawRoundRect(
            zone,
            topLeft = Offset((size.width - bandWidth) / 2, 0f),
            size = Size(bandWidth, size.height),
            cornerRadius = CornerRadius(Radius.field.toPx()),
        )
        for (tick in 0..TICKS) {
            val x = size.width * tick / TICKS
            val inset = if (tick % MAJOR_EVERY == 0) MAJOR_TICK_INSET.toPx() else MINOR_TICK_INSET.toPx()
            drawLine(track, Offset(x, inset), Offset(x, size.height - inset), strokeWidth = Sizes.strokeMedium.toPx())
        }
        drawLine(center, Offset(size.width / 2, LINE_INSET.toPx()), Offset(size.width / 2, size.height - LINE_INSET.toPx()), strokeWidth = Sizes.hairline.toPx())
        if (position != null) {
            val x = size.width / 2 + animated * (size.width / 2 - NEEDLE_MARGIN.toPx())
            drawLine(needle, Offset(x, LINE_INSET.toPx()), Offset(x, size.height - LINE_INSET.toPx()), strokeWidth = NEEDLE_WIDTH.toPx(), cap = StrokeCap.Round)
        }
    }
}
