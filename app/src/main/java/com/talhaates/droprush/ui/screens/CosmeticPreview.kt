package com.talhaates.droprush.ui.screens

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.BurstStyle
import com.talhaates.droprush.core.Cosmetic
import com.talhaates.droprush.core.FieldStyle
import com.talhaates.droprush.core.TrailStyle
import com.talhaates.droprush.render.CosmeticArt
import com.talhaates.droprush.ui.theme.LocalReduceMotion
import com.talhaates.droprush.ui.theme.ThemedBlockFace
import com.talhaates.droprush.ui.theme.TiltFuseColors
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Live focused cosmetic preview matching iOS CosmeticPreview.
 * Only the focused item animates; thumbnails stay static.
 */
@Composable
fun CosmeticPreview(
    item: Cosmetic,
    theme: BlockTheme,
    animateEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val animate = animateEnabled && !reduceMotion

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(TiltFuseColors.sky)
            .clipToBounds()
    ) {
        val w = maxWidth
        val h = maxHeight
        when (item) {
            is Cosmetic.Block -> BlocksPreview(
                material = item.theme,
                width = w,
                height = h,
                animate = animate
            )
            is Cosmetic.Trail -> FallingTrailPreview(
                style = item.style,
                theme = theme,
                height = h,
                animate = animate
            )
            is Cosmetic.Burst -> ExplosionBurstPreview(
                style = item.style,
                theme = theme,
                side = if (w < h) w else h,
                animate = animate
            )
            is Cosmetic.Field -> {
                val fieldBmp = remember(item.style) {
                    CosmeticArt.fieldPreview(item.style).asImageBitmap()
                }
                Image(
                    bitmap = fieldBmp,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
                BlocksPreview(
                    material = theme,
                    width = w,
                    height = h * 0.62f,
                    animate = animate
                )
            }
        }
    }
}

@Composable
private fun BlocksPreview(
    material: BlockTheme,
    width: Dp,
    height: Dp,
    animate: Boolean
) {
    val side = min(height.value * 0.75f, width.value * 0.33f).dp
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "blockPreview")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = EaseInOut),
                repeatMode = RepeatMode.Reverse
            ),
            label = "blockDrift"
        )
        value
    } else {
        0f
    }

    val colors = remember { listOf(BlockColor.CORAL, BlockColor.VIOLET, BlockColor.MINT) }
    Row(
        horizontalArrangement = Arrangement.spacedBy((-side.value * 0.04f).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        colors.forEachIndexed { index, color ->
            val rot = (index - 1) * (4f + phase * 6f)
            val yOff = if (index == 1) {
                (side.value * (0.07f - phase * 0.17f)).dp
            } else {
                (side.value * (-0.10f + phase * 0.17f)).dp
            }
            ThemedBlockFace(
                color = color,
                theme = material,
                modifier = Modifier
                    .size(side)
                    .offset(y = yOff)
                    .rotate(rot)
            )
        }
    }
}

@Composable
private fun FallingTrailPreview(
    style: TrailStyle,
    theme: BlockTheme,
    height: Dp,
    animate: Boolean
) {
    val side = min(48f, height.value * 0.44f).dp
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "trailPreview")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 950, easing = EaseInOut),
                repeatMode = RepeatMode.Reverse
            ),
            label = "trailFall"
        )
        value
    } else {
        0.5f
    }

    val ribbonBmp = remember(style) { CosmeticArt.ribbon(style).asImageBitmap() }
    val offsetY = (-(1f - phase) * height.value * 0.23f).dp

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .height(height)
            .offset(y = offsetY)
    ) {
        Image(
            bitmap = ribbonBmp,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .width((side.value * 0.44f).dp)
                .height(height)
                .offset(y = (-side.value * 0.36f).dp)
        )
        ThemedBlockFace(
            color = BlockColor.BLUE,
            theme = theme,
            modifier = Modifier.size(side)
        )
    }
}

@Composable
private fun ExplosionBurstPreview(
    style: BurstStyle,
    theme: BlockTheme,
    side: Dp,
    animate: Boolean
) {
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "burstPreview")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = EaseOut),
                repeatMode = RepeatMode.Restart
            ),
            label = "burstExpand"
        )
        value
    } else {
        0.82f
    }

    val particleBmp = remember(style) { CosmeticArt.particle(style).asImageBitmap() }
    val radius = side.value * (0.13f + phase * 0.27f)
    val particleSize = (side.value * 0.15f).dp
    val blockScale = 1f - phase * 0.28f

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(side)) {
        for (index in 0 until 8) {
            val angleRad = Math.toRadians(index * 45.0)
            val dx = (sin(angleRad) * radius).toFloat().dp
            val dy = (-cos(angleRad) * radius).toFloat().dp
            Image(
                bitmap = particleBmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(particleSize)
                    .offset(x = dx, y = dy)
                    .rotate(index * 45f + phase * 70f)
                    .alpha(1f - phase * 0.42f)
            )
        }
        ThemedBlockFace(
            color = BlockColor.CORAL,
            theme = theme,
            modifier = Modifier
                .size((side.value * 0.48f).dp)
                .scale(blockScale)
        )
    }
}
