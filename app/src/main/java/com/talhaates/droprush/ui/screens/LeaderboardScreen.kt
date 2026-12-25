package com.talhaates.droprush.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talhaates.droprush.core.CareerCopy
import com.talhaates.droprush.core.DailyChallenge
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.LeaderboardRules
import com.talhaates.droprush.core.WeeklyChallenge
import com.talhaates.droprush.core.WeeklyCopy
import com.talhaates.droprush.core.dateLabel
import com.talhaates.droprush.core.title
import com.talhaates.droprush.services.PlayGamesConnection
import com.talhaates.droprush.services.RankingEntry
import com.talhaates.droprush.services.RankingScope
import com.talhaates.droprush.services.RankingSnapshot
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.ArcadePressButton
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.MenuAction
import com.talhaates.droprush.ui.theme.RushHeader
import com.talhaates.droprush.ui.theme.RushPage
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import kotlinx.coroutines.delay
import java.time.Instant

/**
 * Leaderboards screen porting iOS LeaderboardView.swift with Google Play Games v2
 * modular integration, local-best fallback, 4 mode tabs, Global/Friends filter,
 * and graceful Yesterday handling.
 */
@Composable
fun LeaderboardScreen(
    connection: PlayGamesConnection,
    playerID: String?,
    pendingCount: Int,
    initialMode: GameMode = GameMode.ENDLESS,
    initialScope: RankingScope = RankingScope.GLOBAL,
    presented: Boolean = false,
    backTitleKey: GameText = if (presented) GameText.CLOSE else GameText.HOME,
    localBestProvider: (GameMode, DailyChallenge, WeeklyChallenge) -> Long,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onLoadRankings: suspend (GameMode, RankingScope, Boolean) -> RankingSnapshot,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var scope by remember(initialScope) { mutableStateOf(initialScope) }
    var previous by remember { mutableStateOf(false) }
    var today by remember { mutableStateOf(LeaderboardRules.utcStart(Instant.now())) }
    var refreshSerial by remember { mutableIntStateOf(0) }

    var snapshot by remember { mutableStateOf<RankingSnapshot?>(null) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val yesterday = mode == GameMode.DAILY && previous
    val day = remember(today, yesterday) {
        DailyChallenge(if (yesterday) today.minusSeconds(86_400L) else today)
    }
    val week = remember(today) { WeeklyChallenge(today) }
    val effectiveScope = if (yesterday) RankingScope.GLOBAL else scope

    LaunchedEffect(Unit) {
        onRefresh()
        while (true) {
            delay(15_000L)
            today = LeaderboardRules.utcStart(Instant.now())
        }
    }

    LaunchedEffect(mode, effectiveScope, playerID, today, yesterday, refreshSerial) {
        snapshot = null
        failed = false
        if (playerID == null) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        try {
            snapshot = onLoadRankings(mode, effectiveScope, yesterday)
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }

    RushPage(
        backTitle = language(backTitleKey),
        backIcon = if (presented) ArcadeIcons.Close else ArcadeIcons.ChevronBack,
        onBack = onClose,
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RushHeader(
                title = language(GameText.LEADERBOARDS),
                icon = ArcadeIcons.Trophy,
                accent = TiltFuseColors.rushOrange
            )

            if (!presented) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ChoiceTile(
                            title = language(GameText.ENDLESS),
                            selected = mode == GameMode.ENDLESS,
                            onClick = { mode = GameMode.ENDLESS },
                            modifier = Modifier.weight(1f)
                        )
                        ChoiceTile(
                            title = language(GameText.BLITZ_SHORT),
                            selected = mode == GameMode.BLITZ,
                            onClick = { mode = GameMode.BLITZ },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ChoiceTile(
                            title = language(GameText.DAILY_SHORT),
                            selected = mode == GameMode.DAILY,
                            onClick = { mode = GameMode.DAILY },
                            modifier = Modifier.weight(1f)
                        )
                        ChoiceTile(
                            title = WeeklyCopy.SHORT.text(language),
                            selected = mode == GameMode.WEEKLY,
                            onClick = { mode = GameMode.WEEKLY },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (mode == GameMode.DAILY) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    ChoiceTile(
                        title = CareerCopy.TODAY.text(language),
                        selected = !yesterday,
                        onClick = { previous = false },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceTile(
                        title = CareerCopy.YESTERDAY.text(language),
                        selected = yesterday,
                        onClick = { previous = true },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "${day.dateLabel(language)} · ${language(GameText.GC_DAILY_UTC)}",
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = TiltFuseColors.mutedInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (mode == GameMode.WEEKLY) {
                Text(
                    text = week.event.title(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TiltFuseColors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Local device best score card (always available offline)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .arcadeCard(18.dp, fill = TiltFuseColors.sky, accent = TiltFuseColors.rushBlue)
                    .padding(14.dp)
            ) {
                Icon(ArcadeIcons.Phone, null, tint = TiltFuseColors.rushBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = language(GameText.LOCAL_BEST),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TiltFuseColors.ink,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = language.number(localBestProvider(mode, day, week)),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = TiltFuseColors.ink,
                    maxLines = 1
                )
            }

            if (!yesterday) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    ChoiceTile(
                        title = language(GameText.WORLDWIDE),
                        selected = scope == RankingScope.GLOBAL,
                        onClick = { scope = RankingScope.GLOBAL },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceTile(
                        title = language(GameText.FRIENDS),
                        selected = scope == RankingScope.FRIENDS,
                        onClick = { scope = RankingScope.FRIENDS },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Ranking Content Card
            if (connection != PlayGamesConnection.CONNECTED) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .arcadeCard(20.dp)
                        .padding(16.dp)
                ) {
                    if (connection == PlayGamesConnection.CHECKING) {
                        CircularProgressIndicator(color = TiltFuseColors.rushBlue, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                        StatusMessage(language(GameText.GC_CHECKING))
                        MenuAction(
                            title = language(GameText.RETRY),
                            icon = ArcadeIcons.Restart,
                            primary = false,
                            onClick = onConnect
                        )
                    } else {
                        StatusMessage(language(GameText.GC_OFFLINE))
                        MenuAction(
                            title = language(GameText.CONNECT_GAME_CENTER),
                            icon = ArcadeIcons.Person,
                            primary = true,
                            onClick = onConnect
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                    if (pendingCount > 0) {
                        StatusMessage(language(GameText.GC_PENDING))
                    }
                    when {
                        loading -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularProgressIndicator(color = TiltFuseColors.rushBlue, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                                StatusMessage(language(GameText.GC_LOADING))
                            }
                        }
                        failed -> StatusMessage(
                            if (yesterday) CareerCopy.NO_YESTERDAY.text(language) else language(GameText.GC_UNAVAILABLE)
                        )
                        snapshot != null -> {
                            val snap = snapshot!!
                            OwnRankCard(own = snap.own)
                            if (snap.entries.isEmpty()) {
                                StatusMessage(language(GameText.GC_NO_ENTRIES))
                            } else {
                                if (effectiveScope == RankingScope.FRIENDS && snap.own != null && mode == GameMode.DAILY) {
                                    StatusMessage(CareerCopy.DIFFERENCES.text(language))
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    snap.entries.forEach { entry ->
                                        RankEntryRow(
                                            entry = entry,
                                            own = snap.own,
                                            showDelta = mode == GameMode.DAILY && effectiveScope == RankingScope.FRIENDS
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MenuAction(
                            title = language(GameText.GC_REFRESH),
                            icon = ArcadeIcons.Restart,
                            primary = false,
                            onClick = {
                                onRefresh()
                                refreshSerial += 1
                            },
                            modifier = Modifier.widthIn(max = 245.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ArcadePressButton(
        onClick = onClick,
        cornerRadius = 16.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .semantics { this.selected = selected }
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .arcadeCard(
                    radius = 16.dp,
                    fill = if (selected) TiltFuseColors.rushBlue else Color.White,
                    accent = TiltFuseColors.rushBlue
                )
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = if (selected) Color.White else TiltFuseColors.rushBlue,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusMessage(text: String) {
    Text(
        text = text,
        fontFamily = ArcadeFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        color = TiltFuseColors.mutedInk,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    )
}

@Composable
private fun OwnRankCard(own: RankingEntry?) {
    val language = LocalGameLanguage.current
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .arcadeCard(20.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.gold)
            .padding(14.dp)
    ) {
        Text(
            text = language(GameText.YOUR_RANK),
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            color = TiltFuseColors.rushBlue
        )
        if (own != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "#${language.number(own.rank.toLong())}",
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = TiltFuseColors.ink,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = language.number(own.score),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = TiltFuseColors.ink,
                    maxLines = 1
                )
            }
        } else {
            Text(
                text = language(GameText.GC_NOT_RANKED),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = TiltFuseColors.ink
            )
        }
    }
}

@Composable
private fun RankEntryRow(
    entry: RankingEntry,
    own: RankingEntry?,
    showDelta: Boolean
) {
    val language = LocalGameLanguage.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .arcadeCard(
                radius = 16.dp,
                fill = if (entry.isLocal) TiltFuseColors.sky else Color.White,
                accent = if (entry.isLocal) TiltFuseColors.rushBlue else TiltFuseColors.rim
            )
            .padding(11.dp)
    ) {
        Text(
            text = "#${language.number(entry.rank.toLong())}",
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            color = TiltFuseColors.rushBlue
        )
        Text(
            text = entry.name,
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            color = TiltFuseColors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = language.number(entry.score),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                color = TiltFuseColors.ink
            )
            if (showDelta && !entry.isLocal && own != null && own.score >= 0L && entry.score >= 0L) {
                val delta = own.score - entry.score
                Text(
                    text = (if (delta > 0L) "+" else "") + language.number(delta),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (delta >= 0L) TiltFuseColors.mint else TiltFuseColors.rushOrange
                )
            }
        }
    }
}
