package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural audio engine generating authentic wooden desk clatter, plastic pen flick,
 * collision clicks, fall-off whoosh/thud, turn cue, and celebration fanfare with zero
 * external audio files.
 */
class PenAudioEngine(context: Context) {

  private val appContext = context.applicationContext
  private var soundPool: SoundPool? = null
  @Volatile private var soundEnabled = true
  @Volatile private var released = false

  private var idFlick = 0
  private var idCollision = 0
  private var idWoodBounce = 0
  private var idFallOff = 0
  private var idTurnCue = 0
  private var idVictory = 0

  init {
    val attrs =
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    soundPool =
      SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(attrs)
        .build()

    CoroutineScope(Dispatchers.IO).launch {
      generateAndLoadAll()
    }
  }

  fun setEnabled(enabled: Boolean) {
    soundEnabled = enabled
  }

  fun playFlick(powerFraction: Float) {
    if (!soundEnabled || idFlick == 0) return
    val vol = (0.38f + powerFraction * 0.55f).coerceIn(0.2f, 0.95f)
    val rate = (0.90f + powerFraction * 0.30f).coerceIn(0.8f, 1.3f)
    soundPool?.play(idFlick, vol, vol, 2, 0, rate)
  }

  fun playCollision(intensity: Float) {
    if (!soundEnabled || idCollision == 0) return
    val clamped = intensity.coerceIn(0.1f, 1f)
    val vol = (0.20f + clamped * 0.72f).coerceIn(0.12f, 0.92f)
    val rate = (0.86f + clamped * 0.38f + Random.nextFloat() * 0.08f).coerceIn(0.8f, 1.4f)
    soundPool?.play(idCollision, vol, vol, 1, 0, rate)
  }

  fun playDeskBounce(intensity: Float) {
    if (!soundEnabled || idWoodBounce == 0) return
    val clamped = intensity.coerceIn(0.12f, 1f)
    val vol = (0.22f + clamped * 0.65f).coerceIn(0.15f, 0.9f)
    val rate = (0.82f + clamped * 0.32f + Random.nextFloat() * 0.14f).coerceIn(0.75f, 1.35f)
    soundPool?.play(idWoodBounce, vol, vol, 1, 0, rate)
  }

  fun playFallOff() {
    if (!soundEnabled || idFallOff == 0) return
    soundPool?.play(idFallOff, 0.78f, 0.78f, 3, 0, 1.0f)
  }

  fun playTurnCue() {
    if (!soundEnabled || idTurnCue == 0) return
    soundPool?.play(idTurnCue, 0.32f, 0.32f, 1, 0, 1.0f)
  }

  fun playVictory() {
    if (!soundEnabled || idVictory == 0) return
    soundPool?.play(idVictory, 0.85f, 0.85f, 4, 0, 1.0f)
  }

  fun release() {
    released = true
    soundPool?.release()
    soundPool = null
  }

  private fun generateAndLoadAll() {
    if (released) return
    val pool = soundPool ?: return
    val cache = appContext.cacheDir
    val sr = SAMPLE_RATE

    idFlick = loadWav(pool, File(cache, "pf_flick.wav"), synthFlick(sr))
    idCollision = loadWav(pool, File(cache, "pf_collision.wav"), synthCollision(sr))
    idWoodBounce = loadWav(pool, File(cache, "pf_bounce.wav"), synthWoodBounce(sr))
    idFallOff = loadWav(pool, File(cache, "pf_fall.wav"), synthFallOff(sr))
    idTurnCue = loadWav(pool, File(cache, "pf_turn.wav"), synthTurnCue(sr))
    idVictory = loadWav(pool, File(cache, "pf_victory.wav"), synthVictory(sr))
  }

  private fun loadWav(pool: SoundPool, file: File, samples: FloatArray): Int {
    if (released) return 0
    return try {
      writeWavFile(file, samples, SAMPLE_RATE)
      pool.load(file.absolutePath, 1)
    } catch (_: Exception) {
      0
    }
  }

  private fun synthFlick(sr: Int): FloatArray {
    val len = (sr * 0.11).toInt()
    val out = FloatArray(len)
    val rng = Random(101)
    var lp = 0f
    for (i in 0 until len) {
      val t = i.toFloat() / sr
      val env = exp(-t * 48f)
      val snapNoise = (rng.nextFloat() * 2f - 1f) * exp(-t * 110f)
      lp = lp * 0.55f + snapNoise * 0.45f
      val body = sin(2.0 * PI * (720.0 - t * 2600.0).coerceAtLeast(180.0) * t).toFloat() * env
      val click = sin(2.0 * PI * 2150.0 * t).toFloat() * exp(-t * 140f)
      out[i] = (body * 0.48f + click * 0.34f + (snapNoise - lp) * 0.55f).coerceIn(-1f, 1f)
    }
    return out
  }

  private fun synthCollision(sr: Int): FloatArray {
    val len = (sr * 0.085).toInt()
    val out = FloatArray(len)
    val rng = Random(202)
    for (i in 0 until len) {
      val t = i.toFloat() / sr
      // Crisp hard plastic ballpoint pen clack
      val hi = sin(2.0 * PI * 2480.0 * t).toFloat() * exp(-t * 115f)
      val mid = sin(2.0 * PI * 1410.0 * t).toFloat() * exp(-t * 82f)
      val woody = sin(2.0 * PI * 540.0 * t).toFloat() * exp(-t * 58f)
      val transient = (rng.nextFloat() * 2f - 1f) * exp(-t * 240f)
      out[i] = (hi * 0.36f + mid * 0.42f + woody * 0.25f + transient * 0.35f).coerceIn(-1f, 1f)
    }
    return out
  }

