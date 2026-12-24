package com.talhaates.droprush.ui.screens

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.CollectionCopy
import com.talhaates.droprush.core.CosmeticCategory
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.Lesson
import com.talhaates.droprush.core.PlayVector
import com.talhaates.droprush.core.TiltPhysics
import com.talhaates.droprush.core.name
import com.talhaates.droprush.motion.TiltController
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.LocalReduceMotion
import com.talhaates.droprush.ui.theme.MenuAction
import com.talhaates.droprush.ui.theme.RushPage
import com.talhaates.droprush.ui.theme.ThemedBlockFace
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive 8-lesson tutorial porting iOS TutorialView.swift:
 * - Lessons 1–5: Live interactive 7×6 practice boards (tilt+drag steer, match-3,
 *   match-4 cross blast, match-5 clear, ceiling danger line).
 * - Lessons 6–8: Illustrated guide cards (Stars, Daily Missions, Cosmetics Collection).
 */
@Composable
fun TutorialScreen(
    tiltEnabled: Boolean,
    startingRound: Boolean,
    theme: BlockTheme,
    onCompleted: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    var lesson by remember { mutableStateOf(Lesson.STEER) }
    var solved by remember { mutableStateOf(false) }

    val canAdvance = !lesson.isInteractive || solved
    val isLast = lesson == Lesson.entries.last()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiltFuseColors.sky)
    ) {
        RushPage(
            backTitle = language(if (startingRound) GameText.SKIP else GameText.CLOSE),
            backIcon = ArcadeIcons.Close,
            onBack = onFinish
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = language(GameText.TUTORIAL),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                    color = TiltFuseColors.ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { heading() }
                )

                // Step progress capsules + counter
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Lesson.entries.forEach { step ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (step.index <= lesson.index) TiltFuseColors.rushBlue else Color.White
                                )
                        )
                    }
                    Text(
                        text = "${lesson.index + 1}/${Lesson.entries.size}",
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = TiltFuseColors.ink
                    )
                }

                // Instruction banner
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .arcadeCard(
                            radius = 22.dp,
                            fill = if (lesson.isInteractive && solved) TiltFuseColors.mintWash else Color.White
                        )
                        .padding(horizontal = 14.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = language(
                            lesson.message(
                                solved = if (lesson.isInteractive) solved else false,
                                tilt = tiltEnabled
                            )
                        ),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = TiltFuseColors.ink,
                        textAlign = TextAlign.Center
                    )
                }

                // Interactive Practice Board OR Guide Card
                if (lesson.isInteractive) {
                    key(lesson) {
                        PracticeBoard(
                            lesson = lesson,
                            tiltEnabled = tiltEnabled,
                            theme = theme,
                            solved = solved,
                            onSolved = { solved = true },
                            modifier = Modifier
                                .widthIn(max = 400.dp)
                                .fillMaxWidth()
                                .aspectRatio(7f / 6f)
                                .testTag("tutorial.practice.${lesson.name.lowercase()}")
                        )
                    }
                } else {
                    TutorialGuideCard(
                        lesson = lesson,
                        theme = theme,
                        modifier = Modifier
                            .widthIn(max = 400.dp)
                            .fillMaxWidth()
                    )
                }

                // Back / Continue buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val prev = Lesson.fromIndex(lesson.index - 1)
                    if (prev != null) {
                        MenuAction(
                            title = language(GameText.BACK),
                            icon = ArcadeIcons.ArrowLeft,
                            primary = false,
                            onClick = {
                                lesson = prev
                                solved = !prev.isInteractive
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    MenuAction(
                        title = language(
                            when {
                                !isLast -> GameText.CONTINUE_STEP
                                startingRound -> GameText.PLAY
                                else -> GameText.DONE
                            }
                        ),
                        icon = if (isLast) ArcadeIcons.Check else ArcadeIcons.ArrowRight,
                        primary = true,
                        enabled = canAdvance,
                        onClick = {
                            if (!canAdvance) return@MenuAction
                            val next = Lesson.fromIndex(lesson.index + 1)
                            if (next != null) {
                                lesson = next
                                solved = !next.isInteractive
                            } else {
                                onCompleted()
                                onFinish()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tutorial.next")
                    )
                }
            }
        }
    }
}

