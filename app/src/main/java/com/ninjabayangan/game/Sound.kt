package com.ninjabayangan.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

// Musik & efek suara dibikin langsung dari kode (nggak perlu file lagu)
class SoundEngine {
    private val rate = 22050
    private val music: AudioTrack
    private val sfx = HashMap<String, AudioTrack>()

    init {
        music = buildTrack(makeMusic(), loop = true)
        sfx["jump"] = buildTrack(sweep(320.0, 760.0, 120, 0.16), loop = false)
        sfx["double"] = buildTrack(sweep(520.0, 1300.0, 150, 0.16), loop = false)
        sfx["coin"] = buildTrack(seq(intArrayOf(88, 93), 55, 0.14), loop = false)
        sfx["check"] = buildTrack(seq(intArrayOf(69, 74, 81), 90, 0.18), loop = false)
        sfx["die"] = buildTrack(makeHit(), loop = false)
        sfx["win"] = buildTrack(seq(intArrayOf(69, 72, 74, 76, 79, 81, 86), 95, 0.2), loop = false)
        sfx["throw"] = buildTrack(noiseSweep(90, 0.18, 0.9), loop = false)
        sfx["arrow"] = buildTrack(sweep(1100.0, 380.0, 110, 0.12), loop = false)
        sfx["slash"] = buildTrack(noiseSweep(140, 0.22, 0.5), loop = false)
        sfx["hurt"] = buildTrack(sweep(420.0, 140.0, 200, 0.2), loop = false)
        sfx["hit"] = buildTrack(sweep(700.0, 300.0, 70, 0.16), loop = false)
        sfx["kill"] = buildTrack(seq(intArrayOf(76, 72, 81), 60, 0.16), loop = false)
        sfx["stomp"] = buildTrack(seq(intArrayOf(60, 72), 60, 0.2), loop = false)
        sfx["heart"] = buildTrack(seq(intArrayOf(76, 81, 88), 70, 0.16), loop = false)
        sfx["trap"] = buildTrack(noiseSweep(220, 0.3, 0.2), loop = false)
        sfx["crumble"] = buildTrack(noiseSweep(260, 0.25, 0.15), loop = false)
        sfx["rumble"] = buildTrack(sweep(90.0, 60.0, 250, 0.22), loop = false)
        sfx["gameover"] = buildTrack(seq(intArrayOf(69, 65, 62, 57), 230, 0.2), loop = false)
        sfx["walljump"] = buildTrack(sweep(420.0, 980.0, 110, 0.15), loop = false)
        sfx["boss"] = buildTrack(seq(intArrayOf(45, 45, 48, 44), 220, 0.24), loop = false)
        sfx["boom"] = buildTrack(noiseSweep(380, 0.4, 0.08), loop = false)
        sfx["blade"] = buildTrack(noiseSweep(170, 0.2, 0.7), loop = false)
        sfx["spike"] = buildTrack(sweep(1600.0, 700.0, 60, 0.15), loop = false)
        sfx["bonk"] = buildTrack(sweep(260.0, 120.0, 90, 0.2), loop = false)
        sfx["troll"] = buildTrack(seq(intArrayOf(79, 78, 77, 76, 74, 76, 79, 83), 70, 0.14), loop = false)
        sfx["spring"] = buildTrack(sweep(180.0, 1400.0, 260, 0.2), loop = false)
        sfx["bossdown"] = buildTrack(seq(intArrayOf(57, 64, 69, 72, 76, 81, 88), 110, 0.22), loop = false)
    }

    // Suara "wush" / "brak" dari derau
    private fun noiseSweep(ms: Int, vol: Double, bright: Double): ShortArray {
        val len = rate * ms / 1000
        val out = DoubleArray(len)
        val rnd = Random(ms)
        var last = 0.0
        for (s in 0 until len) {
            val k = 1.0 - s.toDouble() / len
            val n = rnd.nextDouble() * 2 - 1
            last += (n - last) * bright        // makin kecil = makin berat
            out[s] = last * vol * k * 2.0
        }
        return toPcm(out)
    }

    private fun midiFreq(n: Int) = 440.0 * 2.0.pow((n - 69) / 12.0)
    private fun square(p: Double) = if (p % 1.0 < 0.5) 1.0 else -1.0
    private fun triangle(p: Double) = 4.0 * abs(p % 1.0 - 0.5) - 1.0

    private fun addNotes(
        out: DoubleArray, notes: IntArray, stepLen: Int, vol: Double, decay: Double,
        wave: (Double) -> Double
    ) {
        for (i in notes.indices) {
            val n = notes[i]
            if (n <= 0) continue
            val f = midiFreq(n)
            for (s in 0 until stepLen) {
                val idx = i * stepLen + s
                if (idx >= out.size) break
                val env = min(1.0, s / 120.0) *
                    min(1.0, (stepLen - s) / 300.0) *
                    (1.0 - decay * s / stepLen)
                out[idx] += wave(s * f / rate) * vol * env
            }
        }
    }

