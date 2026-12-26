package com.talhaates.droprush.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talhaates.droprush.R
import com.talhaates.droprush.core.BlitzRound
import com.talhaates.droprush.core.CareerCopy
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.WeeklyChallenge
import com.talhaates.droprush.core.WeeklyCopy
import com.talhaates.droprush.core.title
import com.talhaates.droprush.core.titleKey
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.ArcadePressButton
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.MenuBadgeDot
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import com.talhaates.droprush.ui.theme.arcadeGloss
import java.time.Instant

data class ModeRecordsUi(
    val endlessBest: Long = 0L,
    val blitzBest: Long = 0L,
    val dailyBest: Long = 0L
)

enum class UnlockAnnouncementKind { COLLECTION, CAREER_AND_WEEKLY }

/**
 * DropRush! Main Play Lobby featuring the official DropRushWordmark,
 * illustrated ModeStack with tilted Blitz (+5°) / Daily (-5°) / Endless base buttons,
 * expandable Endless Resume/New drawer, progressive unlock banner, and accessible
 * stacked mode cards for large font scales.
 */
@Composable
fun MainMenuScreen(
    introFinished: Boolean,
    hasSavedEndless: Boolean,
    records: ModeRecordsUi,
    pendingAnnouncement: UnlockAnnouncementKind?,
    onDismissAnnouncement: (UnlockAnnouncementKind) -> Unit,
    onStartMode: (GameMode) -> Unit,
    onResumeEndless: () -> Unit,
    weeklyUnlocked: Boolean = false,
    weeklyBadge: Boolean = false,
    onOpenWeekly: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val fontScale = LocalDensity.current.fontScale
    val isLargeFont = fontScale >= 1.45f
    var endlessExpanded by remember { mutableStateOf(false) }

    if (!introFinished) {
        LaunchIntroOverlay(modifier = modifier)
        return
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(endlessExpanded) {
        if (endlessExpanded) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight * 1.25f && maxWidth > 610.dp && !isLargeFont
        // Restore original artwork proportions. Only an expanded saved game gets
        // a small viewport-dependent height adjustment (matching iOS ffbabbe).
        val availWidth = maxWidth * (if (wide) 0.49f else 0.98f)
        val originalSide = minOf(
            availWidth,
            maxOf(minOf(availWidth, 305.dp), maxHeight * (if (wide) 0.94f else 0.68f)),
            570.dp
        )
        val optionsVisible = hasSavedEndless && endlessExpanded && !isLargeFont
        val expandedFit = maxOf(
            minOf(availWidth, 270.dp),
            (maxHeight - 62.dp) / (if (wide) 1.0f else 1.47f)
        )
        val side = if (optionsVisible) minOf(originalSide, expandedFit) else originalSide

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 8.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxWidth()
            ) {
                if (pendingAnnouncement != null) {
                    UnlockAnnouncementCard(
                        kind = pendingAnnouncement,
                        onDismiss = { onDismissAnnouncement(pendingAnnouncement) },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                if (wide) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DropRushWordmark(
                            modifier = Modifier
                                .width(side * 0.96f)
                                .height(side * 0.47f)
                        )
                        ModeStackSelector(
                            side = side,
                            isLargeFont = false,
                            records = records,
                            hasSavedEndless = hasSavedEndless,
                            endlessExpanded = endlessExpanded,
                            weeklyUnlocked = weeklyUnlocked,
                            weeklyBadge = weeklyBadge,
                            onToggleEndless = { endlessExpanded = !endlessExpanded },
                            onStartMode = onStartMode,
                            onResumeEndless = onResumeEndless,
                            onOpenWeekly = onOpenWeekly,
                            onOpenSettings = onOpenSettings,
                            modifier = Modifier.width(side)
                        )
                    }
                } else {
                    DropRushWordmark(
                        modifier = Modifier
                            .width(side * 0.96f)
                            .height(side * 0.47f)
                    )
                    ModeStackSelector(
                        side = side,
                        isLargeFont = isLargeFont,
                        records = records,
                        hasSavedEndless = hasSavedEndless,
                        endlessExpanded = endlessExpanded,
                        weeklyUnlocked = weeklyUnlocked,
                        weeklyBadge = weeklyBadge,
                        onToggleEndless = { endlessExpanded = !endlessExpanded },
                        onStartMode = onStartMode,
                        onResumeEndless = onResumeEndless,
                        onOpenWeekly = onOpenWeekly,
                        onOpenSettings = onOpenSettings,
                        modifier = if (isLargeFont) Modifier.fillMaxWidth() else Modifier.width(side)
                    )
                }
            }
        }
    }
}

