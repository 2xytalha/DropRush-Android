package com.talhaates.droprush.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.render.ArcadeTextures
import com.talhaates.droprush.ui.components.ArcadeIcons
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalGameLanguage = compositionLocalOf { GameLanguage.EN }
val LocalReduceMotion = compositionLocalOf { false }
val LocalClickFeedback = compositionLocalOf { {} }
val LocalLobbyPrimaryPage = compositionLocalOf { false }
val LocalLobbyAccent = compositionLocalOf { TiltFuseColors.rushBlue }

/**
 * Shared arcade visual language matching iOS TiltFuseColors 1:1.
 */
object TiltFuseColors {
    val ink = Color(0.10f, 0.16f, 0.36f)
    val mutedInk = Color(0.30f, 0.39f, 0.54f)
    val rushBlue = Color(0.05f, 0.34f, 0.77f)
    val electric = Color(0.02f, 0.65f, 0.96f)
    val rushOrange = Color(0.76f, 0.30f, 0.05f)
    val gold = Color(1.00f, 0.71f, 0.20f)
    val pink = Color(0.85f, 0.15f, 0.38f)
    val mint = Color(0.00f, 0.48f, 0.44f)
    val sky = Color(0.89f, 0.96f, 1.00f)
    val cream = Color(1.00f, 0.95f, 0.84f)
    val iris = Color(0.94f, 0.93f, 1.00f)
    val mintWash = Color(0.88f, 0.99f, 0.96f)
    val rose = Color(1.00f, 0.91f, 0.94f)
    val rim = Color(0.42f, 0.64f, 0.91f)
    val danger = Color(1.00f, 0.27f, 0.32f)
    val launchSky = Color(0xFFBBEFFF)

    val dailyInk = Color(0.32f, 0.16f, 0.68f)
    val dailyRamp = Brush.linearGradient(listOf(Color(0.46f, 0.29f, 0.85f), dailyInk))
    val blueRamp = Brush.linearGradient(listOf(Color(0.02f, 0.48f, 0.88f), rushBlue))
    val endlessMenu = Brush.linearGradient(listOf(Color(0xFF1370E0), Color(0xFF0C52BA)))
    val blitzMenu = Brush.linearGradient(listOf(Color(0xFFC54A06), Color(0xFFAB3606)))
    val goldRamp = Brush.linearGradient(listOf(Color(0xFFFFE05C), Color(0xFFFFB524)))
    val dailyMenu = Brush.linearGradient(listOf(Color(0xFF7946E0), Color(0xFF5A2AC2)))
    val springGreenRamp = Brush.linearGradient(listOf(Color(0xFF76F5A2), Color(0xFF32DA7F)))
    val roseRamp = Brush.linearGradient(listOf(Color(0xFFFFA5CA), Color(0xFFFF6DA8)))
    val turquoiseRamp = Brush.linearGradient(listOf(Color(0xFF6AF7F0), Color(0xFF24D8DF)))
    val settingsMenu = Brush.linearGradient(listOf(Color(0xFF1D74DC), Color(0xFF1254B8)))

    val canvas = Brush.linearGradient(
        listOf(Color(0.73f, 0.93f, 1.00f), sky, cream)
    )

    fun spectrum(elapsed: Double): Brush {
        val phase = 0.52 + elapsed / 96.0
        fun tone(offset: Double, sat: Float): Color {
            val h = (((phase + offset) % 1.0 + 1.0) % 1.0).toFloat() * 360f
            return Color.hsv(h, sat, 1.0f)
        }
        return Brush.linearGradient(
            listOf(tone(0.0, 0.24f), tone(0.07, 0.08f), tone(0.21, 0.19f))
        )
    }

    fun blockComposeColor(color: BlockColor): Color = Color(ArcadeTextures.blockColor(color))
}

val ArcadeFont = FontFamily.SansSerif

/**
 * Tactile 3D arcade card surface matching iOS `.arcadeCard(radius, fill, accent)`.
 */
