package com.example.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.game.PenFightViewModel
import com.example.game.model.DeskSide
import com.example.game.model.GameScreen
import com.example.game.model.RoundPhase
import com.example.ui.arena.ArenaTransform
import com.example.ui.arena.DeskCanvasRenderer
import com.example.ui.arena.PenCanvasRenderer
import com.example.ui.components.DeskPlayerBadge
import com.example.ui.components.DropPensButton
import com.example.ui.components.FlickPowerPill
import com.example.ui.components.MainMenuOverlay
import com.example.ui.components.ResetConfirmDialog
import com.example.ui.components.RulesDialog
import com.example.ui.components.TopGameHud
import com.example.ui.components.WinnerPopupDialog
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ChalkCream
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.FloorSlateDeep
import com.example.ui.theme.PowerRed
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceSubtleBorder
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun PenFightApp(
  viewModel: PenFightViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val view = LocalView.current
  val density = LocalDensity.current

  // Wire tactile haptics to ViewModel without needing any dangerous permissions
  DisposableEffect(viewModel, view) {
    viewModel.onHapticEvent = { type ->
      val feedback = when (type) {
        PenFightViewModel.HapticType.LIGHT_TAP -> HapticFeedbackConstants.CLOCK_TICK
        PenFightViewModel.HapticType.FLICK_LAUNCH -> HapticFeedbackConstants.KEYBOARD_TAP
        PenFightViewModel.HapticType.COLLISION -> HapticFeedbackConstants.VIRTUAL_KEY
        PenFightViewModel.HapticType.FALL_OFF -> HapticFeedbackConstants.LONG_PRESS
        PenFightViewModel.HapticType.VICTORY -> HapticFeedbackConstants.CONFIRM
      }
      view.performHapticFeedback(feedback)
    }
    onDispose {
      viewModel.onHapticEvent = null
    }
  }

  // Handle system back button cleanly inside game screen
  BackHandler(enabled = uiState.screen == GameScreen.PLAYING) {
    when {
      uiState.showResetConfirm -> viewModel.dismissResetMatch()
      uiState.showRulesDialog -> viewModel.setRulesDialogVisible(false)
      else -> viewModel.goToMenu()
    }
  }

  // Continuous 60/120Hz frame loop driving physics, particles, confetti, and pulsing visuals
  var pulseTime by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(Unit) {
    var lastNanos = 0L
    while (true) {
      withFrameNanos { nowNanos ->
        if (lastNanos != 0L) {
          val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
          pulseTime += dt * 3.8f
          viewModel.onFrame(dt)
        }
        lastNanos = nowNanos
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(FloorSlateDeep),
  ) {
    // Adaptive full-bleed Classroom Arena Canvas
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val widthPx = with(density) { maxWidth.toPx() }
      val heightPx = with(density) { maxHeight.toPx() }

      val safePadding = WindowInsets.safeDrawing.asPaddingValues()
      val sidePadPx = with(density) { 46.dp.toPx() }
      val topPadPx = with(density) {
        if (uiState.screen == GameScreen.PLAYING) {
          (safePadding.calculateTopPadding() + 108.dp).toPx()
        } else {
          (safePadding.calculateTopPadding() + 44.dp).toPx()
        }
      }
      val bottomPadPx = with(density) {
        if (uiState.screen == GameScreen.PLAYING) {
          (safePadding.calculateBottomPadding() + 86.dp).toPx()
        } else {
          (safePadding.calculateBottomPadding() + 44.dp).toPx()
        }
      }
      val transform = remember(widthPx, heightPx, sidePadPx, topPadPx, bottomPadPx) {
        ArenaTransform.compute(
          canvasWidth = widthPx,
          canvasHeight = heightPx,
          sidePaddingPx = sidePadPx,
          topPaddingPx = topPadPx,
          bottomPaddingPx = bottomPadPx,
        )
      }
      val currentTransform by rememberUpdatedState(transform)
      val currentPhase by rememberUpdatedState(uiState.phase)
      val currentScreen by rememberUpdatedState(uiState.screen)

      // Subtle micro screen-shake on powerful flicks, collisions & desk edge fall-offs
      val shakePx = uiState.screenShake * with(density) { 8.dp.toPx() }
      val shakeX = if (shakePx > 0.2f) sin(pulseTime * 19f) * shakePx else 0f
      val shakeY = if (shakePx > 0.2f) sin(pulseTime * 27f + 1.2f) * shakePx else 0f

      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .offset { IntOffset(shakeX.roundToInt(), shakeY.roundToInt()) }
          .pointerInput(Unit) {
            detectDragGestures(
              onDragStart = { startOffset ->
                if (currentScreen == GameScreen.PLAYING && currentPhase == RoundPhase.AIMING) {
                  val world = currentTransform.screenToWorld(startOffset.x, startOffset.y)
                  viewModel.onDragStart(world.x, world.y)
                }
              },
              onDrag = { change, _ ->
                if (currentScreen == GameScreen.PLAYING && currentPhase == RoundPhase.AIMING) {
                  change.consume()
                  val world = currentTransform.screenToWorld(change.position.x, change.position.y)
                  viewModel.onDragMove(world.x, world.y)
                }
              },
              onDragEnd = {
                viewModel.onDragEnd()
              },
              onDragCancel = {
                viewModel.onDragCancel()
              },
            )
          },
      ) {
        // 1. Classroom tiled slate floor (drop-off zone visible on all 4 sides)
        with(DeskCanvasRenderer) {
          drawClassroomFloor()
        }

        // 2. Warm honey-teak wooden desk with active player glow side
        val activePlayer = if (uiState.screen == GameScreen.PLAYING &&
          (uiState.phase == RoundPhase.AIMING || uiState.phase == RoundPhase.AI_THINKING)
        ) {
          uiState.players.getOrNull(uiState.activePlayerIndex)
        } else null

        with(DeskCanvasRenderer) {
          drawWoodenDesk(
            transform = transform,
            activeSide = activePlayer?.side,
            activeColor = activePlayer?.style?.lightColor,
            pulsePhase = pulseTime,
          )
        }

        // 3. Draw pens ordered by height so falling pens tuck behind resting pens
        val isAwaitingHuman = uiState.screen == GameScreen.PLAYING &&
          uiState.phase == RoundPhase.AIMING &&
          uiState.players.getOrNull(uiState.activePlayerIndex)?.isBot == false

        val sortedPens = uiState.pens.sortedBy { it.z }
        sortedPens.forEach { pen ->
          val isActivePen = uiState.screen == GameScreen.PLAYING &&
            pen.playerIndex == uiState.activePlayerIndex &&
            (uiState.phase == RoundPhase.AIMING || uiState.phase == RoundPhase.AI_THINKING)
          with(PenCanvasRenderer) {
            drawPen(
              pen = pen,
              transform = transform,
              isActive = isActivePen,
              isAwaitingHumanInput = isAwaitingHuman && isActivePen,
              pulsePhase = pulseTime,
            )
          }
        }

        // 4. Slingshot aiming guides (hit-point dot, dotted arrow, spin arc, power meter)
        val aim = uiState.dragAim
        if (aim != null && uiState.screen == GameScreen.PLAYING) {
          val activePen = uiState.pens.getOrNull(aim.playerIndex)
          if (activePen != null) {
            with(PenCanvasRenderer) {
              drawSlingshotAim(aim = aim, activePen = activePen, transform = transform)
            }
          }
        }

        // 5. Impact sparks & edge dust particles
        with(PenCanvasRenderer) {
          drawSparks(particles = uiState.particles, transform = transform)
        }
      }

      // 4-Side Desk Player Badges anchored right around the bevelled desk edges during play
      if (uiState.screen == GameScreen.PLAYING && uiState.players.size == 4) {
        val rect = transform.deskRect
        val badgeOffsetPx = with(density) { 26.dp.toPx() }
        val activeIdx = uiState.activePlayerIndex
        val highlightTurn = uiState.phase == RoundPhase.AIMING || uiState.phase == RoundPhase.AI_THINKING

        uiState.players.forEach { player ->
          val isTurn = highlightTurn && player.index == activeIdx && !player.isEliminated
          val centerOffset = when (player.side) {
            DeskSide.BOTTOM -> IntOffset(
              x = rect.center.x.roundToInt(),
              y = (rect.bottom + badgeOffsetPx).roundToInt(),
            )
            DeskSide.TOP -> IntOffset(
              x = rect.center.x.roundToInt(),
              y = (rect.top - badgeOffsetPx).roundToInt(),
            )
            DeskSide.LEFT -> IntOffset(
              x = (rect.left - badgeOffsetPx * 0.86f).roundToInt(),
              y = rect.center.y.roundToInt(),
            )
            DeskSide.RIGHT -> IntOffset(
              x = (rect.right + badgeOffsetPx * 0.86f).roundToInt(),
              y = rect.center.y.roundToInt(),
            )
          }

          AnchorBadgeAt(
            anchorX = centerOffset.x,
            anchorY = centerOffset.y,
          ) {
            DeskPlayerBadge(player = player, isActiveTurn = isTurn)
          }
        }
      }
    }

    // Active Game Safe-Area HUD & Floating Phase Controls
    if (uiState.screen == GameScreen.PLAYING) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        TopGameHud(
          roundNumber = uiState.roundNumber,
          players = uiState.players,
          activePlayerIndex = uiState.activePlayerIndex,
          soundEnabled = uiState.soundEnabled,
          onMenuClick = viewModel::goToMenu,
          onSoundToggle = viewModel::toggleSound,
          onQuickRedrop = viewModel::startNextRound,
        )

        // Transient Elimination Banner
        AnimatedVisibility(
          visible = uiState.lastEventMessageBn != null,
          enter = fadeIn() + slideInVertically { -it / 2 },
          exit = fadeOut() + slideOutVertically { -it / 2 },
        ) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = PowerRed.copy(alpha = 0.90f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
            modifier = Modifier.padding(top = 4.dp),
          ) {
            Text(
              text = "${uiState.lastEventMessageBn.orEmpty()}  •  ${uiState.lastEventMessageEn.orEmpty()}",
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        }

        // Box occupying middle arena space for centered "Drop Pens!" button & bottom status hints
        Box(
          modifier = Modifier
            .weight(1f)
            .padding(horizontal = 16.dp),
        ) {
          // Opening Upright Drop Button right over the center gathered pens
          androidx.compose.animation.AnimatedVisibility(
            visible = uiState.phase == RoundPhase.DROP_READY,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
              .align(Alignment.Center)
              .offset(y = 74.dp),
          ) {
            DropPensButton(onDropClick = viewModel::triggerOpeningDrop)
          }

          // Live Power & Spin meter while pulling back a flick
          FlickPowerPill(
            aim = uiState.dragAim,
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 14.dp),
          )

          // Concise Turn Instruction Pill when waiting to drag or AI aiming
          val activePlayer = uiState.players.getOrNull(uiState.activePlayerIndex)
          if (uiState.dragAim == null && activePlayer != null && !activePlayer.isEliminated &&
            (uiState.phase == RoundPhase.AIMING || uiState.phase == RoundPhase.AI_THINKING)
          ) {
            Box(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(SurfaceGlass.copy(alpha = 0.86f))
                .border(1.dp, SurfaceSubtleBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
              val isBot = uiState.phase == RoundPhase.AI_THINKING
              Text(
                text = if (isBot) {
                  "${activePlayer.nameBn}: ${stringResource(R.string.ai_thinking_bn)}  •  ${stringResource(R.string.ai_thinking_en)}"
                } else {
                  "${activePlayer.nameBn}: ${stringResource(R.string.drag_hint_bn)}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isBot) ChalkMuted else BrassGoldBright,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // Start Screen Overlay (Menu)
    AnimatedVisibility(
      visible = uiState.screen == GameScreen.MENU,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        MainMenuOverlay(
          soundEnabled = uiState.soundEnabled,
          totalRoundsPlayed = uiState.totalRoundsPlayed,
          onStartMode = viewModel::startGame,
          onToggleSound = viewModel::toggleSound,
          onShowRules = { viewModel.setRulesDialogVisible(true) },
        )
      }
    }

    // Glassmorphic Winner Celebration Popup with foreground confetti burst
    if (uiState.screen == GameScreen.PLAYING && uiState.phase == RoundPhase.ROUND_OVER) {
      val winner = uiState.winnerIndex?.let { idx -> uiState.players.getOrNull(idx) }
      WinnerPopupDialog(
        winner = winner,
        isDraw = uiState.isDrawRound,
        roundNumber = uiState.roundNumber,
        players = uiState.players,
        confetti = uiState.confetti,
        onNextRound = viewModel::startNextRound,
        onResetMatch = viewModel::requestResetMatch,
        onGoMenu = viewModel::goToMenu,
      )
    }

    if (uiState.showRulesDialog) {
      RulesDialog(onDismiss = { viewModel.setRulesDialogVisible(false) })
    }

    if (uiState.showResetConfirm) {
      ResetConfirmDialog(
        onConfirm = viewModel::confirmResetMatch,
        onDismiss = viewModel::dismissResetMatch,
      )
    }
  }
}

/** Places a composable centered accurately around the given pixel anchor (anchorX, anchorY). */
@Composable
private fun AnchorBadgeAt(
  anchorX: Int,
  anchorY: Int,
  content: @Composable () -> Unit,
) {
  androidx.compose.ui.layout.Layout(
    content = content,
  ) { measurables, constraints ->
    val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
    val w = placeables.maxOfOrNull { it.width } ?: 0
    val h = placeables.maxOfOrNull { it.height } ?: 0
    layout(0, 0) {
      placeables.forEach { p ->
        p.place(anchorX - w / 2, anchorY - h / 2)
      }
    }
  }
}
