package com.talhaates.droprush.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight, crisp custom arcade vector icons matching DropRush!'s iOS SF Symbols
 * without pulling in the 12 MB material-icons-extended artifact.
 */
object ArcadeIcons {
    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private val white = SolidColor(Color.White)

    val Play: ImageVector by lazy {
        icon("Play") {
            path(fill = white) {
                moveTo(7f, 4.5f)
                lineTo(19.5f, 12f)
                lineTo(7f, 19.5f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            path(fill = white) {
                moveTo(6f, 5f); horizontalLineTo(10f); verticalLineTo(19f); horizontalLineTo(6f); close()
                moveTo(14f, 5f); horizontalLineTo(18f); verticalLineTo(19f); horizontalLineTo(14f); close()
            }
        }
    }

    val Home: ImageVector by lazy {
        icon("Home") {
            path(fill = white) {
                moveTo(12f, 3f)
                lineTo(3f, 11f)
                horizontalLineTo(5.5f)
                verticalLineTo(20f)
                horizontalLineTo(10f)
                verticalLineTo(14.5f)
                horizontalLineTo(14f)
                verticalLineTo(20f)
                horizontalLineTo(18.5f)
                verticalLineTo(11f)
                horizontalLineTo(21f)
                close()
            }
        }
    }

    val Restart: ImageVector by lazy {
        icon("Restart") {
            path(stroke = white, strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19.5f, 12f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 16.8f, 6.2f)
            }
            path(fill = white) {
                moveTo(19.5f, 3.5f); lineTo(20.5f, 9.2f); lineTo(14.8f, 8.2f); close()
            }
        }
    }

    val Trophy: ImageVector by lazy {
        icon("Trophy") {
            path(fill = white) {
                moveTo(6f, 4f); horizontalLineTo(18f); verticalLineTo(9f)
                curveTo(18f, 12.8f, 15.3f, 15.5f, 12f, 15.5f)
                curveTo(8.7f, 15.5f, 6f, 12.8f, 6f, 9f)
                close()
                moveTo(10.5f, 15f); horizontalLineTo(13.5f); verticalLineTo(18.5f); horizontalLineTo(10.5f); close()
                moveTo(7.5f, 18.5f); horizontalLineTo(16.5f); verticalLineTo(21f); horizontalLineTo(7.5f); close()
            }
            path(stroke = white, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f); horizontalLineTo(3.5f); verticalLineTo(8.5f)
                curveTo(3.5f, 10.5f, 4.7f, 11.5f, 6.5f, 11.5f)
                moveTo(18f, 6f); horizontalLineTo(20.5f); verticalLineTo(8.5f)
                curveTo(20.5f, 10.5f, 19.3f, 11.5f, 17.5f, 11.5f)
            }
        }
    }

    val Star: ImageVector by lazy {
        icon("Star") {
            path(fill = white) {
                moveTo(12f, 2.2f); lineTo(14.9f, 8.3f); lineTo(21.6f, 9.2f)
                lineTo(16.7f, 13.9f); lineTo(17.9f, 20.6f); lineTo(12f, 17.4f)
                lineTo(6.1f, 20.6f); lineTo(7.3f, 13.9f); lineTo(2.4f, 9.2f)
                lineTo(9.1f, 8.3f); close()
            }
        }
    }

    val Sparkle: ImageVector by lazy {
        icon("Sparkle") {
            path(fill = white) {
                moveTo(12f, 2f); lineTo(14.4f, 9.6f); lineTo(22f, 12f)
                lineTo(14.4f, 14.4f); lineTo(12f, 22f); lineTo(9.6f, 14.4f)
                lineTo(2f, 12f); lineTo(9.6f, 9.6f); close()
            }
        }
    }

