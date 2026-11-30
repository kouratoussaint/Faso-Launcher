package org.fasolauncher.app.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.DanFaniBand
import org.fasolauncher.app.core.designsystem.DisclaimerNote
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FlagRibbon
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.PrimaryButton
import org.fasolauncher.app.core.designsystem.SavannaHorizon
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.designsystem.StarDivider
import org.fasolauncher.app.core.designsystem.contentWidth

/** Logo maître + nom + signature. */
@Composable
fun BrandHeader(modifier: Modifier = Modifier, logoSize: Int = 112, horizontal: Boolean = false) {
    val p = LocalFasoPalette.current
    if (horizontal) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo_faso), contentDescription = stringResource(R.string.app_name), modifier = Modifier.size(logoSize.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                BrandTitle(MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
            }
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.logo_faso), contentDescription = stringResource(R.string.app_name), modifier = Modifier.size(logoSize.dp))
            Spacer(Modifier.height(12.dp))
            BrandTitle(MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceMuted)
        }
    }
}

/**
 * Nom de l'application en un seul texte (lu d'un tenant par TalkBack), sur une ligne : avec une
 * grande taille de police d'accessibilité, il est réduit au lieu d'être coupé au milieu d'un mot.
 */
@Composable
private fun BrandTitle(style: TextStyle) {
    val p = LocalFasoPalette.current
    val accent = if (p.isDark) FasoColors.Gold else FasoColors.DeepGreen
    // Nom lu dans les ressources (jamais traduit, mais vérifiable par la pseudo-langue) ;
    // le dernier mot prend la couleur d'accent.
    val name = stringResource(R.string.app_name)
    val title = remember(accent, name) {
        val split = name.lastIndexOf(' ').takeIf { it > 0 } ?: name.length
        buildAnnotatedString {
            append(name.substring(0, split))
            withStyle(SpanStyle(color = accent)) { append(name.substring(split)) }
        }
    }
    Text(
        title,
        style = style,
        color = p.onBackground,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize, stepSize = 1.sp),
    )
}

/** F01 — Bienvenue : présentation, statut indépendant, continuer ou quitter. Fonctionne hors ligne. */
@Composable
fun WelcomeScreen(onStart: () -> Unit, onQuit: () -> Unit) {
    val p = LocalFasoPalette.current
    Box(Modifier.fillMaxSize().background(p.background).testTag("welcome")) {
        FlagRibbon(Modifier.fillMaxWidth().height(120.dp).align(Alignment.TopEnd))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // Contenu défilant ; les actions restent toujours visibles en bas (petits écrans).
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(28.dp))
                BrandHeader(logoSize = 96)
                StarDivider(Modifier.width(160.dp).height(20.dp).padding(vertical = 4.dp))
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.welcome_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = p.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.welcome_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = p.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.contentWidth(),
                )
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth().contentWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Feature(FasoIcons.Brush, stringResource(R.string.welcome_feature_custom), Modifier.weight(1f))
                    Feature(FasoIcons.Image, stringResource(R.string.welcome_feature_wallpapers), Modifier.weight(1f))
                    Feature(FasoIcons.Grid, stringResource(R.string.welcome_feature_themes), Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.welcome_free), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                DisclaimerNote(Modifier.contentWidth())
                Spacer(Modifier.height(12.dp))
                SavannaHorizon(Modifier.fillMaxWidth().height(96.dp))
            }
            Column(
                Modifier.fillMaxWidth().background(p.background).padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PrimaryButton(
                    stringResource(R.string.welcome_start),
                    onStart,
                    icon = FasoIcons.ChevronRight,
                    modifier = Modifier.fillMaxWidth().contentWidth().testTag("welcome_start"),
                )
                TextButton(onClick = onQuit, modifier = Modifier.heightIn(min = 48.dp).testTag("welcome_quit")) {
                    Text(stringResource(R.string.action_quit), color = p.onBackground, style = MaterialTheme.typography.labelLarge)
                }
            }
            DanFaniBand(Modifier.fillMaxWidth().height(16.dp))
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    val p = LocalFasoPalette.current
    Column(modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(p.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = p.accent, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = p.onBackground, textAlign = TextAlign.Center)
    }
}

/** Résultat affiché après une demande de rôle. */
enum class RoleOutcome { NONE, GRANTED, REFUSED, UNAVAILABLE }

