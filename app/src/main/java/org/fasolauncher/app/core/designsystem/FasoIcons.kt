package org.fasolauncher.app.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Glyphes vectoriels originaux de Faso Launcher (grille 24×24, trait 2, extrémités arrondies).
 * Ils servent à l'interface et, en phase 3, aux packs d'icônes. Aucune bibliothèque d'icônes tierce.
 */
object FasoIcons {
    val Search by lazy { stroke("search", circle(10.5f, 10.5f, 6.5f) + "M15.5,15.5L20,20") }
    val Close by lazy { stroke("close", "M6,6L18,18M18,6L6,18") }
    val Back by lazy { stroke("back", "M19,12H5M11,6L5,12L11,18") }
    val ChevronRight by lazy { stroke("chevron", "M9,5L16,12L9,19") }
    val ChevronLeft by lazy { stroke("chevron_left", "M15,5L8,12L15,19") }
    val Check by lazy { stroke("check", "M5,12.5L10,17.5L19,7") }
    val Plus by lazy { stroke("plus", "M12,5V19M5,12H19") }
    val Minus by lazy { stroke("minus", "M5,12H19") }
    val Home by lazy { stroke("home", "M3.5,11L12,4L20.5,11M6,9.5V19a1,1 0,0,0 1,1H17a1,1 0,0,0 1,-1V9.5M10,20V15H14V20") }
    val Apps by lazy {
        fill("apps", (0..2).joinToString("") { r -> (0..2).joinToString("") { c -> circle(6f + c * 6f, 6f + r * 6f, 1.8f) } })
    }
    val Grid by lazy { stroke("grid", roundRect(4f, 4f, 7f, 7f, 1.8f) + roundRect(13f, 4f, 7f, 7f, 1.8f) + roundRect(4f, 13f, 7f, 7f, 1.8f) + roundRect(13f, 13f, 7f, 7f, 1.8f)) }
    val Widgets by lazy { stroke("widgets", roundRect(4f, 4f, 7f, 7f, 1.8f) + circle(16.5f, 7.5f, 3.5f) + roundRect(4f, 13f, 7f, 7f, 1.8f) + roundRect(13f, 13f, 7f, 7f, 1.8f)) }
    val Palette by lazy {
        stroke(
            "palette",
            "M12,3a9,9 0,1,0 0,18c1.2,0 1.8,-1 1.3,-2c-0.6,-1.2 0.2,-2.3 1.5,-2.3H17a4,4 0,0,0 4,-4C21,7.2 17,3 12,3z" +
                circle(7.5f, 11f, 0.6f) + circle(10f, 7.5f, 0.6f) + circle(14.5f, 7.5f, 0.6f),
        )
    }
    val Image by lazy { stroke("image", roundRect(3f, 5f, 18f, 14f, 2.5f) + "M3.5,17L8.5,12L12.5,16L15.5,13L20.5,18" + circle(15.5f, 9.5f, 1.5f)) }
    val Settings by lazy { stroke("settings", gear(12f, 12f, 9f, 7f, 8) + circle(12f, 12f, 3f)) }
    val Folder by lazy { stroke("folder", "M3,7.5a2,2 0,0,1 2,-2H9.5L11.5,7.5H19a2,2 0,0,1 2,2V17a2,2 0,0,1 -2,2H5a2,2 0,0,1 -2,-2Z") }
    val Trash by lazy { stroke("trash", "M4,7H20M9,7V4.5H15V7M6,7L7,20H17L18,7M10,11V16.5M14,11V16.5") }
    val Info by lazy { stroke("info", circle(12f, 12f, 9f) + "M12,11V17M12,7.6V7.5") }
    val Edit by lazy { stroke("edit", "M4,20H8L19,9L15,5L4,16Z M13,7L17,11") }
    val Star by lazy { stroke("star", star(12f, 12.5f, 9f, 4f)) }
    val StarFilled by lazy { fill("star_filled", star(12f, 12.5f, 9f, 4f)) }
    val Bookmark by lazy { stroke("bookmark", "M6.5,4H17.5V20.5L12,16.5L6.5,20.5Z") }
    val BookmarkFilled by lazy { fill("bookmark_filled", "M6.5,4H17.5V20.5L12,16.5L6.5,20.5Z") }
    val Battery by lazy { stroke("battery", roundRect(3f, 7f, 16f, 10f, 2f) + "M21,10.5V13.5") }
    val Clock by lazy { stroke("clock", circle(12f, 12f, 9f) + "M12,7V12L15.5,14") }
    val Calendar by lazy { stroke("calendar", roundRect(3.5f, 5f, 17f, 15.5f, 2.5f) + "M3.5,10H20.5M8,3V7M16,3V7") }
    val Eye by lazy { stroke("eye", "M2.5,12C5,7.5 8.3,5.5 12,5.5S19,7.5 21.5,12C19,16.5 15.7,18.5 12,18.5S5,16.5 2.5,12Z" + circle(12f, 12f, 3f)) }
    val Download by lazy { stroke("download", "M12,4V15M7,10L12,15L17,10M5,20H19") }
    val Upload by lazy { stroke("upload", "M12,15V4M7,9L12,4L17,9M5,20H19") }
    val Undo by lazy { stroke("undo", "M9,5L4,10L9,15M4,10H14a6,6 0,0,1 0,12H11") }
    val Moon by lazy { stroke("moon", "M20,14.5A8,8 0,1,1 9.5,4A6.5,6.5 0,0,0 20,14.5Z") }

