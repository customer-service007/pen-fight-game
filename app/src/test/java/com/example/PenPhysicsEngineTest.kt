package com.example

import com.example.game.model.PenBody
import com.example.game.model.PenStyle
import com.example.game.model.PhysicsEvent
import com.example.game.physics.PenPhysicsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PenPhysicsEngineTest {

  @Test
  fun centerFlickDrivesStraightWithZeroSpin() {
    val pen = PenBody(0, PenStyle.BLUE, x = 0f, y = 0f, angle = 0f)
    // Pull straight down (-y) from center so launch is straight up (+y -> -y reversed)
    val launched = PenPhysicsEngine.applyFlickImpulse(
      pen = pen,
      hitWorldX = 0f,
      hitWorldY = 0f,
      pullWorldX = 0f,
      pullWorldY = 0.4f,
    )
    assertTrue("Center flick should move pen upward (-y)", launched.vy < -1.0f)
    assertEquals("Center flick should produce negligible spin", 0f, launched.omega, 0.01f)
  }

  @Test
  fun tipFlickGeneratesStrongSpinTorque() {
    val pen = PenBody(0, PenStyle.RED, x = 0f, y = 0f, angle = 0f)
    val tipX = pen.tipX
    val tipY = pen.tipY
    val launched = PenPhysicsEngine.applyFlickImpulse(
      pen = pen,
      hitWorldX = tipX,
      hitWorldY = tipY,
      pullWorldX = tipX,
      pullWorldY = tipY + 0.4f,
    )
    assertTrue("Tip flick must induce strong angular velocity (spin)", abs(launched.omega) > 5.0f)
    assertTrue("Tip flick should also impart upward velocity", launched.vy < -0.5f)
  }

  @Test
  fun headOnCollisionTransfersMomentumAndEmitsEvent() {
    val a = PenBody(0, PenStyle.BLUE, x = -0.1f, y = 0f, angle = 0f, vx = 2.0f)
    val b = PenBody(1, PenStyle.RED, x = 0.38f, y = 0f, angle = 0f, vx = 0f)
    var sawCollision = false
    var cur = listOf(a, b)
    repeat(20) {
      val result = PenPhysicsEngine.step(cur, 1f / 60f, isDropPhase = false)
      cur = result.pens
      if (result.events.any { it is PhysicsEvent.PenCollision }) {
        sawCollision = true
      }
    }
    assertTrue("Collision event should be emitted on pen impact", sawCollision)
    assertTrue("Stationary pen B should gain rightward velocity after impact", cur[1].vx > 0.3f)
  }

  @Test
  fun penCrossingDeskEdgeTriggersFallOffAndElimination() {
    val edgePen = PenBody(
      playerIndex = 2,
      style = PenStyle.GREEN,
      x = PenPhysicsEngine.DESK_HALF_W + 0.05f,
      y = 0f,
      angle = 0f,
      vx = 0.8f,
    )
    var cur = listOf(edgePen)
    var fellOff = false
    repeat(90) {
      val res = PenPhysicsEngine.step(cur, 1f / 60f, isDropPhase = false)
      cur = res.pens
      if (res.events.any { it is PhysicsEvent.PenFallOff }) fellOff = true
    }
    assertTrue("Pen crossing desk edge should trigger PenFallOff event", fellOff)
    assertTrue("Falling pen must eventually become eliminated", cur[0].isEliminated)
  }

  @Test
  fun dropPhaseKeepsAllPensSafelyInsideDesk() {
    val gathered = PenPhysicsEngine.createUprightGatheredPens()
    var cur = PenPhysicsEngine.releaseUprightDrop(gathered)
    repeat(180) {
      val res = PenPhysicsEngine.step(cur, 1f / 60f, isDropPhase = true)
      cur = res.pens
    }
    cur.forEach { pen ->
      assertFalse("No pen should fall off during upright opening drop", pen.isEliminated || pen.isFalling)
      assertTrue("Pen x must stay inside desk width", abs(pen.x) <= PenPhysicsEngine.DESK_HALF_W)
      assertTrue("Pen y must stay inside desk height", abs(pen.y) <= PenPhysicsEngine.DESK_HALF_H)
    }
  }

  @Test
  fun touchProjectionCapturesTipMiddleAndTail() {
    val pen = PenBody(3, PenStyle.BLACK_GOLD, x = 0f, y = 0f, angle = 0f)
    val midHit = PenPhysicsEngine.projectTouchOntoPen(pen, 0f, 0.02f)
    val tipHit = PenPhysicsEngine.projectTouchOntoPen(pen, pen.tipX, -0.02f)
    val farMiss = PenPhysicsEngine.projectTouchOntoPen(pen, 0f, 0.6f)
    assertNotNull(midHit)
    assertNotNull(tipHit)
    assertEquals(null, farMiss)
    assertTrue(abs(midHit!!.normalizedOffset) < 0.1f)
    assertTrue(tipHit!!.normalizedOffset > 0.9f)
  }
}