  private fun synthWoodBounce(sr: Int): FloatArray {
    val len = (sr * 0.14).toInt()
    val out = FloatArray(len)
    val rng = Random(303)
    var lp = 0f
    for (i in 0 until len) {
      val t = i.toFloat() / sr
      // Hollow wooden classroom desk thud + subtle plastic rattle
      val thudFreq = 190.0 * exp(-t * 14.0) + 95.0
      val thud = sin(2.0 * PI * thudFreq * t).toFloat() * exp(-t * 36f)
      val knock = sin(2.0 * PI * 420.0 * t).toFloat() * exp(-t * 58f)
      val rattle = sin(2.0 * PI * 1650.0 * t).toFloat() * exp(-t * 95f) * 0.22f
      val raw = rng.nextFloat() * 2f - 1f
      lp = lp * 0.8f + raw * 0.2f
      val noise = lp * exp(-t * 65f)
      out[i] = (thud * 0.62f + knock * 0.32f + rattle + noise * 0.35f).coerceIn(-1f, 1f)
    }
    return out
  }

  private fun synthFallOff(sr: Int): FloatArray {
    val len = (sr * 0.48).toInt()
    val out = FloatArray(len)
    val rng = Random(404)
    var lp = 0f
    for (i in 0 until len) {
      val t = i.toFloat() / sr
      // Soft descending whoosh followed by a distant classroom floor clatter
      val whooshEnv = if (t < 0.26f) sin(PI * t / 0.26).toFloat() * 0.25f else 0f
      val noise = rng.nextFloat() * 2f - 1f
      lp = lp * 0.88f + noise * 0.12f
      val pitchDrop = sin(2.0 * PI * (480.0 - t * 900.0).coerceAtLeast(110.0) * t).toFloat() *
        if (t < 0.28f) exp(-t * 9f) * 0.22f else 0f

      val floorHitT = t - 0.30f
      val floorHit =
        if (floorHitT >= 0f) {
          val h1 = sin(2.0 * PI * 145.0 * floorHitT).toFloat() * exp(-floorHitT * 38f) * 0.55f
          val h2 = sin(2.0 * PI * 980.0 * floorHitT).toFloat() * exp(-floorHitT * 65f) * 0.28f
          val bounceT = t - 0.39f
          val bounce =
            if (bounceT >= 0f) {
              sin(2.0 * PI * 210.0 * bounceT).toFloat() * exp(-bounceT * 52f) * 0.22f
            } else 0f
          h1 + h2 + bounce
        } else 0f

      out[i] = (lp * whooshEnv + pitchDrop + floorHit).coerceIn(-1f, 1f)
    }
    return out
  }

  private fun synthTurnCue(sr: Int): FloatArray {
    val len = (sr * 0.09).toInt()
    val out = FloatArray(len)
    for (i in 0 until len) {
      val t = i.toFloat() / sr
      // Warm classroom woodblock tap
      val f1 = sin(2.0 * PI * 680.0 * t).toFloat() * exp(-t * 48f)
      val f2 = sin(2.0 * PI * 1020.0 * t).toFloat() * exp(-t * 72f)
      out[i] = (f1 * 0.55f + f2 * 0.25f).coerceIn(-1f, 1f)
    }
    return out
  }

  private fun synthVictory(sr: Int): FloatArray {
    val len = (sr * 1.15).toInt()
    val out = FloatArray(len)
    // Joyful ascending major triad + high sparkle chord (C5 - E5 - G5 - C6)
    val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
    val starts = floatArrayOf(0.0f, 0.11f, 0.22f, 0.34f)
    val decays = floatArrayOf(5.8f, 5.4f, 5.0f, 3.2f)
    for (i in 0 until len) {
      val t = i.toFloat() / sr
      var sum = 0f
      for (n in notes.indices) {
        val nt = t - starts[n]
        if (nt >= 0f) {
          val attack = (nt / 0.014f).coerceAtMost(1f)
          val env = attack * exp(-nt * decays[n])
          val fundamental = sin(2.0 * PI * notes[n] * nt).toFloat()
          val overtone = sin(2.0 * PI * notes[n] * 2.0 * nt).toFloat() * 0.26f
          val chime = sin(2.0 * PI * notes[n] * 3.0 * nt).toFloat() * 0.08f
          sum += (fundamental + overtone + chime) * env * 0.34f
        }
      }
      out[i] = sum.coerceIn(-1f, 1f)
    }
    return out
  }

  private fun writeWavFile(file: File, samples: FloatArray, sampleRate: Int) {
    val dataSize = samples.size * 2
    val headerSize = 44
    val buffer = ByteBuffer.allocate(headerSize + dataSize).order(ByteOrder.LITTLE_ENDIAN)

    buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
    buffer.putInt(36 + dataSize)
    buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
    buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
    buffer.putInt(16) // PCM chunk size
    buffer.putShort(1.toShort()) // PCM format
    buffer.putShort(1.toShort()) // Mono
    buffer.putInt(sampleRate)
    buffer.putInt(sampleRate * 2) // byte rate
    buffer.putShort(2.toShort()) // block align
    buffer.putShort(16.toShort()) // bits per sample
    buffer.put("data".toByteArray(Charsets.US_ASCII))
    buffer.putInt(dataSize)

    for (s in samples) {
      val pcm = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
      buffer.putShort(pcm)
    }

    FileOutputStream(file).use { it.write(buffer.array()) }
  }

  companion object {
    private const val SAMPLE_RATE = 22050
  }
}
