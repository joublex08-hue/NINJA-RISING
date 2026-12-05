package com.ninjabayangan.game

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.max
import kotlin.math.min

// true kalau aplikasi lagi dibuka, false kalau ditinggal ke home / app lain
val appInForeground = mutableStateOf(true)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Layar penuh (sembunyiin status bar & tombol navigasi)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val ctl = WindowInsetsControllerCompat(window, window.decorView)
        ctl.hide(WindowInsetsCompat.Type.systemBars())
        ctl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        setContent { NinjaApp() }
    }

    override fun onResume() {
        super.onResume()
        appInForeground.value = true
    }

    override fun onPause() {
        super.onPause()
        appInForeground.value = false
    }
}

enum class Screen { INTRO, MENU, SETTINGS, SHOP, PLAYING, PAUSED, WIN, GAMEOVER }

// =====================================================================
//  ISI TOKO
// =====================================================================

class Skin(val id: String, val name: String, val price: Int, val color: Color)

val SKINS = listOf(
    Skin("merah", "Syal Merah", 0, Color(0xFFE11D48)),
    Skin("biru", "Syal Biru", 40, Color(0xFF3B82F6)),
    Skin("hijau", "Syal Hijau", 40, Color(0xFF22C55E)),
    Skin("ungu", "Syal Ungu", 70, Color(0xFFA855F7)),
    Skin("salju", "Syal Salju", 100, Color(0xFFE5E7EB)),
    Skin("emas", "Syal Emas", 200, Color(0xFFFFC107))
)

// id, nama, keterangan, harga per tingkat
class Upgrade(val id: String, val name: String, val desc: String, val prices: List<Int>)

val UPGRADES = listOf(
    Upgrade("nyawa", "❤️ Nyawa Ekstra", "Tambah 1 hati maksimal", listOf(80, 200)),
    Upgrade("kilat", "⚡ Shuriken Kilat", "Lempar shuriken lebih cepet", listOf(120)),
    Upgrade("perisai", "🛡️ Perisai Bayangan", "Kebal lebih lama abis kena", listOf(100))
)

val TITLE_SHADOW = Shadow(Color(0xAA000000), Offset(3f, 4f), 6f)

