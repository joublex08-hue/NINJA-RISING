package com.ninjabayangan.game

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// =====================================================================
//  PETA LEVEL
//  #  = tanah / tembok        =  = papan (bisa dilompatin dari bawah)
//  ^  = duri                  C  = koin
//  K  = lentera checkpoint    S  = posisi mulai
//  F  = gerbang finish        .  = kosong
// =====================================================================

val LEVEL_NAMES = listOf("Belajar Lari", "Jurang & Duri", "Menara Bayangan")

val LEVELS: List<List<String>> = listOf(
    // Level 1: Belajar lari & lompat
    listOf(
        ".",
        ".",
        ".",
        "..............................................................CC....................CC",
        "....................................................................................==",
        "..................CC...........CCCC.............CCC.....CC....##",
        "............CC...........CCC...====...###...............==....##................==",
        "..S..CCCC...##....^^..................###...K...^^^...........##..^^^^..CCCCC.................F",
        "#########################...###########################....#########################################",
        "#########################...###########################....#########################################"
    ),
    // Level 2: Jurang & duri
    listOf(
        ".",
        ".",
        ".........................................................CCC........................................CC",
        ".........................................................===...................................CC",
        "..................................................................CCC......................CC.......##",
        "............CCC....CCCC......CCC........CC..........===.........##...##...CC...CC..............==...##",
        "...........................##...##......==......................##...##....................==.......##",
        "..S...CCC...^^^............##^^^##.............K....^^^^^^^^^...##...##...^^...^^....K..............##.^^^^^....CCCC........F",
        "###################....###############......######################...####################........#################################",
        "###################....###############......######################...####################........#################################"
    ),
    // Level 3: Menara bayangan
    listOf(
        ".",
        "......................................CCC",
        "......................................===.............CC................................................CC",
        "............CC..............................CC........##.......................................CCC......##",
        "............##....CC...............==.......==........##...........C...............C...........###......##...==",
        "............##....==..CCC........................##...##........C..=..C............#...........###......##..........CCC..CCC",
        "........##..##..................==...............##...##........=.....=.......#....#...........###......##",
        "..S.....##^^##........^^^...K...^^^^^^^^^^^^.....##^^^##..K................^^.#.^^.#.^^...K....###^^^^^^##..........^^^..^^^....CCCCCC........F",
        "################.....#######################....##############..........###################################......#####################################",
        "################.....#######################....##############..........###################################......#####################################"
    )
)

class Level(rows: List<String>) {
    val height = rows.size
    val width = rows.maxOf { it.length }
    private val grid: Array<CharArray> = Array(height) { r ->
        CharArray(width) { c -> rows[r].getOrElse(c) { '.' } }
    }
    var startX = 1f
    var startY = 7f
    var finishCol = width - 2
    var totalCoins = 0

    init {
        for (r in 0 until height) for (c in 0 until width) {
            when (grid[r][c]) {
                'S' -> {
                    startX = c.toFloat()
                    startY = r.toFloat()
                    grid[r][c] = '.'
                }
                'F' -> finishCol = c
                'C' -> totalCoins++
            }
        }
    }

    fun at(r: Int, c: Int): Char {
        if (c < 0 || c >= width) return '#'          // tembok di pinggir peta
        if (r < 0 || r >= height) return '.'
        return grid[r][c]
    }
}

// =====================================================================
//  INPUT DARI TOMBOL LAYAR
// =====================================================================

class Input {
    var left = false
    var right = false
    var jumpHeld = false
    var jumpPressed = false

    fun clear() {
        left = false
        right = false
        jumpHeld = false
        jumpPressed = false
    }
}

class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val size: Float)

// =====================================================================
//  LOGIKA GAME
// =====================================================================

class Game(val levelIndex: Int) {
    val level = Level(LEVELS[levelIndex])

    // Ukuran kotak tabrakan ninja (dalam satuan kotak peta)
    val w = 0.6f
    val h = 0.95f

    var px = level.startX + 0.2f
    var py = level.startY + 1f - h
    var vx = 0f
    var vy = 0f
    var facing = 1f
    var onGround = false
    private var coyote = 0f
    private var jumpBuf = 0f
    private var airJumps = 1
    var flipT = 0f                 // animasi salto pas lompat kedua
    var runPhase = 0f

    var dead = false
    var deadT = 0f
    var deaths = 0
    var coins = 0
    var time = 0f
    var finished = false
    var camX = 0f

    private var respawnX = px
    private var respawnY = py
    val takenCoins = HashSet<Int>()
    val litCheckpoints = HashSet<Int>()
    val particles = ArrayList<Particle>()
    val events = ArrayList<String>()

    private val G = 32f
    private val JUMP = 13f
    private val SPEED = 6.2f

    val centerX get() = px + w / 2

