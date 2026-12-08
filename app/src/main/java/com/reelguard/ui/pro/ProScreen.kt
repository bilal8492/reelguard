package com.reelguard.ui.pro

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.reelguard.R
import com.reelguard.billing.BillingRepository
import com.reelguard.billing.BillingState
import com.reelguard.billing.Plan
import com.reelguard.billing.PlanPeriod
import com.reelguard.billing.ProProduct
import com.reelguard.data.datastore.Settings
import com.reelguard.data.datastore.SettingsRepository
import com.reelguard.ui.common.PrimaryButton
import com.reelguard.ui.common.ScreenTitle
import com.reelguard.ui.common.SecondaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ProState(
    val billing: BillingState,
    val subscribed: Boolean,
    val earlyUser: Boolean,
)

@HiltViewModel
class ProViewModel
    @Inject
    constructor(
        private val billing: BillingRepository,
        settings: SettingsRepository,
    ) : ViewModel() {
        val state: StateFlow<ProState?> =
            combine(billing.state, settings.settings) { b, s: Settings -> ProState(b, s.proSubscribed, s.earlyUser) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

        private val _messages = Channel<Int>(Channel.BUFFERED)

        /** String resource ids to show once. */
        val messages = _messages.receiveAsFlow()

        fun refresh() = billing.refresh()

        fun buy(
            activity: Activity,
            plan: Plan,
        ) {
            if (!billing.buy(activity, plan)) _messages.trySend(R.string.pro_unavailable)
        }

        fun restore() =
            billing.refresh { subscribed ->
                _messages.trySend(
                    when (subscribed) {
                        true -> R.string.pro_restored
                        false -> R.string.pro_nothing_to_restore
                        null -> R.string.pro_unavailable
                    },
                )
            }
    }

@Composable
fun ProScreen(
    onClose: () -> Unit,
    vm: ProViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.refresh() }
    LaunchedEffect(Unit) { vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() } }
    state?.let { s ->
        ProContent(
            state = s,
            onBuy = { plan -> context.activity()?.let { vm.buy(it, plan) } },
            onRestore = { vm.restore() },
            onRetry = { vm.refresh() },
            onManage = { context.openSubscriptions() },
            onClose = onClose,
        )
    }
}

@Composable
fun ProContent(
    state: ProState,
    onBuy: (Plan) -> Unit,
    onRestore: () -> Unit,
    onRetry: () -> Unit,
    onManage: () -> Unit,
    onClose: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(PlanPeriod.YEARLY) }
    val plans = state.billing.plans
    Column(Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ScreenTitle(stringResource(R.string.pro_title))
            Text(stringResource(R.string.pro_body), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.pro_free_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when {
                state.subscribed -> Note(stringResource(R.string.pro_active))
                state.earlyUser -> Note(stringResource(R.string.pro_early_user))
                state.billing.pending -> Note(stringResource(R.string.pro_pending))
                state.billing.loading && plans.isEmpty() -> Note(stringResource(R.string.pro_loading))
                plans.isEmpty() -> Note(stringResource(R.string.pro_unavailable))
                else ->
                    plans.forEach { plan ->
                        PlanRow(plan, plan.period == selected) { selected = plan.period }
                    }
            }
        }
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val chosen = plans.firstOrNull { it.period == selected } ?: plans.firstOrNull()
            val canBuy = !state.subscribed && !state.earlyUser && !state.billing.pending
            if (canBuy && chosen != null) {
                Text(
                    stringResource(R.string.pro_terms),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton(stringResource(R.string.pro_subscribe), { onBuy(chosen) }, Modifier.testTag("pro_subscribe"))
            } else if (canBuy && !state.billing.loading) {
                PrimaryButton(stringResource(R.string.pro_retry), onRetry)
            }
            if (state.subscribed) PrimaryButton(stringResource(R.string.pro_manage), onManage)
            SecondaryButton(
                stringResource(if (canBuy) R.string.pro_not_now else R.string.pro_close),
                onClose,
                Modifier.testTag("pro_close"),
            )
            if (canBuy) {
                TextButton(onClick = onRestore, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.pro_restore))
                }
            }
        }
    }
}

@Composable
private fun PlanRow(
    plan: Plan,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val name = if (plan.period == PlanPeriod.MONTHLY) R.string.pro_monthly else R.string.pro_yearly
    val price = if (plan.period == PlanPeriod.MONTHLY) R.string.pro_per_month else R.string.pro_per_year
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border =
            BorderStroke(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        modifier = Modifier.fillMaxWidth().testTag("pro_plan_${plan.period.basePlanId}"),
    ) {
        Row(
            Modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RadioButton(selected = selected, onClick = null)
            Text(stringResource(name), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(stringResource(price, plan.price), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun Note(text: String) = Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("pro_note"))

private tailrec fun Context.activity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.activity()
        else -> null
    }

private fun Context.openSubscriptions() {
    val url = "https://play.google.com/store/account/subscriptions?sku=${ProProduct.ID}&package=$packageName"
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
