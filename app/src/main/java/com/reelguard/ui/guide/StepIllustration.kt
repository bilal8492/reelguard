package com.reelguard.ui.guide

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelguard.R
import kotlinx.coroutines.delay

/** How long the switch shows "off" in step 3 before it flips on. */
private const val SWITCH_DELAY_MS = 1_800L

/**
 * A little phone that plays the three Settings screens, sliding from one to the next and showing where to tap in [step] (0 to 2).
 * It is drawn here rather than recorded, so it follows the app's theme and needs no video files. [compact] is the size used
 * inside the picture-in-picture window.
 */
@Composable
fun StepIllustration(
    step: Int,
    listLabel: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(if (compact) 12.dp else 24.dp)
    Box(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(if (compact) 2.dp else 4.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = { slideInHorizontally { it } togetherWith slideOutHorizontally { -it } },
            label = "screen",
        ) { screen ->
            Column(
                Modifier.fillMaxSize().padding(if (compact) 8.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 10.dp),
            ) {
                val appName = stringResource(R.string.app_name)
                when (screen) {
                    0 -> {
                        ScreenName(stringResource(R.string.guide_mock_accessibility), compact)
                        FillerRow(compact)
                        FillerRow(compact)
                        TapRow(listLabel, caption = null, compact = compact)
                    }
                    1 -> {
                        ScreenName(listLabel, compact)
                        TapRow(appName, caption = stringResource(R.string.guide_mock_off), compact = compact)
                        FillerRow(compact)
                        FillerRow(compact)
                    }
                    else -> {
                        ScreenName(appName, compact)
                        SwitchRow(compact)
                        FillerRow(compact)
                    }
                }
            }
        }
        Text(
            stringResource(R.string.guide_step_pill, step + 1),
            fontSize = if (compact) 10.sp else 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (compact) 6.dp else 12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.inverseSurface)
                    .padding(horizontal = if (compact) 10.dp else 18.dp, vertical = if (compact) 2.dp else 6.dp),
        )
    }
}

private fun rowShape(compact: Boolean) = RoundedCornerShape(if (compact) 8.dp else 14.dp)

private fun rowHeight(compact: Boolean) = if (compact) 28.dp else 50.dp

@Composable
private fun ScreenName(
    name: String,
    compact: Boolean,
) {
    Text(
        "‹  $name",
        fontSize = if (compact) 11.sp else 17.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
    )
}

/** Stands for the other entries on the screen, which are not worth reading. */
@Composable
private fun FillerRow(compact: Boolean) {
    Box(
        Modifier.fillMaxWidth().height(rowHeight(compact)).clip(rowShape(compact)).background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .padding(start = if (compact) 6.dp else 14.dp)
                .width(if (compact) 48.dp else 120.dp)
                .height(if (compact) 5.dp else 9.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}

@Composable
private fun Highlighted(
    compact: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .height(rowHeight(compact))
            .clip(rowShape(compact))
            .background(primary.copy(alpha = 0.16f))
            .border(if (compact) 1.5.dp else 2.dp, primary, rowShape(compact))
            .padding(horizontal = if (compact) 6.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
    ) { content() }
}

@Composable
private fun TapRow(
    label: String,
    caption: String?,
    compact: Boolean,
) {
    Highlighted(compact) {
        Column(Modifier.width(if (compact) 76.dp else 200.dp)) {
            Text(label, fontSize = if (compact) 10.sp else 16.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            if (caption != null && !compact) {
                Text(caption, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Pointer(compact)
    }
}

@Composable
private fun SwitchRow(compact: Boolean) {
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SWITCH_DELAY_MS)
        on = true
    }
    val knob by animateFloatAsState(if (on) 1f else 0f, tween(600), label = "knob")
    val trackW = if (compact) 26.dp else 48.dp
    val trackH = if (compact) 14.dp else 26.dp
    Highlighted(compact) {
        Text(
            stringResource(if (on) R.string.guide_mock_on else R.string.guide_mock_off),
            fontSize = if (compact) 10.sp else 16.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (!on) Pointer(compact)
        Box(
            Modifier
                .width(trackW)
                .height(trackH)
                .clip(CircleShape)
                .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .offset(x = 2.dp + (trackW - trackH) * knob)
                    .size(trackH - 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
            )
        }
    }
}

/** A pulsing dot that says "tap here". */
@Composable
private fun Pointer(compact: Boolean) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val scale by transition.animateFloat(1f, 1.5f, infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "scale")
    val size = if (compact) 10.dp else 22.dp
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = 2f - scale
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Box(Modifier.size(size / 2).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
    }
}
