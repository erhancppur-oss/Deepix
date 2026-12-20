package com.maximasoft.deepix.data

import org.json.JSONObject

/** Everything that decides how one 3D wallpaper looks and moves. */
data class Look(
    val strength: Float = 0.55f,     // depth amount 0..1
    val focus: Float = 0.35f,        // depth that stays still (0 = far, 1 = near)
    val zoom: Float = 0f,            // extra zoom 0..1
    val panX: Float = 0f,            // framing -1..1
    val panY: Float = 0f,
    val smooth: Float = 0.5f,        // motion smoothing 0..1
    val autoMotion: Boolean = true,  // gentle drift on top of the gyro
    val effect: String = Effects.NONE,
    val density: Float = 0.5f,
    val filter: String = Filters.NONE,
    val dof: Float = 0f,             // depth of field blur 0..1
    val shimmer: Float = 0.35f,      // light that follows the tilt
    val vignette: Float = 0.3f,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("strength", strength.toDouble()).put("focus", focus.toDouble()).put("zoom", zoom.toDouble())
        .put("panX", panX.toDouble()).put("panY", panY.toDouble()).put("smooth", smooth.toDouble())
        .put("autoMotion", autoMotion).put("effect", effect).put("density", density.toDouble())
        .put("filter", filter).put("dof", dof.toDouble()).put("shimmer", shimmer.toDouble())
        .put("vignette", vignette.toDouble())

    companion object {
        fun fromJson(o: JSONObject?): Look {
            if (o == null) return Look()
            val d = Look()
            fun f(k: String, def: Float) = o.optDouble(k, def.toDouble()).toFloat()
            return Look(
                strength = f("strength", d.strength), focus = f("focus", d.focus), zoom = f("zoom", d.zoom),
                panX = f("panX", 0f), panY = f("panY", 0f), smooth = f("smooth", d.smooth),
                autoMotion = o.optBoolean("autoMotion", true), effect = o.optString("effect", Effects.NONE),
                density = f("density", d.density), filter = o.optString("filter", Filters.NONE),
                dof = f("dof", 0f), shimmer = f("shimmer", d.shimmer), vignette = f("vignette", d.vignette),
            )
        }
    }
}

data class WallpaperProject(
    val id: String,
    val name: String,
    val created: Long,
    val source: String,   // "photo" or "scene:<id>"
    val look: Look,
) {
    val isScene get() = source.startsWith("scene:")

    fun toJson(): JSONObject = JSONObject().put("id", id).put("name", name).put("created", created)
        .put("source", source).put("look", look.toJson())

    companion object {
        fun fromJson(o: JSONObject) = WallpaperProject(
            id = o.getString("id"), name = o.optString("name", ""), created = o.optLong("created"),
            source = o.optString("source", "photo"), look = Look.fromJson(o.optJSONObject("look")),
        )
    }
}

object Effects {
    const val NONE = "none"
    const val SNOW = "snow"
    const val DUST = "dust"
    const val RAIN = "rain"
    const val FIREFLIES = "fireflies"
    const val BOKEH = "bokeh"
    const val PETALS = "petals"
    const val STARS = "stars"
    const val EMBERS = "embers"
    const val BUBBLES = "bubbles"
    val ALL = listOf(NONE, SNOW, DUST, RAIN, FIREFLIES, BOKEH, PETALS, STARS, EMBERS, BUBBLES)
    val FREE = setOf(NONE, SNOW, DUST)
}

object Filters {
    const val NONE = "none"
    const val VIVID = "vivid"
    const val WARM = "warm"
    const val COOL = "cool"
    const val CINEMA = "cinema"
    const val DREAM = "dream"
    const val NOIR = "noir"
    val ALL = listOf(NONE, VIVID, WARM, COOL, CINEMA, DREAM, NOIR)
    val FREE = setOf(NONE, VIVID, WARM)
    fun index(f: String) = ALL.indexOf(f).coerceAtLeast(0)
}

/** A depth map: 0 = farthest, 1 = nearest. */
class DepthMap(val width: Int, val height: Int, val data: FloatArray = FloatArray(width * height)) {
    fun copy() = DepthMap(width, height, data.copyOf())
}
