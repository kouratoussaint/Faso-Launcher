package org.fasolauncher.app.feature.catalog

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.catalog.QuoteEntry
import org.fasolauncher.app.core.designsystem.CardShape
import org.fasolauncher.app.core.designsystem.EmptyState
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoFilterChip
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.SearchField
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.search.TextNormalizer

private const val FILTER_ALL = "all"
private const val FILTER_FAVORITES = "favorites"
private val TAGS = listOf(
    "sagesse" to R.string.catalog_tag_sagesse,
    "leadership" to R.string.catalog_tag_leadership,
    "patriotisme" to R.string.catalog_tag_patriotisme,
    "education" to R.string.catalog_tag_education,
)

/**
 * F12 — Catalogue documentaire, consulté uniquement à l'initiative de l'utilisateur. N'affiche que
 * des citations vérifiées, avec source, date, contexte, licence et lien. Vide par défaut.
 */
@Composable
fun CatalogScreen(onBack: () -> Unit) {
    val p = LocalFasoPalette.current
    val context = LocalContext.current
    val catalog = context.container.catalog
    val scope = rememberCoroutineScope()
    val quotes by produceState<List<QuoteEntry>?>(null) { value = catalog.load() }
    val favorites by catalog.favoriteIds.collectAsStateWithLifecycle(initialValue = emptyList())
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(FILTER_ALL) }

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("catalog")) {
        FasoTopBar(title = stringResource(R.string.catalog_title), subtitle = stringResource(R.string.catalog_subtitle), onBack = onBack)
        val all = quotes
        if (all != null && all.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.catalog_empty_title),
                message = stringResource(R.string.catalog_empty_body),
                icon = FasoIcons.Bookmark,
                modifier = Modifier.testTag("catalog_empty"),
            )
            return@Column
        }
        SearchField(query, { query = it }, stringResource(R.string.catalog_search), Modifier.padding(horizontal = 16.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FasoFilterChip(stringResource(R.string.catalog_all), filter == FILTER_ALL, { filter = FILTER_ALL })
            FasoFilterChip(stringResource(R.string.catalog_favorites), filter == FILTER_FAVORITES, { filter = FILTER_FAVORITES }, Modifier.testTag("catalog_filter_favorites"))
            TAGS.forEach { (tag, label) -> FasoFilterChip(stringResource(label), filter == tag, { filter = tag }) }
        }
        val q = TextNormalizer.normalize(query)
        val shown = all.orEmpty().filter { e ->
            (filter == FILTER_ALL || (filter == FILTER_FAVORITES && e.id in favorites) || e.tags.contains(filter)) &&
                (q.isEmpty() || TextNormalizer.normalize("${e.text} ${e.creator} ${e.title}").contains(q))
        }
        if (filter == FILTER_FAVORITES && shown.isEmpty()) {
            Text(stringResource(R.string.catalog_no_favorites), color = p.onSurfaceMuted, modifier = Modifier.padding(16.dp))
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(shown, key = { it.id }) { e ->
                val fav = e.id in favorites
                Column(
                    Modifier.fillMaxWidth().clip(CardShape).background(p.surface).border(1.dp, p.outline, CardShape).padding(16.dp).testTag("quote_${e.id}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (e.demo) {
                        Text(
                            stringResource(R.string.catalog_demo_badge),
                            color = FasoColors.Black,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(FasoColors.Gold).padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Text("« ${e.text} »", style = MaterialTheme.typography.titleSmall.copy(fontStyle = FontStyle.Italic), color = p.onBackground, modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { scope.launch { catalog.toggleFavorite(e.id, !fav) } },
                            modifier = Modifier.size(48.dp).testTag("quote_fav_${e.id}"),
                        ) {
                            Icon(
                                if (fav) FasoIcons.BookmarkFilled else FasoIcons.Bookmark,
                                contentDescription = stringResource(if (fav) R.string.catalog_remove_favorite else R.string.catalog_add_favorite),
                                tint = if (fav) p.danger else p.onSurfaceMuted,
                            )
                        }
                    }
                    Text("— ${e.creator}", style = MaterialTheme.typography.labelLarge, color = p.accent)
                    Text(stringResource(R.string.catalog_source, e.title, e.date), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
                    Text(stringResource(R.string.catalog_context, e.context), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
                    Text(stringResource(R.string.catalog_license, e.license), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
                    Spacer(Modifier.height(4.dp))
                    SecondaryButton(
                        stringResource(R.string.catalog_open_source),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, e.sourceUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        icon = FasoIcons.Globe,
                    )
                }
            }
            item { Spacer(Modifier.width(1.dp)) }
        }
    }
}
