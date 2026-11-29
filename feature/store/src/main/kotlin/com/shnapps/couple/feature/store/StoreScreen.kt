package com.shnapps.couple.feature.store

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shnapps.couple.core.designsystem.component.CinematicCard
import com.shnapps.couple.core.designsystem.component.GlowButton
import com.shnapps.couple.core.designsystem.component.GlowButtonStyle
import com.shnapps.couple.core.designsystem.component.HeatFlames
import com.shnapps.couple.core.designsystem.icon.AfterhoursIcons
import com.shnapps.couple.core.designsystem.theme.AfterhoursTheme
import com.shnapps.couple.core.designsystem.theme.EyebrowTextStyle
import com.shnapps.couple.core.designsystem.theme.ProvideTier
import com.shnapps.couple.core.designsystem.theme.tierColors
import com.shnapps.couple.core.model.Intensity
import com.shnapps.couple.core.ui.ErrorBanner
import com.shnapps.couple.core.ui.FreeRunBanner
import com.shnapps.couple.core.ui.ScreenHeading
import com.shnapps.couple.core.ui.ScreenScaffold
import com.shnapps.couple.core.ui.SecureScreen
import com.shnapps.couple.core.ui.SettingsGroup
import com.shnapps.couple.core.ui.SettingsRow
import com.shnapps.couple.core.ui.onDay

/**
 * The packs, and what they cost (V2 rule 5).
 *
 * Modern Paywall Showcase: headline "Unlock the full experience.",
 * leading with the Everything Bundle (BEST VALUE) hero showcase card, followed by compact single pack options below.
 */
@Composable
fun StoreScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StoreViewModel = hiltViewModel(),
) {
    SecureScreen()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    StoreContent(
        state = state,
        actions = StoreActions(
            onBuy = { level -> activity?.let { viewModel.buy(it, level) } },
            onRestore = viewModel::restore,
            onDismissError = viewModel::dismissError,
            onBack = onBack,
        ),
        modifier = modifier,
    )
}

