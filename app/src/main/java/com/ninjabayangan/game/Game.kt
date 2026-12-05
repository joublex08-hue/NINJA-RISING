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
//  B  = bos (cuma di level HARD)
//  --- jebakan troll (level 11-15) ---
//  P  = lantai palsu (keliatan tanah, langsung ambruk)
//  Q  = duri ngumpet (nongol pas didekatin)
//  I  = balok gaib (muncul pas kesundul dari bawah)
//  N  = jembatan gaib (nggak keliatan tapi bisa diinjek)
//  G  = gerbang palsu (kabur pas didekatin)
//  Y  = koin bom (meledak kalau diambil)
// =====================================================================

val LEVEL_NAMES = listOf(
    "Belajar Lari", "Jurang & Duri", "Menara Bayangan", "Hutan Panah", "Kuil Jebakan",
    "Benteng Bayangan", "Tebing Kembar", "Hutan Bambu", "Gua Bulan", "Istana Oni",
    "Lembah Salju", "Jembatan Gaib", "Gua Es", "Puncak Tipuan", "Kuil Salju Iblis"
)

// Level kelipatan 5 = HARD + ada bos di ujungnya
fun isHardLevel(i: Int) = (i + 1) % 5 == 0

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
    // Level 5: Kuil Jebakan (HARD + BOS)
    listOf(
        ".....................................................................................................................................................................#",
        ".....................................................................................................................................................................#",
        ".....................................................................................................................................................................#",
        "........V.V.V.V.........V...........................................V.............................V.V............................V...................................#",
        ".................................................................E.....E.........................................................................#...................#",
        ".................................................................===...===............................................X..........................#...................#",
        "..................CCCCCCCCCCCC.................A...............................................A...................X.....X.......................#...................#",
        "..S..............................K.......A.....#.......E..E..E...^^^^^^^^^...K..............A..#...^^...E..E..A..............^^^...E......K.H....#..............B..F.#",
        "##################XXXXXXXXXXXX#######OO#####OO####OO############################XXX#OO#XXX########################........##########################################################",
        "##################............#######..#####..####..############################...#..#...########################........##########################################################"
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
    ),
    // Level 7: Tebing Kembar
    listOf(
        "..............................................C",
        "..........C...................................#.......................#..................C",
        "..........#.........#............C............#...................#...#..................#.........#",
        "..........#.........#............#............#...V...............#...#..................#.........#",
        ".........C#.........#............#............#...............#...#...#...............#..#.........#",
        "..........#.........#............#............#...............#...#...#...............#..#.........#",
        ".........C#.........#............#............#...............#...#...#...............#..#.........#",
        "..S.......#.........#^^^^........#......K.....#........E......#...#...#^^^^^^..K......#..#.....A...#....E.....H.......F",
        "##############################...#...##############################################...#..#.##################################",
        "##############################...#...##############################################...#..#.##################################"
    ),
    // Level 8: Hutan Bambu
    listOf(
        ".",
        "...................................................#..........................#",
        "...................#...............................#..........................#...........................#.....................#",
        ".............V.V...#..............#...........V....#......................#...#.....V.....................#.....................#..V",
        "...................#..............#................#......................#...#........................#..#.....................#",
        "...................#..............#................#.....==...............#...#........................#..#.....................#",
        "..................A#..............#................#..............A.......#...#........................#..#.....................#",
        "..S......E.........#...E...E......#.....K..........#^^^^.E....A...#...K...#^^^#...E..E.......A.........#..#....K.H....E..E..E...#^^^^^..........F",
        "###############################...#..#######XXXXX#########################################OO####OO###..#..#.##########################################",
        "###############################...#..#######.....#########################################..####..###..#..#.##########################################"
    ),
    // Level 9: Gua Bulan
    listOf(
        ".",
        ".....................#.....................................................................#......#",
        ".................#...#..............................#......................................#......#.............E..............................#",
        ".................#...#................#......V.V....#......................................#...#..#.............===..V.V.V.....................#",
        ".................#...#................#.............#......................................#...#..#........E...................................#",
        ".................#...#................#..X..........#......................................#...#..#........===.................................#",
        "........CCCCCC...#...#.............X..#............A#...........................A..........#...#..#............................................#",
        "..S..............#...#A...E...K.......#.......E.....#^^^^...K...............A...#...E..E...#...#..#..K.H...^^^^^^^^^....................E..A...#..........F",
        "########XXXXXX####OO##############....#....####################XXXX#OO#XXXX#################...#..##########################OO#XXX#OO###########################",
        "########......####..##############....#....####################....#..#....#################...#..##########################..#...#..###########################"
    ),
    // Level 10: Istana Oni (HARD + BOS)
    listOf(
        ".......................................................................................................................................................................................................#",
        ".......................#..........................................................................#....................................................................................................#",
        ".......................#........................................#..........................#......#.........................E..................................................#.......................#",
        "..............V.V......#..V........V............................V..........................#..V...#............V............===...........#........V...........................#.......................#",
        ".......................#........E............................#..#..........................#......#....................E..................#....................................#.......................#",
        ".......................#......========.......................#..#..X.......................#......#....................===................#..X.................................#.......................#",
        ".......................#......................A..............#..#.........................A#......#....................................X..#.............A......................#.......................#",
        "..S.....E..E.......A...#^^^^^...........K.....#.....A........#..#.......E..E..E..A...K.H...#^^^^^^#................A...^^^^^^^^^^..K......#......E.E.E..#......A........K.H....#..................B..F.#",
        "##############################XXXXXXXX#####OO####OO####OO##..#..#....################################XXXX#OO#XXXX#####################....#...#############OO#####OO###################################################",
        "##############################........#####..####..####..##..#..#....################################....#..#....#####################....#...#############..#####..###################################################"
    ),
    // Level 11: Lembah Salju
    listOf(
        ".",
        ".",
        ".",
        "............................................................................................................V",
        ".",
        "..........................C.....II..................................................................................II",
        "................................................CCCC......................................##.##............................................CCC",
        "..S...CCCC..........K.....Q............K...................CCYCC...K.H....E........Q.Q....##Q##...K.....G......E.........Q....K....A.........Y....Q...E.......F",
        "#############PPP###############....#########....NNNN....#######################PP######################OOO#########....################PPP###########################",
        "#############PPP###############....#########............#######################PP######################...#########....################PPP###########################"
    ),
    // Level 12: Jembatan Gaib
    listOf(
        ".",
        "..............................................................#",
        ".........................................................#....#..........................................................................................#",
        "..............................................V..........#....#.......CC....................................................................V............#",
        ".........................................................#....#.......NN.................................................................................#",
        "................................I........................#....#....................................III...................I...............................#",
        "...........CCC..CCC..................====................#....#...NN.....................................................................................#",
        "..S.....................K...Q.Q...Q.........E.....K.H....#QQ..#...........K...CYYC..A.............E..E....K.....G..........NN.....K.H.....Q.......E..Q...#..Q...A.......F",
        "########...NNN..NNN...###############PPPP######################.........###############PP#OO#PP###############PPPPP##..NN......#########XXXXXX#################################",
        "########..............###############PPPP######################.........###############PP#..#PP###############PPPPP##..........#########......#################################"
    ),
    // Level 13: Gua Es
    listOf(
        "........................................................................................................................................................#",
        "......................................................#.................................................................................................#",
        "......................................................#...Y.........................................................................................#...#",
        ".........................................V.V..........#...#.....................................I...................................................#...#..........V.V",
        "......................................................#...#......E..................................CC..............................................#...#",
        "...............................II.....................#...#.....===.................................NN..............II..............................#...#",
        "..................................X...................#...#..............................A..........................................................#..C#",
        "..S....Q.Q.Q......C.....K..............E..E....K.H....#...#...Q........K....G...G.....A..#......NN.........K.H...QQ...Q..............E..E..E...K....#^^^#...YCCCQ......A......F",
        "###############PP##PP#######...NN...###################...#..###PPP########OOO#PPP###########............################XXXPPPOOO##################################################",
        "###############PP##PP#######........###################...#..###PPP########...#PPP###########............################...PPP...##################################################"
    ),
    // Level 14: Puncak Tipuan
    listOf(
        ".",
        "....................................................#...Q........................................................................................................#",
        "....................................................#...#.........................YC.........................................................................#...#",
        "....................................................#...#.........................==..........................................V..............................#...#",
        "....................................................#...#.....................................................I..........I...................................#...#",
        "...................I..I.............................#...#...........II........==...........................N.................................................#...#",
        "....................................................#...#..............................CCCC.............N....................................................#...#",
        "..S.....G.....K............QE...Q.....Q......K.H....#...#..NN...A..E..E...K...^^^^^^^^........K......N............K.H...QQQ.........A...E..E..E...K.....G....#^^^#Q........YY..Q.......F",
        "#######PPP########..NN..###########PP###PP###########...#....##########################PPPP#######............NN#############XXX#OO###################OOOO############PPP#####################",
        "#######PPP########......###########PP###PP###########...#....##########################PPPP#######..............#############...#..###################....############PPP#####################"
    ),
    // Level 15: Kuil Salju Iblis (HARD + BOS)
    listOf(
        "....................................................................................................................................................................................................................#",
        "..........................................................#...Q...................................I................................................................#................................................#",
        "..........................................................#...#..................................E............................................................#....#......................#.........................#",
        "...........V..............................................#...#................V.................===..........................................................#....#....V.V...............#.........................#",
        "..........................................................#...#.............................E.................................................................#....#......................#.........................#",
        ".............................I...............II...........#...#.............................===...........................I...................................#....#......................#.........................#",
        ".................................NN.......................#...#.........................................................CCCCCC..............A.................#....#......................#.........................#",
        "..S....Q.E........Q...K............Q.....A..E..E...K.H....#...#........G..Q.............K...^^^^^^^^^...YCY...K.H......N..N..N......E.E.E.Q.#......Q.Q...K....#^^^^#........A..E....K.H...#....................B..F.#",
        "#############PPP##########...NN.......#####################...#...PP##OOO####XXXXOOPP###############################.............##############PPP##################OOO##########################################################",
        "#############PPP##########............#####################...#...PP##...####......PP###############################.............##############PPP##################...##########################################################"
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
    var bossSpawn: Pair<Int, Int>? = null
    val hiddenSpikes = ArrayList<Pair<Int, Int>>()
    val fakeGateSpots = ArrayList<Pair<Int, Int>>()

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
                'B' -> {
                    bossSpawn = r to c
                    grid[r][c] = '.'
                }
                'A' -> launcherSpots.add(r to c)
                'O' -> trapdoorSpots.add(r to c)
                'Q' -> hiddenSpikes.add(r to c)
                'G' -> {
                    fakeGateSpots.add(r to c)
                    grid[r][c] = '.'
                }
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

// Gelombang kejut dari bos (harus dilompatin)
class Wave(var x: Float, val y: Float, val vx: Float) {
    var life = 2.5f
}

// Pisau berputar yang dilempar bos
class Blade(var x: Float, var y: Float, val vx: Float, val vy: Float) {
    var life = 3f
    var spin = 0f
}

// Gerbang palsu yang kabur pas didekatin
class FakeGate(val r: Int, val c: Int) {
    var state = 0          // 0 diam, 1 kabur, 2 hilang
    var t = 0f
    val ox get() = t * t * 5f
    val oy get() = -t * t * 9f
}

// tier 1 = Shogun Oni, 2 = Raja Oni, 3 = Yuki Oni
class Boss(var x: Float, var footY: Float, val maxHp: Int, val tier: Int) {
    val strong get() = tier >= 2
    val homeX = x
    val groundY = footY
    var hp = maxHp
    var alive = true
    var active = false
    // 0 diam, 1 jalan, 2 ancang loncat, 3 di udara, 4 ancang lempar,
    // 5 ancang nyeruduk, 6 nyeruduk, 7 jeda, 8 pusing
    var state = 0
    var t = 0f
    var vx = 0f
    var vy = 0f
    var facing = -1f
    var hitFlash = 0f
    var inv = 0f
    var walk = 0f
    var nextMove = 0
    var arenaL = 0f
    var arenaR = 0f
    val halfW = 0.8f
    val height = 2.2f
    val raging get() = hp * 2 <= maxHp
    val name get() = when (tier) {
        1 -> "SHOGUN ONI"
        2 -> "RAJA ONI"
        else -> "YUKI ONI"
    }

    fun reset() {
        x = homeX
        footY = groundY
        hp = maxHp
        active = false
        state = 0
        t = 0f
        vx = 0f
        vy = 0f
        inv = 0f
        hitFlash = 0f
        nextMove = 0
    }
}

// =====================================================================
//  LOGIKA GAME
// =====================================================================

class Game(
    val levelIndex: Int,
    val bonusHearts: Int = 0,       // dari toko: nyawa ekstra
    val fastThrow: Boolean = false, // dari toko: shuriken kilat
    val longShield: Boolean = false // dari toko: kebal lebih lama
) {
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
    var wallSide = 0            // -1 nempel tembok kiri, 1 kanan, 0 nggak nempel
    private var wallLock = 0f
    var flipT = 0f
    var runPhase = 0f
    var throwT = 0f
    private var throwCool = 0f
    private var knockT = 0f

    val maxHearts = 3 + bonusHearts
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
    var camY = 0f           // 0 = normal, minus = kamera naik ke atas layar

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
    val waves = ArrayList<Wave>()
    val blades = ArrayList<Blade>()

    val hard = isHardLevel(levelIndex)
    val boss: Boss? = level.bossSpawn?.let { (r, c) ->
        val tier = when {
            levelIndex >= 14 -> 3
            levelIndex >= 9 -> 2
            else -> 1
        }
        val hp = when (tier) {
            1 -> 12
            2 -> 18
            else -> 24
        }
        Boss(c + 0.5f, r + 1f, hp, tier).also { b ->
            var l = c
            while (l > 0 && !solid0(r, l - 1)) l--
            var rr = c
            while (rr < level.width - 1 && !solid0(r, rr + 1)) rr++
            b.arenaL = l.toFloat()
            b.arenaR = rr + 1f
        }
    }
    private fun solid0(r: Int, c: Int) = level.at(r, c) == '#'

    // ---- Jebakan troll ----
    val icy = levelIndex >= 10                       // lantai salju licin
    val revealed = HashSet<Int>()                    // balok/jembatan gaib yang udah ketahuan
    val spikeT = HashMap<Int, Float>()               // duri ngumpet: lama sejak nongol
    val fakeGates = level.fakeGateSpots.map { (r, c) -> FakeGate(r, c) }
    fun spikeUp(r: Int, c: Int) = (spikeT[key(r, c)] ?: -1f) >= 0.12f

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
            'X', 'O', 'P' -> !isBroken(r, c)
            'I' -> key(r, c) in revealed
            'N' -> true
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
        if (wallLock > 0f) wallLock -= dt

        // ---- Cek nempel tembok (buat wall jump) ----
        wallSide = 0
        if (!onGround && knockT <= 0f) {
            if (touchingWall(-1)) wallSide = -1
            else if (touchingWall(1)) wallSide = 1
        }
        val pushingWall = (wallSide == -1 && input.left) || (wallSide == 1 && input.right)

        // ---- Gerak kiri kanan ----
        val target = when {
            knockT > 0f || wallLock > 0f -> vx
            input.right && !input.left -> SPEED
            input.left && !input.right -> -SPEED
            else -> 0f
        }
        val accel = if (onGround) (if (icy) 17f else 55f) else 40f
        vx = approach(vx, target, accel * dt)
        if (knockT <= 0f && wallLock <= 0f) {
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
            } else if (wallSide != 0) {
                // Wall jump: mantul dari tembok
                vy = -JUMP * 0.95f
                vx = -wallSide * 5.5f
                facing = -wallSide.toFloat()
                wallLock = 0.12f
                airJumps = 1
                jumpBuf = 0f
                flipT = 0f
                events.add("walljump")
                puff(if (wallSide < 0) px else px + w, py + h * 0.5f, 5)
                wallSide = 0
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
                throwCool = if (fastThrow) 0.18f else 0.32f
                events.add("throw")
            }
        }

        vy = min(vy + G * dt, 20f)
        if (flipT > 0f) flipT -= dt
        // Merosot pelan kalau nempel tembok sambil nahan arah ke tembok
        if (wallSide != 0 && pushingWall && vy > 3f) {
            vy = 3f
            facing = wallSide.toFloat()
            if (Random.nextFloat() < dt * 12f) {
                particles.add(Particle(if (wallSide < 0) px else px + w, py + h, 0f, -1f, 0.3f, 0.08f))
            }
        }
        if (!pushingWall) wallSide = 0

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
        updateTrolls(dt)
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
        updateBoss(dt, prevBottom)
        updateWaves(dt)
        updateBlades(dt)

        val bossDone = boss == null || !boss.alive
        if (!dead && bossDone && centerX >= level.finishCol + 0.3f) {
            finished = true
            events.add("win")
        }

        updateCamera(dt, viewW)
    }

    // ================== KAMERA ==================

    fun snapCamera(viewW: Float) {
        camX = camTarget(viewW)
        camY = camYTarget()
    }

    // Kamera naik kalau ninja udah deket/lewat atas layar
    private fun camYTarget(): Float = if (dead) camY else min(0f, py - 2.2f)

    private fun camTarget(viewW: Float): Float {
        val maxCam = max(0f, level.width - viewW)
        return (centerX - viewW * 0.38f).coerceIn(0f, maxCam)
    }

    private fun updateCamera(dt: Float, viewW: Float) {
        camX += (camTarget(viewW) - camX) * min(1f, dt * 7f)
        val ty = camYTarget()
        // Naik cepet biar ninja nggak keluar layar, turunnya lebih halus
        val k = if (ty < camY) 10f else 5f
        camY += (ty - camY) * min(1f, dt * k)
    }

    // ================== TABRAKAN ==================

    private fun touchingWall(side: Int): Boolean {
        val c = if (side < 0) floor(px - 0.06f).toInt() else floor(px + w + 0.06f).toInt()
        if (c < 0 || c >= level.width) return false
        val top = floor(py + 0.15f).toInt()
        val bottom = floor(py + h - 0.15f).toInt()
        for (r in top..bottom) if (solid(r, c)) return true
        return false
    }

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
            // Balok gaib: muncul kalau kesundul kepala dari bawah
            if (prevBottom - h >= r + 1f - 0.05f) {
                for (c in left..right) {
                    if (level.at(r, c) == 'I' && revealed.add(key(r, c))) {
                        events.add("bonk")
                        puff(c + 0.5f, r + 1f, 5)
                    }
                }
            }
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
                'Y' -> if (takenCoins.add(key(r, c))) {
                    // Koin bom!
                    events.add("boom")
                    puff(c + 0.5f, r + 0.5f, 16)
                    hurt(c + 0.5f)
                    if (dead) return
                }
                'Q' -> if (spikeUp(r, c)) {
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
                val under = level.at(r, c)
                if (under == 'N') revealed.add(key(r, c))
                if (under == 'P' && !isBroken(r, c)) {
                    // Lantai palsu: langsung ambruk semua
                    breakFake(r, c)
                    events.add("trap")
                    events.add("troll")
                    continue
                }
                if (under == 'X' && !isBroken(r, c)) {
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

    private fun breakFake(r0: Int, c0: Int) {
        val stack = ArrayList<Pair<Int, Int>>()
        stack.add(r0 to c0)
        while (stack.isNotEmpty()) {
            val (r, c) = stack.removeAt(stack.size - 1)
            if (level.at(r, c) != 'P' || c < 0 || c >= level.width || isBroken(r, c)) continue
            brokenUntil[key(r, c)] = time + 99999f
            puff(c + 0.5f, r + 0.3f, 3)
            stack.add(r + 1 to c)
            stack.add(r - 1 to c)
            stack.add(r to c + 1)
            stack.add(r to c - 1)
        }
    }

    private fun updateTrolls(dt: Float) {
        // Duri ngumpet
        for ((r, c) in level.hiddenSpikes) {
            val k = key(r, c)
            val t = spikeT[k]
            if (t == null) {
                val near = abs(centerX - (c + 0.5f)) < 1.3f && py + h > r - 1.5f && py < r + 1f
                if (near) {
                    spikeT[k] = 0f
                    events.add("spike")
                }
            } else {
                spikeT[k] = t + dt
            }
        }
        // Gerbang palsu kabur
        for (fg in fakeGates) {
            when (fg.state) {
                0 -> if (centerX > fg.c - 2.5f && abs((py + h) - (fg.r + 1f)) < 3f) {
                    fg.state = 1
                    fg.t = 0f
                    events.add("troll")
                }
                1 -> {
                    fg.t += dt
                    if (fg.t > 2.5f) fg.state = 2
                }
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
                    arrows.add(Arrow(l.c + 0.5f + l.aim * 0.6f, ly, l.aim * (if (hard) 13f else 11f)))
                    l.cool = (if (hard) 1.15f else 1.7f) + Random.nextFloat() * 0.6f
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
                        e.t = if (hard) 0.26f else 0.35f
                    } else {
                        val sp = if (e.state == 1) (if (hard) 3.9f else 3.2f) else 1.5f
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
            val b = boss
            if (!hitSomething && b != null && b.alive && b.active &&
                abs(s.x - b.x) < b.halfW && s.y > b.footY - b.height && s.y < b.footY
            ) {
                damageBoss(b, if (b.state == 8) 2 else 1)
                hitSomething = true
            }
            if (hitSomething) it.remove()
        }
    }

    // ================== BOS ==================

    private fun updateBoss(dt: Float, prevBottom: Float) {
        val b = boss ?: return
        if (!b.alive) return
        if (b.hitFlash > 0f) b.hitFlash -= dt
        if (b.inv > 0f) b.inv -= dt
        if (!b.active) {
            if (centerX > b.arenaL + 0.8f && py + h > b.footY - 3f) {
                b.active = true
                b.state = 7
                b.t = 1.0f
                events.add("boss")
            }
            return
        }
        val rage = b.raging
        val spd = (if (rage) 1.3f else 1f) * (if (b.tier >= 3) 1.15f else 1f)
        val dx = centerX - b.x
        when (b.state) {
            1 -> {
                b.facing = if (dx < 0f) -1f else 1f
                if (abs(dx) > 1.2f) {
                    b.x += b.facing * 2.4f * spd * dt
                    b.walk += 2.4f * spd * dt * 1.6f
                }
                b.t -= dt
                if (b.t <= 0f) {
                    when (b.nextMove % 3) {
                        0 -> { b.state = 2; b.t = if (rage) 0.3f else 0.45f }
                        1 -> { b.state = 4; b.t = if (rage) 0.35f else 0.5f }
                        else -> { b.state = 5; b.t = if (rage) 0.5f else 0.75f }
                    }
                    b.nextMove++
                }
            }
            2 -> {
                b.t -= dt
                if (b.t <= 0f) {
                    b.state = 3
                    b.vy = -16f
                    // Lompat ke arah ninja (waktu terbang ~1 detik)
                    b.vx = (dx).coerceIn(-9f, 9f)
                    b.facing = if (dx < 0f) -1f else 1f
                    events.add("jump")
                }
            }
            3 -> {
                b.vy += G * dt
                b.x += b.vx * dt
                b.footY += b.vy * dt
                if (b.footY >= b.groundY) {
                    b.footY = b.groundY
                    b.vy = 0f
                    b.vx = 0f
                    val ws = if (rage) 11f else 9f
                    waves.add(Wave(b.x - b.halfW, b.groundY, -ws))
                    waves.add(Wave(b.x + b.halfW, b.groundY, ws))
                    events.add("boom")
                    puff(b.x, b.groundY, 18)
                    b.state = 7
                    b.t = if (rage) 0.45f else 0.7f
                }
            }
            4 -> {
                b.facing = if (dx < 0f) -1f else 1f
                b.t -= dt
                if (b.t <= 0f) {
                    val n = when {
                        b.tier >= 3 && rage -> 7
                        rage || b.strong -> 5
                        else -> 3
                    }
                    val sy = b.footY - b.height * 0.7f
                    val ty = py + h * 0.5f
                    val base = kotlin.math.atan2(ty - sy, dx)
                    for (i in 0 until n) {
                        val a = base + (i - (n - 1) / 2f) * 0.22f
                        val sp = if (rage) 10.5f else 9f
                        blades.add(Blade(b.x + b.facing * 0.6f, sy, kotlin.math.cos(a) * sp, kotlin.math.sin(a) * sp))
                    }
                    events.add("blade")
                    b.state = 7
                    b.t = if (rage) 0.5f else 0.8f
                }
            }
            5 -> {
                b.facing = if (dx < 0f) -1f else 1f
                b.t -= dt
                if (b.t <= 0f) {
                    b.state = 6
                    b.vx = b.facing * (if (rage) 14f else 12f)
                    events.add("rumble")
                }
            }
            6 -> {
                b.x += b.vx * dt
                if (Random.nextFloat() < dt * 20f) puff(b.x - b.facing * 0.6f, b.footY, 1)
                val hitWall = b.x - b.halfW <= b.arenaL || b.x + b.halfW >= b.arenaR
                if (hitWall) {
                    b.x = b.x.coerceIn(b.arenaL + b.halfW, b.arenaR - b.halfW)
                    b.vx = 0f
                    b.state = 8
                    b.t = if (b.strong) 1.0f else 1.3f
                    events.add("boom")
                    puff(b.x + b.facing * b.halfW, b.footY - 1f, 12)
                }
            }
            7 -> {
                b.t -= dt
                if (b.t <= 0f) {
                    b.state = 1
                    b.t = if (rage) 0.6f else 1.1f
                }
            }
            8 -> {
                b.t -= dt
                if (b.t <= 0f) {
                    b.state = 1
                    b.t = 0.5f
                }
            }
        }
        b.x = b.x.coerceIn(b.arenaL + b.halfW, b.arenaR - b.halfW)
        if (dead) return

        // Tabrakan sama ninja
        val top = b.footY - b.height
        val overlapX = px + w > b.x - b.halfW && px < b.x + b.halfW
        if (overlapX && py + h > top && py < b.footY) {
            if (vy > 0f && prevBottom <= top + 0.45f) {
                // Nginjek kepala bos
                vy = -13f
                airJumps = 1
                if (b.inv <= 0f) {
                    damageBoss(b, 2)
                    b.inv = 0.6f
                }
                events.add("stomp")
            } else {
                hurt(b.x)
            }
        }
    }

    private fun damageBoss(b: Boss, dmg: Int) {
        b.hp -= dmg
        b.hitFlash = 0.15f
        if (b.hp <= 0) {
            b.hp = 0
            b.alive = false
            coins += 10
            waves.clear()
            blades.clear()
            events.add("bossdown")
            puff(b.x, b.footY - 1f, 30)
            puff(b.x, b.footY - 0.3f, 20)
        } else {
            events.add("hit")
        }
    }

    private fun updateWaves(dt: Float) {
        val it = waves.iterator()
        while (it.hasNext()) {
            val wv = it.next()
            wv.x += wv.vx * dt
            wv.life -= dt
            val b = boss
            val out = b != null && (wv.x < b.arenaL || wv.x > b.arenaR)
            if (wv.life <= 0f || out) {
                it.remove()
                continue
            }
            if (!dead && wv.x > px && wv.x < px + w && py + h > wv.y - 0.6f && py < wv.y) {
                hurt(wv.x - wv.vx)
            }
        }
    }

    private fun updateBlades(dt: Float) {
        val it = blades.iterator()
        while (it.hasNext()) {
            val bl = it.next()
            bl.x += bl.vx * dt
            bl.y += bl.vy * dt
            bl.spin += dt * 20f
            bl.life -= dt
            if (bl.life <= 0f || solid(floor(bl.y).toInt(), floor(bl.x).toInt())) {
                it.remove()
                continue
            }
            if (!dead && bl.x > px - 0.2f && bl.x < px + w + 0.2f && bl.y > py - 0.2f && bl.y < py + h + 0.2f) {
                hurt(bl.x - bl.vx)
                it.remove()
            }
        }
    }

    // ================== KENA DAMAGE / MATI ==================

    private fun hurt(fromX: Float) {
        if (invT > 0f || dead || finished || gameOver) return
        hearts--
        hits++
        invT = if (longShield) 2.1f else 1.3f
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
        waves.clear()
        blades.clear()
        boss?.let { if (it.alive) it.reset() }
        wallSide = 0
        wallLock = 0f
        brokenUntil.clear()
        crumbleT.clear()
        spikeT.clear()
        for (fg in fakeGates) {
            fg.state = 0
            fg.t = 0f
        }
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
