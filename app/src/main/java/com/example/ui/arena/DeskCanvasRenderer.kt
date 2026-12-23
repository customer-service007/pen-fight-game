package com.example.ui.arena

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.example.game.model.DeskSide
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDeep
import com.example.ui.theme.DeskBevelBottom
import com.example.ui.theme.DeskBevelSide
import com.example.ui.theme.DeskBevelTop
import com.example.ui.theme.DeskChalkDust
import com.example.ui.theme.DeskPencilMark
import com.example.ui.theme.DeskWoodBase
import com.example.ui.theme.DeskWoodGrainDark
import com.example.ui.theme.DeskWoodGrainSoft
import com.example.ui.theme.DeskWoodHighlight
import com.example.ui.theme.DeskWoodMid
import com.example.ui.theme.FloorSlateDeep
import com.example.ui.theme.FloorSlateLight
import com.example.ui.theme.FloorSlateMid
import com.example.ui.theme.FloorTileGrout
import kotlin.math.cos
import kotlin.math.sin

/** Procedural classroom slate floor & warm honey-teak wooden student desk renderer. */
object DeskCanvasRenderer {

  fun DrawScope.drawClassroomFloor() {
    val w = size.width
    val h = size.height

    // Ambient dark slate background with warm classroom window light from top-left
    drawRect(
      brush = Brush.radialGradient(
        colors = listOf(FloorSlateLight, FloorSlateMid, FloorSlateDeep),
        center = Offset(w * 0.48f, h * 0.45f),
        radius = maxOf(w, h) * 0.72f,
      ),
      size = size,
    )

    // Subtle classroom terrazzo tile grid so depth & drop-off zone read unmistakably
    val tileStep = (minOf(w, h) * 0.145f).coerceIn(48f, 92f)
    var x = 0f
    while (x <= w) {
      drawLine(
        color = FloorTileGrout.copy(alpha = 0.55f),
        start = Offset(x, 0f),
        end = Offset(x, h),
        strokeWidth = 1.4f,
      )
      x += tileStep
    }
    var y = 0f
    while (y <= h) {
      drawLine(
        color = FloorTileGrout.copy(alpha = 0.55f),
        start = Offset(0f, y),
        end = Offset(w, y),
        strokeWidth = 1.4f,
      )
      y += tileStep
    }

    // Fine floor mineral speckles (deterministic so zero allocations/flicker)
    for (i in 0..75) {
      val sx = ((i * 197 + 43) % 997) / 997f * w
      val sy = ((i * 389 + 113) % 991) / 991f * h
      val r = 1.0f + (i % 3) * 0.65f
      drawCircle(
        color = if (i % 2 == 0) Color.White.copy(alpha = 0.045f) else Color.Black.copy(alpha = 0.12f),
        radius = r,
        center = Offset(sx, sy),
      )
    }

    // Subtle edge vignette around the outer classroom floor
    drawRect(
      brush = Brush.radialGradient(
        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
        center = Offset(w * 0.5f, h * 0.5f),
        radius = maxOf(w, h) * 0.66f,
      ),
      size = size,
    )
  }

