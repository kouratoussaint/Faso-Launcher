package org.fasolauncher.app.feature.home

import android.animation.ValueAnimator
import android.graphics.Rect as AndroidRect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.apps.AppsState
import org.fasolauncher.app.core.catalog.QuoteEntry
import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_APP
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_FOLDER
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_WIDGET_INTERNAL
import org.fasolauncher.app.core.data.HomeLayout
import org.fasolauncher.app.core.designsystem.ConfirmDialog
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoMotion
import org.fasolauncher.app.core.designsystem.glassPanel
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.LocalReduceMotion
import org.fasolauncher.app.core.designsystem.exposeTestTags
import org.fasolauncher.app.core.designsystem.shouldReduceMotion
import org.fasolauncher.app.core.gestures.GestureAction
import org.fasolauncher.app.core.gestures.GestureKind
import org.fasolauncher.app.core.layout.CellRect
import org.fasolauncher.app.core.layout.GridLogic
import org.fasolauncher.app.core.layout.Placed
import org.fasolauncher.app.core.model.AppInfo
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.core.sound.UiSound
import org.fasolauncher.app.core.widgets.WidgetProvider
import org.fasolauncher.app.feature.drawer.DrawerActions
import org.fasolauncher.app.feature.drawer.DrawerScreen
import org.fasolauncher.app.feature.weather.WeatherWidget
import org.fasolauncher.app.feature.widgets.AppWidgetCell
import org.fasolauncher.app.feature.widgets.BatteryWidget
import org.fasolauncher.app.feature.widgets.DateWidget
import org.fasolauncher.app.feature.widgets.InternalWidgetKind
import org.fasolauncher.app.feature.widgets.QuoteWidget
import org.fasolauncher.app.feature.widgets.ResizeWidgetDialog
import org.fasolauncher.app.feature.widgets.UnavailableWidget
import org.fasolauncher.app.feature.widgets.WidgetChoice
import org.fasolauncher.app.feature.widgets.WidgetPicker
import org.fasolauncher.app.feature.widgets.resizeRangesFor

/** Vrai si les animations doivent être réduites (réglage de l'appli ou animations système coupées). */
/** Écrans de réglages ouvrables depuis l'accueil. */
enum class SettingsTarget { DASHBOARD, HOME }

/** Informations sur les applications installées, dérivées de la liste du tiroir. */
private class AppIndex(state: AppsState) {
    val ready = state is AppsState.Ready
    private val byKey: Map<AppKey, AppInfo> = (state as? AppsState.Ready)?.apps?.associateBy { it.key }.orEmpty()
    fun label(item: HomeItemEntity): String = item.appKey?.let { byKey[it]?.label } ?: item.title.orEmpty()
    fun available(key: AppKey?): Boolean = !ready || (key != null && key in byKey)
    fun canUninstall(key: AppKey?): Boolean = key != null && byKey[key]?.isSystemApp == false
}

