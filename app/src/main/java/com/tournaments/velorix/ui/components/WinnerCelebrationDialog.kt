package com.tournaments.velorix.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixMint
import com.tournaments.velorix.ui.theme.concentricRadius
import com.tournaments.velorix.ui.theme.concentricShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Automatic Winner Celebration & Shareable Victory Poster Dialog.
 * Triggered automatically when the host distributes prizes & finalizes a player's rank,
 * or reopened anytime via the `RESULT:<matchId>` notification or match card.
 */
@Composable
fun WinnerCelebrationDialog(
    tournament: Tournament,
    participant: TournamentParticipant,
    onOpenWallet: () -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalVelorixDarkTheme.current

    val rank = participant.rank
    val isChampion = rank == 1
    val badgeTitle = when (rank) {
        1 -> "CHAMPION · BOOYAH!"
        2 -> "RUNNER-UP · #2"
        3 -> "PODIUM FINISH · #3"
        in 4..10 -> "TOP FINISHER · #$rank"
        else -> if (participant.prizeWon > 0) "PRIZE WINNER" else "MATCH FINALIZED"
    }
    val accent = when (rank) {
        1 -> VelorixGold
        2 -> Color(0xFF94A3B8)
        3 -> Color(0xFFD97706)
        else -> VelorixEmerald
    }
    val playerName = participant.inGameName.ifBlank { participant.username.ifBlank { "Champion" } }
    val prizeLabel = VelorixUtils.formatVt(participant.prizeWon)
    val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.US).format(
        tournament.updatedAt?.toDate() ?: Date()
    )

    VelorixBitChordDialog(
        onDismiss = onDismiss,
        accentBorderColor = accent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("winner_celebration_dialog"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = VelorixMint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "OFFICIAL RESULT",
                        fontFamily = OrbitronFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = velorixModalMuted()
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = velorixModalMuted(),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val posterRadius = VelorixModalContainer.radius(padding = VelorixModalContentPadding)
            val posterShape = RoundedCornerShape(posterRadius)
            val posterStatsShape = concentricShape(
                outerRadius = posterRadius,
                padding = 20.dp,
                borderWidth = 1.2.dp,
                desiredRadius = 10.dp
            )
            val dialogButtonShape = VelorixModalContainer.shape(padding = VelorixModalContentPadding)

            // Shareable esports Victory Card preview (screenshot-ready!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(posterShape)
                    .background(
                        Brush.linearGradient(
                            if (isChampion) {
                                listOf(Color(0xFF1F1604), Color(0xFF0E1016), Color(0xFF091A16))
                            } else {
                                listOf(Color(0xFF0B1320), Color(0xFF0C0F16), Color(0xFF091A18))
                            }
                        )
                    )
                    .border(1.2.dp, accent.copy(alpha = 0.55f), posterShape)
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f))
                            .border(1.5.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = badgeTitle,
                            tint = accent,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Surface(
                        color = accent.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = badgeTitle,
                            fontFamily = OrbitronFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    Text(
                        text = if (isChampion || participant.prizeWon > 0) "CONGRATULATIONS!" else "GREAT GAME!",
                        fontFamily = OrbitronFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "$playerName finished ${if (rank > 0) "#$rank" else "in"} ${tournament.title}",
                        fontFamily = InterFont,
                        fontSize = 12.5.sp,
                        color = Color(0xFFCBD5E1),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(2.dp))

                    // Stats row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(posterStatsShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), posterStatsShape)
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PosterStat("POSITION", if (rank > 0) "#$rank" else "—", accent)
                        PosterStat("KILLS", participant.kills.toString(), Color.White)
                        PosterStat("PRIZE WON", "+$prizeLabel", VelorixMint)
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.09f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "VELORIX ESPORTS",
                            fontFamily = OrbitronFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            color = Color(0xFF94A3B8)
                        )
                        Text(
                            text = "$dateLabel · VERIFIED",
                            fontFamily = InterFont,
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }

            // Action Buttons: Save Screenshot & Share Victory Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val saved = saveVictoryCardToGallery(context, tournament, participant, dateLabel)
                            onToast(
                                if (saved) "Victory screenshot saved to Pictures/VeloRix!"
                                else "Could not save screenshot."
                            )
                        }
                    },
                    shape = dialogButtonShape,
                    border = BorderStroke(1.dp, velorixModalBorder()),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = velorixModalTile(),
                        contentColor = velorixModalInk()
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("victory_save_screenshot")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Shot", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        scope.launch {
                            val ok = shareVictoryCard(context, tournament, participant, dateLabel)
                            if (!ok) onToast("Unable to share victory card right now.")
                        }
                    },
                    shape = dialogButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF09090B)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("victory_share_card")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (participant.prizeWon > 0) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenWallet()
                        },
                        shape = dialogButtonShape,
                        border = BorderStroke(1.dp, if (isDark) VelorixMint.copy(alpha = 0.45f) else Color(0xFF059669)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isDark) VelorixMint else Color(0xFF047857)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Wallet", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onDismiss,
                    shape = dialogButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = velorixModalCtaBg(),
                        contentColor = velorixModalCtaInk()
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Text("Awesome!", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PosterStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontFamily = InterFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            color = Color(0xFF94A3B8)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            fontFamily = OrbitronFont,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor
        )
    }
}

