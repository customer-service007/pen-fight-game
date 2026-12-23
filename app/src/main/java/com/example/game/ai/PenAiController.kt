package com.example.game.ai

import com.example.game.model.PenBody
import com.example.game.physics.PenPhysicsEngine
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Tactical AI planner for single-player vs 3 Bots mode. */
object PenAiController {

  data class AiShotPlan(
    val hitOffsetNormalized: Float,
    val hitWorldX: Float,
    val hitWorldY: Float,
    val pullWorldX: Float,
    val pullWorldY: Float,
    val powerFraction: Float,
  )

  fun planShot(
    activePen: PenBody,
    allPens: List<PenBody>,
    random: Random = Random.Default,
  ): AiShotPlan {
    val opponents = allPens.filter {
      it.playerIndex != activePen.playerIndex && !it.isEliminated && !it.isFalling
    }

    if (opponents.isEmpty()) {
      return fallbackSafeShot(activePen)
    }

    // Score targets: favor opponents close to desk edges and reasonably close to strike
    val bestTarget = opponents.maxByOrNull { opp ->
      val edgeDistX = PenPhysicsEngine.DESK_HALF_W - abs(opp.x)
      val edgeDistY = PenPhysicsEngine.DESK_HALF_H - abs(opp.y)
      val minEdgeDist = minOf(edgeDistX, edgeDistY)
      val distToMe = hypot(opp.x - activePen.x, opp.y - activePen.y)
      val edgeBonus = (1.0f - minEdgeDist.coerceIn(0f, 1f)) * 1.4f
      val proximityBonus = (2.2f - distToMe.coerceIn(0f, 2.2f)) * 0.65f
      edgeBonus + proximityBonus + random.nextFloat() * 0.25f
    } ?: opponents.first()

    // Check if the AI itself is dangerously close to an edge — aim more safely/inward if needed
    val myEdgeX = PenPhysicsEngine.DESK_HALF_W - abs(activePen.x)
    val myEdgeY = PenPhysicsEngine.DESK_HALF_H - abs(activePen.y)
    val closeToEdge = minOf(myEdgeX, myEdgeY) < 0.26f

    val targetDx = bestTarget.x - activePen.x
    val targetDy = bestTarget.y - activePen.y
    val dist = hypot(targetDx, targetDy).coerceAtLeast(0.05f)
    var aimAngle = atan2(targetDy, targetDx)

    // Subtle human-like aim jitter so games feel exciting and fair
    aimAngle += (random.nextFloat() - 0.5f) * 0.16f

    // Pick hit point: occasionally do an off-center spin attack when opponent is near
    val hitOffset =
      if (random.nextFloat() < 0.30f && !closeToEdge) {
        (if (random.nextBoolean()) 1f else -1f) * (0.42f + random.nextFloat() * 0.32f)
      } else {
        (random.nextFloat() - 0.5f) * 0.28f
      }

    val along = hitOffset * activePen.halfLength
    val hitWorldX = activePen.x + cos(activePen.angle) * along
    val hitWorldY = activePen.y + sin(activePen.angle) * along

    // Choose power proportional to distance, moderating if close to cliff edge
    var power = (0.50f + dist * 0.26f + random.nextFloat() * 0.18f).coerceIn(0.45f, 0.96f)
    if (closeToEdge) {
      // Check if aim points outward toward the nearest edge
      val outward =
        (activePen.x > 0.65f && cos(aimAngle) > 0.3f) ||
          (activePen.x < -0.65f && cos(aimAngle) < -0.3f) ||
          (activePen.y > 0.90f && sin(aimAngle) > 0.3f) ||
          (activePen.y < -0.90f && sin(aimAngle) < -0.3f)
      if (outward) {
        power = (power * 0.58f).coerceIn(0.35f, 0.60f)
      }
    }

    val pullDist = power * PenPhysicsEngine.MAX_PULL_DISTANCE
    val pullWorldX = hitWorldX - cos(aimAngle) * pullDist
    val pullWorldY = hitWorldY - sin(aimAngle) * pullDist

    return AiShotPlan(
      hitOffsetNormalized = hitOffset,
      hitWorldX = hitWorldX,
      hitWorldY = hitWorldY,
      pullWorldX = pullWorldX,
      pullWorldY = pullWorldY,
      powerFraction = power,
    )
  }

  private fun fallbackSafeShot(pen: PenBody): AiShotPlan {
    val aimAngle = atan2(-pen.y, -pen.x)
    val pullDist = 0.32f * PenPhysicsEngine.MAX_PULL_DISTANCE
    return AiShotPlan(
      hitOffsetNormalized = 0f,
      hitWorldX = pen.x,
      hitWorldY = pen.y,
      pullWorldX = pen.x - cos(aimAngle) * pullDist,
      pullWorldY = pen.y - sin(aimAngle) * pullDist,
      powerFraction = 0.32f,
    )
  }
}