@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onOpenSettings: (SettingsTarget) -> Unit,
    onAddProviderWidget: (WidgetProvider, Long?) -> Unit = { _, _ -> },
    onOpenCatalog: () -> Unit = {},
    onOpenWeather: () -> Unit = {},
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val appsState by vm.apps.collectAsStateWithLifecycle()
    val layout by vm.layout.collectAsStateWithLifecycle()
    val drawerOpen by vm.drawerOpen.collectAsStateWithLifecycle()
    val reduceMotion = shouldReduceMotion(settings.reduceMotion)
    val snackbar = remember { SnackbarHostState() }
    val index = remember(appsState) { AppIndex(appsState) }
    val folderTitle = stringResource(R.string.folder_default_name)

    val drag = remember { DragState() }
    var menuFor by remember { mutableStateOf<Long?>(null) }
    var openFolderId by rememberSaveable { mutableStateOf<Long?>(null) }
    var renameTarget by remember { mutableStateOf<HomeItemEntity?>(null) }
    var confirmRemoveFolder by remember { mutableStateOf<HomeItemEntity?>(null) }
    var editSheet by rememberSaveable { mutableStateOf(false) }
    var pagesOverview by rememberSaveable { mutableStateOf(false) }
    var moveMode by remember { mutableStateOf<HomeItemEntity?>(null) }
    var resizeTarget by remember { mutableStateOf<HomeItemEntity?>(null) }
    val widgetPicker by vm.widgetPicker.collectAsStateWithLifecycle()
    val drawerSearch by vm.drawerSearch.collectAsStateWithLifecycle()
    val container = context.container
    val quotes by produceState<List<QuoteEntry>>(emptyList()) { value = container.catalog.load() }

    val pageCount = (layout.pages.size + if (drag.dragging) 1 else 0).coerceAtLeast(1)
    val pagerState = rememberPagerState { pageCount }
    val currentPageId = layout.pages.getOrNull(pagerState.currentPage)?.id

    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(resources.getString(it)) } }
    // Après un ajout, affiche la page où l'élément a été placé (elle peut venir d'être créée).
    val layoutForReveal by rememberUpdatedState(layout)
    val currentSettingsForHome by rememberUpdatedState(settings)
    LaunchedEffect(vm) {
        vm.revealPage.collect { pageId ->
            val index = withTimeoutOrNull(2_000) {
                snapshotFlow { layoutForReveal.pages.indexOfFirst { it.id == pageId } }.first { it >= 0 }
            } ?: return@collect
            snapshotFlow { pagerState.pageCount }.first { it > index }
            if (index != pagerState.currentPage) {
                if (reduceMotion) pagerState.scrollToPage(index) else pagerState.animateScrollToPage(index)
            }
        }
    }
    // Page principale (bouton Accueil) ; la première page si elle n'est pas définie ou a disparu.
    fun homePageIndex(): Int = layoutForReveal.pages.indexOfFirst { it.id == currentSettingsForHome.homePageId }.coerceAtLeast(0)
    // Au premier affichage, ouvrir l'accueil sur la page principale.
    var initialPageShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(layout.pages.size, settings.homePageId) {
        if (!initialPageShown && layout.pages.isNotEmpty()) {
            initialPageShown = true
            val home = homePageIndex()
            if (home > 0) pagerState.scrollToPage(home)
        }
    }
    LaunchedEffect(vm) {
        vm.homePressed.collect {
            openFolderId = null
            menuFor = null
            editSheet = false
            moveMode = null
            resizeTarget = null
            vm.closeWidgetPicker()
            pagesOverview = false
            val home = homePageIndex()
            if (pagerState.currentPage != home) {
                if (reduceMotion) pagerState.scrollToPage(home) else pagerState.animateScrollToPage(home)
            }
        }
    }
    BackHandler(enabled = drawerOpen) { vm.closeDrawer() }
    BackHandler(enabled = !drawerOpen && pagesOverview) { pagesOverview = false }
    BackHandler(enabled = !drawerOpen && (openFolderId != null || moveMode != null || widgetPicker)) {
        openFolderId = null
        moveMode = null
        vm.closeWidgetPicker()
    }

    // ---- Dépôt : appliqué à la fin du glisser.
    val currentLayout by rememberUpdatedState(layout)
    val currentSettings by rememberUpdatedState(settings)
    val currentIndex by rememberUpdatedState(index)
    val onDrop by rememberUpdatedState {
        val item = drag.armed
        if (item != null) {
            when (val target = drag.hover) {
                is DropTarget.Cell -> vm.moveToCell(item.id, target.pageId, target.x, target.y)
                is DropTarget.DockSlot -> vm.moveToDock(item.id, target.slot)
                is DropTarget.OnItem -> vm.dropOnItem(item.id, target.targetId, folderTitle)
                DropTarget.Remove -> if (item.type == TYPE_FOLDER) confirmRemoveFolder = item else vm.remove(item)
                DropTarget.Uninstall -> item.appKey?.let { vm.uninstall(context, it) }
                null -> Unit
            }
        }
    }

    // ---- Défilement de page en bord d'écran pendant le glisser.
    val edgePx = with(LocalDensity.current) { 28.dp.toPx() }
    var rootWidth by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(drag.dragging) {
        if (!drag.dragging) return@LaunchedEffect
        var side = 0
        var since = 0L
        while (isActive) {
            val x = drag.pointer.x
            val s = when {
                x < edgePx -> -1
                x > rootWidth - edgePx -> 1
                else -> 0
            }
            val now = System.currentTimeMillis()
            if (s != side) {
                side = s
                since = now
            } else if (s != 0 && now - since > 550) {
                val target = pagerState.currentPage + s
                if (target in 0 until pagerState.pageCount) {
                    if (reduceMotion) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target)
                }
                since = now + 400
            }
            delay(50)
        }
    }

    val drawerActions = remember(vm) {
        object : DrawerActions {
            override fun launch(app: AppInfo, bounds: AndroidRect?) = vm.launch(context, app.key, view, bounds)
            override fun openInfo(app: AppInfo) = vm.openInfo(app.key)
            override fun uninstall(app: AppInfo) = vm.uninstall(context, app.key)
            override fun addToHome(app: AppInfo) {
                vm.addToHome(app.key, app.label, currentLayout.pages.getOrNull(pagerState.currentPage)?.id)
                vm.closeDrawer()
            }
            override val canAddToHome: Boolean = true
        }
    }

    // Entrée de l'accueil : la page se pose avec un léger zoom quand on revient à l'écran d'accueil.
    val entrance = remember { Animatable(1f) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (!reduceMotion) {
            scope.launch {
                entrance.snapTo(ENTRANCE_START)
                entrance.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
            }
        }
    }

    val swipeThreshold = with(LocalDensity.current) { 56.dp.toPx() }
    fun performGesture(kind: GestureKind) {
        when (val action = currentSettings.gesture(kind)) {
            GestureAction.None -> Unit
            GestureAction.Drawer -> vm.openDrawer()
            GestureAction.Search -> vm.openDrawer(search = true)
            GestureAction.EditHome -> editSheet = true
            GestureAction.Settings -> onOpenSettings(SettingsTarget.DASHBOARD)
            is GestureAction.App -> vm.launch(context, action.key, null, null)
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true }
            .testTag("home")
            .onGloballyPositioned { rootWidth = it.size.width.toFloat() }
            // Suivi racine du glisser-déposer (passe initiale : prioritaire sur le défilement des pages).
            .pointerInput(Unit) {
                val slop = viewConfiguration.touchSlop
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (drag.armed == null) continue
                        val change = event.changes.firstOrNull { it.id == drag.pointerId } ?: continue
                        if (!change.pressed) {
                            change.consume()
                            if (drag.dragging) onDrop()
                            drag.reset()
                            continue
                        }
                        val pos = change.position
                        if (!drag.dragging && (pos - drag.start).getDistance() > slop) {
                            drag.beginDrag()
                            menuFor = null
                        }
                        if (drag.dragging) {
                            drag.pointer = pos
                            drag.hover = drag.computeTarget(
                                currentLayout,
                                currentLayout.pages.getOrNull(pagerState.currentPage)?.id,
                                currentSettings.gridColumns,
                                currentSettings.gridRows,
                                allowUninstall = drag.armed?.type == TYPE_APP && currentIndex.canUninstall(drag.armed?.appKey),
                            )
                        }
                        change.consume()
                    }
                }
            }
            .pointerInput(Unit) {
                // Gestes configurables sur une zone vide : glisser vers le haut / le bas.
                var total = 0f
                var done = false
                detectVerticalDragGestures(
                    onDragStart = {
                        total = 0f
                        done = false
                    },
                    onVerticalDrag = { change, amount ->
                        total += amount
                        if (!done && drag.armed == null && moveMode == null && kotlin.math.abs(total) > swipeThreshold) {
                            change.consume()
                            done = true
                            performGesture(if (total < 0) GestureKind.SWIPE_UP else GestureKind.SWIPE_DOWN)
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    if (drag.armed == null && moveMode == null) performGesture(GestureKind.DOUBLE_TAP)
                })
            },
    ) {
        // Voiles discrets pour la lisibilité de la barre d'état et du dock sur tout fond d'écran.
        Box(Modifier.fillMaxWidth().height(120.dp).background(Brush.verticalGradient(listOf(Color(0x55000000), Color.Transparent))))
        Box(
            Modifier.fillMaxWidth().height(200.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x73000000)))),
        )

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().graphicsLayer {
                scaleX = entrance.value
                scaleY = entrance.value
                alpha = 0.4f + 0.6f * ((entrance.value - ENTRANCE_START) / (1f - ENTRANCE_START)).coerceIn(0f, 1f)
            },
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !drag.dragging && moveMode == null,
                beyondViewportPageCount = 1,
                key = { i -> layout.pages.getOrNull(i)?.id ?: -1L },
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("home_pager"),
            ) { pageIndex ->
                val page = layout.pages.getOrNull(pageIndex)
                val items = page?.items.orEmpty()
                val placed = remember(items) { items.map { Placed(it.id, CellRect(it.cellX, it.cellY, it.spanX, it.spanY)) } }
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .onGloballyPositioned { if (pageIndex == pagerState.currentPage) drag.gridBounds = it.boundsInRoot() }
                        .testTag("home_page_$pageIndex")
                        // Appui long sur un emplacement vide : menu de l'accueil.
                        .pointerInput(page?.id, settings.gridColumns, settings.gridRows, placed) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val lp = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                                if (drag.armed != null || moveMode != null) return@awaitEachGesture
                                val cell = GridLogic.cellAt(
                                    lp.position.x, lp.position.y, size.width.toFloat(), size.height.toFloat(),
                                    settings.gridColumns, settings.gridRows,
                                ) ?: return@awaitEachGesture
                                if (GridLogic.itemAt(placed, cell.first, cell.second) == null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    editSheet = true
                                }
                            }
                        },
                ) {
                    // Retour visuel de la cible de dépôt.
                    val hover = drag.hover
                    if (drag.dragging && hover is DropTarget.Cell && hover.pageId == page?.id) {
                        val dragged = drag.armed
                        CellGrid(
                            settings.gridColumns,
                            settings.gridRows,
                            listOf(
                                HomeItemEntity(
                                    id = -1, container = 0, type = TYPE_APP, cellX = hover.x, cellY = hover.y,
                                    spanX = dragged?.spanX ?: 1, spanY = dragged?.spanY ?: 1,
                                ),
                            ),
                            Modifier.fillMaxSize(),
                        ) {
                            Box(
                                Modifier.fillMaxSize().padding(4.dp).clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .border(2.dp, FasoColors.Gold, RoundedCornerShape(18.dp)),
                            )
                        }
                    }
                    if (moveMode != null && moveMode?.type != null) {
                        MoveTargets(settings, placed, onPick = { x, y ->
                            moveMode?.let { vm.moveToCell(it.id, page?.id, x, y) }
                            moveMode = null
                        })
                    }
                    CellGrid(settings.gridColumns, settings.gridRows, items, Modifier.fillMaxSize()) { item ->
                        HomeItemCell(
                            item = item,
                            layout = layout,
                            settings = settings,
                            index = index,
                            drag = drag,
                            menuOpen = menuFor == item.id,
                            onMenu = { menuFor = it },
                            onTap = when (item.type) {
                                TYPE_APP -> {
                                    {
                                        item.appKey?.let { key ->
                                            if (index.available(key)) vm.launch(context, key, view, null) else menuFor = item.id
                                        }
                                    }
                                }
                                TYPE_FOLDER -> { { openFolderId = item.id } }
                                // Les widgets gèrent eux-mêmes leurs touchers.
                                else -> null
                            },
                            onOpenCatalog = onOpenCatalog,
                            onOpenWeather = onOpenWeather,
                            menu = {
                                ItemMenu(
                                    item = item,
                                    index = index,
                                    onDismiss = { menuFor = null },
                                    onRemove = { if (item.type == TYPE_FOLDER) confirmRemoveFolder = item else vm.remove(item) },
                                    onMove = { moveMode = item },
                                    onInfo = { item.appKey?.let(vm::openInfo) },
                                    onUninstall = { item.appKey?.let { vm.uninstall(context, it) } },
                                    onOpenFolder = { openFolderId = item.id },
                                    onRename = { renameTarget = item },
                                    onResize = { resizeTarget = item },
                                )
                            },
                        )
                    }
                }
            }
            PageIndicator(pageCount = layout.pages.size.coerceAtLeast(1), current = pagerState.currentPage)
            HomeDock(
                layout = layout,
                settings = settings,
                index = index,
                drag = drag,
                menuFor = menuFor,
                moveMode = moveMode,
                onMenu = { menuFor = it },
                onOpenDrawer = vm::openDrawer,
                onTap = { item ->
                    when (item.type) {
                        TYPE_APP -> item.appKey?.let { key ->
                            if (index.available(key)) vm.launch(context, key, view, null) else menuFor = item.id
                        }
                        TYPE_FOLDER -> openFolderId = item.id
                    }
                },
                onMoveHere = { slot ->
                    moveMode?.let { vm.moveToDock(it.id, slot) }
                    moveMode = null
                },
                menu = { item ->
                    ItemMenu(
                        item = item,
                        index = index,
                        onDismiss = { menuFor = null },
                        onRemove = { if (item.type == TYPE_FOLDER) confirmRemoveFolder = item else vm.remove(item) },
                        onMove = { moveMode = item },
                        onInfo = { item.appKey?.let(vm::openInfo) },
                        onUninstall = { item.appKey?.let { vm.uninstall(context, it) } },
                        onOpenFolder = { openFolderId = item.id },
                        onRename = { renameTarget = item },
                    )
                },
            )
        }

        // Zones de dépôt et fantôme pendant le glisser.
        if (drag.dragging) {
            DropZones(drag, allowUninstall = drag.armed?.type == TYPE_APP && index.canUninstall(drag.armed?.appKey))
            DragGhost(drag, settings, layout)
        }
        moveMode?.let { moving ->
            MoveBanner(
                label = if (moving.type == TYPE_FOLDER) moving.title.orEmpty() else index.label(moving),
                onCancel = { moveMode = null },
            )
        }

        // Dossier : apparition animée depuis le centre ; le dernier dossier reste affiché pendant
        // l'animation de fermeture.
        var shownFolderId by remember { mutableStateOf<Long?>(null) }
        if (openFolderId != null) shownFolderId = openFolderId
        LaunchedEffect(openFolderId != null) {
            if (openFolderId != null) container.sounds.play(UiSound.OPEN) else if (shownFolderId != null) container.sounds.play(UiSound.CLOSE)
        }
        AnimatedVisibility(
            visible = openFolderId != null,
            enter = FasoMotion.popupEnter(reduceMotion),
            exit = FasoMotion.popupExit(reduceMotion),
        ) {
          shownFolderId?.let { id ->
            val folder = layout.item(id)
            if (folder != null) {
                FolderPopup(
                    folder = folder,
                    children = layout.folders[id].orEmpty(),
                    index = index,
                    iconSizeDp = settings.iconSizeDp,
                    onDismiss = { openFolderId = null },
                    onRename = { renameTarget = folder },
                    onLaunch = { key, bounds -> vm.launch(context, key, view, bounds) },
                    onRemoveChild = { child -> vm.removeFromFolder(child.id, currentPageId) },
                    onInfo = vm::openInfo,
                    onUninstall = { vm.uninstall(context, it) },
                )
            } else {
                LaunchedEffect(id) { openFolderId = null }
            }
          }
        }

        AnimatedVisibility(
            visible = widgetPicker,
            enter = FasoMotion.popupEnter(reduceMotion),
            exit = FasoMotion.popupExit(reduceMotion),
        ) {
            val density = LocalDensity.current
            val cellW = with(density) { (drag.gridBounds.width / settings.gridColumns).toDp().value }.takeIf { it > 0f } ?: 90f
            val cellH = with(density) { (drag.gridBounds.height / settings.gridRows).toDp().value }.takeIf { it > 0f } ?: 110f
            WidgetPicker(
                cellWidthDp = cellW,
                cellHeightDp = cellH,
                columns = settings.gridColumns,
                rows = settings.gridRows,
                quoteAvailable = quotes.isNotEmpty(),
                onPick = { choice ->
                    vm.closeWidgetPicker()
                    when (choice) {
                        is WidgetChoice.Internal -> vm.addInternalWidget(choice.kind, choice.spanX, choice.spanY, currentPageId)
                        is WidgetChoice.Provider -> onAddProviderWidget(choice.provider, currentPageId)
                    }
                },
                onClose = vm::closeWidgetPicker,
            )
        }

        AnimatedVisibility(
            visible = pagesOverview,
            enter = FasoMotion.popupEnter(reduceMotion),
            exit = FasoMotion.popupExit(reduceMotion),
        ) {
            PagesOverview(
                pages = layout.pages,
                columns = settings.gridColumns,
                rows = settings.gridRows,
                homePageId = settings.homePageId,
                onOpen = { index ->
                    pagesOverview = false
                    scope.launch { if (reduceMotion) pagerState.scrollToPage(index) else pagerState.animateScrollToPage(index) }
                },
                onMove = vm::movePage,
                onSetHome = vm::setHomePage,
                onDelete = vm::deletePageWithItems,
                onClose = { pagesOverview = false },
            )
        }

        AnimatedVisibility(
            visible = drawerOpen,
            enter = if (reduceMotion) EnterTransition.None else slideInVertically(tween(250)) { it / 3 } + fadeIn(tween(200)),
            exit = if (reduceMotion) ExitTransition.None else slideOutVertically(tween(200)) { it / 3 } + fadeOut(tween(150)),
        ) {
            DrawerScreen(
                focusSearch = drawerSearch,
                state = appsState,
                columns = settings.drawerColumns,
                iconSizeDp = settings.iconSizeDp,
                actions = drawerActions,
                onClose = vm::closeDrawer,
                onRetry = vm::retryApps,
            )
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 104.dp))
    }

    if (editSheet) {
        HomeEditSheet(
            canDeletePage = currentPageId != null && layout.pages.size > 1 &&
                layout.pages.firstOrNull { it.id == currentPageId }?.items.isNullOrEmpty(),
            onDismiss = { editSheet = false },
            onHomeSettings = {
                editSheet = false
                onOpenSettings(SettingsTarget.HOME)
            },
            onPersonalize = {
                editSheet = false
                onOpenSettings(SettingsTarget.DASHBOARD)
            },
            onAddPage = {
                editSheet = false
                vm.addPage()
                scope.launch {
                    delay(150)
                    pagerState.animateScrollToPage(currentLayout.pages.size)
                }
            },
            onDeletePage = {
                editSheet = false
                currentPageId?.let(vm::deletePage)
            },
            onWidgets = {
                editSheet = false
                vm.openWidgetPicker()
            },
            onPages = {
                editSheet = false
                pagesOverview = true
            },
        )
    }
    resizeTarget?.let { item ->
        val info = item.widgetId?.let { container.widgets.infoFor(it) }
        val gridDensity = LocalDensity.current
        val cellW = with(gridDensity) { (drag.gridBounds.width / settings.gridColumns).toDp().value }.takeIf { it > 0f } ?: 90f
        val cellH = with(gridDensity) { (drag.gridBounds.height / settings.gridRows).toDp().value }.takeIf { it > 0f } ?: 110f
        val (rx, ry) = if (item.type == HomeItemEntity.TYPE_APPWIDGET) {
            resizeRangesFor(
                info,
                info?.let { container.widgets.minResizeSpans(it, cellW, cellH, settings.gridColumns, settings.gridRows) } ?: (1 to 1),
                item.spanX, item.spanY, settings.gridColumns, settings.gridRows,
            )
        } else {
            (1..settings.gridColumns) to (1..settings.gridRows)
        }
        ResizeWidgetDialog(
            spanX = item.spanX,
            spanY = item.spanY,
            rangeX = rx,
            rangeY = ry,
            onDismiss = { resizeTarget = null },
            onConfirm = { w, h ->
                vm.resizeWidget(item.id, w, h)
                resizeTarget = null
            },
        )
    }
    renameTarget?.let { folder ->
        RenameFolderDialog(
            initial = folder.title.orEmpty(),
            onDismiss = { renameTarget = null },
            onConfirm = {
                vm.renameFolder(folder.id, it)
                renameTarget = null
            },
        )
    }
    confirmRemoveFolder?.let { folder ->
        ConfirmDialog(
            title = stringResource(R.string.folder_remove_confirm_title, folder.title.orEmpty()),
            message = stringResource(R.string.folder_remove_confirm_body),
            confirmLabel = stringResource(R.string.home_menu_remove),
            destructive = true,
            onConfirm = {
                vm.remove(folder)
                confirmRemoveFolder = null
                openFolderId = null
            },
            onDismiss = { confirmRemoveFolder = null },
        )
    }
}