private fun renderVictoryPosterBitmap(
    tournament: Tournament,
    participant: TournamentParticipant,
    dateLabel: String
): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val rank = participant.rank
    val isChampion = rank == 1
    val accentHex = when (rank) {
        1 -> android.graphics.Color.parseColor("#F59E0B")
        2 -> android.graphics.Color.parseColor("#CBD5E1")
        3 -> android.graphics.Color.parseColor("#EA580C")
        else -> android.graphics.Color.parseColor("#10B981")
    }
    val mintHex = android.graphics.Color.parseColor("#34D399")
    val whiteHex = android.graphics.Color.WHITE
    val mutedHex = android.graphics.Color.parseColor("#94A3B8")

    // Background gradient
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(
                android.graphics.Color.parseColor(if (isChampion) "#241804" else "#071324"),
                android.graphics.Color.parseColor("#0B0D14"),
                android.graphics.Color.parseColor("#061E18")
            ),
            null,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // Outer frame
    val frameRect = RectF(58f, 68f, width - 58f, height - 68f)
    val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = accentHex
        alpha = 170
    }
    canvas.drawRoundRect(frameRect, 48f, 48f, framePaint)

    val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // Top brand
    centerPaint.color = mutedHex
    centerPaint.textSize = 30f
    centerPaint.letterSpacing = 0.25f
    canvas.drawText("VELORIX ESPORTS", width / 2f, 165f, centerPaint)

    // Rank Circle Badge
    val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentHex
        alpha = 46
    }
    canvas.drawCircle(width / 2f, 360f, 118f, circlePaint)
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 8f
        color = accentHex
    }
    canvas.drawCircle(width / 2f, 360f, 118f, ringPaint)

    centerPaint.color = accentHex
    centerPaint.letterSpacing = 0f
    centerPaint.textSize = 86f
    canvas.drawText(if (rank > 0) "#$rank" else "WIN", width / 2f, 390f, centerPaint)

    // Headline
    centerPaint.color = accentHex
    centerPaint.textSize = 36f
    centerPaint.letterSpacing = 0.14f
    val subtitleBadge = when (rank) {
        1 -> "CHAMPION · BOOYAH!"
        2 -> "RUNNER-UP"
        3 -> "PODIUM FINISHER"
        else -> "OFFICIAL RESULT"
    }
    canvas.drawText(subtitleBadge, width / 2f, 548f, centerPaint)

    centerPaint.color = whiteHex
    centerPaint.textSize = 68f
    centerPaint.letterSpacing = 0.04f
    canvas.drawText("CONGRATULATIONS!", width / 2f, 646f, centerPaint)

    val playerName = participant.inGameName.ifBlank { participant.username.ifBlank { "Champion" } }.take(24)
    centerPaint.textSize = 52f
    centerPaint.color = whiteHex
    centerPaint.letterSpacing = 0f
    canvas.drawText(playerName, width / 2f, 748f, centerPaint)

    if (participant.freeFireId.isNotBlank()) {
        centerPaint.textSize = 28f
        centerPaint.color = mutedHex
        canvas.drawText("UID: ${participant.freeFireId}", width / 2f, 798f, centerPaint)
    }

    centerPaint.textSize = 34f
    centerPaint.color = android.graphics.Color.parseColor("#CBD5E1")
    canvas.drawText(tournament.title.take(36), width / 2f, 875f, centerPaint)

    // Stats Box
    val statsRect = RectF(108f, 940f, width - 108f, 1125f)
    val boxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        alpha = 18
    }
    canvas.drawRoundRect(statsRect, 30f, 30f, boxFill)
    val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = android.graphics.Color.WHITE
        alpha = 40
    }
    canvas.drawRoundRect(statsRect, 30f, 30f, boxStroke)

    val cols = listOf(
        Triple("POSITION", if (rank > 0) "#$rank" else "—", accentHex),
        Triple("KILLS", participant.kills.toString(), whiteHex),
        Triple("PRIZE WON", "+${VelorixUtils.formatVt(participant.prizeWon)}", mintHex)
    )
    val colW = statsRect.width() / 3f
    cols.forEachIndexed { idx, (label, valText, colColor) ->
        val cx = statsRect.left + colW * idx + colW / 2f
        centerPaint.color = mutedHex
        centerPaint.textSize = 24f
        canvas.drawText(label, cx, 1005f, centerPaint)
        centerPaint.color = colColor
        centerPaint.textSize = 48f
        canvas.drawText(valText, cx, 1072f, centerPaint)
    }

    // Footer
    centerPaint.color = mutedHex
    centerPaint.textSize = 26f
    canvas.drawText("Verified Match Settlement · $dateLabel", width / 2f, 1218f, centerPaint)

    return bitmap
}

private suspend fun saveVictoryCardToGallery(
    context: Context,
    tournament: Tournament,
    participant: TournamentParticipant,
    dateLabel: String
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = renderVictoryPosterBitmap(tournament, participant, dateLabel)
        val fileName = "Velorix_Win_${tournament.id.takeLast(6)}_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VeloRix")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: return@runCatching false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        bitmap.recycle()
        true
    }.getOrDefault(false)
}

private suspend fun shareVictoryCard(
    context: Context,
    tournament: Tournament,
    participant: TournamentParticipant,
    dateLabel: String
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = renderVictoryPosterBitmap(tournament, participant, dateLabel)
        val dir = File(context.cacheDir, "victory_cards").apply { mkdirs() }
        val file = File(dir, "Velorix_Victory_${tournament.id.takeLast(6)}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareText = "I finished #${participant.rank} with ${participant.kills} kills in ${tournament.title} and won ${VelorixUtils.formatVt(participant.prizeWon)} on VeloRix Esports!"
        withContext(Dispatchers.Main) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Victory Card"))
        }
        true
    }.getOrDefault(false)
}
