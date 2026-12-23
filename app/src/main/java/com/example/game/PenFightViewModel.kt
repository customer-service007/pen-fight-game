package com.example.game

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.ai.PenAiController
import com.example.game.audio.PenAudioEngine
import com.example.game.data.ScorePreferences
import com.example.game.model.ConfettiPiece
import com.example.game.model.DeskSide
import com.example.game.model.DragAimState
import com.example.game.model.GameMode
import com.example.game.model.GameScreen
import com.example.game.model.GameUiState
import com.example.game.model.PenBody
import com.example.game.model.PenStyle
import com.example.game.model.PhysicsEvent
import com.example.game.model.PlayerState
import com.example.game.model.RoundPhase
import com.example.game.model.SparkParticle
import com.example.game.physics.PenPhysicsEngine
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.PenBlueLight
import com.example.ui.theme.PenGreenLight
import com.example.ui.theme.PenRedLight
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class PenFightViewModel(application: Application) : AndroidViewModel(application) {

  private val prefs = ScorePreferences(application)
  private val audio = PenAudioEngine(application)

  private val _uiState = MutableStateFlow(buildInitialState())
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  // Lightweight callback for tactile haptics fired from UI layer
  var onHapticEvent: ((HapticType) -> Unit)? = null

  private var aiJob: Job? = null
  private var toastJob: Job? = null
  private var eliminationCounter = 0
  private var activeDragHitOffset = 0f
  private var activeDragHitX = 0f
  private var activeDragHitY = 0f
  private var lastCollisionSoundMs = 0L
  private var lastBounceSoundMs = 0L

  enum class HapticType {
    LIGHT_TAP,
    FLICK_LAUNCH,
    COLLISION,
    FALL_OFF,
    VICTORY,
  }

  private fun buildInitialState(): GameUiState {
    val lastMode = prefs.loadLastMode()
    val soundOn = prefs.isSoundEnabled()
    audio.setEnabled(soundOn)
    return GameUiState(
      screen = GameScreen.MENU,
      mode = lastMode,
      phase = RoundPhase.DROP_READY,
      roundNumber = prefs.loadRoundsPlayed(lastMode) + 1,
      players = buildPlayers(lastMode, prefs.loadScores(lastMode)),
      pens = PenPhysicsEngine.createMenuShowcasePens(),
      soundEnabled = soundOn,
      totalRoundsPlayed = prefs.loadRoundsPlayed(lastMode),
    )
  }

  private fun buildPlayers(mode: GameMode, scores: List<Int>): List<PlayerState> {
    val isVsAi = mode == GameMode.VS_AI
    return listOf(
      PlayerState(
        index = 0,
        side = DeskSide.BOTTOM,
        style = PenStyle.BLUE,
        nameBn = if (isVsAi) "তুমি" else "বন্ধু ১",
        nameEn = if (isVsAi) "You" else "Player 1",
        isBot = false,
        score = scores.getOrElse(0) { 0 },
      ),
      PlayerState(
        index = 1,
        side = DeskSide.LEFT,
        style = PenStyle.RED,
        nameBn = if (isVsAi) "বট ১" else "বন্ধু ২",
        nameEn = if (isVsAi) "Bot 1" else "Player 2",
        isBot = isVsAi,
        score = scores.getOrElse(1) { 0 },
      ),
      PlayerState(
        index = 2,
        side = DeskSide.TOP,
        style = PenStyle.GREEN,
        nameBn = if (isVsAi) "বট ২" else "বন্ধু ৩",
        nameEn = if (isVsAi) "Bot 2" else "Player 3",
        isBot = isVsAi,
        score = scores.getOrElse(2) { 0 },
      ),
      PlayerState(
        index = 3,
        side = DeskSide.RIGHT,
        style = PenStyle.BLACK_GOLD,
        nameBn = if (isVsAi) "বট ৩" else "বন্ধু ৪",
        nameEn = if (isVsAi) "Bot 3" else "Player 4",
        isBot = isVsAi,
        score = scores.getOrElse(3) { 0 },
      ),
    )
  }

  fun startGame(mode: GameMode) {
    aiJob?.cancel()
    toastJob?.cancel()
    prefs.saveLastMode(mode)
    val scores = prefs.loadScores(mode)
    val roundsPlayed = prefs.loadRoundsPlayed(mode)
    eliminationCounter = 0
    _uiState.value = GameUiState(
      screen = GameScreen.PLAYING,
      mode = mode,
      phase = RoundPhase.DROP_READY,
      roundNumber = roundsPlayed + 1,
      players = buildPlayers(mode, scores),
      pens = PenPhysicsEngine.createUprightGatheredPens(),
      activePlayerIndex = 0,
      soundEnabled = _uiState.value.soundEnabled,
      totalRoundsPlayed = roundsPlayed,
    )
    audio.playTurnCue()
    onHapticEvent?.invoke(HapticType.LIGHT_TAP)
  }

  fun goToMenu() {
    aiJob?.cancel()
    toastJob?.cancel()
    _uiState.update { state ->
      state.copy(
        screen = GameScreen.MENU,
        phase = RoundPhase.DROP_READY,
        pens = PenPhysicsEngine.createMenuShowcasePens(),
        dragAim = null,
        particles = emptyList(),
        confetti = emptyList(),
        screenShake = 0f,
        showResetConfirm = false,
        lastEventMessageBn = null,
        lastEventMessageEn = null,
      )
    }
  }

  fun triggerOpeningDrop() {
    val state = _uiState.value
    if (state.phase != RoundPhase.DROP_READY) return
    val droppedPens = PenPhysicsEngine.releaseUprightDrop(state.pens)
    _uiState.update {
      it.copy(
        phase = RoundPhase.DROPPING,
        pens = droppedPens,
        dragAim = null,
        lastEventMessageBn = null,
        lastEventMessageEn = null,
      )
    }
    audio.playDeskBounce(0.85f)
    onHapticEvent?.invoke(HapticType.LIGHT_TAP)
  }

  fun startNextRound() {
    aiJob?.cancel()
    toastJob?.cancel()
    val state = _uiState.value
    eliminationCounter = 0
    val freshPlayers = state.players.map { it.copy(isEliminated = false, eliminationOrder = 0) }
    val nextStarter = (state.winnerIndex ?: ((state.roundNumber - 1) % 4)) % 4
    _uiState.update {
      it.copy(
        phase = RoundPhase.DROP_READY,
        roundNumber = it.totalRoundsPlayed + 1,
        players = freshPlayers,
        pens = PenPhysicsEngine.createUprightGatheredPens(),
        activePlayerIndex = nextStarter,
        winnerIndex = null,
        isDrawRound = false,
        dragAim = null,
        particles = emptyList(),
        confetti = emptyList(),
        screenShake = 0f,
        showResetConfirm = false,
        lastEventMessageBn = null,
        lastEventMessageEn = null,
      )
    }
    audio.playTurnCue()
    onHapticEvent?.invoke(HapticType.LIGHT_TAP)
  }

  fun requestResetMatch() {
    _uiState.update { it.copy(showResetConfirm = true) }
  }

  fun dismissResetMatch() {
    _uiState.update { it.copy(showResetConfirm = false) }
  }

  fun confirmResetMatch() {
    aiJob?.cancel()
    toastJob?.cancel()
    val mode = _uiState.value.mode
    val zeroScores = listOf(0, 0, 0, 0)
    prefs.saveScores(mode, zeroScores)
    prefs.saveRoundsPlayed(mode, 0)
    eliminationCounter = 0
    _uiState.update {
      it.copy(
        phase = RoundPhase.DROP_READY,
        roundNumber = 1,
        totalRoundsPlayed = 0,
        players = buildPlayers(mode, zeroScores),
        pens = PenPhysicsEngine.createUprightGatheredPens(),
        activePlayerIndex = 0,
        winnerIndex = null,
        isDrawRound = false,
        dragAim = null,
        particles = emptyList(),
        confetti = emptyList(),
        screenShake = 0f,
        showResetConfirm = false,
        lastEventMessageBn = null,
        lastEventMessageEn = null,
      )
    }
    audio.playTurnCue()
  }

  fun toggleSound() {
    val next = !_uiState.value.soundEnabled
    prefs.setSoundEnabled(next)
    audio.setEnabled(next)
    _uiState.update { it.copy(soundEnabled = next) }
    if (next) audio.playTurnCue()
  }

  fun setRulesDialogVisible(visible: Boolean) {
    _uiState.update { it.copy(showRulesDialog = visible) }
  }

  /** Called every frame by the Compose frame loop with elapsed delta seconds. */
  fun onFrame(dt: Float) {
    val state = _uiState.value
    if (state.screen != GameScreen.PLAYING) return

    val updatedShake = (state.screenShake - dt * 3.8f).coerceAtLeast(0f)
    val updatedParticles = stepParticles(state.particles, dt)
    val updatedConfetti = if (state.phase == RoundPhase.ROUND_OVER) {
      stepConfetti(state.confetti, dt)
    } else {
      emptyList()
    }

    if (state.phase == RoundPhase.DROPPING || state.phase == RoundPhase.SIMULATING) {
      val isDropPhase = state.phase == RoundPhase.DROPPING
      val stepResult = PenPhysicsEngine.step(state.pens, dt, isDropPhase = isDropPhase)

      var newShake = updatedShake
      val newParticles = updatedParticles.toMutableList()
      var updatedPlayers = state.players
      val nowMs = System.currentTimeMillis()

      for (event in stepResult.events) {
        when (event) {
          is PhysicsEvent.PenCollision -> {
            if (nowMs - lastCollisionSoundMs > 45L) {
              audio.playCollision(event.intensity)
              lastCollisionSoundMs = nowMs
            }
            if (event.intensity > 0.35f) {
              onHapticEvent?.invoke(HapticType.COLLISION)
              newShake = maxOf(newShake, event.intensity * 0.48f)
            }
            spawnSparks(newParticles, event.x, event.y, event.intensity, BrassGoldBright)
          }

          is PhysicsEvent.DeskBounce -> {
            if (nowMs - lastBounceSoundMs > 45L) {
              audio.playDeskBounce(event.intensity)
              lastBounceSoundMs = nowMs
            }
            if (event.intensity > 0.55f) {
              newShake = maxOf(newShake, event.intensity * 0.28f)
            }
          }

          is PhysicsEvent.PenFallOff -> {
            audio.playFallOff()
            onHapticEvent?.invoke(HapticType.FALL_OFF)
            newShake = maxOf(newShake, 0.55f)
            val penColor = PenStyle.entries.getOrNull(event.playerIndex)?.lightColor ?: BrassGoldBright
            spawnSparks(newParticles, event.x, event.y, 0.9f, penColor)
            val fallingPlayer = updatedPlayers.getOrNull(event.playerIndex)
            if (fallingPlayer != null && !fallingPlayer.isEliminated) {
              eliminationCounter += 1
              val order = eliminationCounter
              updatedPlayers = updatedPlayers.map { p ->
                if (p.index == event.playerIndex) {
                  p.copy(isEliminated = true, eliminationOrder = order)
                } else p
              }
              showTransientEvent(
                "${fallingPlayer.nameBn} পড়ে গেছে!",
                "${fallingPlayer.nameEn} is out!",
                fallingPlayer.index,
              )
            }
          }
        }
      }

      if (stepResult.allSettled) {
        if (isDropPhase) {
          val firstPlayer = findNextAlivePlayer(updatedPlayers, state.activePlayerIndex - 1) ?: 0
          _uiState.update {
            it.copy(
              phase = if (updatedPlayers[firstPlayer].isBot) RoundPhase.AI_THINKING else RoundPhase.AIMING,
              pens = stepResult.pens,
              players = updatedPlayers,
              activePlayerIndex = firstPlayer,
              particles = newParticles,
              screenShake = newShake,
            )
          }
          audio.playTurnCue()
          if (updatedPlayers[firstPlayer].isBot) {
            scheduleAiTurn(firstPlayer)
          }
        } else {
          // Turn simulation finished — check winners or advance turn
          val alive = updatedPlayers.filter { !it.isEliminated }
          when {
            alive.size <= 1 -> {
              concludeRound(
                pens = stepResult.pens,
                players = updatedPlayers,
                winner = alive.firstOrNull(),
                particles = newParticles,
                shake = newShake,
              )
            }
            else -> {
              val nextIdx = findNextAlivePlayer(updatedPlayers, state.activePlayerIndex) ?: alive.first().index
              val isNextBot = updatedPlayers[nextIdx].isBot
              _uiState.update {
                it.copy(
                  phase = if (isNextBot) RoundPhase.AI_THINKING else RoundPhase.AIMING,
                  pens = stepResult.pens,
                  players = updatedPlayers,
                  activePlayerIndex = nextIdx,
                  particles = newParticles,
                  screenShake = newShake,
                )
              }
              audio.playTurnCue()
              if (isNextBot) {
                scheduleAiTurn(nextIdx)
              }
            }
          }
        }
      } else {
        _uiState.update {
          it.copy(
            pens = stepResult.pens,
            players = updatedPlayers,
            particles = newParticles,
            screenShake = newShake,
          )
        }
      }
    } else if (updatedShake != state.screenShake || updatedParticles.size != state.particles.size ||
      updatedParticles.isNotEmpty() || updatedConfetti.isNotEmpty()
    ) {
      _uiState.update {
        it.copy(
          screenShake = updatedShake,
          particles = updatedParticles,
          confetti = updatedConfetti,
        )
      }
    }
  }

  private fun concludeRound(
    pens: List<PenBody>,
    players: List<PlayerState>,
    winner: PlayerState?,
    particles: List<SparkParticle>,
    shake: Float,
  ) {
    val state = _uiState.value
    val newTotalRounds = state.totalRoundsPlayed + 1
    prefs.saveRoundsPlayed(state.mode, newTotalRounds)

    val updatedPlayers =
      if (winner != null) {
        val nextList = players.map { p ->
          if (p.index == winner.index) p.copy(score = p.score + 1) else p
        }
        prefs.saveScores(state.mode, nextList.map { it.score })
        nextList
      } else {
        players
      }

    val confetti = if (winner != null) createConfettiBurst() else emptyList()
    _uiState.update {
      it.copy(
        phase = RoundPhase.ROUND_OVER,
        pens = pens,
        players = updatedPlayers,
        winnerIndex = winner?.index,
        isDrawRound = winner == null,
        dragAim = null,
        particles = particles,
        confetti = confetti,
        screenShake = shake,
        totalRoundsPlayed = newTotalRounds,
      )
    }
    audio.playVictory()
    onHapticEvent?.invoke(HapticType.VICTORY)
  }

  private fun scheduleAiTurn(botIndex: Int) {
    aiJob?.cancel()
    aiJob = viewModelScope.launch {
      delay(480L)
      val snap = _uiState.value
      if (snap.screen != GameScreen.PLAYING || snap.phase != RoundPhase.AI_THINKING || snap.activePlayerIndex != botIndex) {
        return@launch
      }
      val botPen = snap.pens.getOrNull(botIndex) ?: return@launch
      if (botPen.isEliminated || botPen.isFalling) return@launch

      val plan = PenAiController.planShot(botPen, snap.pens)

      // Smoothly animate slingshot pullback so human player sees where the AI aims!
      val steps = 16
      for (s in 1..steps) {
        val t = s.toFloat() / steps
        val ease = 1f - (1f - t) * (1f - t)
        val curPullX = plan.hitWorldX + (plan.pullWorldX - plan.hitWorldX) * ease
        val curPullY = plan.hitWorldY + (plan.pullWorldY - plan.hitWorldY) * ease
        val curPower = plan.powerFraction * ease
        val spinPreview = PenPhysicsEngine.computeSpinPreview(botPen, plan.hitWorldX, plan.hitWorldY, curPullX, curPullY)

        _uiState.update { st ->
          if (st.phase == RoundPhase.AI_THINKING && st.activePlayerIndex == botIndex) {
            st.copy(
              dragAim = DragAimState(
                playerIndex = botIndex,
                hitOffsetNormalized = plan.hitOffsetNormalized,
                hitWorldX = plan.hitWorldX,
                hitWorldY = plan.hitWorldY,
                pullWorldX = curPullX,
                pullWorldY = curPullY,
                powerFraction = curPower,
                isValidShot = true,
                spinPreview = spinPreview,
                isAiPreview = true,
              ),
            )
          } else st
        }
        delay(26L)
      }

      delay(160L)
      executeFlick(botIndex, plan.hitWorldX, plan.hitWorldY, plan.pullWorldX, plan.pullWorldY, plan.powerFraction)
    }
  }

  // --- Human Touch Slingshot Controls ---

  fun onDragStart(worldX: Float, worldY: Float): Boolean {
    val state = _uiState.value
    if (state.screen != GameScreen.PLAYING || state.phase != RoundPhase.AIMING) return false
    val activeIdx = state.activePlayerIndex
    val player = state.players.getOrNull(activeIdx) ?: return false
    if (player.isBot || player.isEliminated) return false
    val pen = state.pens.getOrNull(activeIdx) ?: return false
    if (pen.isEliminated || pen.isFalling) return false

    val hit = PenPhysicsEngine.projectTouchOntoPen(pen, worldX, worldY) ?: return false
    activeDragHitOffset = hit.normalizedOffset
    activeDragHitX = hit.worldX
    activeDragHitY = hit.worldY

    _uiState.update {
      it.copy(
        dragAim = DragAimState(
          playerIndex = activeIdx,
          hitOffsetNormalized = hit.normalizedOffset,
          hitWorldX = hit.worldX,
          hitWorldY = hit.worldY,
          pullWorldX = worldX,
          pullWorldY = worldY,
          powerFraction = 0f,
          isValidShot = false,
          spinPreview = 0f,
        ),
      )
    }
    onHapticEvent?.invoke(HapticType.LIGHT_TAP)
    return true
  }

  fun onDragMove(worldX: Float, worldY: Float) {
    val state = _uiState.value
    if (state.phase != RoundPhase.AIMING || state.dragAim == null) return
    val activeIdx = state.activePlayerIndex
    val pen = state.pens.getOrNull(activeIdx) ?: return

    val dx = worldX - activeDragHitX
    val dy = worldY - activeDragHitY
    val rawDist = hypot(dx, dy)
    val clampedDist = rawDist.coerceAtMost(PenPhysicsEngine.MAX_PULL_DISTANCE)
    val scale = if (rawDist > 1e-4f) clampedDist / rawDist else 0f
    val clampedPullX = activeDragHitX + dx * scale
    val clampedPullY = activeDragHitY + dy * scale

    val power = (clampedDist / PenPhysicsEngine.MAX_PULL_DISTANCE).coerceIn(0f, 1f)
    val isValid = rawDist >= PenPhysicsEngine.MIN_PULL_DISTANCE
    val spinPreview = PenPhysicsEngine.computeSpinPreview(pen, activeDragHitX, activeDragHitY, clampedPullX, clampedPullY)

    _uiState.update {
      it.copy(
        dragAim = DragAimState(
          playerIndex = activeIdx,
          hitOffsetNormalized = activeDragHitOffset,
          hitWorldX = activeDragHitX,
          hitWorldY = activeDragHitY,
          pullWorldX = clampedPullX,
          pullWorldY = clampedPullY,
          powerFraction = power,
          isValidShot = isValid,
          spinPreview = spinPreview,
        ),
      )
    }
  }

  fun onDragEnd() {
    val state = _uiState.value
    val aim = state.dragAim ?: return
    if (state.phase != RoundPhase.AIMING || aim.isAiPreview) return
    if (!aim.isValidShot) {
      _uiState.update { it.copy(dragAim = null) }
      return
    }
    executeFlick(aim.playerIndex, aim.hitWorldX, aim.hitWorldY, aim.pullWorldX, aim.pullWorldY, aim.powerFraction)
  }

  fun onDragCancel() {
    val state = _uiState.value
    if (state.dragAim?.isAiPreview == false) {
      _uiState.update { it.copy(dragAim = null) }
    }
  }

  private fun executeFlick(
    playerIndex: Int,
    hitX: Float,
    hitY: Float,
    pullX: Float,
    pullY: Float,
    powerFraction: Float,
  ) {
    val state = _uiState.value
    val updatedPens = state.pens.map { pen ->
      if (pen.playerIndex == playerIndex) {
        PenPhysicsEngine.applyFlickImpulse(pen, hitX, hitY, pullX, pullY)
      } else pen
    }
    val newParticles = state.particles.toMutableList()
    spawnSparks(newParticles, hitX, hitY, 0.35f + powerFraction * 0.45f, BrassGoldBright)

    _uiState.update {
      it.copy(
        phase = RoundPhase.SIMULATING,
        pens = updatedPens,
        dragAim = null,
        particles = newParticles,
        screenShake = maxOf(it.screenShake, powerFraction * 0.24f),
      )
    }
    audio.playFlick(powerFraction)
    onHapticEvent?.invoke(HapticType.FLICK_LAUNCH)
  }

  private fun findNextAlivePlayer(players: List<PlayerState>, currentIdx: Int): Int? {
    for (offset in 1..4) {
      val idx = (currentIdx + offset + 4) % 4
      if (!players[idx].isEliminated) return idx
    }
    return null
  }

  private fun showTransientEvent(bn: String, en: String, playerIndex: Int) {
    toastJob?.cancel()
    _uiState.update {
      it.copy(
        lastEventMessageBn = bn,
        lastEventMessageEn = en,
        lastEventPlayerIndex = playerIndex,
      )
    }
    toastJob = viewModelScope.launch {
      delay(2200L)
      _uiState.update {
        it.copy(
          lastEventMessageBn = null,
          lastEventMessageEn = null,
          lastEventPlayerIndex = null,
        )
      }
    }
  }

  private fun spawnSparks(
    out: MutableList<SparkParticle>,
    x: Float,
    y: Float,
    intensity: Float,
    color: Color,
  ) {
    val count = (5 + (intensity * 10).toInt()).coerceIn(4, 16)
    repeat(count) {
      val angle = Random.nextFloat() * (2f * PI.toFloat())
      val speed = (0.35f + Random.nextFloat() * 0.85f) * (0.5f + intensity * 0.8f)
      val maxLife = 0.22f + Random.nextFloat() * 0.26f
      out.add(
        SparkParticle(
          x = x,
          y = y,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed,
          life = maxLife,
          maxLife = maxLife,
          radius = 0.011f + Random.nextFloat() * 0.014f,
          color = if (Random.nextFloat() < 0.45f) Color.White else color,
        ),
      )
    }
    if (out.size > 60) {
      out.subList(0, out.size - 60).clear()
    }
  }

  private fun stepParticles(list: List<SparkParticle>, dt: Float): List<SparkParticle> {
    if (list.isEmpty()) return list
    return list.mapNotNull { p ->
      val nextLife = p.life - dt
      if (nextLife <= 0f) null
      else p.copy(
        x = p.x + p.vx * dt,
        y = p.y + p.vy * dt,
        vx = p.vx * 0.92f,
        vy = p.vy * 0.92f,
        life = nextLife,
      )
    }
  }

  private fun createConfettiBurst(): List<ConfettiPiece> {
    val colors = listOf(
      BrassGoldBright,
      PenBlueLight,
      PenRedLight,
      PenGreenLight,
      Color(0xFFFF8FAB),
      Color(0xFFFFFFFF),
      Color(0xFFA78BFA),
    )
    return List(75) {
      ConfettiPiece(
        x = Random.nextFloat(),
        y = -Random.nextFloat() * 0.45f - 0.04f,
        vx = (Random.nextFloat() - 0.5f) * 0.16f,
        vy = 0.22f + Random.nextFloat() * 0.28f,
        rotation = Random.nextFloat() * 360f,
        vRot = (Random.nextFloat() - 0.5f) * 320f,
        width = 7f + Random.nextFloat() * 7f,
        height = 4f + Random.nextFloat() * 5f,
        color = colors[Random.nextInt(colors.size)],
        flutterPhase = Random.nextFloat() * 6.28f,
      )
    }
  }

  private fun stepConfetti(list: List<ConfettiPiece>, dt: Float): List<ConfettiPiece> {
    if (list.isEmpty()) return list
    return list.map { c ->
      val flutter = sin(c.flutterPhase + dt * 5f) * 0.08f
      val ny = c.y + c.vy * dt
      val nx = c.x + (c.vx + flutter) * dt
      if (ny > 1.12f) {
        c.copy(
          x = Random.nextFloat(),
          y = -0.06f,
          rotation = Random.nextFloat() * 360f,
          flutterPhase = c.flutterPhase + dt * 5f,
        )
      } else {
        c.copy(
          x = nx,
          y = ny,
          rotation = c.rotation + c.vRot * dt,
          flutterPhase = c.flutterPhase + dt * 5f,
        )
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    aiJob?.cancel()
    toastJob?.cancel()
    audio.release()
  }
}
