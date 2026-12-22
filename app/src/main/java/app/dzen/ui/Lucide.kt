package app.dzen.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Значки макета — Lucide (лицензия ISC, assets/licenses/Lucide-ISC.txt). Контур 2 на поле 24×24. */
object Lucide {
    val Anchor: ImageVector by icon(
        "M12 6v16",
        "m19 13 2-1a9 9 0 0 1-18 0l2 1",
        "M9 11h6",
        "M10 4a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
    )
    val ArrowLeft: ImageVector by icon(
        "m12 19-7-7 7-7",
        "M19 12H5",
    )
    val BellOff: ImageVector by icon(
        "M10.268 21a2 2 0 0 0 3.464 0",
        "M17 17H4a1 1 0 0 1-.74-1.673C4.59 13.956 6 12.499 6 8a6 6 0 0 1 .258-1.742",
        "m2 2 20 20",
        "M8.668 3.01A6 6 0 0 1 18 8c0 2.687.77 4.653 1.707 6.05",
    )
    val Bell: ImageVector by icon(
        "M10.268 21a2 2 0 0 0 3.464 0",
        "M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326",
    )
    val BookOpen: ImageVector by icon(
        "M12 5v16",
        "M20.001 19A2 2 0 0 0 22 17V5a2 2 0 0 0-1.999-2L16 3.002A5 5 0 0 0 12 5a5 5 0 0 0-4-2H4a2 2 0 0 0-2 2v12a2 2 0 0 0 1.999 2H8a5 5 0 0 1 4 2 5 5 0 0 1 4-2z",
    )
    val CalendarClock: ImageVector by icon(
        "M16 2v3",
        "M17 15.5v1.7l1 .625",
        "M21 8.936V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h3.935",
        "M3 9h9.873",
        "M8 2v3",
        "M12 17a5 5 0 1 0 10 0a5 5 0 1 0 -10 0",
    )
    val CalendarDays: ImageVector by icon(
        "M8 2v3",
        "M16 2v3",
        "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2z",
        "M3 9h18",
        "M8 13h.01",
        "M12 13h.01",
        "M16 13h.01",
        "M8 17h.01",
        "M12 17h.01",
        "M16 17h.01",
    )
    val Check: ImageVector by icon(
        "M20 6 9 17l-5-5",
    )
    val ChevronDown: ImageVector by icon(
        "m6 9 6 6 6-6",
    )
    val ChevronLeft: ImageVector by icon(
        "m15 18-6-6 6-6",
    )
    val ChevronRight: ImageVector by icon(
        "m9 18 6-6-6-6",
    )
    val ChevronUp: ImageVector by icon(
        "m18 15-6-6-6 6",
    )
    val CircleMinus: ImageVector by icon(
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M8 12h8",
    )
    val Download: ImageVector by icon(
        "M12 15V3",
        "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
        "m7 10 5 5 5-5",
    )
    val Ellipsis: ImageVector by icon(
        "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        "M18 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        "M4 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
    )
    val Feather: ImageVector by icon(
        "M14.086 18.412A2 2 0 0 1 12.67 19H5v-7.672a2 2 0 0 1 .586-1.414L11.75 3.75a6 6 0 1 1 8.49 8.49z",
        "M16 8 2 22",
        "M17.488 15H9",
    )
    val Flame: ImageVector by icon(
        "M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0 5 5 0 0 1 1-3 1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4",
    )
    val Footprints: ImageVector by icon(
        "M4 16v-2.38C4 11.5 2.97 10.5 3 8c.03-2.72 1.49-6 4.5-6C9.37 2 10 3.8 10 5.5c0 3.11-2 5.66-2 8.68V16a2 2 0 1 1-4 0",
        "M20 20v-2.38c0-2.12 1.03-3.12 1-5.62-.03-2.72-1.49-6-4.5-6C14.63 6 14 7.8 14 9.5c0 3.11 2 5.66 2 8.68V20a2 2 0 1 0 4 0",
        "M16 17h4",
        "M4 13h4",
    )
    val Gauge: ImageVector by icon(
        "m12 14 4-4",
        "M3.34 19a10 10 0 1 1 17.32 0",
    )
    val History: ImageVector by icon(
        "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8",
        "M3 3v5h5",
        "M12 7v5l4 2",
    )
    val House: ImageVector by icon(
        "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
        "M3 10a2 2 0 0 1 .709-1.528l7-6a2 2 0 0 1 2.582 0l7 6A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
    )
    val Layers: ImageVector by icon(
        "M12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83z",
        "M2 12a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 12",
        "M2 17a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 17",
    )
    val Leaf: ImageVector by icon(
        "M11 20a10 10 0 0 0 10-10 25.9 25.9 0 0 0-1.04-7.281 1 1 0 0 0-1.755-.325C15.833 5.5 13 5.5 9.8 6.1A7 7 0 0 0 11 20",
        "M2 21a5 5 0 0 1 2.911-4.544C7.613 15.212 8.351 15.24 11 13",
    )
    val MessageQuestion: ImageVector by icon(
        "M2.992 16.342a2 2 0 0 1 .094 1.167l-1.065 3.29a1 1 0 0 0 1.236 1.168l3.413-.998a2 2 0 0 1 1.099.092 10 10 0 1 0-4.777-4.719",
        "M9 9.5a3 2.5 0 0 1 6 0c0 2-2 2-3 3.5",
        "M12 17h.01",
    )
    val Minus: ImageVector by icon(
        "M5 12h14",
    )
    val Moon: ImageVector by icon(
        "M20.985 12.486a9 9 0 1 1-9.473-9.472c.405-.022.617.46.402.803a6 6 0 0 0 8.268 8.268c.344-.215.825-.004.803.401",
    )
    val OctagonX: ImageVector by icon(
        "m15 9-6 6",
        "M2.586 16.726A2 2 0 0 1 2 15.312V8.688a2 2 0 0 1 .586-1.414l4.688-4.688A2 2 0 0 1 8.688 2h6.624a2 2 0 0 1 1.414.586l4.688 4.688A2 2 0 0 1 22 8.688v6.624a2 2 0 0 1-.586 1.414l-4.688 4.688a2 2 0 0 1-1.414.586H8.688a2 2 0 0 1-1.414-.586z",
        "m9 9 6 6",
    )
    val Orbit: ImageVector by icon(
        "M20.341 6.484A10 10 0 0 1 10.266 21.85",
        "M3.659 17.516A10 10 0 0 1 13.74 2.152",
        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        "M17 5a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
        "M3 19a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
    )
    val Play: ImageVector by icon(
        "M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z",
    )
    val Plus: ImageVector by icon(
        "M5 12h14",
        "M12 5v14",
    )
    val Repeat: ImageVector by icon(
        "m17 2 4 4-4 4",
        "M3 11v-1a4 4 0 0 1 4-4h14",
        "m7 22-4-4 4-4",
        "M21 13v1a4 4 0 0 1-4 4H3",
    )
    val Route: ImageVector by icon(
        "M9 5h8.5a1 1 0 0 1 0 7h-11a1 1 0 0 0 0 7H15",
        "M15 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        "M3 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
    )
    val Settings: ImageVector by icon(
        "M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915",
        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
    )
    val ShieldCheck: ImageVector by icon(
        "M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z",
        "m9 12 2 2 4-4",
    )
    val Square: ImageVector by icon(
        "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2z",
    )
    val Sun: ImageVector by icon(
        "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
        "M12 2v2",
        "M12 20v2",
        "m4.93 4.93 1.41 1.41",
        "m17.66 17.66 1.41 1.41",
        "M2 12h2",
        "M20 12h2",
        "m6.34 17.66-1.41 1.41",
        "m19.07 4.93-1.41 1.41",
    )
    val Sunrise: ImageVector by icon(
        "M12 3v6",
        "M16 17a4 4 0 0 0-8 0",
        "m19.07 9.93-1.41 1.41",
        "M2 17h2",
        "M20 17h2",
        "M22 21H2",
        "m4.93 9.93 1.41 1.41",
        "m9 6 3-3 3 3",
    )
    val Timer: ImageVector by icon(
        "M10 2L14 2",
        "M12 14L15 11",
        "M4 14a8 8 0 1 0 16 0a8 8 0 1 0 -16 0",
    )
    val Undo: ImageVector by icon(
        "M9 14 4 9l5-5",
        "M4 9h10.5a5.5 5.5 0 0 1 5.5 5.5 5.5 5.5 0 0 1-5.5 5.5H11",
    )

    private fun icon(vararg paths: String) = lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            paths.forEach {
                addPath(
                    addPathNodes(it),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
    }
}
