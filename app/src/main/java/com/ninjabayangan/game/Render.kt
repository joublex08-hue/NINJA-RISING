package com.ninjabayangan.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

val INK = Color(0xFF0B0B0F)
// Warna syal ninja (bisa diganti dari toko)
var SCARF = Color(0xFFE11D48)
val GOLD = Color(0xFFFFC83D)

// =====================================================================
//  DUNIA (langit, gunung, pagoda, tanah, duri, koin)
// =====================================================================

fun DrawScope.drawWorld(g: Game) {
    val w = size.width
    val h = size.height
    val ts = h / g.level.height            // ukuran 1 kotak peta di layar
    val cam = g.camX * ts

    val th = themeFor(g.levelIndex)

    // Langit (warnanya beda tiap kelompok level)
    drawRect(Brush.verticalGradient(th.sky))
    // Matahari / bulan
    val sunC = Offset(w * 0.68f - cam * 0.03f, h * th.sunY)
    drawCircle(th.sunGlow, radius = h * 0.26f, center = sunC)
    drawCircle(th.sun, radius = h * 0.17f, center = sunC)
    if (th.moon) {
        // Bulan sabit: ditutup lingkaran warna langit
        drawCircle(th.sky[1], radius = h * 0.15f, center = sunC + Offset(h * 0.07f, -h * 0.03f))
        // Bintang kecil
        for (i in 0 until 24) {
            val sx = ((i * 137.5f + 40f) % 1000f) / 1000f * w
            val sy = ((i * 71.3f + 13f) % 1000f) / 1000f * h * 0.45f
            val tw = 0.5f + 0.5f * sin(g.time * 2f + i)
            drawCircle(Color.White.copy(alpha = 0.25f + 0.45f * tw), radius = h * 0.004f, center = Offset(sx, sy))
        }
    }

    // Pemandangan belakang berlapis & bergerak
    drawBackdrop(g, th, cam)

    // Dunia game digeser ke bawah kalau kamera naik ngikutin ninja
    translate(top = -g.camY * ts) {
    // Peta
    val firstCol = floor(g.camX).toInt() - 1
    val lastCol = firstCol + (w / ts).toInt() + 3
    for (r in 0 until g.level.height) for (c in firstCol..lastCol) {
        val t = g.level.at(r, c)
        if (t == '.' || c < 0 || c >= g.level.width) continue
        val x = c * ts - cam
        val y = r * ts
        when (t) {
            '#' -> drawGround(g, r, c, x, y, ts)
            'P' -> if (!g.isBroken(r, c)) drawGround(g, r, c, x, y, ts)   // lantai palsu: mirip tanah asli
            'I' -> if (g.key(r, c) in g.revealed) drawHiddenBlock(x, y, ts)
            'N' -> if (g.key(r, c) in g.revealed) drawIceBridge(x, y, ts)
            'Y' -> if (g.key(r, c) !in g.takenCoins) drawCoin(x, y, ts, g.time, c)   // koin bom nyamar
            'Q' -> {
                val st = g.spikeT[g.key(r, c)]
                if (st != null) drawPopSpike(x, y, ts, (st / 0.12f).coerceIn(0f, 1f))
            }
            '=' -> drawPlank(x, y, ts)
            '^' -> drawSpikes(x, y, ts)
            'C' -> if (g.key(r, c) !in g.takenCoins) drawCoin(x, y, ts, g.time, c)
            'K' -> drawLantern(x, y, ts, g.key(r, c) in g.litCheckpoints, g.time)
            'k' -> if (g.key(r, c) !in g.takenFakes) drawLantern(x, y, ts, false, g.time)   // checkpoint palsu
            'h' -> if (g.key(r, c) !in g.takenFakes) drawHeart(x + ts / 2, y + ts / 2 + sin(g.time * 3f) * ts * 0.06f, ts * 0.3f)
            'L' -> drawGate(x, y, ts)                                                        // finish bohongan
            'u' -> if (!g.isBroken(r, c)) drawGround(g, r, c, x, y, ts)
            'T' -> {
                drawGround(g, r, c, x, y, ts)
                val st = g.springT[g.key(r, c)]
                if (st != null) drawSpring(x, y, ts, (st / 0.5f).coerceIn(0f, 1f))
            }
            'R' -> drawMist(x, y, ts, g.time, c, r)
            'F' -> {
                drawGate(x, y, ts)
                if (g.boss?.alive == true) drawSeal(x, y, ts, g.time)
            }
            'H' -> if (g.key(r, c) !in g.takenHearts) drawHeart(x + ts / 2, y + ts / 2 + sin(g.time * 3f) * ts * 0.06f, ts * 0.3f)
            'A' -> {
                val l = g.launchers.firstOrNull { it.r == r && it.c == c }
                drawLauncher(x, y, ts, l?.warn ?: 0f, l?.aim ?: -1f)
            }
            'X' -> if (!g.isBroken(r, c)) {
                val shake = (g.crumbleT[g.key(r, c)] ?: 0f)
                val dx = if (shake > 0f) sin(g.time * 70f) * ts * 0.04f else 0f
                drawCrumble(g, r, c, x + dx, y, ts, shake)
            }
            'O' -> drawTrapdoor(g, r, c, x, y, ts, g.isBroken(r, c))
        }
    }

    // Gerbang palsu yang kabur
    for (fg in g.fakeGates) {
        if (fg.state == 2) continue
        drawGate(fg.c * ts - cam + fg.ox * ts, fg.r * ts + fg.oy * ts, ts)
    }

    // Balok berduri jatuh
    for (d in g.droppers) {
        if (d.state == 4) continue
        val dx = if (d.state == 1) sin(g.time * 60f) * ts * 0.06f else 0f
        drawDropper(d.c * ts - cam + dx, d.y * ts, ts, d.state, d.r * ts)
    }

    // Musuh
    for (e in g.enemies) if (e.alive) drawEnemy(e, ts, cam, g.time)

    // Panah
    for (a in g.arrows) drawArrow(a.x * ts - cam, a.y * ts, ts, if (a.vx > 0f) 1f else -1f)

    // Shuriken
    for (s in g.shurikens) drawShuriken(s.x * ts - cam, s.y * ts, ts * 0.17f, s.spin)

    // Bos + jurusnya
    g.boss?.let { if (it.alive) drawBoss(it, ts, cam, g.time) }
    for (wv in g.waves) drawWave(wv.x * ts - cam, wv.y * ts, ts, wv.vx, wv.life)
    for (bl in g.blades) {
        drawCircle(Color(0x44FF2D2D), radius = ts * 0.32f, center = Offset(bl.x * ts - cam, bl.y * ts))
        drawShuriken(bl.x * ts - cam, bl.y * ts, ts * 0.25f, bl.spin, Color(0xFF3B0A0A))
    }

    // Ninja
    drawPlayer(g, ts, cam)

    // Asap / debu
    for (p in g.particles) {
        val a = (p.life / 0.9f).coerceIn(0f, 1f)
        drawCircle(
            Color(0xFF1A1A22).copy(alpha = a * 0.8f),
            radius = p.size * ts * (1.6f - a * 0.6f),
            center = Offset(p.x * ts - cam, p.y * ts)
        )
    }
    } // akhir translate kamera

    // Mati lampu: gelap semua kecuali sekitar ninja
    if (g.darkA > 0.01f) {
        val pc = Offset(g.centerX * ts - cam, (g.py + g.h * 0.5f - g.camY) * ts)
        drawRect(
            Brush.radialGradient(
                0f to Color.Transparent,
                0.55f to Color.Black.copy(alpha = 0.55f * g.darkA),
                1f to Color.Black.copy(alpha = 0.97f * g.darkA),
                center = pc,
                radius = ts * 3.2f
            )
        )
    }

    // Salju turun
    if (th.snow) {
        for (i in 0 until 45) {
            val speed = 0.06f + (i % 5) * 0.015f
            val fx = ((i * 97.3f + g.time * 20f * (1 + i % 3) + sin(g.time + i) * 30f - cam * 0.3f) % w + w) % w
            val fy = ((i * 53.7f / 100f + g.time * speed) % 1f) * h
            drawCircle(Color.White.copy(alpha = 0.7f), radius = h * (0.004f + (i % 3) * 0.002f), center = Offset(fx, fy))
        }
    }
}

fun DrawScope.drawRidge(offset: Float, base: Float, amp: Float, color: Color, freq: Float, seed: Float) {
    val path = Path()
    path.moveTo(0f, size.height)
    var x = 0f
    while (x <= size.width + 10f) {
        val wx = x + offset
        val n = sin(wx * freq + seed) * 0.6f + sin(wx * freq * 2.3f + seed * 2f) * 0.3f +
            sin(wx * freq * 5.1f + seed) * 0.1f
        path.lineTo(x, base - amp * (0.5f + 0.5f * n))
        x += 8f
    }
    path.lineTo(size.width, size.height)
    path.close()
    drawPath(path, color)
}

