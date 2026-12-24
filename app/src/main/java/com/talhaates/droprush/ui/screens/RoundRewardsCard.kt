package com.talhaates.droprush.ui.screens

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talhaates.droprush.core.CollectionCopy
import com.talhaates.droprush.core.CollectionProgress
import com.talhaates.droprush.core.Cosmetic
import com.talhaates.droprush.core.DailyMission
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.name
import com.talhaates.droprush.core.title
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.LocalReduceMotion
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard

/**
 * Post-round rewards summary card porting iOS RoundRewards.swift:
 * stars earned this round, distance to personal best, closest daily mission progress bar,
 * and next cosmetic/streak unlock hint.
 */
@Composable
fun RoundRewardsCard(
    progress: CollectionProgress,
    score: Long,
    highScore: Long,
    newRecord: Boolean,
    roundStars: Int,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val reduceMotion = LocalReduceMotion.current
    var shown by remember { mutableStateOf(reduceMotion) }

    LaunchedEffect(Unit) {
        shown = true
    }

    val goal = remember(progress) { nearestMission(progress) }
    val nextHint = remember(progress, language) { nextRewardHint(progress, language) }

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .fillMaxWidth()
            .arcadeCard(19.dp, fill = TiltFuseColors.mintWash, accent = TiltFuseColors.mint)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = language(GameText.ROUND_REWARD),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                color = TiltFuseColors.ink,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "+${language.number(roundStars.toLong())}",
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = TiltFuseColors.rushOrange
                )
                Icon(
                    imageVector = ArcadeIcons.Star,
                    contentDescription = null,
                    tint = TiltFuseColors.rushOrange,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (!newRecord && highScore > 0L && highScore >= score) {
            val deficit = highScore - score
            val required = if (deficit == Long.MAX_VALUE) deficit else deficit + 1L
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(ArcadeIcons.FlagCheckered, null, tint = TiltFuseColors.ink, modifier = Modifier.size(15.dp))
                Text(
                    text = language(GameText.NEAR_BEST, language.number(required)),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TiltFuseColors.ink
                )
            }
        }

        if (goal != null) {
            val count = progress.progress(goal)
            val targetFrac = (count.toFloat() / goal.target.coerceAtLeast(1)).coerceIn(0f, 1f)
            val animatedFrac by animateFloatAsState(
                targetValue = if (shown) targetFrac else 0f,
                animationSpec = tween(durationMillis = if (reduceMotion) 0 else 550, easing = EaseOut),
                label = "missionRewardProgress"
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = goal.title(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TiltFuseColors.ink,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${language.number(count.toLong())}/${language.number(goal.target.toLong())}",
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = TiltFuseColors.ink
                )
            }
            LinearProgressIndicator(
                progress = { animatedFrac },
                color = TiltFuseColors.mint,
                trackColor = Color.White,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(ArcadeIcons.CheckCircle, null, tint = TiltFuseColors.mint, modifier = Modifier.size(16.dp))
                Text(
                    text = language(GameText.ALL_MISSIONS_DONE),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TiltFuseColors.ink
                )
            }
        }

        if (nextHint != null) {
            Text(
                text = nextHint,
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = TiltFuseColors.mutedInk
            )
        }
    }
}

private fun nearestMission(progress: CollectionProgress): DailyMission? {
    var best: DailyMission? = null
    var ratio = -1.0
    for (mission in progress.missions) {
        val count = progress.progress(mission)
        val frac = count.toDouble() / mission.target.coerceAtLeast(1).toDouble()
        if (count < mission.target && frac > ratio) {
            best = mission
            ratio = frac
        }
    }
    return best
}

private fun nextRewardHint(progress: CollectionProgress, language: GameLanguage): String? {
    var target: Cosmetic? = null
    var remaining = Int.MAX_VALUE
    var streakTarget: Int? = null
    for (item in Cosmetic.all) {
        if (progress.owns(item)) continue
        val gap = when (val gate = item.gate) {
            is Cosmetic.Gate.Earned -> gate.stars - progress.stars
            is Cosmetic.Gate.Price -> (gate.cost - progress.balance).coerceAtLeast(0)
            is Cosmetic.Gate.Streak -> {
                streakTarget = minOf(streakTarget ?: gate.days, gate.days)
                continue
            }
            is Cosmetic.Gate.Event -> continue
        }
        if (gap < remaining) {
            remaining = gap
            target = item
        }
    }
    if (target != null) {
        return if (remaining <= 0) {
            "${CollectionCopy.AVAILABLE.text(language)} · ${target.name(language)}"
        } else {
            language(GameText.TO_THEME, language.number(remaining.toLong()), target.name(language))
        }
    }
    if (streakTarget != null) {
        val item = Cosmetic.all.firstOrNull { it.gate == Cosmetic.Gate.Streak(streakTarget) }
        if (item != null) {
            return "${item.name(language)} · ${language(GameText.LOGIN_STREAK)} ${progress.streak}/$streakTarget"
        }
    }
    return null
}