/** Gestes d'un élément : toucher, appui long (menu), puis glisser (suivi par la racine). */
@Composable
private fun Modifier.itemGestures(
    item: HomeItemEntity,
    drag: DragState,
    label: String,
    onTap: (() -> Unit)?,
    onMenu: (Long?) -> Unit,
): Modifier {
    val haptic = LocalHapticFeedback.current
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val optionsLabel = stringResource(R.string.home_item_options)
    val currentItem by rememberUpdatedState(item)
    return this
        .onGloballyPositioned { holder[0] = it }
        .semantics(mergeDescendants = onTap != null) {
            contentDescription = label
            if (onTap != null) onClick(label) { onTap(); true }
            onLongClick(optionsLabel) { onMenu(item.id); true }
        }
        .then(
            if (onTap != null) {
                Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onTap)
            } else {
                Modifier
            },
        )
        .pointerInput(item.id) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val lp = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                val coords = holder[0]?.takeIf { it.isAttached } ?: return@awaitEachGesture
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                drag.arm(currentItem, lp.id, coords.localToRoot(lp.position), coords.positionInRoot())
                onMenu(currentItem.id)
            }
        }
}

@Composable
private fun HomeItemCell(
    item: HomeItemEntity,
    layout: HomeLayout,
    settings: LauncherSettings,
    index: AppIndex,
    drag: DragState,
    menuOpen: Boolean,
    onMenu: (Long?) -> Unit,
    onTap: (() -> Unit)?,
    onOpenCatalog: () -> Unit,
    onOpenWeather: () -> Unit,
    menu: @Composable () -> Unit,
) {
    val isDragged = drag.dragging && drag.armed?.id == item.id
    val isTarget = drag.dragging && (drag.hover as? DropTarget.OnItem)?.targetId == item.id
    val label = when (item.type) {
        TYPE_APP -> index.label(item).let { if (index.available(item.appKey)) it else stringResource(R.string.home_unavailable_label, it) }
        TYPE_FOLDER -> stringResource(R.string.folder_content_description, item.title.orEmpty(), layout.folders[item.id].orEmpty().size)
        TYPE_WIDGET_INTERNAL -> stringResource(
            when (item.widgetKind) {
                InternalWidgetKind.DATE -> R.string.widget_date
                InternalWidgetKind.BATTERY -> R.string.widget_battery
                InternalWidgetKind.QUOTE -> R.string.widget_quote
                InternalWidgetKind.WEATHER -> R.string.widget_weather
                else -> R.string.widget_clock
            },
        )
        else -> stringResource(R.string.widgets_title)
    }
    Box(
        Modifier
            .fillMaxSize()
            .alpha(if (isDragged) 0.25f else 1f)
            .itemGestures(item, drag, label, onTap, onMenu)
            .testTag("item_${item.id}"),
        contentAlignment = Alignment.Center,
    ) {
        when (item.type) {
            TYPE_WIDGET_INTERNAL -> when (item.widgetKind) {
                InternalWidgetKind.DATE -> DateWidget()
                InternalWidgetKind.BATTERY -> BatteryWidget()
                InternalWidgetKind.QUOTE -> QuoteWidget(onOpenCatalog)
                InternalWidgetKind.WEATHER -> WeatherWidget(onOpenWeather)
                else -> ClockWidget()
            }
            HomeItemEntity.TYPE_APPWIDGET -> item.widgetId?.let { id -> AppWidgetCell(id, onLongPress = { onMenu(item.id) }) } ?: UnavailableWidget()
            else -> CellIconBox(settings.iconSizeDp.dp, settings.showLabels) { size ->
                IconAndLabel(
                    label = if (item.type == TYPE_FOLDER) item.title.orEmpty() else index.label(item),
                    showLabel = settings.showLabels,
                    highlighted = isTarget,
                    dimmed = item.type == TYPE_APP && !index.available(item.appKey),
                ) {
                    if (item.type == TYPE_FOLDER) FolderIcon(layout.folders[item.id].orEmpty(), size)
                    else item.appKey?.let { ThemedAppIcon(it, size) }
                }
            }
        }
        if (menuOpen) menu()
    }
}