    // Météo (dessins originaux, même style que les autres icônes).
    val Sun by lazy { stroke("sun", circle(12f, 12f, 4f) + "M12,2.5V4.5M12,19.5V21.5M2.5,12H4.5M19.5,12H21.5M5.3,5.3L6.7,6.7M17.3,17.3L18.7,18.7M5.3,18.7L6.7,17.3M17.3,6.7L18.7,5.3") }
    val Cloud by lazy { stroke("cloud", "M7,18.5H17a4,4 0,0,0 0.5,-7.97A5.5,5.5 0,0,0 6.7,9.6A4.5,4.5 0,0,0 7,18.5Z") }
    val CloudSun by lazy {
        stroke("cloud_sun", circle(8f, 8f, 3f) + "M8,2.5V3.5M2.5,8H3.5M4.1,4.1L4.8,4.8M11.9,4.1L11.2,4.8" + "M9,20H17.5a3.5,3.5 0,0,0 0.4,-6.98A5,5 0,0,0 8.7,12.3A3.9,3.9 0,0,0 9,20Z")
    }
    val Rain by lazy { stroke("rain", "M7,15.5H17a4,4 0,0,0 0.5,-7.97A5.5,5.5 0,0,0 6.7,6.6A4.5,4.5 0,0,0 7,15.5Z M8.5,18L7.5,20.5M12.5,18L11.5,20.5M16.5,18L15.5,20.5") }
    val Storm by lazy { stroke("storm", "M7,15.5H17a4,4 0,0,0 0.5,-7.97A5.5,5.5 0,0,0 6.7,6.6A4.5,4.5 0,0,0 7,15.5Z M12.5,15.5L10,19.5H13.5L11.5,22.5") }
    val Snow by lazy { stroke("snow", "M7,15.5H17a4,4 0,0,0 0.5,-7.97A5.5,5.5 0,0,0 6.7,6.6A4.5,4.5 0,0,0 7,15.5Z" + circle(8.5f, 19f, 0.6f) + circle(12f, 20.5f, 0.6f) + circle(15.5f, 19f, 0.6f)) }
    val Fog by lazy { stroke("fog", "M4,8H20M6,12H18M4,16H20M7,20H17") }
    val MoreVertical by lazy { fill("more", circle(12f, 5f, 1.8f) + circle(12f, 12f, 1.8f) + circle(12f, 19f, 1.8f)) }
    val Shield by lazy { stroke("shield", "M12,3L19.5,6V12C19.5,16.5 16.5,20 12,21C7.5,20 4.5,16.5 4.5,12V6Z M9,12L11.2,14.2L15.5,9.8") }
    val Layers by lazy { stroke("layers", "M12,3.5L21,8.5L12,13.5L3,8.5Z M3,13L12,18L21,13") }
    val Quote by lazy { stroke("quote", "M6,7H10.5V11.5C10.5,14.5 8.8,16.5 6.5,17.5M13.5,7H18V11.5C18,14.5 16.3,16.5 14,17.5") }
    val Sparkles by lazy { stroke("sparkles", "M12,3L13.6,8.4L19,10L13.6,11.6L12,17L10.4,11.6L5,10L10.4,8.4Z M18.5,15.5L19.2,17.8L21.5,18.5L19.2,19.2L18.5,21.5L17.8,19.2L15.5,18.5L17.8,17.8Z") }
    val Brush by lazy { stroke("brush", "M19.5,4.5L11,13M8.5,14.5C6,14.5 5,16.5 5,18.5C5,19.5 4.3,20 3.5,20.3C5,21 7,21 8.5,20.3C10.3,19.5 11,17.8 10.6,16.4L12.5,14.5L9.5,11.5Z") }
    val Resize by lazy { stroke("resize", "M4,9V4H9M15,4H20V9M20,15V20H15M9,20H4V15") }
    val Lock by lazy { stroke("lock", roundRect(5f, 10.5f, 14f, 10f, 2f) + "M8,10.5V7.5a4,4 0,0,1 8,0V10.5") }
    val Gesture by lazy { stroke("gesture", "M12,20V5M7,10L12,5L17,10") }

