package com.talhaates.droprush.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.talhaates.droprush.R
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.CareerCopy
import com.talhaates.droprush.core.DailyChallenge
import com.talhaates.droprush.core.DailyInvite
import com.talhaates.droprush.core.DailyResult
import com.talhaates.droprush.core.DailyRound
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.dateLabel
import com.talhaates.droprush.core.summary
import com.talhaates.droprush.render.ArcadeTextures
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.ArcadePressButton
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.MenuAction
import com.talhaates.droprush.ui.theme.RecordCelebration
import com.talhaates.droprush.ui.theme.RushHeader
import com.talhaates.droprush.ui.theme.RushPage
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import java.io.File
import java.io.FileOutputStream
import java.time.Instant

/**
 * Daily Seed results screen matching DailyViews.swift, including a standalone
 * 1080×1350 shareable PNG poster via FileProvider and droprush://daily invite link.
 */
@Composable
fun DailyResultsScreen(
    result: DailyResult,
    highScore: Long,
    newRecord: Boolean,
    dailyStreak: Int,
    onRestart: () -> Unit,
    onOpenFriendsLeaderboard: () -> Unit,
    onHome: () -> Unit,
    extrasSlot: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalGameLanguage.current
    val context = LocalContext.current
    val complete = result.outcome == DailyRound.Outcome.COMPLETE
    val isSameDay = DailyChallenge(Instant.now()) == result.challenge

    RushPage(showBackBar = false, modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(13.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RushHeader(
                title = language(if (complete) GameText.ALL_BLOCKS else GameText.BOARD_FULL),
                icon = if (complete) ArcadeIcons.FlagCheckered else ArcadeIcons.Warning,
                accent = if (complete) TiltFuseColors.dailyInk else TiltFuseColors.pink
            )

            DailyScoreCard(result = result)

            if (newRecord) {
                RecordCelebration(title = language(GameText.NEW_DAILY))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .arcadeCard(18.dp, fill = TiltFuseColors.cream, accent = TiltFuseColors.gold)
                    .padding(14.dp)
            ) {
                Icon(ArcadeIcons.Trophy, null, tint = TiltFuseColors.rushOrange, modifier = Modifier.size(18.dp))
                Text(
                    text = language(GameText.DAILY_BEST),
                    color = TiltFuseColors.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = ArcadeFont,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = language.number(highScore),
                    color = TiltFuseColors.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = ArcadeFont
                )
            }

            MenuAction(
                title = language(if (isSameDay) GameText.RETRY else GameText.PLAY_TODAY),
                icon = if (isSameDay) ArcadeIcons.Restart else ArcadeIcons.Calendar,
                onClick = onRestart
            )

            extrasSlot()

            // Daily streak + Friends + Share poster + Challenge Invite
            Column(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(ArcadeIcons.Flame, null, tint = TiltFuseColors.dailyInk, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = CareerCopy.DAILY_STREAK.text(language),
                        color = TiltFuseColors.dailyInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = ArcadeFont,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = language.streakLength(dailyStreak),
                        color = TiltFuseColors.dailyInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = ArcadeFont
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MenuAction(
                        title = language(GameText.FRIENDS),
                        icon = ArcadeIcons.Friends,
                        primary = false,
                        onClick = onOpenFriendsLeaderboard,
                        modifier = Modifier.weight(1f)
                    )
                    ArcadePressButton(
                        onClick = { shareDailyPoster(context, result, dailyStreak, language) },
                        cornerRadius = 18.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .arcadeCard(18.dp, fill = TiltFuseColors.iris, accent = TiltFuseColors.dailyInk)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(ArcadeIcons.Share, null, tint = TiltFuseColors.dailyInk, modifier = Modifier.size(18.dp))
                            Text(
                                text = language(GameText.SHARE),
                                color = TiltFuseColors.dailyInk,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = ArcadeFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isSameDay) {
                    ArcadePressButton(
                        onClick = { shareDailyInvite(context, result, language) },
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .background(TiltFuseColors.dailyMenu, RoundedCornerShape(18.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(ArcadeIcons.PaperPlane, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text(
                                text = CareerCopy.CHALLENGE.text(language),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = ArcadeFont
                            )
                        }
                    }
                }
            }

            MenuAction(
                title = language(GameText.HOME),
                icon = ArcadeIcons.Home,
                primary = false,
                onClick = onHome
            )
        }
    }
}

@Composable
private fun DailyScoreCard(result: DailyResult) {
    val language = LocalGameLanguage.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(TiltFuseColors.dailyRamp, RoundedCornerShape(26.dp))
            .border(2.dp, Color.White, RoundedCornerShape(26.dp))
            .padding(17.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(ArcadeIcons.Calendar, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = language(GameText.DAILY),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = ArcadeFont,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = result.challenge.dateLabel(language) + " UTC",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ArcadeFont
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(language.caps(GameText.SCORE), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, fontFamily = ArcadeFont)
            Text(language.number(result.score), color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Black, fontFamily = ArcadeFont, maxLines = 1)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .padding(vertical = 11.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(language(GameText.BLOCKS), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = ArcadeFont)
                Text("${result.drops} / ${DailyRound.LIMIT}", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, fontFamily = ArcadeFont)
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(Color.White.copy(alpha = 0.45f))
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(language(GameText.BEST_COMBO), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = ArcadeFont)
                Text("×${result.bestCombo}", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, fontFamily = ArcadeFont)
            }
        }
        Text(
            text = language(GameText.RULES, DailyChallenge.RULES_VERSION.toString()),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = ArcadeFont
        )
    }
}

private fun shareDailyInvite(context: Context, result: DailyResult, language: GameLanguage) {
    val link = DailyInvite.link(result.challenge)
    val text = CareerCopy.INVITE.text(language) + "\n" + result.summary(language) + "\n" + link
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, CareerCopy.CHALLENGE.text(language)))
    }
}

private fun shareDailyPoster(
    context: Context,
    result: DailyResult,
    streak: Int,
    language: GameLanguage
) {
    val bmp = renderDailyPosterBitmap(context, result, streak, language)
    val shareDir = File(context.cacheDir, "shared_posters").apply { mkdirs() }
    val outFile = File(shareDir, "droprush_daily_${result.challenge.dayUTC}.png")
    val saved = runCatching {
        FileOutputStream(outFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }
        true
    }.getOrDefault(false)

    if (saved) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, result.summary(language))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(send, language(GameText.SHARE)))
        }
    } else {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, result.summary(language))
        }
        runCatching { context.startActivity(Intent.createChooser(fallback, language(GameText.SHARE))) }
    }
}

