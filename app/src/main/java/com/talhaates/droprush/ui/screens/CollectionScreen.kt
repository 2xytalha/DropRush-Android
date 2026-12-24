package com.talhaates.droprush.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.CollectionCopy
import com.talhaates.droprush.core.CollectionProgress
import com.talhaates.droprush.core.Cosmetic
import com.talhaates.droprush.core.CosmeticCategory
import com.talhaates.droprush.core.DailyMission
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.WeeklyEvent
import com.talhaates.droprush.core.name
import com.talhaates.droprush.core.title
import com.talhaates.droprush.render.CosmeticArt
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.ArcadePressButton
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.RushHeader
import com.talhaates.droprush.ui.theme.RushPage
import com.talhaates.droprush.ui.theme.ThemedBlockFace
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import com.talhaates.droprush.ui.theme.arcadeGloss
import kotlinx.coroutines.launch

enum class CollectionPage {
    MISSIONS, THEMES
}

/**
 * Dual-page Missions & Cosmetics Collection screen porting iOS CollectionView.swift.
 */
@Composable
fun CollectionScreen(
    progress: CollectionProgress,
    purchasing: Cosmetic?,
    page: CollectionPage,
    onRefresh: () -> Unit,
    onViewed: (CollectionPage) -> Unit,
    onEquip: (Cosmetic) -> Unit,
    onBuy: suspend (Cosmetic) -> Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val scope = rememberCoroutineScope()
    val fontScale = LocalDensity.current.fontScale
    val isLargeFont = fontScale >= 1.45f

    var focused by remember(page) { mutableStateOf<Cosmetic>(Cosmetic.Block(progress.theme)) }
    var confirmItem by remember { mutableStateOf<Cosmetic?>(null) }
    var purchaseFailed by remember { mutableStateOf(false) }

    LaunchedEffect(page) {
        onRefresh()
        onViewed(page)
    }
    LaunchedEffect(progress, page) {
        onViewed(page)
    }

    RushPage(
        backTitle = language(GameText.HOME),
        onBack = onClose,
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RushHeader(
                title = language(if (page == CollectionPage.MISSIONS) GameText.DAILY_MISSIONS else GameText.BLOCK_THEMES),
                icon = if (page == CollectionPage.MISSIONS) ArcadeIcons.Checklist else ArcadeIcons.GridBlocks,
                accent = TiltFuseColors.rushBlue
            )

            WalletBanner(
                balance = progress.balance,
                lifetimeStars = progress.stars,
                stacked = isLargeFont
            )

            if (page == CollectionPage.MISSIONS) {
                MissionsCard(progress = progress)
                StreakCard(progress = progress)
            } else {
                CosmeticsCatalogSection(
                    progress = progress,
                    focused = focused,
                    purchasing = purchasing,
                    isLargeFont = isLargeFont,
                    onSelectCategory = { cat -> focused = progress.wearing(cat) },
                    onFocusItem = { focused = it },
                    onEquip = onEquip,
                    onRequestBuy = { confirmItem = it }
                )
            }
        }
    }

    val pendingConfirm = confirmItem
    if (pendingConfirm != null) {
        val cost = (pendingConfirm.gate as? Cosmetic.Gate.Price)?.cost ?: 0
        val priceText = "${language.number(cost.toLong())} ★"
        AlertDialog(
            onDismissRequest = { confirmItem = null },
            title = {
                Text(
                    text = "${pendingConfirm.name(language)} · $priceText",
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Black,
                    color = TiltFuseColors.ink
                )
            },
            text = {
                Text(
                    text = CollectionCopy.CONFIRMATION.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.SemiBold,
                    color = TiltFuseColors.ink
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val itemToBuy = pendingConfirm
                        confirmItem = null
                        scope.launch {
                            val ok = onBuy(itemToBuy)
                            if (!ok) purchaseFailed = true
                        }
                    }
                ) {
                    Text(
                        text = CollectionCopy.SPEND.text(language),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.ExtraBold,
                        color = TiltFuseColors.rushBlue
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmItem = null }) {
                    Text(
                        text = language(GameText.CLOSE),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.Bold,
                        color = TiltFuseColors.mutedInk
                    )
                }
            },
            containerColor = Color.White
        )
    }

    if (purchaseFailed) {
        AlertDialog(
            onDismissRequest = { purchaseFailed = false },
            title = {
                Text(
                    text = CollectionCopy.ERROR.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    color = TiltFuseColors.ink
                )
            },
            confirmButton = {
                TextButton(onClick = { purchaseFailed = false }) {
                    Text(
                        text = language(GameText.CLOSE),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.Bold,
                        color = TiltFuseColors.rushBlue
                    )
                }
            },
            containerColor = Color.White
        )
    }
}

