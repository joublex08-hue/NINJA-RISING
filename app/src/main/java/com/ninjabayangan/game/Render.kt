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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

val INK = Color(0xFF0B0B0F)
val SCARF = Color(0xFFE11D48)
val GOLD = Color(0xFFFFC83D)

// =====================================================================
//  DUNIA (langit, gunung, pagoda, tanah, duri, koin)
// =====================================================================

fun DrawScope.drawWorld(g: Game) {
    val w = size.width
    val h = size.height
    val ts = h / g.level.height            // ukuran 1 kotak peta di layar
    val cam = g.camX * ts

    // Langit senja
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF3B1D4A), Color(0xFF9A3412), Color(0xFFEA580C), Color(0xFFFBBF24))
        )
    )
    // Matahari
    drawCircle(Color(0x55FDE68A), radius = h * 0.26f, center = Offset(w * 0.68f - cam * 0.03f, h * 0.45f))
    drawCircle(Color(0xCCFDE68A), radius = h * 0.17f, center = Offset(w * 0.68f - cam * 0.03f, h * 0.45f))

    // Gunung berlapis (gerak pelan = efek jauh)
    drawRidge(cam * 0.12f, h * 0.60f, h * 0.16f, Color(0x887C2D12), 0.0035f, 1f)
    drawRidge(cam * 0.25f, h * 0.70f, h * 0.13f, Color(0xBB431407), 0.006f, 2.3f)

    // Pagoda di kejauhan
    val pagodaGap = w * 0.9f
    val pOff = cam * 0.4f
    val firstK = floor((pOff - w * 0.3f) / pagodaGap).toInt()
    for (k in firstK..firstK + 3) {
        val x = k * pagodaGap + w * 0.35f - pOff
        drawPagoda(x, h * 0.78f, h * 0.34f, Color(0xDD1C0A05))
    }
    // Kabut tipis di depan gunung
    drawRect(Color(0x22000000), topLeft = Offset(0f, h * 0.8f), size = Size(w, h * 0.2f))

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
            '=' -> drawPlank(x, y, ts)
            '^' -> drawSpikes(x, y, ts)
            'C' -> if ((r * g.level.width + c) !in g.takenCoins) drawCoin(x, y, ts, g.time, c)
            'K' -> drawLantern(x, y, ts, (r * g.level.width + c) in g.litCheckpoints, g.time)
            'F' -> drawGate(x, y, ts)
        }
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
    if (above != '#') {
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
    }
    // Bayangan di tanah
    if (g.onGround) {
        drawOval(Color(0x44000000), Offset(fx - ts * 0.35f, fy - ts * 0.05f), Size(ts * 0.7f, ts * 0.1f))
    }

    val pose = when {
        g.dead -> Pose(0.3f, 0.8f, -0.4f, 0.6f, 2.6f, -2.4f, -0.2f, 0.2f)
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

class Controls(val left: Rect, val right: Rect, val jump: Rect)

fun controlsLayout(w: Float, h: Float, scale: Float, jumpLeft: Boolean): Controls {
    val r = h * 0.1f * scale
    val m = h * 0.06f
    val y = h - m - r
    var lx = m + r
    var rx = m + r * 3.5f
    var jx = w - m - r * 1.25f
    if (jumpLeft) {
        lx = w - lx
        rx = w - rx
        jx = w - jx
        val t = lx
        lx = rx
        rx = t
    }
    return Controls(
        left = Rect(Offset(lx, y), r),
        right = Rect(Offset(rx, y), r),
        jump = Rect(Offset(jx, y - r * 0.25f), r * 1.25f)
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
}
