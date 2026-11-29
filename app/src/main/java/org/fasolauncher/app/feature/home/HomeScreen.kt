package org.fasolauncher.app.feature.home

import android.animation.ValueAnimator
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.SpaceGrotesk
import org.fasolauncher.app.core.model.AppInfo
import org.fasolauncher.app.core.system.SystemFlows
import org.fasolauncher.app.feature.drawer.DrawerActions
import org.fasolauncher.app.feature.drawer.DrawerScreen

/** Vrai si les animations doivent être réduites (réglage de l'appli ou animations système coupées). */
fun shouldReduceMotion(setting: Boolean): Boolean = setting || !ValueAnimator.areAnimatorsEnabled()

@Composable
fun HomeScreen(vm: HomeViewModel) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val appsState by vm.apps.collectAsStateWithLifecycle()
    val dock by vm.dock.collectAsStateWithLifecycle()
    val drawerOpen by vm.drawerOpen.collectAsStateWithLifecycle()
    val reduceMotion = shouldReduceMotion(settings.reduceMotion)
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.messages.collect { snackbar.showSnackbar(resources.getString(it)) }
    }
    BackHandler(enabled = drawerOpen) { vm.closeDrawer() }

    val drawerActions = remember(vm) {
        object : DrawerActions {
            override fun launch(app: AppInfo, bounds: android.graphics.Rect?) {
                vm.launch(context, app.key, view, bounds)
            }
            override fun openInfo(app: AppInfo) = vm.openInfo(app.key)
            override fun uninstall(app: AppInfo) = vm.uninstall(context, app.key)
            override fun addToHome(app: AppInfo) = Unit
            override val canAddToHome: Boolean = false
        }
    }

    val swipeThreshold = with(LocalDensity.current) { 56.dp.toPx() }
    Box(
        Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true }
            .testTag("home")
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onVerticalDrag = { change, amount ->
                        total += amount
                        if (total < -swipeThreshold) {
                            change.consume()
                            total = 0f
                            vm.openDrawer()
                        }
                    },
                )
            },
    ) {
        // Voiles discrets pour la lisibilité de la barre d'état et du dock sur tout fond d'écran.
        Box(Modifier.fillMaxWidth().height(140.dp).background(Brush.verticalGradient(listOf(Color(0x66000000), Color.Transparent))))
        Box(
            Modifier.fillMaxWidth().height(220.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x80000000)))),
        )

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            ClockHeader(Modifier.padding(horizontal = 20.dp, vertical = 16.dp))
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.home_swipe_hint),
                style = MaterialTheme.typography.labelSmall.copy(shadow = Shadow(Color.Black, blurRadius = 6f)),
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp),
            )
            Dock(
                apps = dock,
                labelOf = vm::labelOf,
                iconSizeDp = settings.iconSizeDp,
                showAppsButton = settings.showDockAppsButton,
                onLaunch = { key, bounds -> vm.launch(context, key, view, bounds) },
                onOpenDrawer = vm::openDrawer,
                onLongPress = { key -> vm.openInfo(key) },
            )
        }

        AnimatedVisibility(
            visible = drawerOpen,
            enter = if (reduceMotion) EnterTransition.None else slideInVertically(tween(250)) { it / 3 } + fadeIn(tween(200)),
            exit = if (reduceMotion) ExitTransition.None else slideOutVertically(tween(200)) { it / 3 } + fadeOut(tween(150)),
        ) {
            DrawerScreen(
                state = appsState,
                columns = settings.drawerColumns,
                iconSizeDp = settings.iconSizeDp,
                actions = drawerActions,
                onClose = vm::closeDrawer,
                onRetry = vm::retryApps,
            )
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp))
    }
}

/** En-tête horloge/date en temps réel (mise à jour à la minute par diffusion système). */
@Composable
fun ClockHeader(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val ticks = remember(context) { SystemFlows.minuteTicks(context) }
    val now by ticks.collectAsStateWithLifecycle(initialValue = System.currentTimeMillis())
    val is24 = DateFormat.is24HourFormat(context)
    val zoned = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
    val time = zoned.format(DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", Locale.FRENCH))
    val date = zoned.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH)).replaceFirstChar { it.titlecase(Locale.FRENCH) }
    val shadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 10f)
    Column(modifier.semantics(mergeDescendants = true) { heading() }) {
        Text(
            time,
            style = MaterialTheme.typography.displayLarge.copy(fontFamily = SpaceGrotesk, shadow = shadow),
            color = Color.White,
        )
        Text(date, style = MaterialTheme.typography.titleSmall.copy(shadow = shadow), color = Color.White)
    }
}

/** Dock : raccourcis + bouton d'accès au tiroir au centre. */
@Composable
fun Dock(
    apps: List<org.fasolauncher.app.core.model.AppKey>,
    labelOf: (org.fasolauncher.app.core.model.AppKey) -> String,
    iconSizeDp: Int,
    showAppsButton: Boolean,
    onLaunch: (org.fasolauncher.app.core.model.AppKey, android.graphics.Rect?) -> Unit,
    onOpenDrawer: () -> Unit,
    onLongPress: (org.fasolauncher.app.core.model.AppKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalFasoPalette.current
    val dockLabel = stringResource(R.string.home_dock)
    val half = (apps.size + 1) / 2
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .semantics { contentDescription = dockLabel }
            .testTag("dock"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        apps.take(half).forEach { key ->
            AppTile(key, labelOf(key), { onLaunch(key, it) }, { onLongPress(key) }, Modifier.weight(1f), iconSize = iconSizeDp.dp, showLabel = false)
        }
        if (showAppsButton) {
            val desc = stringResource(R.string.home_open_drawer)
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(iconSizeDp.dp)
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
        apps.drop(half).forEach { key ->
            AppTile(key, labelOf(key), { onLaunch(key, it) }, { onLongPress(key) }, Modifier.weight(1f), iconSize = iconSizeDp.dp, showLabel = false)
        }
    }
}