/** Everything this screen can do, gathered so the content stays easy to preview. */
internal data class StoreActions(
    val onBuy: (Intensity) -> Unit = {},
    val onRestore: () -> Unit = {},
    val onDismissError: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
internal fun StoreContent(
    state: StoreUiState,
    actions: StoreActions,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(
        modifier = modifier,
        title = "Packs",
        onBack = actions.onBack,
        backLabel = "Not now",
    ) {
        ScreenHeading(
            eyebrow = "Afterhours",
            headline = "Unlock the full experience.",
            body = "One-time purchase · Shared with your partner · No subscription",
        )

        state.access.freeUntilMillis?.let { FreeRunBanner(untilMillis = it) }

        // Free Included Banner
        SettingsGroup {
            SettingsRow(
                icon = AfterhoursIcons.Check,
                title = "Mild and Flirty",
                detail = "Free for ever. No account, no purchase.",
                value = "Included",
            )
        }

        val extremePack = state.packs.firstOrNull { it.level == Intensity.EXTREME }
        val singlePacks = state.packs.filter { it.level != Intensity.EXTREME }

        // Hero Full-Access Showcase Card (Everything Bundle)
        extremePack?.let { pack ->
            HeroPackCard(
                pack = pack,
                busy = state.busy,
                freeUntilMillis = state.access.freeUntilMillis.takeIf { state.access.freeForNow },
                onBuy = { actions.onBuy(pack.level) },
            )
        }

        // Single Packs Section (Hot, Spicy)
        if (singlePacks.isNotEmpty()) {
            Text(
                text = "OR CHOOSE A SINGLE PACK",
                style = EyebrowTextStyle,
                color = AfterhoursTheme.colors.textFaint,
                modifier = Modifier.padding(top = AfterhoursTheme.spacing.xs),
            )

            for (pack in singlePacks) {
                SinglePackCard(
                    pack = pack,
                    asked = pack.level == state.asked,
                    busy = state.busy,
                    freeUntilMillis = state.access.freeUntilMillis.takeIf { state.access.freeForNow },
                    onBuy = { actions.onBuy(pack.level) },
                )
            }
        }

        GlowButton(
            text = "Restore purchases",
            onClick = actions.onRestore,
            style = GlowButtonStyle.Quiet,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.restoredNothing) {
            Text(
                text = "Nothing to restore on this account.",
                style = MaterialTheme.typography.bodySmall,
                color = AfterhoursTheme.colors.textMuted,
            )
        }
        state.error?.let { ErrorBanner(message = it.message(), onDismiss = actions.onDismissError) }

        Text(
            text = "Billed once by Google Play. The limits profile, the safe word and the aftercare cards are free, always.",
            style = MaterialTheme.typography.bodySmall,
            color = AfterhoursTheme.colors.textFaint,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun HeroPackCard(
    pack: StoreUiState.Pack,
    busy: Boolean,
    freeUntilMillis: Long?,
    onBuy: () -> Unit,
) {
    val spacing = AfterhoursTheme.spacing
    val brass = AfterhoursTheme.colors.brass
    val openDescription = "Opens " + Intensity.entries.filter { it.level <= pack.level.level }.joinToString(", ") { it.label }

    val description = buildAnnotatedString {
        append("Unlocks ")
        withStyle(SpanStyle(color = tierColors(Intensity.EXTREME).onDark, fontWeight = FontWeight.SemiBold)) {
            append("Extreme")
        }
        append(", ")
        withStyle(SpanStyle(color = tierColors(Intensity.HOT).onDark, fontWeight = FontWeight.SemiBold)) {
            append("Hot")
        }
        append(" & ")
        withStyle(SpanStyle(color = tierColors(Intensity.SPICY).onDark, fontWeight = FontWeight.SemiBold)) {
            append("Spicy")
        }
        append(" cards across all 7 games. Yours for good.")
    }

    ProvideTier(pack.level) {
        CinematicCard(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { contentDescription = openDescription },
            glowing = true,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(brass.copy(alpha = 0.15f))
                        .padding(horizontal = spacing.sm, vertical = spacing.xxs),
                ) {
                    Text(
                        text = "BEST VALUE",
                        style = EyebrowTextStyle.copy(fontSize = 10.sp, letterSpacing = 1.5.sp),
                        color = brass,
                    )
                }
                HeatFlames(count = pack.level.level, height = FLAMES)
            }

            Text(
                text = "Everything Bundle",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            pack.price?.let { priceText ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = priceText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = AfterhoursTheme.colors.brassBright,
                    )
                    Text(
                        text = "one-time",
                        style = MaterialTheme.typography.bodySmall,
                        color = AfterhoursTheme.colors.textMuted,
                        modifier = Modifier.padding(bottom = spacing.xxs),
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = AfterhoursTheme.colors.textMuted,
            )

            when {
                pack.owned -> Owned()
                freeUntilMillis != null -> Text(
                    text = buildString {
                        append("Open until ${onDay(freeUntilMillis)}")
                        pack.price?.let { append(", then $it") }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AfterhoursTheme.colors.textMuted,
                )
                else -> GlowButton(
                    text = "Unlock Everything",
                    onClick = onBuy,
                    enabled = !busy,
                    leadingIcon = AfterhoursIcons.Spark,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SinglePackCard(
    pack: StoreUiState.Pack,
    asked: Boolean,
    busy: Boolean,
    freeUntilMillis: Long?,
    onBuy: () -> Unit,
) {
    val spacing = AfterhoursTheme.spacing
    val openDescription = "Opens " + Intensity.entries.filter { it.level <= pack.level.level }.joinToString(", ") { it.label }
    val title = when (pack.level) {
        Intensity.HOT -> "Hot Pack"
        Intensity.SPICY -> "Spicy Pack"
        else -> "${pack.level.label} Pack"
    }

    val subtitle = buildAnnotatedString {
        when (pack.level) {
            Intensity.HOT -> {
                append("Unlocks ")
                withStyle(SpanStyle(color = tierColors(Intensity.HOT).onDark, fontWeight = FontWeight.SemiBold)) {
                    append("Hot")
                }
                append(" & ")
                withStyle(SpanStyle(color = tierColors(Intensity.SPICY).onDark, fontWeight = FontWeight.SemiBold)) {
                    append("Spicy")
                }
                append(" cards in all 7 games")
            }
            Intensity.SPICY -> {
                append("Unlocks ")
                withStyle(SpanStyle(color = tierColors(Intensity.SPICY).onDark, fontWeight = FontWeight.SemiBold)) {
                    append("Spicy")
                }
                append(" cards in all 7 games")
            }
            else -> append("Every ${pack.level.label} card, in all seven games.")
        }
    }

    ProvideTier(pack.level) {
        CinematicCard(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { contentDescription = openDescription },
            glowing = asked,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AfterhoursTheme.colors.textMuted,
                    )
                }
                HeatFlames(count = pack.level.level, height = FLAMES)
            }

            when {
                pack.owned -> Owned()
                freeUntilMillis != null -> Text(
                    text = buildString {
                        append("Open until ${onDay(freeUntilMillis)}")
                        pack.price?.let { append(", then $it") }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AfterhoursTheme.colors.textMuted,
                )
                else -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    pack.price?.let { priceText ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                text = priceText,
                                style = MaterialTheme.typography.titleMedium,
                                color = AfterhoursTheme.colors.brassBright,
                            )
                            Text(
                                text = "one-time",
                                style = MaterialTheme.typography.bodySmall,
                                color = AfterhoursTheme.colors.textMuted,
                            )
                        }
                    }
                    GlowButton(
                        text = "Unlock",
                        onClick = onBuy,
                        enabled = !busy,
                        leadingIcon = AfterhoursIcons.Spark,
                    )
                }
            }
        }
    }
}

@Composable
private fun Owned() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AfterhoursTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AfterhoursIcons.Check,
            contentDescription = null,
            tint = AfterhoursTheme.colors.brass,
            modifier = Modifier.size(OWNED_ICON),
        )
        Text(
            text = "Yours, for good.",
            style = MaterialTheme.typography.titleSmall,
            color = AfterhoursTheme.colors.brass,
        )
    }
}

private val FLAMES = 18.dp
private val OWNED_ICON = 20.dp

private fun StoreError.message(): String = when (this) {
    StoreError.OFFLINE -> "You're offline. Buying needs the network."
    StoreError.UNAVAILABLE -> "Purchases aren't available on this device."
    StoreError.NOT_FOR_SALE -> "The store doesn't have this pack yet. Nothing was charged."
    StoreError.PENDING -> "Your payment is waiting to clear. The pack opens by itself once it does."
    StoreError.NOTHING_TO_RESTORE -> "Nothing to restore on this account."
    StoreError.OTHER -> "That didn't work. Nothing was charged."
}
