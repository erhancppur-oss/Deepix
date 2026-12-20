package com.maximasoft.deepix.depth

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Small, allocation-light float image helpers (row-major, w x h). */
object ImageOps {

    /** Mean filter of radius r with clamped borders (O(n), separable prefix sums). */
    fun boxBlur(src: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        if (r <= 0) return src.copyOf()
        val tmp = FloatArray(w * h)
        val out = FloatArray(w * h)
        val pre = DoubleArray(max(w, h) + 1)
        for (y in 0 until h) {
            val o = y * w
            pre[0] = 0.0
            for (x in 0 until w) pre[x + 1] = pre[x] + src[o + x]
            for (x in 0 until w) {
                val a = max(0, x - r); val b = min(w, x + r + 1)
                tmp[o + x] = ((pre[b] - pre[a]) / (b - a)).toFloat()
            }
        }
        for (x in 0 until w) {
            pre[0] = 0.0
            for (y in 0 until h) pre[y + 1] = pre[y] + tmp[y * w + x]
            for (y in 0 until h) {
                val a = max(0, y - r); val b = min(h, y + r + 1)
                out[y * w + x] = ((pre[b] - pre[a]) / (b - a)).toFloat()
            }
        }
        return out
    }

    /** Three box passes ~ Gaussian. */
    fun blur(src: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        if (r <= 0) return src.copyOf()
        val r1 = max(1, (r * 0.58f).toInt())
        return boxBlur(boxBlur(boxBlur(src, w, h, r1), w, h, r1), w, h, r1)
    }

    /** He et al. guided filter: smooths p while following the edges of guide i. */
    fun guided(i: FloatArray, p: FloatArray, w: Int, h: Int, r: Int, eps: Float): FloatArray {
        val n = w * h
        val ip = FloatArray(n); val ii = FloatArray(n)
        for (k in 0 until n) { ip[k] = i[k] * p[k]; ii[k] = i[k] * i[k] }
        val mI = boxBlur(i, w, h, r); val mP = boxBlur(p, w, h, r)
        val mIp = boxBlur(ip, w, h, r); val mII = boxBlur(ii, w, h, r)
        val a = FloatArray(n); val b = FloatArray(n)
        for (k in 0 until n) {
            val v = mII[k] - mI[k] * mI[k]
            val c = mIp[k] - mI[k] * mP[k]
            a[k] = c / (v + eps)
            b[k] = mP[k] - a[k] * mI[k]
        }
        val mA = boxBlur(a, w, h, r); val mB = boxBlur(b, w, h, r)
        val q = FloatArray(n)
        for (k in 0 until n) q[k] = mA[k] * i[k] + mB[k]
        return q
    }

    /** Grey-scale dilation (max filter), separable square window. */
    fun maxFilter(src: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        if (r <= 0) return src.copyOf()
        val tmp = FloatArray(w * h); val out = FloatArray(w * h)
        for (y in 0 until h) {
            val o = y * w
            for (x in 0 until w) {
                var m = src[o + x]
                for (k in max(0, x - r)..min(w - 1, x + r)) if (src[o + k] > m) m = src[o + k]
                tmp[o + x] = m
            }
        }
        for (y in 0 until h) for (x in 0 until w) {
            var m = tmp[y * w + x]
            for (k in max(0, y - r)..min(h - 1, y + r)) if (tmp[k * w + x] > m) m = tmp[k * w + x]
            out[y * w + x] = m
        }
        return out
    }

