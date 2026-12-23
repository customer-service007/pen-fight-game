package com.example.game.physics

import com.example.game.model.PenBody
import com.example.game.model.PenStyle
import com.example.game.model.PhysicsEvent
import com.example.game.model.Vec2
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure Kotlin 2D rigid-body capsule physics engine tailored for Pen Fight (কলম যুদ্ধ).
 *
 * Logical arena coordinates:
 * - Desk center is (0f, 0f).
 * - Desk playable surface spans [-DESK_HALF_W, +DESK_HALF_W] x [-DESK_HALF_H, +DESK_HALF_H].
 * - Floor drop-off zone surrounds all 4 sides cleanly.
 */
object PenPhysicsEngine {

  const val DESK_HALF_W = 1.0f
  const val DESK_HALF_H = 1.28f

  const val PEN_HALF_LENGTH = 0.235f
  const val PEN_RADIUS = 0.029f

  const val MAX_PULL_DISTANCE = 0.54f
  const val MIN_PULL_DISTANCE = 0.055f
  const val MAX_FLICK_IMPULSE = 3.15f

  // Tuned classroom teak wood friction & restitution
  private const val LINEAR_DAMPING = 2.05f
  private const val COULOMB_DECEL = 0.72f
  private const val ANGULAR_DAMPING = 2.25f
  private const val ANGULAR_COULOMB = 2.1f
  private const val PEN_RESTITUTION = 0.62f
  private const val PEN_FRICTION = 0.28f
  private const val GRAVITY_Z = 5.4f

  // Stop thresholds so turns hand over crisply with zero micro-creep
  private const val STOP_LINEAR_EPS = 0.024f
  private const val STOP_ANGULAR_EPS = 0.085f

  // Fixed physics substep
  private const val SUBSTEPS = 4

  data class StepResult(
    val pens: List<PenBody>,
    val events: List<PhysicsEvent>,
    val allSettled: Boolean,
  )

  data class ClosestSegmentResult(
    val ax: Float,
    val ay: Float,
    val bx: Float,
    val by: Float,
    val distSq: Float,
  )

  data class HitProjection(
    val normalizedOffset: Float,
    val worldX: Float,
    val worldY: Float,
    val distanceToAxis: Float,
  )

  /** Creates the 4 pens gathered upright at the center of the wooden desk before dropping. */
  fun createUprightGatheredPens(random: Random = Random.Default): List<PenBody> {
    val styles = PenStyle.entries
    val baseAngles = listOf(PI * 0.5, PI, -PI * 0.5, 0.0)
    return styles.mapIndexed { idx, style ->
      val spreadAngle = (idx * PI * 0.5 + random.nextFloat() * 0.28 - 0.14).toFloat()
      val r = 0.075f + random.nextFloat() * 0.025f
      val penAngle = (baseAngles[idx] + random.nextFloat() * 0.4 - 0.2).toFloat()
      PenBody(
        playerIndex = idx,
        style = style,
        x = cos(spreadAngle) * r,
        y = sin(spreadAngle) * r,
        angle = penAngle,
        z = 0.85f + idx * 0.05f,
        vz = 0f,
        uprightTilt = 0.92f,
        halfLength = PEN_HALF_LENGTH,
        radius = PEN_RADIUS,
        mass = 1f,
      )
    }
  }

  /** Releases the upright bundle with organic radial scatter, spin, and bouncing clatter. */
  fun releaseUprightDrop(pens: List<PenBody>, random: Random = Random.Default): List<PenBody> {
    val sectorAngles = floatArrayOf(
      (PI * 0.5).toFloat(), // Player 1 bottom-biased
      PI.toFloat(),         // Player 2 left-biased
      (-PI * 0.5).toFloat(),// Player 3 top-biased
      0f,                   // Player 4 right-biased
    )
    return pens.mapIndexed { idx, pen ->
      val scatterDir = sectorAngles[idx] + (random.nextFloat() - 0.5f) * 0.95f
      val speed = 0.62f + random.nextFloat() * 0.42f
      val spin = (if (random.nextBoolean()) 1f else -1f) * (3.8f + random.nextFloat() * 6.5f)
      pen.copy(
        vx = cos(scatterDir) * speed,
        vy = sin(scatterDir) * speed,
        omega = spin,
        vz = -0.35f - random.nextFloat() * 0.25f,
        bouncedOnce = false,
      )
    }
  }