@Composable
fun NinjaApp() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val prefs = remember { context.getSharedPreferences("ninja", Context.MODE_PRIVATE) }
    val sound = remember {
        try {
            SoundEngine()
        } catch (e: Exception) {
            null
        }
    }
    DisposableEffect(Unit) { onDispose { sound?.release() } }

    // ---- Data yang disimpan ----
    var unlocked by remember {
        // Level yang udah pernah ditamatin otomatis ngebuka level berikutnya
        // (biar yang udah tamat level 10 langsung kebuka level 11)
        var u = prefs.getInt("unlocked", 1)
        for (i in LEVELS.indices) if (prefs.getInt("stars_$i", 0) > 0) u = max(u, i + 2)
        mutableIntStateOf(min(u, LEVELS.size))
    }
    var btnScale by remember { mutableFloatStateOf(prefs.getFloat("btnScale", 1f)) }
    var btnAlpha by remember { mutableFloatStateOf(prefs.getFloat("btnAlpha", 0.45f)) }
    var jumpLeft by remember { mutableStateOf(prefs.getBoolean("jumpLeft", false)) }
    var muted by remember { mutableStateOf(prefs.getBoolean("muted", false)) }

    // ---- Dompet & toko ----
    var wallet by remember {
        if (!prefs.contains("wallet")) {
            // Hadiah buat yang udah main sebelum ada toko: 15 koin per bintang
            var bonus = 0
            for (i in LEVELS.indices) bonus += prefs.getInt("stars_$i", 0) * 15
            prefs.edit().putInt("wallet", bonus).apply()
        }
        mutableIntStateOf(prefs.getInt("wallet", 0))
    }
    var skin by remember { mutableStateOf(prefs.getString("skin", "merah") ?: "merah") }
    var shopTick by remember { mutableIntStateOf(0) }   // biar layar toko ke-refresh
    var lastEarned by remember { mutableIntStateOf(0) }
    SCARF = (SKINS.firstOrNull { it.id == skin } ?: SKINS[0]).color

    // ---- Status game ----
    var screen by remember { mutableStateOf(Screen.INTRO) }   // mulai dari intro JOUBLEX 00
    var introT by remember { mutableFloatStateOf(0f) }
    var settingsFrom by remember { mutableStateOf(Screen.MENU) }
    var game by remember { mutableStateOf(Game(0)) }
    val input = remember { Input() }
    var tick by remember { mutableLongStateOf(0L) }
    var viewW by remember { mutableFloatStateOf(20f) }
    var lastStars by remember { mutableIntStateOf(0) }
    val foreground by appInForeground

    fun sfx(name: String) {
        if (!muted) sound?.play(name)
    }

    fun start(i: Int) {
        game = Game(
            i,
            bonusHearts = prefs.getInt("up_nyawa", 0),
            fastThrow = prefs.getInt("up_kilat", 0) > 0,
            longShield = prefs.getInt("up_perisai", 0) > 0
        )
        game.snapCamera(viewW)
        input.clear()
        screen = Screen.PLAYING
    }

    fun toMenu() {
        game = Game(0)
        input.clear()
        screen = Screen.MENU
    }

    fun openSettings() {
        settingsFrom = screen
        screen = Screen.SETTINGS
    }

    // Tombol back HP
    BackHandler(enabled = screen != Screen.MENU) {
        when (screen) {
            Screen.PLAYING -> screen = Screen.PAUSED
            Screen.SETTINGS -> screen = settingsFrom
            else -> toMenu()
        }
    }

    // Otomatis pause kalau aplikasi ditinggal
    LaunchedEffect(foreground) {
        if (!foreground && screen == Screen.PLAYING) {
            input.clear()
            screen = Screen.PAUSED
        }
    }

    // Musik
    LaunchedEffect(screen, muted, foreground) {
        sound?.setMusic(foreground && !muted && screen != Screen.PAUSED && screen != Screen.INTRO)
    }

    // Animasi intro JOUBLEX 00
    LaunchedEffect(screen) {
        if (screen != Screen.INTRO) return@LaunchedEffect
        val start = withFrameNanos { it }
        var step = 0
        while (true) {
            val now = withFrameNanos { it }
            introT = (now - start) / 1_000_000_000f
            if (step == 0 && introT > 0.05f) { sfx("throw"); step = 1 }
            if (step == 1 && introT > 0.75f) { sfx("slash"); step = 2 }
            if (step == 2 && introT > 1.0f) { sfx("bossdown"); step = 3 }
            if (introT > 3.6f) {
                screen = Screen.MENU
                break
            }
        }
    }

    // Game loop
    LaunchedEffect(screen) {
        if (screen != Screen.PLAYING && screen != Screen.MENU) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.04f)
            last = now
            val g = game
            if (screen == Screen.MENU) {
                g.time += dt          // ninja napas santai di menu
                tick++
                continue
            }
            g.update(dt, input, viewW)
            for (e in g.events) {
                sfx(e)
                if (e == "die" || e == "hurt" || e == "boom" || e == "bossdown" || e == "bonk" || e == "spring") haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            g.events.clear()
            tick++
            if (g.gameOver && g.deadT > 0.8f) {
                input.clear()
                screen = Screen.GAMEOVER
                break
            }
            if (g.finished) {
                lastStars = g.stars()
                val key = "stars_${g.levelIndex}"
                val ed = prefs.edit()
                if (lastStars > prefs.getInt(key, 0)) ed.putInt(key, lastStars)
                unlocked = min(LEVELS.size, max(unlocked, g.levelIndex + 2))
                lastEarned = g.coins
                wallet += g.coins
                ed.putInt("wallet", wallet)
                ed.putInt("unlocked", unlocked).apply()
                input.clear()
                screen = Screen.WIN
                break
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { s ->
                if (s.height > 0) viewW = s.width / (s.height / 10f)
            }
    ) {
        // ===== Dunia game =====
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val frame = tick
            drawWorld(game)
            if (screen == Screen.PLAYING) {
                drawControls(controlsLayout(size.width, size.height, btnScale, jumpLeft), btnAlpha, input)
            }
        }

        // ===== Sentuhan tombol (bisa pencet beberapa sekaligus) =====
        if (screen == Screen.PLAYING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(btnScale, jumpLeft) {
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val c = controlsLayout(size.width.toFloat(), size.height.toFloat(), btnScale, jumpLeft)
                                val l = c.left.inflate(c.left.width * 0.15f)
                                val r = c.right.inflate(c.right.width * 0.15f)
                                val j = c.jump.inflate(c.jump.width * 0.15f)
                                val a = c.attack.inflate(c.attack.width * 0.12f)
                                var left = false
                                var right = false
                                var jump = false
                                var attack = false
                                for (ch in ev.changes) {
                                    if (ch.pressed) {
                                        val p = ch.position
                                        if (l.contains(p)) left = true
                                        if (r.contains(p)) right = true
                                        if (j.contains(p)) jump = true
                                        if (a.contains(p)) attack = true
                                    }
                                    ch.consume()
                                }
                                input.left = left
                                input.right = right
                                if (jump && !input.jumpHeld) input.jumpPressed = true
                                input.jumpHeld = jump
                                if (attack && !input.attackHeld) input.attackPressed = true
                                input.attackHeld = attack
                            }
                        }
                    }
            )
        }

        // ===== Info di atas (HUD) =====
        if (screen == Screen.PLAYING || screen == Screen.PAUSED) {
            @Suppress("UNUSED_VARIABLE")
            val frame = tick
            val g = game
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Chip("Level ${g.levelIndex + 1}: ${LEVEL_NAMES[g.levelIndex]}")
                Spacer(Modifier.width(8.dp))
                if (g.hard) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xDDB91C1C))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("👹 HARD", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Chip("❤️".repeat(max(0, g.hearts)) + "🖤".repeat(max(0, g.maxHearts - g.hearts)))
                Spacer(Modifier.width(8.dp))
                Chip("🪙 ${g.coins}/${g.level.totalCoins}")
                Spacer(Modifier.width(8.dp))
                Chip("💀 ${g.deaths}")
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x88000000))
                        .clickable {
                            if (screen == Screen.PLAYING) {
                                input.clear()
                                screen = Screen.PAUSED
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text("⏸", fontSize = 22.sp, color = Color.White)
                }
            }
        }

        // ===== Tulisan troll di tengah layar =====
        if (screen == Screen.PLAYING || screen == Screen.PAUSED) {
            @Suppress("UNUSED_VARIABLE")
            val frame2 = tick
            if (game.bannerT > 0f) {
                Text(
                    game.banner,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 80.dp),
                    style = TextStyle(
                        color = if (game.banner.startsWith("🎉")) Color(0xFFFFD54F) else Color(0xFFFF6B6B),
                        fontWeight = FontWeight.Black,
                        fontSize = 34.sp,
                        shadow = TITLE_SHADOW
                    )
                )
            }
            if (game.confuseT > 0f) {
                Text(
                    "🌀 KEBALIK ${game.confuseT.toInt() + 1}",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 100.dp),
                    style = TextStyle(
                        color = Color(0xFFE879F9),
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        shadow = TITLE_SHADOW
                    )
                )
            }
        }

        // ===== Darah bos =====
        if (screen == Screen.PLAYING || screen == Screen.PAUSED) {
            @Suppress("UNUSED_VARIABLE")
            val frame = tick
            val b = game.boss
            if (b != null && b.active && b.alive) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 58.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "👹 ${b.name}" + if (b.raging) "  — NGAMUK!" else "",
                        style = TextStyle(
                            color = if (b.raging) Color(0xFFFF6B6B) else Color.White,
                            fontWeight = FontWeight.Black, fontSize = 15.sp, shadow = TITLE_SHADOW
                        )
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(300.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xAA000000))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((b.hp.toFloat() / b.maxHp).coerceIn(0f, 1f))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF7F1D1D), if (b.raging) Color(0xFFFF6B00) else Color(0xFFE11D48))
                                    )
                                )
                        )
                    }
                }
            }
        }

        // ===== Layar-layar =====
        when (screen) {
            Screen.INTRO -> IntroScreen(introT) { screen = Screen.MENU }

            Screen.MENU -> MenuScreen(
                unlocked = unlocked,
                starsOf = { prefs.getInt("stars_$it", 0) },
                muted = muted,
                wallet = wallet,
                onPlay = { start(it) },
                onShop = { screen = Screen.SHOP },
                onSettings = { openSettings() },
                onToggleSound = {
                    muted = !muted
                    prefs.edit().putBoolean("muted", muted).apply()
                }
            )

            Screen.SHOP -> {
                @Suppress("UNUSED_VARIABLE")
                val refresh = shopTick
                ShopScreen(
                    wallet = wallet,
                    skin = skin,
                    owns = { it.price == 0 || prefs.getBoolean("skin_${it.id}", false) },
                    levelOf = { prefs.getInt("up_${it.id}", 0) },
                    onSkin = { s ->
                        val owned = s.price == 0 || prefs.getBoolean("skin_${s.id}", false)
                        if (owned) {
                            skin = s.id
                            prefs.edit().putString("skin", s.id).apply()
                            sfx("check")
                        } else if (wallet >= s.price) {
                            wallet -= s.price
                            skin = s.id
                            prefs.edit().putInt("wallet", wallet).putBoolean("skin_${s.id}", true)
                                .putString("skin", s.id).apply()
                            sfx("coin")
                        } else {
                            sfx("hurt")
                        }
                        shopTick++
                    },
                    onUpgrade = { u ->
                        val lv = prefs.getInt("up_${u.id}", 0)
                        if (lv < u.prices.size && wallet >= u.prices[lv]) {
                            wallet -= u.prices[lv]
                            prefs.edit().putInt("wallet", wallet).putInt("up_${u.id}", lv + 1).apply()
                            sfx("heart")
                        } else {
                            sfx("hurt")
                        }
                        shopTick++
                    },
                    onBack = { screen = Screen.MENU }
                )
            }

            Screen.SETTINGS -> SettingsScreen(
                btnScale = btnScale,
                btnAlpha = btnAlpha,
                jumpLeft = jumpLeft,
                muted = muted,
                onScale = {
                    btnScale = it
                    prefs.edit().putFloat("btnScale", it).apply()
                },
                onAlpha = {
                    btnAlpha = it
                    prefs.edit().putFloat("btnAlpha", it).apply()
                },
                onJumpLeft = {
                    jumpLeft = it
                    prefs.edit().putBoolean("jumpLeft", it).apply()
                },
                onMuted = {
                    muted = it
                    prefs.edit().putBoolean("muted", it).apply()
                },
                onReset = {
                    btnScale = 1f
                    btnAlpha = 0.45f
                    jumpLeft = false
                    prefs.edit()
                        .putFloat("btnScale", 1f)
                        .putFloat("btnAlpha", 0.45f)
                        .putBoolean("jumpLeft", false)
                        .apply()
                },
                onBack = { screen = settingsFrom }
            )

            Screen.PAUSED -> Panel {
                Title("⏸ PAUSE")
                BigButton("▶ LANJUT") { screen = Screen.PLAYING }
                BigButton("↻ ULANGI LEVEL", color = Color(0xFF455A64), textColor = Color.White) {
                    start(game.levelIndex)
                }
                BigButton("⚙ PENGATURAN", color = Color(0xFF455A64), textColor = Color.White) {
                    openSettings()
                }
                TextButton(onClick = { toMenu() }) { Text("Ke Menu", color = Color.White) }
            }

            Screen.WIN -> Panel {
                Title("🎉 LEVEL SELESAI!")
                Text("⭐".repeat(lastStars) + "☆".repeat(3 - lastStars), fontSize = 34.sp, color = Color(0xFFFFD54F))
                val t = game.time.toInt()
                Text(
                    "🪙 ${game.coins}/${game.level.totalCoins}    💀 ${game.deaths}    ⏱ ${t / 60}:${(t % 60).toString().padStart(2, '0')}",
                    color = Color.White,
                    fontSize = 16.sp
                )
                Text(
                    "+$lastEarned koin masuk dompet  (total 🪙 $wallet)",
                    color = Color(0xFFFFD54F),
                    fontSize = 14.sp
                )
                if (game.levelIndex + 1 < LEVELS.size) {
                    BigButton("LEVEL ${game.levelIndex + 2} ▶") { start(game.levelIndex + 1) }
                } else {
                    Text(
                        "Kamu udah namatin semua level! 🥷\nLevel baru nyusul di update berikutnya.",
                        color = Color(0xFFFFE0B2),
                        textAlign = TextAlign.Center
                    )
                }
                BigButton("↻ ULANGI", color = Color(0xFF455A64), textColor = Color.White) {
                    start(game.levelIndex)
                }
                TextButton(onClick = { toMenu() }) { Text("Ke Menu", color = Color.White) }
            }

            Screen.GAMEOVER -> Panel {
                Title("💀 GAME OVER")
                Text(
                    "Nyawa ninja habis di ${LEVEL_NAMES[game.levelIndex]}...",
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text("🪙 ${game.coins} koin kekumpul", color = Color(0xFFFFD54F))
                BigButton("↻ COBA LAGI") { start(game.levelIndex) }
                TextButton(onClick = { toMenu() }) { Text("Ke Menu", color = Color.White) }
            }

            Screen.PLAYING -> {}
        }
    }
}

