package org.fasolauncher.app.core.widgets

import android.annotation.SuppressLint
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.UserHandle
import android.os.UserManager
import android.util.SizeF
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Fournisseur de widget proposé dans le sélecteur. */
data class WidgetProvider(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
    val spanX: Int,
    val spanY: Int,
)

/** Calculs de taille (purs, testés) : dimensions minimales en dp → cellules de la grille. */
object WidgetSizing {
    /** Nombre de cellules nécessaires pour [minDp] avec des cellules de [cellDp] (au moins 1, au plus [max]). */
    fun cells(minDp: Float, cellDp: Float, max: Int): Int {
        if (cellDp <= 0f) return 1
        // Tolérance de 5 % pour les fournisseurs qui déclarent exactement n cellules + marge.
        return ceil((minDp / cellDp) - 0.05f).toInt().coerceIn(1, max)
    }

    /** Bornes de redimensionnement en cellules selon le mode autorisé par le fournisseur. */
    fun resizeRange(current: Int, minCells: Int, max: Int, allowed: Boolean): IntRange =
        if (allowed) minCells.coerceIn(1, max)..max else current..current
}

/**
 * Hôte des widgets Android (AppWidgetHost). Liaison via `bindAppWidgetIdIfAllowed`, sinon demande
 * système `ACTION_APPWIDGET_BIND` ; configuration par l'activité du fournisseur ; suppression avec
 * `deleteAppWidgetId` (aucun identifiant orphelin). Aucun widget n'est simulé.
 */
class WidgetHostManager(context: Context) {
    private val appContext = context.applicationContext
    val manager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    private val userManager = appContext.getSystemService(UserManager::class.java)
    val host: FasoWidgetHost = FasoWidgetHost(appContext, HOST_ID)

    fun startListening() = runCatching { host.startListening() }
    fun stopListening() = runCatching { host.stopListening() }

    fun allocateId(): Int = host.allocateAppWidgetId()

    fun deleteId(id: Int) {
        runCatching { host.deleteAppWidgetId(id) }
    }

