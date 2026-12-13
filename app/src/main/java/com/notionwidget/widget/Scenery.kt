package com.notionwidget.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

private val STARS = listOf(0.10f to 0.12f, 0.27f to 0.07f, 0.43f to 0.16f, 0.58f to 0.06f, 0.66f to 0.22f, 0.93f to 0.09f)

/**
 * The night landscape behind the panel. The moon rises with [progress] (0..1);
 * stars come out when everything is done.
 */
fun sceneryBitmap(width: Int, height: Int, progress: Float): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFF2B4A46.toInt())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    if (progress >= 1f) {
        paint.color = 0xFFF4ECD8.toInt()
        STARS.forEach { (x, y) -> canvas.drawCircle(x * width, y * height, minOf(width, height) * 0.008f, paint) }
    }

    // From just peeking over the ridge to high in the sky.
    paint.color = 0xFFE8DCC0.toInt()
    paint.alpha = (128 + 100 * progress).toInt()
    canvas.drawCircle(width * 0.8f, height * (0.68f - 0.48f * progress), minOf(width, height) * 0.09f, paint)

    // Ridge points on a 560 x 400 design grid.
    fun ridge(color: Int, vararg points: Pair<Int, Int>) {
        val path = Path()
        path.moveTo(0f, height.toFloat())
        points.forEach { (x, y) -> path.lineTo(x / 560f * width, y / 400f * height) }
        path.lineTo(width.toFloat(), height.toFloat())
        path.close()
        paint.color = color
        canvas.drawPath(path, paint)
    }
    ridge(0xFF1F3936.toInt(), 0 to 300, 120 to 210, 210 to 280, 320 to 180, 440 to 290, 560 to 230)
    ridge(0xFF162B29.toInt(), 0 to 340, 150 to 290, 280 to 350, 420 to 300, 560 to 340)
    return bitmap
}
