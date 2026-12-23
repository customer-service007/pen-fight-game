package com.example.ui.arena

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.game.physics.PenPhysicsEngine
import kotlin.math.min

/**
 * Maps between logical physics coordinates (desk center = 0,0) and screen Canvas pixels.
 * Guarantees visible dark classroom floor drop-off margin around all 4 sides of the desk.
 */
data class ArenaTransform(
  val canvasWidth: Float,
  val canvasHeight: Float,
  val deskRect: Rect,
  /** Pixels per 1.0 logical unit (uniform so circular collisions stay round!). */
  val scale: Float,
  val centerX: Float,
  val centerY: Float,
) {
  fun worldToScreen(wx: Float, wy: Float): Offset =
    Offset(centerX + wx * scale, centerY + wy * scale)

  fun screenToWorld(sx: Float, sy: Float): Offset =
    Offset((sx - centerX) / scale, (sy - centerY) / scale)

  companion object {
    fun compute(
      canvasWidth: Float,
      canvasHeight: Float,
      sidePaddingPx: Float,
      topPaddingPx: Float,
      bottomPaddingPx: Float,
    ): ArenaTransform {
      val logicalW = PenPhysicsEngine.DESK_HALF_W * 2f
      val logicalH = PenPhysicsEngine.DESK_HALF_H * 2f
      val availW = (canvasWidth - sidePaddingPx * 2f).coerceAtLeast(100f)
      val availH = (canvasHeight - topPaddingPx - bottomPaddingPx).coerceAtLeast(120f)
      val scale = min(availW / logicalW, availH / logicalH)
      val cx = canvasWidth * 0.5f
      val cy = topPaddingPx + availH * 0.5f
      val halfW = PenPhysicsEngine.DESK_HALF_W * scale
      val halfH = PenPhysicsEngine.DESK_HALF_H * scale
      return ArenaTransform(
        canvasWidth = canvasWidth,
        canvasHeight = canvasHeight,
        deskRect = Rect(cx - halfW, cy - halfH, cx + halfW, cy + halfH),
        scale = scale,
        centerX = cx,
        centerY = cy,
      )
    }
  }
}
