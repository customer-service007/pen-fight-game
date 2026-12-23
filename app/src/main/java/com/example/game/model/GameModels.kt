package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PenBlueDark
import com.example.ui.theme.PenBlueLight
import com.example.ui.theme.PenBluePrimary
import com.example.ui.theme.PenGoldAccent
import com.example.ui.theme.PenGoldDark
import com.example.ui.theme.PenGoldLight
import com.example.ui.theme.PenGoldPrimary
import com.example.ui.theme.PenGreenDark
import com.example.ui.theme.PenGreenLight
import com.example.ui.theme.PenGreenPrimary
import com.example.ui.theme.PenRedDark
import com.example.ui.theme.PenRedLight
import com.example.ui.theme.PenRedPrimary

enum class GameMode {
  VS_AI,
  PASS_AND_PLAY,
}

enum class GameScreen {
  MENU,
  PLAYING,
}

enum class RoundPhase {
  DROP_READY,
  DROPPING,
  AIMING,
  AI_THINKING,
  SIMULATING,
  ROUND_OVER,
}

enum class DeskSide {
  BOTTOM,
  LEFT,
  TOP,
  RIGHT,
}

enum class PenStyle(
  val primaryColor: Color,
  val lightColor: Color,
  val darkColor: Color,
  val accentColor: Color,
  val isGoldClip: Boolean,
  val gripColor: Color,
  val nibColor: Color,
  val badgeBn: String,
  val badgeEn: String,
) {
  BLUE(
    primaryColor = PenBluePrimary,
    lightColor = PenBlueLight,
    darkColor = PenBlueDark,
    accentColor = Color(0xFFE2E8F0),
    isGoldClip = false,
    gripColor = Color(0xFF172554),
    nibColor = Color(0xFFCBD5E1),
    badgeBn = "নীল",
    badgeEn = "Blue",
  ),
  RED(
    primaryColor = PenRedPrimary,
    lightColor = PenRedLight,
    darkColor = PenRedDark,
    accentColor = Color(0xFFFFF1F2),
    isGoldClip = true,
    gripColor = Color(0xFF450A0A),
    nibColor = Color(0xFFFCD34D),
    badgeBn = "লাল",
    badgeEn = "Red",
  ),
  GREEN(
    primaryColor = PenGreenPrimary,
    lightColor = PenGreenLight,
    darkColor = PenGreenDark,
    accentColor = Color(0xFFD1FAE5),
    isGoldClip = false,
    gripColor = Color(0xFF022C22),
    nibColor = Color(0xFFCBD5E1),
    badgeBn = "সবুজ",
    badgeEn = "Green",
  ),
  BLACK_GOLD(
    primaryColor = PenGoldPrimary,
    lightColor = PenGoldLight,
    darkColor = PenGoldDark,
    accentColor = PenGoldAccent,
    isGoldClip = true,
    gripColor = Color(0xFF0F172A),
    nibColor = Color(0xFFF5B841),
    badgeBn = "সোনালি",
    badgeEn = "Gold",
  ),
}

data class Vec2(val x: Float = 0f, val y: Float = 0f)

data class PenBody(
  val playerIndex: Int,
  val style: PenStyle,
  val x: Float,
  val y: Float,
  /** Angle in radians; +cos/+sin points toward the metal writing nib (tip). */
  val angle: Float,
  val vx: Float = 0f,
  val vy: Float = 0f,
  val omega: Float = 0f,
  /** Vertical height above desk surface in logical units (0 = resting, >0 = dropped, <0 = falling). */
  val z: Float = 0f,
  val vz: Float = 0f,
  /** Visual upright tilt factor in [0f..1f] where 1f = standing nearly upright during drop phase. */
  val uprightTilt: Float = 0f,
  val fallAngleX: Float = 0f,
  val fallSpinSpeed: Float = 0f,
  val isFalling: Boolean = false,
  val isEliminated: Boolean = false,
  val fallAlpha: Float = 1f,
  val bouncedOnce: Boolean = false,
  /** Logical half-length of pen capsule segment. */
  val halfLength: Float = 0.23f,
  /** Logical capsule radius (half-width). */
  val radius: Float = 0.025f,
  val mass: Float = 1f,
) {
  /** Moment of inertia for a rigid rod/capsule around its center of mass. */
  val inertia: Float
    get() = mass * ((halfLength * 2f) * (halfLength * 2f) / 10.5f + radius * radius * 0.5f)

  val tipX: Float
    get() = x + kotlin.math.cos(angle) * halfLength

  val tipY: Float
    get() = y + kotlin.math.sin(angle) * halfLength

  val tailX: Float
    get() = x - kotlin.math.cos(angle) * halfLength

  val tailY: Float
    get() = y - kotlin.math.sin(angle) * halfLength
}

data class PlayerState(
  val index: Int,
  val side: DeskSide,
  val style: PenStyle,
  val nameBn: String,
  val nameEn: String,
  val isBot: Boolean,
  val score: Int = 0,
  val isEliminated: Boolean = false,
  val eliminationOrder: Int = 0,
)

data class DragAimState(
  val playerIndex: Int,
  /** Normalized position along pen axis [-1..+1]: -1 = tail, 0 = middle, +1 = tip. */
  val hitOffsetNormalized: Float,
  val hitWorldX: Float,
  val hitWorldY: Float,
  val pullWorldX: Float,
  val pullWorldY: Float,
  val powerFraction: Float,
  val isValidShot: Boolean,
  /** Estimated angular impulse sign & normalized strength [-1..+1] for visual spin cue. */
  val spinPreview: Float,
  val isAiPreview: Boolean = false,
)

data class SparkParticle(
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val life: Float,
  val maxLife: Float,
  val radius: Float,
  val color: Color,
)

data class ConfettiPiece(
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val rotation: Float,
  val vRot: Float,
  val width: Float,
  val height: Float,
  val color: Color,
  val flutterPhase: Float,
)

sealed interface PhysicsEvent {
  data class PenCollision(val x: Float, val y: Float, val intensity: Float) : PhysicsEvent
  data class DeskBounce(val x: Float, val y: Float, val intensity: Float) : PhysicsEvent
  data class PenFallOff(val playerIndex: Int, val x: Float, val y: Float) : PhysicsEvent
}

data class GameUiState(
  val screen: GameScreen = GameScreen.MENU,
  val mode: GameMode = GameMode.VS_AI,
  val phase: RoundPhase = RoundPhase.DROP_READY,
  val roundNumber: Int = 1,
  val players: List<PlayerState> = emptyList(),
  val pens: List<PenBody> = emptyList(),
  val activePlayerIndex: Int = 0,
  val winnerIndex: Int? = null,
  val isDrawRound: Boolean = false,
  val dragAim: DragAimState? = null,
  val particles: List<SparkParticle> = emptyList(),
  val confetti: List<ConfettiPiece> = emptyList(),
  val screenShake: Float = 0f,
  val soundEnabled: Boolean = true,
  val showRulesDialog: Boolean = false,
  val totalRoundsPlayed: Int = 0,
  val lastEventMessageBn: String? = null,
  val lastEventMessageEn: String? = null,
  val lastEventPlayerIndex: Int? = null,
  val showResetConfirm: Boolean = false,
)
