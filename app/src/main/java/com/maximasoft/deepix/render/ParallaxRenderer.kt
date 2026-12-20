package com.maximasoft.deepix.render

import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.os.SystemClock
import com.maximasoft.deepix.data.DepthMap
import com.maximasoft.deepix.data.Effects
import com.maximasoft.deepix.data.Filters
import com.maximasoft.deepix.data.Look
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Renders one photo + depth map as a living 3D scene. Shared by the editor preview and the wallpaper. */
class ParallaxRenderer(private val motion: MotionController?) : GLSurfaceView.Renderer {

    // ---- inputs (any thread) -------------------------------------------------------------------
    @Volatile var look: Look = Look()
    @Volatile var depthView = 0f
    @Volatile var touchTilt: FloatArray? = null
    @Volatile var scroll = 0f          // -1..1 from home-screen paging
    @Volatile var invertX = false
    @Volatile var invertY = false
    @Volatile var targetFps = 60
    @Volatile var lowPower = false
    @Volatile var paused = false

    private val lock = Any()
    private var pendingPhoto: Bitmap? = null
    private var pendingDepth: DepthMap? = null
    private var photo: Bitmap? = null
    private var depth: DepthMap? = null
    private var reupload = false
    val hasContent get() = photo != null || pendingPhoto != null

    fun setContent(photo: Bitmap, depth: DepthMap, fadeIn: Boolean = true) {
        synchronized(lock) { pendingPhoto = photo; pendingDepth = depth }
        if (fadeIn) fadeStart = -1L
    }

    fun updateDepth(depth: DepthMap) { synchronized(lock) { pendingDepth = depth } }

    /** Zoom-in "dolly" when the screen turns on. */
    fun playIntro() { introStart = SystemClock.uptimeMillis() }

    // ---- GL state ------------------------------------------------------------------------------
    private var prog = 0
    private var pProg = 0
    private var quadVbo = 0
    private var partVbo = 0
    private var partIbo = 0
    private var texPhoto = 0
    private var texDepth = 0
    private var w = 1
    private var h = 1
    private val u = HashMap<String, Int>()
    private val pu = HashMap<String, Int>()
    private val particles = Particles()
    private val partData = FloatArray(Particles.MAX * 48)
    private val partBuf = GlUtil.floats(Particles.MAX * 48)

    private var curX = 0f; private var curY = 0f
    private var lastFrame = 0L
    private var lastDraw = 0L
    private val t0 = SystemClock.uptimeMillis()
    private var fadeStart = -1L
    private var introStart = 0L
    private var stillSince = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        prog = GlUtil.program(Shaders.QUAD_VS, Shaders.PARALLAX_FS)
        pProg = GlUtil.program(Shaders.PARTICLE_VS, Shaders.PARTICLE_FS)
        u.clear(); pu.clear()
        listOf("uPhoto", "uDepth", "uScale", "uCenter", "uOff", "uFocus", "uPush", "uSteps", "uDof", "uShimmer",
            "uLight", "uVignette", "uFilter", "uDepthView", "uDepthTexel", "uFade", "uTime")
            .forEach { u[it] = GLES30.glGetUniformLocation(prog, it) }
        listOf("uDepth", "uScale", "uCenter", "uOff", "uFocus").forEach { pu[it] = GLES30.glGetUniformLocation(pProg, it) }