    // ----- Glyphes des packs d'icônes (catégories d'applications, aucun logo de marque) -----
    val Phone by lazy {
        stroke(
            "phone",
            "M7,3.5H9.4L11,7.8L8.9,9.3C10,11.6 12.4,14 14.7,15.1L16.2,13L20.5,14.6V17.2C20.5,18.9 19.2,20.2 17.5,20.1C10.4,19.5 4.5,13.6 3.9,6.5C3.8,4.8 5.2,3.5 7,3.5Z",
        )
    }
    val Message by lazy {
        stroke(
            "message",
            "M4,6.5a2.5,2.5 0,0,1 2.5,-2.5H17.5a2.5,2.5 0,0,1 2.5,2.5V14a2.5,2.5 0,0,1 -2.5,2.5H10L6,20V16.5a2.5,2.5 0,0,1 -2,-2.5Z" +
                circle(8.5f, 10.3f, 0.5f) + circle(12f, 10.3f, 0.5f) + circle(15.5f, 10.3f, 0.5f),
        )
    }
    val Camera by lazy { stroke("camera", roundRect(3f, 7f, 18f, 13f, 2.5f) + "M8.5,7L10,4.5H14L15.5,7" + circle(12f, 13.5f, 3.5f)) }
    val Globe by lazy {
        stroke("globe", circle(12f, 12f, 9f) + "M3,12H21M12,3C9.5,5.6 8.5,8.7 8.5,12S9.5,18.4 12,21C14.5,18.4 15.5,15.3 15.5,12S14.5,5.6 12,3Z")
    }
    val Person by lazy { stroke("person", circle(12f, 8f, 4f) + "M4.5,20.5C5.5,16.6 8.4,14.5 12,14.5S18.5,16.6 19.5,20.5") }
    val Calculator by lazy {
        stroke(
            "calculator",
            roundRect(5f, 3f, 14f, 18f, 2.5f) + "M8.5,7H15.5" +
                circle(9f, 12f, 0.4f) + circle(12f, 12f, 0.4f) + circle(15f, 12f, 0.4f) +
                circle(9f, 16f, 0.4f) + circle(12f, 16f, 0.4f) + circle(15f, 16f, 0.4f),
        )
    }
    val Mail by lazy { stroke("mail", roundRect(3f, 5.5f, 18f, 13f, 2.5f) + "M3.8,7.2L12,13L20.2,7.2") }
    val MapPin by lazy { stroke("map_pin", "M12,21C12,21 5,14.6 5,9.5a7,7 0,0,1 14,0C19,14.6 12,21 12,21Z" + circle(12f, 9.5f, 2.5f)) }
    val Music by lazy { stroke("music", "M9,18V5.5L19,3.5V16" + circle(6.5f, 18f, 2.5f) + circle(16.5f, 16f, 2.5f)) }
    val Bag by lazy { stroke("bag", "M5,8H19L18,20.5H6Z M9,8V6.5a3,3 0,0,1 6,0V8") }

    // ----- Constructeurs de tracés -----

    internal fun stroke(name: String, path: String, width: Float = 2f): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = addPathNodes(path),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ).build()

    internal fun fill(name: String, path: String): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)).build()

    internal fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r},${cy}a$r,$r 0,1,0 ${2 * r},0a$r,$r 0,1,0 ${-2 * r},0Z"

    internal fun roundRect(x: Float, y: Float, w: Float, h: Float, r: Float): String =
        "M${x + r},${y}H${x + w - r}a$r,$r 0,0,1 $r,${r}V${y + h - r}a$r,$r 0,0,1 ${-r},${r}H${x + r}a$r,$r 0,0,1 ${-r},${-r}V${y + r}a$r,$r 0,0,1 $r,${-r}Z"

    internal fun star(cx: Float, cy: Float, outer: Float, inner: Float, points: Int = 5): String {
        val sb = StringBuilder()
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outer else inner
            val a = -PI / 2 + i * PI / points
            val x = cx + r * cos(a).toFloat()
            val y = cy + r * sin(a).toFloat()
            sb.append(if (i == 0) "M" else "L").append(x).append(',').append(y)
        }
        return sb.append('Z').toString()
    }

    internal fun gear(cx: Float, cy: Float, outer: Float, inner: Float, teeth: Int): String {
        val sb = StringBuilder()
        val step = 2 * PI / teeth
        for (i in 0 until teeth) {
            val a0 = i * step
            val pts = listOf(
                a0 - step * 0.30 to inner,
                a0 - step * 0.17 to outer,
                a0 + step * 0.17 to outer,
                a0 + step * 0.30 to inner,
            )
            pts.forEachIndexed { j, (a, r) ->
                val x = cx + r * cos(a).toFloat()
                val y = cy + r * sin(a).toFloat()
                sb.append(if (i == 0 && j == 0) "M" else "L").append(x).append(',').append(y)
            }
        }
        return sb.append('Z').toString()
    }
}