fun DrawScope.drawPagoda(x: Float, base: Float, height: Float, color: Color) {
    val tier = height / 4.2f
    var y = base
    var wd = height * 0.42f
    drawRect(color, Offset(x - wd * 0.18f, base - tier * 0.9f), Size(wd * 0.36f, tier * 0.9f))
    for (i in 0 until 4) {
        val roofY = y - tier * 0.9f
        val roof = Path().apply {
            moveTo(x - wd * 0.55f, roofY + tier * 0.05f)
            quadraticBezierTo(x - wd * 0.3f, roofY + tier * 0.15f, x - wd * 0.25f, roofY - tier * 0.15f)
            lineTo(x + wd * 0.25f, roofY - tier * 0.15f)
            quadraticBezierTo(x + wd * 0.3f, roofY + tier * 0.15f, x + wd * 0.55f, roofY + tier * 0.05f)
            close()
        }
        drawPath(roof, color)
        val bodyW = wd * 0.32f
        drawRect(color, Offset(x - bodyW / 2, roofY - tier * 0.75f), Size(bodyW, tier * 0.62f))
        y = roofY - tier * 0.55f
        wd *= 0.8f
    }
    drawRect(color, Offset(x - height * 0.008f, y - tier * 0.9f), Size(height * 0.016f, tier * 0.9f))
}

fun DrawScope.drawGround(g: Game, r: Int, c: Int, x: Float, y: Float, ts: Float) {
    drawRect(INK, Offset(x - 0.5f, y - 0.5f), Size(ts + 1f, ts + 1f))
    val above = g.level.at(r - 1, c)
    if (above != '#' && above != 'P' && above != 'u' && above != 'T') {
        if (g.levelIndex in 10..14) {
            // Salju numpuk di atas tanah
            val cap = Path().apply {
                moveTo(x - 0.5f, y + ts * 0.12f)
                quadraticBezierTo(x + ts * 0.25f, y - ts * 0.1f, x + ts * 0.5f, y - ts * 0.04f)
                quadraticBezierTo(x + ts * 0.75f, y + ts * 0.02f, x + ts + 0.5f, y - ts * 0.06f)
                lineTo(x + ts + 0.5f, y + ts * 0.14f)
                quadraticBezierTo(x + ts * 0.5f, y + ts * 0.24f, x - 0.5f, y + ts * 0.12f)
                close()
            }
            drawPath(cap, Color(0xFFE8F1FB))
            return
        }
        // Permukaan atas dibikin nggak rata + rumput siluet
        val bump = Path().apply {
            moveTo(x, y + 1f)
            quadraticBezierTo(x + ts * 0.25f, y - ts * 0.06f, x + ts * 0.5f, y)
            quadraticBezierTo(x + ts * 0.75f, y + ts * 0.06f, x + ts, y + 1f)
            close()
        }
        drawPath(bump, INK)
        val seed = (c * 7919) % 5
        for (i in 0 until 3) {
            val gx = x + ts * (0.15f + i * 0.33f + seed * 0.02f)
            val gh = ts * (0.12f + ((c + i) % 3) * 0.06f)
            val blade = Path().apply {
                moveTo(gx - ts * 0.04f, y + 1f)
                quadraticBezierTo(gx - ts * 0.02f, y - gh * 0.6f, gx + ts * 0.03f, y - gh)
                quadraticBezierTo(gx + ts * 0.01f, y - gh * 0.4f, gx + ts * 0.05f, y + 1f)
                close()
            }
            drawPath(blade, INK)
        }
    }
}

fun DrawScope.drawPlank(x: Float, y: Float, ts: Float) {
    drawRoundRect(INK, Offset(x - 1f, y), Size(ts + 2f, ts * 0.26f), CornerRadius(ts * 0.08f))
    drawLine(Color(0x33FFFFFF), Offset(x + ts * 0.1f, y + ts * 0.08f), Offset(x + ts * 0.9f, y + ts * 0.08f), strokeWidth = ts * 0.02f)
    // Tali gantung
    drawLine(INK, Offset(x + ts * 0.15f, y), Offset(x + ts * 0.3f, y - ts * 0.6f), strokeWidth = ts * 0.03f)
    drawLine(INK, Offset(x + ts * 0.85f, y), Offset(x + ts * 0.7f, y - ts * 0.6f), strokeWidth = ts * 0.03f)
}

fun DrawScope.drawSpikes(x: Float, y: Float, ts: Float) {
    val base = y + ts
    for (i in 0 until 3) {
        val sx = x + i * ts / 3f
        val spike = Path().apply {
            moveTo(sx, base + 1f)
            quadraticBezierTo(sx + ts * 0.12f, base - ts * 0.3f, sx + ts / 6f, base - ts * 0.58f)
            quadraticBezierTo(sx + ts * 0.21f, base - ts * 0.3f, sx + ts / 3f, base + 1f)
            close()
        }
        drawPath(spike, INK)
    }
}

fun DrawScope.drawCoin(x: Float, y: Float, ts: Float, time: Float, c: Int) {
    val bob = sin(time * 3f + c) * ts * 0.07f
    val spin = abs(cos(time * 2.5f + c * 0.7f)).coerceAtLeast(0.15f)
    val cx = x + ts / 2
    val cy = y + ts / 2 + bob
    val r = ts * 0.2f
    drawOval(Color(0xFF7C4A03), Offset(cx - r * spin, cy - r), Size(2 * r * spin, 2 * r))
    drawOval(GOLD, Offset(cx - r * 0.82f * spin, cy - r * 0.82f), Size(2 * r * 0.82f * spin, 2 * r * 0.82f))
    drawOval(Color(0xFFFFF1B8), Offset(cx - r * 0.3f * spin, cy - r * 0.5f), Size(r * 0.35f * spin, r * 0.5f))
}

fun DrawScope.drawLantern(x: Float, y: Float, ts: Float, lit: Boolean, time: Float) {
    val cx = x + ts / 2
    val base = y + ts
    drawLine(INK, Offset(cx, base), Offset(cx, base - ts * 1.5f), strokeWidth = ts * 0.08f, cap = StrokeCap.Round)
    drawLine(INK, Offset(cx, base - ts * 1.5f), Offset(cx + ts * 0.35f, base - ts * 1.5f), strokeWidth = ts * 0.06f)
    val ly = base - ts * 1.22f
    if (lit) {
        val flick = 1f + sin(time * 9f) * 0.06f
        drawCircle(Color(0x55FFB74D), radius = ts * 0.55f * flick, center = Offset(cx + ts * 0.35f, ly))
    }
    drawOval(
        if (lit) Color(0xFFFF8F00) else Color(0xFF3A3A44),
        Offset(cx + ts * 0.18f, ly - ts * 0.2f), Size(ts * 0.34f, ts * 0.4f)
    )
    drawRect(INK, Offset(cx + ts * 0.2f, ly - ts * 0.24f), Size(ts * 0.3f, ts * 0.06f))
    drawRect(INK, Offset(cx + ts * 0.2f, ly + ts * 0.17f), Size(ts * 0.3f, ts * 0.06f))
}

fun DrawScope.drawGate(x: Float, y: Float, ts: Float) {
    // Gerbang torii (garis finish)
    val base = y + ts
    val cx = x + ts / 2
    val gw = ts * 2.6f
    val gh = ts * 3.0f
    val red = Color(0xFFB91C1C)
    drawRect(red, Offset(cx - gw * 0.36f, base - gh), Size(ts * 0.22f, gh))
    drawRect(red, Offset(cx + gw * 0.36f - ts * 0.22f, base - gh), Size(ts * 0.22f, gh))
    val top = Path().apply {
        moveTo(cx - gw * 0.58f, base - gh - ts * 0.05f)
        quadraticBezierTo(cx, base - gh + ts * 0.25f, cx + gw * 0.58f, base - gh - ts * 0.05f)
        lineTo(cx + gw * 0.52f, base - gh + ts * 0.25f)
        quadraticBezierTo(cx, base - gh + ts * 0.45f, cx - gw * 0.52f, base - gh + ts * 0.25f)
        close()
    }
    drawPath(top, INK)
    drawRect(red, Offset(cx - gw * 0.45f, base - gh + ts * 0.6f), Size(gw * 0.9f, ts * 0.18f))
    drawRect(INK, Offset(cx - ts * 0.08f, base - gh + ts * 0.3f), Size(ts * 0.16f, ts * 0.32f))
}

// =====================================================================
//  NINJA (badan melengkung, tangan & kaki bisa ditekuk)
// =====================================================================

