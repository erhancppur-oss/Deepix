package com.maximasoft.deepix.scenes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.maximasoft.deepix.data.DepthMap
import com.maximasoft.deepix.data.Effects
import com.maximasoft.deepix.data.Look
import com.maximasoft.deepix.depth.ImageOps
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Built-in 3D scenes with an exact depth map, so the app looks stunning before the user picks a photo
 * (own renders: no downloads, no licences). [load] reads the renders, [generate] is the painted fallback.
 */
object SceneGenerator {

    data class SceneDef(val id: String, val look: Look)

    val scenes = listOf(
        SceneDef("alpine", Look(strength = 0.6f, focus = 0.3f, effect = Effects.SNOW, density = 0.45f, shimmer = 0.3f, vignette = 0.3f)),
        SceneDef("space", Look(strength = 0.7f, focus = 0.25f, effect = Effects.STARS, density = 0.6f, shimmer = 0.45f, vignette = 0.35f)),
        SceneDef("neon", Look(strength = 0.6f, focus = 0.35f, effect = Effects.RAIN, density = 0.5f, shimmer = 0.3f, vignette = 0.35f)),
        SceneDef("forest", Look(strength = 0.65f, focus = 0.35f, effect = Effects.FIREFLIES, density = 0.6f, shimmer = 0.35f, vignette = 0.4f)),
        SceneDef("ocean", Look(strength = 0.55f, focus = 0.3f, effect = Effects.BOKEH, density = 0.4f, shimmer = 0.35f, vignette = 0.3f)),
        SceneDef("dunes", Look(strength = 0.6f, focus = 0.3f, effect = Effects.DUST, density = 0.6f, shimmer = 0.4f, vignette = 0.3f)),
    )

    const val W = 1080
    const val H = 1920
    private const val DW = 540
    private const val DH = 960

    class Result(val photo: Bitmap, val depth: DepthMap)

