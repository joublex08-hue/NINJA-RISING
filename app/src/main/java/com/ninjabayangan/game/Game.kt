package com.ninjabayangan.game

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.random.Random

// =====================================================================
//  PETA LEVEL
//  #  = tanah / tembok          =  = papan (bisa dilompatin dari bawah)
//  ^  = duri                    C  = koin
//  K  = lentera checkpoint      S  = posisi mulai
//  F  = gerbang finish          H  = hati (nyawa +1)
//  E  = musuh samurai           A  = pelontar panah
//  V  = balok berduri jatuh     X  = tanah rapuh (ambruk kalau diinjek)
//  O  = pintu jebakan (kebuka sendiri pas didekatin)
// =====================================================================

val LEVEL_NAMES = listOf(
    "Belajar Lari", "Jurang & Duri", "Menara Bayangan",
    "Hutan Panah", "Kuil Jebakan", "Benteng Bayangan"
)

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
    ),
    // Level 4: Hutan Panah
    listOf(
        ".",
        ".",
        ".",
        ".............................................................V...V................................V",
        ".",
        "......................CCC",
        ".................................CCCC....................................A",
        "..S...CCC......E..........A..............K......E......E.....C...C.......#.......CC....K....^^^.....H....E......A...........F",
        "#################################XXXX############################################OO################################XXX############",
        "#################################....############################################..################################...############"
    ),
    // Level 5: Kuil Jebakan
    listOf(
        ".",
        ".",
        ".",
        ".........V..V..V.....................................................V...........................V..V",
        "...............................................................E",
        "...............................................................===...===................................................=",
        "....................CCCCCCCCCCCC..................A..................................................................X.....X.......A",
        "..S................................K........A.....#...E....E...^^^^^^^^^...K.H................A....^^...E...E...K..............A...#............F",
        "####################XXXXXXXXXXXX########OO#####OO###############################XXX##OO##XXX########################........###########OOO############",
        "####################............########..#####..###############################...##..##...########################........###########...############"
    ),
    // Level 6: Benteng Bayangan
    listOf(
        ".",
        ".",
        "........................................................................................................................E",
        ".................V.V...............................V..V........................V........................................===..V.V.V",
        "........................E...........................................................................................E",
        "......................======.......................CCCC........................X....................................===",
        "....................................A.......................................X.....X.........A",
        "..S......E...A.................K....#......A.......^^^^...E...E...E...K.H...............A...#...A...............K...^^^^^^^^.........E..E...A...............H..E.....F",
        "######################XXXXXX###########OO#####OO###########################..........##############XXXX#OO#XXX##################################OO#XXX#OO#################",
        "######################......###########..#####..###########################..........##############....#..#...##################################..#...#..#################"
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
    val enemySpawns = ArrayList<Pair<Int, Int>>()
    val launcherSpots = ArrayList<Pair<Int, Int>>()
    val dropperSpots = ArrayList<Pair<Int, Int>>()
    val trapdoorSpots = ArrayList<Pair<Int, Int>>()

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
                'E' -> {
                    enemySpawns.add(r to c)
                    grid[r][c] = '.'
                }
                'V' -> {
                    dropperSpots.add(r to c)
                    grid[r][c] = '.'
                }
                'A' -> launcherSpots.add(r to c)
                'O' -> trapdoorSpots.add(r to c)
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
    var attackHeld = false
    var attackPressed = false

    fun clear() {
        left = false
        right = false
        jumpHeld = false
        jumpPressed = false
        attackHeld = false
        attackPressed = false
    }
}

// =====================================================================
//  BENDA-BENDA BERGERAK
// =====================================================================

class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val size: Float)

class Enemy(var x: Float, val footY: Float) {
    var facing = -1f
    var hp = 2
    var alive = true
    var state = 0          // 0 patroli, 1 ngejar, 2 ancang-ancang, 3 nebas, 4 jeda
    var t = 0f
    var hitFlash = 0f
    var walk = 0f
}

class Arrow(var x: Float, val y: Float, val vx: Float) {
    var life = 3f
}

class Shuriken(var x: Float, val y: Float, val vx: Float) {
    var dist = 0f
    var spin = 0f
}

class Launcher(val r: Int, val c: Int) {
    var cool = 1f + Random.nextFloat()
    var warn = 0f
    var aim = -1f
}

