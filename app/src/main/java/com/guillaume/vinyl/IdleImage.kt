package com.guillaume.vinyl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File

/** "When nothing plays" choice: the Vinyle look (default) or the user's own picture. */
object IdleImage {
    const val KEY = "idle_image"
    fun prefs(c: Context) = c.getSharedPreferences("vinyle", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean(KEY, false) && file(c).exists()
    fun set(c: Context, on: Boolean) = prefs(c).edit().putBoolean(KEY, on).apply()
    private fun file(c: Context) = File(c.filesDir, "idle.png")

    /** Framing chosen in the editor: zoom over "fill the screen", shift as a fraction of the screen, darkening. */
    data class Crop(val zoom: Float = 1f, val ox: Float = 0f, val oy: Float = 0f, val dim: Float = 0f)

    fun crop(c: Context) = prefs(c).run {
        Crop(getFloat("crop_zoom", 1f), getFloat("crop_ox", 0f), getFloat("crop_oy", 0f), getFloat("crop_dim", 0f))
    }
    fun setCrop(c: Context, k: Crop) = prefs(c).edit()
        .putFloat("crop_zoom", k.zoom).putFloat("crop_ox", k.ox).putFloat("crop_oy", k.oy).putFloat("crop_dim", k.dim).apply()

    /** Where the picture goes on a w x h screen; the shift is limited so the picture always covers the screen. */
    fun place(iw: Int, ih: Int, w: Float, h: Float, k: Crop, out: android.graphics.RectF): Crop {
        val zoom = k.zoom.coerceIn(1f, 5f)
        val s = maxOf(w / iw, h / ih) * zoom
        val dw = iw * s; val dh = ih * s
        val mx = (dw - w) / 2 / w; val my = (dh - h) / 2 / h
        val fixed = k.copy(zoom = zoom, ox = k.ox.coerceIn(-mx, mx), oy = k.oy.coerceIn(-my, my))
        out.set(0f, 0f, dw, dh)
        out.offset((w - dw) / 2 + fixed.ox * w, (h - dh) / 2 + fixed.oy * h)
        return fixed
    }

    fun load(c: Context): Bitmap? = runCatching { BitmapFactory.decodeFile(file(c).path) }.getOrNull()

    /** Copies the picked picture into the app (the gallery link may not last), scaled to screen size. */
    fun save(c: Context, uri: Uri): Boolean = runCatching {
        val bmp = ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.contentResolver, uri)) { d, info, _ ->
            val long = maxOf(info.size.width, info.size.height)
            if (long > 2400) d.setTargetSampleSize((long + 2399) / 2400)
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        file(c).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        prefs(c).edit().putBoolean(KEY, true).putLong("idle_rev", System.currentTimeMillis()).apply()
        setCrop(c, Crop()) // new picture starts centred
    }.isSuccess
}
