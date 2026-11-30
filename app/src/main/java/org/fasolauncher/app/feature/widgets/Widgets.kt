package org.fasolauncher.app.feature.widgets

import android.appwidget.AppWidgetProviderInfo
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.catalog.QuoteEntry
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.SectionTitle
import org.fasolauncher.app.core.designsystem.SpaceGrotesk
import org.fasolauncher.app.core.designsystem.exposeTestTags
import org.fasolauncher.app.core.designsystem.glassPanel
import org.fasolauncher.app.core.i18n.dateLocale
import org.fasolauncher.app.core.system.SystemFlows
import org.fasolauncher.app.core.widgets.FasoWidgetHostView
import org.fasolauncher.app.core.widgets.WidgetProvider
import org.fasolauncher.app.core.widgets.WidgetSizing

/** Types de widgets internes. */
object InternalWidgetKind {
    const val CLOCK = "clock"
    const val DATE = "date"
    const val BATTERY = "battery"
    const val QUOTE = "quote"
    const val WEATHER = "weather"
}

private val textShadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 10f)

/** Widget Date : jour, numéro, mois — mis à jour au changement de date, sans sondage. */
@Composable
fun DateWidget(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val ticks = remember(context) { SystemFlows.minuteTicks(context) }
    val now by ticks.collectAsStateWithLifecycle(initialValue = System.currentTimeMillis())
    val date = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
    val locale = dateLocale()
    val day = date.format(DateTimeFormatter.ofPattern("EEEE", locale)).replaceFirstChar { it.titlecase(locale) }
    val month = date.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
    val desc = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    BoxWithConstraints(modifier.fillMaxSize().padding(6.dp).semantics(mergeDescendants = true) { contentDescription = desc }, contentAlignment = Alignment.Center) {
        val big = (minOf(maxWidth.value, maxHeight.value) * 0.42f).coerceIn(24f, 64f).sp
        Column(
            Modifier.clip(RoundedCornerShape(20.dp)).background(Color.Black.copy(alpha = 0.28f)).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(day, color = FasoColors.Gold, style = MaterialTheme.typography.labelLarge.copy(shadow = textShadow))
            Text(
                date.dayOfMonth.toString(),
                color = Color.White,
                style = MaterialTheme.typography.displayMedium.copy(fontFamily = SpaceGrotesk, fontSize = big, lineHeight = big, shadow = textShadow),
            )
            Text(month, color = Color.White, style = MaterialTheme.typography.labelMedium.copy(shadow = textShadow))
        }
    }
}

/** Widget Batterie : anneau et pourcentage réels (diffusion ACTION_BATTERY_CHANGED). */
@Composable
fun BatteryWidget(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val flow = remember(context) { SystemFlows.battery(context) }
    val battery by flow.collectAsStateWithLifecycle(initialValue = null)
    val b = battery
    val desc = when {
        b == null -> stringResource(R.string.widget_battery)
        b.charging -> stringResource(R.string.widget_battery_charging, b.percent)
        else -> stringResource(R.string.widget_battery_level, b.percent)
    }
    BoxWithConstraints(modifier.fillMaxSize().padding(8.dp).semantics(mergeDescendants = true) { contentDescription = desc }, contentAlignment = Alignment.Center) {
        val ring = minOf(maxWidth, maxHeight) * 0.9f
        Box(Modifier.size(ring), contentAlignment = Alignment.Center) {
            val level = (b?.percent ?: 0) / 100f
            val color = when {
                b == null -> FasoColors.Neutral
                b.percent <= 15 && !b.charging -> FasoColors.Red
                else -> FasoColors.Green
            }
            Canvas(Modifier.fillMaxSize()) {
                val stroke = size.minDimension * 0.1f
                drawCircle(Color.Black.copy(alpha = 0.35f))
                drawArc(Color.White.copy(alpha = 0.25f), 0f, 360f, false, Offset(stroke / 2, stroke / 2), Size(size.width - stroke, size.height - stroke), style = Stroke(stroke))
                drawArc(color, -90f, 360f * level, false, Offset(stroke / 2, stroke / 2), Size(size.width - stroke, size.height - stroke), style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (b?.charging == true) Text("⚡", color = FasoColors.Gold, fontSize = (ring.value * 0.16f).sp)
                Text(
                    if (b == null) "—" else "${b.percent} %",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGrotesk, fontSize = (ring.value * 0.2f).coerceIn(12f, 28f).sp),
                )
            }
        }
    }
}