@Composable
private fun IconAndLabel(
    label: String,
    showLabel: Boolean,
    highlighted: Boolean,
    dimmed: Boolean,
    icon: @Composable () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.alpha(if (dimmed) 0.45f else 1f)) {
        Box(
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .then(if (highlighted) Modifier.border(3.dp, FasoColors.Gold, RoundedCornerShape(18.dp)).padding(3.dp) else Modifier),
        ) { icon() }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(shadow = Shadow(Color.Black.copy(alpha = 0.8f), blurRadius = 6f)),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}

@Composable
private fun ItemMenu(
    item: HomeItemEntity,
    index: AppIndex,
    onDismiss: () -> Unit,
    onRemove: () -> Unit,
    onMove: () -> Unit,
    onInfo: () -> Unit,
    onUninstall: () -> Unit,
    onOpenFolder: () -> Unit,
    onRename: () -> Unit,
    onResize: () -> Unit = {},
) {
    val p = LocalFasoPalette.current
    DropdownMenu(expanded = true, onDismissRequest = onDismiss, containerColor = p.surface, modifier = Modifier.exposeTestTags()) {
        @Composable
        fun entry(text: String, icon: ImageVector, tag: String, color: Color = p.onBackground, action: () -> Unit) {
            DropdownMenuItem(
                text = { Text(text, color = color) },
                leadingIcon = { Icon(icon, null, tint = if (color == p.onBackground) p.accent else color) },
                onClick = {
                    onDismiss()
                    action()
                },
                modifier = Modifier.testTag(tag),
            )
        }
        if (item.type == TYPE_FOLDER) {
            entry(stringResource(R.string.home_menu_open_folder), FasoIcons.Folder, "menu_open", action = onOpenFolder)
            entry(stringResource(R.string.action_rename), FasoIcons.Edit, "menu_rename", action = onRename)
        }
        entry(stringResource(R.string.home_menu_move), FasoIcons.Gesture, "menu_move", action = onMove)
        if (item.type == TYPE_WIDGET_INTERNAL || item.type == HomeItemEntity.TYPE_APPWIDGET) {
            entry(stringResource(R.string.widget_resize), FasoIcons.Resize, "menu_resize", action = onResize)
        }
        entry(
            stringResource(if (item.type == TYPE_FOLDER) R.string.home_menu_remove_folder else R.string.home_menu_remove),
            FasoIcons.Close,
            "menu_remove",
            action = onRemove,
        )
        if (item.type == TYPE_APP) {
            entry(stringResource(R.string.app_menu_info), FasoIcons.Info, "menu_info", action = onInfo)
            if (index.canUninstall(item.appKey)) {
                entry(stringResource(R.string.app_menu_uninstall), FasoIcons.Trash, "menu_uninstall", color = p.danger, action = onUninstall)
            }
        }
    }
}