@Composable
private fun TutorialGuideCard(
    lesson: Lesson,
    theme: BlockTheme,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val accent = when (lesson) {
        Lesson.STARS -> TiltFuseColors.gold
        Lesson.MISSIONS -> TiltFuseColors.mint
        else -> TiltFuseColors.pink
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .arcadeCard(22.dp, fill = Color.White, accent = accent)
            .padding(18.dp)
    ) {
        when (lesson) {
            Lesson.STARS -> {
                Icon(
                    imageVector = ArcadeIcons.Star,
                    contentDescription = null,
                    tint = TiltFuseColors.gold,
                    modifier = Modifier.size(54.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GuidePill(
                        title = language(GameText.LOGIN_BONUS),
                        icon = ArcadeIcons.Calendar,
                        fill = TiltFuseColors.sky,
                        ink = TiltFuseColors.rushBlue,
                        modifier = Modifier.weight(1f)
                    )
                    GuidePill(
                        title = CollectionCopy.MISSIONS_TAB.text(language),
                        icon = ArcadeIcons.Checklist,
                        fill = TiltFuseColors.mintWash,
                        ink = TiltFuseColors.mint,
                        modifier = Modifier.weight(1f)
                    )
                }
                GuidePill(
                    title = language(GameText.BLOCK_THEMES),
                    icon = ArcadeIcons.Sparkle,
                    fill = TiltFuseColors.cream,
                    ink = TiltFuseColors.rushOrange,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Lesson.MISSIONS -> {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                    MissionPreviewRow(CollectionCopy.EASY.text(language), "+1", 1.0f, true)
                    MissionPreviewRow(CollectionCopy.MEDIUM.text(language), "+2", 0.7f, false)
                    MissionPreviewRow(CollectionCopy.HARD.text(language), "+3", 0.4f, false)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(TiltFuseColors.cream)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(ArcadeIcons.Gift, null, tint = TiltFuseColors.rushOrange, modifier = Modifier.size(16.dp))
                        Text(
                            text = CollectionCopy.SET_BONUS.text(language),
                            fontFamily = ArcadeFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = TiltFuseColors.rushOrange,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "+1 ★",
                            fontFamily = ArcadeFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = TiltFuseColors.rushOrange
                        )
                    }
                }
            }
            Lesson.COLLECTION -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(BlockColor.MINT, BlockColor.CORAL, BlockColor.VIOLET, BlockColor.HONEY).forEach { c ->
                            ThemedBlockFace(color = c, theme = theme, modifier = Modifier.size(44.dp))
                        }
                    }
                    val cats = CosmeticCategory.entries.chunked(2)
                    cats.forEach { rowCats ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            rowCats.forEach { cat ->
                                GuidePill(
                                    title = cat.name(language),
                                    icon = ArcadeIcons.forCategory(cat),
                                    fill = TiltFuseColors.iris,
                                    ink = TiltFuseColors.dailyInk,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
            else -> Unit
        }

        Text(
            text = language(lesson.message(solved = true, tilt = false)),
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = TiltFuseColors.mutedInk,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MissionPreviewRow(tier: String, reward: String, progress: Float, done: Boolean) {
    val tint = if (done) TiltFuseColors.mint else TiltFuseColors.rushBlue
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (done) TiltFuseColors.mintWash else TiltFuseColors.sky)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = tier,
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = tint,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$reward ★",
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = TiltFuseColors.rushOrange
            )
            if (done) {
                Spacer(Modifier.width(4.dp))
                Icon(ArcadeIcons.CheckCircle, null, tint = TiltFuseColors.mint, modifier = Modifier.size(14.dp))
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            color = tint,
            trackColor = Color.White,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )
    }
}

@Composable
private fun GuidePill(
    title: String,
    icon: ImageVector,
    fill: Color,
    ink: Color,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(fill)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(15.dp))
        Text(
            text = title,
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PracticeBoard(
    lesson: Lesson,
    tiltEnabled: Boolean,
    theme: BlockTheme,
    solved: Boolean,
    onSolved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current

    var posX by remember(lesson) { mutableFloatStateOf(lesson.start.x.toFloat()) }
    var posY by remember(lesson) { mutableFloatStateOf(lesson.start.y.toFloat()) }
    var dragging by remember(lesson) { mutableStateOf(false) }

    val tint = when (lesson) {
        Lesson.STEER -> TiltFuseColors.electric
        Lesson.THREE -> TiltFuseColors.pink
        Lesson.FOUR -> TiltFuseColors.mint
        Lesson.FIVE -> TiltFuseColors.dailyInk
        else -> TiltFuseColors.gold
    }
    val lessonColor = when (lesson) {
        Lesson.STEER -> BlockColor.BLUE
        Lesson.THREE -> BlockColor.ROSE
        Lesson.FOUR -> BlockColor.MINT
        Lesson.FIVE -> BlockColor.VIOLET
        else -> BlockColor.HONEY
    }

    // Live tilt + gravity loop for Lesson.STEER
    if (lesson == Lesson.STEER && !solved) {
        val tiltController = remember { TiltController(context) }
        DisposableEffect(tiltEnabled) {
            if (tiltEnabled) tiltController.resume()
            onDispose { tiltController.suspend() }
        }
        LaunchedEffect(lesson, solved, tiltEnabled) {
            val physics = TiltPhysics()
            while (!solved) {
                delay(20L)
                if (tiltEnabled) {
                    tiltController.update(android.view.Surface.ROTATION_0)
                    physics.update(gravityX = tiltController.gravityX, delta = 0.02)
                }
                if (!dragging) {
                    posX = (posX + (physics.tilt * 0.16).toFloat()).coerceIn(0f, 6f)
                }
                posY = (posY + 0.032f).coerceAtMost(5f)
                if (lesson.accepts(PlayVector(posX.toDouble(), posY.toDouble()))) {
                    onSolved()
                }
            }
        }
    }

    val burstProgress by animateFloatAsState(
        targetValue = if (solved) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 580, easing = EaseOut),
        label = "tutorialBurst"
    )

    val hintPulse = if (!reduceMotion && !solved) {
        val transition = rememberInfiniteTransition(label = "hintPulse")
        val value by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.55f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, easing = EaseInOut),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hintDist"
        )
        value
    } else {
        1.0f
    }

    BoxWithConstraints(
        modifier = modifier
            .arcadeCard(22.dp, fill = Color.White)
            .clip(RoundedCornerShape(22.dp))
            .pointerInput(lesson, solved) {
                if (solved) return@pointerInput
                val unitPx = (size.width / 7f).coerceAtLeast(1f)
                detectDragGestures(
                    onDragStart = { start ->
                        val cellX = start.x / unitPx - 0.5f
                        val cellY = start.y / unitPx - 0.5f
                        if (abs(cellX - posX) < 0.95f && abs(cellY - posY) < 0.95f) {
                            dragging = true
                        }
                    },
                    onDrag = { change, _ ->
                        if (!dragging || solved) return@detectDragGestures
                        change.consume()
                        val loc = change.position
                        if (lesson != Lesson.CEILING) {
                            posX = (loc.x / unitPx - 0.5f).coerceIn(0f, 6f)
                        }
                        if (lesson != Lesson.STEER) {
                            posY = (loc.y / unitPx - 0.5f).coerceIn(0f, 5f)
                        }
                        if (lesson == Lesson.CEILING &&
                            lesson.accepts(PlayVector(posX.toDouble(), posY.toDouble()))
                        ) {
                            onSolved()
                        }
                    },
                    onDragEnd = {
                        if (!dragging) return@detectDragGestures
                        dragging = false
                        if (!solved) {
                            if (lesson.accepts(PlayVector(posX.toDouble(), posY.toDouble()))) {
                                onSolved()
                            } else if (lesson != Lesson.STEER) {
                                posX = lesson.start.x.toFloat()
                                posY = lesson.start.y.toFloat()
                            }
                        }
                    },
                    onDragCancel = {
                        dragging = false
                        if (!solved && lesson != Lesson.STEER) {
                            posX = lesson.start.x.toFloat()
                            posY = lesson.start.y.toFloat()
                        }
                    }
                )
            }
    ) {
        val unitDp: Dp = (maxWidth / 7f)
        val unitPx = with(density) { unitDp.toPx() }

        // Ceiling line + hearts for Lesson.CEILING
        if (lesson == Lesson.CEILING) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .offset(y = unitDp * 0.7f)
                    .background(TiltFuseColors.pink)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = unitDp * 1.8f)
            ) {
                for (i in 0 until 5) {
                    Icon(
                        imageVector = if (solved && i == 4) ArcadeIcons.HeartOutline else ArcadeIcons.HeartFilled,
                        contentDescription = null,
                        tint = TiltFuseColors.pink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (!solved) {
            // Dashed Target Box
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tx = lesson.target.x.toFloat() * unitPx + unitPx * 0.025f
                val ty = lesson.target.y.toFloat() * unitPx + unitPx * 0.025f
                val s = unitPx * 0.95f
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(tx, ty),
                    size = Size(s, s),
                    cornerRadius = CornerRadius(unitPx * 0.22f, unitPx * 0.22f),
                    style = Stroke(
                        width = 3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )
            }

            // Neighbor blocks
            lesson.neighbors.forEach { col ->
                PracticeTile(col.toFloat(), 5f, lessonColor, theme, unitDp)
            }
            if (lesson == Lesson.FOUR || lesson == Lesson.FIVE) {
                PracticeTile(0f, 5f, BlockColor.HONEY, theme, unitDp)
                PracticeTile(6f, 5f, BlockColor.BLUE, theme, unitDp)
                PracticeTile(4f, 4f, BlockColor.HONEY, theme, unitDp)
            }
            if (lesson == Lesson.FIVE) {
                PracticeTile(0f, 4f, BlockColor.ROSE, theme, unitDp)
                PracticeTile(6f, 4f, BlockColor.MINT, theme, unitDp)
            }

            // Player controlled tile
            PracticeTile(posX, posY, lessonColor, theme, unitDp)

            // Directional Hint Arrow
            if (!dragging && (lesson != Lesson.STEER || abs(posX - 5f) > 0.65f)) {
                val right = lesson == Lesson.STEER
                val up = lesson == Lesson.CEILING
                val arrowIcon = when {
                    right -> if (posX > 5f) ArcadeIcons.ArrowLeft else ArcadeIcons.ArrowRight
                    up -> ArcadeIcons.ArrowUp
                    else -> ArcadeIcons.ArrowDown
                }
                val hintCellX = if (right) {
                    (posX + if (posX > 5f) -hintPulse else hintPulse).coerceIn(0f, 6f)
                } else {
                    3f
                }
                val hintCellY = when {
                    right -> posY
                    up -> 5f - hintPulse
                    else -> 1f + hintPulse
                }
                val iconSize = unitDp * 0.52f
                Icon(
                    imageVector = arrowIcon,
                    contentDescription = null,
                    tint = TiltFuseColors.ink,
                    modifier = Modifier
                        .offset(
                            x = unitDp * (hintCellX + 0.5f) - iconSize / 2,
                            y = unitDp * (hintCellY + 0.5f) - iconSize / 2
                        )
                        .size(iconSize)
                )
            }
        } else if (lesson == Lesson.STEER) {
            PracticeTile(lesson.target.x.toFloat(), lesson.target.y.toFloat(), lessonColor, theme, unitDp)
        } else if (lesson != Lesson.CEILING) {
            // Celebration burst + checkmark
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (!reduceMotion) {
                    if (lesson == Lesson.FOUR) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(9.dp)
                                .offset(y = unitDp * 2.5f)
                                .alpha(1f - burstProgress)
                                .background(tint, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .width(9.dp)
                                .fillMaxSize()
                                .offset(x = unitDp * 1f)
                                .alpha(1f - burstProgress)
                                .background(tint, CircleShape)
                        )
                    }
                    for (i in 0 until 12) {
                        val angle = i * Math.PI / 6.0
                        val dist = unitDp.value * 2.6f * burstProgress
                        Icon(
                            imageVector = ArcadeIcons.Sparkle,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier
                                .offset(
                                    x = (cos(angle) * dist).toFloat().dp,
                                    y = (sin(angle) * dist).toFloat().dp
                                )
                                .size(18.dp)
                                .alpha(1f - burstProgress)
                        )
                    }
                }
                Icon(
                    imageVector = ArcadeIcons.CheckCircle,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .size(unitDp * 1.4f)
                        .scale(0.5f + 0.5f * burstProgress)
                )
            }
        }
    }
}

@Composable
private fun PracticeTile(
    cellX: Float,
    cellY: Float,
    color: BlockColor,
    theme: BlockTheme,
    unitDp: Dp
) {
    val tileSize = unitDp * 0.94f
    val pad = (unitDp - tileSize) / 2f
    ThemedBlockFace(
        color = color,
        theme = theme,
        modifier = Modifier
            .offset(x = unitDp * cellX + pad, y = unitDp * cellY + pad)
            .size(tileSize)
    )
}
