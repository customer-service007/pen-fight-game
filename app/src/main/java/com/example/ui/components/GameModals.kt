package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.model.ConfettiPiece
import com.example.game.model.GameMode
import com.example.game.model.PenStyle
import com.example.game.model.PlayerState
import com.example.ui.arena.PenCanvasRenderer
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDeep
import com.example.ui.theme.ChalkCream
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.DeskBevelBottom
import com.example.ui.theme.PowerGreen
import com.example.ui.theme.PowerRed
import com.example.ui.theme.SurfaceCardBorder
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceGlassHigh
import com.example.ui.theme.SurfaceSubtleBorder

/** Clean Start Screen overlay hovering gracefully over the live classroom desk arena. */
@Composable
fun MainMenuOverlay(
  soundEnabled: Boolean,
  totalRoundsPlayed: Int,
  onStartMode: (GameMode) -> Unit,
  onToggleSound: () -> Unit,
  onShowRules: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.42f))
      .padding(horizontal = 24.dp, vertical = 16.dp),
  ) {
    // Top-right sound button
    IconButton(
      onClick = onToggleSound,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .clip(CircleShape)
        .background(SurfaceGlass)
        .border(1.dp, SurfaceSubtleBorder, CircleShape)
        .testTag("menu_sound_toggle"),
    ) {
      Icon(
        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
        contentDescription = stringResource(if (soundEnabled) R.string.sound_on_desc else R.string.sound_off_desc),
        tint = if (soundEnabled) BrassGoldBright else ChalkMuted,
        modifier = Modifier.size(22.dp),
      )
    }

    // Main center hero card
    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .widthIn(max = 420.dp)
        .fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Crossed Pens Emblem rendered cleanly via Canvas
      Canvas(modifier = Modifier.size(116.dp)) {
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(BrassGoldBright.copy(alpha = 0.35f), Color.Transparent),
            center = c,
            radius = size.minDimension * 0.52f,
          ),
          radius = size.minDimension * 0.52f,
          center = c,
        )
        drawCircle(
          color = SurfaceGlassHigh,
          radius = size.minDimension * 0.42f,
          center = c,
        )
        drawCircle(
          color = BrassGold,
          radius = size.minDimension * 0.42f,
          center = c,
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f),
        )
        with(PenCanvasRenderer) {
          drawBallpointPenGraphic(
            style = PenStyle.BLUE,
            center = c,
            lengthPx = size.minDimension * 0.88f,
            radiusPx = size.minDimension * 0.095f,
            angleDeg = 42f,
          )
          drawBallpointPenGraphic(
            style = PenStyle.RED,
            center = c,
            lengthPx = size.minDimension * 0.88f,
            radiusPx = size.minDimension * 0.095f,
            angleDeg = -42f,
          )
        }
        // Impact spark star
        drawCircle(
          color = BrassGoldBright,
          radius = size.minDimension * 0.075f,
          center = c,
        )
        drawCircle(
          color = Color.White,
          radius = size.minDimension * 0.036f,
          center = c,
        )
      }

      // Bilingual Title Block
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.displayLarge,
          color = BrassGoldBright,
          textAlign = TextAlign.Center,
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = SurfaceGlassHigh,
          border = BorderStroke(1.dp, SurfaceCardBorder),
        ) {
          Text(
            text = "  ${stringResource(R.string.app_subtitle)}  •  CLASSROOM CLASSIC  ",
            style = MaterialTheme.typography.labelSmall,
            color = ChalkCream,
            letterSpacing = 1.4.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(Modifier.height(4.dp))

      // Primary Mode Card: 1 Player vs 3 AI Bots
      ModeSelectionCard(
        titleBn = stringResource(R.string.mode_vs_ai_bn),
        subtitleEn = stringResource(R.string.mode_vs_ai_en),
        icon = Icons.Rounded.SmartToy,
        accentColor = BrassGold,
        isPrimary = true,
        testTag = "mode_vs_ai_button",
        onClick = { onStartMode(GameMode.VS_AI) },
      )

      // Secondary Mode Card: 4 Friends Pass & Play
      ModeSelectionCard(
        titleBn = stringResource(R.string.mode_pass_play_bn),
        subtitleEn = stringResource(R.string.mode_pass_play_en),
        icon = Icons.Rounded.Groups,
        accentColor = PenStyle.BLUE.lightColor,
        isPrimary = false,
        testTag = "mode_pass_play_button",
        onClick = { onStartMode(GameMode.PASS_AND_PLAY) },
      )

      // Rules & lifetime rounds row
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onShowRules,
          border = BorderStroke(1.dp, SurfaceSubtleBorder),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SurfaceGlass.copy(alpha = 0.78f),
            contentColor = ChalkCream,
          ),
          modifier = Modifier
            .height(48.dp)
            .testTag("menu_rules_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.HelpOutline,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.rules_button_label),
            style = MaterialTheme.typography.labelLarge,
          )
        }

        if (totalRoundsPlayed > 0) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceGlass.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, SurfaceSubtleBorder),
          ) {
            Text(
              text = "মোট রাউন্ড: ${toBengaliDigits(totalRoundsPlayed)}",
              style = MaterialTheme.typography.labelMedium,
              color = BrassGoldBright,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ModeSelectionCard(
  titleBn: String,
  subtitleEn: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accentColor: Color,
  isPrimary: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    color = if (isPrimary) BrassGold else SurfaceGlassHigh,
    border = BorderStroke(
      width = if (isPrimary) 2.dp else 1.2.dp,
      color = if (isPrimary) BrassGoldBright else accentColor.copy(alpha = 0.65f),
    ),
    shadowElevation = if (isPrimary) 8.dp else 4.dp,
    modifier = Modifier
      .fillMaxWidth()
      .height(74.dp)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(if (isPrimary) DeskBevelBottom.copy(alpha = 0.16f) else accentColor.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (isPrimary) DeskBevelBottom else accentColor,
          modifier = Modifier.size(26.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = titleBn,
          style = MaterialTheme.typography.titleLarge,
          color = if (isPrimary) DeskBevelBottom else ChalkCream,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = subtitleEn,
          style = MaterialTheme.typography.labelMedium,
          color = if (isPrimary) DeskBevelBottom.copy(alpha = 0.78f) else ChalkMuted,
        )
      }

      Icon(
        imageVector = Icons.Rounded.PlayArrow,
        contentDescription = null,
        tint = if (isPrimary) DeskBevelBottom else accentColor,
        modifier = Modifier.size(28.dp),
      )
    }
  }
}

