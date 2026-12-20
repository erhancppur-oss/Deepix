package com.maximasoft.deepix.depth

import android.graphics.Bitmap
import com.maximasoft.deepix.data.DepthMap
import com.maximasoft.deepix.depth.ImageOps.smoothstep
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Builds a depth map from a single photo, fully on the device.
 *
 * The scene is sculpted from several cues that photographers' eyes use:
 *  - sky: bright/blue/flat regions connected to the top edge are infinitely far;
 *  - ground plane: below the horizon things come closer towards the bottom edge;
 *  - focus: sharp regions are nearer than defocused (bokeh) ones when the photo has both;
 *  - aerial perspective: hazy, low-contrast, bluish areas recede;
 *  - subjects: people, pets and objects (ML Kit) stand up from the ground where they touch it
 *    and get a rounded, volumetric body from their distance-to-edge.
 * The result is smoothed edge-aware with a guided filter and its foreground is slightly dilated,
 * which keeps silhouettes crisp and free of tearing when the layers move.
 */
object DepthEstimator {

    fun interface Progress { fun step(stage: Int) }

    /** [big] is the output resolution (long side <= 1024); [subjects] are masks at that resolution. */
    fun estimate(big: Bitmap, subjects: List<FloatArray>?, progress: Progress? = null): DepthMap {
        val bw = big.width; val bh = big.height
        // ---- analysis at low resolution -------------------------------------------------------
        val s = 320f / max(bw, bh)
        val small = Bitmap.createScaledBitmap(big, max(8, (bw * s).roundToInt()), max(8, (bh * s).roundToInt()), true)
        val sw = small.width; val sh = small.height
        val img = ImageOps.rgb(small)
        if (small != big) small.recycle()
        val lumBlur = ImageOps.blur(img.lum, sw, sh, 1)
        val grad = ImageOps.blur(ImageOps.sobel(lumBlur, sw, sh), sw, sh, 1)

        // Sky: grown down from the top edge through flat, smoothly changing colour (any hue: blue
        // day, orange dusk, dark night). The median stopping row of the columns is the horizon.
        val sky = FloatArray(sw * sh)
        val horizonCols = IntArray(sw)
        var skyCols = 0
        val limit = sh
        for (x in 0 until sw) {
            var y = 0; var miss = 0; var last = -1
            var rr = img.r[x]; var rg = img.g[x]; var rb = img.b[x]       // slowly-updated sky colour
            var pr = rr; var pg = rg; var pb = rb                         // last accepted sky pixel
            while (y < limit) {
                val k = y * sw + x
                val r = img.r[k]; val g = img.g[k]; val b = img.b[k]
                val flat = grad[k] < 0.035f
                val dPrev = kotlin.math.abs(r - pr) + kotlin.math.abs(g - pg) + kotlin.math.abs(b - pb)
                val dRef = kotlin.math.abs(r - rr) + kotlin.math.abs(g - rg) + kotlin.math.abs(b - rb)
                if (flat && dPrev < 0.09f && dRef < 0.35f) {
                    sky[k] = 1f; last = y; miss = 0
                    pr = r; pg = g; pb = b
                    rr += (r - rr) * 0.08f; rg += (g - rg) * 0.08f; rb += (b - rb) * 0.08f
                } else if (y > 0 && last == y - 1 + miss && img.lum[k] > 0.85f && img.sat[k] < 0.35f && y < sh * 0.8f) {
                    sky[k] = 1f; miss = 0; last = y        // sun / glare: passable, keeps the reference colour
                } else if (++miss > 2) break
                y++
            }
            horizonCols[x] = last + 1
            if (last > sh * 0.06f) skyCols++
        }
        val hasSky = skyCols > sw * 0.3f
        val horizon = if (hasSky) {
            val v = horizonCols.filter { it > sh * 0.06f }.sorted()
            (v[v.size / 2].toFloat() / sh).coerceIn(0.1f, 0.8f)
        } else 0.32f
        if (hasSky) {
            // fill holes (sun discs, birds, thin clouds) above the horizon
            val gb = ImageOps.blur(grad, sw, sh, 2)
            val hRow = (horizon * sh).toInt() - (sh * 0.02f).toInt()
            for (y in 0 until max(0, hRow)) for (x in 0 until sw) if (gb[y * sw + x] < 0.06f) sky[y * sw + x] = 1f
            // close gaps inside the sky that are bright (sun, glare) or sky-coloured
            for (y in 0 until max(0, hRow)) {
                var x = 0
                while (x < sw) {
                    if (sky[y * sw + x] == 0f && x > 0 && sky[y * sw + x - 1] == 1f) {
                        var e = x
                        while (e < sw && sky[y * sw + e] == 0f) e++
                        if (e < sw && e - x < sw * 0.35f) {
                            val l = y * sw + x - 1; val rr = y * sw + e
                            var ok = true
                            for (k in x until e) {
                                val i = y * sw + k
                                val bright = img.lum[i] > 0.6f
                                val dl = kotlin.math.abs(img.r[i] - (img.r[l] + img.r[rr]) / 2) + kotlin.math.abs(img.g[i] - (img.g[l] + img.g[rr]) / 2) + kotlin.math.abs(img.b[i] - (img.b[l] + img.b[rr]) / 2)
                                if (!bright && dl > 0.18f) { ok = false; break }
                            }
                            if (ok) for (k in x until e) sky[y * sw + k] = 1f
                        }
                        x = e
                    } else x++
                }
            }
        }
        val skySoft = ImageOps.blur(sky, sw, sh, 2)
        // Backdrop scene: the flat "sky" also wraps around the sides of the lower half (studio shots,
        // objects against a wall or a clear sky). Then everything that is not backdrop is the subject.
        var rowsBoth = 0
        for (y in (sh * 0.55f).toInt() until sh) if (sky[y * sw + 1] == 1f && sky[y * sw + sw - 2] == 1f) rowsBoth++
        val backdrop = hasSky && rowsBoth > (sh * 0.45f) * 0.5f
        progress?.step(1)

        // Ground plane below the horizon.
        val ground = FloatArray(sw * sh)
        for (y in 0 until sh) {
            val ny = (y + 0.5f) / sh
            val g = if (ny < horizon) 0.10f + 0.10f * (ny / horizon)
            else 0.20f + 0.80f * ((ny - horizon) / (1f - horizon)).pow(0.85f)
            for (x in 0 until sw) ground[y * sw + x] = g
        }

        // Focus cue: local Laplacian energy.
        val lap = FloatArray(sw * sh)
        for (y in 1 until sh - 1) for (x in 1 until sw - 1) {
            val k = y * sw + x
            lap[k] = kotlin.math.abs(4 * img.lum[k] - img.lum[k - 1] - img.lum[k + 1] - img.lum[k - sw] - img.lum[k + sw])
        }
        val sharp = ImageOps.blur(lap, sw, sh, 7)
        val p10 = ImageOps.percentile(sharp, 0.1f); val p90 = ImageOps.percentile(sharp, 0.9f)
        val focusWeight = if (p90 > p10 * 6f + 0.006f) 0.12f else 0.04f
        // Aerial perspective: haze = bright, low saturation, low contrast.
        val contrast = ImageOps.blur(grad, sw, sh, 6)
        val cMax = max(1e-4f, ImageOps.percentile(contrast, 0.95f))

        val scene = FloatArray(sw * sh)
        for (k in scene.indices) {
            val f = ((sharp[k] - p10) / max(1e-4f, p90 - p10)).coerceIn(0f, 1f)
            val haze = (1f - img.sat[k]) * img.lum[k] * (1f - (contrast[k] / cMax).coerceIn(0f, 1f))
            val notSky = 1f - skySoft[k]
            scene[k] = 0.80f * ground[k] + notSky * (focusWeight * (f - 0.5f) - 0.06f * haze)
        }
        progress?.step(2)
        // Edge-aware smoothing at low resolution removes texture while keeping region borders.
        var smooth = ImageOps.guided(lumBlur, scene, sw, sh, max(4, sw / 14), 0.012f)
        smooth = ImageOps.blur(smooth, sw, sh, 2)
        // Normalise the scene into [0.06, 0.82]; the top of the range is reserved for subjects.
        val lo = ImageOps.percentile(smooth, 0.02f); val hi = ImageOps.percentile(smooth, 0.98f)
        for (k in smooth.indices) {
            val n = ((smooth[k] - lo) / max(1e-4f, hi - lo)).coerceIn(0f, 1f)
            val skyW = smoothstep(0.35f, 0.75f, skySoft[k])
            smooth[k] = (0.06f + 0.76f * n) * (1f - skyW) + 0.0f * skyW
        }

        // ---- full resolution ------------------------------------------------------------------
        var depth = ImageOps.resize(smooth, sw, sh, bw, bh)
        val full = ImageOps.rgb(big)
        progress?.step(3)

        var subjects = subjects
        if (subjects.isNullOrEmpty() && backdrop) {
            val obj = FloatArray(sw * sh) { 1f - sky[it] }
            var m = ImageOps.resize(ImageOps.blur(obj, sw, sh, 1), sw, sh, bw, bh)
            m = ImageOps.guided(full.lum, m, bw, bh, 6, 0.002f)
            for (k in m.indices) m[k] = smoothstep(0.35f, 0.65f, m[k])
            subjects = listOf(m)
        }
        // Subjects stand on the ground where they touch it and get a rounded body.
        if (!subjects.isNullOrEmpty()) {
            data class Placed(val mask: FloatArray, val base: Float, val bulge: FloatArray)
            val placed = subjects.mapNotNull { m ->
                var area = 0; var maxX = 0; var minX = bw
                val rows = IntArray(bh)
                for (y in 0 until bh) for (x in 0 until bw) if (m[y * bw + x] > 0.5f) {
                    area++; rows[y]++; if (x < minX) minX = x; if (x > maxX) maxX = x
                }
                if (area < bw * bh / 400) return@mapNotNull null
                var acc = 0; var bottom = bh - 1
                for (y in 0 until bh) { acc += rows[y]; if (acc >= area * 0.985f) { bottom = y; break } }
                val cx = (minX + maxX) / 2
                val contact = depth[min(bh - 1, bottom + 2) * bw + cx.coerceIn(0, bw - 1)]
                val areaFrac = area.toFloat() / (bw * bh)
                val touchesBottom = bottom > bh * 0.93f
                var base = max(contact + 0.10f, 0.56f) + 0.12f * sqrt(areaFrac)
                if (touchesBottom) base = max(base, 0.72f)
                base = base.coerceAtMost(0.9f)
                val dt = ImageOps.distanceInside(m, bw, bh)
                val dMax = max(1f, ImageOps.percentile(dt.filter { it > 0f }.toFloatArray().takeIf { it.isNotEmpty() } ?: floatArrayOf(1f), 0.97f))
                val bulge = FloatArray(bw * bh) { k -> if (dt[k] > 0f) sqrt((dt[k] / dMax).coerceAtMost(1f)) else 0f }
                Placed(m, base, ImageOps.blur(bulge, bw, bh, 2))
            }.sortedBy { it.base }
            for (p in placed) {
                for (k in depth.indices) {
                    val a = smoothstep(0.25f, 0.75f, p.mask[k])
                    if (a <= 0f) continue
                    val d = p.base + 0.11f * p.bulge[k]
                    depth[k] = depth[k] + (max(depth[k], d) - depth[k]) * a
                }
            }
        } else {
            // Without subjects, give the centre of interest a gentle lift so portraits still pop.
            for (y in 0 until bh) for (x in 0 until bw) {
                val dx = (x.toFloat() / bw - 0.5f) / 0.32f; val dy = (y.toFloat() / bh - 0.58f) / 0.38f
                depth[y * bw + x] += 0.06f * exp(-(dx * dx + dy * dy))
            }
        }
        progress?.step(4)

        // Edge refinement on full-resolution luminance, then protect silhouettes.
        depth = ImageOps.guided(full.lum, depth, bw, bh, 4, 0.004f)
        depth = ImageOps.maxFilter(depth, bw, bh, max(1, bw / 400))
        depth = ImageOps.blur(depth, bw, bh, 1)
        val dlo = ImageOps.percentile(depth, 0.005f); val dhi = ImageOps.percentile(depth, 0.995f)
        for (k in depth.indices) depth[k] = ((depth[k] - dlo) / max(1e-4f, dhi - dlo)).coerceIn(0f, 1f)
        return DepthMap(bw, bh, depth)
    }
}