  fun DrawScope.drawWoodenDesk(
    transform: ArenaTransform,
    activeSide: DeskSide?,
    activeColor: Color?,
    pulsePhase: Float,
  ) {
    val rect = transform.deskRect
    val cornerR = transform.scale * 0.068f
    val bevelThick = transform.scale * 0.048f

    // 1. Deep multi-layered cast shadow on classroom floor
    drawRoundRect(
      color = Color.Black.copy(alpha = 0.38f),
      topLeft = Offset(rect.left - bevelThick * 0.2f + 10f, rect.top + bevelThick * 0.5f + 18f),
      size = Size(rect.width + bevelThick * 0.4f + 6f, rect.height + bevelThick * 0.8f + 12f),
      cornerRadius = CornerRadius(cornerR * 1.45f, cornerR * 1.45f),
    )
    drawRoundRect(
      color = Color.Black.copy(alpha = 0.28f),
      topLeft = Offset(rect.left + 4f, rect.top + bevelThick * 0.55f + 8f),
      size = Size(rect.width, rect.height + bevelThick * 0.55f),
      cornerRadius = CornerRadius(cornerR * 1.2f, cornerR * 1.2f),
    )

    // 2. 3D Wooden Table Slab Thickness / Side Bevel
    drawRoundRect(
      brush = Brush.verticalGradient(
        colors = listOf(DeskBevelSide, DeskBevelBottom),
        startY = rect.top,
        endY = rect.bottom + bevelThick,
      ),
      topLeft = Offset(rect.left - bevelThick * 0.22f, rect.top + bevelThick * 0.14f),
      size = Size(rect.width + bevelThick * 0.44f, rect.height + bevelThick * 0.64f),
      cornerRadius = CornerRadius(cornerR * 1.15f, cornerR * 1.15f),
    )

    // 3. Raised Outer Rim / Chamfer around playable edge
    drawRoundRect(
      brush = Brush.linearGradient(
        colors = listOf(DeskBevelTop, DeskWoodBase, DeskBevelSide),
        start = Offset(rect.left, rect.top),
        end = Offset(rect.right, rect.bottom),
      ),
      topLeft = Offset(rect.left - bevelThick * 0.18f, rect.top - bevelThick * 0.18f),
      size = Size(rect.width + bevelThick * 0.36f, rect.height + bevelThick * 0.36f),
      cornerRadius = CornerRadius(cornerR * 1.08f, cornerR * 1.08f),
    )

    // 4. Main Playable Honey-Teak Surface clipped cleanly
    val surfacePath = Path().apply {
      addRoundRect(
        androidx.compose.ui.geometry.RoundRect(
          rect = rect,
          cornerRadius = CornerRadius(cornerR, cornerR),
        ),
      )
    }

    clipPath(surfacePath) {
      drawRect(
        brush = Brush.linearGradient(
          colors = listOf(DeskWoodHighlight, DeskWoodBase, DeskWoodMid, DeskWoodBase),
          start = Offset(rect.left, rect.top),
          end = Offset(rect.right, rect.bottom),
        ),
        topLeft = rect.topLeft,
        size = rect.size,
      )

      // Subtle vertical plank join down the center-ish (authentic wooden school bench!)
      val plankPositions = listOf(0.34f, 0.67f)
      plankPositions.forEach { frac ->
        val px = rect.left + rect.width * frac
        drawLine(
          color = DeskWoodGrainDark.copy(alpha = 0.24f),
          start = Offset(px, rect.top),
          end = Offset(px, rect.bottom),
          strokeWidth = 2.0f,
        )
        drawLine(
          color = DeskBevelTop.copy(alpha = 0.18f),
          start = Offset(px + 2f, rect.top),
          end = Offset(px + 2f, rect.bottom),
          strokeWidth = 1.2f,
        )
      }

      // Organic flowing wood grain lines
      val grainCount = 28
      for (i in 0 until grainCount) {
        val baseX = rect.left + (i.toFloat() / (grainCount - 1)) * rect.width
        val path = Path()
        val steps = 10
        for (s in 0..steps) {
          val t = s.toFloat() / steps
          val py = rect.top + t * rect.height
          val wave =
            sin(t * 5.2f + i * 0.9f) * (transform.scale * 0.022f) +
              cos(t * 11.4f + i * 1.7f) * (transform.scale * 0.008f)
          if (s == 0) path.moveTo(baseX + wave, py)
          else path.lineTo(baseX + wave, py)
        }
        drawPath(
          path = path,
          color = if (i % 3 == 0) DeskWoodGrainDark.copy(alpha = 0.22f) else DeskWoodGrainSoft.copy(alpha = 0.18f),
          style = Stroke(width = if (i % 4 == 0) 2.2f else 1.25f),
        )
      }

      // Subtle wood knots
      drawWoodKnot(
        center = Offset(rect.left + rect.width * 0.22f, rect.top + rect.height * 0.30f),
        rx = transform.scale * 0.042f,
        ry = transform.scale * 0.095f,
      )
      drawWoodKnot(
        center = Offset(rect.left + rect.width * 0.80f, rect.top + rect.height * 0.72f),
        rx = transform.scale * 0.036f,
        ry = transform.scale * 0.075f,
      )

      // Faint nostalgic school classroom doodles & chalk dust smudges
      drawClassroomDoodles(rect, transform.scale)

      // Center drop ring painted faintly like chalk for the opening upright drop!
      val dropRingRadius = transform.scale * 0.20f
      drawCircle(
        color = DeskChalkDust.copy(alpha = 0.35f),
        radius = dropRingRadius,
        center = Offset(transform.centerX, transform.centerY),
        style = Stroke(width = 2.2f),
      )
      drawCircle(
        color = DeskChalkDust.copy(alpha = 0.2f),
        radius = dropRingRadius * 0.45f,
        center = Offset(transform.centerX, transform.centerY),
        style = Stroke(width = 1.4f),
      )

      // Soft warm classroom overhead gloss gradient across the varnish
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color.White.copy(alpha = 0.13f), Color.Transparent),
          center = Offset(rect.left + rect.width * 0.38f, rect.top + rect.height * 0.30f),
          radius = rect.width * 0.85f,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
      )

