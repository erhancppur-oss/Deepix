package com.maximasoft.deepix.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.util.UUID

/** Wallpapers on disk: files/projects/<id>/{meta.json, photo.jpg, depth.bin, thumb.jpg}. */
class ProjectStore(context: Context) {
    private val root = File(context.filesDir, "projects").apply { mkdirs() }

    fun dir(id: String) = File(root, id)
    fun photoFile(id: String) = File(dir(id), "photo.jpg")
    fun depthFile(id: String) = File(dir(id), "depth.bin")
    fun thumbFile(id: String) = File(dir(id), "thumb.jpg")

    fun newId(): String = UUID.randomUUID().toString().substring(0, 12)

    @Synchronized
    fun list(): List<WallpaperProject> = (root.listFiles() ?: emptyArray())
        .mapNotNull { d -> runCatching { load(d.name) }.getOrNull() }
        .sortedByDescending { it.created }

    fun load(id: String): WallpaperProject? {
        val f = File(dir(id), "meta.json")
        if (!f.exists() || !photoFile(id).exists() || !depthFile(id).exists()) return null
        return WallpaperProject.fromJson(JSONObject(f.readText()))
    }

    @Synchronized
    fun saveMeta(p: WallpaperProject) {
        dir(p.id).mkdirs()
        val tmp = File(dir(p.id), "meta.json.tmp")
        tmp.writeText(p.toJson().toString())
        tmp.renameTo(File(dir(p.id), "meta.json"))
    }

    fun savePhoto(id: String, bmp: Bitmap) {
        dir(id).mkdirs()
        photoFile(id).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 94, it) }
        val s = 360f / maxOf(bmp.width, bmp.height)
        val t = Bitmap.createScaledBitmap(bmp, (bmp.width * s).toInt().coerceAtLeast(1), (bmp.height * s).toInt().coerceAtLeast(1), true)
        thumbFile(id).outputStream().use { t.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        if (t != bmp) t.recycle()
    }

    fun saveDepth(id: String, d: DepthMap) {
        dir(id).mkdirs()
        val tmp = File(dir(id), "depth.tmp")
        DataOutputStream(tmp.outputStream().buffered(1 shl 16)).use { out ->
            out.writeInt(0x44455031) // "DEP1"
            out.writeInt(d.width); out.writeInt(d.height)
            for (v in d.data) out.writeShort((v.coerceIn(0f, 1f) * 65535f + 0.5f).toInt())
        }
        tmp.renameTo(depthFile(id))
    }

    fun loadDepth(id: String): DepthMap? = runCatching {
        DataInputStream(depthFile(id).inputStream().buffered(1 shl 16)).use { inp ->
            require(inp.readInt() == 0x44455031)
            val w = inp.readInt(); val h = inp.readInt()
            val arr = FloatArray(w * h)
            for (i in arr.indices) arr[i] = (inp.readShort().toInt() and 0xFFFF) / 65535f
            DepthMap(w, h, arr)
        }
    }.getOrNull()

    fun loadPhoto(id: String, maxSide: Int = 2048): Bitmap? {
        val f = photoFile(id)
        if (!f.exists()) return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        var sample = 1
        while (maxOf(o.outWidth, o.outHeight) / (sample * 2) >= maxSide) sample *= 2
        return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply {
            inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888
        })
    }

    fun delete(id: String) { dir(id).deleteRecursively() }
}
