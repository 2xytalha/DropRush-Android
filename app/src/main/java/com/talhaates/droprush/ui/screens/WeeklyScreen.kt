package com.talhaates.droprush.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talhaates.droprush.core.CollectionProgress
import com.talhaates.droprush.core.Cosmetic
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.WeeklyChallenge
import com.talhaates.droprush.core.WeeklyCopy
import com.talhaates.droprush.core.WeeklyTier
import com.talhaates.droprush.core.copy
import com.talhaates.droprush.core.name
import com.talhaates.droprush.core.rules
import com.talhaates.droprush.core.title
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.MenuAction
import com.talhaates.droprush.ui.theme.RushHeader
import com.talhaates.droprush.ui.theme.RushPage
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import kotlinx.coroutines.delay
import java.time.Instant
import java.util.Locale

/**
 * Weekly Event detail screen porting iOS WeeklyView.swift:
 * Live 1-second UTC countdown, event rules card, animated reward preview,
 * Bronze/Silver/Gold tier ladder with repeat-gold +5★ support, Play & Rankings actions.
 */
@Composable
fun WeeklyScreen(
    collection: CollectionProgress,
    weeklyBestProvider: (WeeklyChallenge) -> Long,
    hubTabs: @Composable () -> Unit,
    onStart: () -> Unit,
    onOpenRankings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            now = Instant.now()
        }
    }

    val challenge = remember(now.epochSecond / 60L) { WeeklyChallenge(now) }
    val event = challenge.event
    val secondsLeft = challenge.secondsRemaining(now)

    RushPage(
        backTitle = language(GameText.HOME),
        onBack = onClose,
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RushHeader(
                title = event.title(language),
                icon = ArcadeIcons.forWeeklyEvent(event),
                accent = TiltFuseColors.rushOrange,
                subtitle = WeeklyCopy.TITLE.text(language)
            )
            hubTabs()

            // Purple gradient hero rules + countdown card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(TiltFuseColors.dailyMenu)
                    .border(2.dp, Color.White, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                WeeklyCountdownBlock(seconds = secondsLeft)
                if (!challenge.ranked) {
                    Text(
                        text = WeeklyCopy.PREVIEW.text(language),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = event.rules(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = WeeklyCopy.CONDITIONS.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }

            WeeklyRewardCard(
                challenge = challenge,
                collection = collection,
                best = weeklyBestProvider(challenge)
            )

            MenuAction(
                title = WeeklyCopy.PLAY.text(language),
                icon = ArcadeIcons.Play,
                primary = true,
                onClick = {
                    if (challenge.isCurrent(Instant.now())) onStart()
                }
            )
            MenuAction(
                title = language(GameText.LEADERBOARDS),
                icon = ArcadeIcons.Trophy,
                primary = false,
                enabled = challenge.ranked,
                onClick = onOpenRankings
            )
        }
    }
}

@Composable
private fun WeeklyCountdownBlock(seconds: Int) {
    val language = LocalGameLanguage.current
    val days = seconds / 86_400
    val clock = String.format(
        Locale.US,
        "%02d:%02d:%02d",
        (seconds / 3_600) % 24,
        (seconds / 60) % 60,
        seconds % 60
    )
    val prefix = if (days > 0) "$days${WeeklyCopy.DAYS.text(language)} " else ""

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = WeeklyCopy.COUNTDOWN.text(language),
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.9f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = ArcadeIcons.Clock,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = prefix + clock,
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun WeeklyRewardCard(
    challenge: WeeklyChallenge,
    collection: CollectionProgress,
    best: Long
) {
    val language = LocalGameLanguage.current
    val item = Cosmetic.weekly(challenge.event.rawValue)
    val owned = collection.owns(item)
    val target = challenge.event.target
    val claimed = collection.weeklyTier(challenge)
    val repeatGold = collection.weeklyGoldIsRepeat(challenge)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .arcadeCard(22.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.gold)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CosmeticPreview(
                item = item,
                theme = collection.theme,
                modifier = Modifier
                    .width(94.dp)
                    .height(86.dp)
                    .clip(RoundedCornerShape(15.dp))
            )
            Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = (if (owned) WeeklyCopy.UNLOCKED else WeeklyCopy.REWARD).text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (owned) TiltFuseColors.mint else TiltFuseColors.rushOrange
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (owned) ArcadeIcons.CheckCircle else ArcadeIcons.forCategory(item.category),
                        contentDescription = null,
                        tint = if (owned) TiltFuseColors.mint else TiltFuseColors.ink,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = item.name(language),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        color = TiltFuseColors.ink
                    )
                }
            }
        }

        HorizontalDivider(color = TiltFuseColors.gold.copy(alpha = 0.45f))

        Text(
            text = WeeklyCopy.TIERS.text(language),
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            color = TiltFuseColors.ink
        )

        WeeklyTier.entries.forEach { tier ->
            val earned = (claimed?.rawValue ?: 0) >= tier.rawValue
            val accent = if (earned) TiltFuseColors.mint else TiltFuseColors.rushOrange
            val tierTarget = tier.target(challenge.event)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.65f))
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = if (earned) ArcadeIcons.CheckCircle else ArcadeIcons.forWeeklyTier(tier),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = tier.copy.text(language),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = TiltFuseColors.ink
                    )
                    Text(
                        text = language.number(tierTarget),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = TiltFuseColors.mutedInk
                    )
                }
                if (tier == WeeklyTier.GOLD && !repeatGold) {
                    Text(
                        text = item.name(language),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TiltFuseColors.ink,
                        textAlign = TextAlign.End
                    )
                } else {
                    val stars = when (tier) {
                        WeeklyTier.BRONZE -> "+1"
                        WeeklyTier.SILVER -> "+2"
                        WeeklyTier.GOLD -> "+5"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = stars,
                            fontFamily = ArcadeFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = TiltFuseColors.rushOrange
                        )
                        Icon(
                            imageVector = ArcadeIcons.Star,
                            contentDescription = null,
                            tint = TiltFuseColors.rushOrange,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { (best.coerceIn(0L, target).toDouble() / target.coerceAtLeast(1L).toDouble()).toFloat() },
            color = if (claimed == WeeklyTier.GOLD) TiltFuseColors.mint else TiltFuseColors.rushOrange,
            trackColor = Color.White,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        )

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = language(GameText.WEEKLY_BEST),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = TiltFuseColors.mutedInk,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = language.number(best),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                color = TiltFuseColors.ink
            )
        }
    }
}

