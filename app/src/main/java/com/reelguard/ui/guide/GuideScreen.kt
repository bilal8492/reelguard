package com.reelguard.ui.guide

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelguard.R
import com.reelguard.ui.common.PrimaryButton
import kotlinx.coroutines.delay

/** What the guide shows and how the activity wants to be told about the user's choices. */
data class GuideState(
    val appsList: AppsListLabel,
    val showRestrictedHint: Boolean,
    val inPip: Boolean,
    val voiceOn: Boolean,
)

@Composable
private fun stepText(
    step: Int,
    appsList: AppsListLabel,
): String =
    when (step) {
        0 ->
            stringResource(
                if (appsList == AppsListLabel.INSTALLED_APPS) R.string.guide_step1_installed else R.string.guide_step1_downloaded,
            )
        1 -> stringResource(R.string.guide_step2)
        else -> stringResource(R.string.guide_step3)
    }

@Composable
private fun listLabel(appsList: AppsListLabel): String =
    stringResource(if (appsList == AppsListLabel.INSTALLED_APPS) R.string.guide_label_installed else R.string.guide_label_downloaded)

/**
 * The guide. Full size it is a card over the real Settings screen; in the small picture-in-picture window only the looping
 * illustration and the current step remain. [onSpeak] gets the sentence for the step that just came up.
 */
@Composable
fun GuideScreen(
    state: GuideState,
    onVoiceChange: (Boolean) -> Unit,
    onGotIt: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(GuideSteps.STEP_MS)
            step = GuideSteps.next(step)
        }
    }
    val text = stepText(step, state.appsList)
    LaunchedEffect(step, state.voiceOn) {
        if (state.voiceOn) onSpeak(text)
    }
    if (state.inPip) {
        PipCard(step, text, state.appsList)
    } else {
        BackHandler(onBack = onGotIt)
        FullCard(step, state, onVoiceChange, onGotIt)
    }
}

@Composable
private fun PipCard(
    step: Int,
    text: String,
    appsList: AppsListLabel,
) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        StepIllustration(step, listLabel(appsList), compact = true, modifier = Modifier.fillMaxWidth().weight(1f))
        Text(
            text,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun FullCard(
    step: Int,
    state: GuideState,
    onVoiceChange: (Boolean) -> Unit,
    onGotIt: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    StepIllustration(step, listLabel(state.appsList), compact = false, modifier = Modifier.fillMaxWidth().height(260.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(GuideSteps.COUNT) { i -> StepLine(i, active = i == step, text = stepText(i, state.appsList)) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.guide_voice),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = state.voiceOn, onCheckedChange = onVoiceChange, modifier = Modifier.testTag("guide_voice"))
                    }
                    if (state.showRestrictedHint) {
                        Text(
                            stringResource(R.string.ob_restricted_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                PrimaryButton(stringResource(R.string.guide_got_it), onGotIt, Modifier.testTag("guide_got_it"))
            }
        }
    }
}

@Composable
private fun StepLine(
    index: Int,
    active: Boolean,
    text: String,
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (active) primary else MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                (index + 1).toString(),
                style = MaterialTheme.typography.labelLarge,
                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        )
    }
}