    val HeartFilled: ImageVector by lazy {
        icon("HeartFilled") {
            path(fill = white) {
                moveTo(12f, 20.5f)
                curveTo(12f, 20.5f, 3.5f, 14.8f, 3.5f, 8.8f)
                curveTo(3.5f, 5.7f, 5.9f, 3.5f, 8.6f, 3.5f)
                curveTo(10.3f, 3.5f, 11.4f, 4.4f, 12f, 5.4f)
                curveTo(12.6f, 4.4f, 13.7f, 3.5f, 15.4f, 3.5f)
                curveTo(18.1f, 3.5f, 20.5f, 5.7f, 20.5f, 8.8f)
                curveTo(20.5f, 14.8f, 12f, 20.5f, 12f, 20.5f)
                close()
            }
        }
    }

    val HeartOutline: ImageVector by lazy {
        icon("HeartOutline") {
            path(stroke = white, strokeLineWidth = 2.2f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 19.6f)
                curveTo(12f, 19.6f, 4.2f, 14.4f, 4.2f, 8.9f)
                curveTo(4.2f, 6.2f, 6.3f, 4.2f, 8.7f, 4.2f)
                curveTo(10.2f, 4.2f, 11.4f, 5.1f, 12f, 6.1f)
                curveTo(12.6f, 5.1f, 13.8f, 4.2f, 15.3f, 4.2f)
                curveTo(17.7f, 4.2f, 19.8f, 6.2f, 19.8f, 8.9f)
                curveTo(19.8f, 14.4f, 12f, 19.6f, 12f, 19.6f)
                close()
            }
        }
    }

    val HeartSlash: ImageVector by lazy {
        icon("HeartSlash") {
            path(fill = white) {
                moveTo(12f, 20.2f)
                curveTo(12f, 20.2f, 3.8f, 14.8f, 3.8f, 8.9f)
                curveTo(3.8f, 6.0f, 6.0f, 3.8f, 8.7f, 3.8f)
                curveTo(10.3f, 3.8f, 11.4f, 4.7f, 12f, 5.6f)
                curveTo(12.6f, 4.7f, 13.7f, 3.8f, 15.3f, 3.8f)
                curveTo(18.0f, 3.8f, 20.2f, 6.0f, 20.2f, 8.9f)
                curveTo(20.2f, 14.8f, 12f, 20.2f, 12f, 20.2f)
                close()
            }
            path(stroke = SolidColor(Color(0xFFD92661)), strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 4f); lineTo(20f, 20f)
            }
        }
    }

    val Bolt: ImageVector by lazy {
        icon("Bolt") {
            path(fill = white) {
                moveTo(13.5f, 2f); lineTo(4.5f, 13.5f); horizontalLineTo(11f)
                lineTo(10f, 22f); lineTo(19.5f, 10.5f); horizontalLineTo(13f); close()
            }
        }
    }

    val Calendar: ImageVector by lazy {
        icon("Calendar") {
            path(stroke = white, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(4f, 10f); horizontalLineTo(20f)
                moveTo(8f, 3f); verticalLineTo(7f)
                moveTo(16f, 3f); verticalLineTo(7f)
            }
        }
    }

    val Infinity: ImageVector by lazy {
        icon("Infinity") {
            path(stroke = white, strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.5f, 8.5f)
                curveTo(4.5f, 8.5f, 3f, 10.2f, 3f, 12f)
                curveTo(3f, 13.8f, 4.5f, 15.5f, 7.5f, 15.5f)
                curveTo(10.5f, 15.5f, 13.5f, 8.5f, 16.5f, 8.5f)
                curveTo(19.5f, 8.5f, 21f, 10.2f, 21f, 12f)
                curveTo(21f, 13.8f, 19.5f, 15.5f, 16.5f, 15.5f)
                curveTo(13.5f, 15.5f, 10.5f, 8.5f, 7.5f, 8.5f)
                close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            path(fill = white, pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 8.5f)
                arcTo(3.5f, 3.5f, 0f, true, false, 12.01f, 8.5f)
                close()
                moveTo(19.4f, 13f); lineTo(21.5f, 14.2f); lineTo(19.8f, 17.2f); lineTo(17.5f, 16.3f)
                lineTo(16f, 17.2f); lineTo(15.6f, 19.7f); lineTo(12.2f, 19.7f)
                lineTo(11.8f, 17.2f); lineTo(10.3f, 16.3f); lineTo(8f, 17.2f)
                lineTo(6.3f, 14.2f); lineTo(8.4f, 13f); lineTo(8.4f, 11f)
                lineTo(6.3f, 9.8f); lineTo(8f, 6.8f); lineTo(10.3f, 7.7f)
                lineTo(11.8f, 6.8f); lineTo(12.2f, 4.3f); lineTo(15.6f, 4.3f)
                lineTo(16f, 6.8f); lineTo(17.5f, 7.7f); lineTo(19.8f, 6.8f)
                lineTo(21.5f, 9.8f); lineTo(19.4f, 11f); close()
            }
        }
    }

    val Clock: ImageVector by lazy {
        icon("Clock") {
            path(stroke = white, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                moveTo(12f, 7.5f); verticalLineTo(12f); lineTo(15.5f, 14f)
            }
        }
    }

    val ChevronBack: ImageVector by lazy {
        icon("ChevronBack") {
            path(stroke = white, strokeLineWidth = 3f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            path(stroke = white, strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        icon("ChevronUp") {
            path(stroke = white, strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 15f); lineTo(12f, 8f); lineTo(19f, 15f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        icon("ChevronDown") {
            path(stroke = white, strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 9f); lineTo(12f, 16f); lineTo(19f, 9f)
            }
        }
    }

    val FlagCheckered: ImageVector by lazy {
        icon("FlagCheckered") {
            path(stroke = white, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(5f, 20f); verticalLineTo(4f)
            }
            path(fill = white) {
                moveTo(5f, 4f); horizontalLineTo(19f); verticalLineTo(13f); horizontalLineTo(5f); close()
            }
        }
    }

    val Warning: ImageVector by lazy {
        icon("Warning") {
            path(fill = white) {
                moveTo(12f, 3f); lineTo(22f, 20f); horizontalLineTo(2f); close()
            }
        }
    }

    val Flame: ImageVector by lazy {
        icon("Flame") {
            path(fill = white) {
                moveTo(12.5f, 2.5f)
                curveTo(16.5f, 6.2f, 19f, 9.8f, 19f, 13.8f)
                curveTo(19f, 17.8f, 15.9f, 21f, 12f, 21f)
                curveTo(8.1f, 21f, 5f, 17.8f, 5f, 13.8f)
                curveTo(5f, 10.6f, 6.8f, 8.2f, 8.5f, 6.5f)
                curveTo(8.5f, 8.8f, 9.8f, 9.8f, 10.5f, 9.8f)
                curveTo(10.2f, 7.2f, 11.2f, 4.5f, 12.5f, 2.5f)
                close()
            }
        }
    }

    val Share: ImageVector by lazy {
        icon("Share") {
            path(stroke = white, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 15f); verticalLineTo(4f)
                moveTo(8f, 8f); lineTo(12f, 4f); lineTo(16f, 8f)
                moveTo(5f, 12f); verticalLineTo(19f); horizontalLineTo(19f); verticalLineTo(12f)
            }
        }
    }

    val PaperPlane: ImageVector by lazy {
        icon("PaperPlane") {
            path(fill = white) {
                moveTo(3f, 11.5f); lineTo(21f, 3.5f); lineTo(13.5f, 21f); lineTo(11f, 13.5f); close()
            }
        }
    }

    val Lock: ImageVector by lazy {
        icon("Lock") {
            path(fill = white) {
                moveTo(6f, 11f); horizontalLineTo(18f); verticalLineTo(20f); horizontalLineTo(6f); close()
            }
            path(stroke = white, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(8.5f, 11f); verticalLineTo(8f)
                arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 8f)
                verticalLineTo(11f)
            }
        }
    }

    val GraduationCap: ImageVector by lazy {
        icon("GraduationCap") {
            path(fill = white) {
                moveTo(12f, 4f); lineTo(22f, 9f); lineTo(12f, 14f); lineTo(2f, 9f); close()
                moveTo(6f, 12f); verticalLineTo(16.5f)
                curveTo(6f, 18.2f, 8.7f, 19.5f, 12f, 19.5f)
                curveTo(15.3f, 19.5f, 18f, 18.2f, 18f, 16.5f)
                verticalLineTo(12f); lineTo(12f, 15f); close()
            }
        }
    }

    val Waveform: ImageVector by lazy {
        icon("Waveform") {
            path(stroke = white, strokeLineWidth = 2.5f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 10f); verticalLineTo(14f)
                moveTo(8f, 6f); verticalLineTo(18f)
                moveTo(12f, 3.5f); verticalLineTo(20.5f)
                moveTo(16f, 7f); verticalLineTo(17f)
                moveTo(20f, 10f); verticalLineTo(14f)
            }
        }
    }

    val MusicNote: ImageVector by lazy {
        icon("MusicNote") {
            path(fill = white) {
                moveTo(11f, 4f); lineTo(19f, 3f); verticalLineTo(16f)
                arcTo(3f, 3f, 0f, true, true, 17f, 13.2f)
                verticalLineTo(7f); lineTo(11f, 7.8f); verticalLineTo(17.5f)
                arcTo(3f, 3f, 0f, true, true, 9f, 14.7f)
                close()
            }
        }
    }

    val Volume: ImageVector by lazy {
        icon("Volume") {
            path(fill = white) {
                moveTo(4f, 9.5f); horizontalLineTo(8f); lineTo(13f, 5f); verticalLineTo(19f)
                lineTo(8f, 14.5f); horizontalLineTo(4f); close()
            }
            path(stroke = white, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(16.5f, 8.5f); curveTo(18f, 10f, 18f, 14f, 16.5f, 15.5f)
                moveTo(19.2f, 6f); curveTo(21.5f, 9f, 21.5f, 15f, 19.2f, 18f)
            }
        }
    }

    val Vibrate: ImageVector by lazy {
        icon("Vibrate") {
            path(fill = white) {
                moveTo(8f, 4f); horizontalLineTo(16f); verticalLineTo(20f); horizontalLineTo(8f); close()
            }
            path(stroke = white, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(5f, 8f); verticalLineTo(16f)
                moveTo(2.5f, 10f); verticalLineTo(14f)
                moveTo(19f, 8f); verticalLineTo(16f)
                moveTo(21.5f, 10f); verticalLineTo(14f)
            }
        }
    }

    val Gyroscope: ImageVector by lazy {
        icon("Gyroscope") {
            path(stroke = white, strokeLineWidth = 2.1f) {
                moveTo(12f, 3.5f); arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                moveTo(3.5f, 12f); curveTo(6f, 9f, 18f, 9f, 20.5f, 12f)
                moveTo(3.5f, 12f); curveTo(6f, 15f, 18f, 15f, 20.5f, 12f)
            }
        }
    }

    val Scope: ImageVector by lazy {
        icon("Scope") {
            path(stroke = white, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f); arcTo(7f, 7f, 0f, true, true, 11.99f, 5f)
                moveTo(12f, 2f); verticalLineTo(6f)
                moveTo(12f, 18f); verticalLineTo(22f)
                moveTo(2f, 12f); horizontalLineTo(6f)
                moveTo(18f, 12f); horizontalLineTo(22f)
            }
        }
    }

    val Info: ImageVector by lazy {
        icon("Info") {
            path(stroke = white, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 3f); arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                moveTo(12f, 11f); verticalLineTo(16.5f)
                moveTo(12f, 7.5f); verticalLineTo(8f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            path(stroke = white, strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            path(stroke = white, strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(5f, 12f); horizontalLineTo(19f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            path(stroke = white, strokeLineWidth = 3f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f)
            }
        }
    }

    val Friends: ImageVector by lazy {
        icon("Friends") {
            path(fill = white) {
                moveTo(9f, 5f); arcTo(3.2f, 3.2f, 0f, true, true, 8.99f, 5f)
                moveTo(3f, 19f); curveTo(3f, 15.5f, 5.7f, 13.5f, 9f, 13.5f)
                curveTo(12.3f, 13.5f, 15f, 15.5f, 15f, 19f); close()
                moveTo(16.5f, 6.5f); arcTo(2.5f, 2.5f, 0f, true, true, 16.49f, 6.5f)
                moveTo(14.8f, 14f); curveTo(18.5f, 14f, 21f, 15.8f, 21f, 19f); horizontalLineTo(16f); close()
            }
        }
    }

    val Bell: ImageVector by lazy {
        icon("Bell") {
            path(fill = white) {
                moveTo(12f, 3f)
                curveTo(8.5f, 3f, 6f, 5.8f, 6f, 9.5f)
                verticalLineTo(15f); lineTo(4f, 17.5f); horizontalLineTo(20f)
                lineTo(18f, 15f); verticalLineTo(9.5f)
                curveTo(18f, 5.8f, 15.5f, 3f, 12f, 3f); close()
                moveTo(10f, 18.5f); horizontalLineTo(14f)
                curveTo(14f, 20f, 13.1f, 21f, 12f, 21f)
                curveTo(10.9f, 21f, 10f, 20f, 10f, 18.5f); close()
            }
        }
    }

    val Cloud: ImageVector by lazy {
        icon("Cloud") {
            path(fill = white) {
                moveTo(7f, 18f); horizontalLineTo(18f)
                curveTo(20.2f, 18f, 21.5f, 16.5f, 21.5f, 14.5f)
                curveTo(21.5f, 12.6f, 20.1f, 11.2f, 18.2f, 11f)
                curveTo(17.7f, 7.8f, 15.1f, 5.5f, 12f, 5.5f)
                curveTo(9.4f, 5.5f, 7.2f, 7.1f, 6.3f, 9.4f)
                curveTo(4.2f, 9.8f, 2.5f, 11.6f, 2.5f, 13.8f)
                curveTo(2.5f, 16.2f, 4.5f, 18f, 7f, 18f); close()
            }
        }
    }

    val ChartBar: ImageVector by lazy {
        icon("ChartBar") {
            path(fill = white) {
                moveTo(4f, 13f); horizontalLineTo(8f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(10f, 8f); horizontalLineTo(14f); verticalLineTo(20f); horizontalLineTo(10f); close()
                moveTo(16f, 4f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(16f); close()
            }
        }
    }

    val Shield: ImageVector by lazy {
        icon("Shield") {
            path(fill = white) {
                moveTo(12f, 2.5f); lineTo(20f, 6f); verticalLineTo(11.5f)
                curveTo(20f, 16.4f, 16.6f, 20.1f, 12f, 21.5f)
                curveTo(7.4f, 20.1f, 4f, 16.4f, 4f, 11.5f)
                verticalLineTo(6f); close()
            }
        }
    }

    val Medal: ImageVector by lazy {
        icon("Medal") {
            path(fill = white) {
                moveTo(8f, 3f); horizontalLineTo(16f); lineTo(14f, 9f); horizontalLineTo(10f); close()
                moveTo(12f, 10f); arcTo(5.5f, 5.5f, 0f, true, true, 11.99f, 10f)
            }
        }
    }

    val GridBlocks: ImageVector by lazy {
        icon("GridBlocks") {
            path(fill = white) {
                moveTo(4f, 4f); horizontalLineTo(10.5f); verticalLineTo(10.5f); horizontalLineTo(4f); close()
                moveTo(13.5f, 4f); horizontalLineTo(20f); verticalLineTo(10.5f); horizontalLineTo(13.5f); close()
                moveTo(4f, 13.5f); horizontalLineTo(10.5f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(13.5f, 13.5f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(13.5f); close()
            }
        }
    }

    val Wind: ImageVector by lazy {
        icon("Wind") {
            path(stroke = white, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(3f, 9f); horizontalLineTo(15f); curveTo(17.5f, 9f, 17.5f, 5.5f, 15f, 5.5f)
                moveTo(3f, 13f); horizontalLineTo(19f); curveTo(21.5f, 13f, 21.5f, 16.5f, 19f, 16.5f)
                moveTo(3f, 17f); horizontalLineTo(11f)
            }
        }
    }

    val Mountain: ImageVector by lazy {
        icon("Mountain") {
            path(fill = white) {
                moveTo(2f, 19f); lineTo(9.5f, 6.5f); lineTo(14.5f, 14f); lineTo(17.5f, 10f); lineTo(22f, 19f); close()
            }
        }
    }

    val Moon: ImageVector by lazy {
        icon("Moon") {
            path(fill = white) {
                moveTo(15.5f, 3.5f)
                curveTo(10.5f, 4.2f, 7f, 8.6f, 7.8f, 13.6f)
                curveTo(8.5f, 18.2f, 12.6f, 21.1f, 17.2f, 20.5f)
                curveTo(19f, 20.2f, 20.4f, 19.3f, 21.3f, 18f)
                curveTo(17.2f, 18.2f, 13.8f, 14.9f, 13.8f, 10.7f)
                curveTo(13.8f, 7.8f, 15.1f, 5.2f, 17.2f, 3.7f)
                close()
            }
        }
    }

    val Link: ImageVector by lazy {
        icon("Link") {
            path(stroke = white, strokeLineWidth = 2.5f, strokeLineCap = StrokeCap.Round) {
                moveTo(10f, 14f); lineTo(14f, 10f)
                moveTo(8.5f, 16.5f); curveTo(6f, 19f, 2.5f, 15.5f, 5f, 13f); lineTo(8f, 10f)
                moveTo(15.5f, 7.5f); curveTo(18f, 5f, 21.5f, 8.5f, 19f, 11f); lineTo(16f, 14f)
            }
        }
    }

    val Crown: ImageVector by lazy {
        icon("Crown") {
            path(fill = white) {
                moveTo(3f, 18f); lineTo(4.5f, 8f); lineTo(9f, 12f); lineTo(12f, 5.5f)
                lineTo(15f, 12f); lineTo(19.5f, 8f); lineTo(21f, 18f); close()
                moveTo(4f, 19.5f); horizontalLineTo(20f); verticalLineTo(21.2f); horizontalLineTo(4f); close()
            }
        }
    }

    val Globe: ImageVector by lazy {
        icon("Globe") {
            path(stroke = white, strokeLineWidth = 2.1f) {
                moveTo(12f, 3f); arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                moveTo(3f, 12f); horizontalLineTo(21f)
                moveTo(12f, 3f); curveTo(8.5f, 6.5f, 8.5f, 17.5f, 12f, 21f)
                moveTo(12f, 3f); curveTo(15.5f, 6.5f, 15.5f, 17.5f, 12f, 21f)
            }
        }
    }

    val Person: ImageVector by lazy {
        icon("Person") {
            path(fill = white) {
                moveTo(12f, 4f); arcTo(4f, 4f, 0f, true, true, 11.99f, 4f)
                moveTo(4.5f, 20f); curveTo(4.5f, 15.8f, 7.8f, 13.5f, 12f, 13.5f)
                curveTo(16.2f, 13.5f, 19.5f, 15.8f, 19.5f, 20f); close()
            }
        }
    }

    val Checklist: ImageVector by lazy {
        icon("Checklist") {
            path(stroke = white, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(6f, 9f); lineTo(9.5f, 5.5f)
                moveTo(12f, 7.5f); horizontalLineTo(20f)
                moveTo(4f, 13f); lineTo(6f, 15f); lineTo(9.5f, 11.5f)
                moveTo(12f, 13.5f); horizontalLineTo(20f)
                moveTo(12f, 19.5f); horizontalLineTo(20f)
                moveTo(5f, 19.5f); horizontalLineTo(7.5f)
            }
        }
    }

    val Gift: ImageVector by lazy {
        icon("Gift") {
            path(stroke = white, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 9f); horizontalLineTo(20f); verticalLineTo(13f); horizontalLineTo(4f); close()
                moveTo(5.5f, 13f); verticalLineTo(20f); horizontalLineTo(18.5f); verticalLineTo(13f)
                moveTo(12f, 9f); verticalLineTo(20f)
                moveTo(12f, 9f); curveTo(10f, 5f, 6.5f, 5f, 7.5f, 7.5f); curveTo(8f, 8.8f, 10f, 9f, 12f, 9f)
                moveTo(12f, 9f); curveTo(14f, 5f, 17.5f, 5f, 16.5f, 7.5f); curveTo(16f, 8.8f, 14f, 9f, 12f, 9f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        icon("CheckCircle") {
            path(fill = white) {
                moveTo(12f, 2.5f); arcTo(9.5f, 9.5f, 0f, true, true, 11.99f, 2.5f); close()
            }
            path(stroke = SolidColor(Color(0xFF005533)), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.8f, 12.2f); lineTo(10.8f, 15.2f); lineTo(16.5f, 9.2f)
            }
        }
    }

    val CircleOutline: ImageVector by lazy {
        icon("CircleOutline") {
            path(stroke = white, strokeLineWidth = 2.4f) {
                moveTo(12f, 3.5f); arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            }
        }
    }

    val ArrowLeft: ImageVector by lazy {
        icon("ArrowLeft") {
            path(stroke = white, strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 12f); horizontalLineTo(5f)
                moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        icon("ArrowRight") {
            path(stroke = white, strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12f); horizontalLineTo(19f)
                moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        icon("ArrowUp") {
            path(stroke = white, strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 19f); verticalLineTo(5f)
                moveTo(6f, 11f); lineTo(12f, 5f); lineTo(18f, 11f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        icon("ArrowDown") {
            path(stroke = white, strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(6f, 13f); lineTo(12f, 19f); lineTo(18f, 13f)
            }
        }
    }

    val ArrowUpRight: ImageVector by lazy {
        icon("ArrowUpRight") {
            path(stroke = white, strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 17f); lineTo(17f, 7f)
                moveTo(9f, 7f); horizontalLineTo(17f); verticalLineTo(15f)
            }
        }
    }

    val Phone: ImageVector by lazy {
        icon("Phone") {
            path(stroke = white, strokeLineWidth = 2.2f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 3f); horizontalLineTo(17f); verticalLineTo(21f); horizontalLineTo(7f); close()
                moveTo(10.5f, 18f); horizontalLineTo(13.5f)
            }
        }
    }

    val Code: ImageVector by lazy {
        icon("Code") {
            path(stroke = white, strokeLineWidth = 2.5f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8.5f, 7.5f); lineTo(4f, 12f); lineTo(8.5f, 16.5f)
                moveTo(15.5f, 7.5f); lineTo(20f, 12f); lineTo(15.5f, 16.5f)
                moveTo(13.2f, 5.5f); lineTo(10.8f, 18.5f)
            }
        }
    }

    val At: ImageVector by lazy {
        icon("At") {
            path(stroke = white, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(15.5f, 12f); arcTo(3.5f, 3.5f, 0f, true, true, 12f, 8.5f)
                moveTo(15.5f, 8.5f); verticalLineTo(13.5f)
                curveTo(15.5f, 15.5f, 18.5f, 15.5f, 19.5f, 13f)
                arcTo(8.5f, 8.5f, 0f, true, false, 16.5f, 19.2f)
            }
        }
    }

    val HandRaised: ImageVector by lazy {
        icon("HandRaised") {
            path(fill = white) {
                moveTo(8f, 11f); verticalLineTo(5.5f); arcTo(1.2f, 1.2f, 0f, false, true, 10.4f, 5.5f)
                verticalLineTo(10f); verticalLineTo(4f); arcTo(1.2f, 1.2f, 0f, false, true, 12.8f, 4f)
                verticalLineTo(10f); verticalLineTo(5f); arcTo(1.2f, 1.2f, 0f, false, true, 15.2f, 5f)
                verticalLineTo(10.5f); verticalLineTo(7f); arcTo(1.2f, 1.2f, 0f, false, true, 17.6f, 7f)
                verticalLineTo(14.5f); curveTo(17.6f, 18.3f, 15f, 21f, 11.5f, 21f)
                curveTo(8.5f, 21f, 6.2f, 18.8f, 5.5f, 16f); lineTo(4.5f, 12.5f)
                arcTo(1.2f, 1.2f, 0f, false, true, 6.8f, 11.8f); lineTo(8f, 13.5f); close()
            }
        }
    }

    fun forCategory(category: com.talhaates.droprush.core.CosmeticCategory): ImageVector = when (category) {
        com.talhaates.droprush.core.CosmeticCategory.BLOCKS -> GridBlocks
        com.talhaates.droprush.core.CosmeticCategory.TRAILS -> Wind
        com.talhaates.droprush.core.CosmeticCategory.BURSTS -> Sparkle
        com.talhaates.droprush.core.CosmeticCategory.FIELDS -> Mountain
    }

    fun forWeeklyEvent(event: com.talhaates.droprush.core.WeeklyEvent): ImageVector = when (event) {
        com.talhaates.droprush.core.WeeklyEvent.ZERO_GRAVITY -> Moon
        com.talhaates.droprush.core.WeeklyEvent.RAINBOW_RUSH -> Sparkle
        com.talhaates.droprush.core.WeeklyEvent.COMBO_MADNESS -> Flame
        com.talhaates.droprush.core.WeeklyEvent.ONE_LIFE -> HeartFilled
        com.talhaates.droprush.core.WeeklyEvent.SPEED_STORM -> Bolt
        com.talhaates.droprush.core.WeeklyEvent.BOMB_FESTIVAL -> Star
    }

    fun forWeeklyTier(tier: com.talhaates.droprush.core.WeeklyTier): ImageVector = when (tier) {
        com.talhaates.droprush.core.WeeklyTier.BRONZE -> Shield
        com.talhaates.droprush.core.WeeklyTier.SILVER -> Medal
        com.talhaates.droprush.core.WeeklyTier.GOLD -> Crown
    }

    fun forBadge(badge: com.talhaates.droprush.core.CareerBadge): ImageVector = when (badge) {
        com.talhaates.droprush.core.CareerBadge.FIRST_RUSH -> Play
        com.talhaates.droprush.core.CareerBadge.CHAIN_REACTION -> Link
        com.talhaates.droprush.core.CareerBadge.UNSTOPPABLE -> Flame
        com.talhaates.droprush.core.CareerBadge.BLAST_OFF -> Plus
        com.talhaates.droprush.core.CareerBadge.CROSSFIRE -> Sparkle
        com.talhaates.droprush.core.CareerBadge.CLEAN_SWEEP -> Star
        com.talhaates.droprush.core.CareerBadge.STARFALL -> Star
        com.talhaates.droprush.core.CareerBadge.BREAKER -> GridBlocks
        com.talhaates.droprush.core.CareerBadge.DEMOLITION -> Bolt
        com.talhaates.droprush.core.CareerBadge.HIGH_ROLLER -> Trophy
        com.talhaates.droprush.core.CareerBadge.MILLIONAIRE -> Crown
        com.talhaates.droprush.core.CareerBadge.SURVIVOR -> Clock
        com.talhaates.droprush.core.CareerBadge.OVERDRIVE -> Bolt
        com.talhaates.droprush.core.CareerBadge.SPEED_DEMON -> Wind
        com.talhaates.droprush.core.CareerBadge.EXTRA_TIME -> Plus
        com.talhaates.droprush.core.CareerBadge.PERFECT_DAY -> Calendar
        com.talhaates.droprush.core.CareerBadge.DEDICATED -> Flame
        com.talhaates.droprush.core.CareerBadge.ALL_ROUNDER -> GridBlocks
        com.talhaates.droprush.core.CareerBadge.COLLECTOR -> Sparkle
        com.talhaates.droprush.core.CareerBadge.TRENDSETTER -> Crown
        com.talhaates.droprush.core.CareerBadge.REGULAR -> Calendar
        com.talhaates.droprush.core.CareerBadge.TASKMASTER -> Checklist
        com.talhaates.droprush.core.CareerBadge.SEVEN_STARS -> Star
        com.talhaates.droprush.core.CareerBadge.PERSONAL_BEST -> Medal
        com.talhaates.droprush.core.CareerBadge.RUSH_LEGEND -> Shield
    }
}