/** Widget Citation (facultatif) : une citation vérifiée par jour ; rien si le catalogue est vide. */
@Composable
fun QuoteWidget(onOpenCatalog: () -> Unit, modifier: Modifier = Modifier) {
    val catalog = LocalContext.current.container.catalog
    val quotes by produceState<List<QuoteEntry>?>(null) { value = catalog.load() }
    val quote = quotes?.let { catalog.quoteOfDay(it, LocalDate.now().toEpochDay()) }
    // Panneau vitré à liseré or (refonte) : guillemets dorés, citation, auteur et source datée.
    Box(
        modifier.fillMaxSize().padding(6.dp).glassPanel(RoundedCornerShape(22.dp)).clickable(onClick = onOpenCatalog).padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (quote == null) {
            Text(stringResource(R.string.catalog_empty_title), color = Color.White, style = MaterialTheme.typography.bodySmall)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(FasoIcons.Quote, null, tint = FasoColors.Gold, modifier = Modifier.size(28.dp).align(Alignment.Top))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    if (quote.demo) Text(stringResource(R.string.catalog_demo_badge), color = FasoColors.Gold, style = MaterialTheme.typography.labelSmall)
                    Text(
                        "« ${quote.text} »",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 16.sp, stepSize = 1.sp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("— ${quote.creator}", color = FasoColors.Gold, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${quote.title} (${quote.date})", color = FasoColors.Ivory.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * Widget Android hébergé (AppWidgetHostView). Si le fournisseur a disparu, un état
 * « indisponible » est affiché (jamais de simulation).
 */
@Composable
fun AppWidgetCell(appWidgetId: Int, onLongPress: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalContext.current.container
    val info = remember(appWidgetId) { c.widgets.infoFor(appWidgetId) }
    if (info == null) {
        UnavailableWidget(modifier)
        return
    }
    BoxWithConstraints(modifier.fillMaxSize().padding(4.dp)) {
        val w = maxWidth.value
        val h = maxHeight.value
        AndroidView(
            factory = { ctx ->
                (c.widgets.host.createView(ctx, appWidgetId, info) as FasoWidgetHostView).apply {
                    this.onLongPress = onLongPress
                }
            },
            update = { view ->
                (view as? FasoWidgetHostView)?.onLongPress = onLongPress
                c.widgets.updateSize(view, w, h)
            },
            modifier = Modifier.fillMaxSize().testTag("appwidget_$appWidgetId"),
        )
    }
}

@Composable
fun UnavailableWidget(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(6.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(FasoIcons.Widgets, null, tint = Color.White.copy(alpha = 0.8f))
        Text(stringResource(R.string.widget_unavailable), color = Color.White, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        Text(stringResource(R.string.widget_unavailable_body), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 3)
    }
}

/** Choix proposé dans le sélecteur. */
sealed interface WidgetChoice {
    data class Internal(val kind: String, val spanX: Int, val spanY: Int) : WidgetChoice
    data class Provider(val provider: WidgetProvider) : WidgetChoice
}

/** Sélecteur de widgets : widgets Faso Launcher puis widgets des applications installées. */
@Composable
fun WidgetPicker(
    cellWidthDp: Float,
    cellHeightDp: Float,
    columns: Int,
    rows: Int,
    quoteAvailable: Boolean,
    onPick: (WidgetChoice) -> Unit,
    onClose: () -> Unit,
) {
    val p = LocalFasoPalette.current
    val c = LocalContext.current.container
    val providers by produceState<List<WidgetProvider>?>(null, cellWidthDp, cellHeightDp, columns, rows) {
        value = withContext(Dispatchers.Default) { c.widgets.providers(cellWidthDp, cellHeightDp, columns, rows) }
    }
    val internal = buildList {
        add(Triple(InternalWidgetKind.CLOCK, R.string.widget_clock, columns to 2))
        add(Triple(InternalWidgetKind.DATE, R.string.widget_date, 2 to 2))
        add(Triple(InternalWidgetKind.BATTERY, R.string.widget_battery, 2 to 2))
        if (quoteAvailable) add(Triple(InternalWidgetKind.QUOTE, R.string.widget_quote, columns to 2))
        add(Triple(InternalWidgetKind.WEATHER, R.string.widget_weather, columns to 2))
    }
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("widget_picker")) {
        FasoTopBar(
            title = stringResource(R.string.widgets_title),
            subtitle = stringResource(R.string.widgets_subtitle),
            actions = {
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    Icon(FasoIcons.Close, contentDescription = stringResource(R.string.action_close), tint = p.onBackground)
                }
            },
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { SectionTitle(stringResource(R.string.widgets_faso)) }
            items(internal, key = { it.first }) { (kind, label, span) ->
                PickerRow(
                    title = stringResource(label),
                    subtitle = if (kind == InternalWidgetKind.QUOTE) {
                        stringResource(R.string.widget_quote_desc)
                    } else if (kind == InternalWidgetKind.WEATHER) {
                        stringResource(R.string.widget_weather_desc)
                    } else {
                        stringResource(R.string.widget_size, span.first, span.second)
                    },
                    tag = "pick_$kind",
                    onClick = { onPick(WidgetChoice.Internal(kind, span.first, span.second)) },
                ) {
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)).background(FasoColors.DeepGreen)) {
                        when (kind) {
                            InternalWidgetKind.DATE -> DateWidget()
                            InternalWidgetKind.BATTERY -> BatteryWidget()
                            InternalWidgetKind.QUOTE -> Icon(FasoIcons.Quote, null, tint = FasoColors.Gold, modifier = Modifier.align(Alignment.Center))
                            InternalWidgetKind.WEATHER -> Icon(FasoIcons.CloudSun, null, tint = FasoColors.Gold, modifier = Modifier.align(Alignment.Center))
                            else -> Icon(FasoIcons.Clock, null, tint = FasoColors.Gold, modifier = Modifier.align(Alignment.Center))
                        }
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.widgets_apps)) }
            val list = providers
            when {
                list == null -> item {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(24.dp), color = p.accent)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.widgets_loading), color = p.onSurfaceMuted)
                    }
                }
                list.isEmpty() -> item { Text(stringResource(R.string.widgets_none), color = p.onSurfaceMuted, modifier = Modifier.padding(8.dp)) }
                else -> items(list, key = { it.info.provider.flattenToString() + it.info.profile.hashCode() }) { prov ->
                    PickerRow(
                        title = prov.label,
                        subtitle = prov.appLabel + " · " + stringResource(R.string.widget_size, prov.spanX, prov.spanY),
                        tag = providerTag(prov.info),
                        onClick = { onPick(WidgetChoice.Provider(prov)) },
                    ) { ProviderPreview(prov.info) }
                }
            }
        }
    }
}

