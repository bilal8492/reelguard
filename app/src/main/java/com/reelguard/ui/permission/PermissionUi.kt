package com.reelguard.ui.permission

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.reelguard.R
import com.reelguard.ui.common.PrimaryButton
import com.reelguard.ui.common.SecondaryButton

/** One row per permission: what it is, what it is for, and an Allow button (or "On" once it is granted). */
@Composable
fun PermissionRow(
    granted: Boolean,
    onAllow: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(stringResource(R.string.perm_accessibility), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.perm_accessibility_why), style = MaterialTheme.typography.bodyMedium)
        }
        if (granted) {
            Text(stringResource(R.string.perm_on), style = MaterialTheme.typography.titleMedium)
        } else {
            Button(onClick = onAllow, shape = CircleShape, modifier = Modifier.heightIn(min = 48.dp).testTag("allow")) {
                Text(stringResource(R.string.perm_allow), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/**
 * The prominent disclosure Play requires: what the accessibility service is used for, shown every time before Android Settings
 * opens. Only [onAccept] counts as consent; dismissing the sheet any other way is [onDeny].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessibilitySheet(
    onAccept: () -> Unit,
    onDeny: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDeny, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    stringResource(R.string.perm_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.testTag("disclosure_title"),
                )
                Text(stringResource(R.string.ob_disclosure_body), style = MaterialTheme.typography.bodyMedium)
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                    Text(
                        stringResource(R.string.perm_sheet_private),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                    )
                }
            }
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(stringResource(R.string.perm_deny), onDeny, Modifier.weight(1f).testTag("deny"))
                PrimaryButton(stringResource(R.string.perm_accept), onAccept, Modifier.weight(1f).testTag("accept"))
            }
        }
    }
}
