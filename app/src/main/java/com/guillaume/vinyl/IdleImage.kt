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
    }.isSuccess
}
