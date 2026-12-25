package com.talhaates.droprush.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import com.talhaates.droprush.core.CareerBadge
import com.talhaates.droprush.core.CareerCopy
import com.talhaates.droprush.core.CareerProgress
import com.talhaates.droprush.core.CareerSummary
import com.talhaates.droprush.core.CloudCopy
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.detail
import com.talhaates.droprush.core.text
import com.talhaates.droprush.core.title
import com.talhaates.droprush.data.CareerSyncState
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.ArcadePressButton
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.LocalReduceMotion
import com.talhaates.droprush.ui.theme.MenuAction
import com.talhaates.droprush.ui.theme.RushHeader
import com.talhaates.droprush.ui.theme.RushPage
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import java.text.NumberFormat
import java.time.Instant

/**
 * Career profile, 100-level progression shield, milestone star rewards,
 * 4 profile frames, Settings / Cloud Sync shortcuts, Play Games sync status,
 * and collapsible paginated Earned/Locked achievements matching iOS CareerView.swift.
 */
@Composable
fun CareerScreen(
    progress: CareerProgress,
    summary: CareerSummary,
    syncState: CareerSyncState,
    hubTabs: @Composable () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCloud: () -> Unit,
    onRetrySync: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val fontScale = LocalDensity.current.fontScale
    val isLargeFont = fontScale >= 1.45f

    var expandedAchievements by remember { mutableStateOf<Boolean?>(null) }
    var achievementPage by remember { mutableIntStateOf(0) }
    val earnedBadges = remember(summary) { CareerBadge.entries.filter { summary.basisPoints(it) >= 10_000 } }
    val lockedBadges = remember(summary) { CareerBadge.entries.filter { summary.basisPoints(it) < 10_000 } }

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
                title = CareerCopy.CAREER.text(language),
                icon = ArcadeIcons.Person,
                accent = TiltFuseColors.mint
            )
            hubTabs()

            CareerProfileCard(progress = progress, summary = summary)
            MilestoneRewardsCard(summary = summary)

            if (isLargeFont) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuAction(
                        title = language(GameText.SETTINGS),
                        icon = ArcadeIcons.Settings,
                        primary = false,
                        onClick = onOpenSettings
                    )
                    MenuAction(
                        title = CloudCopy.TITLE.text(language),
                        icon = ArcadeIcons.Cloud,
                        primary = false,
                        onClick = onOpenCloud
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MenuAction(
                        title = language(GameText.SETTINGS),
                        icon = ArcadeIcons.Settings,
                        primary = false,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f)
                    )
                    MenuAction(
                        title = CloudCopy.TITLE.text(language),
                        icon = ArcadeIcons.Cloud,
                        primary = false,
                        onClick = onOpenCloud,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SyncStatusRow(syncState = syncState, onRetry = onRetrySync)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = CareerCopy.ACHIEVEMENTS.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = TiltFuseColors.ink,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Text(
                    text = "${summary.earned.size} / ${CareerBadge.entries.size}",
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = TiltFuseColors.dailyInk
                )
            }

            Text(
                text = CareerCopy.XP_HINT.text(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = TiltFuseColors.mutedInk,
                modifier = Modifier.fillMaxWidth()
            )

            AchievementGroupCard(
                title = achievementGroupTitle(earned = true, language = language),
                icon = ArcadeIcons.CheckCircle,
                accent = TiltFuseColors.mint,
                badges = earnedBadges,
                summary = summary,
                expanded = expandedAchievements == true,
                page = achievementPage,
                tag = "career.earned",
                onToggle = {
                    expandedAchievements = if (expandedAchievements == true) null else true
                    achievementPage = 0
                },
                onPageChange = { achievementPage = it }
            )

            AchievementGroupCard(
                title = achievementGroupTitle(earned = false, language = language),
                icon = ArcadeIcons.Lock,
                accent = TiltFuseColors.dailyInk,
                badges = lockedBadges,
                summary = summary,
                expanded = expandedAchievements == false,
                page = achievementPage,
                tag = "career.locked",
                onToggle = {
                    expandedAchievements = if (expandedAchievements == false) null else false
                    achievementPage = 0
                },
                onPageChange = { achievementPage = it }
            )
        }
    }
}

private const val ACHIEVEMENT_PAGE_SIZE = 4

