package com.talhaates.droprush.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.talhaates.droprush.core.BlitzRound
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.BurstStyle
import com.talhaates.droprush.core.DailyResult
import com.talhaates.droprush.core.DailyRound
import com.talhaates.droprush.core.DifficultyProfile
import com.talhaates.droprush.core.FieldStyle
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.RenderBudget
import com.talhaates.droprush.core.RoundLayout
import com.talhaates.droprush.core.RoundLives
import com.talhaates.droprush.core.ScoreFactor
import com.talhaates.droprush.core.SizeF64
import com.talhaates.droprush.core.TrailStyle
import com.talhaates.droprush.core.WeeklyChallenge
import com.talhaates.droprush.core.WeeklyCopy
import com.talhaates.droprush.core.caption
import com.talhaates.droprush.core.compactTitle
import com.talhaates.droprush.core.dateLabel
import com.talhaates.droprush.core.recordLabelKey
import com.talhaates.droprush.core.rules
import com.talhaates.droprush.core.title
import com.talhaates.droprush.core.titleKey
import com.talhaates.droprush.engine.GameSimulation
import com.talhaates.droprush.render.GameBoardView
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.ArcadePressButton
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.LocalReduceMotion
import com.talhaates.droprush.ui.theme.MenuAction
import com.talhaates.droprush.ui.theme.RecordCelebration
import com.talhaates.droprush.ui.theme.RushHeader
import com.talhaates.droprush.ui.theme.RushPage
import com.talhaates.droprush.ui.theme.ThemedBlockFace
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import kotlinx.coroutines.delay
import java.util.Locale

data class GameplayHudState(
    val mode: GameMode = GameMode.ENDLESS,
    val score: Long = 0L,
    val highScore: Long = 0L,
    val recordAtStart: Long = 0L,
    val multiplier: Int = 1,
    val bestCombo: Int = 1,
    val difficulty: DifficultyProfile = DifficultyProfile.initial,
    val palette: List<BlockColor> = DifficultyProfile.initial.palette,
    val lives: Int = RoundLives.MAXIMUM,
    val seconds: Int = 0,
    val timeLeft: Int = BlitzRound.DURATION,
    val blitzFever: Int = 0,
    val blitzBonusSeconds: Double = 0.0,
    val timeBonusSerial: Int = 0,
    val dailyDrops: Int = 0,
    val dailyFinalSeconds: Int? = null,
    val dailyDateLabel: String = "",
    val weekly: WeeklyChallenge? = null,
    val nextColor: BlockColor? = BlockColor.MINT,
    val dangerSeconds: Int? = null,
    val damageSerial: Int = 0,
    val isGameOver: Boolean = false,
    val newRecord: Boolean = false,
    val dailyResult: DailyResult? = null,
    val dailyRecordBeaten: Boolean = false
) {
    val factor: ScoreFactor get() = ScoreFactor(level = difficulty.level, chain = multiplier)
    val recordFraction: Float
        get() = if (mode == GameMode.DAILY || recordAtStart <= 0L) 0f
        else (score.toDouble() / recordAtStart.toDouble()).toFloat().coerceIn(0f, 1f)
    val durationText: String
        get() = formatTime(if (mode.timed) timeLeft else seconds)

    companion object {
        fun formatTime(totalSeconds: Int): String {
            val s = totalSeconds.coerceAtLeast(0)
            return String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
        }
    }
}

/**
 * Full gameplay screen porting GameRoot's gameplay view, RoundLayout (portrait + landscape side rails),
 * live spectrum backdrop, GameBoardView, PauseOverlay, and GameOverOverlay.
 */