        val ids = IntArray(3)
        GLES30.glGenBuffers(3, ids, 0)
        quadVbo = ids[0]; partVbo = ids[1]; partIbo = ids[2]
        val quad = GlUtil.floats(8).apply { put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); position(0) }
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, 32, quad, GLES30.GL_STATIC_DRAW)
        val idx = GlUtil.shorts(Particles.MAX * 6)
        for (i in 0 until Particles.MAX) {
            val b = (i * 4).toShort()
            idx.put(b); idx.put((b + 1).toShort()); idx.put((b + 2).toShort())
            idx.put(b); idx.put((b + 2).toShort()); idx.put((b + 3).toShort())
        }
        idx.position(0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, partIbo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, Particles.MAX * 12, idx, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, partVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, Particles.MAX * 48 * 4, null, GLES30.GL_DYNAMIC_DRAW)

        texPhoto = GlUtil.newTexture()
        texDepth = GlUtil.newTexture()
        reupload = true
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        w = max(1, width); h = max(1, height)
        GLES30.glViewport(0, 0, w, h)
    }

    override fun onDrawFrame(gl: GL10?) {
        // frame pacing
        val fps = if (lowPower) 12 else targetFps
        val now0 = SystemClock.uptimeMillis()
        val wait = 1000L / fps - (now0 - lastDraw)
        if (wait in 1..200) SystemClock.sleep(wait)
        val now = SystemClock.uptimeMillis()
        lastDraw = now
        val dt = if (lastFrame == 0L) 0.016f else ((now - lastFrame) / 1000f).coerceIn(0.001f, 0.1f)
        lastFrame = now

        uploadIfNeeded()
        GLES30.glClearColor(0f, 0f, 0f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        val ph = photo ?: return
        val dm = depth ?: return
        if (fadeStart < 0L) fadeStart = now

        val l = look
        val time = (now - t0) / 1000f

        // ---- motion -----------------------------------------------------------------------------
        var tx: Float; var ty: Float
        val touch = touchTilt
        if (touch != null) { tx = touch[0]; ty = touch[1] }
        else {
            tx = motion?.tiltX ?: 0f; ty = motion?.tiltY ?: 0f
            if (invertX) tx = -tx
            if (invertY) ty = -ty
        }
        if (l.autoMotion && touch == null) {
            val amp = if (motion?.hasSensor == true) 0.22f else 0.6f
            tx += amp * (sin(time * 0.41f) * 0.75f + sin(time * 0.17f + 1.3f) * 0.35f)
            ty += amp * (sin(time * 0.33f + 0.7f) * 0.55f + sin(time * 0.12f) * 0.25f)
        }
        tx += scroll * 0.7f
        tx = tx.coerceIn(-1f, 1f); ty = ty.coerceIn(-1f, 1f)
        val k = 16f - 13f * l.smooth
        val a = 1f - exp(-k * dt)
        val px = curX; val py = curY
        curX += (tx - curX) * a; curY += (ty - curY) * a

        // idle detection: drop the frame rate when nothing moves (wallpaper battery saving)
        val moving = abs(curX - px) + abs(curY - py) > 0.0004f
        if (moving || touch != null) stillSince = now
        val hasParticles = l.effect != Effects.NONE

        // intro dolly (screen on)
        var push = 0f
        if (introStart > 0L) {
            val p = ((now - introStart) / 1300f).coerceIn(0f, 1f)
            val e = 1f - p
            push += 0.16f * e * e * e
            if (p >= 1f) introStart = 0L
        }
        if (l.autoMotion) push += 0.012f * (0.5f + 0.5f * sin(time * 0.5f))

        // ---- framing ----------------------------------------------------------------------------
        val aspect = w.toFloat() / h
        val pa = ph.width.toFloat() / ph.height
        var sx = 1f; var sy = 1f
        if (pa > aspect) sx = aspect / pa else sy = pa / aspect
        val dAmt = 0.010f + 0.058f * l.strength            // screen-width fraction per depth unit
        val f = l.focus
        val maxK = max(f, 1f - f)
        val mX = dAmt * maxK * 1.04f
        val mY = dAmt * aspect * maxK * 1.04f
        val zoom = 1f / (1f + 2f * max(mX, mY) + 0.18f * maxK + l.zoom * 0.6f)
        val scX = sx * zoom; val scY = sy * zoom
        val availX = max(0f, 0.5f - scX * (0.5f + mX)); val availY = max(0f, 0.5f - scY * (0.5f + mY))
        val cX = 0.5f + l.panX * availX; val cY = 0.5f + l.panY * availY
        val offX = curX * dAmt * scX; val offY = curY * dAmt * aspect * scY
        val shiftPx = max(abs(curX) * dAmt * w, abs(curY) * dAmt * aspect * h) * maxK + push * maxK * max(w, h) * 0.5f
        val steps = (ceil(shiftPx * 0.9f).toInt() + 6).coerceIn(8, 48)

        val fade = ((now - fadeStart) / 550f).coerceIn(0f, 1f)

        // ---- parallax pass ----------------------------------------------------------------------
        GLES30.glUseProgram(prog)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texPhoto)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texDepth)
        GLES30.glUniform1i(u["uPhoto"]!!, 0)
        GLES30.glUniform1i(u["uDepth"]!!, 1)
        GLES30.glUniform2f(u["uScale"]!!, scX, scY)
        GLES30.glUniform2f(u["uCenter"]!!, cX, cY)
        GLES30.glUniform2f(u["uOff"]!!, offX, offY)
        GLES30.glUniform1f(u["uFocus"]!!, f)
        GLES30.glUniform1f(u["uPush"]!!, push)
        GLES30.glUniform1i(u["uSteps"]!!, steps)
        GLES30.glUniform1f(u["uDof"]!!, l.dof)
        GLES30.glUniform1f(u["uShimmer"]!!, l.shimmer)
        GLES30.glUniform2f(u["uLight"]!!, -0.35f + curX * 0.9f, -0.45f + curY * 0.9f)
        GLES30.glUniform1f(u["uVignette"]!!, l.vignette * 0.75f)
        GLES30.glUniform1i(u["uFilter"]!!, Filters.index(l.filter))
        GLES30.glUniform1f(u["uDepthView"]!!, depthView)
        GLES30.glUniform2f(u["uDepthTexel"]!!, 1f / dm.width, 1f / dm.height)
        GLES30.glUniform1f(u["uFade"]!!, fade * (2f - fade))
        GLES30.glUniform1f(u["uTime"]!!, time)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadVbo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDisableVertexAttribArray(0)

        // ---- particles --------------------------------------------------------------------------
        particles.configure(l.effect, l.density)
        if (hasParticles && depthView < 0.5f) {
            particles.update(dt)
            val n = particles.fill(partData, aspect, curX * dAmt, curY * dAmt * aspect, f)
            if (n > 0) {
                partBuf.position(0)
                partBuf.put(partData, 0, n * 48)
                partBuf.position(0)
                GLES30.glUseProgram(pProg)
                GLES30.glUniform1i(pu["uDepth"]!!, 1)
                GLES30.glUniform2f(pu["uScale"]!!, scX, scY)
                GLES30.glUniform2f(pu["uCenter"]!!, cX, cY)
                GLES30.glUniform2f(pu["uOff"]!!, offX, offY)
                GLES30.glUniform1f(pu["uFocus"]!!, f)
                GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, partVbo)
                GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, n * 48 * 4, partBuf)
                GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, partIbo)
                val stride = 48
                GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, stride, 0)
                GLES30.glEnableVertexAttribArray(1); GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, 8)
                GLES30.glEnableVertexAttribArray(2); GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 16)
                GLES30.glEnableVertexAttribArray(3); GLES30.glVertexAttribPointer(3, 4, GLES30.GL_FLOAT, false, stride, 28)
                GLES30.glEnableVertexAttribArray(4); GLES30.glVertexAttribPointer(4, 1, GLES30.GL_FLOAT, false, stride, 44)
                GLES30.glEnable(GLES30.GL_BLEND)
                GLES30.glBlendFunc(GLES30.GL_ONE, GLES30.GL_ONE_MINUS_SRC_ALPHA)
                GLES30.glDrawElements(GLES30.GL_TRIANGLES, n * 6, GLES30.GL_UNSIGNED_SHORT, 0)
                GLES30.glDisable(GLES30.GL_BLEND)
                for (i in 0..4) GLES30.glDisableVertexAttribArray(i)
            }
        }

        // Battery: nothing animating for 2 s -> low frame rate until the phone moves again.
        lowPower = !hasParticles && !l.autoMotion && introStart == 0L && now - stillSince > 2000L && fade >= 1f
    }

    private fun uploadIfNeeded() {
        var p: Bitmap? = null; var d: DepthMap? = null
        synchronized(lock) {
            if (pendingPhoto != null) { p = pendingPhoto; pendingPhoto = null }
            if (pendingDepth != null) { d = pendingDepth; pendingDepth = null }
        }
        p?.let { photo = it; reupload = true }
        if (reupload) {
            photo?.let { if (!it.isRecycled) GlUtil.uploadPhoto(texPhoto, it) }
            if (d == null) depth?.let { GlUtil.uploadDepth(texDepth, it.width, it.height, it.data) }
            reupload = false
        }
        d?.let { depth = it; GlUtil.uploadDepth(texDepth, it.width, it.height, it.data) }
    }

    /** Maps a point on the view (0..1) to photo uv for the current framing at rest (used by the depth brush). */
    fun viewToPhoto(vx: Float, vy: Float): FloatArray? {
        val ph = photo ?: return null
        val l = look
        val aspect = w.toFloat() / h
        val pa = ph.width.toFloat() / ph.height
        var sx = 1f; var sy = 1f
        if (pa > aspect) sx = aspect / pa else sy = pa / aspect
        val dAmt = 0.010f + 0.058f * l.strength
        val maxK = max(l.focus, 1f - l.focus)
        val mX = dAmt * maxK * 1.04f; val mY = dAmt * aspect * maxK * 1.04f
        val zoom = 1f / (1f + 2f * max(mX, mY) + 0.18f * maxK + l.zoom * 0.6f)
        val scX = sx * zoom; val scY = sy * zoom
        val availX = max(0f, 0.5f - scX * (0.5f + mX)); val availY = max(0f, 0.5f - scY * (0.5f + mY))
        val cX = 0.5f + l.panX * availX; val cY = 0.5f + l.panY * availY
        return floatArrayOf(cX + (vx - 0.5f) * scX, cY + (vy - 0.5f) * scY, scX, scY)
    }

    fun viewSize() = intArrayOf(w, h)

    companion object {
        fun clampF(v: Float, a: Float, b: Float) = min(b, max(a, v))
    }
}
