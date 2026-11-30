package org.fasolauncher.app.feature.weather

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.SearchField
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.designsystem.SectionTitle
import org.fasolauncher.app.core.designsystem.SpaceGrotesk
import org.fasolauncher.app.core.net.NetworkException
import org.fasolauncher.app.core.weather.WeatherCity
import org.fasolauncher.app.core.weather.WeatherCodes
import org.fasolauncher.app.core.weather.WeatherKind
import org.fasolauncher.app.core.weather.WeatherRepository
import org.fasolauncher.app.core.weather.WeatherState
import org.fasolauncher.app.feature.customization.ToggleRow
import org.fasolauncher.app.core.i18n.dateLocale

fun weatherIcon(code: Int, isDay: Boolean): ImageVector = when (WeatherCodes.kind(code)) {
    WeatherKind.CLEAR -> if (isDay) FasoIcons.Sun else FasoIcons.Moon
    WeatherKind.PARTLY_CLOUDY -> if (isDay) FasoIcons.CloudSun else FasoIcons.Cloud
    WeatherKind.CLOUDY, WeatherKind.UNKNOWN -> FasoIcons.Cloud
    WeatherKind.FOG -> FasoIcons.Fog
    WeatherKind.DRIZZLE, WeatherKind.RAIN -> FasoIcons.Rain
    WeatherKind.SNOW -> FasoIcons.Snow
    WeatherKind.STORM -> FasoIcons.Storm
}

@Composable
private fun errorText(reason: NetworkException.Reason): String = stringResource(
    when (reason) {
        NetworkException.Reason.NETWORK -> R.string.weather_error_network
        NetworkException.Reason.SERVICE -> R.string.weather_error_service
        NetworkException.Reason.INVALID_RESPONSE -> R.string.weather_error_invalid
    },
)

private fun formatTime(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm", Locale.FRENCH))

private val textShadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 10f)

/**
 * Widget Météo de l'accueil. Ne déclenche aucune requête si la météo est désactivée ; sinon,
 * actualise au plus une fois par heure, uniquement pendant que l'accueil est visible.
 */