@Composable
fun GameplayScreen(
    simulation: GameSimulation?,
    hud: GameplayHudState,
    isPlaying: Boolean,
    isPaused: Boolean,
    blockTheme: BlockTheme,
    trailStyle: TrailStyle,
    burstStyle: BurstStyle,
    fieldStyle: FieldStyle,
    renderBudget: RenderBudget,
    musicVolume: Float,
    effectsVolume: Float,
    hapticsEnabled: Boolean,
    tiltEnabled: Boolean,
    tiltSensitivity: Int,
    recenterQueued: Boolean,
    onBeforeFrame: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit,
    onMusicChange: (Float) -> Unit,
    onEffectsChange: (Float) -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleTilt: () -> Unit,
    onSelectSensitivity: (Int) -> Unit,
    onRecenter: () -> Unit,
    dailyResultsSlot: @Composable (DailyResult) -> Unit,
    gameOverExtrasSlot: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val reduceMotion = LocalReduceMotion.current

    // Live animated pastel spectrum behind transparent playfield
    var backdropElapsed by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(isPlaying, reduceMotion, renderBudget, simulation) {
        if (!isPlaying || reduceMotion) return@LaunchedEffect
        val stepMs = (renderBudget.backdropInterval * 1000.0).toLong().coerceAtLeast(33L)
        while (true) {
            backdropElapsed = simulation?.elapsed ?: backdropElapsed
            delay(stepMs)
        }
    }

    // Damage red flash animation
    var flashTarget by remember { mutableFloatStateOf(0f) }
    val flashAlpha by animateFloatAsState(
        targetValue = flashTarget,
        animationSpec = tween(durationMillis = if (flashTarget > 0f) 40 else 280),
        label = "damageFlash"
    )
    LaunchedEffect(hud.damageSerial) {
        if (hud.damageSerial > 0) {
            flashTarget = if (reduceMotion) 0.20f else 0.43f
            delay(80)
            flashTarget = 0f
        }
    }

    // In-round new-record celebration banner
    var celebrating by remember { mutableStateOf(false) }
    LaunchedEffect(hud.newRecord) {
        if (hud.newRecord && isPlaying && hud.recordAtStart > 0L &&
            (hud.mode == GameMode.ENDLESS || hud.mode == GameMode.BLITZ)
        ) {
            celebrating = true
            delay(1050)
            celebrating = false
        } else if (!hud.newRecord) {
            celebrating = false
        }
    }

    // Blitz +5s clock pop animation
    var clockPop by remember { mutableStateOf(false) }
    val clockScale by animateFloatAsState(
        targetValue = if (clockPop) 1.12f else 1.0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "clockPop"
    )
    LaunchedEffect(hud.timeBonusSerial) {
        if (hud.mode.timed && hud.timeBonusSerial > 0 && !reduceMotion) {
            delay(380)
            clockPop = true
            delay(120)
            clockPop = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiltFuseColors.spectrum(if (reduceMotion) 0.0 else backdropElapsed))
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val layout = remember(maxWidth, maxHeight) {
                RoundLayout(SizeF64(maxWidth.value.toDouble(), maxHeight.value.toDouble()))
            }

            // 1. Hardware-accelerated Playfield (rounded 23dp frame)
            val boardShape = RoundedCornerShape(23.dp)
            Box(
                modifier = Modifier
                    .offset(x = layout.board.x.dp, y = layout.board.y.dp)
                    .size(width = layout.board.width.dp, height = layout.board.height.dp)
                    .background(Color.White.copy(alpha = 0.24f), boardShape)
                    .clip(boardShape)
            ) {
                AndroidView(
                    factory = { ctx -> GameBoardView(ctx) },
                    update = { view ->
                        view.simulation = simulation
                        view.language = language
                        view.blockTheme = blockTheme
                        view.trailStyle = trailStyle
                        view.burstStyle = burstStyle
                        view.fieldStyle = fieldStyle
                        view.reduceMotion = reduceMotion
                        view.renderBudget = renderBudget
                        view.onBeforeFrame = onBeforeFrame
                        view.setPlaying(isPlaying)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("game.board")
                )

                // New Record in-round banner
                AnimatedVisibility(
                    visible = isPlaying && celebrating && hud.dangerSeconds == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                ) {
                    RecordCelebration(title = language(GameText.NEW_RECORD))
                }

                // Overflow countdown pill
                val dangerSec = hud.dangerSeconds
                if (isPlaying && dangerSec != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .background(Color(0.81f, 0.08f, 0.19f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = ArcadeIcons.Warning,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = language(GameText.OVERFLOW, dangerSec.toString()),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = ArcadeFont
                        )
                    }
                }

                // Red damage flash border/overlay
                if (flashAlpha > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(TiltFuseColors.danger.copy(alpha = flashAlpha), boardShape)
                            .border(5.dp, TiltFuseColors.danger.copy(alpha = (flashAlpha * 2f).coerceAtMost(1f)), boardShape)
                    )
                }

                // Crisp double border rim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(2.dp, TiltFuseColors.rushBlue.copy(alpha = 0.56f), boardShape)
                        .padding(2.dp)
                        .border(1.5.dp, Color.White.copy(alpha = 0.84f), RoundedCornerShape(21.dp))
                )
            }

            // 2. Top Header (or left rail in landscape tablet)
            Box(
                modifier = Modifier
                    .offset(x = layout.header.x.dp, y = layout.header.y.dp)
                    .size(width = layout.header.width.dp, height = layout.header.height.dp)
            ) {
                RoundHeaderHud(
                    hud = hud,
                    stacked = layout.sidePanels,
                    clockScale = clockScale,
                    isPlaying = isPlaying,
                    onPause = onPause
                )
            }

            // 3. Bottom Footer (or right rail in landscape tablet)
            Box(
                modifier = Modifier
                    .offset(x = layout.footer.x.dp, y = layout.footer.y.dp)
                    .size(width = layout.footer.width.dp, height = layout.footer.height.dp)
            ) {
                RoundFooterHud(
                    hud = hud,
                    theme = blockTheme,
                    stacked = layout.sidePanels
                )
            }
        }

        // 4. Overlays: Daily Results / Game Over / Pause
        if (hud.isGameOver) {
            val dailyRes = hud.dailyResult
            if (dailyRes != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(TiltFuseColors.canvas)
                ) {
                    dailyResultsSlot(dailyRes)
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(TiltFuseColors.canvas)
                ) {
                    GameOverOverlay(
                        hud = hud,
                        onReplay = onRestart,
                        onHome = onHome,
                        extrasSlot = gameOverExtrasSlot
                    )
                }
            }
        } else if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TiltFuseColors.canvas.also { })
            ) {
                PauseOverlay(
                    hud = hud,
                    musicVolume = musicVolume,
                    effectsVolume = effectsVolume,
                    hapticsEnabled = hapticsEnabled,
                    tiltEnabled = tiltEnabled,
                    tiltSensitivity = tiltSensitivity,
                    recenterQueued = recenterQueued,
                    onResume = onResume,
                    onRestart = onRestart,
                    onHome = onHome,
                    onMusicChange = onMusicChange,
                    onEffectsChange = onEffectsChange,
                    onToggleHaptics = onToggleHaptics,
                    onToggleTilt = onToggleTilt,
                    onSelectSensitivity = onSelectSensitivity,
                    onRecenter = onRecenter
                )
            }
        }
    }
}

