package com.maximasoft.deepix.render

import com.maximasoft.deepix.data.Effects
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Atmosphere particles that live inside the photo's 3D space: each has a depth, moves with the
 * same parallax as the picture and hides behind nearer surfaces (snow falls behind a person,
 * stars only show in the sky).
 */
class Particles {
    private class P {
        var x = 0f; var y = 0f; var z = 0f
        var vx = 0f; var vy = 0f
        var size = 0f; var rot = 0f; var vr = 0f
        var phase = 0f; var life = 0f
        var r = 1f; var g = 1f; var b = 1f; var a = 1f
    }

    private val rnd = Random(7)
    private var list = ArrayList<P>()
    var effect: String = Effects.NONE
        private set
    private var density = 0.5f
    private var time = 0f

    val count get() = list.size

    fun configure(effect: String, density: Float) {
        if (effect == this.effect && abs(density - this.density) < 0.01f && list.isNotEmpty()) return
        val changed = effect != this.effect
        this.effect = effect; this.density = density
        val n = when (effect) {
            Effects.SNOW -> 70 + (density * 230).toInt()
            Effects.DUST -> 30 + (density * 110).toInt()
            Effects.RAIN -> 80 + (density * 260).toInt()
            Effects.FIREFLIES -> 10 + (density * 40).toInt()
            Effects.BOKEH -> 6 + (density * 20).toInt()
            Effects.PETALS -> 14 + (density * 50).toInt()
            Effects.STARS -> 80 + (density * 220).toInt()
            Effects.EMBERS -> 20 + (density * 90).toInt()
            Effects.BUBBLES -> 10 + (density * 40).toInt()
            else -> 0
        }
        if (changed) list = ArrayList()
        while (list.size > n) list.removeAt(list.size - 1)
        while (list.size < n) list.add(P().also { spawn(it, initial = true) })
    }

    private fun f(a: Float, b: Float) = a + rnd.nextFloat() * (b - a)

