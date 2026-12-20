package com.maximasoft.deepix.depth

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import android.content.Context
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** On-device subject segmentation (ML Kit via Google Play services). Returns one confidence mask per subject. */
object Segmenter {
    private fun client(): SubjectSegmenter = SubjectSegmentation.getClient(
        SubjectSegmenterOptions.Builder()
            .enableForegroundConfidenceMask()
            .enableMultipleSubjects(SubjectSegmenterOptions.SubjectResultOptions.Builder().enableConfidenceMask().build())
            .build()
    )

    /** Asks Google Play services to fetch the segmentation model early (it is an optional module). */
    fun prefetch(context: Context) {
        runCatching {
            val c = client()
            ModuleInstall.getClient(context).installModules(ModuleInstallRequest.newBuilder().addApi(c).build())
                .addOnCompleteListener { c.close() }
        }
    }

    /** Waits (up to [timeoutMs]) until the model module is on the device. */
    private suspend fun awaitModule(context: Context, c: SubjectSegmenter, timeoutMs: Long): Boolean {
        val mi = ModuleInstall.getClient(context)
        val t0 = System.currentTimeMillis()
        runCatching { if (mi.areModulesAvailable(c).await().areModulesAvailable()) return true }
        runCatching { mi.installModules(ModuleInstallRequest.newBuilder().addApi(c).build()).await() }
        while (System.currentTimeMillis() - t0 < timeoutMs) {
            delay(1000)
            val ok = runCatching { mi.areModulesAvailable(c).await().areModulesAvailable() }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    suspend fun subjects(context: Context, bmp: Bitmap): List<FloatArray>? = runCatching {
        val client = client()
        try {
            if (!awaitModule(context, client, 25_000)) { android.util.Log.w("DeepixSeg", "module not available"); return@runCatching null }
            val result = withTimeoutOrNull(20_000) { client.process(InputImage.fromBitmap(bmp, 0)).await() }
                ?: return@runCatching null
            val w = bmp.width; val h = bmp.height
            val masks = ArrayList<FloatArray>()
            for (s in result.subjects) {
                val buf = s.confidenceMask ?: continue
                buf.rewind()
                val m = FloatArray(w * h)
                for (y in 0 until s.height) {
                    val gy = s.startY + y
                    if (gy !in 0 until h) { for (x in 0 until s.width) buf.get(); continue }
                    for (x in 0 until s.width) {
                        val v = buf.get()
                        val gx = s.startX + x
                        if (gx in 0 until w) m[gy * w + gx] = v
                    }
                }
                masks.add(m)
            }
            if (masks.isEmpty()) {
                result.foregroundConfidenceMask?.let { fb ->
                    fb.rewind()
                    val m = FloatArray(w * h) { fb.get() }
                    if (m.count { it > 0.5f } > w * h / 200) masks.add(m)
                }
            }
            android.util.Log.i("DeepixSeg", "subjects=${result.subjects.size} masks=${masks.size}")
            masks
        } finally {
            client.close()
        }
    }.onFailure { android.util.Log.w("DeepixSeg", "segmentation failed", it) }.getOrNull()
}