@Composable
fun WeatherWidget(onConfigure: () -> Unit, modifier: Modifier = Modifier) {
    val locale = dateLocale()
    val c = LocalContext.current.container
    val state by c.weather.state.collectAsStateWithLifecycle(initialValue = WeatherState())
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, state.enabled, state.city) {
        if (!state.enabled || state.city == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                c.weather.refresh()
                delay(15 * 60 * 1000L)
            }
        }
    }
    val snapshot = state.snapshot?.takeIf { it.city == state.city }
    val label = snapshot?.let { stringResource(WeatherCodes.label(it.code)) }
    val description = when {
        !state.enabled -> stringResource(R.string.weather_widget_disabled)
        state.city == null -> stringResource(R.string.weather_widget_choose_city)
        snapshot == null -> stringResource(R.string.weather_widget_loading)
        else -> stringResource(R.string.weather_content_description, snapshot.city.name, label.orEmpty(), snapshot.temperatureC.roundToInt())
    }
    BoxWithConstraints(
        modifier.fillMaxSize().padding(6.dp)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .testTag("weather_widget"),
        contentAlignment = Alignment.Center,
    ) {
        val wide = maxWidth > 220.dp
        Column(
            Modifier.clip(RoundedCornerShape(20.dp)).background(Color.Black.copy(alpha = 0.28f))
                .clickable(onClickLabel = stringResource(R.string.weather_title), onClick = onConfigure)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when {
                !state.enabled || state.city == null -> {
                    Icon(FasoIcons.CloudSun, null, tint = FasoColors.Gold, modifier = Modifier.size(28.dp))
                    Text(
                        if (!state.enabled) stringResource(R.string.weather_widget_disabled) else stringResource(R.string.weather_widget_choose_city),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge.copy(shadow = textShadow),
                    )
                    if (!state.enabled) Text(stringResource(R.string.weather_widget_configure), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                }
                snapshot == null -> {
                    if (state.lastError != null) {
                        Text(errorText(state.lastError!!), color = Color.White, style = MaterialTheme.typography.labelMedium)
                    } else {
                        CircularProgressIndicator(Modifier.size(24.dp), color = FasoColors.Gold, strokeWidth = 2.dp)
                    }
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(weatherIcon(snapshot.code, snapshot.isDay), null, tint = FasoColors.Gold, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${snapshot.temperatureC.roundToInt()}°",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SpaceGrotesk, shadow = textShadow),
                        )
                    }
                    Text(
                        snapshot.city.name,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(shadow = textShadow),
                    )
                    Text(label.orEmpty(), color = FasoColors.Gold, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                    if (wide && snapshot.days.size > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 4.dp)) {
                            snapshot.days.take(3).forEach { day ->
                                val name = runCatching {
                                    LocalDate.parse(day.date).format(DateTimeFormatter.ofPattern("EEE", locale))
                                }.getOrDefault(day.date)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(name, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                                    Icon(weatherIcon(day.code, true), null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("${day.minC.roundToInt()}° / ${day.maxC.roundToInt()}°", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    if (System.currentTimeMillis() - snapshot.fetchedAt > WeatherRepository.STALE_MS) {
                        Text(stringResource(R.string.weather_updated, formatTime(snapshot.fetchedAt)), color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

/** Réglages > Météo : activation explicite, données envoyées, choix de la ville, effacement. */
@Composable
fun WeatherSettingsScreen(onBack: () -> Unit, onMessage: (Int) -> Unit) {
    val p = LocalFasoPalette.current
    val c = LocalContext.current.container
    val scope = rememberCoroutineScope()
    val state by c.weather.state.collectAsStateWithLifecycle(initialValue = WeatherState())
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<WeatherCity>?>(null) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<NetworkException.Reason?>(null) }

    fun search() {
        if (query.trim().length < 2 || searching) return
        searching = true
        searchError = null
        scope.launch {
            results = try {
                c.weather.search(query)
            } catch (e: NetworkException) {
                searchError = e.reason
                null
            }
            searching = false
        }
    }

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("weather_settings")) {
        FasoTopBar(title = stringResource(R.string.weather_title), subtitle = stringResource(R.string.weather_subtitle), onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ToggleRow(
                label = stringResource(R.string.weather_enable),
                checked = state.enabled,
                tag = "weather_enable",
                onChange = { on -> scope.launch { c.weather.setEnabled(on) } },
                body = stringResource(R.string.weather_enable_body),
            )
            Text(stringResource(R.string.weather_privacy), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
            if (state.enabled) {
                SectionTitle(stringResource(R.string.weather_city_title))
                Text(
                    state.city?.let { stringResource(R.string.weather_city_chosen, listOf(it.name, it.subtitle).filter(String::isNotBlank).joinToString(", ")) }
                        ?: stringResource(R.string.weather_no_city),
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.onBackground,
                    modifier = Modifier.testTag("weather_city"),
                )
                SearchField(
                    value = query,
                    onValueChange = { query = it.take(80) },
                    placeholder = stringResource(R.string.weather_search_hint),
                    modifier = Modifier.fillMaxWidth().testTag("weather_search"),
                    onSubmit = ::search,
                )
                SecondaryButton(
                    if (searching) stringResource(R.string.weather_searching) else stringResource(R.string.weather_search_button),
                    onClick = ::search,
                    icon = FasoIcons.Search,
                    modifier = Modifier.fillMaxWidth().testTag("weather_search_button"),
                )
                searchError?.let { Text(errorText(it), color = p.danger, style = MaterialTheme.typography.bodyMedium) }
                results?.let { list ->
                    if (list.isEmpty()) Text(stringResource(R.string.weather_no_result), color = p.onSurfaceMuted)
                    list.forEachIndexed { i, city ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp)).background(p.surface)
                                .clickable(role = Role.Button) {
                                    results = null
                                    query = ""
                                    scope.launch { c.weather.setCity(city) }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("weather_result_$i"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(FasoIcons.MapPin, null, tint = p.accent, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(city.name, color = p.onBackground, style = MaterialTheme.typography.titleSmall)
                                if (city.subtitle.isNotBlank()) Text(city.subtitle, color = p.onSurfaceMuted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                if (state.city != null) {
                    val snap = state.snapshot
                    if (snap != null && snap.city == state.city) {
                        Text(
                            "${snap.temperatureC.roundToInt()}° — ${stringResource(WeatherCodes.label(snap.code))} — " +
                                stringResource(R.string.weather_updated, formatTime(snap.fetchedAt)),
                            color = p.onBackground,
                            modifier = Modifier.testTag("weather_current"),
                        )
                    }
                    state.lastError?.let { Text(errorText(it), color = p.danger, style = MaterialTheme.typography.bodyMedium) }
                    SecondaryButton(
                        stringResource(R.string.weather_refresh),
                        onClick = { scope.launch { c.weather.refresh(force = true) } },
                        icon = FasoIcons.Undo,
                        modifier = Modifier.fillMaxWidth().testTag("weather_refresh"),
                    )
                }
            }
            if (state.enabled || state.city != null || state.snapshot != null) {
                SecondaryButton(
                    stringResource(R.string.weather_clear_data),
                    onClick = {
                        scope.launch {
                            c.weather.clear()
                            onMessage(R.string.weather_cleared)
                        }
                    },
                    icon = FasoIcons.Trash,
                    modifier = Modifier.fillMaxWidth().testTag("weather_clear"),
                )
            }
            Box(Modifier.padding(vertical = 8.dp)) {
                Text(stringResource(R.string.weather_attribution), style = MaterialTheme.typography.labelSmall, color = p.onSurfaceMuted)
            }
        }
    }
}