    fun update(dt: Float, input: Input, viewW: Float) {
        time += dt
        updateParticles(dt)

        if (dead) {
            deadT += dt
            if (deadT > 0.9f) respawn()
            updateCamera(dt, viewW)
            return
        }
        if (finished) return

        // ---- Gerak kiri kanan ----
        val target = when {
            input.right && !input.left -> SPEED
            input.left && !input.right -> -SPEED
            else -> 0f
        }
        val accel = if (onGround) 55f else 32f
        vx = approach(vx, target, accel * dt)
        if (target > 0f) facing = 1f
        if (target < 0f) facing = -1f

        // ---- Lompat ----
        coyote = if (onGround) 0.1f else coyote - dt
        if (input.jumpPressed) {
            jumpBuf = 0.12f
            input.jumpPressed = false
        } else {
            jumpBuf -= dt
        }
        if (jumpBuf > 0f) {
            if (coyote > 0f) {
                vy = -JUMP
                coyote = 0f
                jumpBuf = 0f
                events.add("jump")
            } else if (airJumps > 0) {
                vy = -JUMP * 0.9f
                airJumps--
                jumpBuf = 0f
                flipT = 0.45f
                events.add("double")
                puff(centerX, py + h, 6)
            }
        }
        // Lepas tombol lebih cepat = lompat lebih pendek
        if (!input.jumpHeld && vy < -5f) vy = -5f

        vy = min(vy + G * dt, 20f)
        if (flipT > 0f) flipT -= dt

        // ---- Gerak + tabrakan ----
        px += vx * dt
        resolveX()
        val prevBottom = py + h
        py += vy * dt
        onGround = false
        resolveY(prevBottom)
        if (onGround) {
            airJumps = 1
            flipT = 0f
        }
        px = px.coerceIn(0f, level.width - w)

        if (onGround) runPhase += abs(vx) * dt * 2.2f

        checkTiles()
        if (py > level.height + 1f) die()

        if (centerX >= level.finishCol + 0.3f) {
            finished = true
            events.add("win")
        }

        updateCamera(dt, viewW)
    }

    fun snapCamera(viewW: Float) {
        camX = camTarget(viewW)
    }

    private fun camTarget(viewW: Float): Float {
        val maxCam = max(0f, level.width - viewW)
        return (centerX - viewW * 0.38f).coerceIn(0f, maxCam)
    }

    private fun updateCamera(dt: Float, viewW: Float) {
        camX += (camTarget(viewW) - camX) * min(1f, dt * 7f)
    }

    private fun solid(r: Int, c: Int) = level.at(r, c) == '#'

    private fun resolveX() {
        val top = floor(py).toInt()
        val bottom = floor(py + h - 0.001f).toInt()
        if (vx > 0f) {
            val c = floor(px + w).toInt()
            for (r in top..bottom) if (solid(r, c)) {
                px = c - w - 0.001f
                vx = 0f
                return
            }
        } else if (vx < 0f) {
            val c = floor(px).toInt()
            for (r in top..bottom) if (solid(r, c)) {
                px = c + 1f + 0.001f
                vx = 0f
                return
            }
        }
    }

    private fun resolveY(prevBottom: Float) {
        val left = floor(px).toInt()
        val right = floor(px + w - 0.001f).toInt()
        if (vy > 0f) {
            val r = floor(py + h).toInt()
            for (c in left..right) {
                val t = level.at(r, c)
                if (t == '#' || (t == '=' && prevBottom <= r + 0.05f)) {
                    py = r - h
                    vy = 0f
                    onGround = true
                    return
                }
            }
        } else if (vy < 0f) {
            val r = floor(py).toInt()
            for (c in left..right) if (solid(r, c)) {
                py = r + 1f
                vy = 0f
                return
            }
        }
    }

    private fun checkTiles() {
        val top = floor(py).toInt()
        val bottom = floor(py + h - 0.001f).toInt()
        val left = floor(px).toInt()
        val right = floor(px + w - 0.001f).toInt()
        for (r in top..bottom) for (c in left..right) {
            when (level.at(r, c)) {
                'C' -> {
                    val key = r * level.width + c
                    if (key !in takenCoins) {
                        takenCoins.add(key)
                        coins++
                        events.add("coin")
                    }
                }
                '^' -> {
                    // Kotak bahaya duri lebih kecil dari kotaknya biar adil
                    val hit = px + w > c + 0.15f && px < c + 0.85f && py + h > r + 0.45f
                    if (hit) {
                        die()
                        return
                    }
                }
                'K' -> {
                    val key = r * level.width + c
                    if (key !in litCheckpoints) {
                        litCheckpoints.add(key)
                        respawnX = c + 0.2f
                        respawnY = r + 1f - h
                        events.add("check")
                    }
                }
            }
        }
    }

    private fun die() {
        if (dead) return
        dead = true
        deadT = 0f
        deaths++
        events.add("die")
        puff(centerX, py + h * 0.5f, 16)
    }

    private fun respawn() {
        dead = false
        px = respawnX
        py = respawnY
        vx = 0f
        vy = 0f
        facing = 1f
        airJumps = 1
        flipT = 0f
    }

    private fun puff(x: Float, y: Float, n: Int) {
        repeat(n) {
            particles.add(
                Particle(
                    x, y,
                    (Random.nextFloat() - 0.5f) * 5f,
                    -Random.nextFloat() * 3f,
                    0.5f + Random.nextFloat() * 0.4f,
                    0.12f + Random.nextFloat() * 0.15f
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 4f * dt
            p.life -= dt
        }
        particles.removeAll { it.life <= 0f }
    }

    // Bintang: 3 kalau nggak pernah mati, 2 kalau mati maks 2x, sisanya 1
    fun stars() = when {
        deaths == 0 -> 3
        deaths <= 2 -> 2
        else -> 1
    }
}

fun approach(v: Float, target: Float, step: Float): Float =
    if (v < target) min(v + step, target) else max(v - step, target)