@Composable
private fun HomeDock(
    layout: HomeLayout,
    settings: LauncherSettings,
    index: AppIndex,
    drag: DragState,
    menuFor: Long?,
    moveMode: HomeItemEntity?,
    onMenu: (Long?) -> Unit,
    onOpenDrawer: () -> Unit,
    onTap: (HomeItemEntity) -> Unit,
    onMoveHere: (Int) -> Unit,
    menu: @Composable (HomeItemEntity) -> Unit,
) {
    val p = LocalFasoPalette.current
    val dockLabel = stringResource(R.string.home_dock)
    val slots = settings.dockSlots
    val half = (slots + 1) / 2
    val showEmpty = drag.dragging || (moveMode != null && moveMode.type != TYPE_WIDGET_INTERNAL)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            // Dock vitré (maquette 04) : translucide, liseré clair et ombre douce.
            .glassPanel(RoundedCornerShape(30.dp), tint = Color(0xFF041F17), alpha = 0.55f, gold = false, elevation = 8.dp)
            .onGloballyPositioned { drag.dockBounds = it.boundsInRoot() }
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .semantics { contentDescription = dockLabel }
            .testTag("dock"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        @Composable
        fun slot(i: Int) {
            val item = layout.dock.firstOrNull { it.cellX == i }
            val hovered = (drag.hover as? DropTarget.DockSlot)?.slot == i
            val emptyDesc = stringResource(R.string.dock_empty_slot, i + 1)
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .onGloballyPositioned { drag.dockSlots[i] = it.boundsInRoot() }
                    .testTag("dock_slot_$i"),
                contentAlignment = Alignment.Center,
            ) {
                if (item != null) {
                    val label = if (item.type == TYPE_FOLDER) item.title.orEmpty() else index.label(item)
                    val isTarget = drag.dragging && (drag.hover as? DropTarget.OnItem)?.targetId == item.id
                    Box(
                        Modifier
                            .alpha(if (drag.dragging && drag.armed?.id == item.id) 0.25f else 1f)
                            .itemGestures(item, drag, label, { onTap(item) }, onMenu)
                            .testTag("item_${item.id}"),
                    ) {
                        IconAndLabel(label, showLabel = false, highlighted = isTarget, dimmed = item.type == TYPE_APP && !index.available(item.appKey)) {
                            val size = settings.iconSizeDp.dp
                            if (item.type == TYPE_FOLDER) FolderIcon(layout.folders[item.id].orEmpty(), size)
                            else item.appKey?.let { ThemedAppIcon(it, size) }
                        }
                        if (menuFor == item.id) menu(item)
                    }
                } else if (showEmpty) {
                    Box(
                        Modifier
                            .size(settings.iconSizeDp.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, if (hovered) FasoColors.Gold else Color.White.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .then(if (moveMode != null) Modifier.clickable(onClickLabel = emptyDesc) { onMoveHere(i) } else Modifier)
                            .semantics { contentDescription = emptyDesc },
                    )
                }
            }
        }
        for (i in 0 until half) slot(i)
        if (settings.showDockAppsButton) {
            val desc = stringResource(R.string.home_open_drawer)
            Box(Modifier.weight(1f).heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(settings.iconSizeDp.dp)
                        .clip(CircleShape)
                        .background(p.accent)
                        .clickable(role = Role.Button, onClickLabel = desc, onClick = onOpenDrawer)
                        .semantics { contentDescription = desc }
                        .testTag("dock_apps_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(FasoIcons.Apps, contentDescription = null, tint = p.onAccent, modifier = Modifier.size(26.dp))
                }
            }
        }
        for (i in half until slots) slot(i)
    }
}