/** Pulsing floating action button over the gathered upright pens for the Opening Drop Phase. */
@Composable
fun DropPensButton(
  onDropClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val inf = rememberInfiniteTransition(label = "drop_pulse")
  val scale by inf.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.05f,
    animationSpec = infiniteRepeatable(
      animation = tween(680, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "drop_scale",
  )

  Button(
    onClick = onDropClick,
    shape = RoundedCornerShape(28.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = BrassGold,
      contentColor = DeskBevelBottom,
    ),
    border = BorderStroke(2.dp, BrassGoldBright),
    elevation = ButtonDefaults.buttonElevation(defaultElevation = 10.dp),
    modifier = modifier
      .scale(scale)
      .height(60.dp)
      .testTag("drop_pens_button"),
  ) {
    Icon(
      imageVector = Icons.Rounded.ArrowDownward,
      contentDescription = null,
      modifier = Modifier.size(22.dp),
    )
    Spacer(Modifier.width(8.dp))
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = stringResource(R.string.drop_pens_bn),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = stringResource(R.string.drop_pens_en),
        style = MaterialTheme.typography.labelSmall,
        color = DeskBevelBottom.copy(alpha = 0.78f),
      )
    }
  }
}

/** Glassmorphic Winner Celebration Popup with trophy, winning pen illustration, 4-player scoreboard, and actions. */
@Composable
fun WinnerPopupDialog(
  winner: PlayerState?,
  isDraw: Boolean,
  roundNumber: Int,
  players: List<PlayerState>,
  confetti: List<ConfettiPiece>,
  onNextRound: () -> Unit,
  onResetMatch: () -> Unit,
  onGoMenu: () -> Unit,
) {
  Dialog(
    onDismissRequest = {},
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = false,
      dismissOnClickOutside = false,
    ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      // Celebratory confetti sparkling brightly around the glassmorphic modal
      if (confetti.isNotEmpty()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          with(PenCanvasRenderer) {
            drawConfetti(confetti)
          }
        }
      }

      Surface(
        modifier = Modifier
          .padding(horizontal = 20.dp)
          .widthIn(max = 400.dp)
          .fillMaxWidth()
          .testTag("winner_popup_dialog"),
        shape = RoundedCornerShape(28.dp),
        color = SurfaceGlassHigh.copy(alpha = 0.94f),
        border = BorderStroke(1.8.dp, if (winner != null) BrassGoldBright else SurfaceCardBorder),
        shadowElevation = 20.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Trophy Emblem
          Box(
            modifier = Modifier
              .size(66.dp)
              .clip(CircleShape)
              .background(
                Brush.radialGradient(
                  colors = listOf(BrassGoldBright, BrassGold, BrassGoldDeep),
                ),
              )
              .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = null,
              tint = DeskBevelBottom,
              modifier = Modifier.size(38.dp),
            )
          }

          Spacer(Modifier.height(10.dp))

          // "অভিনন্দন!" Celebration Header
          Text(
            text = if (isDraw) stringResource(R.string.draw_bn) else stringResource(R.string.congrats_bn),
            style = MaterialTheme.typography.displaySmall,
            color = BrassGoldBright,
            textAlign = TextAlign.Center,
          )
          Text(
            text = if (isDraw) {
              stringResource(R.string.draw_en)
            } else {
              "${stringResource(R.string.congrats_en)} • রাউন্ড ${toBengaliDigits(roundNumber)}"
            },
            style = MaterialTheme.typography.labelMedium,
            color = ChalkMuted,
          )

          // Winner Name + Crisp Custom Canvas Illustration of the Winning Pen
          if (winner != null) {
            Spacer(Modifier.height(12.dp))
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = winner.style.primaryColor.copy(alpha = 0.18f),
              border = BorderStroke(1.2.dp, winner.style.lightColor.copy(alpha = 0.65f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = "${winner.nameBn} (${winner.nameEn})",
                  style = MaterialTheme.typography.titleLarge,
                  color = ChalkCream,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${stringResource(R.string.winner_subtitle_bn)} • ${winner.style.badgeBn}",
                  style = MaterialTheme.typography.labelSmall,
                  color = BrassGoldBright,
                )
                Spacer(Modifier.height(8.dp))
                Canvas(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                ) {
                  with(PenCanvasRenderer) {
                    drawBallpointPenGraphic(
                      style = winner.style,
                      center = Offset(size.width * 0.5f, size.height * 0.5f),
                      lengthPx = size.width * 0.72f,
                      radiusPx = 14f,
                      angleDeg = -4f,
                    )
                  }
                }
              }
            }
          }

          Spacer(Modifier.height(14.dp))

          // Updated 4-Player Scoreboard Table
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Black.copy(alpha = 0.25f),
            border = BorderStroke(1.dp, SurfaceSubtleBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)) {
              Text(
                text = stringResource(R.string.scoreboard_title),
                style = MaterialTheme.typography.labelLarge,
                color = BrassGoldBright,
                modifier = Modifier.padding(bottom = 6.dp),
              )
              val ranked = players.sortedWith(
                compareByDescending<PlayerState> { it.score }
                  .thenBy { if (!it.isEliminated) 0 else 1 }
                  .thenByDescending { it.eliminationOrder },
              )
              ranked.forEachIndexed { rankIdx, p ->
                val isRoundWinner = winner?.index == p.index
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isRoundWinner) BrassGold.copy(alpha = 0.16f) else Color.Transparent)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = toBengaliDigits(rankIdx + 1),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (rankIdx == 0) BrassGoldBright else ChalkMuted,
                    modifier = Modifier.width(20.dp),
                  )
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(p.style.lightColor),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = p.nameBn,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ChalkCream,
                    fontWeight = if (isRoundWinner) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                  )
                  Text(
                    text = if (isRoundWinner) {
                      stringResource(R.string.winner_badge_bn)
                    } else {
                      stringResource(R.string.eliminated_bn)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isRoundWinner) PowerGreen else ChalkMuted,
                    modifier = Modifier.padding(end = 10.dp),
                  )
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.10f),
                  ) {
                    Text(
                      text = "${toBengaliDigits(p.score)}",
                      style = MaterialTheme.typography.labelLarge,
                      color = BrassGoldBright,
                      modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                    )
                  }
                }
                if (rankIdx < ranked.lastIndex) {
                  HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                }
              }
            }
          }

          Spacer(Modifier.height(16.dp))

          // Primary CTA: Next Round ("আবার খেলুন")
          Button(
            onClick = onNextRound,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = BrassGold,
              contentColor = DeskBevelBottom,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("next_round_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = "${stringResource(R.string.next_round_bn)}  •  ${stringResource(R.string.next_round_en)}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }

          Spacer(Modifier.height(8.dp))

          // Secondary Actions: Reset Score & Main Menu
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = onResetMatch,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, SurfaceSubtleBorder),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = PowerRed),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("reset_match_button"),
            ) {
              Text(
                text = stringResource(R.string.reset_score_bn),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
              )
            }
            OutlinedButton(
              onClick = onGoMenu,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, SurfaceSubtleBorder),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = ChalkCream),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("winner_menu_button"),
            ) {
              Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(5.dp))
              Text(
                text = stringResource(R.string.menu_bn),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}

