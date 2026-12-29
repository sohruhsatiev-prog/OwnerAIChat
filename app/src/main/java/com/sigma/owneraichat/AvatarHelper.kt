package com.sigma.owneraichat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object AvatarHelper {
    private const val CUSTOM_AVATAR_FILE = "custom_avatar.jpg"

    fun loadCircularAvatar(context: Context, sizePx: Int = 192): Bitmap {
        val customFile = File(context.filesDir, CUSTOM_AVATAR_FILE)
        val remoteFile = File(context.filesDir, "remote_avatar.jpg")
        val raw = when {
            customFile.exists() -> BitmapFactory.decodeFile(customFile.absolutePath)
            remoteFile.exists() -> BitmapFactory.decodeFile(remoteFile.absolutePath)
            else -> null
        } ?: BitmapFactory.decodeResource(context.resources, R.drawable.ai_avatar)

        val minDim = minOf(raw.width, raw.height)
        val xOffset = (raw.width - minDim) / 2
        val yOffset = (raw.height - minDim) / 2
        val square = Bitmap.createBitmap(raw, xOffset, yOffset, minDim, minDim)
        val scaled = Bitmap.createScaledBitmap(square, sizePx, sizePx, true)

        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val r = sizePx / 2f
        canvas.drawCircle(r, r, r, paint)
        return output
    }

    fun saveCustomAvatar(context: Context, uri: Uri): Boolean {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return false
            val bmp = BitmapFactory.decodeStream(input)
            input.close()
            if (bmp == null) return false
            val outFile = File(context.filesDir, CUSTOM_AVATAR_FILE)
            FileOutputStream(outFile).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun clearCustomAvatar(context: Context) {
        val file = File(context.filesDir, CUSTOM_AVATAR_FILE)
        if (file.exists()) file.delete()
    }
}
