package com.example.ui.arena

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.model.ConfettiPiece
import com.example.game.model.DragAimState
import com.example.game.model.PenBody
import com.example.game.model.PenStyle
import com.example.game.model.SparkParticle
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.PowerAmber
import com.example.ui.theme.PowerGreen
import com.example.ui.theme.PowerRed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** High-craft ballpoint pen renderer, slingshot aiming guides, spin preview arc, sparks, and confetti. */
object PenCanvasRenderer {

  fun DrawScope.drawPen(
    pen: PenBody,
    transform: ArenaTransform,
    isActive: Boolean,
    isAwaitingHumanInput: Boolean,
    pulsePhase: Float,
  ) {
    if (pen.isEliminated || pen.fallAlpha <= 0.01f) return

    val pos = transform.worldToScreen(pen.x, pen.y)
    val baseLenPx = pen.halfLength * 2f * transform.scale
    val radPx = (pen.radius * transform.scale).coerceAtLeast(6f)
    val deg = (pen.angle * 180f / PI.toFloat())

    // Perspective height scale (larger while dropping above desk, smaller while falling to floor)
    val zScale = if (pen.z >= 0f) {
      1f + pen.z * 0.24f
    } else {
      (1f + pen.z * 0.52f).coerceIn(0.40f, 1f)
    }

    // Upright drop foreshortening gives authentic "standing upright then tumbling flat" look
    val foreshorten = (1f - pen.uprightTilt * 0.58f).coerceIn(0.38f, 1f)
    val drawnLen = baseLenPx * foreshorten * zScale
    val drawnRad = radPx * zScale

    // Dynamic cast shadow offset shifts further down-right with elevation
    val heightFactor = pen.z.coerceAtLeast(0f)
    val shadowOffsetX = 4f + heightFactor * transform.scale * 0.16f
    val shadowOffsetY = 6f + heightFactor * transform.scale * 0.22f
    val shadowAlpha = (if (pen.isFalling) 0.18f else (0.38f - heightFactor * 0.18f)).coerceIn(0.08f, 0.40f) * pen.fallAlpha

    // 1. Cast shadow on desk/floor
    withTransform({
      translate(pos.x + shadowOffsetX, pos.y + shadowOffsetY)
      rotate(deg, pivot = Offset.Zero)
    }) {
      drawRoundRect(
        color = Color.Black.copy(alpha = shadowAlpha),
        topLeft = Offset(-drawnLen * 0.5f, -drawnRad * 0.92f),
        size = Size(drawnLen, drawnRad * 1.84f),
        cornerRadius = CornerRadius(drawnRad, drawnRad),
      )
    }

    // 2. Pulsing golden/color halo around active player's pen during aiming
    if (isActive && !pen.isFalling && pen.z <= 0.02f) {
      val pulse = 0.5f + 0.5f * sin(pulsePhase * 1.6f)
      withTransform({
        translate(pos.x, pos.y)
        rotate(deg, pivot = Offset.Zero)
      }) {
        drawRoundRect(
          color = pen.style.lightColor.copy(alpha = if (isAwaitingHumanInput) 0.24f + pulse * 0.22f else 0.18f),
          topLeft = Offset(-drawnLen * 0.56f - pulse * 5f, -drawnRad * 1.65f - pulse * 4f),
          size = Size(drawnLen * 1.12f + pulse * 10f, drawnRad * 3.3f + pulse * 8f),
          cornerRadius = CornerRadius(drawnRad * 2f, drawnRad * 2f),
        )
        drawRoundRect(
          color = BrassGoldBright.copy(alpha = if (isAwaitingHumanInput) 0.55f + pulse * 0.40f else 0.38f),
          topLeft = Offset(-drawnLen * 0.525f, -drawnRad * 1.32f),
          size = Size(drawnLen * 1.05f, drawnRad * 2.64f),
          cornerRadius = CornerRadius(drawnRad * 1.5f, drawnRad * 1.5f),
          style = Stroke(width = if (isAwaitingHumanInput) 2.6f else 1.8f),
        )

        // Subtle tap-zone dots (Tail, Middle, Tip) hinting players can flick anywhere for spin!
        if (isAwaitingHumanInput) {
          val dotAlpha = 0.35f + 0.35f * pulse
          listOf(-0.34f, 0f, 0.34f).forEach { frac ->
            drawCircle(
              color = Color.White.copy(alpha = dotAlpha),
              radius = (drawnRad * 0.26f).coerceIn(2.5f, 4.5f),
              center = Offset(drawnLen * frac, 0f),
            )
          }
        }
      }
    }

    // 3. Detailed Ballpoint Pen Body
    drawBallpointPenGraphic(
      style = pen.style,
      center = pos,
      lengthPx = drawnLen,
      radiusPx = drawnRad,
      angleDeg = deg,
      alpha = pen.fallAlpha,
    )
  }