@Composable
private fun PageIndicator(pageCount: Int, current: Int) {
    val desc = stringResource(R.string.home_page_indicator, current + 1, pageCount)
    val reduce = LocalReduceMotion.current
    Row(
        Modifier.fillMaxWidth().height(20.dp).semantics { contentDescription = desc },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (pageCount > 1) {
            repeat(pageCount) { i ->
                // Point actif allongé en pilule dorée, transition douce entre les pages.
                val active = i == current
                val width by animateDpAsState(if (active) 18.dp else 7.dp, if (reduce) snap() else spring(dampingRatio = 0.7f), label = "dotWidth")
                val color by animateColorAsState(
                    if (active) FasoColors.Gold else Color.White.copy(alpha = 0.55f),
                    if (reduce) snap() else tween(FasoMotion.MEDIUM),
                    label = "dotColor",
                )
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = width, height = 7.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun DropZones(drag: DragState, allowUninstall: Boolean) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        @Composable
        fun zone(label: String, icon: ImageVector, hovered: Boolean, color: Color, onBounds: (Rect) -> Unit) {
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (hovered) color else Color.Black.copy(alpha = 0.55f))
                    .border(1.5.dp, color, RoundedCornerShape(16.dp))
                    .onGloballyPositioned { onBounds(it.boundsInRoot()) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
        zone(stringResource(R.string.drop_remove), FasoIcons.Close, drag.hover == DropTarget.Remove, FasoColors.Gold.copy(alpha = 0.9f)) { drag.removeZone = it }
        if (allowUninstall) {
            zone(stringResource(R.string.drop_uninstall), FasoIcons.Trash, drag.hover == DropTarget.Uninstall, FasoColors.Red) { drag.uninstallZone = it }
        } else {
            LaunchedEffect(Unit) { drag.uninstallZone = Rect.Zero }
        }
    }
}

@Composable
private fun DragGhost(drag: DragState, settings: LauncherSettings, layout: HomeLayout) {
    val item = drag.armed ?: return
    val density = LocalDensity.current
    val pos = drag.pointer - drag.grabOffset
    val cw = with(density) { (drag.gridBounds.width / settings.gridColumns).toDp() }
    val ch = with(density) { (drag.gridBounds.height / settings.gridRows).toDp() }
    Box(Modifier.offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }.alpha(0.9f)) {
        when (item.type) {
            TYPE_APP -> item.appKey?.let { ThemedAppIcon(it, settings.iconSizeDp.dp) }
            TYPE_FOLDER -> FolderIcon(layout.folders[item.id].orEmpty(), settings.iconSizeDp.dp)
            else -> Box(
                Modifier
                    .size(cw * item.spanX, ch * item.spanY)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.2f))
                    .border(2.dp, FasoColors.Gold, RoundedCornerShape(20.dp)),
            )
        }
    }
}