/** Quick Bilingual Rules Dialog explaining authentic classroom rules & tip/middle/tail spin physics. */
@Composable
fun RulesDialog(onDismiss: () -> Unit) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = SurfaceGlassHigh,
      border = BorderStroke(1.5.dp, SurfaceCardBorder),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("rules_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.rules_title_bn),
          style = MaterialTheme.typography.headlineMedium,
          color = BrassGoldBright,
        )
        RuleRow("১", "খাড়াভাবে ছাড়া: প্রতিটি রাউন্ডের শুরুতে ৪টি কলম টেবিলের মাঝে একসাথে উপর থেকে ছাড়া হবে।")
        RuleRow("২", "ঘূর্ণন ফিজিক্স: কলমের মাথায় বা পিছনে ধরে টানলে ঘুরবে (Spin!), মাঝে ধরলে সোজা যাবে।")
        RuleRow("৩", "পালা বদল: সব কলম পুরোপুরি থেমে গেলে পরের খেলোয়াড়ের পালা আসবে।")
        RuleRow("৪", "জয়: অন্যদের কলম কাঠের টেবিল থেকে নিচে ফেলে দিন—শেষ যে টিকে থাকবে, সেই চ্যাম্পিয়ন!")
        HorizontalDivider(color = SurfaceSubtleBorder)
        Text(
          text = "Flick from tip/tail for high spin, or from the center for straight power. Last pen on the wooden desk wins!",
          style = MaterialTheme.typography.bodyMedium,
          color = ChalkMuted,
        )
        Spacer(Modifier.height(4.dp))
        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = DeskBevelBottom),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("rules_close_button"),
        ) {
          Text(
            text = stringResource(R.string.rules_close_bn),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
private fun RuleRow(numBn: String, text: String) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier = Modifier
        .size(22.dp)
        .clip(CircleShape)
        .background(BrassGold.copy(alpha = 0.22f)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = numBn,
        style = MaterialTheme.typography.labelSmall,
        color = BrassGoldBright,
        fontWeight = FontWeight.Bold,
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = ChalkCream,
      modifier = Modifier.weight(1f),
    )
  }
}

/** Confirmation dialog before resetting match scores to zero. */
@Composable
fun ResetConfirmDialog(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = SurfaceGlassHigh,
      border = BorderStroke(1.2.dp, SurfaceCardBorder),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "স্কোর রিসেট করবেন?",
          style = MaterialTheme.typography.titleLarge,
          color = ChalkCream,
        )
        Text(
          text = "Reset all 4 players' saved scores and start from Round 1?",
          style = MaterialTheme.typography.bodyMedium,
          color = ChalkMuted,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
            Text("বাতিল • Cancel", color = ChalkMuted)
          }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = onConfirm,
            colors = ButtonDefaults.buttonColors(containerColor = PowerRed, contentColor = Color.White),
            modifier = Modifier
              .height(48.dp)
              .testTag("confirm_reset_button"),
          ) {
            Text("রিসেট • Reset")
          }
        }
      }
    }
  }
}