  /** Reusable high-craft ballpoint pen illustration (used in Arena Canvas AND Winner Popup!). */
  fun DrawScope.drawBallpointPenGraphic(
    style: PenStyle,
    center: Offset,
    lengthPx: Float,
    radiusPx: Float,
    angleDeg: Float,
    alpha: Float = 1f,
  ) {
    val halfL = lengthPx * 0.5f
    val r = radiusPx

    withTransform({
      translate(center.x, center.y)
      rotate(angleDeg, pivot = Offset.Zero)
    }) {
      val barrelLeft = -halfL + r * 0.85f
      val nibBaseX = halfL - r * 2.4f
      val gripStartX = halfL - r * 5.0f

      // Rear push button (clicker)
      drawRoundRect(
        color = style.darkColor.copy(alpha = alpha),
        topLeft = Offset(-halfL - r * 0.12f, -r * 0.56f),
        size = Size(r * 1.35f, r * 1.12f),
        cornerRadius = CornerRadius(r * 0.45f, r * 0.45f),
      )
      drawRoundRect(
        color = (if (style.isGoldClip) style.accentColor else Color(0xFFE2E8F0)).copy(alpha = alpha),
        topLeft = Offset(-halfL + r * 0.45f, -r * 0.62f),
        size = Size(r * 0.42f, r * 1.24f),
        cornerRadius = CornerRadius(r * 0.18f, r * 0.18f),
      )

      // Main cylindrical glossy barrel
      drawRoundRect(
        brush = Brush.verticalGradient(
          colors = listOf(style.lightColor.copy(alpha = alpha), style.primaryColor.copy(alpha = alpha), style.darkColor.copy(alpha = alpha)),
          startY = -r,
          endY = r,
        ),
        topLeft = Offset(barrelLeft, -r),
        size = Size((nibBaseX - barrelLeft).coerceAtLeast(r), r * 2f),
        cornerRadius = CornerRadius(r * 0.65f, r * 0.65f),
      )

      // Subtle executive band near mid-barrel
      val bandX = barrelLeft + (nibBaseX - barrelLeft) * 0.34f
      drawRect(
        color = style.accentColor.copy(alpha = 0.82f * alpha),
        topLeft = Offset(bandX, -r),
        size = Size(r * 0.48f, r * 2f),
      )
      drawRect(
        color = style.darkColor.copy(alpha = 0.35f * alpha),
        topLeft = Offset(bandX + r * 0.48f, -r),
        size = Size(r * 0.16f, r * 2f),
      )

      // Ribbed rubber grip zone toward writing nib
      drawRoundRect(
        brush = Brush.verticalGradient(
          colors = listOf(style.gripColor.copy(alpha = 0.9f * alpha), Color.Black.copy(alpha = 0.9f * alpha)),
          startY = -r * 0.98f,
          endY = r * 0.98f,
        ),
        topLeft = Offset(gripStartX, -r * 0.98f),
        size = Size((nibBaseX - gripStartX).coerceAtLeast(r * 0.8f), r * 1.96f),
        cornerRadius = CornerRadius(r * 0.35f, r * 0.35f),
      )
      // Tactile grip grooves
      val grooves = 4
      for (g in 1..grooves) {
        val gx = gripStartX + (g.toFloat() / (grooves + 1)) * (nibBaseX - gripStartX)
        drawLine(
          color = Color.White.copy(alpha = 0.18f * alpha),
          start = Offset(gx, -r * 0.82f),
          end = Offset(gx, r * 0.82f),
          strokeWidth = 1.4f,
        )
      }

      // Metallic collar ring before cone
      val metalLight = if (style.isGoldClip) Color(0xFFFFE694) else Color(0xFFF8FAFC)
      val metalMid = if (style.isGoldClip) Color(0xFFE5A93C) else Color(0xFF94A3B8)
      val metalDark = if (style.isGoldClip) Color(0xFF8C5A10) else Color(0xFF475569)

      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(metalLight.copy(alpha = alpha), metalMid.copy(alpha = alpha), metalDark.copy(alpha = alpha)),
          startY = -r * 0.96f,
          endY = r * 0.96f,
        ),
        topLeft = Offset(nibBaseX - r * 0.3f, -r * 0.96f),
        size = Size(r * 0.65f, r * 1.92f),
      )

