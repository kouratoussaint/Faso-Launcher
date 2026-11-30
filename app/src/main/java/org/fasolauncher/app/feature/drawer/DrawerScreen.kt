package org.fasolauncher.app.feature.drawer

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.fasolauncher.app.R
import org.fasolauncher.app.core.apps.AppsState
import org.fasolauncher.app.core.designsystem.EmptyState
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.SearchField
import org.fasolauncher.app.core.designsystem.exposeTestTags
import org.fasolauncher.app.core.model.AppInfo
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.search.AppSearch
import org.fasolauncher.app.feature.home.AppTile

/** Actions disponibles sur une application depuis le tiroir. */
interface DrawerActions {
    fun launch(app: AppInfo, bounds: Rect?)
    fun openInfo(app: AppInfo)
    fun uninstall(app: AppInfo)
    fun addToHome(app: AppInfo)
    val canAddToHome: Boolean
}

/** Tiroir d'applications : recherche locale, grille A–Z, index alphabétique, états vide/erreur. */
@Composable
fun DrawerScreen(
    state: AppsState,
    columns: Int,
    iconSizeDp: Int,
    actions: DrawerActions,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    renderIcon: (@Composable (AppKey) -> Unit)? = null,
    focusSearch: Boolean = false,
) {
    val p = LocalFasoPalette.current
    // Geste « Recherche » : le tiroir s'ouvre avec le champ de recherche prêt (clavier affiché).
    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(focusSearch) {
        if (focusSearch) runCatching { searchFocus.requestFocus() }
    }
    var query by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val closeThreshold = with(density) { 96.dp.toPx() }

    // Balayage vers le bas en haut de liste : fermeture du tiroir.
    val closeOnOverscroll = remember(onClose) {
        object : NestedScrollConnection {
            var accumulated = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    accumulated += available.y
                    if (accumulated > closeThreshold) {
                        accumulated = 0f
                        onClose()
                    }
                } else if (consumed.y != 0f) {
                    accumulated = 0f
                }
                return Offset.Zero
            }
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(p.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("drawer"),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(FasoIcons.Grid, contentDescription = null, tint = p.accent)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.drawer_title), style = MaterialTheme.typography.titleLarge, color = p.onBackground)
                if (state is AppsState.Ready) {
                    Text(
                        pluralStringResource(R.plurals.drawer_count, state.apps.size, state.apps.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.onSurfaceMuted,
                    )
                }
            }
        }
        SearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.drawer_search_hint),
            modifier = Modifier.padding(horizontal = 16.dp).testTag("drawer_search"),
            focusRequester = searchFocus,
            onSubmit = {
                val apps = (state as? AppsState.Ready)?.apps.orEmpty()
                AppSearch.search(apps, query).firstOrNull()?.let { actions.launch(it, null) }
                focus.clearFocus()
            },
        )
        Spacer(Modifier.height(8.dp))

        when (state) {
            AppsState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = p.accent)
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.drawer_loading), color = p.onSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                }
            }
            is AppsState.Error -> EmptyState(
                title = stringResource(R.string.drawer_error_title),
                message = stringResource(R.string.drawer_error_body),
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRetry,
            )
            is AppsState.Ready -> {
                val all = state.apps
                val results = remember(all, query) { AppSearch.search(all, query) }
                when {
                    all.isEmpty() -> EmptyState(stringResource(R.string.drawer_empty_title), stringResource(R.string.drawer_empty_body), icon = FasoIcons.Grid)
                    results.isEmpty() -> EmptyState(
                        title = stringResource(R.string.search_no_result_title),
                        message = stringResource(R.string.search_no_result_body, query.trim()),
                        icon = FasoIcons.Search,
                        modifier = Modifier.testTag("search_empty"),
                    )
                    else -> Row(Modifier.fillMaxSize()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            state = gridState,
                            contentPadding = PaddingValues(start = 12.dp, end = 4.dp, bottom = 24.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight().nestedScroll(closeOnOverscroll).testTag("drawer_grid"),
                        ) {
                            items(results, key = { it.key.flatten() }) { app ->
                                DrawerAppItem(app, iconSizeDp, actions, renderIcon)
                            }
                        }
                        if (query.isBlank()) {
                            AlphabetIndex(
                                apps = results,
                                onLetter = { index -> scope.launch { gridState.scrollToItem(index) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerAppItem(app: AppInfo, iconSizeDp: Int, actions: DrawerActions, renderIcon: (@Composable (AppKey) -> Unit)?) {
    val p = LocalFasoPalette.current
    var menu by remember { mutableStateOf(false) }
    val label = if (app.isOtherProfile) stringResource(R.string.app_work_profile, app.label) else app.label
    Box {
        AppTile(
            key = app.key,
            label = app.label,
            onClick = { bounds -> actions.launch(app, bounds) },
            onLongClick = { menu = true },
            iconSize = iconSizeDp.dp,
            labelColor = p.onBackground,
            labelShadow = false,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            iconContent = renderIcon?.let { r -> { r(app.key) } },
        )
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = p.surface, modifier = Modifier.exposeTestTags()) {
            if (actions.canAddToHome) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.app_menu_add_home), color = p.onBackground) },
                    leadingIcon = { Icon(FasoIcons.Home, null, tint = p.accent) },
                    onClick = { menu = false; actions.addToHome(app) },
                    modifier = Modifier.testTag("menu_add_home"),
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_menu_info), color = p.onBackground) },
                leadingIcon = { Icon(FasoIcons.Info, null, tint = p.accent) },
                onClick = { menu = false; actions.openInfo(app) },
            )
            if (!app.isSystemApp) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.app_menu_uninstall), color = p.danger) },
                    leadingIcon = { Icon(FasoIcons.Trash, null, tint = p.danger) },
                    onClick = { menu = false; actions.uninstall(app) },
                )
            }
        }
    }
}

/**
 * Index alphabétique : une seule bande tactile (toucher ou glisser pour aller à une lettre).
 * Masquée à TalkBack : la recherche et la grille défilante sont les parcours accessibles, et des
 * lettres de 20 dp ne respecteraient pas la taille minimale des cibles (48 dp).
 */
@Composable
private fun AlphabetIndex(apps: List<AppInfo>, onLetter: (Int) -> Unit) {
    val p = LocalFasoPalette.current
    val firstIndex = remember(apps) {
        val map = LinkedHashMap<Char, Int>()
        apps.forEachIndexed { i, app ->
            val c = app.searchKey.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'
            if (c !in map) map[c] = i
        }
        map
    }
    if (firstIndex.size < 2) return
    val entries = remember(firstIndex) { firstIndex.entries.toList() }
    val currentOnLetter by androidx.compose.runtime.rememberUpdatedState(onLetter)
    Column(
        Modifier
            .fillMaxHeight()
            .width(28.dp)
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(p.surface.copy(alpha = 0.6f))
            .clearAndSetSemantics { }
            .pointerInput(entries) {
                fun pick(y: Float) {
                    val i = ((y / size.height) * entries.size).toInt().coerceIn(0, entries.size - 1)
                    currentOnLetter(entries[i].value)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pick(down.position.y)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        pick(change.position.y)
                        change.consume()
                    }
                }
            }
            .testTag("drawer_index"),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        entries.forEach { (letter, _) ->
            Text(letter.toString(), fontSize = 12.sp, color = p.accent, textAlign = TextAlign.Center)
        }
    }
}