/**
 * Post-round weekly tier summary shown inside GameOver overlay.
 */
@Composable
fun WeeklyResultCard(
    challenge: WeeklyChallenge,
    score: Long,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val event = challenge.event
    val now = Instant.now()
    val reached = challenge.tier(score, now)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .arcadeCard(18.dp, fill = TiltFuseColors.iris, accent = TiltFuseColors.dailyInk)
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = ArcadeIcons.forWeeklyEvent(event),
                contentDescription = null,
                tint = TiltFuseColors.dailyInk,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = event.title(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = TiltFuseColors.dailyInk
            )
        }

        when {
            !challenge.isCurrent(now) -> Text(
                text = WeeklyCopy.ENDED.text(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = TiltFuseColors.ink,
                textAlign = TextAlign.Center
            )
            reached != null -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = ArcadeIcons.forWeeklyTier(reached),
                    contentDescription = null,
                    tint = TiltFuseColors.mint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = reached.copy.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = TiltFuseColors.mint
                )
            }
            else -> {
                val bronzeTarget = WeeklyTier.BRONZE.target(event)
                Text(
                    text = "${WeeklyTier.BRONZE.copy.text(language)} · ${language.number(bronzeTarget)}",
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TiltFuseColors.ink
                )
                LinearProgressIndicator(
                    progress = { (score.coerceAtLeast(0L).toDouble() / bronzeTarget.coerceAtLeast(1L).toDouble()).toFloat().coerceIn(0f, 1f) },
                    color = TiltFuseColors.dailyInk,
                    trackColor = Color.White,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                )
            }
        }
    }
}
