package com.talhaates.droprush.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talhaates.droprush.R
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.CareerCopy
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.WeeklyCopy
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.ArcadePressButton
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.LocalReduceMotion
import com.talhaates.droprush.ui.theme.MenuBadgeDot
import com.talhaates.droprush.ui.theme.RushBlockFace
import com.talhaates.droprush.ui.theme.ThemedBlockFace
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import com.talhaates.droprush.ui.theme.arcadeGloss
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class DockDestination(@DrawableRes val drawableRes: Int, val tag: String) {
    COLLECTION(R.drawable.dock_collection, "home.collection"),
    MISSIONS(R.drawable.dock_missions, "home.missions"),
    PLAY(R.drawable.dock_play, "home.play"),
    RANKINGS(R.drawable.dock_rankings, "home.rankings"),
    CAREER(R.drawable.dock_career, "home.career");

    fun title(language: GameLanguage): String = when (this) {
        COLLECTION -> language(GameText.BLOCK_THEMES)
        PLAY -> language(GameText.PLAY)
        RANKINGS -> language(GameText.LEADERBOARDS)
        CAREER -> CareerCopy.CAREER.text(language)
        MISSIONS -> when (language) {
            GameLanguage.EN -> "Missions"
            GameLanguage.TR -> "Görevler"
            GameLanguage.ES -> "Misiones"
            GameLanguage.DE -> "Aufgaben"
            GameLanguage.FR -> "Missions"
            GameLanguage.JA -> "ミッション"
            GameLanguage.PT -> "Missões"
        }
    }
}

data class LobbyUiBadges(
    val missions: Boolean = false,
    val collection: Boolean = false,
    val weekly: Boolean = false,
    val career: Boolean = false,
    val collectionNew: Boolean = false,
    val careerNew: Boolean = false,
    val weeklyNew: Boolean = false
)

data class LobbyUiUnlocks(
    val collectionUnlocked: Boolean = true,
    val careerUnlocked: Boolean = true,
    val weeklyUnlocked: Boolean = true
)

/**
 * Full-height pastel arcade sky with clouds and 6 drifting glossy cubes matching ArcadeSky.
 */
@Composable
fun ArcadeSky(
    active: Boolean = true,
    intervalSeconds: Double = 1.0 / 24.0,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val moving = active && !reduceMotion
    var time by remember { mutableDoubleStateOf(0.0) }

    LaunchedEffect(moving, intervalSeconds) {
        if (!moving) return@LaunchedEffect
        val stepMs = (intervalSeconds * 1000.0).toLong().coerceAtLeast(16L)
        while (true) {
            delay(stepMs)
            time += stepMs / 1000.0
        }
    }

    val tints = remember {
        listOf(
            TiltFuseColors.pink,
            TiltFuseColors.dailyInk,
            TiltFuseColors.gold,
            TiltFuseColors.electric,
            Color(0.20f, 0.85f, 0.47f),
            TiltFuseColors.pink
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .background(
                Brush.verticalGradient(
                    listOf(
                        TiltFuseColors.electric.copy(alpha = 0.74f),
                        TiltFuseColors.sky,
                        TiltFuseColors.cream
                    )
                )
            )
    ) {
        val w = maxWidth
        val h = maxHeight
        val minDim = minOf(w, h)

        // 6 soft fluffy clouds
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cw = size.width
            val ch = size.height
            val m = min(cw, ch)
            for (index in 0 until 6) {
                val left = index % 2 == 0
                val side = m * (0.22f + (index % 3) * 0.045f)
                val cx = cw * (if (left) 0.07f else 0.93f)
                val cy = ch * (0.13f + (index / 2) * 0.36f)
                val cloudColor = Color.White.copy(alpha = 0.66f)
                val baseH = side * 0.25f
                drawRoundRect(
                    color = cloudColor,
                    topLeft = Offset(cx - side * 0.5f, cy - baseH * 0.5f),
                    size = Size(side, baseH),
                    cornerRadius = CornerRadius(baseH * 0.5f, baseH * 0.5f)
                )
                drawCircle(
                    color = cloudColor,
                    radius = side * 0.21f,
                    center = Offset(cx - side * 0.22f, cy - side * 0.08f)
                )
                drawCircle(
                    color = cloudColor,
                    radius = side * 0.265f,
                    center = Offset(cx + side * 0.08f, cy - side * 0.14f)
                )
            }
        }

        // 6 drifting glossy cubes with subtle vertical speed streaks
        for (index in tints.indices) {
            val left = index % 2 == 0
            val angle = time * (0.60 + index * 0.035) + index * 1.6
            val side: Dp = (w * (0.069f + (index % 3) * 0.014f)).coerceIn(24.dp, 44.dp)
            val x = w * (if (left) 0.08f else 0.92f) + (sin(angle * 0.8) * 10.0).dp - side * 0.5f
            val y = h * (0.15f + (index / 2) * 0.31f) + (cos(angle) * 17.0).dp - side * 0.5f
            val rotDeg = (if (index % 2 == 0) 18.0 else -20.0) + sin(angle) * 8.0

            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .offset(x = x, y = y)
                    .size(side)
                    .rotate(rotDeg.toFloat())
                    .alpha(0.63f)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(side * 0.15f),
                    modifier = Modifier.offset(y = -side * 0.72f)
                ) {
                    repeat(2) {
                        Box(
                            modifier = Modifier
                                .width(side * 0.055f)
                                .height(side * 0.9f)
                                .background(
                                    Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.8f))),
                                    RoundedCornerShape(50)
                                )
                        )
                    }
                }
                RushBlockFace(tint = tints[index], modifier = Modifier.size(side))
            }
        }
    }
}