  /** Returns idle display pens arranged naturally on the desk for the live menu backdrop. */
  fun createMenuShowcasePens(): List<PenBody> =
    listOf(
      PenBody(0, PenStyle.BLUE, -0.18f, 0.56f, -0.65f, halfLength = PEN_HALF_LENGTH, radius = PEN_RADIUS),
      PenBody(1, PenStyle.RED, -0.44f, -0.06f, 0.52f, halfLength = PEN_HALF_LENGTH, radius = PEN_RADIUS),
      PenBody(2, PenStyle.GREEN, 0.14f, -0.58f, 2.38f, halfLength = PEN_HALF_LENGTH, radius = PEN_RADIUS),
      PenBody(3, PenStyle.BLACK_GOLD, 0.42f, 0.14f, -2.52f, halfLength = PEN_HALF_LENGTH, radius = PEN_RADIUS),
    )

  /**
   * Projects a touch point onto the pen's centerline to find where the player grabbed the pen.
   * Returns null if outside the generous touch capture halo.
   */
  fun projectTouchOntoPen(
    pen: PenBody,
    touchX: Float,
    touchY: Float,
    captureRadius: Float = 0.145f,
  ): HitProjection? {
    val ux = cos(pen.angle)
    val uy = sin(pen.angle)
    val dx = touchX - pen.x
    val dy = touchY - pen.y
    val along = (dx * ux + dy * uy).coerceIn(-pen.halfLength, pen.halfLength)
    val projX = pen.x + ux * along
    val projY = pen.y + uy * along
    val dist = hypot(touchX - projX, touchY - projY)
    if (dist > captureRadius) return null
    val normalized = (along / pen.halfLength).coerceIn(-1f, 1f)
    return HitProjection(
      normalizedOffset = normalized,
      worldX = projX,
      worldY = projY,
      distanceToAxis = dist,
    )
  }

  /**
   * Computes normalized torque/spin preview [-1..+1] from hitting at (hitX, hitY)
   * and pulling backward to (pullX, pullY) so players clearly see which way the pen will spin!
   */
  fun computeSpinPreview(
    pen: PenBody,
    hitX: Float,
    hitY: Float,
    pullX: Float,
    pullY: Float,
  ): Float {
    val rawDx = hitX - pullX
    val rawDy = hitY - pullY
    val rawDist = hypot(rawDx, rawDy)
    if (rawDist < 1e-4f) return 0f
    val power = (rawDist / MAX_PULL_DISTANCE).coerceIn(0f, 1f)
    val dirX = rawDx / rawDist
    val dirY = rawDy / rawDist
    val rx = hitX - pen.x
    val ry = hitY - pen.y
    val cross = rx * dirY - ry * dirX
    return (cross / pen.halfLength * power).coerceIn(-1f, 1f)
  }