@Composable
private fun DropRushWordmark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.drop_rush_wordmark),
        contentDescription = "DropRush!",
        contentScale = ContentScale.Fit,
        modifier = modifier.semantics { heading() }
    )
}

@Composable
private fun UnlockAnnouncementCard(
    kind: UnlockAnnouncementKind,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val isCollection = kind == UnlockAnnouncementKind.COLLECTION
    val title = if (isCollection) {
        language(GameText.NEW_BADGE) + " · " + language(GameText.BLOCK_THEMES)
    } else {
        language(GameText.NEW_BADGE) + " · " + CareerCopy.CAREER.text(language) + " & " + WeeklyCopy.SHORT.text(language)
    }
    val detail = language(
        if (isCollection) GameText.UNLOCK_COLLECTION_INTRO else GameText.UNLOCK_CAREER_WEEKLY_INTRO
    )
    val ramp = if (isCollection) TiltFuseColors.roseRamp else TiltFuseColors.dailyMenu
    val accent = if (isCollection) TiltFuseColors.pink else TiltFuseColors.dailyInk

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .arcadeCard(20.dp, fill = Color.White, accent = accent)
            .padding(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .background(ramp, RoundedCornerShape(14.dp))
                .arcadeGloss(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White, RoundedCornerShape(10.dp))
            ) {
                Icon(
                    imageVector = if (isCollection) ArcadeIcons.Sparkle else ArcadeIcons.Star,
                    contentDescription = null,
                    tint = TiltFuseColors.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TiltFuseColors.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                fontFamily = ArcadeFont
            )
            Text(
                text = detail,
                color = TiltFuseColors.mutedInk,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = ArcadeFont
            )
        }
        ArcadePressButton(
            onClick = onDismiss,
            cornerRadius = 22.dp
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .background(TiltFuseColors.sky, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    text = language(GameText.DONE),
                    color = TiltFuseColors.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = ArcadeFont
                )
            }
        }
    }
}