fun Modifier.arcadeCard(
    radius: Dp = 24.dp,
    fill: Color = Color.White,
    accent: Color = TiltFuseColors.rim
): Modifier = this
    .drawBehind {
        val r = radius.toPx()
        val cr = CornerRadius(r, r)
        // Tactile bottom drop-lip
        drawRoundRect(
            color = TiltFuseColors.ink.copy(alpha = 0.22f),
            topLeft = Offset(0f, 4.dp.toPx()),
            size = size,
            cornerRadius = cr
        )
        // Main card fill
        drawRoundRect(color = fill, cornerRadius = cr)
        // Top/bottom bevel sheen
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.86f), Color.Transparent, accent.copy(alpha = 0.24f))
            ),
            cornerRadius = cr,
            style = Stroke(width = 4.dp.toPx())
        )
    }
    .clip(RoundedCornerShape(radius))
    .drawWithContent {
        drawContent()
        val r = radius.toPx()
        val inset = 2.dp.toPx()
        drawRoundRect(
            color = accent.copy(alpha = 0.48f),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.90f),
            topLeft = Offset(inset, inset),
            size = Size((size.width - inset * 2f).coerceAtLeast(0f), (size.height - inset * 2f).coerceAtLeast(0f)),
            cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f), (r - inset).coerceAtLeast(0f)),
            style = Stroke(width = 1.dp.toPx())
        )
    }

/**
 * Specular rim-only bevel matching iOS `.arcadeGloss(cornerRadius)`.
 */
fun Modifier.arcadeGloss(cornerRadius: Dp): Modifier = this.drawWithContent {
    drawContent()
    val r = cornerRadius.toPx()
    val inset = 2.dp.toPx()
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.62f), Color.Transparent, Color.Black.copy(alpha = 0.14f))
        ),
        topLeft = Offset(inset, inset),
        size = Size((size.width - inset * 2f).coerceAtLeast(0f), (size.height - inset * 2f).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f), (r - inset).coerceAtLeast(0f)),
        style = Stroke(width = 1.5.dp.toPx())
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.92f),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = 2.dp.toPx())
    )
}

/**
 * Tactile pressable arcade button with scale compression, highlight rim, click audio/haptic.
 */
@Composable
fun ArcadePressButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 18.dp,
    playFeedback: Boolean = true,
    contentDescriptionText: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val feedback = LocalClickFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.97f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "pressScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.54f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                if (playFeedback) feedback()
                onClick()
            }
            .then(
                if (contentDescriptionText != null) {
                    Modifier.semantics { contentDescription = contentDescriptionText }
                } else Modifier
            )
            .drawWithContent {
                drawContent()
                if (pressed) {
                    val r = cornerRadius.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.96f),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun BoxScope.MenuBadgeDot(visible: Boolean) {
    if (!visible) return
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = (-4).dp, y = 4.dp)
            .size(12.dp)
            .shadow(2.dp, CircleShape)
            .background(TiltFuseColors.pink, CircleShape)
            .border(2.dp, Color.White, CircleShape)
    )
}

@Composable
fun BoxScope.MenuNewPill(visible: Boolean, label: String) {
    if (!visible) return
    Text(
        text = label,
        color = Color.White,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        fontFamily = ArcadeFont,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = (-4).dp, y = (-7).dp)
            .background(TiltFuseColors.pink, RoundedCornerShape(50))
            .border(1.5.dp, Color.White, RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

@Composable
fun RushHeader(
    title: String,
    icon: ImageVector,
    accent: Color,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(23.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(3.dp, shape, ambientColor = accent.copy(alpha = 0.28f), spotColor = accent.copy(alpha = 0.28f))
            .background(Color.White, shape)
            .background(accent.copy(alpha = 0.17f), shape)
            .arcadeGloss(23.dp)
            .border(2.dp, accent.copy(alpha = 0.65f), shape)
            .padding(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(49.dp)
                    .rotate(-7f)
                    .background(
                        Brush.verticalGradient(listOf(accent.copy(alpha = 0.88f), accent)),
                        RoundedCornerShape(14.dp)
                    )
                    .arcadeGloss(14.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                color = TiltFuseColors.ink,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                fontFamily = ArcadeFont,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = TiltFuseColors.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ArcadeFont,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun MenuAction(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val accent = LocalLobbyAccent.current
    val shape = RoundedCornerShape(18.dp)
    val contentColor = if (primary) Color.White else TiltFuseColors.ink
    ArcadePressButton(
        onClick = onClick,
        enabled = enabled,
        cornerRadius = 18.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .drawBehind {
                    val r = 18.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = 0.42f),
                        topLeft = Offset(0f, 4.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(r, r)
                    )
                }
                .then(
                    if (primary) {
                        Modifier.background(TiltFuseColors.endlessMenu, shape)
                    } else {
                        Modifier
                            .background(Color.White, shape)
                            .background(accent.copy(alpha = 0.16f), shape)
                    }
                )
                .drawWithContent {
                    drawContent()
                    val r = 18.dp.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.55f), Color.Transparent, Color.Black.copy(alpha = 0.18f))
                        ),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 4.dp.toPx())
                    )
                }
                .border(
                    width = 1.8.dp,
                    color = if (primary) Color.White else accent.copy(alpha = 0.60f),
                    shape = shape
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = title,
                color = contentColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = ArcadeFont,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = if (primary) {
                    TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.22f), Offset(0f, 2f), 2f))
                } else {
                    TextStyle.Default
                }
            )
        }
    }
}