// =====================================================================
//  MENU UTAMA
// =====================================================================

@Composable
fun MenuScreen(
    unlocked: Int,
    starsOf: (Int) -> Int,
    muted: Boolean,
    wallet: Int,
    onPlay: (Int) -> Unit,
    onShop: () -> Unit,
    onSettings: () -> Unit,
    onToggleSound: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())   // 20 level: bisa digeser ke bawah
        ) {
            Text(
                "NINJA",
                style = TextStyle(
                    fontSize = 30.sp, fontWeight = FontWeight.Black,
                    color = Color(0xFF0B0B0F), shadow = Shadow(Color(0x88FFFFFF), Offset(0f, 0f), 12f)
                )
            )
            Text(
                "BAYANGAN",
                style = TextStyle(
                    fontSize = 30.sp, fontWeight = FontWeight.Black,
                    color = Color(0xFFE11D48), shadow = TITLE_SHADOW
                )
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Pilih level:  (👹 = HARD + bos)",
                style = TextStyle(color = Color.White, fontWeight = FontWeight.Bold, shadow = TITLE_SHADOW)
            )
            Spacer(Modifier.height(8.dp))
            for (rowStart in LEVELS.indices step 5) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in rowStart until min(rowStart + 5, LEVELS.size)) {
                        val open = i < unlocked
                        val hard = isHardLevel(i)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            !open -> Color(0x880B0B0F)
                                            hard -> Color(0xFF7F1D1D)
                                            else -> Color(0xFF0B0B0F)
                                        }
                                    )
                                    .clickable(enabled = open) { onPlay(i) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    when {
                                        !open -> "🔒"
                                        hard -> "👹${i + 1}"
                                        else -> "${i + 1}"
                                    },
                                    color = if (open) Color(0xFFFFD54F) else Color.White,
                                    fontSize = if (hard && open) 13.sp else 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val st = if (open) starsOf(i) else 0
                            Text(
                                "⭐".repeat(st) + "☆".repeat(3 - st),
                                fontSize = 9.sp,
                                color = Color(0xFFFFD54F)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        }

        Column(
            modifier = Modifier.width(260.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BigButton("▶ MAIN") { onPlay(min(unlocked, LEVELS.size) - 1) }
            BigButton("🛒 TOKO  (🪙 $wallet)", color = Color(0xFFE11D48), textColor = Color.White) { onShop() }
            BigButton("⚙ PENGATURAN", color = Color(0xFF0B0B0F), textColor = Color.White) { onSettings() }
            BigButton(
                if (muted) "🔇 SUARA MATI" else "🔊 SUARA NYALA",
                color = Color(0xCC0B0B0F), textColor = Color.White
            ) { onToggleSound() }
        }
    }
}