    private fun spawn(p: P, initial: Boolean) {
        p.phase = f(0f, 2f * PI.toFloat()); p.rot = f(0f, 6.28f); p.vr = 0f; p.life = 0f
        p.r = 1f; p.g = 1f; p.b = 1f
        when (effect) {
            Effects.SNOW -> {
                p.z = f(0.0f, 1f)
                p.x = f(-0.1f, 1.1f); p.y = if (initial) f(-0.1f, 1.1f) else f(-0.15f, -0.02f)
                p.size = (0.0035f + 0.012f * p.z * p.z) * f(0.7f, 1.2f)
                p.vy = 0.035f + 0.11f * p.z; p.vx = f(-0.01f, 0.01f)
                p.a = 0.55f + 0.4f * p.z
            }
            Effects.DUST -> {
                p.z = f(0.15f, 1f)
                p.x = f(0f, 1f); p.y = f(0f, 1f)
                p.size = 0.0022f + 0.006f * p.z
                p.vx = f(-0.008f, 0.008f); p.vy = f(-0.012f, 0.004f)
                p.r = 1f; p.g = 0.9f; p.b = 0.68f; p.a = 0.6f
            }
            Effects.RAIN -> {
                p.z = f(0.0f, 1f)
                p.x = f(-0.2f, 1.1f); p.y = if (initial) f(-0.1f, 1.1f) else f(-0.25f, -0.05f)
                p.size = 0.0012f + 0.0022f * p.z
                p.vy = 1.0f + 1.2f * p.z; p.vx = 0.18f
                p.r = 0.8f; p.g = 0.88f; p.b = 1f; p.a = 0.25f + 0.35f * p.z
            }
            Effects.FIREFLIES -> {
                p.z = f(0.25f, 0.95f)
                p.x = f(0f, 1f); p.y = f(0.2f, 1f)
                p.size = 0.01f + 0.02f * p.z
                p.r = 0.85f; p.g = 1f; p.b = 0.45f; p.a = 0.9f
            }
            Effects.BOKEH -> {
                p.z = f(0.8f, 1f)
                p.x = f(0f, 1f); p.y = if (initial) f(0f, 1.1f) else 1.15f
                p.size = f(0.03f, 0.085f)
                p.vy = -f(0.006f, 0.02f); p.vx = f(-0.006f, 0.006f)
                val warm = rnd.nextFloat() < 0.6f
                if (warm) { p.r = 1f; p.g = f(0.6f, 0.85f); p.b = f(0.35f, 0.6f) } else { p.r = f(0.5f, 0.8f); p.g = f(0.7f, 0.9f); p.b = 1f }
                p.a = f(0.10f, 0.22f)
            }
            Effects.PETALS -> {
                p.z = f(0.1f, 1f)
                p.x = f(-0.1f, 1.1f); p.y = if (initial) f(-0.1f, 1.1f) else f(-0.15f, -0.03f)
                p.size = 0.007f + 0.014f * p.z
                p.vy = 0.05f + 0.09f * p.z; p.vx = f(0.01f, 0.05f); p.vr = f(-2f, 2f)
                p.r = 1f; p.g = f(0.68f, 0.82f); p.b = f(0.78f, 0.9f); p.a = 0.85f
            }
            Effects.STARS -> {
                p.z = f(0.0f, 0.04f)
                p.x = f(0f, 1f); p.y = f(0f, 1f) * f(0.3f, 1f)
                val big = rnd.nextFloat() < 0.08f
                p.size = if (big) f(0.012f, 0.02f) else f(0.0025f, 0.006f)
                p.b = 1f; p.g = f(0.9f, 1f); p.r = f(0.8f, 1f)
                p.a = if (big) 0.9f else f(0.4f, 0.9f)
            }
            Effects.EMBERS -> {
                p.z = f(0.2f, 1f)
                p.x = f(0f, 1f); p.y = if (initial) f(0f, 1.1f) else f(1.02f, 1.12f)
                p.size = 0.003f + 0.006f * p.z
                p.vy = -(0.05f + 0.12f * p.z); p.vx = f(-0.02f, 0.02f)
                p.r = 1f; p.g = f(0.45f, 0.7f); p.b = 0.15f; p.a = 0.9f
            }
            Effects.BUBBLES -> {
                p.z = f(0.2f, 1f)
                p.x = f(0f, 1f); p.y = if (initial) f(0f, 1.1f) else f(1.03f, 1.15f)
                p.size = 0.008f + 0.022f * p.z
                p.vy = -(0.04f + 0.08f * p.z)
                p.r = 0.85f; p.g = 0.95f; p.b = 1f; p.a = 0.55f
            }
        }
    }

    fun update(dt: Float) {
        time += dt
        for (p in list) {
            p.life += dt
            when (effect) {
                Effects.SNOW -> {
                    p.x += (p.vx + sin(time * 0.8f + p.phase) * 0.012f * (0.4f + p.z)) * dt
                    p.y += p.vy * dt
                    if (p.y > 1.1f) spawn(p, false)
                }
                Effects.DUST -> {
                    p.x += (p.vx + sin(time * 0.3f + p.phase) * 0.004f) * dt
                    p.y += (p.vy + cos(time * 0.27f + p.phase) * 0.004f) * dt
                    if (p.x < -0.05f) p.x = 1.05f; if (p.x > 1.05f) p.x = -0.05f
                    if (p.y < -0.05f) p.y = 1.05f; if (p.y > 1.05f) p.y = -0.05f
                }
                Effects.RAIN -> {
                    p.x += p.vx * p.vy * 0.15f * dt; p.y += p.vy * dt
                    if (p.y > 1.15f) spawn(p, false)
                }
                Effects.FIREFLIES -> {
                    val t = time * 0.35f + p.phase
                    p.x += (sin(t * 1.3f) * 0.03f + cos(t * 0.7f + 1f) * 0.02f) * dt
                    p.y += (cos(t * 1.1f) * 0.025f + sin(t * 0.5f) * 0.015f) * dt
                    p.x = p.x.coerceIn(-0.05f, 1.05f); p.y = p.y.coerceIn(0.05f, 1.05f)
                }
                Effects.BOKEH -> {
                    p.x += p.vx * dt; p.y += p.vy * dt
                    if (p.y < -0.12f) spawn(p, false)
                }
                Effects.PETALS -> {
                    p.x += (p.vx + sin(time * 1.4f + p.phase) * 0.03f) * dt
                    p.y += (p.vy + cos(time * 2.1f + p.phase) * 0.02f) * dt
                    p.rot += p.vr * dt
                    if (p.y > 1.12f || p.x > 1.15f) spawn(p, false)
                }
                Effects.STARS -> Unit
                Effects.EMBERS -> {
                    p.x += (p.vx + sin(time * 2f + p.phase) * 0.02f) * dt
                    p.y += p.vy * dt
                    if (p.y < -0.05f) spawn(p, false)
                }
                Effects.BUBBLES -> {
                    p.x += sin(time * 2.2f + p.phase) * 0.02f * dt
                    p.y += p.vy * dt
                    if (p.y < -0.06f) spawn(p, false)
                }
            }
        }
    }

