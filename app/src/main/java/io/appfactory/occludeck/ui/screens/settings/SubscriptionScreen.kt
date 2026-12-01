package io.appfactory.occludeck.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.OccluDeskHeroIllustration
import io.appfactory.occludeck.ui.components.SectionLabel
import io.appfactory.occludeck.ui.theme.DeckTheme

private enum class BillingPlanOption(
    val title: String,
    val price: String,
    val caption: String,
    val badge: String?,
) {
    MONTHLY("Monthly", "$3.99 / mo", "Flexible month-to-month access", null),
    YEARLY("Annual", "$24.99 / yr", "Best value for exam & semester prep", "SAVE 48%"),
    LIFETIME("Lifetime", "$49.99 once", "Pay once, keep Pro forever", "ONE-TIME"),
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
                        onShowMessage("Opening Play Store checkout for ${selectedPlan.title}…")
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

    if (showPreviewPrompt) {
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
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to settings")
        }
        Text(
            "OccluDeck Plans & Pro",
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
                        text = if (isPro) "PRO ACTIVE" else "FREE PLAN",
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
                    text = if (isPro) "All On-Device Pro Tools Ready" else "Upgrade Your Study Studio",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text =
                    if (supportsCloudAuth) {
                        "Every Pro vision and voice workflow runs 100% locally on your phone with zero ads."
                    } else {
                        "Open-source FOSS edition with zero ads or tracking. All Pro vision & voice tools run locally."
                    },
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
            "FSRS-5 spaced repetition, retention curves & 84-day heatmap",
            "Manual Image Occlusion Studio with pinch-zoom & Hide-All",
            "Markdown + offline inline LaTeX math cards",
            "Bidirectional Anki .apkg import/export & JSON backup",
            "Glance home-screen review widget & Android Share Target",
        )
    val proFeatures =
        listOf(
            "One-Tap Vision Auto-Occlusion on anatomy, circuit & map diagrams",
            "Snap-Notes-to-Atomic-Cards from textbook & whiteboard photos",
            "Batch Multi-Page Deck Builder (1–20 pages with duplicate detection)",
            "Hands-Free Offline Voice-Recall Grading & spoken prompts",
        )
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Free Forever Core")
        Spacer(Modifier.height(6.dp))
        freeFeatures.forEach { FeatureCheckRow(text = it, isProAccent = false) }
        Spacer(Modifier.height(12.dp))
        SectionLabel("OccluDeck Pro (100% On-Device)")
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
        SectionLabel("Plan Options")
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
                            Text(option.title, style = MaterialTheme.typography.titleMedium)
                            option.badge?.let { badge ->
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            option.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(option.price, style = MaterialTheme.typography.titleSmall)
                        if (isSelected) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = "Selected plan",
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
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        if (state.supportsCloudAuth) {
            Button(
                onClick = onUpgradeClick,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (state.tier == AppTier.PRO) {
                        "Pro Active (${selectedPlan.title})"
                    } else {
                        "Continue with ${selectedPlan.title}"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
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
                    Text("Restore Purchases")
                }
                OutlinedButton(
                    onClick = onManagePlaySubscription,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Manage Subscription")
                }
            }
        } else {
            Text("FOSS Edition Notice", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "This F-Droid / GitHub build ships with zero billing libraries. Evaluate all Pro tools locally.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = onUpgradeClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (state.tier == AppTier.PRO) "Pro Preview Active" else "Preview Pro Features")
            }
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp)) { Text("Terms of Service") }
            TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp)) { Text("Privacy Policy") }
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
    val bodyText =
        when {
            !supportsCloudAuth && isAlreadyPro ->
                "Pro Preview is already active on this FOSS build. All on-device Pro tools are unlocked."
            !supportsCloudAuth ->
                "Unlock Pro Preview locally on this open-source build to evaluate Auto-Occlusion, Snap Notes, " +
                    "Batch Builder, and Voice Recall immediately."
            isAlreadyPro ->
                "You already have Pro Preview unlocked on this device. Google Play subscriptions for " +
                    "${plan.title} (${plan.price}) will connect here at store launch."
            else ->
                "Play Store checkout for ${plan.title} (${plan.price}) is being finalized for launch. " +
                    "You can unlock Pro Preview locally right now to test every Pro tool immediately."
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
        title = {
            Text(
                if (supportsCloudAuth) "Pro Checkout Preview" else "Local Pro Preview",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = { Text(bodyText, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            if (!isAlreadyPro) {
                Button(onClick = onActivatePreview, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Try Pro Preview")
                }
            } else {
                Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Done") }
            }
        },
        dismissButton = {
            if (!isAlreadyPro) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Not now") }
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
        onShowMessage("Could not open Google Play subscriptions on this device.")
    }
}
