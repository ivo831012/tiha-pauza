package bg.tihapauza.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Собствени линейни иконки (24×24, линия 1,6), същите като в старата версия. */
private fun circ(cx: Float, cy: Float, r: Float) = "M${cx - r},${cy}a$r,$r 0 1,0 ${2 * r},0a$r,$r 0 1,0 ${-2 * r},0"
private fun rect(x: Float, y: Float, w: Float, h: Float, r: Float) =
    "M${x + r},${y}h${w - 2 * r}a$r,$r 0 0 1 $r,$r v${h - 2 * r}a$r,$r 0 0 1 ${-r},$r h${-(w - 2 * r)}a$r,$r 0 0 1 ${-r},${-r}v${-(h - 2 * r)}a$r,$r 0 0 1 $r,${-r}z"

private fun icon(vararg paths: String, fill: Boolean = false): ImageVector {
    val b = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
    paths.forEach { d ->
        val nodes = PathParser().parsePathString(d).toNodes()
        if (fill) b.addPath(nodes, fill = SolidColor(Color.Black))
        else b.addPath(nodes, stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    }
    return b.build()
}

object Ic {
    val today = icon(circ(12f, 12f, 4f), "M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4")
    val breathe = icon("M3 9h11a3 3 0 1 0-3-3", "M3 15h15a3 3 0 1 1-3 3", "M3 12h7")
    val meditate = icon(circ(12f, 5.5f, 2f), "M12 9.5c-2.5 0-4 1.6-4.6 4L6 17h12l-1.4-3.5c-.6-2.4-2.1-4-4.6-4z", "M4 20c2.5-1.2 5-1.8 8-1.8s5.5.6 8 1.8")
    val eyes = icon("M2 12s3.6-6.5 10-6.5S22 12 22 12s-3.6 6.5-10 6.5S2 12 2 12z", circ(12f, 12f, 3f))
    val more = icon(circ(6f, 6f, 1.6f), circ(18f, 6f, 1.6f), circ(6f, 18f, 1.6f), circ(18f, 18f, 1.6f))
    val play = icon("M8 5.5v13l10.5-6.5z", fill = true)
    val stop = icon(rect(7f, 7f, 10f, 10f, 2f), fill = true)
    val skip = icon("M6 6l8 6-8 6z", "M18 6v12")
    val back = icon("M15 5l-7 7 7 7")
    val chev = icon("M9 5l7 7-7 7")
    val down = icon("M5 9l7 7 7-7")
    val voice = icon("M4 9.5v5h3.5L13 19V5L7.5 9.5z", "M16.5 8.5a5 5 0 0 1 0 7", "M19 6a8.5 8.5 0 0 1 0 12")
    val vib = icon(rect(8f, 3.5f, 8f, 17f, 2f), "M4.5 8v8M19.5 8v8M2 10v4M22 10v4")
    val bell = icon("M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z", "M10 20.5a2 2 0 0 0 4 0")
    val info = icon(circ(12f, 12f, 9f), "M12 11v5.5M12 7.6v.2")
    val gear = icon(circ(12f, 12f, 3f), "M12 2.8v2.4M12 18.8v2.4M2.8 12h2.4M18.8 12h2.4M5.5 5.5l1.7 1.7M16.8 16.8l1.7 1.7M5.5 18.5l1.7-1.7M16.8 7.2l1.7-1.7")
    val update = icon("M20 12a8 8 0 1 1-2.3-5.6L20 8.5", "M20 3.5v5h-5")
    val moon = icon("M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z")
    val wave = icon("M2 12c2.5-4 5-4 7.5 0s5 4 7.5 0 3.5-3 5-1.5")
    val stretch = icon(circ(12f, 4.5f, 2f), "M4 8.5l8 1.5 8-1.5", "M12 10v5l-3 6M12 15l3 6")
    val ground = icon("M12 21V11", "M12 11c0-4 3-7 7-7 0 4-3 7-7 7z", "M12 14c0-3-2.5-5.5-6-5.5 0 3 2.5 5.5 6 5.5z", "M5 21h14")
    val monitor = icon(rect(3f, 4f, 18f, 12f, 2f), "M8 20h8M12 16v4")
    val brain = icon("M9 4.5a3 3 0 0 0-3 3 3 3 0 0 0-2 5.2A3 3 0 0 0 6.5 18 2.5 2.5 0 0 0 11.5 19V5.5A1.5 1.5 0 0 0 9 4.5z", "M15 4.5a3 3 0 0 1 3 3 3 3 0 0 1 2 5.2 3 3 0 0 1-2.5 5.3 2.5 2.5 0 0 1-5 1V5.5A1.5 1.5 0 0 1 15 4.5z")
    val journal = icon("M6 3.5h11a1.5 1.5 0 0 1 1.5 1.5v15.5H7.5A2 2 0 0 1 5.5 18.5V5A1.5 1.5 0 0 1 6 3.5z", "M9 8h6M9 11.5h6M5.5 18.5a2 2 0 0 1 2-2h11")
    val music = icon("M9 18V5.5l11-2V16", circ(6.5f, 18f, 2.5f), circ(17.5f, 16f, 2.5f))
    val hand = icon("M7 11V5.5a1.5 1.5 0 0 1 3 0V10M10 10V4a1.5 1.5 0 0 1 3 0v6M13 10V5a1.5 1.5 0 0 1 3 0v6M16 11V8a1.5 1.5 0 0 1 3 0v6c0 4-3 7-7 7s-6-2-7.5-5L3 13a1.5 1.5 0 0 1 2.5-1.5L7 13")
    val snow = icon("M12 2v20M4 6.5l16 11M4 17.5l16-11", "M9 3.5l3 2 3-2M9 20.5l3-2 3 2")
    val lungs = icon("M12 4v8", "M12 10c-1.5 1-3 1.5-3 1.5V7.5C9 6 7.5 5 6 6.5S3 13 3 16.5 5 20 7 19.5 9 17 9 15.5", "M12 10c1.5 1 3 1.5 3 1.5V7.5C15 6 16.5 5 18 6.5S21 13 21 16.5 19 20 17 19.5 15 17 15 15.5")
    val timer = icon(circ(12f, 13f, 8f), "M12 9v4l2.5 2.5M9.5 2.5h5")
    val calendar = icon(rect(3.5f, 5f, 17f, 15f, 2.5f), "M3.5 10h17M8 3v4M16 3v4")
    val walk = icon(circ(13f, 4.5f, 1.8f), "M9 21l2.5-6.5L14 17v4M11.5 14.5L12.5 9l-3 1.5L8 13.5M12.5 9l2.5 2.5 3 1")
}