/**
 * 3-block spring launch intro assembly matching TiltFuseApp.swift IntroBlocks.
 */
@Composable
fun IntroBlocks(modifier: Modifier = Modifier) {
    val reduceMotion = LocalReduceMotion.current
    var step0 by remember { mutableStateOf(reduceMotion) }
    var step1 by remember { mutableStateOf(reduceMotion) }
    var step2 by remember { mutableStateOf(reduceMotion) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            delay(40)
            step0 = true
            delay(120)
            step1 = true
            delay(140)
            step2 = true
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.height(148.dp)
    ) {
        IntroBlockTile(BlockColor.HONEY, targetX = (-32).dp, targetY = 26.dp, ready = step0)
        IntroBlockTile(BlockColor.CORAL, targetX = 32.dp, targetY = 26.dp, ready = step1)
        IntroBlockTile(BlockColor.BLUE, targetX = 0.dp, targetY = (-38).dp, ready = step2)
    }
}

@Composable
private fun IntroBlockTile(color: BlockColor, targetX: Dp, targetY: Dp, ready: Boolean) {
    val reduceMotion = LocalReduceMotion.current
    val progress by animateFloatAsState(
        targetValue = if (ready || reduceMotion) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow),
        label = "introTile"
    )
    val ox = targetX * (4f - 3f * progress)
    val oy = targetY * (4f - 3f * progress)
    val rot = (if (targetX < 0.dp) -35f else 35f) * (1f - progress)
    ThemedBlockFace(
        color = color,
        theme = BlockTheme.CLASSIC,
        modifier = Modifier
            .offset(x = ox, y = oy)
            .size(72.dp)
            .rotate(rot)
            .alpha(progress.coerceIn(0f, 1f))
    )
}

/**
 * Persistent top lobby bar with star balance pill + blue settings button.
 */
