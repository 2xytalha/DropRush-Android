package com.talhaates.droprush.core

import kotlin.math.max
import kotlin.math.min

data class SizeF64(val width: Double, val height: Double)

data class RectF64(
    val x: Double,
    val y: Double,
    val width: Double,
    val height: Double
) {
    val minX: Double get() = x
    val minY: Double get() = y
    val maxX: Double get() = x + width
    val maxY: Double get() = y + height
}

/**
 * A window can change shape during a round. Only presentation coordinates
 * change. The board, gravity calibration and hit tests all use 360 × 640.
 */
class RoundLayout(size: SizeF64) {
    val board: RectF64
    val header: RectF64
    val footer: RectF64
    val scale: Double
    val sidePanels: Boolean

    init {
        val width = max(0.0, size.width)
        val height = max(0.0, size.height)
        val ratio = SCENE_SIZE.width / SCENE_SIZE.height
        sidePanels = width >= 540.0 && width > height
        if (sidePanels) {
            val gap = min(32.0, width * 0.024)
            val factor = max(0.1, min(min(1.48, max(1.0, width / 870.0)), (height - 16.0) / 300.0))
            val rail = 126.0 * factor
            val boardWidth = max(0.0, min((height - 16.0) * ratio, width - 2.0 * rail - 4.0 * gap))
            val left = (width - boardWidth) / 2.0
            scale = factor
            board = RectF64(
                x = left,
                y = (height - boardWidth / ratio) / 2.0,
                width = boardWidth,
                height = boardWidth / ratio
            )
            header = RectF64(
                x = left - gap - rail,
                y = (height - 300.0 * factor) / 2.0,
                width = rail,
                height = 300.0 * factor
            )
            footer = RectF64(
                x = width - left + gap,
                y = (height - 300.0 * factor) / 2.0,
                width = rail,
                height = 300.0 * factor
            )
        } else {
            val space = max(0.0, width - if (width < 350.0) 8.0 else 20.0)
            val factor = max(
                0.1,
                min(min(1.42, max(1.0, width / 555.0)), min(space / 310.0, height / 410.0))
            )
            val gap = (if (height < 680.0) 6.0 else 8.0) * factor
            val top = 48.0 * factor
            val bottom = (if (height < 680.0) 84.0 else 90.0) * factor
            val room = max(0.0, height - top - bottom - 2.0 * gap - 8.0)
            val boardWidth = min(space, room * ratio)
            val panel = min(space, max(340.0 * factor, boardWidth))
            scale = factor
            header = RectF64(x = (width - panel) / 2.0, y = 4.0, width = panel, height = top)
            board = RectF64(
                x = (width - boardWidth) / 2.0,
                y = 4.0 + top + gap,
                width = boardWidth,
                height = boardWidth / ratio
            )
            footer = RectF64(
                x = (width - panel) / 2.0,
                y = height - 4.0 - bottom,
                width = panel,
                height = bottom
            )
        }
    }

    companion object {
        val SCENE_SIZE = SizeF64(360.0, 640.0)
    }
}