    /** Liaison silencieuse si l'utilisateur l'a déjà autorisée ; sinon la demande système est nécessaire. */
    fun bindIfAllowed(id: Int, info: AppWidgetProviderInfo): Boolean =
        runCatching { manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null) }.getOrDefault(false)

    fun infoFor(id: Int): AppWidgetProviderInfo? = runCatching { manager.getAppWidgetInfo(id) }.getOrNull()

    /** Vrai si le fournisseur demande une configuration obligatoire avant affichage. */
    fun needsConfiguration(info: AppWidgetProviderInfo): Boolean {
        if (info.configure == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val optional = info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0
            if (optional) return false
        }
        return true
    }

    /** Fournisseurs « écran d'accueil » des profils accessibles, triés par application puis nom. */
    fun providers(cellWidthDp: Float, cellHeightDp: Float, columns: Int, rows: Int): List<WidgetProvider> {
        val pm = appContext.packageManager
        val density = appContext.resources.displayMetrics.density
        val result = ArrayList<WidgetProvider>()
        val profiles: List<UserHandle> = runCatching { userManager.userProfiles }.getOrDefault(emptyList())
        for (user in profiles) {
            if (user != android.os.Process.myUserHandle() && (userManager.isQuietModeEnabled(user) || !userManager.isUserUnlocked(user))) continue
            val infos = runCatching { manager.getInstalledProvidersForProfile(user) }.getOrDefault(emptyList())
            for (info in infos) {
                if (info.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN == 0) continue
                val label = runCatching { info.loadLabel(pm) }.getOrNull()?.toString().orEmpty()
                val appLabel = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString() }
                    .getOrDefault(info.provider.packageName)
                val (sx, sy) = spans(info, density, cellWidthDp, cellHeightDp, columns, rows)
                result += WidgetProvider(info, label.ifBlank { appLabel }, appLabel, sx, sy)
            }
        }
        return result.sortedWith(compareBy({ it.appLabel.lowercase() }, { it.label.lowercase() }))
    }

    /** Taille en cellules : cellules cibles (Android 12+) sinon dimensions minimales. */
    fun spans(info: AppWidgetProviderInfo, density: Float, cellW: Float, cellH: Float, columns: Int, rows: Int): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0 && info.targetCellHeight > 0) {
            return info.targetCellWidth.coerceIn(1, columns) to info.targetCellHeight.coerceIn(1, rows)
        }
        return WidgetSizing.cells(info.minWidth / density, cellW, columns) to WidgetSizing.cells(info.minHeight / density, cellH, rows)
    }

    fun minResizeSpans(info: AppWidgetProviderInfo, cellW: Float, cellH: Float, columns: Int, rows: Int): Pair<Int, Int> {
        val density = appContext.resources.displayMetrics.density
        val minW = if (info.minResizeWidth > 0) info.minResizeWidth else info.minWidth
        val minH = if (info.minResizeHeight > 0) info.minResizeHeight else info.minHeight
        return WidgetSizing.cells(minW / density, cellW, columns) to WidgetSizing.cells(minH / density, cellH, rows)
    }

    /** Informe le fournisseur de la taille réellement allouée (dp). */
    fun updateSize(view: AppWidgetHostView, widthDp: Float, heightDp: Float) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.updateAppWidgetSize(Bundle(), listOf(SizeF(widthDp, heightDp)))
            } else {
                @Suppress("DEPRECATION")
                view.updateAppWidgetSize(null, widthDp.roundToInt(), heightDp.roundToInt(), widthDp.roundToInt(), heightDp.roundToInt())
            }
        }
    }

    /**
     * Supprime les identifiants alloués par cet hôte qui ne sont plus référencés par l'accueil
     * (ex. arrêt du processus pendant une configuration). Retourne le nombre supprimé.
     */
    fun deleteOrphans(referenced: Set<Int>): Int {
        val ids = runCatching { host.appWidgetIds }.getOrNull() ?: return 0
        var n = 0
        for (id in ids) if (id !in referenced) {
            deleteId(id)
            n++
        }
        return n
    }

    fun providerLabel(provider: ComponentName): String = runCatching {
        val pm = appContext.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(provider.packageName, PackageManager.GET_META_DATA)).toString()
    }.getOrDefault(provider.packageName)

    companion object {
        /** Identifiant d'hôte propre à Faso Launcher. */
        const val HOST_ID = 0x0FA5
    }
}

/** Hôte qui crée des vues capables de signaler un appui long (menu du widget). */
class FasoWidgetHost(context: Context, hostId: Int) : AppWidgetHost(context, hostId) {
    override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
        FasoWidgetHostView(context)
}

/**
 * Vue de widget : détecte l'appui long sans gêner les interactions du widget (boutons, listes) ;
 * l'appui long est alors intercepté pour ouvrir le menu de l'accueil. Il passe par
 * [performLongClick] : TalkBack et Switch Access peuvent donc ouvrir le même menu
 * (action d'accessibilité « appui long »).
 */
class FasoWidgetHostView(context: Context) : AppWidgetHostView(context) {
    var onLongPress: (() -> Unit)? = null

    init {
        isLongClickable = true
    }
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var longPressed = false
    private val trigger = Runnable {
        longPressed = true
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        performLongClick()
    }

    override fun performLongClick(): Boolean {
        val action = onLongPress ?: return super.performLongClick()
        action()
        return true
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                longPressed = false
                downX = ev.x
                downY = ev.y
                postDelayed(trigger, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> if (abs(ev.x - downX) > slop || abs(ev.y - downY) > slop) removeCallbacks(trigger)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(trigger)
        }
        return longPressed
    }

    override fun performClick(): Boolean = super.performClick()

    // Aucun clic n'est détecté ici : la fin d'un appui long déjà traité est consommée, tout le reste
    // (dont les clics, qui appellent performClick) est laissé à l'implémentation d'origine.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (longPressed) {
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) longPressed = false
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(trigger)
        super.onDetachedFromWindow()
    }
}