@Composable
private fun RoundHeaderHud(
    hud: GameplayHudState,
    stacked: Boolean,
    clockScale: Float,
    isPlaying: Boolean,
    onPause: () -> Unit
) {
    val language = LocalGameLanguage.current
    val timed = hud.mode.timed
    val expiring = timed && hud.timeLeft <= 10

    val content: @Composable () -> Unit = {
        // Score card with personal-best progress line
        val nearRecord = hud.recordFraction >= 0.85f
        Box(
            modifier = (if (stacked) Modifier.fillMaxWidth().height(72.dp) else Modifier.weightIfRow(stacked).fillMaxHeight())
                .arcadeCard(
                    18.dp,
                    fill = if (nearRecord) TiltFuseColors.cream else Color.White,
                    accent = if (nearRecord) TiltFuseColors.gold else TiltFuseColors.electric
                )
                .padding(horizontal = 6.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = ArcadeIcons.Trophy,
                        contentDescription = null,
                        tint = if (nearRecord) TiltFuseColors.rushOrange else TiltFuseColors.rushBlue,
                        modifier = Modifier.size(11.dp)
                    )
                    val topTxt = if (hud.mode != GameMode.DAILY && hud.recordAtStart > 0L) {
                        if (hud.newRecord) language(GameText.NEW_RECORD) else language.number(hud.recordAtStart)
                    } else {
                        language.caps(GameText.SCORE)
                    }
                    Text(
                        text = topTxt,
                        color = if (nearRecord) TiltFuseColors.rushOrange else TiltFuseColors.rushBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ArcadeFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = language.number(hud.score),
                    color = TiltFuseColors.ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = ArcadeFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("hud.score")
                )
            }
            if (hud.recordFraction > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .height(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(hud.recordFraction)
                            .fillMaxHeight()
                            .background(TiltFuseColors.gold, RoundedCornerShape(50))
                    )
                }
            }
        }

        // Mode & Palette indicator card
        val (indTitle, indAccent, indFill, indBorder) = when (hud.mode) {
            GameMode.WEEKLY -> Quad(WeeklyCopy.SHORT.text(language), TiltFuseColors.dailyInk, TiltFuseColors.iris, TiltFuseColors.dailyInk)
            GameMode.DAILY -> Quad(language.caps(GameText.DAILY_SHORT), TiltFuseColors.dailyInk, TiltFuseColors.iris, TiltFuseColors.dailyInk)
            GameMode.BLITZ -> Quad(language.caps(GameText.BLITZ_SHORT), TiltFuseColors.rushOrange, TiltFuseColors.cream, TiltFuseColors.gold)
            GameMode.ENDLESS -> Quad(language(GameText.LEVEL_SHORT, hud.difficulty.level.toString()), TiltFuseColors.rushBlue, TiltFuseColors.sky, TiltFuseColors.rim)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            modifier = (if (stacked) Modifier.fillMaxWidth().height(54.dp) else Modifier.width(78.dp).fillMaxHeight())
                .arcadeCard(18.dp, fill = indFill, accent = indBorder)
                .padding(horizontal = 6.dp)
        ) {
            Text(
                text = indTitle,
                color = indAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                fontFamily = ArcadeFont,
                maxLines = 1
            )
            PaletteDots(hud.palette)
        }

        // Timer / Time Left card
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = (if (stacked) Modifier.fillMaxWidth().height(54.dp) else Modifier.width(72.dp).fillMaxHeight())
                .scale(clockScale)
                .arcadeCard(
                    18.dp,
                    fill = if (expiring) TiltFuseColors.rose else Color.White,
                    accent = if (expiring) TiltFuseColors.pink else TiltFuseColors.rim
                )
                .padding(horizontal = 5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = if (timed) ArcadeIcons.Bolt else ArcadeIcons.Clock,
                    contentDescription = null,
                    tint = if (expiring) TiltFuseColors.pink else TiltFuseColors.mutedInk,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = language.caps(if (timed) GameText.LEFT else GameText.TIME),
                    color = if (expiring) TiltFuseColors.pink else TiltFuseColors.mutedInk,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ArcadeFont,
                    maxLines = 1
                )
            }
            Text(
                text = hud.durationText,
                color = if (expiring) TiltFuseColors.pink else TiltFuseColors.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = ArcadeFont,
                maxLines = 1
            )
        }

        // Pause button
        ArcadePressButton(
            onClick = onPause,
            enabled = isPlaying,
            cornerRadius = 17.dp,
            contentDescriptionText = language(GameText.PAUSE),
            modifier = Modifier
                .size(46.dp)
                .testTag("hud.pause")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(TiltFuseColors.blueRamp, RoundedCornerShape(17.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(17.dp))
            ) {
                Icon(
                    imageVector = ArcadeIcons.Pause,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    if (stacked) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            modifier = Modifier.fillMaxSize()
        ) { content() }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Re-layout cleanly using RowScope weight for score card
            val nearRecord = hud.recordFraction >= 0.85f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .arcadeCard(
                        18.dp,
                        fill = if (nearRecord) TiltFuseColors.cream else Color.White,
                        accent = if (nearRecord) TiltFuseColors.gold else TiltFuseColors.electric
                    )
                    .padding(horizontal = 6.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = ArcadeIcons.Trophy,
                            contentDescription = null,
                            tint = if (nearRecord) TiltFuseColors.rushOrange else TiltFuseColors.rushBlue,
                            modifier = Modifier.size(11.dp)
                        )
                        val topTxt = if (hud.mode != GameMode.DAILY && hud.recordAtStart > 0L) {
                            if (hud.newRecord) language(GameText.NEW_RECORD) else language.number(hud.recordAtStart)
                        } else {
                            language.caps(GameText.SCORE)
                        }
                        Text(
                            text = topTxt,
                            color = if (nearRecord) TiltFuseColors.rushOrange else TiltFuseColors.rushBlue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ArcadeFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = language.number(hud.score),
                        color = TiltFuseColors.ink,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = ArcadeFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("hud.score")
                    )
                }
                if (hud.recordFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .height(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hud.recordFraction)
                                .fillMaxHeight()
                                .background(TiltFuseColors.gold, RoundedCornerShape(50))
                        )
                    }
                }
            }

            val (indTitle, indAccent, indFill, indBorder) = when (hud.mode) {
                GameMode.WEEKLY -> Quad(WeeklyCopy.SHORT.text(language), TiltFuseColors.dailyInk, TiltFuseColors.iris, TiltFuseColors.dailyInk)
                GameMode.DAILY -> Quad(language.caps(GameText.DAILY_SHORT), TiltFuseColors.dailyInk, TiltFuseColors.iris, TiltFuseColors.dailyInk)
                GameMode.BLITZ -> Quad(language.caps(GameText.BLITZ_SHORT), TiltFuseColors.rushOrange, TiltFuseColors.cream, TiltFuseColors.gold)
                GameMode.ENDLESS -> Quad(language(GameText.LEVEL_SHORT, hud.difficulty.level.toString()), TiltFuseColors.rushBlue, TiltFuseColors.sky, TiltFuseColors.rim)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                modifier = Modifier
                    .width(78.dp)
                    .fillMaxHeight()
                    .arcadeCard(18.dp, fill = indFill, accent = indBorder)
                    .padding(horizontal = 6.dp)
            ) {
                Text(
                    text = indTitle,
                    color = indAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = ArcadeFont,
                    maxLines = 1
                )
                PaletteDots(hud.palette)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .width(72.dp)
                    .fillMaxHeight()
                    .scale(clockScale)
                    .arcadeCard(
                        18.dp,
                        fill = if (expiring) TiltFuseColors.rose else Color.White,
                        accent = if (expiring) TiltFuseColors.pink else TiltFuseColors.rim
                    )
                    .padding(horizontal = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (timed) ArcadeIcons.Bolt else ArcadeIcons.Clock,
                        contentDescription = null,
                        tint = if (expiring) TiltFuseColors.pink else TiltFuseColors.mutedInk,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = language.caps(if (timed) GameText.LEFT else GameText.TIME),
                        color = if (expiring) TiltFuseColors.pink else TiltFuseColors.mutedInk,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ArcadeFont,
                        maxLines = 1
                    )
                }
                Text(
                    text = hud.durationText,
                    color = if (expiring) TiltFuseColors.pink else TiltFuseColors.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = ArcadeFont,
                    maxLines = 1
                )
            }

            ArcadePressButton(
                onClick = onPause,
                enabled = isPlaying,
                cornerRadius = 17.dp,
                contentDescriptionText = language(GameText.PAUSE),
                modifier = Modifier
                    .size(46.dp)
                    .testTag("hud.pause")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(TiltFuseColors.blueRamp, RoundedCornerShape(17.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(17.dp))
                ) {
                    Icon(
                        imageVector = ArcadeIcons.Pause,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun Modifier.weightIfRow(stacked: Boolean): Modifier = this

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun PaletteDots(palette: List<BlockColor>) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (color in palette.take(6)) {
                Box(
                    modifier = Modifier
                        .size(7.5.dp)
                        .background(TiltFuseColors.blockComposeColor(color), CircleShape)
                        .border(0.8.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                )
            }
        }
        if (palette.size > 6) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (color in palette.drop(6)) {
                    Box(
                        modifier = Modifier
                            .size(7.5.dp)
                            .background(TiltFuseColors.blockComposeColor(color), CircleShape)
                            .border(0.8.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundFooterHud(
    hud: GameplayHudState,
    theme: BlockTheme,
    stacked: Boolean
) {
    val language = LocalGameLanguage.current
    val reduceMotion = LocalReduceMotion.current

    // Keyframe bounce on score change for Combo card
    val comboScale = remember { Animatable(1f) }
    LaunchedEffect(hud.score) {
        if (!reduceMotion && hud.score > 0L) {
            comboScale.animateTo(1.24f, tween(100))
            comboScale.animateTo(0.96f, tween(120))
            comboScale.animateTo(1.00f, tween(90))
        }
    }

    val leftWing: @Composable (Modifier) -> Unit = { mod ->
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = mod
        ) {
            when {
                hud.mode == GameMode.DAILY -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .arcadeCard(18.dp, fill = Color.White, accent = TiltFuseColors.dailyInk)
                    ) {
                        Text(language.caps(GameText.BLOCKS), color = TiltFuseColors.ink, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = ArcadeFont)
                        Text("${hud.dailyDrops} / ${DailyRound.LIMIT}", color = TiltFuseColors.dailyInk, fontSize = 16.sp, fontWeight = FontWeight.Black, fontFamily = ArcadeFont)
                    }
                    HudTargetCard(language(GameText.DAILY_BEST), language.number(hud.highScore), TiltFuseColors.iris)
                }
                hud.weekly != null -> {
                    HudTargetCard(WeeklyCopy.SHORT.text(language), hud.weekly.event.compactTitle(language), TiltFuseColors.iris)
                    HudTargetCard(WeeklyCopy.TARGET.text(language), language.number(hud.weekly.event.target), TiltFuseColors.cream)
                }
                hud.mode == GameMode.BLITZ -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .arcadeCard(18.dp, fill = TiltFuseColors.rose, accent = TiltFuseColors.pink)
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = language.caps(GameText.FEVER) + " " + language.bonus(BlitzRound.REWARD_SECONDS.toDouble()),
                            color = TiltFuseColors.ink,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ArcadeFont,
                            maxLines = 1
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (i in 0 until BlitzRound.FEVER_TARGET) {
                                val filled = i < hud.blitzFever
                                Box(
                                    modifier = Modifier
                                        .size(width = 13.dp, height = 10.dp)
                                        .background(if (filled) TiltFuseColors.pink else TiltFuseColors.rose, RoundedCornerShape(3.dp))
                                        .border(1.dp, TiltFuseColors.pink.copy(alpha = 0.34f), RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                    HudTargetCard(language(GameText.TIME_EARNED), language.bonus(hud.blitzBonusSeconds), TiltFuseColors.sky)
                }
                else -> {
                    // Endless Lives + Next Level Goal
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .arcadeCard(18.dp, fill = TiltFuseColors.rose, accent = TiltFuseColors.pink)
                            .padding(horizontal = 6.dp)
                    ) {
                        Text(language.caps(GameText.LIVES), color = TiltFuseColors.ink, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = ArcadeFont)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (i in 0 until RoundLives.MAXIMUM) {
                                val alive = i < hud.lives
                                Icon(
                                    imageVector = if (alive) ArcadeIcons.HeartFilled else ArcadeIcons.HeartOutline,
                                    contentDescription = null,
                                    tint = if (alive) TiltFuseColors.pink else TiltFuseColors.pink.copy(alpha = 0.35f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    val goal = hud.difficulty.nextGoal
                    if (goal != null) {
                        HudTargetCard(
                            language(GameText.UNTIL_LEVEL, goal.level.toString()),
                            GameplayHudState.formatTime(goal.remaining(hud.seconds)),
                            TiltFuseColors.sky
                        )
                    } else {
                        HudTargetCard(
                            language(GameText.MAX_LEVEL),
                            language(GameText.LEVEL_SHORT, hud.difficulty.level.toString()),
                            TiltFuseColors.sky
                        )
                    }
                }
            }
        }
    }

    val centerPreview: @Composable (Modifier) -> Unit = { mod ->
        val next = hud.nextColor
        val finalSec = hud.dailyFinalSeconds
        if (next != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                modifier = mod.arcadeCard(24.dp, fill = Color.White, accent = TiltFuseColors.blockComposeColor(next))
            ) {
                Text(
                    text = language.caps(GameText.NEXT),
                    color = TiltFuseColors.rushBlue,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = ArcadeFont
                )
                ThemedBlockFace(
                    color = next,
                    theme = theme,
                    modifier = Modifier.size(if (stacked) 52.dp else 39.dp)
                )
            }
        } else if (finalSec != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                modifier = mod.arcadeCard(24.dp, fill = TiltFuseColors.iris, accent = TiltFuseColors.dailyInk)
            ) {
                Icon(ArcadeIcons.FlagCheckered, null, tint = TiltFuseColors.dailyInk, modifier = Modifier.size(18.dp))
                Text(
                    text = language(GameText.SECONDS, finalSec.toString()),
                    color = TiltFuseColors.dailyInk,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = ArcadeFont
                )
            }
        } else {
            Spacer(modifier = mod)
        }
    }

    val rightWing: @Composable (Modifier) -> Unit = { mod ->
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = mod
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .arcadeCard(18.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.gold)
            ) {
                Text(language.caps(GameText.COMBO), color = TiltFuseColors.ink, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = ArcadeFont)
                Text(
                    text = hud.factor.caption(language),
                    color = if (hud.multiplier > 1) Color(0.83f, 0.26f, 0.03f) else TiltFuseColors.ink,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = ArcadeFont,
                    modifier = Modifier.graphicsLayer {
                        val s = comboScale.value
                        scaleX = s
                        scaleY = s
                        translationY = (-14f * (s - 1f)).dp.toPx()
                    }
                )
            }
            if (hud.mode != GameMode.ENDLESS) {
                HudTargetCard(language(GameText.BEST_COMBO), "×${hud.bestCombo}", TiltFuseColors.iris)
            } else {
                val goal = hud.difficulty.nextGoal
                if (goal != null) {
                    HudTargetCard(language(GameText.NEXT_FACTOR), goal.factor.caption(language), TiltFuseColors.iris)
                } else {
                    val base = ScoreFactor(level = hud.difficulty.level, chain = 1)
                    HudTargetCard(language(GameText.MAX_BASE), base.caption(language), TiltFuseColors.iris)
                }
            }
        }
    }

    if (stacked) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            modifier = Modifier.fillMaxSize()
        ) {
            leftWing(Modifier.fillMaxWidth().height(90.dp))
            centerPreview(Modifier.size(88.dp))
            rightWing(Modifier.fillMaxWidth().height(90.dp))
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            leftWing(Modifier.weight(1f).fillMaxHeight())
            centerPreview(Modifier.size(76.dp))
            rightWing(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun HudTargetCard(title: String, value: String, fill: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(37.dp)
            .arcadeCard(18.dp, fill = fill)
            .padding(horizontal = 6.dp)
    ) {
        Text(
            text = title,
            color = TiltFuseColors.ink,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = ArcadeFont,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = TiltFuseColors.ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = ArcadeFont,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PauseOverlay(
    hud: GameplayHudState,
    musicVolume: Float,
    effectsVolume: Float,
    hapticsEnabled: Boolean,
    tiltEnabled: Boolean,
    tiltSensitivity: Int,
    recenterQueued: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit,
    onMusicChange: (Float) -> Unit,
    onEffectsChange: (Float) -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleTilt: () -> Unit,
    onSelectSensitivity: (Int) -> Unit,
    onRecenter: () -> Unit
) {
    val language = LocalGameLanguage.current
    RushPage(showBackBar = false) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RushHeader(
                title = language(GameText.PAUSED),
                icon = ArcadeIcons.Pause,
                accent = TiltFuseColors.rushBlue,
                subtitle = hud.weekly?.event?.title(language) ?: language(hud.mode.titleKey)
            )
            if (hud.mode == GameMode.DAILY) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .arcadeCard(20.dp, fill = TiltFuseColors.iris, accent = TiltFuseColors.dailyInk)
                        .padding(16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${hud.dailyDateLabel} UTC", color = TiltFuseColors.dailyInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, fontFamily = ArcadeFont)
                        Text("${language(GameText.BLOCKS)} ${hud.dailyDrops} / ${DailyRound.LIMIT}", color = TiltFuseColors.dailyInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, fontFamily = ArcadeFont)
                    }
                    Text(language(GameText.DAILY_RULES), color = TiltFuseColors.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = ArcadeFont)
                }
            }
            if (hud.mode == GameMode.BLITZ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .arcadeCard(18.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.gold)
                        .padding(13.dp)
                ) {
                    Icon(ArcadeIcons.Bolt, null, tint = TiltFuseColors.rushOrange, modifier = Modifier.size(18.dp))
                    Text(language(GameText.BLITZ_RULES), color = TiltFuseColors.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = ArcadeFont)
                }
            }
            hud.weekly?.let { w ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .arcadeCard(18.dp, fill = TiltFuseColors.iris, accent = TiltFuseColors.dailyInk)
                        .padding(13.dp)
                ) {
                    Icon(ArcadeIcons.Sparkle, null, tint = TiltFuseColors.dailyInk, modifier = Modifier.size(18.dp))
                    Text(w.event.rules(language), color = TiltFuseColors.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = ArcadeFont)
                }
            }
            if (hud.mode == GameMode.ENDLESS || hud.mode == GameMode.BLITZ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .arcadeCard(18.dp, fill = TiltFuseColors.iris, accent = TiltFuseColors.rushBlue)
                        .padding(13.dp)
                ) {
                    Icon(ArcadeIcons.Sparkle, null, tint = TiltFuseColors.dailyInk, modifier = Modifier.size(18.dp))
                    Text(
                        text = language(if (hud.mode == GameMode.BLITZ) GameText.BLITZ_BONUS_RULES else GameText.ENDLESS_BONUS_RULES),
                        color = TiltFuseColors.ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = ArcadeFont
                    )
                }
            }
            MenuAction(title = language(GameText.RESUME), icon = ArcadeIcons.Play, onClick = onResume)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ResultMetricCard(
                    title = language(GameText.SCORE),
                    value = language.number(hud.score),
                    icon = ArcadeIcons.Trophy,
                    accent = TiltFuseColors.rushBlue,
                    fill = Color.White,
                    modifier = Modifier.weight(1f)
                )
                ResultMetricCard(
                    title = language(if (hud.mode.timed) GameText.TIME_LEFT else GameText.TIME),
                    value = hud.durationText,
                    icon = ArcadeIcons.Clock,
                    accent = TiltFuseColors.rushOrange,
                    fill = TiltFuseColors.cream,
                    modifier = Modifier.weight(1f)
                )
            }
            AudioLevelsCard(musicVolume, effectsVolume, onMusicChange, onEffectsChange)
            PlayOptionsCard(hapticsEnabled, onToggleHaptics)
            TiltOptionsCard(tiltEnabled, tiltSensitivity, recenterQueued, onToggleTilt, onSelectSensitivity, onRecenter)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MenuAction(language(GameText.RESTART), ArcadeIcons.Restart, primary = false, onClick = onRestart, modifier = Modifier.weight(1f))
                MenuAction(language(GameText.HOME), ArcadeIcons.Home, primary = false, onClick = onHome, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GameOverOverlay(
    hud: GameplayHudState,
    onReplay: () -> Unit,
    onHome: () -> Unit,
    extrasSlot: @Composable () -> Unit
) {
    val language = LocalGameLanguage.current
    val timed = hud.mode.timed
    val title = when {
        timed && hud.dangerSeconds == 0 -> language(GameText.BOARD_FULL)
        timed -> language(GameText.TIME_UP)
        else -> language(GameText.GAME_OVER)
    }
    RushPage(showBackBar = false) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RushHeader(
                title = title,
                icon = if (timed) ArcadeIcons.FlagCheckered else ArcadeIcons.HeartSlash,
                accent = if (timed) TiltFuseColors.rushOrange else TiltFuseColors.pink,
                subtitle = hud.weekly?.event?.title(language) ?: language(hud.mode.titleKey)
            )
            // Score panel
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TiltFuseColors.blueRamp, RoundedCornerShape(26.dp))
                    .border(2.dp, Color.White, RoundedCornerShape(26.dp))
                    .padding(18.dp)
            ) {
                Text(language.caps(GameText.FINAL_SCORE), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, fontFamily = ArcadeFont)
                Text(
                    text = language.number(hud.score),
                    color = Color.White,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = ArcadeFont,
                    maxLines = 1
                )
            }
            if (hud.newRecord) {
                RecordCelebration(title = language(GameText.NEW_RECORD))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ResultMetricCard(
                    title = language(hud.mode.recordLabelKey),
                    value = language.number(hud.highScore),
                    icon = ArcadeIcons.Trophy,
                    accent = TiltFuseColors.rushBlue,
                    fill = Color.White,
                    modifier = Modifier.weight(1f)
                )
                ResultMetricCard(
                    title = language(GameText.BEST_COMBO),
                    value = "×${hud.bestCombo}",
                    icon = ArcadeIcons.Bolt,
                    accent = TiltFuseColors.rushOrange,
                    fill = TiltFuseColors.cream,
                    modifier = Modifier.weight(1f)
                )
            }
            if (hud.mode == GameMode.BLITZ) {
                ResultMetricCard(
                    title = language(GameText.TIME_EARNED),
                    value = language.bonus(hud.blitzBonusSeconds),
                    icon = ArcadeIcons.Flame,
                    accent = TiltFuseColors.pink,
                    fill = TiltFuseColors.rose,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            MenuAction(language(GameText.REPLAY), ArcadeIcons.Restart, onClick = onReplay)
            extrasSlot()
            MenuAction(language(GameText.HOME), ArcadeIcons.Home, primary = false, onClick = onHome)
        }
    }
}

@Composable
fun ResultMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    fill: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .arcadeCard(20.dp, fill = fill, accent = accent)
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(13.dp))
            Text(
                text = title,
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ArcadeFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            color = TiltFuseColors.ink,
            fontSize = 21.sp,
            fontWeight = FontWeight.Black,
            fontFamily = ArcadeFont,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