class Pose(
    val leg1: Float, val bend1: Float,
    val leg2: Float, val bend2: Float,
    val arm1: Float, val arm2: Float,
    val lean: Float, val wind: Float
)

fun DrawScope.drawPlayer(g: Game, ts: Float, cam: Float) {
    val fx = g.centerX * ts - cam
    val fy = (g.py + g.h) * ts
    var alpha = 1f
    var drop = 0f
    if (g.dead) {
        alpha = (1f - g.deadT / 0.5f).coerceIn(0f, 1f)
        drop = g.deadT * ts * 0.6f
        if (alpha <= 0f) return
    } else if (g.invT > 0f && (g.time * 14f).toInt() % 2 == 0) {
        alpha = 0.25f
    }
    // Bayangan di tanah
    if (g.onGround) {
        drawOval(Color(0x44000000), Offset(fx - ts * 0.35f, fy - ts * 0.05f), Size(ts * 0.7f, ts * 0.1f))
    }

    val onWall = !g.onGround && g.wallSide != 0 && !g.dead
    val basePose = when {
        g.dead -> Pose(0.3f, 0.8f, -0.4f, 0.6f, 2.6f, -2.4f, -0.2f, 0.2f)
        onWall -> Pose(0.9f, 1.5f, 0.35f, 1.1f, 2.9f, 2.5f, -0.12f, 0.5f)
        !g.onGround && g.vy < 0f -> Pose(1.0f, 1.6f, -0.35f, 0.5f, 2.3f, -0.9f, 0.15f, 1f)
        !g.onGround -> Pose(0.45f, 0.7f, -0.55f, 0.35f, 2.5f, -2.3f, 0f, 1f)
        abs(g.vx) > 0.4f -> {
            val s = sin(g.runPhase)
            Pose(
                0.8f * s, 0.25f + 0.7f * max(0f, -s),
                -0.8f * s, 0.25f + 0.7f * max(0f, s),
                -0.9f * s + 0.2f, 0.9f * s + 0.2f,
                0.28f, abs(g.vx) / 6f
            )
        }
        else -> {
            val b = sin(g.time * 2.5f) * 0.03f
            Pose(0.1f, 0.06f, -0.1f, 0.06f, 0.2f + b, -0.12f - b, 0.02f, 0.15f)
        }
    }

    // Pose lempar shuriken: tangan depan lurus ke depan
    val pose = if (g.throwT > 0f && !g.dead) Pose(
        basePose.leg1, basePose.bend1, basePose.leg2, basePose.bend2,
        1.75f, basePose.arm2, basePose.lean, basePose.wind
    ) else basePose

    val unit = ts
    if (g.flipT > 0f) {
        val ang = (1f - g.flipT / 0.45f) * 360f * g.facing
        rotate(ang, Offset(fx, fy - unit * 0.55f + drop)) {
            drawNinja(fx, fy + drop, unit, g.facing, pose, g.time, alpha)
        }
    } else {
        drawNinja(fx, fy + drop, unit, g.facing, pose, g.time, alpha)
    }
}