@Composable
private fun ModeStackSelector(
    side: Dp,
    isLargeFont: Boolean,
    records: ModeRecordsUi,
    hasSavedEndless: Boolean,
    endlessExpanded: Boolean,
    weeklyUnlocked: Boolean,
    weeklyBadge: Boolean,
    onToggleEndless: () -> Unit,
    onStartMode: (GameMode) -> Unit,
    onResumeEndless: () -> Unit,
    onOpenWeekly: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        if (isLargeFont) {
            HomeUtilitiesBar(
                weeklyUnlocked = weeklyUnlocked,
                weeklyBadge = weeklyBadge,
                onOpenSettings = onOpenSettings,
                onOpenWeekly = onOpenWeekly
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                ArcadeModeButton(
                    mode = GameMode.BLITZ,
                    side = side,
                    record = records.blitzBest,
                    large = true,
                    hasSave = false,
                    expanded = false,
                    onClick = { onStartMode(GameMode.BLITZ) }
                )
                ArcadeModeButton(
                    mode = GameMode.DAILY,
                    side = side,
                    record = records.dailyBest,
                    large = true,
                    hasSave = false,
                    expanded = false,
                    onClick = { onStartMode(GameMode.DAILY) }
                )
                ArcadeModeButton(
                    mode = GameMode.ENDLESS,
                    side = side,
                    record = records.endlessBest,
                    large = true,
                    hasSave = hasSavedEndless,
                    expanded = endlessExpanded,
                    onClick = { if (hasSavedEndless) onToggleEndless() else onStartMode(GameMode.ENDLESS) }
                )
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(side)
            ) {
                Image(
                    painter = painterResource(R.drawable.mode_stack),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                // Blitz top-left tilted +5°
                ArcadeModeButton(
                    mode = GameMode.BLITZ,
                    side = side,
                    record = records.blitzBest,
                    large = false,
                    hasSave = false,
                    expanded = false,
                    onClick = { onStartMode(GameMode.BLITZ) },
                    modifier = Modifier.offset(x = -side * 0.196f, y = -side * 0.09f)
                )
                // Daily top-right tilted -5°
                ArcadeModeButton(
                    mode = GameMode.DAILY,
                    side = side,
                    record = records.dailyBest,
                    large = false,
                    hasSave = false,
                    expanded = false,
                    onClick = { onStartMode(GameMode.DAILY) },
                    modifier = Modifier.offset(x = side * 0.19f, y = -side * 0.09f)
                )
                // Endless bottom base block
                ArcadeModeButton(
                    mode = GameMode.ENDLESS,
                    side = side,
                    record = records.endlessBest,
                    large = false,
                    hasSave = hasSavedEndless,
                    expanded = endlessExpanded,
                    onClick = { if (hasSavedEndless) onToggleEndless() else onStartMode(GameMode.ENDLESS) },
                    modifier = Modifier.offset(x = 0.dp, y = side * 0.208f)
                )
                // Top-left Settings + Top-right Weekly Event reminder buttons
                HomeUtilitiesBar(
                    weeklyUnlocked = weeklyUnlocked,
                    weeklyBadge = weeklyBadge,
                    onOpenSettings = onOpenSettings,
                    onOpenWeekly = onOpenWeekly,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }

        AnimatedVisibility(visible = hasSavedEndless && endlessExpanded) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 4.dp)
            ) {
                SaveDrawerAction(
                    title = language(GameText.RESUME),
                    icon = ArcadeIcons.Play,
                    onClick = onResumeEndless,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home.endless.resume")
                )
                SaveDrawerAction(
                    title = language(GameText.NEW_GAME),
                    icon = ArcadeIcons.Plus,
                    onClick = { onStartMode(GameMode.ENDLESS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home.endless.new")
                )
            }
        }
    }
}

@Composable
private fun HomeUtilitiesBar(
    weeklyUnlocked: Boolean,
    weeklyBadge: Boolean,
    onOpenSettings: () -> Unit,
    onOpenWeekly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val challenge = remember { WeeklyChallenge(Instant.now()) }
    Row(
        verticalAlignment = Alignment.Top,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 4.dp)
    ) {
        ArcadePressButton(
            onClick = onOpenSettings,
            cornerRadius = 15.dp,
            contentDescriptionText = language(GameText.SETTINGS),
            modifier = Modifier.testTag("home.settings")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .arcadeCard(15.dp, fill = TiltFuseColors.sky, accent = TiltFuseColors.electric)
            ) {
                Icon(
                    imageVector = ArcadeIcons.Settings,
                    contentDescription = null,
                    tint = TiltFuseColors.rushBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        if (weeklyUnlocked) {
            ArcadePressButton(
                onClick = onOpenWeekly,
                cornerRadius = 15.dp,
                contentDescriptionText = "${WeeklyCopy.TITLE.text(language)} ${challenge.event.title(language)}",
                modifier = Modifier.testTag("home.weekly.reminder")
            ) {
                Box {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 58.dp, minHeight = 52.dp)
                            .background(TiltFuseColors.goldRamp, RoundedCornerShape(15.dp))
                            .arcadeGloss(15.dp)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = ArcadeIcons.Trophy,
                            contentDescription = null,
                            tint = TiltFuseColors.rushOrange,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = WeeklyCopy.SHORT.text(language),
                            color = TiltFuseColors.ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = ArcadeFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MenuBadgeDot(visible = weeklyBadge)
                }
            }
        }
    }
}

@Composable
private fun SaveDrawerAction(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ArcadePressButton(
        onClick = onClick,
        cornerRadius = 15.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .arcadeCard(15.dp, fill = Color.White, accent = TiltFuseColors.rushBlue)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TiltFuseColors.ink,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                color = TiltFuseColors.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = ArcadeFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArcadeModeButton(
    mode: GameMode,
    side: Dp,
    record: Long,
    large: Boolean,
    hasSave: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val endless = mode == GameMode.ENDLESS
    val title = when (mode) {
        GameMode.BLITZ -> language(GameText.BLITZ_SHORT)
        GameMode.ENDLESS -> endlessShortTitle(language)
        GameMode.DAILY, GameMode.WEEKLY -> language(GameText.DAILY_SHORT)
    }
    val ramp: Brush = when (mode) {
        GameMode.ENDLESS -> TiltFuseColors.endlessMenu
        GameMode.BLITZ -> TiltFuseColors.blitzMenu
        GameMode.DAILY, GameMode.WEEKLY -> TiltFuseColors.dailyMenu
    }
    val icon: ImageVector = when (mode) {
        GameMode.ENDLESS -> ArcadeIcons.Infinity
        GameMode.BLITZ -> ArcadeIcons.Bolt
        GameMode.DAILY, GameMode.WEEKLY -> ArcadeIcons.Calendar
    }
    val radius = minOf(34.dp, side * 0.065f)
    val rotationDeg = if (large || endless) 0f else if (mode == GameMode.BLITZ) 5f else -5f
    val buttonSizeMod = if (large) {
        Modifier.fillMaxWidth()
    } else {
        Modifier.size(
            width = side * (if (endless) 0.695f else 0.373f),
            height = side * (if (endless) 0.222f else 0.317f)
        )
    }

    ArcadePressButton(
        onClick = onClick,
        cornerRadius = radius,
        contentDescriptionText = language(mode.titleKey),
        modifier = modifier
            .then(buttonSizeMod)
            .testTag("home.mode.${mode.name.lowercase()}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (large) 6.dp else if (endless) 0.dp else 2.dp, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (large) {
                        Modifier
                            .background(ramp, RoundedCornerShape(radius))
                            .arcadeGloss(radius)
                            .padding(14.dp)
                    } else {
                        Modifier
                            .widthIn(max = side * (if (endless) 0.63f else 0.31f))
                            .rotate(rotationDeg)
                            .padding(horizontal = 3.dp, vertical = if (endless) 1.dp else 3.dp)
                    }
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (mode == GameMode.BLITZ) TiltFuseColors.gold else Color.White,
                modifier = Modifier.size(
                    minOf(42.dp, side * (if (endless) 0.062f else 0.092f))
                )
            )
            val titleSizeSp = if (large) 24f else side.value * (if (endless) 0.066f else 0.064f)
            Text(
                text = title.uppercase(language.locale),
                color = Color.White,
                fontSize = titleSizeSp.sp,
                lineHeight = (titleSizeSp * 1.06f).sp,
                fontWeight = FontWeight.Black,
                fontFamily = ArcadeFont,
                maxLines = if (large) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 2f), 3f))
            )
            if (mode == GameMode.BLITZ) {
                Text(
                    text = language(GameText.SECONDS, BlitzRound.DURATION.toString()),
                    color = Color.White,
                    fontSize = if (large) 15.sp else (side.value * 0.039f).sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = ArcadeFont,
                    modifier = Modifier
                        .background(TiltFuseColors.blitzMenu, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 1.dp)
                )
            }
            if (record > 0L || hasSave) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .background(ramp, RoundedCornerShape(50))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    if (hasSave) {
                        Icon(
                            imageVector = if (expanded) ArcadeIcons.ChevronUp else ArcadeIcons.ChevronDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = language(GameText.RESUME),
                            color = Color.White,
                            fontSize = if (large) 13.sp else minOf(13f, side.value * 0.032f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = ArcadeFont,
                            maxLines = 1
                        )
                    }
                    if (record > 0L) {
                        Icon(
                            imageVector = ArcadeIcons.Trophy,
                            contentDescription = null,
                            tint = TiltFuseColors.gold,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = language.number(record),
                            color = Color.White,
                            fontSize = if (large) 13.sp else minOf(13f, side.value * 0.032f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = ArcadeFont,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun endlessShortTitle(language: GameLanguage): String = when (language) {
    GameLanguage.EN -> "Endless"
    GameLanguage.TR -> "Sınırsız"
    GameLanguage.ES, GameLanguage.PT -> "Infinito"
    GameLanguage.DE -> "Endlos"
    GameLanguage.FR -> "Infini"
    GameLanguage.JA -> "エンドレス"
}