/** Mode « Déplacer » accessible (sans glisser) : les cellules libres deviennent des boutons. */
@Composable
private fun MoveTargets(settings: LauncherSettings, placed: List<Placed>, onPick: (Int, Int) -> Unit) {
    val free = remember(placed, settings.gridColumns, settings.gridRows) {
        buildList {
            for (y in 0 until settings.gridRows) {
                for (x in 0 until settings.gridColumns) {
                    if (GridLogic.itemAt(placed, x, y) == null) {
                        add(HomeItemEntity(id = -(y * 100L + x) - 2, container = 0, type = TYPE_APP, cellX = x, cellY = y))
                    }
                }
            }
        }
    }
    CellGrid(settings.gridColumns, settings.gridRows, free, Modifier.fillMaxSize()) { cell ->
        val desc = stringResource(R.string.move_mode_cell, cell.cellY + 1, cell.cellX + 1)
        Box(
            Modifier
                .fillMaxSize()
                .padding(6.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .clickable(onClickLabel = desc) { onPick(cell.cellX, cell.cellY) }
                .semantics { contentDescription = desc }
                .testTag("move_target_${cell.cellX}_${cell.cellY}"),
        )
    }
}

@Composable
private fun MoveBanner(label: String, onCancel: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.75f))
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("move_banner"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.move_mode_hint, label), color = Color.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.action_cancel), color = FasoColors.Gold)
        }
    }
}