  /**
   * Applies an authentic rigid-body flick impulse at the chosen contact point on the pen.
   * Flicking near the tip or back cap applies high torque (spin!), while center flicks drive straight.
   */
  fun applyFlickImpulse(
    pen: PenBody,
    hitWorldX: Float,
    hitWorldY: Float,
    pullWorldX: Float,
    pullWorldY: Float,
  ): PenBody {
    val rawDx = hitWorldX - pullWorldX
    val rawDy = hitWorldY - pullWorldY
    val pullDist = hypot(rawDx, rawDy)
    if (pullDist < MIN_PULL_DISTANCE) return pen

    val clampedDist = pullDist.coerceAtMost(MAX_PULL_DISTANCE)
    val powerFraction = (clampedDist / MAX_PULL_DISTANCE).coerceIn(0f, 1f)
    // Smooth curve gives fine control on gentle taps and explosive snap on full drags
    val curvedPower = 0.22f * powerFraction + 0.78f * powerFraction * powerFraction
    val impulseMag = curvedPower * MAX_FLICK_IMPULSE

    val dirX = rawDx / pullDist
    val dirY = rawDy / pullDist
    val jx = dirX * impulseMag
    val jy = dirY * impulseMag

    // Offset vector from center of mass to contact point
    val rx = hitWorldX - pen.x
    val ry = hitWorldY - pen.y
    val torque = rx * jy - ry * jx

    // Slight realistic torque scaling makes off-center "ghurni" shots feel super rewarding
    val dVx = jx / pen.mass
    val dVy = jy / pen.mass
    val dOmega = (torque / pen.inertia) * 0.72f

    // When hitting far off-center, a small fraction of impulse naturally goes into spin
    val leverRatio = (hypot(rx, ry) / pen.halfLength).coerceIn(0f, 1f)
    val linearScale = 1f - 0.16f * leverRatio * abs((rx * dirY - ry * dirX) / (hypot(rx, ry).coerceAtLeast(1e-4f)))

    return pen.copy(
      vx = pen.vx + dVx * linearScale,
      vy = pen.vy + dVy * linearScale,
      omega = pen.omega + dOmega,
    )
  }