// =====================================================================
//  PENGATURAN (ukuran, transparansi, posisi tombol)
// =====================================================================

@Composable
fun SettingsScreen(
    btnScale: Float,
    btnAlpha: Float,
    jumpLeft: Boolean,
    muted: Boolean,
    onScale: (Float) -> Unit,
    onAlpha: (Float) -> Unit,
    onJumpLeft: (Boolean) -> Unit,
    onMuted: (Boolean) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF0121018))
            .padding(horizontal = 32.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("⚙ PENGATURAN", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)

            Text("Ukuran tombol: ${(btnScale * 100).toInt()}%", color = Color.White)
            Slider(value = btnScale, onValueChange = onScale, valueRange = 0.6f..1.6f)

            Text("Ketebalan tombol: ${(btnAlpha * 100).toInt()}%", color = Color.White)
            Slider(value = btnAlpha, onValueChange = onAlpha, valueRange = 0.15f..0.9f)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tombol lompat di kiri", color = Color.White, modifier = Modifier.weight(1f))
                Switch(checked = jumpLeft, onCheckedChange = onJumpLeft)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Musik & suara", color = Color.White, modifier = Modifier.weight(1f))
                Switch(checked = !muted, onCheckedChange = { onMuted(!it) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onReset) { Text("Reset default", color = Color.White) }
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F))
                ) { Text("Simpan & kembali", color = Color.Black, fontWeight = FontWeight.Bold) }
            }
        }

        Spacer(Modifier.width(24.dp))

        // Contoh tampilan tombol
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Contoh tampilan", color = Color(0xFFBDBDBD), fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF3B1D4A), Color(0xFFEA580C), Color(0xFFFBBF24))
                    )
                )
                drawRect(
                    Color(0xFF0B0B0F),
                    topLeft = Offset(0f, size.height * 0.8f),
                    size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.2f)
                )
                val u = size.height / 10f
                drawNinja(
                    size.width * 0.5f, size.height * 0.8f, u * 1.4f, 1f,
                    Pose(0.1f, 0.06f, -0.1f, 0.06f, 0.2f, -0.12f, 0.02f, 0.15f), 0f
                )
                drawControls(controlsLayout(size.width, size.height, btnScale, jumpLeft), btnAlpha, null)
            }
        }
    }
}