fun DrawScope.drawNinja(fx: Float, fy: Float, u: Float, f: Float, p: Pose, time: Float, alpha: Float = 1f) {
    val ink = INK.copy(alpha = alpha)
    val red = SCARF.copy(alpha = alpha)

    // Titik lokal: x = ke depan, y = ke bawah (satuan u)
    fun pt(x: Float, y: Float) = Offset(fx + x * f * u, fy + y * u)
    fun dir(a: Float) = Offset(sin(a), cos(a))

    fun limb(start: Offset, a: Float, bend: Float, len: Float, width: Float, color: Color) {
        val knee = start + dir(a) * len
        val end = knee + dir(a - bend) * len
        val path = Path().apply {
            val s = pt(start.x, start.y)
            val k = pt(knee.x, knee.y)
            val e = pt(end.x, end.y)
            moveTo(s.x, s.y)
            lineTo(k.x, k.y)
            lineTo(e.x, e.y)
        }
        drawPath(path, color, style = Stroke(width = width * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    val hip = Offset(0f, -0.44f)
    val neck = Offset(p.lean * 0.3f, -0.86f)
    val shoulder = neck + Offset(0f, 0.07f)
    val head = neck + Offset(0.05f + p.lean * 0.05f, -0.18f)

    // Kain syal & ikat kepala berkibar
    val wave = sin(time * 14f) * 0.05f * (0.4f + p.wind)
    val trail = 0.35f + p.wind * 0.25f

    val scarfTail = Path().apply {
        val a = pt(neck.x - 0.08f, neck.y + 0.02f)
        val c1 = pt(neck.x - 0.3f, neck.y - 0.05f + wave)
        val tip = pt(neck.x - 0.18f - trail, neck.y + 0.12f + wave * 2f)
        val c2 = pt(neck.x - 0.28f, neck.y + 0.12f)
        val b = pt(neck.x - 0.05f, neck.y + 0.1f)
        moveTo(a.x, a.y)
        quadraticBezierTo(c1.x, c1.y, tip.x, tip.y)
        quadraticBezierTo(c2.x, c2.y, b.x, b.y)
        close()
    }
    drawPath(scarfTail, red)

    // Kaki & tangan belakang
    limb(hip, p.leg2, p.bend2, 0.23f, 0.11f, ink)
    limb(shoulder, p.arm2, -0.7f, 0.19f, 0.09f, ink)

    // Pedang di punggung
    val s1 = pt(neck.x - 0.02f, neck.y + 0.2f)
    val s2 = pt(neck.x - 0.3f, neck.y - 0.2f)
    drawLine(ink, s1, s2, strokeWidth = u * 0.045f, cap = StrokeCap.Round)
    val g1 = pt(neck.x - 0.2f, neck.y - 0.12f)
    val g2 = pt(neck.x - 0.12f, neck.y - 0.02f)
    drawLine(ink, g1, g2, strokeWidth = u * 0.04f, cap = StrokeCap.Round)

    // Badan (kapsul melengkung)
    drawLine(ink, pt(hip.x, hip.y), pt(neck.x, neck.y + 0.04f), strokeWidth = u * 0.28f, cap = StrokeCap.Round)

    // Kaki & tangan depan
    limb(hip, p.leg1, p.bend1, 0.23f, 0.11f, ink)
    limb(shoulder, p.arm1, -0.7f, 0.19f, 0.09f, ink)

    // Kepala
    val hc = pt(head.x, head.y)
    drawCircle(ink, radius = u * 0.165f, center = hc)

    // Lilitan syal di leher
    drawLine(red, pt(neck.x - 0.11f, neck.y + 0.03f), pt(neck.x + 0.11f, neck.y + 0.03f), strokeWidth = u * 0.08f, cap = StrokeCap.Round)

    // Ikat kepala + ekornya
    drawLine(red, pt(head.x - 0.16f, head.y - 0.04f), pt(head.x + 0.16f, head.y - 0.04f), strokeWidth = u * 0.055f, cap = StrokeCap.Round)
    val band = Path().apply {
        val a = pt(head.x - 0.14f, head.y - 0.07f)
        val c1 = pt(head.x - 0.32f, head.y - 0.16f + wave)
        val tip = pt(head.x - 0.2f - trail, head.y - 0.02f + wave * 1.5f)
        val c2 = pt(head.x - 0.3f, head.y + 0.02f)
        val b = pt(head.x - 0.14f, head.y - 0.01f)
        moveTo(a.x, a.y)
        quadraticBezierTo(c1.x, c1.y, tip.x, tip.y)
        quadraticBezierTo(c2.x, c2.y, b.x, b.y)
        close()
    }
    drawPath(band, red)

    // Mata nyala
    val eye = pt(head.x + 0.08f, head.y + 0.01f)
    drawOval(Color(0xFFFEF3C7).copy(alpha = alpha), Offset(eye.x - u * 0.045f, eye.y - u * 0.018f), Size(u * 0.09f, u * 0.036f))
}

// =====================================================================
//  TOMBOL DI LAYAR
// =====================================================================

class Controls(val left: Rect, val right: Rect, val jump: Rect, val attack: Rect)

fun controlsLayout(w: Float, h: Float, scale: Float, jumpLeft: Boolean): Controls {
    val r = h * 0.1f * scale
    val m = h * 0.06f
    val y = h - m - r
    var lx = m + r
    var rx = m + r * 3.5f
    var jx = w - m - r * 1.25f
    var ax = jx - r * 2.7f
    var ay = y - r * 0.1f
    if (jumpLeft) {
        lx = w - lx
        rx = w - rx
        jx = w - jx
        ax = w - ax
        val t = lx
        lx = rx
        rx = t
    }
    return Controls(
        left = Rect(Offset(lx, y), r),
        right = Rect(Offset(rx, y), r),
        jump = Rect(Offset(jx, y - r * 0.25f), r * 1.25f),
        attack = Rect(Offset(ax, ay), r * 0.95f)
    )
}

fun DrawScope.drawControls(c: Controls, alpha: Float, input: Input?) {
    fun pad(rect: Rect, pressed: Boolean, icon: DrawScope.(Offset, Float) -> Unit) {
        val rad = rect.width / 2
        val a = if (pressed) min(1f, alpha + 0.25f) else alpha
        drawCircle(Color.White.copy(alpha = a * 0.35f), radius = rad, center = rect.center)
        drawCircle(Color.White.copy(alpha = a), radius = rad, center = rect.center, style = Stroke(width = rad * 0.07f))
        icon(rect.center, rad)
    }
    val iconColor = Color.White.copy(alpha = min(1f, alpha + 0.2f))

    pad(c.left, input?.left == true) { o, r ->
        val tri = Path().apply {
            moveTo(o.x - r * 0.4f, o.y)
            lineTo(o.x + r * 0.25f, o.y - r * 0.38f)
            lineTo(o.x + r * 0.25f, o.y + r * 0.38f)
            close()
        }
        drawPath(tri, iconColor)
    }
    pad(c.right, input?.right == true) { o, r ->
        val tri = Path().apply {
            moveTo(o.x + r * 0.4f, o.y)
            lineTo(o.x - r * 0.25f, o.y - r * 0.38f)
            lineTo(o.x - r * 0.25f, o.y + r * 0.38f)
            close()
        }
        drawPath(tri, iconColor)
    }
    pad(c.jump, input?.jumpHeld == true) { o, r ->
        val chev = Path().apply {
            moveTo(o.x - r * 0.35f, o.y + r * 0.15f)
            lineTo(o.x, o.y - r * 0.25f)
            lineTo(o.x + r * 0.35f, o.y + r * 0.15f)
        }
        drawPath(chev, iconColor, style = Stroke(width = r * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val chev2 = Path().apply {
            moveTo(o.x - r * 0.35f, o.y + r * 0.42f)
            lineTo(o.x, o.y + r * 0.02f)
            lineTo(o.x + r * 0.35f, o.y + r * 0.42f)
        }
        drawPath(chev2, iconColor.copy(alpha = iconColor.alpha * 0.5f), style = Stroke(width = r * 0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    pad(c.attack, input?.attackHeld == true) { o, r ->
        drawShuriken(o.x, o.y, r * 0.5f, 0.4f, iconColor)
    }
}

// =====================================================================
//  JEBAKAN, MUSUH, SENJATA
// =====================================================================

fun DrawScope.drawHeart(cx: Float, cy: Float, r: Float) {
    val red = Color(0xFFE11D48)
    drawCircle(red, radius = r * 0.55f, center = Offset(cx - r * 0.45f, cy - r * 0.2f))
    drawCircle(red, radius = r * 0.55f, center = Offset(cx + r * 0.45f, cy - r * 0.2f))
    val tri = Path().apply {
        moveTo(cx - r * 0.98f, cy - r * 0.05f)
        lineTo(cx + r * 0.98f, cy - r * 0.05f)
        lineTo(cx, cy + r * 0.95f)
        close()
    }
    drawPath(tri, red)
    drawCircle(Color(0x88FFFFFF), radius = r * 0.15f, center = Offset(cx - r * 0.5f, cy - r * 0.35f))
}

fun DrawScope.drawLauncher(x: Float, y: Float, ts: Float, warn: Float, aim: Float) {
    drawRoundRect(Color(0xFF1C1C24), Offset(x, y), Size(ts, ts), CornerRadius(ts * 0.12f))
    drawRoundRect(INK, Offset(x + ts * 0.06f, y + ts * 0.06f), Size(ts * 0.88f, ts * 0.88f), CornerRadius(ts * 0.1f))
    // Muka seram di batu
    drawLine(Color(0xFF2A2A34), Offset(x + ts * 0.2f, y + ts * 0.3f), Offset(x + ts * 0.4f, y + ts * 0.36f), strokeWidth = ts * 0.05f)
    drawLine(Color(0xFF2A2A34), Offset(x + ts * 0.8f, y + ts * 0.3f), Offset(x + ts * 0.6f, y + ts * 0.36f), strokeWidth = ts * 0.05f)
    val holeX = if (aim < 0f) x + ts * 0.12f else x + ts * 0.88f
    val glow = if (warn > 0f) Color(0xFFFF3B3B) else Color(0xFF3A1010)
    if (warn > 0f) drawCircle(Color(0x66FF3B3B), radius = ts * 0.3f, center = Offset(holeX, y + ts * 0.5f))
    drawCircle(glow, radius = ts * 0.12f, center = Offset(holeX, y + ts * 0.5f))
}

fun DrawScope.drawCrumble(g: Game, r: Int, c: Int, x: Float, y: Float, ts: Float, shake: Float) {
    drawGround(g, r, c, x, y, ts)
    // Retakan tipis (makin jelas pas diinjek)
    val a = 0.18f + shake * 2f
    val crack = Color(0xFF6B4A2B).copy(alpha = a.coerceIn(0f, 1f))
    val p = Path().apply {
        moveTo(x + ts * 0.2f, y + ts * 0.05f)
        lineTo(x + ts * 0.35f, y + ts * 0.3f)
        lineTo(x + ts * 0.28f, y + ts * 0.5f)
        moveTo(x + ts * 0.7f, y + ts * 0.05f)
        lineTo(x + ts * 0.6f, y + ts * 0.35f)
        lineTo(x + ts * 0.75f, y + ts * 0.6f)
    }
    drawPath(p, crack, style = Stroke(width = ts * 0.03f))
}

fun DrawScope.drawTrapdoor(g: Game, r: Int, c: Int, x: Float, y: Float, ts: Float, open: Boolean) {
    if (!open) {
        // Ketutup: kelihatan kayak tanah biasa (licik!)
        drawGround(g, r, c, x, y, ts)
        drawLine(Color(0x22FFFFFF), Offset(x + ts * 0.5f, y + ts * 0.08f), Offset(x + ts * 0.5f, y + ts * 0.3f), strokeWidth = ts * 0.015f)
    } else {
        // Kebuka: dua daun pintu ngegantung ke bawah
        drawRect(INK, Offset(x, y), Size(ts * 0.1f, ts * 0.9f))
        drawRect(INK, Offset(x + ts * 0.9f, y), Size(ts * 0.1f, ts * 0.9f))
    }
}

fun DrawScope.drawDropper(x: Float, y: Float, ts: Float, state: Int, hangY: Float) {
    // Tali dari atas
    if (state <= 1) {
        drawLine(INK, Offset(x + ts * 0.5f, 0f), Offset(x + ts * 0.5f, y + ts * 0.1f), strokeWidth = ts * 0.05f)
    } else {
        drawLine(INK, Offset(x + ts * 0.5f, 0f), Offset(x + ts * 0.5f, hangY - ts * 0.2f), strokeWidth = ts * 0.05f)
    }
    // Balok kayu
    drawRoundRect(INK, Offset(x + ts * 0.05f, y + ts * 0.08f), Size(ts * 0.9f, ts * 0.5f), CornerRadius(ts * 0.08f))
    drawLine(Color(0x33FFFFFF), Offset(x + ts * 0.15f, y + ts * 0.25f), Offset(x + ts * 0.85f, y + ts * 0.25f), strokeWidth = ts * 0.02f)
    // Duri di bawah balok
    for (i in 0 until 4) {
        val sx = x + ts * 0.08f + i * ts * 0.21f
        val spike = Path().apply {
            moveTo(sx, y + ts * 0.56f)
            lineTo(sx + ts * 0.105f, y + ts * 0.98f)
            lineTo(sx + ts * 0.21f, y + ts * 0.56f)
            close()
        }
        drawPath(spike, INK)
    }
}

fun DrawScope.drawArrow(x: Float, y: Float, ts: Float, dir: Float) {
    val tail = x - dir * ts * 0.45f
    val tip = x + dir * ts * 0.35f
    drawLine(INK, Offset(tail, y), Offset(tip, y), strokeWidth = ts * 0.05f, cap = StrokeCap.Round)
    val head = Path().apply {
        moveTo(tip + dir * ts * 0.14f, y)
        lineTo(tip - dir * ts * 0.02f, y - ts * 0.08f)
        lineTo(tip - dir * ts * 0.02f, y + ts * 0.08f)
        close()
    }
    drawPath(head, INK)
    drawLine(SCARF, Offset(tail, y), Offset(tail - dir * ts * 0.12f, y - ts * 0.08f), strokeWidth = ts * 0.035f)
    drawLine(SCARF, Offset(tail, y), Offset(tail - dir * ts * 0.12f, y + ts * 0.08f), strokeWidth = ts * 0.035f)
}

fun DrawScope.drawShuriken(cx: Float, cy: Float, r: Float, spin: Float, color: Color = INK) {
    rotate(spin * 57.3f, Offset(cx, cy)) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            quadraticBezierTo(cx + r * 0.15f, cy - r * 0.15f, cx + r, cy)
            quadraticBezierTo(cx + r * 0.15f, cy + r * 0.15f, cx, cy + r)
            quadraticBezierTo(cx - r * 0.15f, cy + r * 0.15f, cx - r, cy)
            quadraticBezierTo(cx - r * 0.15f, cy - r * 0.15f, cx, cy - r)
            close()
        }
        drawPath(p, color)
        drawCircle(Color(0xFFFDE68A).copy(alpha = color.alpha), radius = r * 0.2f, center = Offset(cx, cy))
    }
}

fun DrawScope.drawEnemy(e: Enemy, ts: Float, cam: Float, time: Float) {
    val fx = e.x * ts - cam
    val fy = e.footY * ts
    val u = ts * 1.05f
    val f = e.facing
    val ink = if (e.hitFlash > 0f) Color(0xFF6B1D1D) else INK

    fun pt(x: Float, y: Float) = Offset(fx + x * f * u, fy + y * u)
    fun dir(a: Float) = Offset(sin(a), cos(a))
    fun limb(start: Offset, a: Float, bend: Float, len: Float, width: Float) {
        val knee = start + dir(a) * len
        val end = knee + dir(a - bend) * len
        val path = Path().apply {
            val s = pt(start.x, start.y)
            val k = pt(knee.x, knee.y)
            val en = pt(end.x, end.y)
            moveTo(s.x, s.y)
            lineTo(k.x, k.y)
            lineTo(en.x, en.y)
        }
        drawPath(path, ink, style = Stroke(width = width * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    drawOval(Color(0x44000000), Offset(fx - ts * 0.35f, fy - ts * 0.05f), Size(ts * 0.7f, ts * 0.1f))

    val moving = e.state == 0 || e.state == 1
    val s = if (moving) sin(e.walk) else 0f
    val hip = Offset(0f, -0.42f)
    val neck = Offset(0.05f, -0.84f)
    val shoulder = neck + Offset(0f, 0.08f)

    // Pedang: posisi tergantung serangan
    val swordAngle = when (e.state) {
        2 -> 3.0f                     // diangkat ke atas (ancang-ancang)
        3 -> 1.3f                     // tebasan ke depan
        else -> 2.2f
    }
    val hand = shoulder + dir(swordAngle - 0.4f) * 0.32f
    val tip = hand + dir(swordAngle) * 0.62f

    limb(hip, -0.7f * s, 0.3f + 0.5f * max(0f, s), 0.22f, 0.13f)
    // Badan lebih gede dari ninja
    drawLine(ink, pt(hip.x, hip.y), pt(neck.x, neck.y + 0.04f), strokeWidth = u * 0.34f, cap = StrokeCap.Round)
    limb(hip, 0.7f * s, 0.3f + 0.5f * max(0f, -s), 0.22f, 0.13f)
    // Tangan + pedang
    val hp = pt(hand.x, hand.y)
    drawLine(ink, pt(shoulder.x, shoulder.y), hp, strokeWidth = u * 0.1f, cap = StrokeCap.Round)
    drawLine(ink, hp, pt(tip.x, tip.y), strokeWidth = u * 0.045f, cap = StrokeCap.Round)
    if (e.state == 3) {
        // Jejak tebasan
        drawArc(
            Color(0x88FFFFFF),
            startAngle = if (f > 0f) -70f else 110f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(fx - u * 0.9f, fy - u * 1.6f), size = Size(u * 1.8f, u * 1.6f),
            style = Stroke(width = u * 0.06f)
        )
    }

    // Kepala + caping (topi bambu)
    val head = neck + Offset(0.03f, -0.16f)
    val hc = pt(head.x, head.y)
    drawCircle(ink, radius = u * 0.15f, center = hc)
    val hat = Path().apply {
        val l = pt(head.x - 0.4f, head.y - 0.02f)
        val r = pt(head.x + 0.4f, head.y - 0.02f)
        val t = pt(head.x, head.y - 0.3f)
        moveTo(l.x, l.y)
        lineTo(t.x, t.y)
        lineTo(r.x, r.y)
        close()
    }
    drawPath(hat, ink)

    // Mata merah (lebih terang pas mau nyerang)
    val eyeC = if (e.state == 2 || e.state == 3) Color(0xFFFF2D2D) else Color(0xFFB91C1C)
    val eye = pt(head.x + 0.08f, head.y + 0.03f)
    drawCircle(eyeC, radius = u * 0.035f, center = eye)
    if (e.state == 2) drawCircle(Color(0x55FF2D2D), radius = u * 0.12f, center = eye)

    // Sisa nyawa musuh
    if (e.hp < 2) {
        drawCircle(Color(0xFFE11D48), radius = u * 0.04f, center = pt(0f, -1.45f + sin(time * 4f) * 0.02f))
    }
}

// =====================================================================
//  TEMA LANGIT PER LEVEL
// =====================================================================

class Theme(
    val sky: List<Color>, val sun: Color, val sunGlow: Color, val sunY: Float,
    val ridge1: Color, val ridge2: Color, val moon: Boolean, val snow: Boolean = false
)

fun themeFor(levelIndex: Int): Theme = when {
    isHardLevel(levelIndex) -> Theme(
        // Merah darah
        listOf(Color(0xFF120000), Color(0xFF450A0A), Color(0xFF991B1B), Color(0xFFF97316)),
        Color(0xFFFF4D4D), Color(0x55FF2D2D), 0.38f,
        Color(0x887F1D1D), Color(0xCC2A0505), false, levelIndex in 10..14
    )
    levelIndex >= 15 -> Theme(
        // Alam gaib: langit ijo aneh + bulan ungu
        listOf(Color(0xFF050A05), Color(0xFF14301E), Color(0xFF3F6212), Color(0xFFA3E635)),
        Color(0xFFD8B4FE), Color(0x55A855F7), 0.3f,
        Color(0x88365314), Color(0xCC0F1F05), true
    )
    levelIndex >= 10 -> Theme(
        // Gunung salju
        listOf(Color(0xFF0B1E3A), Color(0xFF1E3A8A), Color(0xFF7DA2D6), Color(0xFFE0F2FE)),
        Color(0xEEF8FAFC), Color(0x44FFFFFF), 0.32f,
        Color(0x99CBD5E1), Color(0xCC334155), false, true
    )
    levelIndex >= 5 -> Theme(
        // Malam ungu + bulan sabit
        listOf(Color(0xFF0B0A1F), Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF9D4EDD)),
        Color(0xFFF1F5F9), Color(0x33E0E7FF), 0.3f,
        Color(0x88312E81), Color(0xBB1E1B4B), true
    )
    else -> Theme(
        // Senja oranye
        listOf(Color(0xFF3B1D4A), Color(0xFF9A3412), Color(0xFFEA580C), Color(0xFFFBBF24)),
        Color(0xCCFDE68A), Color(0x55FDE68A), 0.45f,
        Color(0x887C2D12), Color(0xBB431407), false
    )
}

// Segel merah di gerbang (finish kekunci sampai bos kalah)
fun DrawScope.drawSeal(x: Float, y: Float, ts: Float, time: Float) {
    val base = y + ts
    val cx = x + ts / 2
    val gw = ts * 2.6f
    val top = base - ts * 2.4f
    for (i in 0 until 4) {
        val yy = top + i * ts * 0.6f
        drawLine(INK, Offset(cx - gw * 0.34f, yy), Offset(cx + gw * 0.34f, yy + ts * 0.25f), strokeWidth = ts * 0.07f)
    }
    val pulse = 1f + sin(time * 5f) * 0.08f
    drawCircle(Color(0x66FF2D2D), radius = ts * 0.55f * pulse, center = Offset(cx, base - ts * 1.4f))
    drawCircle(Color(0xFFB91C1C), radius = ts * 0.38f, center = Offset(cx, base - ts * 1.4f))
    drawCircle(INK, radius = ts * 0.38f, center = Offset(cx, base - ts * 1.4f), style = Stroke(ts * 0.05f))
    drawLine(INK, Offset(cx - ts * 0.18f, base - ts * 1.58f), Offset(cx + ts * 0.18f, base - ts * 1.22f), strokeWidth = ts * 0.06f)
    drawLine(INK, Offset(cx + ts * 0.18f, base - ts * 1.58f), Offset(cx - ts * 0.18f, base - ts * 1.22f), strokeWidth = ts * 0.06f)
}

// Gelombang kejut
fun DrawScope.drawWave(x: Float, y: Float, ts: Float, vx: Float, life: Float) {
    val d = if (vx > 0f) 1f else -1f
    val a = life.coerceIn(0f, 1f)
    val path = Path().apply {
        moveTo(x - d * ts * 0.5f, y)
        quadraticBezierTo(x - d * ts * 0.1f, y - ts * 0.75f, x + d * ts * 0.3f, y - ts * 0.6f)
        quadraticBezierTo(x + d * ts * 0.15f, y - ts * 0.25f, x + d * ts * 0.35f, y)
        close()
    }
    drawPath(path, Color(0xFF2A0505).copy(alpha = a))
    drawPath(path, Color(0xFFFF4D4D).copy(alpha = a * 0.8f), style = Stroke(ts * 0.05f))
}

// =====================================================================
//  BOS ONI (samurai raksasa pakai baju zirah + gada)
// =====================================================================

fun DrawScope.drawBoss(b: Boss, ts: Float, cam: Float, time: Float) {
    val fx = b.x * ts - cam
    val fy = b.footY * ts
    val u = ts
    val f = b.facing
    val ink = if (b.hitFlash > 0f) Color(0xFF7F1D1D) else INK
    val trim = when (b.tier) {
        1 -> Color(0xFFB91C1C)
        2 -> GOLD
        3 -> Color(0xFF7DD3FC)         // Yuki Oni: es biru
        else -> Color(0xFF4ADE80)      // Oni Gaib: ijo hantu
    }

    fun pt(x: Float, y: Float) = Offset(fx + x * f * u, fy + y * u)
    fun dir(a: Float) = Offset(sin(a), cos(a))
    fun limb(start: Offset, a: Float, bend: Float, len: Float, width: Float) {
        val knee = start + dir(a) * len
        val end = knee + dir(a - bend) * len
        val path = Path().apply {
            val s = pt(start.x, start.y)
            val k = pt(knee.x, knee.y)
            val en = pt(end.x, end.y)
            moveTo(s.x, s.y)
            lineTo(k.x, k.y)
            lineTo(en.x, en.y)
        }
        drawPath(path, ink, style = Stroke(width = width * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // Aura ngamuk
    if (b.raging) {
        val p = 1f + sin(time * 8f) * 0.08f
        drawCircle(Color(0x33FF1A1A), radius = u * 1.5f * p, center = pt(0f, -1.1f))
        drawCircle(Color(0x22FF6B00), radius = u * 1.2f * p, center = pt(0f, -1.1f))
    }
    if (b.footY >= b.groundY - 0.05f) {
        drawOval(Color(0x55000000), Offset(fx - u * 0.9f, fy - u * 0.08f), Size(u * 1.8f, u * 0.16f))
    }

    val crouch = when (b.state) {
        2, 5 -> 0.18f
        8 -> 0.1f
        else -> 0f
    }
    val lean = when (b.state) {
        5, 6 -> 0.25f
        else -> 0f
    }
    val s = if (b.state == 1) sin(b.walk) else 0f
    val air = b.state == 3
    val hip = Offset(0f, -0.95f + crouch)
    val neck = Offset(lean, -1.78f + crouch)

    // Kaki
    if (air) {
        limb(hip, 0.9f, 1.6f, 0.46f, 0.26f)
        limb(hip, -0.3f, 1.2f, 0.46f, 0.26f)
    } else {
        limb(hip, -0.5f * s - 0.25f, 0.3f + crouch * 2f, 0.48f, 0.27f)
        limb(hip, 0.5f * s + 0.3f, 0.3f + crouch * 2f, 0.48f, 0.27f)
    }

    // Rok zirah (kusazuri)
    val skirt = Path().apply {
        val a = pt(-0.5f, hip.y - 0.1f)
        val bb = pt(0.5f + lean * 0.5f, hip.y - 0.1f)
        val c = pt(0.66f, hip.y + 0.35f)
        val d = pt(-0.66f, hip.y + 0.35f)
        moveTo(a.x, a.y); lineTo(bb.x, bb.y); lineTo(c.x, c.y); lineTo(d.x, d.y); close()
    }
    drawPath(skirt, ink)
    for (i in 0 until 3) {
        val yy = hip.y + 0.05f + i * 0.1f
        drawLine(trim.copy(alpha = 0.6f), pt(-0.55f, yy), pt(0.55f, yy), strokeWidth = u * 0.025f)
    }

    // Badan
    val torso = Path().apply {
        val a = pt(-0.42f, hip.y - 0.05f)
        val bb = pt(0.42f, hip.y - 0.05f)
        val c = pt(neck.x + 0.6f, neck.y + 0.12f)
        val d = pt(neck.x - 0.6f, neck.y + 0.12f)
        moveTo(a.x, a.y)
        lineTo(bb.x, bb.y)
        lineTo(c.x, c.y)
        lineTo(d.x, d.y)
        close()
    }
    drawPath(torso, ink)
    drawLine(trim, pt(neck.x - 0.45f, neck.y + 0.45f), pt(neck.x + 0.45f, neck.y + 0.45f), strokeWidth = u * 0.04f)

    // Bahu besar (sode)
    drawRoundRect(ink, pt(neck.x - 0.78f, neck.y + 0.02f).let { Offset(min(it.x, it.x + 0.36f * u * f), it.y) },
        Size(u * 0.36f, u * 0.42f), CornerRadius(u * 0.08f))
    drawRoundRect(ink, pt(neck.x + 0.42f, neck.y + 0.02f).let { Offset(min(it.x, it.x + 0.36f * u * f), it.y) },
        Size(u * 0.36f, u * 0.42f), CornerRadius(u * 0.08f))

    // Tangan + gada (kanabo)
    val sh = Offset(neck.x + 0.45f, neck.y + 0.18f)
    val clubA = when (b.state) {
        2 -> 3.0f                     // diangkat tinggi
        3 -> 2.6f
        4 -> 2.9f                     // tangan buat lempar
        5 -> 1.9f
        6 -> 1.5f                     // disodok ke depan
        8 -> 0.4f                     // lemes ke bawah
        else -> 2.2f + sin(time * 2f) * 0.05f
    }
    val hand = sh + dir(clubA - 0.5f) * 0.45f
    drawLine(ink, pt(sh.x, sh.y), pt(hand.x, hand.y), strokeWidth = u * 0.18f, cap = StrokeCap.Round)
    val clubEnd = hand + dir(clubA) * 1.15f
    val clubMid = hand + dir(clubA) * 0.35f
    drawLine(ink, pt(hand.x, hand.y), pt(clubMid.x, clubMid.y), strokeWidth = u * 0.11f, cap = StrokeCap.Round)
    drawLine(ink, pt(clubMid.x, clubMid.y), pt(clubEnd.x, clubEnd.y), strokeWidth = u * 0.24f, cap = StrokeCap.Round)
    for (i in 1..4) {
        val st = hand + dir(clubA) * (0.4f + i * 0.17f)
        drawCircle(trim, radius = u * 0.035f, center = pt(st.x, st.y))
    }
    // Tangan belakang
    val sh2 = Offset(neck.x - 0.4f, neck.y + 0.18f)
    limb(sh2, if (b.state == 4) 2.7f else 0.5f, 0.6f, 0.36f, 0.15f)

    // Kepala + helm bertanduk (kabuto)
    val head = Offset(neck.x + 0.05f, neck.y - 0.22f)
    val hc = pt(head.x, head.y)
    drawCircle(ink, radius = u * 0.27f, center = hc)
    drawArc(ink, 180f, 180f, true, Offset(hc.x - u * 0.36f, hc.y - u * 0.34f), Size(u * 0.72f, u * 0.6f))
    // Tanduk
    for (side in listOf(-1f, 1f)) {
        val horn = Path().apply {
            val r0 = pt(head.x + side * 0.18f, head.y - 0.2f)
            val c1 = pt(head.x + side * 0.55f, head.y - 0.35f)
            val tipP = pt(head.x + side * 0.45f, head.y - (if (b.strong) 0.95f else 0.8f))
            val r1 = pt(head.x + side * 0.08f, head.y - 0.25f)
            moveTo(r0.x, r0.y)
            quadraticBezierTo(c1.x, c1.y, tipP.x, tipP.y)
            quadraticBezierTo(c1.x - side * f * u * 0.15f, c1.y + u * 0.1f, r1.x, r1.y)
            close()
        }
        drawPath(horn, trim)
    }
    // Hiasan depan helm
    drawCircle(trim, radius = u * 0.06f, center = pt(head.x + 0.1f, head.y - 0.3f))
    // Mata merah menyala
    val glow = if (b.state == 2 || b.state == 4 || b.state == 5 || b.raging) 1f else 0.6f
    val eye1 = pt(head.x + 0.17f, head.y + 0.02f)
    val eye2 = pt(head.x + 0.02f, head.y + 0.02f)
    drawCircle(Color(0x66FF2D2D).copy(alpha = 0.4f * glow), radius = u * 0.12f, center = eye1)
    drawCircle(Color(0xFFFF2D2D), radius = u * 0.045f, center = eye1)
    drawCircle(Color(0xFFFF2D2D), radius = u * 0.04f, center = eye2)
    // Taring mempo (topeng)
    drawLine(Color(0xFFE5E7EB), pt(head.x + 0.08f, head.y + 0.14f), pt(head.x + 0.1f, head.y + 0.24f), strokeWidth = u * 0.03f)
    drawLine(Color(0xFFE5E7EB), pt(head.x + 0.2f, head.y + 0.14f), pt(head.x + 0.2f, head.y + 0.24f), strokeWidth = u * 0.03f)

    // Tanda mau nyerang
    if (b.state == 2 || b.state == 5) {
        drawCircle(Color(0x88FF2D2D), radius = u * 0.18f, center = pt(0f, -2.75f))
        drawLine(Color.White, pt(0f, -2.88f), pt(0f, -2.72f), strokeWidth = u * 0.05f, cap = StrokeCap.Round)
        drawCircle(Color.White, radius = u * 0.025f, center = pt(0f, -2.64f))
    }
    // Pusing: bintang muter di atas kepala
    if (b.state == 8) {
        for (i in 0 until 3) {
            val a = time * 6f + i * 2.094f
            val sx = hc.x + cos(a) * u * 0.45f
            val sy = hc.y - u * 0.5f + sin(a) * u * 0.12f
            drawCircle(GOLD, radius = u * 0.06f, center = Offset(sx, sy))
        }
    }
}

// =====================================================================
//  JEBAKAN TROLL
// =====================================================================

// Balok gaib yang udah ketahuan
fun DrawScope.drawHiddenBlock(x: Float, y: Float, ts: Float) {
    drawRoundRect(INK, Offset(x + 1f, y + 1f), Size(ts - 2f, ts - 2f), CornerRadius(ts * 0.12f))
    drawRoundRect(Color(0x55FFFFFF), Offset(x + ts * 0.1f, y + ts * 0.1f), Size(ts * 0.8f, ts * 0.8f),
        CornerRadius(ts * 0.1f), style = Stroke(ts * 0.04f))
    drawLine(GOLD, Offset(x + ts * 0.5f, y + ts * 0.25f), Offset(x + ts * 0.5f, y + ts * 0.58f),
        strokeWidth = ts * 0.1f, cap = StrokeCap.Round)
    drawCircle(GOLD, radius = ts * 0.06f, center = Offset(x + ts * 0.5f, y + ts * 0.75f))
}

// Jembatan es gaib yang udah diinjek
fun DrawScope.drawIceBridge(x: Float, y: Float, ts: Float) {
    drawRoundRect(Color(0x997DD3FC), Offset(x, y), Size(ts, ts * 0.3f), CornerRadius(ts * 0.06f))
    drawLine(Color(0xCCFFFFFF), Offset(x + ts * 0.1f, y + ts * 0.08f), Offset(x + ts * 0.6f, y + ts * 0.08f),
        strokeWidth = ts * 0.03f)
}

// Duri yang tiba-tiba nongol dari tanah
fun DrawScope.drawPopSpike(x: Float, y: Float, ts: Float, k: Float) {
    val base = y + ts
    for (i in 0 until 3) {
        val sx = x + i * ts / 3f
        val tip = base - ts * 0.62f * k
        val spike = Path().apply {
            moveTo(sx, base + 1f)
            lineTo(sx + ts / 6f, tip)
            lineTo(sx + ts / 3f, base + 1f)
            close()
        }
        drawPath(spike, INK)
    }
    if (k < 1f) drawCircle(Color(0x88FFFFFF), radius = ts * 0.3f * (1f - k), center = Offset(x + ts / 2, base - ts * 0.2f))
}

// =====================================================================
//  JEBAKAN ALAM GAIB
// =====================================================================

// Per yang nongol dari tanah
fun DrawScope.drawSpring(x: Float, y: Float, ts: Float, k: Float) {
    val top = y - ts * 0.7f * k
    for (i in 0 until 4) {
        val yy = y - (y - top) * (i + 0.5f) / 4f
        drawLine(Color(0xFFB0B0B8), Offset(x + ts * 0.25f, yy), Offset(x + ts * 0.75f, yy - ts * 0.06f), strokeWidth = ts * 0.06f)
    }
    drawRoundRect(Color(0xFFE11D48), Offset(x + ts * 0.12f, top - ts * 0.1f), Size(ts * 0.76f, ts * 0.14f), CornerRadius(ts * 0.05f))
}

// Kabut bingung ungu yang muter-muter
fun DrawScope.drawMist(x: Float, y: Float, ts: Float, time: Float, c: Int, r: Int) {
    val ph = time * 1.5f + c * 0.7f + r * 1.3f
    drawCircle(Color(0x33A855F7), radius = ts * 0.75f, center = Offset(x + ts / 2 + sin(ph) * ts * 0.12f, y + ts / 2))
    drawCircle(Color(0x22E879F9), radius = ts * 0.5f, center = Offset(x + ts / 2, y + ts / 2 + cos(ph) * ts * 0.12f))
    if ((c + r) % 2 == 0) {
        drawArc(
            Color(0x66F0ABFC), ph * 57f, 250f, false,
            Offset(x + ts * 0.25f, y + ts * 0.25f), Size(ts * 0.5f, ts * 0.5f),
            style = Stroke(ts * 0.04f, cap = StrokeCap.Round)
        )
    }
}

// =====================================================================
//  PEMANDANGAN BELAKANG (awan, burung, pohon, kabut, kelopak, dll)
// =====================================================================

// 0 senja, 1 malam, 2 salju, 3 gaib, 4 hard
fun sceneOf(levelIndex: Int): Int = when {
    isHardLevel(levelIndex) -> 4
    levelIndex >= 15 -> 3
    levelIndex >= 10 -> 2
    levelIndex >= 5 -> 1
    else -> 0
}

fun DrawScope.drawBackdrop(g: Game, th: Theme, cam: Float) {
    val w = size.width
    val h = size.height
    val t = g.time
    val scene = sceneOf(g.levelIndex)

    // Petir di langit (level HARD)
    if (scene == 4) {
        val flash = sin(t * 0.9f) * sin(t * 2.3f + 1f)
        if (flash > 0.93f) drawRect(Color.White.copy(alpha = (flash - 0.93f) * 5f))
    }

    // Awan jalan pelan
    val cloudColor = when (scene) {
        0 -> Color(0x55FFE4C4)
        1 -> Color(0x33A5B4FC)
        2 -> Color(0x66FFFFFF)
        3 -> Color(0x33D8B4FE)
        else -> Color(0x44000000)
    }
    for (i in 0 until 6) {
        val span = w * 1.6f
        val cx = (((i * 0.31f * span + t * (8f + i * 3f) - cam * 0.05f) % span) + span) % span - w * 0.3f
        val cy = h * (0.08f + (i % 3) * 0.09f)
        val sc = h * (0.05f + (i % 2) * 0.025f)
        drawCloud(cx, cy, sc, cloudColor)
    }

    // Gunung jauh
    drawRidge(cam * 0.08f, h * 0.55f, h * 0.2f, th.ridge1.copy(alpha = th.ridge1.alpha * 0.6f), 0.0025f, 4.1f)
    drawRidge(cam * 0.12f, h * 0.60f, h * 0.16f, th.ridge1, 0.0035f, 1f)

    // Burung / kelelawar terbang
    if (scene != 2) {
        val flockX = (((t * 40f - cam * 0.1f) % (w * 1.8f)) + w * 1.8f) % (w * 1.8f) - w * 0.4f
        val bird = if (scene == 0) Color(0xAA2A1208) else Color(0xAA0B0B0F)
        for (i in 0 until 5) {
            val bx = flockX - (i % 3) * h * 0.06f - i * h * 0.02f
            val by = h * (0.22f + (i % 2) * 0.035f + i * 0.012f) + sin(t * 1.5f + i) * h * 0.01f
            val flap = sin(t * (if (scene == 0) 9f else 14f) + i * 1.7f) * h * 0.012f
            val s = h * 0.018f
            val p = Path().apply {
                moveTo(bx - s, by - flap)
                quadraticBezierTo(bx - s * 0.4f, by - flap * 0.3f, bx, by)
                quadraticBezierTo(bx + s * 0.4f, by - flap * 0.3f, bx + s, by - flap)
            }
            drawPath(p, bird, style = Stroke(h * 0.004f, cap = StrokeCap.Round))
        }
    }

    // Bukit tengah + pohon yang goyang ketiup angin
    drawRidge(cam * 0.25f, h * 0.70f, h * 0.13f, th.ridge2, 0.006f, 2.3f)
    val treeColor = th.ridge2.copy(alpha = 1f)
    val gap = h * 0.22f
    val off = cam * 0.3f
    val first = floor((off - gap) / gap).toInt()
    val last = first + (w / gap).toInt() + 3
    for (k in first..last) {
        val seed = ((k * 2654435761L) and 0xFFFFL).toInt()
        if (seed % 3 == 0) continue
        val x = k * gap - off + (seed % 40) / 40f * gap * 0.5f
        val base = h * 0.80f
        val th2 = h * (0.12f + (seed % 7) * 0.012f)
        val sway = sin(t * 1.4f + k) * h * 0.006f
        if (scene == 0 || scene == 3) drawBamboo(x, base, th2 * 1.3f, sway, treeColor)
        else drawPine(x, base, th2, sway, treeColor, snow = scene == 2)
    }

    // Pagoda & gerbang torii di kejauhan
    val pagodaGap = w * 0.9f
    val pOff = cam * 0.4f
    val firstK = floor((pOff - w * 0.3f) / pagodaGap).toInt()
    for (k in firstK..firstK + 3) {
        val x = k * pagodaGap + w * 0.35f - pOff
        if (k % 2 == 0) drawPagoda(x, h * 0.80f, h * 0.34f, Color(0xDD1C0A05))
        else drawTorii(x, h * 0.80f, h * 0.2f, Color(0xDD1C0A05))
    }

    // Kabut bergelombang yang jalan
    val fog = when (scene) {
        0 -> Color(0x33FFD8A8)
        1 -> Color(0x229D8CFF)
        2 -> Color(0x44FFFFFF)
        3 -> Color(0x33A3E635)
        else -> Color(0x33FF4D4D)
    }
    for (layer in 0 until 2) {
        val path = Path()
        val yBase = h * (0.76f + layer * 0.06f)
        path.moveTo(0f, h)
        var x = 0f
        while (x <= w + 10f) {
            val y = yBase + sin((x + t * (30f + layer * 25f) + cam * (0.35f + layer * 0.1f)) * 0.008f + layer) * h * 0.02f
            path.lineTo(x, y)
            x += 12f
        }
        path.lineTo(w, h)
        path.close()
        drawPath(path, fog)
    }

    // Partikel suasana
    for (i in 0 until 26) {
        val sd = i * 37.7f
        when (scene) {
            0 -> {
                // Kelopak sakura jatuh
                val px = ((sd * 13f + t * 35f + sin(t + i) * 40f - cam * 0.5f) % w + w) % w
                val py = ((sd * 0.017f + t * (0.05f + (i % 4) * 0.012f)) % 1f) * h
                val r = h * 0.007f
                rotate(t * 90f + sd, Offset(px, py)) {
                    drawOval(Color(0xCCFBCFE8), Offset(px - r, py - r * 0.6f), Size(r * 2f, r * 1.2f))
                }
            }
            1 -> {
                // Kunang-kunang
                val px = ((sd * 11f + sin(t * 0.7f + i) * 60f - cam * 0.6f) % w + w) % w
                val py = h * (0.45f + ((sd * 0.013f) % 0.4f)) + cos(t * 0.9f + i) * h * 0.03f
                val glow = 0.5f + 0.5f * sin(t * 3f + i * 2f)
                drawCircle(Color(0x55FDE68A).copy(alpha = 0.35f * glow), radius = h * 0.014f, center = Offset(px, py))
                drawCircle(Color(0xFFFDE68A).copy(alpha = glow), radius = h * 0.004f, center = Offset(px, py))
            }
            3 -> {
                // Bola cahaya gaib melayang ke atas
                val px = ((sd * 17f + sin(t * 0.5f + i) * 50f - cam * 0.5f) % w + w) % w
                val py = h - ((sd * 0.021f + t * (0.03f + (i % 3) * 0.01f)) % 1f) * h
                val c = if (i % 2 == 0) Color(0xFFD8B4FE) else Color(0xFFA3E635)
                drawCircle(c.copy(alpha = 0.18f), radius = h * 0.016f, center = Offset(px, py))
                drawCircle(c.copy(alpha = 0.7f), radius = h * 0.005f, center = Offset(px, py))
            }
            4 -> {
                // Bara api naik
                val px = ((sd * 19f + sin(t * 2f + i) * 25f - cam * 0.5f) % w + w) % w
                val py = h - ((sd * 0.019f + t * (0.08f + (i % 4) * 0.02f)) % 1f) * h
                drawCircle(Color(0xCCFF7A1A), radius = h * 0.004f, center = Offset(px, py))
            }
        }
    }
}

fun DrawScope.drawCloud(x: Float, y: Float, s: Float, color: Color) {
    drawOval(color, Offset(x - s * 1.6f, y - s * 0.45f), Size(s * 3.2f, s * 0.9f))
    drawCircle(color, radius = s * 0.6f, center = Offset(x - s * 0.5f, y - s * 0.3f))
    drawCircle(color, radius = s * 0.8f, center = Offset(x + s * 0.3f, y - s * 0.45f))
}

fun DrawScope.drawPine(x: Float, base: Float, height: Float, sway: Float, color: Color, snow: Boolean) {
    drawRect(color, Offset(x - height * 0.04f, base - height * 0.25f), Size(height * 0.08f, height * 0.25f))
    for (i in 0 until 3) {
        val ty = base - height * (0.2f + i * 0.25f)
        val wd = height * (0.32f - i * 0.07f)
        val tip = Offset(x + sway * (i + 1), ty - height * 0.35f)
        val p = Path().apply {
            moveTo(x - wd, ty)
            lineTo(tip.x, tip.y)
            lineTo(x + wd, ty)
            close()
        }
        drawPath(p, color)
        if (snow) {
            val sp = Path().apply {
                moveTo(tip.x - wd * 0.35f, tip.y + height * 0.12f)
                lineTo(tip.x, tip.y)
                lineTo(tip.x + wd * 0.35f, tip.y + height * 0.12f)
                close()
            }
            drawPath(sp, Color(0xCCE8F1FB))
        }
    }
}

fun DrawScope.drawBamboo(x: Float, base: Float, height: Float, sway: Float, color: Color) {
    for (j in 0 until 3) {
        val bx = x + j * height * 0.07f
        val top = Offset(bx + sway * (2 + j), base - height * (0.85f + j * 0.08f))
        drawLine(color, Offset(bx, base), top, strokeWidth = height * 0.035f)
        // Ruas bambu
        for (k in 1..4) {
            val p = Offset(bx, base) + (top - Offset(bx, base)) * (k / 5f)
            drawLine(color, p - Offset(height * 0.03f, 0f), p + Offset(height * 0.03f, 0f), strokeWidth = height * 0.012f)
        }
        // Daun
        for (k in 0 until 2) {
            val p = Offset(bx, base) + (top - Offset(bx, base)) * (0.75f + k * 0.2f)
            val d = if ((j + k) % 2 == 0) 1f else -1f
            val leaf = Path().apply {
                moveTo(p.x, p.y)
                quadraticBezierTo(p.x + d * height * 0.12f, p.y - height * 0.06f, p.x + d * height * 0.2f, p.y + height * 0.02f)
                quadraticBezierTo(p.x + d * height * 0.1f, p.y, p.x, p.y)
                close()
            }
            drawPath(leaf, color)
        }
    }
}

fun DrawScope.drawTorii(x: Float, base: Float, height: Float, color: Color) {
    val wd = height * 1.1f
    drawRect(color, Offset(x - wd * 0.38f, base - height), Size(height * 0.08f, height))
    drawRect(color, Offset(x + wd * 0.38f - height * 0.08f, base - height), Size(height * 0.08f, height))
    drawRect(color, Offset(x - wd * 0.45f, base - height * 0.78f), Size(wd * 0.9f, height * 0.06f))
    val top = Path().apply {
        moveTo(x - wd * 0.6f, base - height * 1.02f)
        quadraticBezierTo(x, base - height * 0.9f, x + wd * 0.6f, base - height * 1.02f)
        lineTo(x + wd * 0.55f, base - height * 0.9f)
        quadraticBezierTo(x, base - height * 0.82f, x - wd * 0.55f, base - height * 0.9f)
        close()
    }
    drawPath(top, color)
}