/**
 * Renders a standalone 1080 × 1350 shareable Daily Seed poster matching DailyPoster in DailyViews.swift.
 */
fun renderDailyPosterBitmap(
    context: Context,
    result: DailyResult,
    streak: Int,
    language: GameLanguage
): Bitmap {
    val w = 1080
    val h = 1350
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)

    // Pastel sky -> cream canvas background
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(AndroidColor.rgb(186, 237, 255), AndroidColor.rgb(227, 245, 255), AndroidColor.rgb(255, 242, 214)),
            null, Shader.TileMode.CLAMP
        )
    }
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    // Header row: decorative tiles + official wordmark
    val mintTile = ArcadeTextures.tile(BlockColor.MINT, BlockTheme.CLASSIC)
    val honeyTile = ArcadeTextures.tile(BlockColor.HONEY, BlockTheme.CLASSIC)
    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    c.save()
    c.translate(185f, 225f)
    c.rotate(-14f)
    c.drawBitmap(mintTile, null, RectF(-46f, -46f, 46f, 46f), bmpPaint)
    c.restore()

    c.save()
    c.translate(895f, 225f)
    c.rotate(14f)
    c.drawBitmap(honeyTile, null, RectF(-46f, -46f, 46f, 46f), bmpPaint)
    c.restore()

    val wordmark = runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.drop_rush_wordmark) }.getOrNull()
    if (wordmark != null) {
        val ratio = wordmark.width.toFloat() / wordmark.height.toFloat().coerceAtLeast(1f)
        val drawH = 260f
        val drawW = (drawH * ratio).coerceAtMost(540f)
        c.drawBitmap(wordmark, null, RectF(540f - drawW / 2f, 225f - drawH / 2f, 540f + drawW / 2f, 225f + drawH / 2f), bmpPaint)
    }

    // Purple Daily Score Card
    val cardRect = RectF(64f, 390f, 1016f, 1080f)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
            AndroidColor.rgb(117, 74, 217), AndroidColor.rgb(82, 41, 173),
            Shader.TileMode.CLAMP
        )
    }
    c.drawRoundRect(cardRect, 78f, 78f, cardPaint)
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = AndroidColor.WHITE
        strokeWidth = 6f
    }
    c.drawRoundRect(cardRect, 78f, 78f, borderPaint)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        color = AndroidColor.WHITE
    }

    textPaint.textAlign = Paint.Align.LEFT
    textPaint.textSize = 46f
    c.drawText(language(GameText.DAILY), 120f, 475f, textPaint)
    textPaint.textAlign = Paint.Align.RIGHT
    textPaint.textSize = 36f
    c.drawText(result.challenge.dateLabel(language) + " UTC", 960f, 475f, textPaint)

    textPaint.textAlign = Paint.Align.CENTER
    textPaint.textSize = 36f
    c.drawText(language.caps(GameText.SCORE), 540f, 580f, textPaint)
    textPaint.textSize = 140f
    c.drawText(language.number(result.score), 540f, 725f, textPaint)

    // Sub-metrics box
    val boxRect = RectF(118f, 790f, 962f, 960f)
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(38, 255, 255, 255) }
    c.drawRoundRect(boxRect, 48f, 48f, subPaint)
    c.drawLine(540f, 825f, 540f, 925f, Paint().apply { color = AndroidColor.argb(115, 255, 255, 255); strokeWidth = 3f })

    textPaint.textSize = 34f
    c.drawText(language(GameText.BLOCKS), 330f, 850f, textPaint)
    c.drawText(language(GameText.BEST_COMBO), 750f, 850f, textPaint)
    textPaint.textSize = 58f
    c.drawText("${result.drops} / ${DailyRound.LIMIT}", 330f, 925f, textPaint)
    c.drawText("×${result.bestCombo}", 750f, 925f, textPaint)

    textPaint.textSize = 32f
    c.drawText(language(GameText.RULES, DailyChallenge.RULES_VERSION.toString()), 540f, 1035f, textPaint)

    // Footer status & streak
    textPaint.color = AndroidColor.rgb(26, 41, 92)
    textPaint.textSize = 48f
    val status = language(if (result.outcome == DailyRound.Outcome.COMPLETE) GameText.COMPLETE else GameText.BOARD_FULL)
    c.drawText(status, 540f, 1175f, textPaint)

    if (streak > 0) {
        textPaint.color = AndroidColor.rgb(82, 41, 173)
        textPaint.textSize = 38f
        c.drawText(CareerCopy.DAILY_STREAK.text(language) + " · " + language.streakLength(streak), 540f, 1250f, textPaint)
    }

    return bmp
}