// =====================================================================
//  INTRO: JOUBLEX 00
// =====================================================================

@Composable
fun IntroScreen(t: Float, onSkip: () -> Unit) {
    val fadeOut = ((3.6f - t) / 0.6f).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onSkip() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // 1. Shuriken terbang dari kiri ke tengah
            if (t < 1.0f) {
                val k = (t / 0.75f).coerceIn(0f, 1f)
                val ease = 1f - (1f - k) * (1f - k)
                val a = if (t < 0.75f) 1f else ((1.0f - t) / 0.25f).coerceIn(0f, 1f)
                drawShuriken(
                    -w * 0.1f + (w * 0.6f) * ease, h * 0.42f, h * 0.06f, t * 25f,
                    Color(0xFFE5E7EB).copy(alpha = a)
                )
            }
            // 2. Tebasan pedang merah
            if (t > 0.72f) {
                val k = ((t - 0.72f) / 0.18f).coerceIn(0f, 1f)
                val a = ((2.2f - t) / 0.7f).coerceIn(0f, 1f)
                val p1 = Offset(w * 0.12f, h * 0.78f)
                val p2 = Offset(w * 0.88f, h * 0.18f)
                val end = p1 + (p2 - p1) * k
                drawLine(Color(0xFFE11D48).copy(alpha = a), p1, end, strokeWidth = h * 0.014f)
                drawLine(Color.White.copy(alpha = a * 0.8f), p1, end, strokeWidth = h * 0.004f)
            }
            // Kilatan putih pas tebasan
            if (t in 0.75f..0.95f) {
                drawRect(Color.White.copy(alpha = (0.95f - t) / 0.2f * 0.6f))
            }
            // 3. Garis bawah nama
            if (t > 1.1f) {
                val k = ((t - 1.1f) / 0.4f).coerceIn(0f, 1f)
                val lw = w * 0.36f * k
                drawLine(
                    Color(0xFFE11D48).copy(alpha = fadeOut),
                    Offset(w / 2 - lw / 2, h * 0.585f), Offset(w / 2 + lw / 2, h * 0.585f),
                    strokeWidth = h * 0.008f
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val k = ((t - 0.85f) / 0.35f).coerceIn(0f, 1f)
            val scale = 1.6f - 0.6f * (1f - (1f - k) * (1f - k))
            Text(
                "JOUBLEX 00",
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = k * fadeOut
                },
                style = TextStyle(
                    color = Color.White,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 6.sp,
                    shadow = Shadow(Color(0xFFE11D48), Offset(0f, 0f), 24f)
                )
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "mempersembahkan",
                modifier = Modifier.graphicsLayer {
                    alpha = ((t - 1.5f) / 0.4f).coerceIn(0f, 1f) * fadeOut
                },
                color = Color(0xFFB0B0C0),
                fontSize = 15.sp,
                letterSpacing = 3.sp
            )
            Text(
                "🥷 NINJA BAYANGAN",
                modifier = Modifier.graphicsLayer {
                    alpha = ((t - 1.8f) / 0.4f).coerceIn(0f, 1f) * fadeOut
                },
                color = Color(0xFFFFD54F),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            "ketuk buat skip",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            color = Color(0x66FFFFFF),
            fontSize = 11.sp
        )
    }
}