      // Conical metallic nib housing
      val conePath = Path().apply {
        moveTo(nibBaseX + r * 0.25f, -r * 0.90f)
        lineTo(halfL - r * 0.35f, -r * 0.22f)
        lineTo(halfL - r * 0.35f, r * 0.22f)
        lineTo(nibBaseX + r * 0.25f, r * 0.90f)
        close()
      }
      drawPath(
        path = conePath,
        brush = Brush.verticalGradient(
          colors = listOf(metalLight.copy(alpha = alpha), style.nibColor.copy(alpha = alpha), metalDark.copy(alpha = alpha)),
          startY = -r,
          endY = r,
        ),
      )

      // Ballpoint tip needle & ink ball
      drawLine(
        color = Color(0xFFCBD5E1).copy(alpha = alpha),
        start = Offset(halfL - r * 0.38f, 0f),
        end = Offset(halfL + r * 0.14f, 0f),
        strokeWidth = (r * 0.30f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
      )
      drawCircle(
        color = style.primaryColor.copy(alpha = alpha),
        radius = (r * 0.18f).coerceAtLeast(1.4f),
        center = Offset(halfL + r * 0.16f, 0f),
      )

      // Pocket clip anchored near rear cap
      val clipStart = barrelLeft + r * 0.55f
      val clipEnd = barrelLeft + (nibBaseX - barrelLeft) * 0.44f
      // Clip shadow
      drawRoundRect(
        color = Color.Black.copy(alpha = 0.32f * alpha),
        topLeft = Offset(clipStart + 1f, -r * 1.24f + 2f),
        size = Size((clipEnd - clipStart).coerceAtLeast(r * 1.4f), r * 0.42f),
        cornerRadius = CornerRadius(r * 0.22f, r * 0.22f),
      )
      drawRoundRect(
        brush = Brush.horizontalGradient(
          colors = listOf(metalMid.copy(alpha = alpha), metalLight.copy(alpha = alpha), metalDark.copy(alpha = alpha)),
          startX = clipStart,
          endX = clipEnd,
        ),
        topLeft = Offset(clipStart, -r * 1.28f),
        size = Size((clipEnd - clipStart).coerceAtLeast(r * 1.4f), r * 0.42f),
        cornerRadius = CornerRadius(r * 0.22f, r * 0.22f),
      )

      // Crisp specular gloss reflection running along the top curvature of the barrel
      drawLine(
        color = Color.White.copy(alpha = 0.46f * alpha),
        start = Offset(barrelLeft + r * 0.5f, -r * 0.46f),
        end = Offset(gripStartX - r * 0.3f, -r * 0.46f),
        strokeWidth = (r * 0.28f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
      )
      // Subtle lower bounce outline
      drawRoundRect(
        color = Color.Black.copy(alpha = 0.32f * alpha),
        topLeft = Offset(barrelLeft, -r),
        size = Size((nibBaseX - barrelLeft).coerceAtLeast(r), r * 2f),
        cornerRadius = CornerRadius(r * 0.65f, r * 0.65f),
        style = Stroke(width = 1.2f),
      )
    }
  }