@Composable
private fun FolderPopup(
    folder: HomeItemEntity,
    children: List<HomeItemEntity>,
    index: AppIndex,
    iconSizeDp: Int,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onLaunch: (AppKey, AndroidRect?) -> Unit,
    onRemoveChild: (HomeItemEntity) -> Unit,
    onInfo: (AppKey) -> Unit,
    onUninstall: (AppKey) -> Unit,
) {
    val p = LocalFasoPalette.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .testTag("folder_popup"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(p.surface)
                .border(1.dp, p.outline, RoundedCornerShape(28.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    folder.title.orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    color = p.onBackground,
                    modifier = Modifier.weight(1f).padding(8.dp).testTag("folder_title"),
                )
                IconButton(onClick = onRename, modifier = Modifier.size(48.dp).testTag("folder_rename")) {
                    Icon(FasoIcons.Edit, contentDescription = stringResource(R.string.action_rename), tint = p.accent)
                }
            }
            LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.heightIn(max = 420.dp)) {
                items(children, key = { it.id }) { child ->
                    val key = child.appKey
                    if (key != null) {
                        var menu by remember { mutableStateOf(false) }
                        Box {
                            AppTile(
                                key = key,
                                label = index.label(child),
                                onClick = { bounds -> onLaunch(key, bounds) },
                                onLongClick = { menu = true },
                                iconSize = iconSizeDp.dp,
                                labelColor = p.onBackground,
                                labelShadow = false,
                            )
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = p.surface, modifier = Modifier.exposeTestTags()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.folder_remove_child), color = p.onBackground) },
                                    leadingIcon = { Icon(FasoIcons.Upload, null, tint = p.accent) },
                                    onClick = {
                                        menu = false
                                        onRemoveChild(child)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.app_menu_info), color = p.onBackground) },
                                    leadingIcon = { Icon(FasoIcons.Info, null, tint = p.accent) },
                                    onClick = {
                                        menu = false
                                        onInfo(key)
                                    },
                                )
                                if (index.canUninstall(key)) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.app_menu_uninstall), color = p.danger) },
                                        leadingIcon = { Icon(FasoIcons.Trash, null, tint = p.danger) },
                                        onClick = {
                                            menu = false
                                            onUninstall(key)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeEditSheet(
    canDeletePage: Boolean,
    onDismiss: () -> Unit,
    onHomeSettings: () -> Unit,
    onPersonalize: () -> Unit,
    onAddPage: () -> Unit,
    onDeletePage: () -> Unit,
    onPages: () -> Unit = {},
    onWidgets: () -> Unit,
) {
    val p = LocalFasoPalette.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = p.surface, modifier = Modifier.exposeTestTags()) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp).testTag("edit_sheet")) {
            @Composable
            fun row(text: String, icon: ImageVector, tag: String, onClick: () -> Unit) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick).padding(horizontal = 24.dp).testTag(tag),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, null, tint = p.accent)
                    Spacer(Modifier.width(16.dp))
                    Text(text, style = MaterialTheme.typography.titleSmall, color = p.onBackground)
                }
            }
            row(stringResource(R.string.dashboard_title), FasoIcons.Palette, "edit_personalize", onPersonalize)
            row(stringResource(R.string.edit_widgets), FasoIcons.Widgets, "edit_widgets", onWidgets)
            row(stringResource(R.string.edit_home_settings), FasoIcons.Settings, "edit_home_settings", onHomeSettings)
            row(stringResource(R.string.edit_add_page), FasoIcons.Plus, "edit_add_page", onAddPage)
            row(stringResource(R.string.edit_pages), FasoIcons.Layers, "edit_pages", onPages)
            if (canDeletePage) row(stringResource(R.string.edit_delete_page), FasoIcons.Trash, "edit_delete_page", onDeletePage)
        }
    }
}

@Composable
private fun RenameFolderDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val p = LocalFasoPalette.current
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.exposeTestTags(),
        containerColor = p.surface,
        title = { Text(stringResource(R.string.folder_rename_title), color = p.onBackground) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 40) text = it },
                singleLine = true,
                label = { Text(stringResource(R.string.folder_name_label)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.testTag("folder_name_field"),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank(), modifier = Modifier.testTag("folder_name_save")) {
                Text(stringResource(R.string.action_save), color = p.accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = p.onBackground) } },
    )
}

private const val ENTRANCE_START = 0.94f