// =====================================================================
//  LAYAR TOKO
// =====================================================================

@Composable
fun ShopScreen(
    wallet: Int,
    skin: String,
    owns: (Skin) -> Boolean,
    levelOf: (Upgrade) -> Int,
    onSkin: (Skin) -> Unit,
    onUpgrade: (Upgrade) -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF0121018))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🛒 TOKO NINJA", color = Color(0xFFFFD54F), fontSize = 24.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Chip("🪙 $wallet")
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF455A64))
                ) { Text("✕ TUTUP", color = Color.White, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxSize()) {
                // ---- Kiri: syal ----
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🧣 Warna Syal", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    for (rowStart in SKINS.indices step 3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (i in rowStart until min(rowStart + 3, SKINS.size)) {
                                val s = SKINS[i]
                                val owned = owns(s)
                                val using = s.id == skin
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (using) Color(0xFF3F2A00) else Color(0xFF1E1B2A))
                                        .clickable { onSkin(s) }
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Canvas(modifier = Modifier.size(54.dp)) {
                                        SCARF = s.color
                                        drawNinja(
                                            size.width * 0.5f, size.height * 0.95f, size.height / 2.4f, 1f,
                                            Pose(0.1f, 0.06f, -0.1f, 0.06f, 0.2f, -0.12f, 0.02f, 0.4f), 0f
                                        )
                                        SCARF = (SKINS.firstOrNull { it.id == skin } ?: SKINS[0]).color
                                    }
                                    Text(s.name, color = Color.White, fontSize = 12.sp)
                                    Text(
                                        when {
                                            using -> "✔ DIPAKAI"
                                            owned -> "PAKAI"
                                            else -> "🪙 ${s.price}"
                                        },
                                        color = when {
                                            using -> Color(0xFF4ADE80)
                                            owned -> Color.White
                                            wallet >= s.price -> Color(0xFFFFD54F)
                                            else -> Color(0xFF9CA3AF)
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.width(16.dp))
                // ---- Kanan: upgrade ----
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("⬆️ Upgrade", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    for (u in UPGRADES) {
                        val lv = levelOf(u)
                        val maxed = lv >= u.prices.size
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1E1B2A))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    u.name + if (u.prices.size > 1) "  ($lv/${u.prices.size})" else "",
                                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp
                                )
                                Text(u.desc, color = Color(0xFFB0B0C0), fontSize = 12.sp)
                            }
                            if (maxed) {
                                Text("✔ PUNYA", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                            } else {
                                val price = u.prices[lv]
                                Button(
                                    onClick = { onUpgrade(u) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (wallet >= price) Color(0xFFFFD54F) else Color(0xFF4B5563)
                                    )
                                ) {
                                    Text("🪙 $price", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Text(
                        "Koin didapet dari namatin level. Level yang ditamatin ulang juga dapet koin lagi!",
                        color = Color(0xFF9CA3AF),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

// =====================================================================
//  KOMPONEN KECIL
// =====================================================================

@Composable
fun Chip(text: String) {
    Text(
        text,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        modifier = Modifier
            .background(Color(0x88000000), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
fun Title(text: String) {
    Text(text, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F))
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(16.dp)
                .background(Color(0xF0121018), RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun BigButton(
    text: String,
    color: Color = Color(0xFFFFD54F),
    textColor: Color = Color.Black,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Text(text, color = textColor, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    }
}
