package com.talhaates.droprush.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talhaates.droprush.BuildConfig
import com.talhaates.droprush.core.CloudCopy
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.LocalStats
import com.talhaates.droprush.core.LocalStatsCopy
import com.talhaates.droprush.core.ReminderPromptPolicy
import com.talhaates.droprush.core.WeeklyCopy
import com.talhaates.droprush.core.titleKey
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.ArcadePressButton
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.MenuAction
import com.talhaates.droprush.ui.theme.RushHeader
import com.talhaates.droprush.ui.theme.RushPage
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// --- Settings Screen ---
@Composable
fun SettingsScreen(
    backTitle: String,
    musicVolume: Float,
    effectsVolume: Float,
    hapticsEnabled: Boolean,
    tiltEnabled: Boolean,
    tiltSensitivity: Int,
    recenterQueued: Boolean,
    onOpenLanguage: () -> Unit,
    onOpenTutorial: () -> Unit,
    onMusicChange: (Float) -> Unit,
    onEffectsChange: (Float) -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleTilt: () -> Unit,
    onSelectSensitivity: (Int) -> Unit,
    onRecenter: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    RushPage(
        backTitle = backTitle,
        onBack = onBack,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            RushHeader(
                title = language(GameText.SETTINGS),
                icon = ArcadeIcons.Settings,
                accent = TiltFuseColors.rushBlue
            )
            SettingsRowCard(
                title = language(GameText.LANGUAGE),
                value = language.nativeName,
                iconEmoji = language.flagEmoji(),
                onClick = onOpenLanguage
            )
            MenuAction(
                title = language(GameText.TUTORIAL),
                icon = ArcadeIcons.GraduationCap,
                primary = false,
                onClick = onOpenTutorial
            )
            AudioLevelsCard(
                musicVolume = musicVolume,
                effectsVolume = effectsVolume,
                onMusicChange = onMusicChange,
                onEffectsChange = onEffectsChange
            )
            PlayOptionsCard(
                hapticsEnabled = hapticsEnabled,
                onToggleHaptics = onToggleHaptics
            )
            TiltOptionsCard(
                tiltEnabled = tiltEnabled,
                tiltSensitivity = tiltSensitivity,
                recenterQueued = recenterQueued,
                onToggleTilt = onToggleTilt,
                onSelectSensitivity = onSelectSensitivity,
                onRecenter = onRecenter
            )
            SettingsRowCard(
                title = language(GameText.ABOUT),
                value = "Talha Ateş",
                icon = ArcadeIcons.Info,
                onClick = onOpenAbout
            )
        }
    }
}

// --- Language Dialog ---
private fun GameLanguage.flagEmoji(): String = when (this) {
    GameLanguage.EN -> "\uD83C\uDDFA\uD83C\uDDF8"
    GameLanguage.TR -> "\uD83C\uDDF9\uD83C\uDDF7"
    GameLanguage.ES -> "\uD83C\uDDEA\uD83C\uDDF8"
    GameLanguage.DE -> "\uD83C\uDDE9\uD83C\uDDEA"
    GameLanguage.FR -> "\uD83C\uDDEB\uD83C\uDDF7"
    GameLanguage.JA -> "\uD83C\uDDEF\uD83C\uDDF5"
    GameLanguage.PT -> "\uD83C\uDDE7\uD83C\uDDF7"
}

