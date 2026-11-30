package org.fasolauncher.app.core.designsystem

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/*
 * Mouvement de Faso Launcher : animations courtes et douces, toujours désactivées si l'utilisateur
 * a choisi « Réduire les animations » ou si les animations d'Android sont coupées (accessibilité).
 */

/** Réduire les animations : réglage de l'application ou animations du système désactivées. */
fun shouldReduceMotion(setting: Boolean): Boolean = setting || !ValueAnimator.areAnimatorsEnabled()

/** Vrai si les animations doivent être évitées dans cette partie de l'interface. */
val LocalReduceMotion = compositionLocalOf { false }

object FasoMotion {
    const val SHORT = 180
    const val MEDIUM = 260

    /** Navigation entre écrans : glissement court + fondu, sens selon l'avancée ou le retour. */
    fun <S> screenTransition(forward: Boolean, reduce: Boolean): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        if (reduce) {
            EnterTransition.None togetherWith ExitTransition.None
        } else {
            val dir = if (forward) 1 else -1
            (slideInHorizontally(tween(MEDIUM)) { w -> dir * w / 5 } + fadeIn(tween(MEDIUM))) togetherWith
                (slideOutHorizontally(tween(SHORT)) { w -> -dir * w / 8 } + fadeOut(tween(SHORT)))
        }
    }

    /** Apparition d'une fenêtre (dossier, sélecteur) : léger zoom + fondu. */
    fun popupEnter(reduce: Boolean): EnterTransition =
        if (reduce) EnterTransition.None else scaleIn(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.88f) + fadeIn(tween(SHORT))

    fun popupExit(reduce: Boolean): ExitTransition =
        if (reduce) ExitTransition.None else scaleOut(tween(SHORT), targetScale = 0.92f) + fadeOut(tween(SHORT))
}

/** Icône qui s'enfonce légèrement sous le doigt (ressort), sauf si les animations sont réduites. */
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