    private fun toPcm(d: DoubleArray) =
        ShortArray(d.size) { i -> (d[i].coerceIn(-1.0, 1.0) * 32767).toInt().toShort() }

    private fun sweep(f0: Double, f1: Double, ms: Int, vol: Double): ShortArray {
        val len = rate * ms / 1000
        val out = DoubleArray(len)
        var phase = 0.0
        for (s in 0 until len) {
            val f = f0 + (f1 - f0) * s / len
            phase += f / rate
            out[s] = square(phase) * vol * (1.0 - s.toDouble() / len)
        }
        return toPcm(out)
    }

    private fun seq(notes: IntArray, ms: Int, vol: Double): ShortArray {
        val stepLen = rate * ms / 1000
        val out = DoubleArray(stepLen * notes.size)
        addNotes(out, notes, stepLen, vol, 0.6, ::square)
        return toPcm(out)
    }

    private fun makeHit(): ShortArray {
        val len = rate * 350 / 1000
        val out = DoubleArray(len)
        val rnd = Random(9)
        var phase = 0.0
        for (s in 0 until len) {
            val k = 1.0 - s.toDouble() / len
            phase += (90.0 + 140.0 * k) / rate
            out[s] = (triangle(phase) * 0.3 + (rnd.nextDouble() * 2 - 1) * 0.22) * k * k
        }
        return toPcm(out)
    }

    // Lagu latar nuansa Jepang (tangga nada pentatonik)
    private fun makeMusic(): ShortArray {
        val melody = intArrayOf(
            76, 0, 74, 76, 79, 0, 76, 74, 72, 0, 69, 0, 72, 74, 0, 0,
            76, 0, 79, 81, 84, 0, 81, 79, 76, 74, 72, 0, 74, 0, 0, 0,
            81, 0, 79, 81, 84, 0, 81, 79, 76, 0, 79, 76, 74, 0, 72, 0,
            69, 0, 72, 74, 76, 0, 74, 72, 69, 0, 0, 0, 69, 0, 0, 0
        )
        val bass = intArrayOf(
            45, 0, 0, 0, 52, 0, 0, 0, 45, 0, 0, 0, 52, 0, 0, 0,
            41, 0, 0, 0, 48, 0, 0, 0, 43, 0, 0, 0, 50, 0, 0, 0,
            45, 0, 0, 0, 52, 0, 0, 0, 41, 0, 0, 0, 48, 0, 0, 0,
            43, 0, 0, 0, 50, 0, 0, 0, 45, 0, 0, 0, 45, 0, 0, 0
        )
        val stepLen = rate * 165 / 1000
        val out = DoubleArray(stepLen * melody.size)
        addNotes(out, melody, stepLen, 0.10, 0.75, ::triangle)
        // Bass dibiarin panjang (4 ketukan)
        val bassLong = rate * 165 * 4 / 1000
        for (i in bass.indices) {
            val n = bass[i]
            if (n <= 0) continue
            val f = midiFreq(n)
            for (s in 0 until bassLong) {
                val idx = i * stepLen + s
                if (idx >= out.size) break
                val env = min(1.0, s / 200.0) * (1.0 - 0.7 * s / bassLong)
                out[idx] += triangle(s * f / rate) * 0.2 * env
            }
        }
        // Ketukan drum kecil
        val rnd = Random(4)
        val hit = rate * 25 / 1000
        for (i in melody.indices step 2) {
            val vol = if (i % 8 == 0) 0.08 else 0.04
            for (s in 0 until hit) {
                out[i * stepLen + s] += (rnd.nextDouble() * 2 - 1) * vol * (1.0 - s.toDouble() / hit)
            }
        }
        return toPcm(out)
    }

    private fun buildTrack(data: ShortArray, loop: Boolean): AudioTrack {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(data.size * 2)
            .build()
        track.write(data, 0, data.size)
        if (loop) track.setLoopPoints(0, data.size, -1)
        return track
    }

    fun setMusic(on: Boolean) {
        try {
            if (on) {
                if (music.playState != AudioTrack.PLAYSTATE_PLAYING) music.play()
            } else if (music.playState == AudioTrack.PLAYSTATE_PLAYING) {
                music.pause()
            }
        } catch (e: Exception) {
        }
    }

    fun play(name: String) {
        val t = sfx[name] ?: return
        try {
            t.stop()
            t.reloadStaticData()
            t.play()
        } catch (e: Exception) {
        }
    }

    fun release() {
        music.release()
        sfx.values.forEach { it.release() }
    }
}