  /** Renders slingshot hit-point dot, dotted aim arrow, color-coded power line, and spin curve cue! */
  fun DrawScope.drawSlingshotAim(
    aim: DragAimState,
    activePen: PenBody,
    transform: ArenaTransform,
  ) {
    val hitPx = transform.worldToScreen(aim.hitWorldX, aim.hitWorldY)
    val pullPx = transform.worldToScreen(aim.pullWorldX, aim.pullWorldY)
    val dx = hitPx.x - pullPx.x
    val dy = hitPx.y - pullPx.y
    val pullDistPx = hypot(dx, dy)

    val powerColor = when {
      !aim.isValidShot -> Color.White.copy(alpha = 0.45f)
      aim.powerFraction < 0.42f -> PowerGreen
      aim.powerFraction < 0.74f -> PowerAmber
      else -> PowerRed
    }

    // 1. Slingshot rubber pullback line from finger back to hit point
    drawLine(
      color = Color.Black.copy(alpha = 0.35f),
      start = hitPx,
      end = pullPx,
      strokeWidth = 7f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = powerColor.copy(alpha = if (aim.isAiPreview) 0.72f else 0.92f),
      start = hitPx,
      end = pullPx,
      strokeWidth = 4.2f,
      cap = StrokeCap.Round,
    )

    // Handle ring at drag point
    drawCircle(
      color = powerColor.copy(alpha = 0.25f),
      radius = 18f,
      center = pullPx,
    )
    drawCircle(
      color = powerColor,
      radius = 8.5f,
      center = pullPx,
    )
    drawCircle(
      color = Color.White,
      radius = 3.5f,
      center = pullPx,
    )

    // 2. Dotted forward launch direction arrow
    if (aim.isValidShot && pullDistPx > 6f) {
      val ux = dx / pullDistPx
      val uy = dy / pullDistPx
      val arrowLen = transform.scale * (0.28f + aim.powerFraction * 0.62f)
      val tip = Offset(hitPx.x + ux * arrowLen, hitPx.y + uy * arrowLen)

      drawLine(
        color = Color.Black.copy(alpha = 0.30f),
        start = hitPx,
        end = tip,
        strokeWidth = 6.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f),
        cap = StrokeCap.Round,
      )
      drawLine(
        color = powerColor,
        start = hitPx,
        end = tip,
        strokeWidth = 4.0f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f),
        cap = StrokeCap.Round,
      )

      // Crisp arrowhead triangle
      val angle = atan2(uy, ux)
      val headLen = 18f + aim.powerFraction * 8f
      val headPath = Path().apply {
        moveTo(tip.x + cos(angle) * 6f, tip.y + sin(angle) * 6f)
        lineTo(tip.x + cos(angle + 2.52f) * headLen, tip.y + sin(angle + 2.52f) * headLen)
        lineTo(tip.x + cos(angle - 2.52f) * headLen, tip.y + sin(angle - 2.52f) * headLen)
        close()
      }
      drawPath(headPath, color = powerColor)
      drawPath(headPath, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.6f))
    }

    // 3. Curved spin preview arc around pen center when hitting off-center!
    if (aim.isValidShot && abs(aim.spinPreview) > 0.14f) {
      val penCenter = transform.worldToScreen(activePen.x, activePen.y)
      val arcR = transform.scale * 0.16f
      val sweep = (aim.spinPreview * 165f).coerceIn(-165f, 165f)
      val startDeg = (activePen.angle * 180f / PI.toFloat()) - 90f
      drawArc(
        color = BrassGoldBright.copy(alpha = 0.72f),
        startAngle = startDeg,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(penCenter.x - arcR, penCenter.y - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = 3.2f, cap = StrokeCap.Round),
      )
    }

    // 4. Crisp glowing Hit-Point Dot locked onto the pen
    drawCircle(
      color = Color.Black.copy(alpha = 0.45f),
      radius = 12f,
      center = hitPx,
    )
    drawCircle(
      color = BrassGoldBright,
      radius = 9f,
      center = hitPx,
    )
    drawCircle(
      color = Color.White,
      radius = 4f,
      center = hitPx,
    )
  }

  fun DrawScope.drawSparks(particles: List<SparkParticle>, transform: ArenaTransform) {
    particles.forEach { p ->
      val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
      val pos = transform.worldToScreen(p.x, p.y)
      drawCircle(
        color = p.color.copy(alpha = alpha),
        radius = (p.radius * transform.scale * (0.5f + 0.5f * alpha)).coerceAtLeast(1.8f),
        center = pos,
      )
    }
  }

  fun DrawScope.drawConfetti(confetti: List<ConfettiPiece>) {
    val w = size.width
    val h = size.height
    confetti.forEach { c ->
      val cx = c.x * w
      val cy = c.y * h
      rotate(c.rotation, pivot = Offset(cx, cy)) {
        drawRoundRect(
          color = c.color,
          topLeft = Offset(cx - c.width * 0.5f, cy - c.height * 0.5f),
          size = Size(c.width, c.height),
          cornerRadius = CornerRadius(2f, 2f),
        )
      }
    }
  }
}
