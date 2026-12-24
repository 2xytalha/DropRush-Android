package com.talhaates.droprush.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.ArcadePressButton
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.MenuAction
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import kotlin.math.roundToInt

/**
 * Shared arcade settings cards used in both Settings screen and Pause overlay.
 */
@Composable
fun SettingsRowCard(
    title: String,
    value: String,
    iconEmoji: String? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ArcadePressButton(
        onClick = onClick,
        cornerRadius = 24.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .arcadeCard(24.dp)
                .padding(15.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .background(TiltFuseColors.iris, RoundedCornerShape(12.dp))
            ) {
                if (iconEmoji != null) {
                    Text(text = iconEmoji, fontSize = 20.sp)
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = TiltFuseColors.dailyInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = title,
                color = TiltFuseColors.ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = ArcadeFont,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .background(TiltFuseColors.sky, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = value,
                    color = TiltFuseColors.rushBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ArcadeFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = ArcadeIcons.ChevronRight,
                    contentDescription = null,
                    tint = TiltFuseColors.rushBlue,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
fun AudioLevelsCard(
    musicVolume: Float,
    effectsVolume: Float,
    onMusicChange: (Float) -> Unit,
    onEffectsChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    var expanded by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .arcadeCard(24.dp)
            .padding(horizontal = 15.dp, vertical = 10.dp)
    ) {
        ArcadePressButton(
            onClick = { expanded = !expanded },
            cornerRadius = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .background(TiltFuseColors.sky, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = ArcadeIcons.Waveform,
                        contentDescription = null,
                        tint = TiltFuseColors.rushBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = language(GameText.AUDIO),
                    color = TiltFuseColors.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = ArcadeFont,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) ArcadeIcons.ChevronUp else ArcadeIcons.ChevronDown,
                    contentDescription = null,
                    tint = TiltFuseColors.rushBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VolumeTrackRow(
                    title = language(GameText.MUSIC),
                    icon = ArcadeIcons.MusicNote,
                    tint = TiltFuseColors.rushBlue,
                    value = musicVolume,
                    onValueChange = onMusicChange
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(TiltFuseColors.sky)
                )
                VolumeTrackRow(
                    title = language(GameText.EFFECTS),
                    icon = ArcadeIcons.Volume,
                    tint = TiltFuseColors.pink,
                    value = effectsVolume,
                    onValueChange = onEffectsChange
                )
            }
        }
    }
}

@Composable
private fun VolumeTrackRow(
    title: String,
    icon: ImageVector,
    tint: Color,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .background(tint.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = title,
                color = TiltFuseColors.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ArcadeFont,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(value.coerceIn(0f, 1f) * 100f).roundToInt()}%",
                color = tint,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ArcadeFont
            )
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint,
                inactiveTrackColor = TiltFuseColors.sky
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PlayOptionsCard(
    hapticsEnabled: Boolean,
    onToggleHaptics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .arcadeCard(24.dp)
            .padding(15.dp)
    ) {
        ArcadePressButton(
            onClick = onToggleHaptics,
            cornerRadius = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .background(TiltFuseColors.sky, RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = ArcadeIcons.Vibrate,
                        contentDescription = null,
                        tint = TiltFuseColors.rushBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = language(GameText.HAPTICS_SETTING),
                    color = TiltFuseColors.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = ArcadeFont,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = language(if (hapticsEnabled) GameText.ENABLED else GameText.DISABLED),
                    color = if (hapticsEnabled) Color.White else TiltFuseColors.rushBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = ArcadeFont,
                    modifier = Modifier
                        .background(
                            if (hapticsEnabled) TiltFuseColors.rushBlue else TiltFuseColors.sky,
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun TiltOptionsCard(
    tiltEnabled: Boolean,
    tiltSensitivity: Int,
    recenterQueued: Boolean,
    onToggleTilt: () -> Unit,
    onSelectSensitivity: (Int) -> Unit,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    var expanded by remember { mutableStateOf(false) }
    val sensitivityNames = listOf(GameText.LOW, GameText.NORMAL, GameText.HIGH)

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
            .fillMaxWidth()
            .arcadeCard(24.dp)
            .padding(15.dp)
    ) {
        ArcadePressButton(
            onClick = { expanded = !expanded },
            cornerRadius = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .background(TiltFuseColors.mintWash, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = ArcadeIcons.Gyroscope,
                        contentDescription = null,
                        tint = TiltFuseColors.mint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = language(GameText.TILT),
                    color = TiltFuseColors.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = ArcadeFont,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = language(if (tiltEnabled) GameText.ENABLED else GameText.DISABLED),
                    color = TiltFuseColors.mutedInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ArcadeFont
                )
                Icon(
                    imageVector = if (expanded) ArcadeIcons.ChevronUp else ArcadeIcons.ChevronDown,
                    contentDescription = null,
                    tint = TiltFuseColors.rushBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(TiltFuseColors.sky)
                )
                ArcadePressButton(
                    onClick = onToggleTilt,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = language(GameText.TILT_CONTROL),
                            color = TiltFuseColors.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ArcadeFont,
                            modifier = Modifier.weight(1f)
                        )
                        TiltChip(
                            title = language(if (tiltEnabled) GameText.ENABLED else GameText.DISABLED),
                            selected = tiltEnabled,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
                if (tiltEnabled) {
                    Text(
                        text = language(GameText.SENSITIVITY),
                        color = TiltFuseColors.mutedInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ArcadeFont
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        sensitivityNames.forEachIndexed { idx, key ->
                            ArcadePressButton(
                                onClick = { onSelectSensitivity(idx) },
                                cornerRadius = 12.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                TiltChip(
                                    title = language(key),
                                    selected = tiltSensitivity == idx,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    MenuAction(
                        title = language(if (recenterQueued) GameText.PENDING else GameText.RECENTER),
                        icon = ArcadeIcons.Scope,
                        primary = false,
                        enabled = !recenterQueued,
                        onClick = onRecenter
                    )
                }
            }
        }
    }
}

@Composable
private fun TiltChip(title: String, selected: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .background(if (selected) TiltFuseColors.rushBlue else TiltFuseColors.sky, shape)
            .border(
                width = 1.5.dp,
                color = if (selected) Color.White.copy(alpha = 0.7f) else TiltFuseColors.rim.copy(alpha = 0.45f),
                shape = shape
            )
            .padding(horizontal = 10.dp)
    ) {
        Text(
            text = title,
            color = if (selected) Color.White else TiltFuseColors.rushBlue,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = ArcadeFont,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