@Composable
private fun WalletBanner(
    balance: Int,
    lifetimeStars: Int,
    stacked: Boolean
) {
    val language = LocalGameLanguage.current
    val content: @Composable () -> Unit = {
        StarStatCell(
            title = CollectionCopy.BALANCE.text(language),
            amount = balance,
            color = TiltFuseColors.rushOrange,
            modifier = if (stacked) Modifier.fillMaxWidth() else Modifier
        )
        StarStatCell(
            title = CollectionCopy.LIFETIME.text(language),
            amount = lifetimeStars,
            color = TiltFuseColors.ink,
            modifier = if (stacked) Modifier.fillMaxWidth() else Modifier
        )
    }

    if (stacked) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .arcadeCard(21.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.gold)
                .padding(12.dp)
        ) { content() }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .arcadeCard(21.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.gold)
                .padding(12.dp)
        ) {
            StarStatCell(
                title = CollectionCopy.BALANCE.text(language),
                amount = balance,
                color = TiltFuseColors.rushOrange,
                modifier = Modifier.weight(1f)
            )
            StarStatCell(
                title = CollectionCopy.LIFETIME.text(language),
                amount = lifetimeStars,
                color = TiltFuseColors.ink,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StarStatCell(
    title: String,
    amount: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
    ) {
        Text(
            text = title,
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = TiltFuseColors.mutedInk,
            textAlign = TextAlign.Center
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = ArcadeIcons.Star,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = language.number(amount.toLong()),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MissionsCard(progress: CollectionProgress) {
    val language = LocalGameLanguage.current
    val completed = progress.completedMissions == 3

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .arcadeCard(23.dp)
            .padding(15.dp)
    ) {
        Text(
            text = language(GameText.GC_DAILY_UTC),
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = TiltFuseColors.mutedInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        progress.missions.forEach { mission ->
            MissionRow(mission = mission, value = progress.progress(mission))
            HorizontalDivider(color = TiltFuseColors.rim.copy(alpha = 0.45f))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = if (completed) ArcadeIcons.CheckCircle else ArcadeIcons.Gift,
                contentDescription = null,
                tint = if (completed) TiltFuseColors.mint else TiltFuseColors.rushOrange,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (completed) language(GameText.ALL_MISSIONS_DONE) else CollectionCopy.SET_BONUS.text(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = if (completed) TiltFuseColors.mint else TiltFuseColors.rushOrange,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "+1",
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = if (completed) TiltFuseColors.mint else TiltFuseColors.rushOrange
                )
                Icon(
                    imageVector = ArcadeIcons.Star,
                    contentDescription = null,
                    tint = if (completed) TiltFuseColors.mint else TiltFuseColors.rushOrange,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun MissionRow(mission: DailyMission, value: Int) {
    val language = LocalGameLanguage.current
    val done = value >= mission.target
    val tier = when (mission.reward) {
        1 -> CollectionCopy.EASY
        2 -> CollectionCopy.MEDIUM
        else -> CollectionCopy.HARD
    }
    val accent = if (done) TiltFuseColors.mint else TiltFuseColors.rushBlue

    Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = tier.text(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = accent,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "+${mission.reward}",
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = TiltFuseColors.rushOrange
                )
                Icon(
                    imageVector = ArcadeIcons.Star,
                    contentDescription = null,
                    tint = TiltFuseColors.rushOrange,
                    modifier = Modifier.size(13.dp)
                )
            }
            if (done) {
                Spacer(Modifier.width(5.dp))
                Icon(
                    imageVector = ArcadeIcons.CheckCircle,
                    contentDescription = language(GameText.MISSION_DONE),
                    tint = TiltFuseColors.mint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = mission.title(language),
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            color = TiltFuseColors.ink
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            LinearProgressIndicator(
                progress = { (value.toFloat() / mission.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                color = accent,
                trackColor = TiltFuseColors.sky,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
            )
            Text(
                text = "${language.number(value.toLong())} / ${language.number(mission.target.toLong())}",
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = accent
            )
        }
    }
}

@Composable
private fun StreakCard(progress: CollectionProgress) {
    val language = LocalGameLanguage.current
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .arcadeCard(23.dp, fill = TiltFuseColors.mintWash, accent = TiltFuseColors.mint)
            .padding(15.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = language(GameText.LOGIN_STREAK),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                color = TiltFuseColors.ink,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = language(GameText.STREAK_DAYS, language.number(progress.streak.toLong())),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = TiltFuseColors.rushBlue
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = ArcadeIcons.Shield,
                contentDescription = null,
                tint = if (progress.hasShield) TiltFuseColors.mint else TiltFuseColors.mutedInk,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = (if (progress.hasShield) CollectionCopy.SHIELD else CollectionCopy.SPENT_SHIELD).text(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = TiltFuseColors.mutedInk
            )
        }
        listOf(3, 7, 14, 30, 60, 100).forEach { days ->
            val earned = progress.bestStreak >= days
            val item = Cosmetic.all.firstOrNull { it.gate == Cosmetic.Gate.Streak(days) }
            val rewardText = if (days == 100) {
                CollectionCopy.LEGEND.text(language)
            } else {
                item?.name(language) ?: "+5 ★"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (earned) ArcadeIcons.CheckCircle else ArcadeIcons.CircleOutline,
                    contentDescription = language(if (earned) GameText.MISSION_DONE else GameText.PENDING),
                    tint = if (earned) TiltFuseColors.mint else TiltFuseColors.mutedInk,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = language(GameText.STREAK_DAYS, language.number(days.toLong())),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TiltFuseColors.ink
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = rewardText,
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TiltFuseColors.ink,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun CosmeticsCatalogSection(
    progress: CollectionProgress,
    focused: Cosmetic,
    purchasing: Cosmetic?,
    isLargeFont: Boolean,
    onSelectCategory: (CosmeticCategory) -> Unit,
    onFocusItem: (Cosmetic) -> Unit,
    onEquip: (Cosmetic) -> Unit,
    onRequestBuy: (Cosmetic) -> Unit
) {
    val language = LocalGameLanguage.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        // Category 2x2 grid
        val categories = CosmeticCategory.entries
        val catRows = if (isLargeFont) categories.chunked(1) else categories.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
            catRows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { cat ->
                        val isSelected = focused.category == cat
                        ArcadePressButton(
                            onClick = { onSelectCategory(cat) },
                            cornerRadius = 14.dp,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .semantics { selected = isSelected }
                                .testTag("collection.cat.${cat.name.lowercase()}")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) TiltFuseColors.rushBlue else Color.White)
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = ArcadeIcons.forCategory(cat),
                                    contentDescription = null,
                                    tint = if (isSelected) Color.White else TiltFuseColors.rushBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = cat.name(language),
                                    fontFamily = ArcadeFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = if (isSelected) Color.White else TiltFuseColors.rushBlue,
                                    maxLines = if (isLargeFont) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Focused Preview + Action Card
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .arcadeCard(23.dp, accent = TiltFuseColors.rushBlue)
                .padding(11.dp)
        ) {
            CosmeticPreview(
                item = focused,
                theme = progress.theme,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(
                text = focused.name(language),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = TiltFuseColors.ink,
                textAlign = TextAlign.Center
            )
            CosmeticActionRow(
                item = focused,
                progress = progress,
                purchasing = purchasing,
                onEquip = onEquip,
                onRequestBuy = onRequestBuy
            )
        }

        // Swatches Grid (2 columns or 1 on large accessibility font)
        val items = focused.category.items
        val cols = if (isLargeFont) 1 else 2
        val itemRows = items.chunked(cols)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            itemRows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { item ->
                        CosmeticSwatch(
                            item = item,
                            active = item == focused,
                            worn = item == progress.wearing(item.category),
                            owned = progress.owns(item),
                            onClick = { onFocusItem(item) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size < cols) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CosmeticActionRow(
    item: Cosmetic,
    progress: CollectionProgress,
    purchasing: Cosmetic?,
    onEquip: (Cosmetic) -> Unit,
    onRequestBuy: (Cosmetic) -> Unit
) {
    val language = LocalGameLanguage.current
    val selected = item == progress.wearing(item.category)

    if (progress.owns(item)) {
        ArcadePressButton(
            onClick = { onEquip(item) },
            enabled = !selected && purchasing == null,
            cornerRadius = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) TiltFuseColors.mintWash else TiltFuseColors.rushBlue)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = ArcadeIcons.CheckCircle,
                    contentDescription = null,
                    tint = if (selected) TiltFuseColors.mint else Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = language(if (selected) GameText.THEME_SELECTED else GameText.THEME_EQUIP),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = if (selected) TiltFuseColors.mint else Color.White
                )
            }
        }
    } else {
        when (val gate = item.gate) {
            is Cosmetic.Gate.Price -> {
                val enough = progress.balance >= gate.cost
                val price = "${language.number(gate.cost.toLong())} ★"
                when {
                    purchasing == item -> Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        CircularProgressIndicator(
                            color = TiltFuseColors.rushBlue,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    enough -> ArcadePressButton(
                        onClick = { onRequestBuy(item) },
                        enabled = purchasing == null,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(TiltFuseColors.springGreenRamp)
                                .arcadeGloss(14.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "${CollectionCopy.SPEND.text(language)} · $price",
                                fontFamily = ArcadeFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = TiltFuseColors.ink
                            )
                        }
                    }
                    else -> LockRequirement(
                        language(GameText.TO_THEME, (gate.cost - progress.balance).toString(), item.name(language))
                    )
                }
            }
            is Cosmetic.Gate.Earned -> LockRequirement(
                language(GameText.UNLOCK_AT_STARS, language.number(gate.stars.toLong()))
            )
            is Cosmetic.Gate.Streak -> LockRequirement(
                "${language(GameText.LOGIN_STREAK)} · ${language(GameText.STREAK_DAYS, language.number(gate.days.toLong()))}"
            )
            is Cosmetic.Gate.Event -> {
                val eventTitle = WeeklyEvent.fromRawValue(gate.index)?.title(language) ?: ""
                LockRequirement("${CollectionCopy.EVENT.text(language)} · $eventTitle")
            }
        }
    }
}

@Composable
private fun LockRequirement(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .padding(horizontal = 8.dp)
    ) {
        Icon(
            imageVector = ArcadeIcons.Lock,
            contentDescription = null,
            tint = TiltFuseColors.mutedInk,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = TiltFuseColors.mutedInk,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CosmeticSwatch(
    item: Cosmetic,
    active: Boolean,
    worn: Boolean,
    owned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val lockText = when (val gate = item.gate) {
        is Cosmetic.Gate.Price -> "${language.number(gate.cost.toLong())} ★"
        is Cosmetic.Gate.Earned -> "${language.number(gate.stars.toLong())} ★"
        is Cosmetic.Gate.Streak -> language(GameText.STREAK_DAYS, language.number(gate.days.toLong()))
        is Cosmetic.Gate.Event -> CollectionCopy.EVENT.text(language)
    }

    ArcadePressButton(
        onClick = onClick,
        cornerRadius = 15.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 54.dp)
            .semantics { selected = active }
            .testTag("collection.item.${item.stableKey}")
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(if (active) TiltFuseColors.rushBlue else Color.White)
                .padding(7.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(31.dp)
            ) {
                CosmeticThumbnail(item)
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.name(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = if (active) Color.White else TiltFuseColors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!owned) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = ArcadeIcons.Lock,
                            contentDescription = null,
                            tint = if (active) Color.White.copy(alpha = 0.85f) else TiltFuseColors.mutedInk,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = lockText,
                            fontFamily = ArcadeFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (active) Color.White.copy(alpha = 0.9f) else TiltFuseColors.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (worn) {
                    Icon(
                        imageVector = ArcadeIcons.CheckCircle,
                        contentDescription = language(GameText.THEME_SELECTED),
                        tint = if (active) Color.White else TiltFuseColors.mint,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CosmeticThumbnail(item: Cosmetic) {
    when (item) {
        is Cosmetic.Block -> ThemedBlockFace(
            color = BlockColor.VIOLET,
            theme = item.theme,
            modifier = Modifier.size(31.dp)
        )
        is Cosmetic.Trail -> {
            val bmp = remember(item.style) { CosmeticArt.ribbon(item.style).asImageBitmap() }
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .width(11.dp)
                    .height(31.dp)
                    .rotate(36f)
            )
        }
        is Cosmetic.Burst -> {
            val bmp = remember(item.style) { CosmeticArt.particle(item.style).asImageBitmap() }
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(21.dp)
            )
        }
        is Cosmetic.Field -> {
            val bmp = remember(item.style) { CosmeticArt.fieldPreview(item.style).asImageBitmap() }
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .size(31.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(TiltFuseColors.sky)
            )
        }
    }
}