@Composable
fun LanguageDialogScreen(
    current: GameLanguage,
    onSelect: (GameLanguage) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiltFuseColors.sky)
    ) {
        RushPage(
            backTitle = current(GameText.BACK),
            onBack = onClose
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .arcadeCard(28.dp, accent = TiltFuseColors.rushBlue)
                    .padding(16.dp)
            ) {
                RushHeader(
                    title = current(GameText.LANGUAGE),
                    icon = ArcadeIcons.Globe,
                    accent = TiltFuseColors.dailyInk
                )
                GameLanguage.entries.forEach { option ->
                    val isSelected = option == current
                    ArcadePressButton(
                        onClick = {
                            onSelect(option)
                            onClose()
                        },
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .semantics { selected = isSelected }
                            .testTag("lang.${option.code}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) TiltFuseColors.rushBlue else TiltFuseColors.sky)
                                .padding(horizontal = 15.dp, vertical = 10.dp)
                        ) {
                            Text(text = option.flagEmoji(), fontSize = 22.sp)
                            Text(
                                text = option.nativeName,
                                fontFamily = ArcadeFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = if (isSelected) Color.White else TiltFuseColors.ink,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = ArcadeIcons.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- About Dialog ---
@Composable
fun AboutDialogScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val context = LocalContext.current
    var showingPrivacy by remember { mutableStateOf(false) }

    val versionText = language(
        GameText.VERSION_BUILD,
        BuildConfig.VERSION_NAME,
        BuildConfig.VERSION_CODE.toString()
    )

    fun openExternal(url: String, customTab: Boolean = false) {
        val uri = Uri.parse(url)
        try {
            if (customTab) {
                CustomTabsIntent.Builder().build().launchUrl(context, uri)
            } else {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            }
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: Exception) {
                // No browser installed
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiltFuseColors.sky)
    ) {
        RushPage(
            backTitle = language(GameText.BACK),
            onBack = onClose
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .arcadeCard(28.dp, accent = TiltFuseColors.rushBlue)
                    .padding(18.dp)
            ) {
                RushHeader(
                    title = language(GameText.ABOUT),
                    icon = ArcadeIcons.Info,
                    accent = TiltFuseColors.dailyInk
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .arcadeCard(20.dp, fill = TiltFuseColors.iris, accent = TiltFuseColors.dailyInk)
                        .padding(vertical = 18.dp, horizontal = 12.dp)
                ) {
                    Text(
                        text = language(GameText.DEVELOPER),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TiltFuseColors.dailyInk
                    )
                    Text(
                        text = "Talha Ateş",
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 26.sp,
                        color = TiltFuseColors.ink
                    )
                }

                ProfileLinkCard(
                    name = "GitHub",
                    handle = "@2xytalha",
                    icon = ArcadeIcons.Code,
                    color = TiltFuseColors.rushBlue,
                    fill = TiltFuseColors.sky,
                    onClick = { openExternal("https://github.com/2xytalha", customTab = true) }
                )

                ProfileLinkCard(
                    name = "X (Twitter)",
                    handle = "@_talhates_",
                    icon = ArcadeIcons.At,
                    color = TiltFuseColors.mint,
                    fill = TiltFuseColors.mintWash,
                    onClick = { openExternal("https://x.com/_talhates_") }
                )

                // Expandable Privacy Section
                ArcadePressButton(
                    onClick = { showingPrivacy = !showingPrivacy },
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .arcadeCard(18.dp, fill = TiltFuseColors.sky, accent = TiltFuseColors.rushBlue)
                            .padding(14.dp)
                    ) {
                        Icon(ArcadeIcons.HandRaised, null, tint = TiltFuseColors.rushBlue, modifier = Modifier.size(18.dp))
                        Text(
                            text = language(GameText.PRIVACY_POLICY),
                            fontFamily = ArcadeFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TiltFuseColors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showingPrivacy) ArcadeIcons.ChevronUp else ArcadeIcons.ChevronDown,
                            contentDescription = null,
                            tint = TiltFuseColors.rushBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (showingPrivacy) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .arcadeCard(18.dp, fill = TiltFuseColors.sky, accent = TiltFuseColors.rushBlue)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = language(GameText.PRIVACY_DETAILS),
                            fontFamily = ArcadeFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = TiltFuseColors.ink
                        )
                        if (BuildConfig.PRIVACY_POLICY_URL.startsWith("https://")) {
                            Text(
                                text = language(GameText.PRIVACY_ONLINE),
                                fontFamily = ArcadeFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TiltFuseColors.rushBlue,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .clickable { openExternal(BuildConfig.PRIVACY_POLICY_URL, customTab = true) }
                            )
                        }
                        Text(
                            text = language(GameText.GAME_CENTER_PRIVACY),
                            fontFamily = ArcadeFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TiltFuseColors.rushBlue,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clickable { openExternal("https://policies.google.com/privacy", customTab = true) }
                        )
                    }
                }

                Text(
                    text = versionText,
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TiltFuseColors.mutedInk,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileLinkCard(
    name: String,
    handle: String,
    icon: ImageVector,
    color: Color,
    fill: Color,
    onClick: () -> Unit
) {
    ArcadePressButton(
        onClick = onClick,
        cornerRadius = 18.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .arcadeCard(18.dp, fill = fill, accent = color)
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(color)
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = TiltFuseColors.ink
                )
                Text(
                    text = handle,
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = color
                )
            }
            Icon(ArcadeIcons.ArrowUpRight, null, tint = color, modifier = Modifier.size(18.dp))
        }
    }
}

// --- Local Stats Screen ---
@Composable
fun LocalStatsScreen(
    stats: LocalStats,
    onAppearVisit: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    var lossesExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onAppearVisit() }

    RushPage(
        backTitle = language(GameText.BACK),
        onBack = onClose,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
            RushHeader(
                title = LocalStatsCopy.TITLE.text(language),
                icon = ArcadeIcons.ChartBar,
                accent = TiltFuseColors.rushBlue,
                subtitle = LocalStatsCopy.SOURCE.text(language)
            )

            // Summary metrics
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .arcadeCard(20.dp, fill = TiltFuseColors.sky, accent = TiltFuseColors.rushBlue)
                    .padding(16.dp)
            ) {
                StatKeyValueRow(LocalStatsCopy.ROUNDS.text(language), language.number(stats.rounds.toLong()))
                StatKeyValueRow(
                    LocalStatsCopy.AVERAGE.text(language),
                    if (stats.rounds == 0) "—" else GameplayHudState.formatTime(stats.averageSeconds)
                )
                StatKeyValueRow(LocalStatsCopy.REPLAY.text(language), language.number(stats.replays.toLong()))
                StatKeyValueRow(
                    LocalStatsCopy.TUTORIAL.text(language),
                    (if (stats.completedTutorial) LocalStatsCopy.FINISHED else LocalStatsCopy.UNRECORDED).text(language)
                )
            }

            // By Mode bars
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .arcadeCard(20.dp)
                    .padding(16.dp)
            ) {
                SectionHeading(LocalStatsCopy.BY_MODE.text(language))
                listOf(GameMode.ENDLESS, GameMode.BLITZ, GameMode.DAILY, GameMode.WEEKLY).forEach { mode ->
                    val count = stats.roundsByMode[mode] ?: 0
                    val label = if (mode == GameMode.WEEKLY) WeeklyCopy.TITLE.text(language) else language(mode.titleKey)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatKeyValueRow(label, language.number(count.toLong()))
                        LinearProgressIndicator(
                            progress = { (count.toFloat() / stats.rounds.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = TiltFuseColors.rushBlue,
                            trackColor = TiltFuseColors.sky,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }
                }
            }

            // Endless losses by level
            val levels = stats.lossesByLevel.keys.sorted()
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .arcadeCard(20.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.gold)
                    .padding(16.dp)
            ) {
                if (levels.isEmpty()) {
                    SectionHeading(LocalStatsCopy.LOSSES.text(language))
                    Text(
                        text = LocalStatsCopy.NO_LOSSES.text(language),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TiltFuseColors.mutedInk
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 40.dp)
                            .clickable { lossesExpanded = !lossesExpanded }
                    ) {
                        SectionHeading(LocalStatsCopy.LOSSES.text(language), modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = if (lossesExpanded) ArcadeIcons.ChevronUp else ArcadeIcons.ChevronDown,
                            contentDescription = null,
                            tint = TiltFuseColors.rushBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (lossesExpanded) {
                        levels.forEach { lvl ->
                            StatKeyValueRow(
                                label = language(GameText.LEVEL, language.number(lvl.toLong())),
                                value = language.number((stats.lossesByLevel[lvl] ?: 0).toLong())
                            )
                        }
                    }
                }
            }

            // Retention visit checkpoints (Day 1, 7, 30)
            Column(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .arcadeCard(20.dp)
                    .padding(16.dp)
            ) {
                SectionHeading(LocalStatsCopy.VISITS.text(language))
                LocalStats.CHECKPOINTS.forEach { day ->
                    val status = stats.status(day)
                    val labelKey = when (status) {
                        LocalStats.ReturnStatus.VISITED -> LocalStatsCopy.VISITED
                        LocalStats.ReturnStatus.MISSED -> LocalStatsCopy.MISSED
                        LocalStats.ReturnStatus.PENDING -> LocalStatsCopy.PENDING
                    }
                    val dayName = LocalStatsCopy.DAY.text(language)
                        .replace("%d", language.number(day.toLong()))
                        .replace("{0}", language.number(day.toLong()))
                    StatKeyValueRow(
                        label = dayName,
                        value = labelKey.text(language),
                        valueColor = if (status == LocalStats.ReturnStatus.VISITED) TiltFuseColors.mint else TiltFuseColors.mutedInk
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = ArcadeFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 17.sp,
        color = TiltFuseColors.ink,
        modifier = modifier.semantics { heading() }
    )
}

@Composable
private fun StatKeyValueRow(
    label: String,
    value: String,
    valueColor: Color = TiltFuseColors.ink
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = TiltFuseColors.mutedInk,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            fontFamily = ArcadeFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}

// --- Cloud Settings Screen ---
@Composable
fun CloudSettingsScreen(
    enabled: Boolean,
    status: CloudCopy,
    lastSync: Instant?,
    onToggleEnabled: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val busy = status == CloudCopy.WORKING
    val formattedTime = remember(lastSync, language) {
        lastSync?.let {
            DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                .withLocale(language.locale)
                .format(it.atZone(ZoneId.systemDefault()))
        }
    }

    RushPage(
        backTitle = language(GameText.BACK),
        onBack = onClose,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RushHeader(
                title = CloudCopy.TITLE.text(language),
                icon = ArcadeIcons.Cloud,
                accent = TiltFuseColors.rushBlue
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .arcadeCard(22.dp)
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = CloudCopy.TITLE.text(language),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = TiltFuseColors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = enabled,
                        onCheckedChange = onToggleEnabled,
                        enabled = !busy,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = TiltFuseColors.mint
                        )
                    )
                }
                Text(
                    text = CloudCopy.DETAIL.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = TiltFuseColors.ink
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(ArcadeIcons.Star, null, tint = TiltFuseColors.rushOrange, modifier = Modifier.size(16.dp))
                    Text(
                        text = CloudCopy.SPEND.text(language),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = TiltFuseColors.mutedInk
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = status.text(language),
                    fontFamily = ArcadeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TiltFuseColors.ink,
                    textAlign = TextAlign.Center
                )
                if (status == CloudCopy.SYNCED && formattedTime != null) {
                    Text(
                        text = formattedTime,
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TiltFuseColors.mutedInk
                    )
                }
            }

            if (enabled) {
                MenuAction(
                    title = CloudCopy.SYNC.text(language),
                    icon = ArcadeIcons.Restart,
                    primary = true,
                    enabled = !busy,
                    onClick = onSyncNow
                )
            }
        }
    }
}

// --- 2-Stage Reminder Pre-Permission Prompt Overlay ---
@Composable
fun ReminderPromptOverlay(
    stage: ReminderPromptPolicy.Stage,
    onAccept: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TiltFuseColors.sky)
    ) {
        RushPage {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RushHeader(
                    title = language(GameText.NOTIFY_TITLE),
                    icon = ArcadeIcons.Bell,
                    accent = TiltFuseColors.rushBlue
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .arcadeCard(22.dp)
                        .padding(18.dp)
                ) {
                    Text(
                        text = language(
                            if (stage == ReminderPromptPolicy.Stage.SECOND_FINAL) {
                                GameText.NOTIFY_STREAK_BODY
                            } else {
                                GameText.NOTIFY_BODY
                            }
                        ),
                        fontFamily = ArcadeFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = TiltFuseColors.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                MenuAction(
                    title = language(GameText.CONTINUE_STEP),
                    icon = ArcadeIcons.Bell,
                    primary = true,
                    onClick = onAccept
                )
                MenuAction(
                    title = language(GameText.SKIP),
                    icon = ArcadeIcons.Close,
                    primary = false,
                    onClick = onSkip
                )
            }
        }
    }
}
