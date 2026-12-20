package com.maximasoft.deepix.render

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.exp
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Turns the phone's orientation into a tilt in [-1, 1].
 * The rest pose slowly follows however the phone is being held (a 2.5 s high-pass), so the
 * picture always re-centres, never drifts, and works lying in bed or standing up.
 */
class MotionController(context: Context) : SensorEventListener {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? = sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        ?: sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val hasSensor get() = sensor != null

    @Volatile var tiltX = 0f; private set
    @Volatile var tiltY = 0f; private set
    @Volatile var sensitivity = 0.6f

    private var ref: FloatArray? = null
    private val q = FloatArray(4)
    private var lastNs = 0L
    private var running = false

    fun start() {
        if (running || sensor == null) return
        running = true
        ref = null
        sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        if (!running) return
        running = false
        sm.unregisterListener(this)
        tiltX = 0f; tiltY = 0f
    }

    override fun onSensorChanged(e: SensorEvent) {
        SensorManager.getQuaternionFromVector(q, e.values) // w, x, y, z
        val r = ref ?: q.copyOf().also { ref = it; lastNs = e.timestamp }
        val dt = ((e.timestamp - lastNs) / 1e9f).coerceIn(0f, 0.2f)
        lastNs = e.timestamp
        // ref <- nlerp(ref, q, a), taking the shortest path
        val a = 1f - exp(-dt / 2.5f)
        val dot = r[0] * q[0] + r[1] * q[1] + r[2] * q[2] + r[3] * q[3]
        val sgn = if (dot < 0f) -1f else 1f
        for (i in 0..3) r[i] += (q[i] * sgn - r[i]) * a
        val n = sqrt(r[0] * r[0] + r[1] * r[1] + r[2] * r[2] + r[3] * r[3])
        for (i in 0..3) r[i] /= n
        // rel = conj(ref) * q
        val w1 = r[0]; val x1 = -r[1]; val y1 = -r[2]; val z1 = -r[3]
        val w2 = q[0]; val x2 = q[1]; val y2 = q[2]; val z2 = q[3]
        var rw = w1 * w2 - x1 * x2 - y1 * y2 - z1 * z2
        var rx = w1 * x2 + x1 * w2 + y1 * z2 - z1 * y2
        var ry = w1 * y2 - x1 * z2 + y1 * w2 + z1 * x2
        if (rw < 0f) { rw = -rw; rx = -rx; ry = -ry }
        val maxAngle = 0.42f - 0.30f * sensitivity // radians at full tilt
        tiltX = tanh(2f * ry / maxAngle)
        tiltY = tanh(2f * rx / maxAngle)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
