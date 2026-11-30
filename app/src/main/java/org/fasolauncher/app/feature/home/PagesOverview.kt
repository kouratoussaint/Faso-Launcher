package org.fasolauncher.app.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.fasolauncher.app.R
import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.core.data.HomePage
import org.fasolauncher.app.core.designsystem.ConfirmDialog
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.LocalReduceMotion

/**
 * Organisation des pages : aperçu de chaque page, déplacement, page principale (bouton Accueil),
 * suppression d'une page même non vide (après confirmation ; rien n'est désinstallé).
 */
@Composable
fun PagesOverview(
    pages: List<HomePage>,
    columns: Int,
    rows: Int,
    homePageId: Long?,
    onOpen: (Int) -> Unit,
    onMove: (Long, Int) -> Unit,
    onSetHome: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onClose: () -> Unit,
) {
    val p = LocalFasoPalette.current
    val reduce = LocalReduceMotion.current
    var confirmDelete by remember { mutableStateOf<HomePage?>(null) }
    val mainId = homePageId?.takeIf { id -> pages.any { it.id == id } } ?: pages.firstOrNull()?.id

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("pages_overview")) {
        FasoTopBar(title = stringResource(R.string.pages_title), subtitle = stringResource(R.string.pages_subtitle), onBack = onClose)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(pages, key = { _, page -> page.id }) { index, page ->
                val isMain = page.id == mainId
                Column(
                    Modifier
                        .animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = if (reduce) null else androidx.compose.animation.core.spring())
                        .clip(RoundedCornerShape(18.dp))
                        .background(p.surface)
                        .border(if (isMain) 2.dp else 1.dp, if (isMain) FasoColors.Gold else p.outline, RoundedCornerShape(18.dp))
                        .padding(8.dp)
                        .testTag("page_card_$index"),
                ) {
                    val openLabel = stringResource(R.string.pages_open, index + 1)
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(0.75f).clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0B3D2E))
                            .clickable(role = Role.Button, onClickLabel = openLabel) { onOpen(index) },
                    ) {
                        MiniPage(page.items, columns, rows)
                        if (isMain) {
                            Icon(FasoIcons.StarFilled, stringResource(R.string.pages_main), tint = FasoColors.Gold, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp))
                        }
                    }
                    Text(
                        stringResource(R.string.pages_label, index + 1) + " · " + pluralStringResource(R.plurals.pages_items, page.items.size, page.items.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = p.onBackground,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    // Deux lignes de deux boutons (48 dp) : tient dans une carte de 140 dp sur petit écran.
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = { onMove(page.id, index - 1) }, enabled = index > 0, modifier = Modifier.testTag("page_left_$index")) {
                            Icon(FasoIcons.ChevronLeft, stringResource(R.string.pages_move_left), tint = if (index > 0) p.accent else p.onSurfaceMuted)
                        }
                        IconButton(onClick = { onMove(page.id, index + 1) }, enabled = index < pages.lastIndex, modifier = Modifier.testTag("page_right_$index")) {
                            Icon(FasoIcons.ChevronRight, stringResource(R.string.pages_move_right), tint = if (index < pages.lastIndex) p.accent else p.onSurfaceMuted)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = { onSetHome(page.id) }, enabled = !isMain, modifier = Modifier.testTag("page_home_$index")) {
                            Icon(if (isMain) FasoIcons.StarFilled else FasoIcons.Star, stringResource(R.string.pages_set_main), tint = FasoColors.Gold)
                        }
                        IconButton(onClick = { confirmDelete = page }, enabled = pages.size > 1, modifier = Modifier.testTag("page_delete_$index")) {
                            Icon(FasoIcons.Trash, stringResource(R.string.pages_delete), tint = if (pages.size > 1) p.danger else p.onSurfaceMuted)
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { page ->
        ConfirmDialog(
            title = stringResource(R.string.pages_delete_title),
            message = if (page.items.isEmpty()) {
                stringResource(R.string.pages_delete_empty)
            } else {
                pluralStringResource(R.plurals.pages_delete_body, page.items.size, page.items.size)
            },
            confirmLabel = stringResource(R.string.pages_delete),
            destructive = true,
            onDismiss = { confirmDelete = null },
            onConfirm = {
                confirmDelete = null
                onDelete(page.id)
            },
        )
    }
}

/** Miniature schématique d'une page : applications (or), dossiers (vert), widgets (blanc translucide). */
@Composable
private fun MiniPage(items: List<HomeItemEntity>, columns: Int, rows: Int) {
    Canvas(Modifier.fillMaxSize().padding(6.dp)) {
        val cw = size.width / columns
        val ch = size.height / rows
        items.forEach { item ->
            val color = when (item.type) {
                HomeItemEntity.TYPE_APP -> FasoColors.Gold
                HomeItemEntity.TYPE_FOLDER -> Color(0xFF1FA36A)
                else -> Color.White.copy(alpha = 0.35f)
            }
            val inset = if (item.type == HomeItemEntity.TYPE_APP || item.type == HomeItemEntity.TYPE_FOLDER) minOf(cw, ch) * 0.22f else 3f
            drawRoundRect(
                color = color,
                topLeft = Offset(item.cellX * cw + inset, item.cellY * ch + inset),
                size = Size((item.spanX * cw - 2 * inset).coerceAtLeast(2f), (item.spanY * ch - 2 * inset).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(6f, 6f),
            )
        }
    }
}