    /** Chamfer (3-4) distance from every inside pixel (mask > 0.5) to the nearest outside pixel, in pixels. */
    fun distanceInside(mask: FloatArray, w: Int, h: Int): FloatArray {
        val inf = 1e9f
        val d = FloatArray(w * h) { if (mask[it] > 0.5f) inf else 0f }
        fun at(x: Int, y: Int) = if (x < 0 || y < 0 || x >= w || y >= h) 0f else d[y * w + x]
        for (y in 0 until h) for (x in 0 until w) {
            val k = y * w + x
            if (d[k] == 0f) continue
            var v = d[k]
            v = min(v, at(x - 1, y) + 3f); v = min(v, at(x, y - 1) + 3f)
            v = min(v, at(x - 1, y - 1) + 4f); v = min(v, at(x + 1, y - 1) + 4f)
            d[k] = v
        }
        for (y in h - 1 downTo 0) for (x in w - 1 downTo 0) {
            val k = y * w + x
            if (d[k] == 0f) continue
            var v = d[k]
            v = min(v, at(x + 1, y) + 3f); v = min(v, at(x, y + 1) + 3f)
            v = min(v, at(x + 1, y + 1) + 4f); v = min(v, at(x - 1, y + 1) + 4f)
            d[k] = v
        }
        for (k in d.indices) d[k] /= 3f
        return d
    }

    fun resize(src: FloatArray, sw: Int, sh: Int, dw: Int, dh: Int): FloatArray {
        val out = FloatArray(dw * dh)
        val fx = sw.toFloat() / dw; val fy = sh.toFloat() / dh
        for (y in 0 until dh) {
            val sy = ((y + 0.5f) * fy - 0.5f).coerceIn(0f, (sh - 1).toFloat())
            val y0 = sy.toInt(); val y1 = min(sh - 1, y0 + 1); val ty = sy - y0
            for (x in 0 until dw) {
                val sx = ((x + 0.5f) * fx - 0.5f).coerceIn(0f, (sw - 1).toFloat())
                val x0 = sx.toInt(); val x1 = min(sw - 1, x0 + 1); val tx = sx - x0
                val a = src[y0 * sw + x0] + (src[y0 * sw + x1] - src[y0 * sw + x0]) * tx
                val b = src[y1 * sw + x0] + (src[y1 * sw + x1] - src[y1 * sw + x0]) * tx
                out[y * dw + x] = a + (b - a) * ty
            }
        }
        return out
    }

    fun percentile(src: FloatArray, p: Float): Float {
        val step = max(1, src.size / 20000)
        val s = FloatArray((src.size + step - 1) / step) { src[min(src.size - 1, it * step)] }
        s.sort()
        return s[((s.size - 1) * p).toInt().coerceIn(0, s.size - 1)]
    }

    class Rgb(val w: Int, val h: Int, val r: FloatArray, val g: FloatArray, val b: FloatArray) {
        val lum = FloatArray(w * h) { 0.299f * r[it] + 0.587f * g[it] + 0.114f * b[it] }
        val sat = FloatArray(w * h) {
            val mx = max(r[it], max(g[it], b[it])); val mn = min(r[it], min(g[it], b[it]))
            if (mx <= 1e-4f) 0f else (mx - mn) / mx
        }
    }

    fun rgb(bmp: Bitmap): Rgb {
        val w = bmp.width; val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val r = FloatArray(w * h); val g = FloatArray(w * h); val b = FloatArray(w * h)
        for (k in px.indices) {
            val c = px[k]
            r[k] = ((c shr 16) and 255) / 255f; g[k] = ((c shr 8) and 255) / 255f; b[k] = (c and 255) / 255f
        }
        return Rgb(w, h, r, g, b)
    }

    fun smoothstep(e0: Float, e1: Float, x: Float): Float {
        val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun sobel(l: FloatArray, w: Int, h: Int): FloatArray {
        val out = FloatArray(w * h)
        for (y in 1 until h - 1) for (x in 1 until w - 1) {
            val k = y * w + x
            val gx = (l[k - w + 1] + 2 * l[k + 1] + l[k + w + 1]) - (l[k - w - 1] + 2 * l[k - 1] + l[k + w - 1])
            val gy = (l[k + w - 1] + 2 * l[k + w] + l[k + w + 1]) - (l[k - w - 1] + 2 * l[k - w] + l[k - w + 1])
            out[k] = sqrt(gx * gx + gy * gy) * 0.25f
        }
        return out
    }
}