  /** Advances all pens by dt seconds using fixed substeps for rock-solid collision resolution. */
  fun step(
    pens: List<PenBody>,
    dt: Float,
    isDropPhase: Boolean,
  ): StepResult {
    val safeDt = dt.coerceIn(0f, 0.045f)
    val subDt = safeDt / SUBSTEPS
    val mutablePens = pens.toMutableList()
    val events = mutableListOf<PhysicsEvent>()

    repeat(SUBSTEPS) {
      // 1. Integrate vertical motion, table friction, and horizontal velocity
      for (i in mutablePens.indices) {
        val p = mutablePens[i]
        if (p.isEliminated) continue

        if (p.isFalling) {
          val newVz = p.vz - GRAVITY_Z * 1.35f * subDt
          val newZ = p.z + newVz * subDt
          val newX = p.x + p.vx * subDt
          val newY = p.y + p.vy * subDt
          val newAngle = p.angle + (p.omega + p.fallSpinSpeed) * subDt
          val newTilt = (p.fallAngleX + 3.2f * subDt).coerceAtMost(1.35f)
          val newAlpha = (1f + newZ * 0.95f).coerceIn(0f, 1f)
          val eliminated = newZ < -1.05f || newAlpha <= 0.02f
          mutablePens[i] = p.copy(
            x = newX,
            y = newY,
            angle = newAngle,
            z = newZ,
            vz = newVz,
            fallAngleX = newTilt,
            fallAlpha = if (eliminated) 0f else newAlpha,
            isEliminated = eliminated,
          )
          continue
        }

        var z = p.z
        var vz = p.vz
        var upright = p.uprightTilt
        var bouncedOnce = p.bouncedOnce
        var vx = p.vx
        var vy = p.vy
        var omega = p.omega

        if (z > 0f || vz > 0f) {
          vz -= GRAVITY_Z * subDt
          z += vz * subDt
          // Tilt flattens quickly as it drops and slams the table
          upright = (upright - 2.3f * subDt).coerceAtLeast(0f)
          if (z <= 0f) {
            z = 0f
            val impact = abs(vz)
            if (impact > 0.35f) {
              vz = impact * if (!bouncedOnce) 0.42f else 0.24f
              bouncedOnce = true
              // Small random wobble on bounce for authentic wooden desk clatter
              vx += sin(p.angle * 3.1f) * impact * 0.08f
              vy += cos(p.angle * 2.7f) * impact * 0.08f
              omega *= 0.88f
              events.add(PhysicsEvent.DeskBounce(p.x, p.y, (impact / 2.2f).coerceIn(0.15f, 1f)))
            } else {
              vz = 0f
              upright = 0f
            }
          }
        }

        // Integrate planar motion
        var x = p.x + vx * subDt
        var y = p.y + vy * subDt
        val angle = p.angle + omega * subDt

        // Apply wooden table friction only when touching desk surface
        if (z <= 0.03f) {
          val speed = hypot(vx, vy)
          if (speed > 0f) {
            val viscous = kotlin.math.exp(-LINEAR_DAMPING * subDt)
            var newSpeed = speed * viscous - COULOMB_DECEL * subDt
            if (newSpeed < STOP_LINEAR_EPS) newSpeed = 0f
            val scale = if (speed > 1e-6f) newSpeed / speed else 0f
            vx *= scale
            vy *= scale
          }
          val absOmega = abs(omega)
          if (absOmega > 0f) {
            val angVisc = kotlin.math.exp(-ANGULAR_DAMPING * subDt)
            var newOmega = absOmega * angVisc - ANGULAR_COULOMB * subDt
            if (newOmega < STOP_ANGULAR_EPS) newOmega = 0f
            omega = if (omega >= 0f) newOmega else -newOmega
          }
        }

        // During opening upright drop, keep pens safely inside the desk ("পুনরায় ছাড়ো" rule)
        if (isDropPhase) {
          val marginW = DESK_HALF_W - 0.22f
          val marginH = DESK_HALF_H - 0.22f
          if (x < -marginW) {
            x = -marginW
            vx = abs(vx) * 0.55f
            omega *= 0.8f
          } else if (x > marginW) {
            x = marginW
            vx = -abs(vx) * 0.55f
            omega *= 0.8f
          }
          if (y < -marginH) {
            y = -marginH
            vy = abs(vy) * 0.55f
            omega *= 0.8f
          } else if (y > marginH) {
            y = marginH
            vy = -abs(vy) * 0.55f
            omega *= 0.8f
          }
        }

        mutablePens[i] = p.copy(
          x = x,
          y = y,
          angle = angle,
          vx = vx,
          vy = vy,
          omega = omega,
          z = z,
          vz = vz,
          uprightTilt = upright,
          bouncedOnce = bouncedOnce,
        )
      }

      // 2. Capsule-vs-Capsule collisions between active pens on the desk
      for (i in 0 until mutablePens.size) {
        val a = mutablePens[i]
        if (a.isEliminated || a.isFalling) continue
        for (j in i + 1 until mutablePens.size) {
          val b = mutablePens[j]
          if (b.isEliminated || b.isFalling) continue
          // Only collide when roughly similar height above table
          if (abs(a.z - b.z) > 0.22f) continue

          val resolved = resolvePenPair(a, b)
          if (resolved != null) {
            mutablePens[i] = resolved.first
            mutablePens[j] = resolved.second
            if (resolved.third != null) {
              events.add(resolved.third!!)
            }
          }
        }
      }

      // 3. Check desk edge fall-off condition (center crosses past bevelled desk edge)
      if (!isDropPhase) {
        for (i in mutablePens.indices) {
          val p = mutablePens[i]
          if (p.isEliminated || p.isFalling) continue
          val offLeft = p.x < -DESK_HALF_W
          val offRight = p.x > DESK_HALF_W
          val offTop = p.y < -DESK_HALF_H
          val offBottom = p.y > DESK_HALF_H
          if (offLeft || offRight || offTop || offBottom) {
            // Give a natural tip-out push off the edge it crossed
            val pushX = when {
              offLeft -> -0.35f
              offRight -> 0.35f
              else -> 0f
            }
            val pushY = when {
              offTop -> -0.35f
              offBottom -> 0.35f
              else -> 0f
            }
            val tumbleDir = if ((p.omega >= 0f)) 1f else -1f
            mutablePens[i] = p.copy(
              isFalling = true,
              vx = p.vx * 0.72f + pushX,
              vy = p.vy * 0.72f + pushY,
              vz = -0.3f,
              fallSpinSpeed = tumbleDir * 4.5f,
            )
            events.add(PhysicsEvent.PenFallOff(p.playerIndex, p.x, p.y))
          }
        }
      }
    }

    val allSettled = mutablePens.all { p ->
      p.isEliminated || (
        !p.isFalling &&
          p.z <= 0.001f &&
          abs(p.vz) <= 0.01f &&
          hypot(p.vx, p.vy) <= STOP_LINEAR_EPS &&
          abs(p.omega) <= STOP_ANGULAR_EPS
        )
    }

    return StepResult(
      pens = mutablePens,
      events = events,
      allSettled = allSettled,
    )
  }