@Composable
fun RushPage(
    modifier: Modifier = Modifier,
    backTitle: String? = null,
    backIcon: ImageVector = ArcadeIcons.ChevronBack,
    onBack: (() -> Unit)? = null,
    maxWidth: Dp = 440.dp,
    showBackBar: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val isPrimaryLobby = LocalLobbyPrimaryPage.current
    val lobbyAccent = LocalLobbyAccent.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        if (showBackBar && !isPrimaryLobby && onBack != null && backTitle != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                ArcadePressButton(
                    onClick = onBack,
                    cornerRadius = 16.dp,
                    contentDescriptionText = backTitle
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .arcadeCard(16.dp, fill = TiltFuseColors.sky, accent = lobbyAccent)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = backIcon,
                            contentDescription = null,
                            tint = TiltFuseColors.ink,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = backTitle,
                            color = TiltFuseColors.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = ArcadeFont,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth(),
                content = content
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

/**
 * Lightweight glossy decorative block cube used in ArcadeSky and DailyPoster.
 */
@Composable
fun RushBlockFace(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val side = minOf(size.width, size.height).coerceAtLeast(1f)
        val r = side * 0.24f
        val cr = CornerRadius(r, r)
        drawRoundRect(color = tint, size = Size(side, side), cornerRadius = cr)
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.50f), Color.Transparent, Color.Black.copy(alpha = 0.30f))
            ),
            size = Size(side, side),
            cornerRadius = cr
        )
        val pad = side * 0.10f
        val innerSize = side - pad * 2f
        val innerR = CornerRadius(side * 0.18f, side * 0.18f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(pad, pad - side * 0.025f),
            size = Size(innerSize, innerSize),
            cornerRadius = innerR
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.50f),
            topLeft = Offset(pad, pad - side * 0.025f),
            size = Size(innerSize, innerSize),
            cornerRadius = innerR,
            style = Stroke(width = 1.dp.toPx())
        )
        // Top specular pill
        val pillW = side * 0.43f
        val pillH = maxOf(1f, side * 0.065f)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset((side - pillW) * 0.5f, side * 0.20f),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.75f),
            size = Size(side, side),
            cornerRadius = cr,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

/**
 * Renders the exact procedural block bitmap shared with GameBoardView.
 */
@Composable
fun ThemedBlockFace(
    color: BlockColor,
    theme: BlockTheme,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(color, theme) {
        ArcadeTextures.tile(color, theme).asImageBitmap()
    }
    Image(
        bitmap = imageBitmap,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

/**
 * One-shot record celebration pill with orbiting stars & spring pop matching RecordCelebration.swift.
 */
@Composable
fun RecordCelebration(
    title: String,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var revealed by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            delay(16)
            revealed = true
        }
    }
    val burstProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 850, delayMillis = 120),
        label = "recordBurst"
    )
    val badgeScale by animateFloatAsState(
        targetValue = if (revealed || reduceMotion) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow),
        label = "recordScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
    ) {
        if (!reduceMotion) {
            for (index in 0 until 10) {
                val angle = index * PI / 5.0
                val ox = (cos(angle) * 116.0 * burstProgress).dp
                val oy = (sin(angle) * 34.0 * burstProgress).dp
                Icon(
                    imageVector = if (index % 3 == 0) ArcadeIcons.Star else ArcadeIcons.Sparkle,
                    contentDescription = null,
                    tint = if (index % 2 == 0) TiltFuseColors.gold else TiltFuseColors.pink,
                    modifier = Modifier
                        .offset(x = ox, y = oy)
                        .size((10 + (index % 3) * 3).dp)
                        .alpha((1f - burstProgress) * 0.9f)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .scale(badgeScale)
                .arcadeCard(20.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.gold)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = ArcadeIcons.Trophy,
                contentDescription = null,
                tint = TiltFuseColors.rushOrange,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                color = TiltFuseColors.ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                fontFamily = ArcadeFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