class Dropper(val r: Int, val c: Int) {
    var state = 0          // 0 gantung, 1 goyang, 2 jatuh, 3 mendarat, 4 hilang
    var y = r.toFloat()
    var vy = 0f
    var t = 0f
}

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
    var flipT = 0f
    var runPhase = 0f
    var throwT = 0f
    private var throwCool = 0f
    private var knockT = 0f

    val maxHearts = 3
    var hearts = maxHearts
    var invT = 0f
    var hits = 0
    var dead = false
    var deadT = 0f
    var deaths = 0
    var gameOver = false
    var coins = 0
    var time = 0f
    var finished = false
    var camX = 0f

    private var respawnX = px
    private var respawnY = py
    val takenCoins = HashSet<Int>()
    val takenHearts = HashSet<Int>()
    val litCheckpoints = HashSet<Int>()
    val particles = ArrayList<Particle>()
    val events = ArrayList<String>()

    val enemies = level.enemySpawns.map { (r, c) -> Enemy(c + 0.5f, r + 1f) }
    val launchers = level.launcherSpots.map { (r, c) -> Launcher(r, c) }
    val droppers = level.dropperSpots.map { (r, c) -> Dropper(r, c) }
    val arrows = ArrayList<Arrow>()
    val shurikens = ArrayList<Shuriken>()

    // Tanah rapuh & pintu jebakan: kunci = r * width + c
    val crumbleT = HashMap<Int, Float>()        // lama diinjek
    val brokenUntil = HashMap<Int, Float>()     // kebuka/ambruk sampai detik ke-

    private val G = 32f
    private val JUMP = 13f
    private val SPEED = 6.2f

    val centerX get() = px + w / 2

    fun key(r: Int, c: Int) = r * level.width + c
    fun isBroken(r: Int, c: Int) = brokenUntil.containsKey(key(r, c))

    fun solid(r: Int, c: Int): Boolean {
        return when (level.at(r, c)) {
            '#', 'A' -> true
            'X', 'O' -> !isBroken(r, c)
            else -> false
        }
    }

    fun update(dt: Float, input: Input, viewW: Float) {
        time += dt
        updateParticles(dt)
        updateTiles(dt)

        if (dead) {
            deadT += dt
            if (deadT > 0.9f) respawn()
            updateCamera(dt, viewW)
            return
        }
        if (finished || gameOver) return

        if (invT > 0f) invT -= dt
        if (knockT > 0f) knockT -= dt
        if (throwT > 0f) throwT -= dt
        if (throwCool > 0f) throwCool -= dt

        // ---- Gerak kiri kanan ----
        val target = when {
            knockT > 0f -> vx
            input.right && !input.left -> SPEED
            input.left && !input.right -> -SPEED
            else -> 0f
        }
        val accel = if (onGround) 55f else 32f
        vx = approach(vx, target, accel * dt)
        if (knockT <= 0f) {
            if (target > 0f) facing = 1f
            if (target < 0f) facing = -1f
        }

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
        if (!input.jumpHeld && vy < -5f && knockT <= 0f) vy = -5f

        // ---- Lempar shuriken ----
        if (input.attackPressed) {
            input.attackPressed = false
            if (throwCool <= 0f) {
                shurikens.add(Shuriken(centerX + facing * 0.35f, py + 0.38f, facing * 16f))
                throwT = 0.2f
                throwCool = 0.32f
                events.add("throw")
            }
        }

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

        stepOnTraps(dt)
        checkTiles()
        if (dead) {
            updateCamera(dt, viewW)
            return
        }
        if (py > level.height + 1f) fallDeath()

        updateLaunchers(dt)
        updateArrows(dt)
        updateDroppers(dt)
        updateEnemies(dt, prevBottom)
        updateShurikens(dt)

        if (!dead && centerX >= level.finishCol + 0.3f) {
            finished = true
            events.add("win")
        }

        updateCamera(dt, viewW)
    }

    // ================== KAMERA ==================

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

    // ================== TABRAKAN ==================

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
                if (solid(r, c) || (t == '=' && prevBottom <= r + 0.05f)) {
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
                'C' -> if (takenCoins.add(key(r, c))) {
                    coins++
                    events.add("coin")
                }
                'H' -> if (key(r, c) !in takenHearts && hearts < maxHearts) {
                    takenHearts.add(key(r, c))
                    hearts++
                    events.add("heart")
                }
                '^' -> {
                    val hit = px + w > c + 0.15f && px < c + 0.85f && py + h > r + 0.45f
                    if (hit) {
                        fallDeath()
                        return
                    }
                }
                'K' -> if (litCheckpoints.add(key(r, c))) {
                    respawnX = c + 0.2f
                    respawnY = r + 1f - h
                    events.add("check")
                }
            }
        }
    }

    // ================== JEBAKAN TANAH ==================

    private fun stepOnTraps(dt: Float) {
        // Tanah rapuh: ambruk kalau diinjek > 0.3 detik
        if (onGround) {
            val r = floor(py + h + 0.02f).toInt()
            val left = floor(px).toInt()
            val right = floor(px + w - 0.001f).toInt()
            for (c in left..right) {
                if (level.at(r, c) == 'X' && !isBroken(r, c)) {
                    val k = key(r, c)
                    val t = (crumbleT[k] ?: 0f) + dt
                    crumbleT[k] = t
                    if (t >= 0.3f) {
                        brokenUntil[k] = time + 4f
                        crumbleT.remove(k)
                        events.add("crumble")
                        puff(c + 0.5f, r + 0.3f, 6)
                    }
                }
            }
        }
        // Pintu jebakan: kebuka sendiri pas ninja mendekat
        for ((r, c) in level.trapdoorSpots) {
            if (isBroken(r, c)) continue
            val near = abs(centerX - (c + 0.5f)) < 1.4f && py + h <= r + 0.1f && py + h > r - 2.5f
            if (near) {
                brokenUntil[key(r, c)] = time + 3f
                events.add("trap")
            }
        }
    }

    private fun updateTiles(dt: Float) {
        // Tanah yang udah lewat waktunya balik lagi (kalau ninja nggak lagi di situ)
        val it = brokenUntil.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (time < e.value) continue
            val r = e.key / level.width
            val c = e.key % level.width
            val overlap = px + w > c && px < c + 1 && py + h > r && py < r + 1
            if (!overlap) it.remove()
        }
        // Retakan yang nggak diinjek lagi pelan-pelan pulih
        val ct = crumbleT.entries.iterator()
        while (ct.hasNext()) {
            val e = ct.next()
            if (!onGround) e.setValue(e.value - dt * 0.5f)
            if (e.value <= 0f) ct.remove()
        }
    }

    // ================== PANAH ==================

    private fun updateLaunchers(dt: Float) {
        for (l in launchers) {
            l.cool -= dt
            val ly = l.r + 0.5f
            val dx = centerX - (l.c + 0.5f)
            val inRange = abs(dx) < 11f && abs((py + h / 2) - ly) < 3f
            if (l.warn > 0f) {
                l.warn -= dt
                if (l.warn <= 0f) {
                    arrows.add(Arrow(l.c + 0.5f + l.aim * 0.6f, ly, l.aim * 11f))
                    l.cool = 1.7f + Random.nextFloat() * 0.6f
                    events.add("arrow")
                }
            } else if (inRange && l.cool <= 0f) {
                l.aim = if (dx < 0f) -1f else 1f
                l.warn = 0.3f
            }
        }
    }

    private fun updateArrows(dt: Float) {
        val it = arrows.iterator()
        while (it.hasNext()) {
            val a = it.next()
            a.x += a.vx * dt
            a.life -= dt
            val tip = a.x + sign(a.vx) * 0.3f
            if (a.life <= 0f || solid(floor(a.y).toInt(), floor(tip).toInt())) {
                it.remove()
                continue
            }
            if (tip > px && tip < px + w && a.y > py && a.y < py + h) {
                hurt(a.x - a.vx)
                it.remove()
            }
        }
    }

    // ================== BALOK JATUH ==================

    private fun updateDroppers(dt: Float) {
        for (d in droppers) {
            when (d.state) {
                0 -> if (centerX > d.c - 0.5f && centerX < d.c + 1.5f && py > d.r) {
                    d.state = 1
                    d.t = 0.25f
                    events.add("rumble")
                }
                1 -> {
                    d.t -= dt
                    if (d.t <= 0f) d.state = 2
                }
                2 -> {
                    d.vy += 40f * dt
                    d.y += d.vy * dt
                    val below = floor(d.y + 1f).toInt()
                    if (solid(below, d.c) || level.at(below, d.c) == '=' || d.y > level.height + 1) {
                        d.y = below - 1f
                        d.state = 3
                        d.t = 0.4f
                        events.add("trap")
                        puff(d.c + 0.5f, d.y + 1f, 8)
                    }
                    val hit = px + w > d.c + 0.1f && px < d.c + 0.9f && py < d.y + 1f && py + h > d.y + 0.2f
                    if (hit) hurt(d.c + 0.5f)
                }
                3 -> {
                    d.t -= dt
                    if (d.t <= 0f) d.state = 4
                }
            }
        }
    }

    // ================== MUSUH ==================

    private fun groundUnder(x: Float, footY: Float): Boolean {
        val r = floor(footY + 0.05f).toInt()
        val c = floor(x).toInt()
        return solid(r, c) || level.at(r, c) == '='
    }

    private fun updateEnemies(dt: Float, prevBottom: Float) {
        for (e in enemies) {
            if (!e.alive) continue
            if (e.hitFlash > 0f) e.hitFlash -= dt
            val dx = centerX - e.x
            val sameFloor = abs((py + h) - e.footY) < 1.6f
            val seen = sameFloor && abs(dx) < 6f && !dead

            when (e.state) {
                0, 1 -> {
                    e.state = if (seen) 1 else 0
                    if (seen) e.facing = if (dx < 0f) -1f else 1f
                    if (seen && abs(dx) < 1.15f) {
                        e.state = 2
                        e.t = 0.35f
                    } else {
                        val sp = if (e.state == 1) 3.2f else 1.5f
                        val nx = e.x + e.facing * sp * dt
                        val front = nx + e.facing * 0.35f
                        val wall = solid(floor(e.footY - 0.5f).toInt(), floor(front).toInt())
                        if (wall || !groundUnder(front, e.footY)) {
                            if (e.state == 0) e.facing = -e.facing
                        } else {
                            e.x = nx
                            e.walk += sp * dt * 2.2f
                        }
                    }
                }
                2 -> {
                    e.t -= dt
                    if (e.t <= 0f) {
                        e.state = 3
                        e.t = 0.18f
                        events.add("slash")
                    }
                }
                3 -> {
                    e.t -= dt
                    val reach = (dx * e.facing) in -0.2f..1.4f && abs((py + h) - e.footY) < 1.2f
                    if (reach) hurt(e.x)
                    if (e.t <= 0f) {
                        e.state = 4
                        e.t = 0.7f
                    }
                }
                4 -> {
                    e.t -= dt
                    if (e.t <= 0f) e.state = 0
                }
            }

            // Tabrakan sama ninja
            val overlapX = px + w > e.x - 0.32f && px < e.x + 0.32f
            val enemyTop = e.footY - 1.05f
            if (overlapX && py + h > enemyTop && py < e.footY) {
                if (vy > 0f && prevBottom <= enemyTop + 0.35f) {
                    // Nginjek kepala musuh
                    killEnemy(e)
                    vy = -11f
                    airJumps = 1
                    events.add("stomp")
                } else {
                    hurt(e.x)
                }
            }
        }
    }

    private fun killEnemy(e: Enemy) {
        e.alive = false
        coins++
        events.add("kill")
        puff(e.x, e.footY - 0.5f, 14)
    }

    private fun updateShurikens(dt: Float) {
        val it = shurikens.iterator()
        while (it.hasNext()) {
            val s = it.next()
            val step = s.vx * dt
            s.x += step
            s.dist += abs(step)
            s.spin += dt * 25f
            if (s.dist > 10f || solid(floor(s.y).toInt(), floor(s.x).toInt())) {
                it.remove()
                continue
            }
            var hitSomething = false
            for (e in enemies) {
                if (!e.alive) continue
                if (abs(s.x - e.x) < 0.4f && s.y > e.footY - 1.1f && s.y < e.footY) {
                    e.hp--
                    e.hitFlash = 0.15f
                    e.x += sign(s.vx) * 0.25f
                    if (e.hp <= 0) killEnemy(e) else events.add("hit")
                    hitSomething = true
                    break
                }
            }
            if (hitSomething) it.remove()
        }
    }

    // ================== KENA DAMAGE / MATI ==================

    private fun hurt(fromX: Float) {
        if (invT > 0f || dead || finished || gameOver) return
        hearts--
        hits++
        invT = 1.3f
        knockT = 0.25f
        vx = (if (centerX < fromX) -1f else 1f) * 7f
        vy = -7f
        events.add("hurt")
        if (hearts <= 0) {
            loseAll()
        }
    }

    // Jatuh ke jurang / kena duri
    private fun fallDeath() {
        if (dead) return
        hearts--
        hits++
        deaths++
        if (hearts <= 0) {
            loseAll()
            return
        }
        dead = true
        deadT = 0f
        events.add("die")
        puff(centerX, py + h * 0.5f, 16)
    }

    private fun loseAll() {
        hearts = 0
        dead = true
        deadT = 0f
        gameOver = true
        events.add("die")
        events.add("gameover")
        puff(centerX, py + h * 0.5f, 20)
    }

    private fun respawn() {
        if (gameOver) return
        dead = false
        px = respawnX
        py = respawnY
        vx = 0f
        vy = 0f
        facing = 1f
        airJumps = 1
        flipT = 0f
        invT = 1f
        arrows.clear()
        brokenUntil.clear()
        crumbleT.clear()
        for (d in droppers) {
            d.state = 0
            d.y = d.r.toFloat()
            d.vy = 0f
        }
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

    // Bintang: 3 kalau nggak pernah kena, 2 kalau kena maks 2x, sisanya 1
    fun stars() = when {
        hits == 0 -> 3
        hits <= 2 -> 2
        else -> 1
    }
}

fun approach(v: Float, target: Float, step: Float): Float =
    if (v < target) min(v + step, target) else max(v - step, target)