    /**
     * The ready-made picture and depth map of a scene (assets/scenes/<id>.webp and <id>_d.webp),
     * path-traced as real 3D models. Returns null if they are missing, so [generate] can paint instead.
     */
    fun load(ctx: Context, id: String): Result? = runCatching {
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888; inScaled = false }
        val photo = ctx.assets.open("scenes/$id.webp").use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val raw = ctx.assets.open("scenes/${id}_d.webp").use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val small = if (raw.width == DW && raw.height == DH) raw else Bitmap.createScaledBitmap(raw, DW, DH, true)
        val px = IntArray(DW * DH)
        small.getPixels(px, 0, DW, 0, 0, DW, DH)
        if (small !== raw) small.recycle()
        raw.recycle()
        val f = FloatArray(DW * DH) { ((px[it] shr 16) and 255) / 255f }
        Result(photo, DepthMap(DW, DH, ImageOps.blur(f, DW, DH, 1)))
    }.getOrNull()

    fun generate(id: String): Result {
        val photo = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val depthBmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(photo)
        val d = Canvas(depthBmp)
        d.drawColor(Color.BLACK)
        val p = Painter(c, d)
        when (id) {
            "alpine" -> alpine(p)
            "space" -> space(p)
            "neon" -> neon(p)
            "forest" -> forest(p)
            "ocean" -> ocean(p)
            else -> dunes(p)
        }
        val small = Bitmap.createScaledBitmap(depthBmp, DW, DH, true)
        depthBmp.recycle()
        val px = IntArray(DW * DH)
        small.getPixels(px, 0, DW, 0, 0, DW, DH)
        small.recycle()
        var f = FloatArray(DW * DH) { ((px[it] shr 16) and 255) / 255f }
        f = ImageOps.blur(f, DW, DH, 1)
        return Result(photo, DepthMap(DW, DH, f))
    }

    // ---------------------------------------------------------------------------------------------
    private class Painter(val c: Canvas, val d: Canvas) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val dp = Paint(Paint.ANTI_ALIAS_FLAG)

        /** Fills [path] in colour and in depth (vertical depth gradient from [top] to [bottom]). */
        fun fill(path: Path, depthTop: Float, depthBottom: Float = depthTop, top: Float = 0f, bottom: Float = H.toFloat(), setup: (Paint) -> Unit) {
            paint.reset(); paint.isAntiAlias = true
            setup(paint)
            c.drawPath(path, paint)
            depthFill(path, depthTop, depthBottom, top, bottom)
        }

        fun depthFill(path: Path, depthTop: Float, depthBottom: Float = depthTop, top: Float = 0f, bottom: Float = H.toFloat()) {
            dp.reset(); dp.isAntiAlias = true
            if (depthTop == depthBottom) dp.color = gray(depthTop)
            else dp.shader = LinearGradient(0f, top, 0f, bottom, gray(depthTop), gray(depthBottom), Shader.TileMode.CLAMP)
            d.drawPath(path, dp)
        }

        fun colorOnly(setup: (Paint) -> Unit, draw: (Canvas, Paint) -> Unit) {
            paint.reset(); paint.isAntiAlias = true
            setup(paint)
            draw(c, paint)
        }
    }

    private fun gray(v: Float): Int { val g = (v.coerceIn(0f, 1f) * 255f).toInt(); return Color.rgb(g, g, g) }

    private fun lerpColor(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * k).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * k).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k).toInt(),
        )
    }

    private fun withAlpha(c: Int, a: Float) = Color.argb((a.coerceIn(0f, 1f) * 255).toInt(), Color.red(c), Color.green(c), Color.blue(c))

    private class Noise1(seed: Int) {
        private val v = FloatArray(512).also { val r = Random(seed); for (i in it.indices) it[i] = r.nextFloat() }
        fun at(x: Float): Float {
            val i = floor(x).toInt(); val t = x - i
            val a = v[i and 511]; val b = v[(i + 1) and 511]
            val s = t * t * (3 - 2 * t)
            return a + (b - a) * s
        }
        fun fbm(x: Float, oct: Int = 5, ridged: Boolean = false): Float {
            var sum = 0f; var amp = 0.5f; var f = 1f; var norm = 0f
            for (o in 0 until oct) {
                var n = at(x * f + o * 17.3f)
                if (ridged) n = 1f - abs(n * 2f - 1f)
                sum += n * amp; norm += amp; amp *= 0.5f; f *= 2.03f
            }
            return sum / norm
        }
    }

    private class Noise2(seed: Int) {
        private val perm = IntArray(512)
        private val vals = FloatArray(256)
        init {
            val r = Random(seed)
            val p = (0 until 256).shuffled(r)
            for (i in 0 until 512) perm[i] = p[i and 255]
            for (i in 0 until 256) vals[i] = r.nextFloat()
        }
        private fun h(x: Int, y: Int) = vals[perm[(perm[x and 255] + (y and 255)) and 511]]
        fun at(x: Float, y: Float): Float {
            val xi = floor(x).toInt(); val yi = floor(y).toInt()
            val tx = x - xi; val ty = y - yi
            val sx = tx * tx * (3 - 2 * tx); val sy = ty * ty * (3 - 2 * ty)
            val a = h(xi, yi); val b = h(xi + 1, yi); val c = h(xi, yi + 1); val d = h(xi + 1, yi + 1)
            val top = a + (b - a) * sx
            return top + ((c + (d - c) * sx) - top) * sy
        }
        fun fbm(x: Float, y: Float, oct: Int = 6): Float {
            var sum = 0f; var amp = 0.5f; var f = 1f; var norm = 0f
            for (o in 0 until oct) { sum += at(x * f + o * 5.1f, y * f - o * 3.7f) * amp; norm += amp; amp *= 0.5f; f *= 2.02f }
            return sum / norm
        }
    }

    private fun skyGradient(p: Painter, vararg stops: Pair<Float, Int>) {
        p.colorOnly({
            it.shader = LinearGradient(0f, 0f, 0f, H.toFloat(), stops.map { s -> s.second }.toIntArray(), stops.map { s -> s.first }.toFloatArray(), Shader.TileMode.CLAMP)
        }) { c, paint -> c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), paint) }
    }

    private fun glow(p: Painter, x: Float, y: Float, r: Float, color: Int, alpha: Float) {
        p.colorOnly({
            it.shader = RadialGradient(x, y, r, intArrayOf(withAlpha(color, alpha), withAlpha(color, alpha * 0.35f), withAlpha(color, 0f)), floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP)
        }) { c, paint -> c.drawCircle(x, y, r, paint) }
    }

    private fun ridgePath(n: Noise1, base: Float, amp: Float, freq: Float, ridged: Boolean, offset: Float): Path {
        val path = Path()
        path.moveTo(0f, H.toFloat())
        val steps = 220
        for (i in 0..steps) {
            val x = W * i / steps.toFloat()
            val y = base - amp * n.fbm(x / W * freq + offset, 6, ridged)
            path.lineTo(x, y)
        }
        path.lineTo(W.toFloat(), H.toFloat()); path.close()
        return path
    }

    // ---- scenes ---------------------------------------------------------------------------------

    private fun alpine(p: Painter) {
        skyGradient(p, 0f to Color.rgb(14, 22, 64), 0.22f to Color.rgb(62, 58, 128), 0.36f to Color.rgb(214, 128, 140), 0.46f to Color.rgb(255, 196, 160))
        glow(p, W * 0.66f, H * 0.33f, W * 0.95f, Color.rgb(255, 190, 150), 0.55f)
        glow(p, W * 0.66f, H * 0.33f, W * 0.2f, Color.rgb(255, 236, 205), 0.9f)
        p.colorOnly({ it.color = Color.rgb(255, 246, 228) }) { c, paint -> c.drawCircle(W * 0.66f, H * 0.33f, W * 0.07f, paint) }
        val r = Random(3)
        p.colorOnly({ it.maskFilter = BlurMaskFilter(36f, BlurMaskFilter.Blur.NORMAL) }) { c, paint ->
            repeat(8) {
                val cy = H * (0.08f + r.nextFloat() * 0.22f)
                paint.color = withAlpha(lerpColor(Color.rgb(150, 110, 190), Color.rgb(255, 170, 170), cy / (H * 0.3f)), 0.30f + r.nextFloat() * 0.2f)
                val cx = r.nextFloat() * W
                c.drawOval(RectF(cx - 280f, cy - 26f, cx + 280f, cy + 30f), paint)
            }
        }
        val n = Noise1(11)
        val haze = Color.rgb(240, 170, 165)
        val tops = intArrayOf(Color.rgb(196, 160, 205), Color.rgb(150, 120, 190), Color.rgb(104, 86, 160), Color.rgb(64, 56, 120), Color.rgb(34, 34, 80), Color.rgb(16, 20, 44))
        val layers = 6
        for (i in 0 until layers) {
            val t = i / (layers - 1f)
            val base = H * (0.56f + 0.075f * i + 0.02f * t * t)
            val amp = H * (0.19f - 0.022f * i)
            val path = ridgePath(n, base, amp, 2.0f + i * 0.7f, ridged = i < 3, offset = i * 13.7f)
            val top = tops[i]
            val bottom = lerpColor(top, Color.rgb(10, 12, 28), 0.45f)
            val depthTop = 0.10f + 0.68f * t
            p.fill(path, depthTop, depthTop + 0.08f, base - amp, base + H * 0.12f) {
                it.shader = LinearGradient(0f, base - amp, 0f, base + H * 0.16f, top, bottom, Shader.TileMode.CLAMP)
            }
            if (i < 3) { // snow caps glowing in the dawn light
                p.colorOnly({
                    it.shader = LinearGradient(0f, base - amp, 0f, base - amp * (0.55f - 0.1f * i), withAlpha(Color.rgb(255, 228, 220), 0.9f - 0.2f * i), withAlpha(Color.WHITE, 0f), Shader.TileMode.CLAMP)
                }) { c, paint -> c.drawPath(path, paint) }
            }
            p.colorOnly({
                it.shader = LinearGradient(0f, base - amp * 0.15f, 0f, base + H * 0.06f, withAlpha(haze, 0f), withAlpha(haze, 0.22f * (1f - t)), Shader.TileMode.CLAMP)
            }) { c, paint -> c.drawRect(0f, base - amp * 0.15f, W.toFloat(), base + H * 0.06f, paint) }
        }
        val tr = Random(5)
        for (k in 0 until 16) {
            val x = tr.nextFloat() * W
            val ground = H * (0.86f + tr.nextFloat() * 0.1f)
            val th = H * (0.12f + tr.nextFloat() * 0.14f)
            val tw = th * 0.32f
            val path = Path()
            val tiers = 5
            for (j in 0 until tiers) {
                val ty = ground - th * (j / tiers.toFloat())
                val w0 = tw * (1f - j / (tiers + 1f))
                path.moveTo(x - w0, ty); path.lineTo(x, ty - th * 0.36f); path.lineTo(x + w0, ty); path.close()
            }
            path.addRect(x - tw * 0.06f, ground - th * 0.05f, x + tw * 0.06f, ground + 30f, Path.Direction.CW)
            p.fill(path, 0.86f + 0.1f * ((ground - H * 0.86f) / (H * 0.1f))) { it.color = Color.rgb(8, 12, 24) }
        }
    }

    private fun space(p: Painter) {
        val nw = W / 4; val nh = H / 4
        val neb = Bitmap.createBitmap(nw, nh, Bitmap.Config.ARGB_8888)
        val nz = Noise2(21); val nz2 = Noise2(77)
        val px = IntArray(nw * nh)
        for (y in 0 until nh) for (x in 0 until nw) {
            val u = x / nw.toFloat(); val v = y / nh.toFloat()
            val warp = nz2.fbm(u * 2f, v * 2f, 4)
            val a = nz.fbm(u * 2.6f + warp * 1.4f, v * 2.6f - warp, 6)
            val b = nz2.fbm(u * 3.4f - warp, v * 3.1f + 4f, 5)
            val m = ((a - 0.42f) * 2.6f).coerceIn(0f, 1f)
            val t = ((b - 0.4f) * 2.2f).coerceIn(0f, 1f)
            val band = (1f - abs(v - 0.38f - 0.12f * sin(u * 3f)) * 2.4f).coerceIn(0f, 1f)
            val r = 6 + 170 * m * band + 30 * t * band
            val g = 8 + 40 * m * band + 120 * t * t * band
            val bl = 22 + 150 * m * band + 160 * t * band
            px[y * nw + x] = Color.rgb(min(255f, r).toInt(), min(255f, g).toInt(), min(255f, bl).toInt())
        }
        neb.setPixels(px, 0, nw, 0, 0, nw, nh)
        val big = Bitmap.createScaledBitmap(neb, W, H, true)
        p.c.drawBitmap(big, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        big.recycle(); neb.recycle()
        val r = Random(9)
        val sp = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(900) {
            val s = r.nextFloat().pow(6f) * 3.2f + 0.6f
            sp.color = withAlpha(lerpColor(Color.rgb(170, 200, 255), Color.rgb(255, 230, 200), r.nextFloat()), 0.4f + r.nextFloat() * 0.6f)
            p.c.drawCircle(r.nextFloat() * W, r.nextFloat() * H, s, sp)
        }
        p.depthFill(Path().apply { addRect(0f, 0f, W.toFloat(), H.toFloat(), Path.Direction.CW) }, 0.02f)
        sphere(p, W * 0.78f, H * 0.24f, W * 0.075f, Color.rgb(196, 190, 210), Color.rgb(30, 26, 50), 0.42f, 0.5f, -0.6f, -0.5f)
        val pcx = W * 0.36f; val pcy = H * 0.74f; val pr = W * 0.56f
        val ring = RectF(pcx - pr * 1.75f, pcy - pr * 0.42f, pcx + pr * 1.75f, pcy + pr * 0.42f)
        ringArc(p, ring, 180f, 180f, 0.62f)
        sphere(p, pcx, pcy, pr, Color.rgb(236, 150, 112), Color.rgb(40, 14, 40), 0.7f, 1.0f, 0.55f, -0.55f, bands = true)
        ringArc(p, ring, 0f, 180f, 1.0f)
    }

    private fun ringArc(p: Painter, oval: RectF, start: Float, sweep: Float, depth: Float) {
        val strokes = listOf(
            120f to withAlpha(Color.rgb(200, 150, 140), 0.18f),
            70f to withAlpha(Color.rgb(255, 214, 180), 0.5f),
            26f to withAlpha(Color.rgb(255, 240, 220), 0.7f),
        )
        for ((wdt, col) in strokes) {
            val path = Path().apply { addArc(oval, start, sweep) }
            p.paint.reset(); p.paint.isAntiAlias = true
            p.paint.style = Paint.Style.STROKE; p.paint.strokeWidth = wdt; p.paint.color = col
            p.c.drawPath(path, p.paint)
            p.dp.reset(); p.dp.isAntiAlias = true; p.dp.style = Paint.Style.STROKE; p.dp.strokeWidth = wdt * 0.8f; p.dp.color = gray(depth)
            if (wdt < 100f) p.d.drawPath(path, p.dp)
        }
    }

    /** Shaded sphere with an exact spherical depth (edge -> [dEdge], centre -> [dCentre]). */
    private fun sphere(p: Painter, cx: Float, cy: Float, r: Float, lit: Int, dark: Int, dEdge: Float, dCentre: Float, lx: Float, ly: Float, bands: Boolean = false) {
        val path = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        p.colorOnly({
            it.shader = RadialGradient(cx + lx * r * 0.6f, cy + ly * r * 0.6f, r * 1.5f, intArrayOf(lit, lerpColor(lit, dark, 0.55f), dark), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        }) { c, paint -> c.drawPath(path, paint) }
        if (bands) {
            val n = Noise1(4)
            p.c.save(); p.c.clipPath(path)
            val bp = Paint(Paint.ANTI_ALIAS_FLAG)
            var y = cy - r
            while (y < cy + r) {
                val h = 10f + n.at(y * 0.02f) * 40f
                bp.color = withAlpha(if (n.at(y * 0.05f + 3f) > 0.5f) Color.rgb(255, 210, 170) else Color.rgb(120, 40, 60), 0.16f)
                p.c.drawRect(cx - r, y, cx + r, y + h, bp)
                y += h
            }
            bp.color = Color.WHITE
            bp.shader = RadialGradient(cx + lx * r * 0.7f, cy + ly * r * 0.7f, r * 1.7f, intArrayOf(withAlpha(Color.BLACK, 0f), withAlpha(Color.BLACK, 0.1f), withAlpha(Color.BLACK, 0.88f)), floatArrayOf(0f, 0.38f, 0.95f), Shader.TileMode.CLAMP)
            p.c.drawCircle(cx, cy, r, bp)
            p.c.restore()
        }
        p.colorOnly({
            it.style = Paint.Style.STROKE; it.strokeWidth = r * 0.04f
            it.maskFilter = BlurMaskFilter(r * 0.05f, BlurMaskFilter.Blur.NORMAL)
            it.color = withAlpha(lerpColor(lit, Color.WHITE, 0.4f), 0.55f)
        }) { c, paint -> c.drawCircle(cx, cy, r * 0.995f, paint) }
        val steps = 48
        for (i in 0 until steps) {
            val t = i / steps.toFloat()
            val rr = r * (1f - t)
            val z = sqrt(1f - (1f - t) * (1f - t))
            p.dp.reset(); p.dp.isAntiAlias = true; p.dp.color = gray(dEdge + (dCentre - dEdge) * z)
            p.d.drawCircle(cx, cy, rr, p.dp)
        }
    }

    private fun neon(p: Painter) {
        skyGradient(p, 0f to Color.rgb(8, 4, 26), 0.35f to Color.rgb(44, 12, 84), 0.58f to Color.rgb(210, 50, 130), 0.66f to Color.rgb(255, 120, 120))
        glow(p, W * 0.3f, H * 0.2f, W * 0.35f, Color.rgb(255, 170, 220), 0.35f)
        p.colorOnly({ it.color = Color.rgb(255, 222, 236) }) { c, paint -> c.drawCircle(W * 0.3f, H * 0.2f, W * 0.09f, paint) }
        val r = Random(42)
        val layers = 4
        for (i in 0 until layers) {
            val t = i / (layers - 1f)
            val baseCol = lerpColor(Color.rgb(120, 50, 140), Color.rgb(10, 8, 22), t.pow(0.7f))
            val depth = 0.14f + 0.62f * t
            var x = -40f
            val ground = H * (0.66f + 0.1f * t)
            while (x < W + 40f) {
                val bw = (70f + r.nextFloat() * 150f) * (1f + t * 0.8f)
                val bh = H * (0.12f + r.nextFloat() * 0.28f) * (1f - t * 0.25f) + H * 0.06f * t
                val top = ground - bh
                val path = Path().apply {
                    addRect(x, top, x + bw, H.toFloat(), Path.Direction.CW)
                    if (r.nextFloat() < 0.35f) addRect(x + bw * 0.4f, top - bh * 0.12f, x + bw * 0.46f, top, Path.Direction.CW)
                }
                p.fill(path, depth, depth + 0.04f, top, H.toFloat()) {
                    it.shader = LinearGradient(0f, top, 0f, H.toFloat(), lerpColor(baseCol, Color.rgb(255, 120, 170), 0.18f * (1f - t)), baseCol, Shader.TileMode.CLAMP)
                }
                val wp = Paint()
                val cols = max(2, (bw / (14f + 10f * t)).toInt())
                val rows = (bh / (20f + 14f * t)).toInt()
                for (cx in 0 until cols) for (ry in 0 until rows) {
                    if (r.nextFloat() < 0.42f - 0.1f * t) {
                        wp.color = withAlpha(if (r.nextFloat() < 0.7f) Color.rgb(255, 210, 140) else Color.rgb(140, 230, 255), 0.35f + 0.5f * r.nextFloat() * (0.4f + t))
                        val wx = x + 6f + cx * (bw - 12f) / cols
                        val wy = top + 10f + ry * (bh - 20f) / max(1, rows)
                        p.c.drawRect(wx, wy, wx + (bw - 12f) / cols * 0.55f, wy + (12f + 8f * t) * 0.6f, wp)
                    }
                }
                if (t > 0.4f && r.nextFloat() < 0.5f) {
                    val nc = if (r.nextFloat() < 0.5f) Color.rgb(255, 60, 170) else Color.rgb(60, 230, 255)
                    val sy = top + bh * (0.15f + r.nextFloat() * 0.4f)
                    val vertical = r.nextFloat() < 0.5f
                    val rect = if (vertical) RectF(x + bw * 0.12f, sy, x + bw * 0.22f, sy + bh * 0.3f) else RectF(x + bw * 0.1f, sy, x + bw * 0.9f, sy + 22f)
                    p.colorOnly({ it.color = withAlpha(nc, 0.5f); it.maskFilter = BlurMaskFilter(28f, BlurMaskFilter.Blur.NORMAL) }) { c, paint -> c.drawRect(rect, paint) }
                    p.colorOnly({ it.color = lerpColor(nc, Color.WHITE, 0.55f) }) { c, paint -> c.drawRoundRect(rect, 8f, 8f, paint) }
                }
                x += bw + r.nextFloat() * 20f
            }
            p.colorOnly({
                it.shader = LinearGradient(0f, ground - H * 0.25f, 0f, ground + H * 0.05f, withAlpha(Color.rgb(255, 90, 150), 0f), withAlpha(Color.rgb(255, 90, 150), 0.22f * (1f - t)), Shader.TileMode.CLAMP)
            }) { c, paint -> c.drawRect(0f, ground - H * 0.25f, W.toFloat(), ground + H * 0.05f, paint) }
        }
        val rail = Path()
        rail.addRect(0f, H * 0.9f, W.toFloat(), H * 0.912f, Path.Direction.CW)
        var x = 20f
        while (x < W) { rail.addRect(x, H * 0.9f, x + 10f, H.toFloat(), Path.Direction.CW); x += 90f }
        rail.addRect(0f, H * 0.955f, W.toFloat(), H.toFloat(), Path.Direction.CW)
        p.fill(rail, 0.97f) { it.color = Color.rgb(6, 4, 12) }
        p.colorOnly({ it.color = withAlpha(Color.rgb(255, 120, 200), 0.6f) }) { c, paint -> c.drawRect(0f, H * 0.9f, W.toFloat(), H * 0.9025f, paint) }
    }

    private fun forest(p: Painter) {
        skyGradient(p, 0f to Color.rgb(240, 236, 196), 0.35f to Color.rgb(170, 196, 150), 0.7f to Color.rgb(70, 100, 80), 1f to Color.rgb(24, 40, 30))
        glow(p, W * 0.55f, H * 0.12f, W * 1.0f, Color.rgb(255, 245, 200), 0.6f)
        p.colorOnly({ it.maskFilter = BlurMaskFilter(30f, BlurMaskFilter.Blur.NORMAL) }) { c, paint ->
            val r = Random(8)
            repeat(7) {
                val x0 = W * (0.35f + r.nextFloat() * 0.35f)
                val spread = W * (0.05f + r.nextFloat() * 0.08f)
                val x1 = x0 + (r.nextFloat() - 0.3f) * W * 0.9f
                paint.shader = LinearGradient(0f, 0f, 0f, H * 0.95f, withAlpha(Color.rgb(255, 250, 215), 0.35f), withAlpha(Color.rgb(255, 250, 215), 0f), Shader.TileMode.CLAMP)
                c.drawPath(Path().apply { moveTo(x0 - spread * 0.3f, 0f); lineTo(x0 + spread * 0.3f, 0f); lineTo(x1 + spread, H * 0.95f); lineTo(x1 - spread, H * 0.95f); close() }, paint)
            }
        }
        val r = Random(12)
        val layers = 5
        val fog = Color.rgb(214, 222, 186)
        for (i in 0 until layers) {
            val t = i / (layers - 1f)
            val col = lerpColor(fog, Color.rgb(18, 22, 16), t.pow(0.75f))
            val depth = 0.12f + 0.72f * t
            val ground = H * (0.62f + 0.09f * i)
            val n = 3 + (6 - i)
            for (k in 0 until n) {
                val x = r.nextFloat() * W
                val wdt = W * (0.018f + 0.03f * t) * (0.7f + r.nextFloat() * 0.6f)
                val path = Path().apply {
                    moveTo(x - wdt * 0.42f, -10f); lineTo(x + wdt * 0.42f, -10f)
                    lineTo(x + wdt * 0.55f, ground - 20f); quadTo(x + wdt * 0.9f, ground, x + wdt * 1.3f, ground + 14f)
                    lineTo(x - wdt * 1.3f, ground + 14f); quadTo(x - wdt * 0.9f, ground, x - wdt * 0.55f, ground - 20f); close()
                }
                p.fill(path, depth) { it.shader = LinearGradient(x - wdt, 0f, x + wdt, 0f, lerpColor(col, fog, 0.12f), col, Shader.TileMode.CLAMP) }
                if (t > 0.5f && r.nextFloat() < 0.6f) {
                    p.colorOnly({ it.color = withAlpha(Color.rgb(255, 240, 190), 0.12f); it.maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.NORMAL) }) { c, paint ->
                        c.drawRect(x - wdt * 0.38f, 0f, x - wdt * 0.2f, ground - 30f, paint)
                    }
                }
            }
            if (t > 0.2f) { // canopy clusters at the top of the trees
                val cp = Path()
                repeat(5 + i * 2) {
                    val cx = r.nextFloat() * W; val cy = H * (r.nextFloat() * 0.16f) - 30f
                    val rr = W * (0.05f + 0.06f * t) * (0.7f + r.nextFloat() * 0.6f)
                    cp.addCircle(cx, cy, rr, Path.Direction.CW)
                }
                p.fill(cp, depth) { it.color = lerpColor(col, Color.rgb(30, 60, 30), 0.25f) }
            }
            val gp = Path().apply {
                moveTo(0f, ground + 4f)
                var xx = 0f
                while (xx <= W) { lineTo(xx, ground + sin(xx * 0.01f + i) * 10f); xx += 24f }
                lineTo(W.toFloat(), H.toFloat()); lineTo(0f, H.toFloat()); close()
            }
            p.fill(gp, depth, min(1f, depth + 0.12f), ground, ground + H * 0.15f) {
                it.shader = LinearGradient(0f, ground, 0f, ground + H * 0.15f, lerpColor(col, Color.rgb(90, 120, 60), 0.25f * (1f - t)), col, Shader.TileMode.CLAMP)
            }
            p.colorOnly({
                it.shader = LinearGradient(0f, ground - H * 0.2f, 0f, ground + 20f, withAlpha(fog, 0f), withAlpha(fog, 0.32f * (1f - t)), Shader.TileMode.CLAMP)
            }) { c, paint -> c.drawRect(0f, ground - H * 0.2f, W.toFloat(), ground + 20f, paint) }
        }
        for (k in 0 until 14) {
            val x = r.nextFloat() * W; val y = H * (0.94f + r.nextFloat() * 0.07f)
            val len = H * (0.06f + r.nextFloat() * 0.07f)
            for (j in -3..3) {
                val a = (-PI / 2 + j * 0.32f).toFloat()
                val ex = x + cos(a) * len; val ey = y + sin(a) * len
                val path = Path().apply { moveTo(x - 6f, y); quadTo((x + ex) / 2 - 18f, (y + ey) / 2, ex, ey); quadTo((x + ex) / 2 + 18f, (y + ey) / 2, x + 6f, y); close() }
                p.fill(path, 0.95f) { it.color = Color.rgb(12, 26, 14) }
            }
        }
    }

    private fun ocean(p: Painter) {
        val horizon = H * 0.56f
        skyGradient(p, 0f to Color.rgb(40, 30, 90), 0.25f to Color.rgb(140, 70, 140), 0.45f to Color.rgb(250, 130, 110), 0.56f to Color.rgb(255, 200, 140))
        glow(p, W * 0.5f, horizon - 40f, W * 0.8f, Color.rgb(255, 190, 130), 0.6f)
        p.colorOnly({ it.color = Color.rgb(255, 236, 200) }) { c, paint -> c.drawCircle(W * 0.5f, horizon - 30f, W * 0.1f, paint) }
        val r = Random(31)
        p.colorOnly({ it.maskFilter = BlurMaskFilter(22f, BlurMaskFilter.Blur.NORMAL) }) { c, paint ->
            repeat(10) {
                val cy = H * (0.1f + r.nextFloat() * 0.33f); val cx = r.nextFloat() * W
                paint.color = withAlpha(lerpColor(Color.rgb(110, 60, 120), Color.rgb(255, 160, 130), cy / horizon), 0.55f)
                c.drawOval(RectF(cx - 220f - r.nextFloat() * 120f, cy - 18f, cx + 220f, cy + 22f), paint)
            }
        }
        val sea = Path().apply { addRect(0f, horizon, W.toFloat(), H.toFloat(), Path.Direction.CW) }
        p.fill(sea, 0.06f, 0.92f, horizon, H.toFloat()) {
            it.shader = LinearGradient(0f, horizon, 0f, H.toFloat(), intArrayOf(Color.rgb(250, 160, 130), Color.rgb(110, 60, 110), Color.rgb(20, 20, 50)), floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP)
        }
        val wp = Paint(Paint.ANTI_ALIAS_FLAG)
        var y = horizon + 4f
        while (y < H) {
            val t = (y - horizon) / (H - horizon)
            val spread = W * (0.06f + 0.4f * t)
            repeat(3 + (t * 8).toInt()) {
                val x = W * 0.5f + (r.nextFloat() - 0.5f) * 2f * spread
                val len = 10f + 90f * t * r.nextFloat()
                wp.color = withAlpha(Color.rgb(255, 230, 190), (0.65f - 0.4f * t) * r.nextFloat())
                wp.strokeWidth = 1.5f + 3f * t
                p.c.drawLine(x - len, y, x + len, y, wp)
            }
            wp.color = withAlpha(Color.rgb(255, 170, 160), 0.08f)
            p.c.drawLine(0f, y, W.toFloat(), y, wp)
            y += 6f + 30f * t * t
        }
        val n = Noise1(17)
        val isl = Path().apply {
            moveTo(0f, horizon + 2f)
            for (i in 0..120) {
                val x = W * i / 120f
                val h = max(0f, n.fbm(x / W * 3f, 4) - 0.55f) * H * 0.12f
                lineTo(x, horizon + 2f - h)
            }
            lineTo(W.toFloat(), horizon + 4f); lineTo(0f, horizon + 4f); close()
        }
        p.fill(isl, 0.08f) { it.color = Color.rgb(120, 60, 100) }
        val cliff = Path().apply {
            moveTo(W * 0.58f, H.toFloat())
            cubicTo(W * 0.62f, H * 0.86f, W * 0.7f, H * 0.8f, W * 0.82f, H * 0.78f)
            cubicTo(W * 0.92f, H * 0.765f, W * 1.0f, H * 0.77f, W * 1.05f, H * 0.76f)
            lineTo(W * 1.05f, H.toFloat()); close()
        }
        p.fill(cliff, 0.84f, 0.98f, H * 0.76f, H.toFloat()) { it.shader = LinearGradient(W * 0.6f, 0f, W.toFloat(), 0f, Color.rgb(46, 20, 40), Color.rgb(14, 8, 18), Shader.TileMode.CLAMP) }
        p.colorOnly({ it.style = Paint.Style.STROKE; it.strokeWidth = 5f; it.color = withAlpha(Color.rgb(255, 170, 130), 0.55f) }) { c, paint ->
            c.drawPath(Path().apply { moveTo(W * 0.6f, H * 0.95f); cubicTo(W * 0.62f, H * 0.86f, W * 0.7f, H * 0.8f, W * 0.82f, H * 0.78f) }, paint)
        }
        val trunk = Path().apply {
            moveTo(W * 0.80f, H * 0.785f); quadTo(W * 0.74f, H * 0.62f, W * 0.62f, H * 0.5f)
            lineTo(W * 0.635f, H * 0.497f); quadTo(W * 0.765f, H * 0.62f, W * 0.83f, H * 0.785f); close()
        }
        p.fill(trunk, 0.9f) { it.color = Color.rgb(18, 10, 20) }
        val crownX = W * 0.627f; val crownY = H * 0.497f
        for (j in 0 until 9) {
            val a = (j / 9f * 2 * PI).toFloat() + 0.3f
            val len = W * (0.2f + 0.06f * sin(j * 1.7f))
            val ex = crownX + cos(a) * len; val ey = crownY + sin(a) * len * 0.55f + len * 0.25f
            val mx = (crownX + ex) / 2; val my = min(crownY, ey) - len * 0.18f
            val frond = Path().apply { moveTo(crownX, crownY); quadTo(mx, my - 14f, ex, ey); quadTo(mx, my + 16f, crownX, crownY + 6f); close() }
            p.fill(frond, 0.91f) { it.color = Color.rgb(16, 9, 18) }
        }
    }

    private fun dunes(p: Painter) {
        skyGradient(p, 0f to Color.rgb(28, 56, 120), 0.3f to Color.rgb(90, 130, 190), 0.48f to Color.rgb(250, 190, 140), 0.55f to Color.rgb(255, 220, 170))
        glow(p, W * 0.28f, H * 0.47f, W * 0.7f, Color.rgb(255, 210, 150), 0.6f)
        p.colorOnly({ it.color = Color.rgb(255, 244, 215) }) { c, paint -> c.drawCircle(W * 0.28f, H * 0.47f, W * 0.075f, paint) }
        val n = Noise1(23)
        val layers = 6
        for (i in 0 until layers) {
            val t = i / (layers - 1f)
            val base = H * (0.52f + 0.085f * i)
            val amp = H * (0.035f + 0.045f * t)
            val path = Path()
            path.moveTo(0f, H.toFloat())
            val crest = Path()
            for (s in 0..200) {
                val x = W * s / 200f
                val v = n.fbm(x / W * (1.4f + i * 0.3f) + i * 9.1f, 3)
                val y = base - amp * (v * 1.7f).pow(1.4f)
                path.lineTo(x, y)
                if (s == 0) crest.moveTo(x, y) else crest.lineTo(x, y)
            }
            path.lineTo(W.toFloat(), H.toFloat()); path.close()
            val lit = lerpColor(Color.rgb(250, 200, 150), Color.rgb(236, 140, 70), t)
            val shade = lerpColor(Color.rgb(210, 150, 130), Color.rgb(120, 50, 30), t)
            val depthTop = 0.1f + 0.7f * t
            p.fill(path, depthTop, depthTop + 0.1f, base - amp, base + H * 0.1f) {
                it.shader = LinearGradient(0f, base - amp * 2f, 0f, base + H * 0.1f, lit, shade, Shader.TileMode.CLAMP)
            }
            p.colorOnly({ it.style = Paint.Style.STROKE; it.strokeWidth = 2f + 3f * t; it.maskFilter = BlurMaskFilter(3f, BlurMaskFilter.Blur.NORMAL); it.color = withAlpha(Color.rgb(255, 238, 205), 0.35f) }) { c, paint -> c.drawPath(crest, paint) }
            if (i >= 4) {
                val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = withAlpha(Color.rgb(120, 50, 30), 0.25f) }
                p.c.save(); p.c.clipPath(path)
                var yy = base - amp + 30f
                while (yy < H) {
                    val rip = Path().apply { moveTo(0f, yy); var x = 0f; while (x <= W) { lineTo(x, yy + sin(x * 0.02f + yy) * 8f); x += 20f } }
                    p.c.drawPath(rip, rp)
                    yy += 26f + (yy - base).coerceAtLeast(0f) * 0.05f
                }
                p.c.restore()
            }
            if (i == 2) { // a lone acacia on a mid dune
                val tx = W * 0.74f; val ty = base - amp * 0.4f
                val tree = Path().apply {
                    moveTo(tx - 8f, ty + 10f); lineTo(tx - 4f, ty - 120f); lineTo(tx - 60f, ty - 190f); lineTo(tx - 52f, ty - 196f); lineTo(tx, ty - 140f)
                    lineTo(tx + 50f, ty - 200f); lineTo(tx + 58f, ty - 194f); lineTo(tx + 8f, ty - 120f); lineTo(tx + 10f, ty + 10f); close()
                    addOval(RectF(tx - 160f, ty - 250f, tx + 150f, ty - 185f), Path.Direction.CW)
                }
                p.fill(tree, depthTop + 0.04f) { it.color = Color.rgb(60, 26, 20) }
            }
        }
    }
}