      // Subtle inner edge shadow defining the crisp drop-off cliff
      drawRoundRect(
        color = DeskBevelBottom.copy(alpha = 0.32f),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(cornerR, cornerR),
        style = Stroke(width = 5f),
      )
    }

    // 5. Crisp bevel highlight around drop-off boundary
    drawRoundRect(
      color = DeskBevelTop.copy(alpha = 0.52f),
      topLeft = rect.topLeft,
      size = rect.size,
      cornerRadius = CornerRadius(cornerR, cornerR),
      style = Stroke(width = 1.8f),
    )

    // 6. Active player edge glow bar indicating whose side is up!
    if (activeSide != null && activeColor != null) {
      val glowAlpha = 0.55f + 0.35f * sin(pulsePhase)
      val barHalf = when (activeSide) {
        DeskSide.BOTTOM, DeskSide.TOP -> rect.width * 0.28f
        DeskSide.LEFT, DeskSide.RIGHT -> rect.height * 0.22f
      }
      val start: Offset
      val end: Offset
      when (activeSide) {
        DeskSide.BOTTOM -> {
          start = Offset(rect.center.x - barHalf, rect.bottom + bevelThick * 0.08f)
          end = Offset(rect.center.x + barHalf, rect.bottom + bevelThick * 0.08f)
        }
        DeskSide.TOP -> {
          start = Offset(rect.center.x - barHalf, rect.top - bevelThick * 0.08f)
          end = Offset(rect.center.x + barHalf, rect.top - bevelThick * 0.08f)
        }
        DeskSide.LEFT -> {
          start = Offset(rect.left - bevelThick * 0.08f, rect.center.y - barHalf)
          end = Offset(rect.left - bevelThick * 0.08f, rect.center.y + barHalf)
        }
        DeskSide.RIGHT -> {
          start = Offset(rect.right + bevelThick * 0.08f, rect.center.y - barHalf)
          end = Offset(rect.right + bevelThick * 0.08f, rect.center.y + barHalf)
        }
      }
      drawLine(
        color = activeColor.copy(alpha = glowAlpha * 0.42f),
        start = start,
        end = end,
        strokeWidth = 14f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = activeColor.copy(alpha = glowAlpha),
        start = start,
        end = end,
        strokeWidth = 5f,
        cap = StrokeCap.Round,
      )
    }

    // 7. Four nostalgic brass desk rivets/bolts in the corners
    val inset = transform.scale * 0.072f
    val boltR = (transform.scale * 0.022f).coerceIn(4f, 9f)
    listOf(
      Offset(rect.left + inset, rect.top + inset),
      Offset(rect.right - inset, rect.top + inset),
      Offset(rect.left + inset, rect.bottom - inset),
      Offset(rect.right - inset, rect.bottom - inset),
    ).forEach { bolt ->
      drawCircle(color = DeskBevelBottom.copy(alpha = 0.65f), radius = boltR + 1.5f, center = bolt + Offset(1f, 1.5f))
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(BrassGoldBright, BrassGold, BrassGoldDeep),
          center = bolt - Offset(boltR * 0.3f, boltR * 0.3f),
          radius = boltR * 1.4f,
        ),
        radius = boltR,
        center = bolt,
      )
      drawLine(
        color = DeskBevelBottom.copy(alpha = 0.7f),
        start = bolt + Offset(-boltR * 0.55f, -boltR * 0.25f),
        end = bolt + Offset(boltR * 0.55f, boltR * 0.25f),
        strokeWidth = 1.4f,
        cap = StrokeCap.Round,
      )
    }
  }

  private fun DrawScope.drawWoodKnot(center: Offset, rx: Float, ry: Float) {
    for (ring in 1..3) {
      val s = ring / 3f
      drawOval(
        color = DeskWoodGrainDark.copy(alpha = 0.26f - s * 0.07f),
        topLeft = Offset(center.x - rx * s, center.y - ry * s),
        size = Size(rx * 2f * s, ry * 2f * s),
        style = Stroke(width = 1.5f),
      )
    }
  }

  private fun DrawScope.drawClassroomDoodles(rect: Rect, scale: Float) {
    // Faint pencil compass arc & ruler ticks in top-right corner
    val arcCenter = Offset(rect.left + rect.width * 0.84f, rect.top + rect.height * 0.14f)
    drawArc(
      color = DeskPencilMark.copy(alpha = 0.25f),
      startAngle = 110f,
      sweepAngle = 155f,
      useCenter = false,
      topLeft = Offset(arcCenter.x - scale * 0.24f, arcCenter.y - scale * 0.24f),
      size = Size(scale * 0.48f, scale * 0.48f),
      style = Stroke(width = 1.3f),
    )

    // Subtle scratched tic-tac-toe grid in bottom-left
    val gx = rect.left + rect.width * 0.13f
    val gy = rect.top + rect.height * 0.82f
    val gs = scale * 0.048f
    drawLine(DeskPencilMark.copy(alpha = 0.28f), Offset(gx, gy - gs * 0.6f), Offset(gx, gy + gs * 1.6f), 1.3f)
    drawLine(DeskPencilMark.copy(alpha = 0.28f), Offset(gx + gs, gy - gs * 0.6f), Offset(gx + gs, gy + gs * 1.6f), 1.3f)
    drawLine(DeskPencilMark.copy(alpha = 0.28f), Offset(gx - gs * 0.6f, gy), Offset(gx + gs * 1.6f, gy), 1.3f)
    drawLine(DeskPencilMark.copy(alpha = 0.28f), Offset(gx - gs * 0.6f, gy + gs), Offset(gx + gs * 1.6f, gy + gs), 1.3f)

    // Soft chalk dust smudges
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(DeskChalkDust, Color.Transparent),
        center = Offset(rect.left + rect.width * 0.26f, rect.top + rect.height * 0.18f),
        radius = scale * 0.22f,
      ),
      radius = scale * 0.22f,
      center = Offset(rect.left + rect.width * 0.26f, rect.top + rect.height * 0.18f),
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(DeskChalkDust.copy(alpha = 0.11f), Color.Transparent),
        center = Offset(rect.left + rect.width * 0.72f, rect.top + rect.height * 0.80f),
        radius = scale * 0.26f,
      ),
      radius = scale * 0.26f,
      center = Offset(rect.left + rect.width * 0.72f, rect.top + rect.height * 0.80f),
    )

    // Subtle school ruler tick marks etched along bottom edge
    val tickCount = 12
    val rulerStart = rect.left + rect.width * 0.18f
    val rulerEnd = rect.right - rect.width * 0.18f
    val tickY = rect.bottom - scale * 0.015f
    for (t in 0..tickCount) {
      val tx = rulerStart + (t.toFloat() / tickCount) * (rulerEnd - rulerStart)
      val th = if (t % 3 == 0) scale * 0.036f else scale * 0.02f
      drawLine(
        color = DeskPencilMark.copy(alpha = 0.22f),
        start = Offset(tx, tickY),
        end = Offset(tx, tickY - th),
        strokeWidth = 1.2f,
      )
    }
  }
}
