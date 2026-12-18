package kz.camwidget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/** Настройки и последний кадр. Всё лежит в закрытой папке приложения. */
object Store {
    private fun prefs(c: Context) = c.getSharedPreferences("cam", Context.MODE_PRIVATE)

    fun url(c: Context): String = prefs(c).getString("url", "").orEmpty()
    fun sound(c: Context): Boolean = prefs(c).getBoolean("sound", false)

    fun save(c: Context, url: String, sound: Boolean) {
        prefs(c).edit().putString("url", url).putBoolean("sound", sound).apply()
    }

    fun frameFile(c: Context) = File(c.filesDir, "frame.jpg")

    fun frame(c: Context): Bitmap? {
        val f = frameFile(c)
        return if (f.exists()) BitmapFactory.decodeFile(f.path) else null
    }

    fun saveFrame(c: Context, bmp: Bitmap) {
        frameFile(c).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
    }
}
