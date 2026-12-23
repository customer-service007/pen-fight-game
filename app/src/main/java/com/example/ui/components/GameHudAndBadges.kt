package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.DeskSide
import com.example.game.model.DragAimState
import com.example.game.model.PlayerState
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ChalkCream
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.PowerAmber
import com.example.ui.theme.PowerGreen
import com.example.ui.theme.PowerRed
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceSubtleBorder
import kotlin.math.abs
import kotlin.math.roundToInt

/** Compact, non-intrusive top game board showing round, 4-player live status/scores, and utility icons. */
@Composable
fun TopGameHud(
  roundNumber: Int,
  players: List<PlayerState>,
  activePlayerIndex: Int,
  soundEnabled: Boolean,
  onMenuClick: () -> Unit,
  onSoundToggle: () -> Unit,
  onQuickRedrop: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 6.dp),
    shape = RoundedCornerShape(18.dp),
    color = SurfaceGlass,
    tonalElevation = 6.dp,
    border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceSubtleBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(
        onClick = onMenuClick,
        modifier = Modifier.testTag("hud_menu_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = stringResource(R.string.back_to_menu_desc),
          tint = ChalkCream,
          modifier = Modifier.size(22.dp),
        )
      }

      // Round badge + 4 player live score pills
      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "${stringResource(R.string.round_label_bn)} ${toBengaliDigits(roundNumber)}  •  R$roundNumber",
          style = MaterialTheme.typography.labelSmall,
          color = BrassGoldBright,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          players.forEach { p ->
            val isTurn = p.index == activePlayerIndex && !p.isEliminated
            val pillScale by animateFloatAsState(
              targetValue = if (isTurn) 1.07f else 1f,
              animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
              label = "hud_pill_scale",
            )
            Box(
              modifier = Modifier
                .scale(pillScale)
                .alpha(if (p.isEliminated) 0.42f else 1f)
                .clip(RoundedCornerShape(10.dp))
                .background(
                  if (isTurn) p.style.primaryColor.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.06f),
                )
                .border(
                  width = if (isTurn) 1.4.dp else 0.8.dp,
                  color = if (isTurn) BrassGoldBright else Color.White.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(10.dp),
                )
                .padding(horizontal = 7.dp, vertical = 3.dp),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (p.isEliminated) ChalkMuted else p.style.lightColor),
                )
                Text(
                  text = "P${p.index + 1}:${p.score}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (p.isEliminated) ChalkMuted else ChalkCream,
                  fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Medium,
                  textDecoration = if (p.isEliminated) TextDecoration.LineThrough else TextDecoration.None,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onQuickRedrop,
          modifier = Modifier.testTag("hud_redrop_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.restart_round_desc),
            tint = ChalkCream,
            modifier = Modifier.size(21.dp),
          )
        }
        IconButton(
          onClick = onSoundToggle,
          modifier = Modifier.testTag("hud_sound_toggle"),
        ) {
          Icon(
            imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
            contentDescription = stringResource(
              if (soundEnabled) R.string.sound_on_desc else R.string.sound_off_desc,
            ),
            tint = if (soundEnabled) BrassGoldBright else ChalkMuted,
            modifier = Modifier.size(21.dp),
          )
        }
      }
    }
  }
}

/** Player seat badge placed around each of the 4 sides of the classroom desk. */
@Composable
fun DeskPlayerBadge(
  player: PlayerState,
  isActiveTurn: Boolean,
  modifier: Modifier = Modifier,
) {
  val isSide = player.side == DeskSide.LEFT || player.side == DeskSide.RIGHT
  val borderColor = when {
    player.isEliminated -> Color.White.copy(alpha = 0.12f)
    isActiveTurn -> BrassGoldBright
    else -> player.style.lightColor.copy(alpha = 0.55f)
  }
  val bgColor = when {
    player.isEliminated -> SurfaceGlass.copy(alpha = 0.55f)
    isActiveTurn -> player.style.darkColor.copy(alpha = 0.90f)
    else -> SurfaceGlass.copy(alpha = 0.82f)
  }

  Box(
    modifier = modifier
      .alpha(if (player.isEliminated) 0.5f else 1f)
      .then(if (isSide) Modifier.rotate(if (player.side == DeskSide.LEFT) -90f else 90f) else Modifier)
      .clip(RoundedCornerShape(14.dp))
      .background(bgColor)
      .border(width = if (isActiveTurn) 1.8.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(14.dp))
      .padding(horizontal = 10.dp, vertical = 4.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (player.isEliminated) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.eliminated_bn),
          tint = PowerRed,
          modifier = Modifier.size(13.dp),
        )
      } else {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(player.style.lightColor)
            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
        )
      }
      if (player.isBot && !player.isEliminated) {
        Icon(
          imageVector = Icons.Rounded.SmartToy,
          contentDescription = null,
          tint = ChalkCream.copy(alpha = 0.85f),
          modifier = Modifier.size(12.dp),
        )
      }
      Text(
        text = "${player.nameBn} • ${player.style.badgeBn}",
        style = MaterialTheme.typography.labelSmall,
        color = if (isActiveTurn) BrassGoldBright else ChalkCream,
        fontWeight = if (isActiveTurn) FontWeight.Bold else FontWeight.SemiBold,
        textDecoration = if (player.isEliminated) TextDecoration.LineThrough else TextDecoration.None,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/** Real-time color-coded Power & Spin pill displayed while pulling back a pen flick. */
@Composable
fun FlickPowerPill(
  aim: DragAimState?,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = aim != null,
    enter = fadeIn() + scaleIn(initialScale = 0.88f),
    exit = fadeOut() + scaleOut(targetScale = 0.9f),
    modifier = modifier,
  ) {
    val current = aim ?: return@AnimatedVisibility
    val pct = (current.powerFraction * 100f).roundToInt().coerceIn(0, 100)
    val spinPct = (abs(current.spinPreview) * 100f).roundToInt().coerceIn(0, 100)
    val powerColor = when {
      !current.isValidShot -> ChalkMuted
      current.powerFraction < 0.42f -> PowerGreen
      current.powerFraction < 0.74f -> PowerAmber
      else -> PowerRed
    }

    Surface(
      shape = RoundedCornerShape(20.dp),
      color = SurfaceGlass,
      border = androidx.compose.foundation.BorderStroke(1.2.dp, powerColor.copy(alpha = 0.7f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (!current.isValidShot && !current.isAiPreview) {
          Text(
            text = stringResource(R.string.cancel_shot_hint),
            style = MaterialTheme.typography.labelMedium,
            color = ChalkMuted,
            maxLines = 1,
          )
        } else {
          // Power meter bar
          Text(
            text = "$pct%",
            style = MaterialTheme.typography.labelLarge,
            color = powerColor,
            fontWeight = FontWeight.Bold,
          )
          Box(
            modifier = Modifier
              .width(72.dp)
              .height(8.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(Color.White.copy(alpha = 0.14f)),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(current.powerFraction.coerceIn(0.05f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(powerColor),
            )
          }
          if (spinPct >= 14) {
            Text(
              text = "ঘূর্ণন $spinPct%",
              style = MaterialTheme.typography.labelSmall,
              color = BrassGoldBright,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

/** Converts Arabic numerals to crisp Bengali digits for authentic localized badges. */
fun toBengaliDigits(number: Int): String {
  val digits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
  return number.toString().map { ch ->
    if (ch in '0'..'9') digits[ch - '0'] else ch
  }.joinToString("")
}