@Composable
private fun ProviderPreview(info: AppWidgetProviderInfo) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val image by produceState<ImageBitmap?>(null, info) {
        value = withContext(Dispatchers.Default) {
            val d: Drawable? = runCatching { info.loadPreviewImage(context, (density * 160).toInt()) }.getOrNull()
                ?: runCatching { info.loadIcon(context, (density * 160).toInt()) }.getOrNull()
            d?.let { runCatching { it.toBitmap(160, 160).asImageBitmap() }.getOrNull() }
        }
    }
    Box(Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
        image?.let { Image(it, contentDescription = null, modifier = Modifier.size(64.dp)) }
            ?: Icon(FasoIcons.Widgets, null, tint = LocalFasoPalette.current.onSurfaceMuted)
    }
}

@Composable
private fun PickerRow(title: String, subtitle: String, tag: String, onClick: () -> Unit, preview: @Composable () -> Unit) {
    val p = LocalFasoPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(p.surface)
            .border(1.dp, p.outline, RoundedCornerShape(16.dp))
            .clickable(onClickLabel = title, onClick = onClick)
            .padding(8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        preview()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = p.onBackground, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
        }
        Icon(FasoIcons.Plus, null, tint = p.accent)
    }
}

/** Redimensionnement par boutons (accessible), borné par le fournisseur et la grille. */
@Composable
fun ResizeWidgetDialog(
    spanX: Int,
    spanY: Int,
    rangeX: IntRange,
    rangeY: IntRange,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val p = LocalFasoPalette.current
    var w by remember { mutableIntStateOf(spanX.coerceIn(rangeX)) }
    var h by remember { mutableIntStateOf(spanY.coerceIn(rangeY)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.exposeTestTags(),
        containerColor = p.surface,
        title = { Text(stringResource(R.string.widget_resize_title), color = p.onBackground) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Stepper(stringResource(R.string.widget_width), w, rangeX, "resize_w") { w = it }
                Stepper(stringResource(R.string.widget_height), h, rangeY, "resize_h") { h = it }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(w, h) }, modifier = Modifier.testTag("resize_ok")) { Text(stringResource(R.string.action_apply), color = p.accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = p.onBackground) } },
    )
}

@Composable
private fun Stepper(label: String, value: Int, range: IntRange, tag: String, onChange: (Int) -> Unit) {
    val p = LocalFasoPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = p.onBackground, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange((value - 1).coerceIn(range)) }, enabled = value > range.first, modifier = Modifier.size(48.dp).testTag("${tag}_minus")) {
            Icon(FasoIcons.Minus, contentDescription = stringResource(R.string.widget_less) + " " + label, tint = p.accent)
        }
        Text(stringResource(R.string.widget_resize_cells, value), color = p.onBackground, modifier = Modifier.width(96.dp), textAlign = TextAlign.Center)
        IconButton(onClick = { onChange((value + 1).coerceIn(range)) }, enabled = value < range.last, modifier = Modifier.size(48.dp).testTag("${tag}_plus")) {
            Icon(FasoIcons.Plus, contentDescription = stringResource(R.string.widget_more) + " " + label, tint = p.accent)
        }
    }
}

/** Identifiant de test stable d'un fournisseur (caractères alphanumériques uniquement). */
fun providerTag(info: AppWidgetProviderInfo): String =
    "pick_provider_" + info.provider.flattenToShortString().replace(Regex("[^A-Za-z0-9]"), "_")

/** Plage de redimensionnement d'un widget Android selon son fournisseur. */
fun resizeRangesFor(info: AppWidgetProviderInfo?, minSpans: Pair<Int, Int>, spanX: Int, spanY: Int, columns: Int, rows: Int): Pair<IntRange, IntRange> {
    if (info == null) return (spanX..spanX) to (spanY..spanY)
    val horizontal = info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0
    val vertical = info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0
    return WidgetSizing.resizeRange(spanX, minSpans.first, columns, horizontal) to WidgetSizing.resizeRange(spanY, minSpans.second, rows, vertical)
}