  /**
   * Resolves rigid-body impulse & torque collision between two capsule pens.
   * Returns Triple(updatedA, updatedB, optionalCollisionEvent) if overlapping.
   */
  private fun resolvePenPair(
    a: PenBody,
    b: PenBody,
  ): Triple<PenBody, PenBody, PhysicsEvent.PenCollision?>? {
    val closest = closestPointsBetweenSegments(
      a.tailX, a.tailY, a.tipX, a.tipY,
      b.tailX, b.tailY, b.tipX, b.tipY,
    )
    val minDist = a.radius + b.radius
    val distSq = closest.distSq
    if (distSq >= minDist * minDist) return null

    val dist = sqrt(distSq)
    val nx: Float
    val ny: Float
    if (dist > 1e-5f) {
      nx = (closest.bx - closest.ax) / dist
      ny = (closest.by - closest.ay) / dist
    } else {
      val fallbackAngle = atan2(b.y - a.y, b.x - a.x)
      nx = cos(fallbackAngle)
      ny = sin(fallbackAngle)
    }

    val penetration = minDist - dist

    // Positional separation (slop prevents jitter)
    val slop = 0.0005f
    val corrPercent = 0.82f
    val invMassA = 1f / a.mass
    val invMassB = 1f / b.mass
    val invInertiaA = 1f / a.inertia
    val invInertiaB = 1f / b.inertia
    val totalInvMass = invMassA + invMassB
    val corrMag = (maxOf(penetration - slop, 0f) / totalInvMass) * corrPercent
    val axPos = a.x - nx * corrMag * invMassA
    val ayPos = a.y - ny * corrMag * invMassA
    val bxPos = b.x + nx * corrMag * invMassB
    val byPos = b.y + ny * corrMag * invMassB

    val contactX = (closest.ax + closest.bx) * 0.5f
    val contactY = (closest.ay + closest.by) * 0.5f
    val rAx = contactX - axPos
    val rAy = contactY - ayPos
    val rBx = contactX - bxPos
    val rBy = contactY - byPos

    // Contact point velocities including angular velocity (omega x r)
    val vAx = a.vx - a.omega * rAy
    val vAy = a.vy + a.omega * rAx
    val vBx = b.vx - b.omega * rBy
    val vBy = b.vy + b.omega * rBx

    val rvx = vBx - vAx
    val rvy = vBy - vAy
    val velAlongNormal = rvx * nx + rvy * ny

    if (velAlongNormal > 0f) {
      return Triple(
        a.copy(x = axPos, y = ayPos),
        b.copy(x = bxPos, y = byPos),
        null,
      )
    }

    val rACrossN = rAx * ny - rAy * nx
    val rBCrossN = rBx * ny - rBy * nx
    val denomN = totalInvMass + rACrossN * rACrossN * invInertiaA + rBCrossN * rBCrossN * invInertiaB

    val e = if (abs(velAlongNormal) < 0.14f) 0.12f else PEN_RESTITUTION
    val jN = -(1f + e) * velAlongNormal / denomN
    val impNx = jN * nx
    val impNy = jN * ny

    var newVxA = a.vx - impNx * invMassA
    var newVyA = a.vy - impNy * invMassA
    var newOmegaA = a.omega - (rAx * impNy - rAy * impNx) * invInertiaA

    var newVxB = b.vx + impNx * invMassB
    var newVyB = b.vy + impNy * invMassB
    var newOmegaB = b.omega + (rBx * impNy - rBy * impNx) * invInertiaB

    // Tangential Coulomb friction impulse imparts realistic deflection spin
    var tx = rvx - velAlongNormal * nx
    var ty = rvy - velAlongNormal * ny
    val tLen = hypot(tx, ty)
    if (tLen > 1e-4f) {
      tx /= tLen
      ty /= tLen
      val rACrossT = rAx * ty - rAy * tx
      val rBCrossT = rBx * ty - rBy * tx
      val denomT = totalInvMass + rACrossT * rACrossT * invInertiaA + rBCrossT * rBCrossT * invInertiaB
      val jT = -(rvx * tx + rvy * ty) / denomT
      val maxJT = jN * PEN_FRICTION
      val clampedJT = jT.coerceIn(-maxJT, maxJT)
      val impTx = clampedJT * tx
      val impTy = clampedJT * ty

      newVxA -= impTx * invMassA
      newVyA -= impTy * invMassA
      newOmegaA -= (rAx * impTy - rAy * impTx) * invInertiaA

      newVxB += impTx * invMassB
      newVyB += impTy * invMassB
      newOmegaB += (rBx * impTy - rBy * impTx) * invInertiaB
    }

    val impactIntensity = (abs(velAlongNormal) / 2.2f).coerceIn(0f, 1f)
    val event = if (impactIntensity > 0.08f) {
      PhysicsEvent.PenCollision(contactX, contactY, impactIntensity)
    } else null

    return Triple(
      a.copy(x = axPos, y = ayPos, vx = newVxA, vy = newVyA, omega = newOmegaA),
      b.copy(x = bxPos, y = byPos, vx = newVxB, vy = newVyB, omega = newOmegaB),
      event,
    )
  }

