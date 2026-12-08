package com.reelguard.ui.permission

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.reelguard.R
import com.reelguard.ui.guide.AccessibilityGuideActivity

/** Full screen shown after setup whenever the service is off: Allow, then the disclosure sheet, then Settings with the guide. */
@Composable
fun MissingPermissionScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    var asking by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onClose)
    Surface(
        Modifier.fillMaxSize().testTag("missing_permission"),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Column(
            Modifier.statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val close = stringResource(R.string.perm_close)
            TextButton(onClick = onClose, modifier = Modifier.semantics { contentDescription = close }.testTag("perm_close")) {
                Text("✕", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onErrorContainer)
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.perm_missing_title), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.perm_missing_body), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(24.dp))
            PermissionRow(granted = false, onAllow = { asking = true })
        }
    }
    if (asking) {
        AccessibilitySheet(
            onAccept = {
                asking = false
                AccessibilityGuideActivity.start(context)
            },
            onDeny = { asking = false },
        )
    }
}