@Composable
fun LobbyTopBar(
    starBalance: Int,
    collectionUnlocked: Boolean,
    collectionBadge: Boolean,
    onOpenCollection: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .widthIn(max = 810.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        if (collectionUnlocked) {
            ArcadePressButton(
                onClick = onOpenCollection,
                cornerRadius = 16.dp,
                contentDescriptionText = "${language(GameText.BLOCK_THEMES)} ${language.number(starBalance.toLong())}",
                modifier = Modifier.testTag("home.wallet")
            ) {
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .arcadeCard(16.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.electric)
                            .padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = ArcadeIcons.Star,
                            contentDescription = null,
                            tint = TiltFuseColors.gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = language.number(starBalance.toLong()),
                            color = TiltFuseColors.ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = ArcadeFont,
                            maxLines = 1
                        )
                    }
                    MenuBadgeDot(visible = collectionBadge)
                }
            }
        }
        ArcadePressButton(
            onClick = onOpenSettings,
            cornerRadius = 16.dp,
            contentDescriptionText = language(GameText.SETTINGS),
            modifier = Modifier.testTag("home.settings")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .shadow(3.dp, RoundedCornerShape(16.dp), ambientColor = TiltFuseColors.rushBlue, spotColor = TiltFuseColors.rushBlue)
                    .background(TiltFuseColors.endlessMenu, RoundedCornerShape(16.dp))
                    .arcadeGloss(16.dp)
            ) {
                Icon(
                    imageVector = ArcadeIcons.Settings,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Five-tab golden Play dock matching iOS LobbyDock 1:1.
 */
@Composable
fun LobbyDock(
    selected: DockDestination,
    badges: LobbyUiBadges,
    unlocks: LobbyUiUnlocks,
    onSelect: (DockDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val fontScale = LocalDensity.current.fontScale
    val barHeight = if (fontScale > 1.35f) 108.dp else 86.dp

    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .padding(bottom = 6.dp)
            .height(barHeight)
    ) {
        val innerWidth = (maxWidth - 10.dp).coerceAtLeast(1.dp)
        val playWidth = innerWidth * 0.242f
        val tabWidth = (innerWidth - playWidth) / 4f

        // Bottom white/cream rounded dock tray
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(barHeight - 13.dp)
                .shadow(4.dp, RoundedCornerShape(27.dp), ambientColor = TiltFuseColors.rushBlue, spotColor = TiltFuseColors.rushBlue)
                .background(
                    Brush.verticalGradient(listOf(Color.White, TiltFuseColors.cream)),
                    RoundedCornerShape(27.dp)
                )
                .border(4.dp, TiltFuseColors.electric.copy(alpha = 0.78f), RoundedCornerShape(27.dp))
                .arcadeGloss(27.dp)
        )

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
        ) {
            for (item in DockDestination.entries) {
                val isPlay = item == DockDestination.PLAY
                val isActive = item == selected
                val isEnabled = when (item) {
                    DockDestination.COLLECTION -> unlocks.collectionUnlocked
                    DockDestination.CAREER -> unlocks.careerUnlocked || unlocks.weeklyUnlocked
                    else -> true
                }
                val hasBadge = when (item) {
                    DockDestination.COLLECTION -> badges.collection || badges.collectionNew
                    DockDestination.MISSIONS -> badges.missions
                    DockDestination.CAREER -> badges.career || badges.weekly || badges.careerNew || badges.weeklyNew
                    else -> false
                }
                val tint = when (item) {
                    DockDestination.COLLECTION -> TiltFuseColors.iris
                    DockDestination.MISSIONS, DockDestination.RANKINGS -> TiltFuseColors.cream
                    DockDestination.PLAY -> TiltFuseColors.gold
                    DockDestination.CAREER -> TiltFuseColors.mintWash
                }
                val slotWidth = if (isPlay) playWidth else tabWidth
                val iconSize = minOf(if (isPlay) 48.dp else 42.dp, slotWidth * if (isPlay) 0.61f else 0.72f)
                val radius = if (isPlay) 22.dp else 16.dp
                val labelText = item.title(language)

                ArcadePressButton(
                    onClick = { onSelect(item) },
                    enabled = isEnabled,
                    cornerRadius = radius,
                    contentDescriptionText = labelText,
                    modifier = Modifier
                        .width(slotWidth)
                        .height(if (isPlay) barHeight - 10.dp else barHeight - 25.dp)
                        .padding(horizontal = 2.dp)
                        .semantics { this.selected = isActive }
                        .testTag(item.tag)
                ) {
                    val shape = RoundedCornerShape(radius)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isPlay) {
                                    Modifier
                                        .drawBehind {
                                            val r = radius.toPx()
                                            drawRoundRect(
                                                color = TiltFuseColors.rushOrange,
                                                topLeft = Offset(0f, 4.dp.toPx()),
                                                size = size,
                                                cornerRadius = CornerRadius(r, r)
                                            )
                                        }
                                        .background(TiltFuseColors.goldRamp, shape)
                                        .border(2.dp, TiltFuseColors.rushOrange.copy(alpha = 0.56f), shape)
                                        .border(if (isActive) 3.dp else 1.5.dp, Color.White.copy(alpha = 0.85f), shape)
                                } else if (isActive) {
                                    Modifier
                                        .shadow(2.dp, shape, ambientColor = TiltFuseColors.rushBlue, spotColor = TiltFuseColors.rushBlue)
                                        .background(tint, shape)
                                        .border(2.dp, TiltFuseColors.electric.copy(alpha = 0.65f), shape)
                                        .arcadeGloss(radius)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 2.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(item.drawableRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(iconSize)
                                )
                                if (!isEnabled) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(20.dp)
                                            .background(TiltFuseColors.ink, CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = ArcadeIcons.Lock,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                                MenuBadgeDot(visible = hasBadge && isEnabled)
                            }
                            if (isActive) {
                                Text(
                                    text = labelText.uppercase(language.locale),
                                    color = TiltFuseColors.ink,
                                    fontSize = if (isPlay) 12.sp else 10.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = ArcadeFont,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Switcher pill inside the Career / Weekly progression tab.
 */
@Composable
fun ProgressHubTabs(
    weeklySelected: Boolean,
    careerUnlocked: Boolean,
    weeklyUnlocked: Boolean,
    careerBadge: Boolean,
    weeklyBadge: Boolean,
    onSelectCareer: () -> Unit,
    onSelectWeekly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .fillMaxWidth()
            .arcadeCard(24.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.electric)
            .padding(5.dp)
    ) {
        HubTabButton(
            title = CareerCopy.CAREER.text(language),
            active = !weeklySelected,
            badge = careerBadge,
            enabled = careerUnlocked,
            onClick = onSelectCareer,
            modifier = Modifier
                .weight(1f)
                .testTag("hub.career")
        )
        HubTabButton(
            title = WeeklyCopy.SHORT.text(language),
            active = weeklySelected,
            badge = weeklyBadge,
            enabled = weeklyUnlocked,
            onClick = onSelectWeekly,
            modifier = Modifier
                .weight(1f)
                .testTag("home.weekly")
        )
    }
}

@Composable
private fun HubTabButton(
    title: String,
    active: Boolean,
    badge: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ArcadePressButton(
        onClick = onClick,
        enabled = enabled,
        cornerRadius = 18.dp,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
                .then(
                    if (active) {
                        Modifier
                            .background(TiltFuseColors.endlessMenu, RoundedCornerShape(18.dp))
                            .arcadeGloss(18.dp)
                    } else Modifier
                )
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                color = if (active) Color.White else TiltFuseColors.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                fontFamily = ArcadeFont,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MenuBadgeDot(visible = badge && enabled && !active)
        }
    }
}