private fun achievementGroupTitle(earned: Boolean, language: GameLanguage): String = if (earned) {
    when (language) {
        GameLanguage.EN -> "Earned"
        GameLanguage.TR -> "Kazanılanlar"
        GameLanguage.ES -> "Conseguidos"
        GameLanguage.DE -> "Erreicht"
        GameLanguage.FR -> "Obtenus"
        GameLanguage.JA -> "獲得済み"
        GameLanguage.PT -> "Conquistadas"
    }
} else {
    when (language) {
        GameLanguage.EN -> "Locked"
        GameLanguage.TR -> "Kilitliler"
        GameLanguage.ES -> "Bloqueados"
        GameLanguage.DE -> "Gesperrt"
        GameLanguage.FR -> "Verrouillés"
        GameLanguage.JA -> "未獲得"
        GameLanguage.PT -> "Bloqueadas"
    }
}

@Composable
private fun AchievementGroupCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    badges: List<CareerBadge>,
    summary: CareerSummary,
    expanded: Boolean,
    page: Int,
    tag: String,
    onToggle: () -> Unit,
    onPageChange: (Int) -> Unit
) {
    val language = LocalGameLanguage.current
    val pages = ((badges.size + ACHIEVEMENT_PAGE_SIZE - 1) / ACHIEVEMENT_PAGE_SIZE).coerceAtLeast(1)
    val clampedPage = page.coerceIn(0, pages - 1)
    val visibleBadges = if (expanded && badges.isNotEmpty()) {
        badges.drop(clampedPage * ACHIEVEMENT_PAGE_SIZE).take(ACHIEVEMENT_PAGE_SIZE)
    } else {
        emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .arcadeCard(20.dp, fill = Color.White, accent = accent)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(enabled = badges.isNotEmpty(), onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag(tag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = TiltFuseColors.ink,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = language.number(badges.size.toLong()),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                color = accent
            )
            Icon(
                imageVector = if (expanded) ArcadeIcons.ChevronUp else ArcadeIcons.ChevronDown,
                contentDescription = null,
                tint = if (badges.isEmpty()) TiltFuseColors.mutedInk.copy(alpha = 0.45f) else accent,
                modifier = Modifier.size(16.dp)
            )
        }

        if (expanded && visibleBadges.isNotEmpty()) {
            HorizontalDivider(color = TiltFuseColors.rim.copy(alpha = 0.45f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                visibleBadges.forEachIndexed { idx, badge ->
                    if (idx > 0) HorizontalDivider(color = TiltFuseColors.rim.copy(alpha = 0.45f))
                    AchievementBadgeRow(badge = badge, summary = summary)
                }
            }
            if (pages > 1) {
                HorizontalDivider(color = TiltFuseColors.rim.copy(alpha = 0.45f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    ArcadePressButton(
                        onClick = { onPageChange((clampedPage - 1).coerceAtLeast(0)) },
                        enabled = clampedPage > 0,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                            .testTag("$tag.prev")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TiltFuseColors.sky.copy(alpha = if (clampedPage > 0) 1f else 0.45f))
                        ) {
                            Icon(
                                imageVector = ArcadeIcons.ChevronBack,
                                contentDescription = null,
                                tint = if (clampedPage > 0) accent else TiltFuseColors.mutedInk.copy(alpha = 0.45f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = "${clampedPage + 1} / $pages",
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = TiltFuseColors.ink,
                        modifier = Modifier.testTag("$tag.page")
                    )

                    ArcadePressButton(
                        onClick = { onPageChange((clampedPage + 1).coerceAtMost(pages - 1)) },
                        enabled = clampedPage < pages - 1,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                            .testTag("$tag.next")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TiltFuseColors.sky.copy(alpha = if (clampedPage < pages - 1) 1f else 0.45f))
                        ) {
                            Icon(
                                imageVector = ArcadeIcons.ChevronRight,
                                contentDescription = null,
                                tint = if (clampedPage < pages - 1) accent else TiltFuseColors.mutedInk.copy(alpha = 0.45f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerProfileCard(progress: CareerProgress, summary: CareerSummary) {
    val language = LocalGameLanguage.current
    val fraction = summary.fraction.toFloat().coerceIn(0f, 1f)
    val dailyStreak = remember(progress) { progress.dailyStreak(Instant.now()) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .arcadeCard(24.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.gold)
            .padding(16.dp)
    ) {
        // Golden/Blue Level Shield
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(124.dp)) {
            Icon(
                imageVector = ArcadeIcons.Shield,
                contentDescription = null,
                tint = TiltFuseColors.gold,
                modifier = Modifier.size(120.dp)
            )
            Icon(
                imageVector = ArcadeIcons.Shield,
                contentDescription = null,
                tint = TiltFuseColors.rushBlue,
                modifier = Modifier.size(96.dp)
            )
            Text(
                text = language.number(summary.level.toLong()),
                style = TextStyle(
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 42.sp,
                    color = Color.White,
                    shadow = Shadow(color = TiltFuseColors.ink, offset = Offset(0f, 4f), blurRadius = 2f)
                ),
                modifier = Modifier.offset(y = (-4).dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProfileFrameBadge(level = summary.activeFrame, size = 38.dp, unlocked = true)
            Text(
                text = summary.title.text(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                color = TiltFuseColors.ink,
                textAlign = TextAlign.Center
            )
        }

        // Glossy Spring Green XP Progress Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(CircleShape)
                .background(TiltFuseColors.sky)
                .border(1.5.dp, TiltFuseColors.rim, CircleShape)
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(TiltFuseColors.springGreenRamp)
                )
            }
        }

        Text(
            text = if (summary.level < 100) {
                "${language.number(summary.xp.toLong())} / ${language.number(summary.nextXP.toLong())} XP"
            } else {
                "${language.number(summary.xp.toLong())} XP"
            },
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = TiltFuseColors.ink
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = ArcadeIcons.Flame,
                contentDescription = null,
                tint = TiltFuseColors.rushOrange,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = CareerCopy.DAILY_STREAK.text(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TiltFuseColors.ink,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = language.streakLength(dailyStreak),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TiltFuseColors.ink
            )
        }
    }
}

@Composable
private fun MilestoneRewardsCard(summary: CareerSummary) {
    val language = LocalGameLanguage.current
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .arcadeCard(22.dp)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = CareerCopy.LEVEL_REWARDS.text(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                color = TiltFuseColors.ink,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = ArcadeIcons.Star,
                    contentDescription = null,
                    tint = TiltFuseColors.rushOrange,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = language.number(summary.milestoneStars.toLong()),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = TiltFuseColors.rushOrange
                )
            }
        }

        summary.nextRewardLevel?.let { next ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = CareerCopy.NEXT_REWARD.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TiltFuseColors.mutedInk,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = language(GameText.LEVEL_SHORT, next.toString()),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TiltFuseColors.mutedInk
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "+1",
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

        HorizontalDivider(color = TiltFuseColors.rim.copy(alpha = 0.45f))

        Text(
            text = CareerCopy.PROFILE_FRAMES.text(language),
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            color = TiltFuseColors.ink
        )

        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            CareerSummary.FRAME_LEVELS.forEach { level ->
                val unlocked = summary.level >= level
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProfileFrameBadge(level = level, size = 44.dp, unlocked = unlocked)
                    Text(
                        text = language(GameText.LEVEL_SHORT, level.toString()),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = TiltFuseColors.ink
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileFrameBadge(level: Int?, size: Dp, unlocked: Boolean) {
    val (accent, icon) = when (level) {
        25 -> TiltFuseColors.rushOrange to ArcadeIcons.Medal
        50 -> TiltFuseColors.electric to ArcadeIcons.Sparkle
        75 -> TiltFuseColors.pink to ArcadeIcons.Star
        100 -> TiltFuseColors.gold to ArcadeIcons.Crown
        else -> TiltFuseColors.gold to ArcadeIcons.Medal
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(TiltFuseColors.cream)
                .border(
                    width = if (level == 100) 4.dp else 2.dp,
                    color = if (unlocked) accent else TiltFuseColors.rim,
                    shape = CircleShape
                )
        ) {
            Icon(
                imageVector = if (unlocked) icon else ArcadeIcons.Lock,
                contentDescription = null,
                tint = if (unlocked) accent else TiltFuseColors.mutedInk,
                modifier = Modifier.size(size * 0.48f)
            )
        }
        if (unlocked && level != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            ) {
                Icon(
                    imageVector = ArcadeIcons.CheckCircle,
                    contentDescription = null,
                    tint = TiltFuseColors.mint,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun SyncStatusRow(syncState: CareerSyncState, onRetry: () -> Unit) {
    val language = LocalGameLanguage.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        when (syncState) {
            CareerSyncState.LOCAL -> {
                Icon(ArcadeIcons.Phone, null, tint = TiltFuseColors.mutedInk, modifier = Modifier.size(15.dp))
                Text(
                    CareerCopy.LOCAL.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TiltFuseColors.mutedInk
                )
            }
            CareerSyncState.DIFFERENT_ACCOUNT -> {
                Icon(ArcadeIcons.Person, null, tint = TiltFuseColors.mutedInk, modifier = Modifier.size(15.dp))
                Text(
                    CareerCopy.CHANGED.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TiltFuseColors.mutedInk,
                    textAlign = TextAlign.Center
                )
            }
            CareerSyncState.READY -> {
                Icon(ArcadeIcons.CheckCircle, null, tint = TiltFuseColors.mint, modifier = Modifier.size(15.dp))
                Text(
                    CareerCopy.SYNCED.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TiltFuseColors.mutedInk
                )
            }
            CareerSyncState.SYNCING -> {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Text(
                    language(GameText.GC_CHECKING),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TiltFuseColors.mutedInk
                )
            }
            CareerSyncState.PENDING -> {
                Text(
                    CareerCopy.SYNC_PENDING.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TiltFuseColors.mutedInk
                )
                TextButton(onClick = onRetry, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) {
                    Text(
                        language(GameText.RETRY),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.ExtraBold,
                        color = TiltFuseColors.rushBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementBadgeRow(badge: CareerBadge, summary: CareerSummary) {
    val language = LocalGameLanguage.current
    val points = summary.basisPoints(badge)
    val earned = points >= 10_000
    val accent = if (earned) TiltFuseColors.rushOrange else TiltFuseColors.rushBlue
    val percentText = remember(points, language) {
        val fmt = NumberFormat.getPercentInstance(language.locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
        fmt.format(points.toDouble() / 10_000.0)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(43.dp)
                .clip(CircleShape)
                .background(if (earned) TiltFuseColors.cream else TiltFuseColors.sky)
        ) {
            Icon(
                imageVector = ArcadeIcons.forBadge(badge),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(21.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = badge.title(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = TiltFuseColors.ink,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                if (earned) {
                    Icon(
                        imageVector = ArcadeIcons.CheckCircle,
                        contentDescription = CareerCopy.UNLOCKED.text(language),
                        tint = TiltFuseColors.mint,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = percentText,
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = accent
                    )
                }
            }
            Text(
                text = badge.detail(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = TiltFuseColors.mutedInk
            )
            if (!earned) {
                LinearProgressIndicator(
                    progress = { (points.toFloat() / 10_000f).coerceIn(0f, 1f) },
                    color = accent,
                    trackColor = TiltFuseColors.sky,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }
        }
    }
}

/**
 * Post-round XP + unlocked achievement ribbon card shown inside GameOver & DailyResults overlays.
 */
@Composable
fun CareerRewardsCard(
    summary: CareerSummary,
    earnedXP: Int,
    unlockedBadges: List<CareerBadge>,
    modifier: Modifier = Modifier
) {
    if (earnedXP <= 0 && unlockedBadges.isEmpty()) return
    val language = LocalGameLanguage.current
    val reduceMotion = LocalReduceMotion.current
    var revealed by remember { mutableStateOf(reduceMotion) }
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        revealed = true
    }

    val barProgress by animateFloatAsState(
        targetValue = if (revealed || reduceMotion) summary.fraction.toFloat().coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "careerRewardProgress"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .arcadeCard(18.dp, fill = TiltFuseColors.iris, accent = TiltFuseColors.dailyInk)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = language(GameText.LEVEL, summary.level.toString()),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = TiltFuseColors.dailyInk,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "+${language.number(earnedXP.toLong())} XP",
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = TiltFuseColors.dailyInk
            )
        }
        LinearProgressIndicator(
            progress = { barProgress },
            color = TiltFuseColors.dailyInk,
            trackColor = Color.White.copy(alpha = 0.7f),
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
        )
        val first = unlockedBadges.firstOrNull()
        if (first != null) {
            if (unlockedBadges.size == 1) {
                UnlockedBadgeRibbon(badge = first, revealed = revealed || reduceMotion)
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .clickable { expanded = !expanded }
                ) {
                    UnlockedBadgeRibbon(
                        badge = first,
                        revealed = revealed || reduceMotion,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "+${unlockedBadges.size - 1}",
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = TiltFuseColors.dailyInk
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) ArcadeIcons.ChevronUp else ArcadeIcons.ChevronDown,
                        contentDescription = null,
                        tint = TiltFuseColors.dailyInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (expanded) {
                    unlockedBadges.drop(1).forEach { badge ->
                        UnlockedBadgeRibbon(badge = badge, revealed = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockedBadgeRibbon(
    badge: CareerBadge,
    revealed: Boolean,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.78f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "badgeScale"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.scale(scale)
    ) {
        Icon(
            imageVector = ArcadeIcons.forBadge(badge),
            contentDescription = null,
            tint = TiltFuseColors.dailyInk,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = badge.title(language),
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            color = TiltFuseColors.dailyInk
        )
    }
}
