package com.maximasoft.deepix.depth

import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

/**
 * Runs ML Kit subject segmentation in its own process (":seg"). Some GPUs/emulators crash inside the
 * native model runner; isolated like this, a crash only ends this helper process and the app simply
 * continues with its own depth cues.
 */
class SegmentService : Service() {
    private lateinit var thread: HandlerThread
    private lateinit var messenger: Messenger

    override fun onCreate() {
        super.onCreate()
        // ML Kit's init provider only runs in the main process
        runCatching { com.google.mlkit.common.sdkinternal.MlKitContext.initializeIfNeeded(applicationContext) }
        thread = HandlerThread("seg").apply { start() }
        messenger = Messenger(object : Handler(thread.looper) {
            override fun handleMessage(msg: Message) {
                val reply = msg.replyTo ?: return
                val count = runCatching { work() }.getOrDefault(-1)
                runCatching { reply.send(Message.obtain(null, MSG_DONE, count, 0)) }
            }
        })
    }

    private fun work(): Int {
        val inFile = File(cacheDir, IN); val outFile = File(cacheDir, OUT)
        outFile.delete()
        val bmp = BitmapFactory.decodeFile(inFile.path) ?: return -1
        val masks = runBlocking { Segmenter.subjects(this@SegmentService, bmp) } ?: return -1
        DataOutputStream(outFile.outputStream().buffered(1 shl 16)).use { out ->
            out.writeInt(masks.size); out.writeInt(bmp.width); out.writeInt(bmp.height)
            val bytes = ByteArray(bmp.width * bmp.height)
            for (m in masks) {
                for (i in m.indices) bytes[i] = (m[i].coerceIn(0f, 1f) * 255f + 0.5f).toInt().toByte()
                out.write(bytes)
            }
        }
        return masks.size
    }

    override fun onBind(intent: Intent?): IBinder = messenger.binder

    override fun onDestroy() { thread.quitSafely(); super.onDestroy() }

    companion object {
        private const val MSG_RUN = 1
        private const val MSG_DONE = 2
        private const val IN = "seg_in.png"
        private const val OUT = "seg_out.bin"

        /** Client side: returns subject masks at [bmp]'s size, or null on failure/timeout/crash. */
        suspend fun segment(context: Context, bmp: Bitmap): List<FloatArray>? = withContext(Dispatchers.IO) {
            val inFile = File(context.cacheDir, IN)
            inFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val result = CompletableDeferred<Int>()
            val replyThread = HandlerThread("seg-reply").apply { start() }
            val replyTo = Messenger(object : Handler(replyThread.looper) {
                override fun handleMessage(msg: Message) { if (msg.what == MSG_DONE) result.complete(msg.arg1) }
            })
            val conn = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                    val m = Messenger(service)
                    runCatching { m.send(Message.obtain(null, MSG_RUN).apply { this.replyTo = replyTo }) }
                        .onFailure { result.complete(-1) }
                }
                override fun onServiceDisconnected(name: ComponentName?) { result.complete(-1) }
                override fun onBindingDied(name: ComponentName?) { result.complete(-1) }
            }
            val bound = Handler(Looper.getMainLooper()).let {
                context.bindService(Intent(context, SegmentService::class.java), conn, Context.BIND_AUTO_CREATE)
            }
            if (!bound) { replyThread.quitSafely(); return@withContext null }
            val count = withTimeoutOrNull(45_000) { result.await() } ?: -1
            runCatching { context.unbindService(conn) }
            replyThread.quitSafely()
            if (count <= 0) return@withContext null
            val outFile = File(context.cacheDir, OUT)
            runCatching {
                DataInputStream(outFile.inputStream().buffered(1 shl 16)).use { inp ->
                    val n = inp.readInt(); val w = inp.readInt(); val h = inp.readInt()
                    if (w != bmp.width || h != bmp.height) return@use null
                    val bytes = ByteArray(w * h)
                    List(n) {
                        inp.readFully(bytes)
                        FloatArray(w * h) { i -> (bytes[i].toInt() and 255) / 255f }
                    }
                }
            }.getOrNull()
        }
    }
}