  /**
   * Exact closest points between two 2D line segments P1-Q1 and P2-Q2
   * (Christer Ericson, Real-Time Collision Detection §5.1.9).
   */
  fun closestPointsBetweenSegments(
    p1x: Float, p1y: Float, q1x: Float, q1y: Float,
    p2x: Float, p2y: Float, q2x: Float, q2y: Float,
  ): ClosestSegmentResult {
    val d1x = q1x - p1x
    val d1y = q1y - p1y
    val d2x = q2x - p2x
    val d2y = q2y - p2y
    val rx = p1x - p2x
    val ry = p1y - p2y
    val a = d1x * d1x + d1y * d1y
    val e = d2x * d2x + d2y * d2y
    val f = d2x * rx + d2y * ry
    val eps = 1e-6f

    var s: Float
    var t: Float

    if (a <= eps && e <= eps) {
      s = 0f
      t = 0f
    } else if (a <= eps) {
      s = 0f
      t = (f / e).coerceIn(0f, 1f)
    } else {
      val c = d1x * rx + d1y * ry
      if (e <= eps) {
        t = 0f
        s = (-c / a).coerceIn(0f, 1f)
      } else {
        val b = d1x * d2x + d1y * d2y
        val denom = a * e - b * b
        s = if (denom != 0f) ((b * f - c * e) / denom).coerceIn(0f, 1f) else 0f
        t = (b * s + f) / e
        if (t < 0f) {
          t = 0f
          s = (-c / a).coerceIn(0f, 1f)
        } else if (t > 1f) {
          t = 1f
          s = ((b - c) / a).coerceIn(0f, 1f)
        }
      }
    }

    val c1x = p1x + d1x * s
    val c1y = p1y + d1y * s
    val c2x = p2x + d2x * t
    val c2y = p2y + d2y * t
    val dx = c1x - c2x
    val dy = c1y - c2y
    return ClosestSegmentResult(c1x, c1y, c2x, c2y, dx * dx + dy * dy)
  }

  /** Helper to compute world aim point vector from hit point & pull vector. */
  fun aimUnitDirection(hitX: Float, hitY: Float, pullX: Float, pullY: Float): Vec2 {
    val dx = hitX - pullX
    val dy = hitY - pullY
    val d = hypot(dx, dy)
    return if (d > 1e-4f) Vec2(dx / d, dy / d) else Vec2(0f, -1f)
  }
}
