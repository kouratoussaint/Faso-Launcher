package org.fasolauncher.app.feature.home

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToInt
import org.fasolauncher.app.container
import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.GoldBrush
import org.fasolauncher.app.core.designsystem.SpaceGrotesk
import org.fasolauncher.app.core.designsystem.glassPanel
import org.fasolauncher.app.core.i18n.dateLocale
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.system.SystemFlows
import org.fasolauncher.app.core.weather.WeatherState
import org.fasolauncher.app.feature.weather.weatherIcon

/**
 * Grille de l'accueil : chaque élément occupe spanX×spanY cellules. La taille des cellules dépend de
 * l'espace disponible (insets et écran), jamais de dimensions fixes en pixels.
 */
@Composable
fun CellGrid(
    columns: Int,
    rows: Int,
    items: List<HomeItemEntity>,
    modifier: Modifier = Modifier,
    itemContent: @Composable (HomeItemEntity) -> Unit,
) {
    Layout(
        modifier = modifier,
        content = { items.forEach { item -> androidx.compose.runtime.key(item.id) { Box { itemContent(item) } } } },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val cw = width / columns
        val ch = height / rows
        val placeables = measurables.mapIndexed { i, m ->
            val it = items[i]
            m.measure(Constraints.fixed(cw * it.spanX.coerceAtMost(columns), ch * it.spanY.coerceAtMost(rows)))
        }
        layout(width, height) {
            placeables.forEachIndexed { i, pl ->
                val it = items[i]
                pl.place(it.cellX * cw, it.cellY * ch)
            }
        }
    }
}

/** Icône de dossier : aperçu 2×2 des premières applications. */
@Composable
fun FolderIcon(children: List<HomeItemEntity>, size: Dp, modifier: Modifier = Modifier) {
    val inner = (size - 14.dp) / 2
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.5.dp, FasoColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(size / 4))
            .padding(5.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            children.take(4).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { child ->
                        val key = child.appKey
                        if (key != null) ThemedAppIcon(key, inner) else Box(Modifier.size(inner))
                    }
                }
            }
        }
    }
}

/** Taille d'icône adaptée à la cellule (petits écrans, 6 lignes, grande police). */
@Composable
fun CellIconBox(preferred: Dp, showLabel: Boolean, content: @Composable (Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val labelSpace = if (showLabel) 30.dp else 8.dp
        val available = minOf(maxWidth - 12.dp, maxHeight - labelSpace)
        content(preferred.coerceAtMost(available).coerceAtLeast(28.dp))
    }
}

/**
 * Widget interne Horloge (maquette 04) : panneau vitré à liseré or, chiffres dorés, date, et météo
 * en cache si l'utilisateur l'a activée (aucune requête ici). Heure réelle, sans sondage (TIME_TICK).
 */
@Composable
fun ClockWidget(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val ticks = remember(context) { SystemFlows.minuteTicks(context) }
    val now by ticks.collectAsStateWithLifecycle(initialValue = System.currentTimeMillis())
    val weather by context.container.weather.state.collectAsStateWithLifecycle(initialValue = WeatherState())
    val is24 = DateFormat.is24HourFormat(context)
    val zoned = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
    val locale = dateLocale()
    val time = zoned.format(DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", locale))
    val date = zoned.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)).replaceFirstChar { it.titlecase(locale) }
    // Météo affichée seulement si activée et récente (moins de 6 h) : jamais de valeur périmée.
    val snap = weather.snapshot?.takeIf { weather.enabled && now - it.fetchedAt < 6 * 3_600_000L }
    val shadow = Shadow(Color.Black.copy(alpha = 0.45f), offset = androidx.compose.ui.geometry.Offset(0f, 3f), blurRadius = 6f)
    BoxWithConstraints(modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)) {
        val shape = RoundedCornerShape(26.dp)
        val big = (maxHeight.value * 0.46f).coerceIn(30f, 72f).sp
        val showWeather = snap != null && maxWidth > 250.dp
        Row(
            Modifier.fillMaxSize().glassPanel(shape).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) { heading() },
                horizontalAlignment = if (showWeather) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                Text(
                    time,
                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = SpaceGrotesk, brush = GoldBrush, shadow = shadow, fontSize = big, lineHeight = big),
                    maxLines = 1,
                )
                Text(
                    date,
                    style = MaterialTheme.typography.titleSmall,
                    color = FasoColors.Ivory,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 16.sp, stepSize = 1.sp),
                )
            }
            if (showWeather && snap != null) {
                Box(Modifier.padding(horizontal = 10.dp).width(1.dp).fillMaxHeight(0.7f).background(FasoColors.Gold.copy(alpha = 0.45f)))
                Column(
                    Modifier.widthIn(max = 110.dp).semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(weatherIcon(snap.code, snap.isDay), null, tint = FasoColors.Gold, modifier = Modifier.size(34.dp))
                    Text(
                        "${snap.temperatureC.roundToInt()} °C",
                        style = MaterialTheme.typography.titleLarge.copy(shadow = shadow),
                        color = Color.White,
                        maxLines = 1,
                    )
                    Text(
                        snap.city.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = FasoColors.Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Indique si une clé d'application est installée selon la liste courante. */
fun Set<AppKey>.isAvailable(key: AppKey?): Boolean = key != null && key in this
