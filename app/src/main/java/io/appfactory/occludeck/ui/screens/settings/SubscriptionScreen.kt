package io.appfactory.occludeck.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.BuildConfig
import io.appfactory.occludeck.R
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.OccluDeskHeroIllustration
import io.appfactory.occludeck.ui.components.SectionLabel
import io.appfactory.occludeck.ui.theme.DeckTheme

private enum class BillingPlanOption {
    MONTHLY,
    YEARLY,
    LIFETIME,
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_title
                YEARLY -> R.string.plan_yearly_title
                LIFETIME -> R.string.plan_lifetime_title
            }

    @get:StringRes
    val priceRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_price
                YEARLY -> R.string.plan_yearly_price
                LIFETIME -> R.string.plan_lifetime_price
            }

    @get:StringRes
    val captionRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_caption
                YEARLY -> R.string.plan_yearly_caption
                LIFETIME -> R.string.plan_lifetime_caption
            }

    @get:StringRes
    val badgeRes: Int?
        get() =
            when (this) {
                MONTHLY -> null
                YEARLY -> R.string.plan_yearly_badge
                LIFETIME -> R.string.plan_lifetime_badge
            }
}

@Composable
fun SubscriptionScreen(
    controller: SettingsViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedPlan by rememberSaveable { mutableStateOf(BillingPlanOption.YEARLY) }
    var showPreviewPrompt by rememberSaveable { mutableStateOf(false) }
    var legalDoc by rememberSaveable { mutableStateOf<LegalDocKind?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { SubscriptionTopBar(onBack = onBack) }
        item { PlanStatusHeroCard(tier = state.tier, supportsCloudAuth = state.supportsCloudAuth) }
        item { PlanComparisonCard() }
        if (state.supportsCloudAuth) {
            item {
                PricingPreviewSection(
                    selected = selectedPlan,
                    onSelect = { selectedPlan = it },
                )
            }
        }
        item {
            SubscriptionActionsCard(
                state = state,
                selectedPlan = selectedPlan,
                onUpgradeClick = {
                    if (state.supportsCloudAuth && state.billingLive) {
                        onShowMessage(
                            context.getString(
                                R.string.plans_checkout_opening,
                                context.getString(selectedPlan.titleRes),
                            ),
                        )
                    } else {
                        showPreviewPrompt = true
                    }
                },
                onRestore = { controller.restorePurchases() },
                onManagePlaySubscription = { openPlaySubscriptions(context, onShowMessage) },
                onOpenPrivacy = { legalDoc = LegalDocKind.PRIVACY },
                onOpenTerms = { legalDoc = LegalDocKind.TERMS },
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (BuildConfig.DEBUG && showPreviewPrompt) {
        ProPreviewOfferDialog(
            plan = selectedPlan,
            supportsCloudAuth = state.supportsCloudAuth,
            isAlreadyPro = state.tier == AppTier.PRO,
            onDismiss = { showPreviewPrompt = false },
            onActivatePreview = {
                showPreviewPrompt = false
                controller.setPreviewTier(AppTier.PRO)
            },
        )
    }
    legalDoc?.let { kind ->
        LegalDocumentDialog(
            kind = kind,
            supportsCloudAuth = state.supportsCloudAuth,
            onDismiss = { legalDoc = null },
        )
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.plans_cd_back))
        }
        Text(
            stringResource(R.string.plans_top_title),
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlanStatusHeroCard(tier: AppTier, supportsCloudAuth: Boolean) {
    val isPro = tier == AppTier.PRO
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OccluDeskHeroIllustration(modifier = Modifier.size(width = 88.dp, height = 74.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ) {
                    Text(
                        text = stringResource(if (isPro) R.string.plans_badge_pro else R.string.plans_badge_free),
                        style = MaterialTheme.typography.labelSmall,
                        color =
                        if (isPro) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.plans_hero_pro_title else R.string.plans_hero_free_title,
                    ),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text =
                    stringResource(
                        if (supportsCloudAuth) R.string.plans_hero_play_desc else R.string.plans_hero_foss_desc,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlanComparisonCard() {
    val freeFeatures =
        listOf(
            stringResource(R.string.plans_free_feature_1),
            stringResource(R.string.plans_free_feature_2),
            stringResource(R.string.plans_free_feature_3),
            stringResource(R.string.plans_free_feature_4),
            stringResource(R.string.plans_free_feature_5),
        )
    val proFeatures =
        listOf(
            stringResource(R.string.plans_pro_feature_1),
            stringResource(R.string.plans_pro_feature_2),
            stringResource(R.string.plans_pro_feature_3),
            stringResource(R.string.plans_pro_feature_4),
        )
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.plans_free_heading))
        Spacer(Modifier.height(6.dp))
        freeFeatures.forEach { FeatureCheckRow(text = it, isProAccent = false) }
        Spacer(Modifier.height(12.dp))
        SectionLabel(stringResource(R.string.plans_pro_heading))
        Spacer(Modifier.height(6.dp))
        proFeatures.forEach { FeatureCheckRow(text = it, isProAccent = true) }
    }
}

@Composable
private fun FeatureCheckRow(text: String, isProAccent: Boolean) {
    val tint = if (isProAccent) DeckTheme.colors.again else MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            if (isProAccent) Icons.Outlined.AutoAwesome else Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
        )
        Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PricingPreviewSection(selected: BillingPlanOption, onSelect: (BillingPlanOption) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(R.string.plans_options_heading))
        BillingPlanOption.entries.forEach { option ->
            val isSelected = option == selected
            val borderColor =
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            Surface(
                shape = MaterialTheme.shapes.medium,
                color =
                if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    DeckTheme.colors.card
                },
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                modifier = Modifier.fillMaxWidth().clickable { onSelect(option) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(stringResource(option.titleRes), style = MaterialTheme.typography.titleMedium)
                            option.badgeRes?.let { badgeRes ->
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        stringResource(badgeRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            stringResource(option.captionRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(stringResource(option.priceRes), style = MaterialTheme.typography.titleSmall)
                        if (isSelected) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = stringResource(R.string.plans_cd_selected),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Suppress("LongParameterList")
@Composable
private fun SubscriptionActionsCard(
    state: SettingsUiState,
    selectedPlan: BillingPlanOption,
    onUpgradeClick: () -> Unit,
    onRestore: () -> Unit,
    onManagePlaySubscription: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    val selectedTitle = stringResource(selectedPlan.titleRes)
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        if (state.supportsCloudAuth) {
            PlaySubscriptionActionSection(
                state = state,
                selectedTitle = selectedTitle,
                onUpgradeClick = onUpgradeClick,
                onRestore = onRestore,
                onManagePlaySubscription = onManagePlaySubscription,
            )
        } else {
            FossSubscriptionActionSection(tier = state.tier, onUpgradeClick = onUpgradeClick)
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_btn_terms))
            }
            TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_btn_privacy_policy))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaySubscriptionActionSection(
    state: SettingsUiState,
    selectedTitle: String,
    onUpgradeClick: () -> Unit,
    onRestore: () -> Unit,
    onManagePlaySubscription: () -> Unit,
) {
    if (BuildConfig.DEBUG || state.billingLive) {
        Button(
            onClick = onUpgradeClick,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (state.tier == AppTier.PRO) {
                    stringResource(R.string.plans_btn_pro_active, selectedTitle)
                } else {
                    stringResource(R.string.plans_btn_continue_with, selectedTitle)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onRestore,
            enabled = !state.busy,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.plans_btn_restore))
        }
        OutlinedButton(
            onClick = onManagePlaySubscription,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.plans_btn_manage))
        }
    }
}

@Composable
private fun FossSubscriptionActionSection(tier: AppTier, onUpgradeClick: () -> Unit) {
    Text(stringResource(R.string.plans_foss_notice_title), style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(4.dp))
    Text(
        stringResource(R.string.plans_foss_notice_body),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (BuildConfig.DEBUG) {
        Spacer(Modifier.height(10.dp))
        Button(onClick = onUpgradeClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(
                    if (tier == AppTier.PRO) {
                        R.string.plans_btn_pro_preview_active
                    } else {
                        R.string.plans_btn_preview_pro
                    },
                ),
            )
        }
    }
}

@Composable
private fun ProPreviewOfferDialog(
    plan: BillingPlanOption,
    supportsCloudAuth: Boolean,
    isAlreadyPro: Boolean,
    onDismiss: () -> Unit,
    onActivatePreview: () -> Unit,
) {
    val planTitle = stringResource(plan.titleRes)
    val planPrice = stringResource(plan.priceRes)
    val bodyText =
        when {
            !supportsCloudAuth && isAlreadyPro -> stringResource(R.string.plans_dialog_foss_pro)
            !supportsCloudAuth -> stringResource(R.string.plans_dialog_foss_free)
            isAlreadyPro -> stringResource(R.string.plans_dialog_play_pro, planTitle, planPrice)
            else -> stringResource(R.string.plans_dialog_play_free, planTitle, planPrice)
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
        title = {
            Text(
                stringResource(
                    if (supportsCloudAuth) R.string.plans_dialog_title_play else R.string.plans_dialog_title_foss,
                ),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = { Text(bodyText, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            if (!isAlreadyPro) {
                Button(onClick = onActivatePreview, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.plans_btn_try_pro))
                }
            } else {
                Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_done))
                }
            }
        },
        dismissButton = {
            if (!isAlreadyPro) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_not_now))
                }
            }
        },
    )
}

private fun openPlaySubscriptions(context: Context, onShowMessage: (String) -> Unit) {
    val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    runCatching { context.startActivity(intent) }.onFailure {
        onShowMessage(context.getString(R.string.plans_open_error))
    }
}