    /**
     * Writes quads (4 vertices x 12 floats) into [out]. Positions are in clip space, already moved by
     * the parallax shift [sx],[sy] (screen fraction per unit depth difference) around [focus].
     */
    fun fill(out: FloatArray, aspect: Float, sx: Float, sy: Float, focus: Float): Int {
        var o = 0
        var n = 0
        for (p in list) {
            if (o + 48 > out.size) break
            var alpha = p.a
            var shape = 0f
            var w = p.size; var h = p.size   // half sizes in screen-width units
            var ux = 1f; var uy = 0f          // direction of the quad's first axis (pixel space)
            when (effect) {
                Effects.DUST -> alpha *= 0.55f + 0.45f * sin(time * 1.7f + p.phase * 3f)
                Effects.RAIN -> {
                    shape = 2f
                    val mx = p.vx * p.vy * 0.15f * aspect; val my = p.vy
                    val l = sqrt(mx * mx + my * my)
                    ux = my / l; uy = -mx / l
                    h = (0.03f + 0.05f * p.z) * 0.5f
                }
                Effects.FIREFLIES -> { shape = 1f; alpha *= (0.5f + 0.5f * sin(time * 2.4f + p.phase * 5f)).let { it * it } }
                Effects.BOKEH -> shape = 3f
                Effects.PETALS -> { shape = 4f; ux = cos(p.rot); uy = sin(p.rot); h = p.size * (0.6f + 0.4f * abs(sin(p.rot * 0.7f))) }
                Effects.STARS -> { shape = 6f; alpha *= 0.55f + 0.45f * sin(time * (1f + p.phase) + p.phase * 7f) }
                Effects.EMBERS -> { shape = 1f; alpha *= 0.6f + 0.4f * sin(time * 9f + p.phase * 4f) }
                Effects.BUBBLES -> shape = 5f
            }
            if (alpha <= 0.01f) continue
            val cx = p.x + sx * (p.z - focus)
            val cy = p.y + sy * (p.z - focus)
            if (cx < -0.2f || cx > 1.2f || cy < -0.2f || cy > 1.2f) continue
            // axes: a = (ux,uy)*w, b = (-uy,ux)*h in pixel-proportional units; y converted to height units
            val ax = ux * w; val ay = uy * w * aspect
            val bx = -uy * h; val by = ux * h * aspect
            for (c in 0 until 4) {
                val kx = if (c == 0 || c == 3) -1f else 1f
                val ky = if (c < 2) -1f else 1f
                val px = cx + ax * kx + bx * ky
                val py = cy + ay * kx + by * ky
                out[o++] = px * 2f - 1f; out[o++] = 1f - py * 2f
                out[o++] = kx; out[o++] = ky
                out[o++] = cx; out[o++] = cy; out[o++] = p.z
                out[o++] = p.r; out[o++] = p.g; out[o++] = p.b; out[o++] = alpha
                out[o++] = shape
            }
            n++
        }
        return n
    }

    companion object {
        const val MAX = 420
        fun dist(a: Float, b: Float) = sqrt(a * a + b * b)
    }
}