/** F02 — Choix du launcher par défaut, via le système uniquement. */
@Composable
fun RoleScreen(
    isDefault: Boolean,
    outcome: RoleOutcome,
    onRequest: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onNotNow: () -> Unit,
    onOpenHome: () -> Unit,
    wallpaperApplied: Boolean = false,
    onApplyWallpaper: (() -> Unit)? = null,
) {
    val p = LocalFasoPalette.current
    val granted = isDefault || outcome == RoleOutcome.GRANTED
    val refused = !granted && (outcome == RoleOutcome.REFUSED || outcome == RoleOutcome.UNAVAILABLE)
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("role")) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(20.dp))
            BrandHeader(horizontal = true, logoSize = 64)
            Spacer(Modifier.height(14.dp))
            if (!granted && !refused) {
                SavannaHorizon(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(20.dp)))
                Spacer(Modifier.height(16.dp))
            }
            Text(stringResource(R.string.role_title), style = MaterialTheme.typography.headlineLarge, color = p.onBackground, modifier = Modifier.semantics { heading() })
            Box(Modifier.padding(vertical = 10.dp).width(64.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(p.accent))
            // Après une réponse, l'explication remplace l'introduction : visible sans défilement.
            when {
                granted -> StatusLine(FasoIcons.Check, stringResource(R.string.role_already_default), p.secondary)
                refused -> {
                    val body = stringResource(if (outcome == RoleOutcome.UNAVAILABLE) R.string.role_unavailable else R.string.role_refused_body)
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.surfaceVariant).padding(16.dp).testTag("role_refused")) {
                        Text(stringResource(R.string.role_refused_title), style = MaterialTheme.typography.titleSmall, color = p.onBackground)
                        Spacer(Modifier.height(4.dp))
                        Text(body, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceMuted)
                    }
                }
                else -> Text(stringResource(R.string.role_body), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceMuted)
            }
            Spacer(Modifier.height(12.dp))
            BenefitCard(FasoIcons.Grid, stringResource(R.string.role_card_home_title), stringResource(R.string.role_card_home_body))
            BenefitCard(FasoIcons.Palette, stringResource(R.string.role_card_custom_title), stringResource(R.string.role_card_custom_body))
            BenefitCard(FasoIcons.StarFilled, stringResource(R.string.role_card_identity_title), stringResource(R.string.role_card_identity_body))
            Spacer(Modifier.height(12.dp))
        }
        // Actions toujours visibles.
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                granted -> {
                    // Fond d'écran Faso proposé, jamais imposé : appliqué seulement sur appui.
                    if (onApplyWallpaper != null) {
                        SecondaryButton(
                            stringResource(if (wallpaperApplied) R.string.role_wallpaper_applied else R.string.role_apply_wallpaper),
                            onApplyWallpaper,
                            icon = if (wallpaperApplied) FasoIcons.Check else FasoIcons.Image,
                            enabled = !wallpaperApplied,
                            modifier = Modifier.fillMaxWidth().testTag("role_apply_wallpaper"),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    PrimaryButton(stringResource(R.string.role_open_home), onOpenHome, icon = FasoIcons.Home, modifier = Modifier.fillMaxWidth().testTag("role_open_home"))
                    TextButton(onClick = onNotNow, modifier = Modifier.heightIn(min = 48.dp).testTag("role_continue")) {
                        Text(stringResource(R.string.action_continue), color = p.onBackground, style = MaterialTheme.typography.labelLarge)
                    }
                }
                refused -> {
                    PrimaryButton(stringResource(R.string.role_preview_mode), onNotNow, modifier = Modifier.fillMaxWidth().testTag("role_preview"))
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton(stringResource(R.string.role_open_system_settings), onOpenSystemSettings, modifier = Modifier.fillMaxWidth())
                }
                else -> {
                    PrimaryButton(stringResource(R.string.role_set_default), onRequest, icon = FasoIcons.Home, modifier = Modifier.fillMaxWidth().testTag("role_set_default"))
                    TextButton(onClick = onNotNow, modifier = Modifier.heightIn(min = 48.dp).testTag("role_not_now")) {
                        Text(stringResource(R.string.role_not_now), color = p.onBackground, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        DanFaniBand(Modifier.fillMaxWidth().height(14.dp), alpha = 0.9f)
    }
}

@Composable
private fun BenefitCard(icon: ImageVector, title: String, body: String) {
    val p = LocalFasoPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (p.isDark) FasoColors.Ivory else p.surface)
            .padding(14.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(FasoColors.DeepGreen), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = FasoColors.Gold, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = FasoColors.Black)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF3A433E))
        }
        Icon(FasoIcons.Check, contentDescription = null, tint = FasoColors.Green, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun StatusLine(icon: ImageVector, text: String, color: Color) {
    val p = LocalFasoPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.surfaceVariant).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, color = p.onBackground)
    }
}
