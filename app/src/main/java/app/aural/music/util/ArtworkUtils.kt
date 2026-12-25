package app.aural.music.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ArtworkColors(
    val primary: Color,
    val secondary: Color,
    val backgroundTint: Color
)

object ArtworkUtils {

    val DefaultColors = ArtworkColors(
        primary = Color(0xFFFF3B30),
        secondary = Color(0xFF4DA6FF),
        backgroundTint = Color(0xFF1A1418)
    )

    suspend fun extractColors(context: Context, artworkUri: String?): ArtworkColors =
        withContext(Dispatchers.IO) {
            if (artworkUri.isNullOrBlank()) return@withContext DefaultColors
            try {
                val loader = ImageLoader(context)
                val request = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(160)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request)
                val bitmap = (result as? SuccessResult)?.drawable?.let {
                    (it as? BitmapDrawable)?.bitmap
                } ?: return@withContext DefaultColors

                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                val primarySwatch = palette.vibrantSwatch
                    ?: palette.lightVibrantSwatch
                    ?: palette.dominantSwatch
                val secondarySwatch = palette.mutedSwatch
                    ?: palette.darkVibrantSwatch
                    ?: palette.darkMutedSwatch

                val rawPrimary = primarySwatch?.rgb?.let { Color(it) } ?: DefaultColors.primary
                val rawSecondary = secondarySwatch?.rgb?.let { Color(it) } ?: DefaultColors.secondary
                val bgRgb = (palette.darkVibrantSwatch ?: palette.darkMutedSwatch ?: palette.dominantSwatch)?.rgb
                    ?: DefaultColors.backgroundTint.toArgb()

                ArtworkColors(
                    primary = brightenForDarkGlass(rawPrimary),
                    secondary = brightenForDarkGlass(rawSecondary),
                    backgroundTint = Color(bgRgb)
                )
            } catch (_: Exception) {
                DefaultColors
            }
        }

    suspend fun loadRoundedBitmapForWidget(
        context: Context,
        artworkUri: String?,
        sizePx: Int = 192,
        cornerRadiusPx: Float = 28f
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (artworkUri.isNullOrBlank()) return@withContext null
        try {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(Uri.parse(artworkUri))
                .size(sizePx)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            val source = (result as? SuccessResult)?.drawable?.let {
                (it as? BitmapDrawable)?.bitmap
            } ?: return@withContext null
            roundCorners(source, sizePx, cornerRadiusPx)
        } catch (_: Exception) {
            null
        }
    }

    private fun roundCorners(src: Bitmap, size: Int, radius: Float): Bitmap {
        val scaled = Bitmap.createScaledBitmap(src, size, size, true)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), radius, radius, paint)
        return output
    }

    private fun brightenForDarkGlass(color: Color): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hsv[1] = hsv[1].coerceIn(0.35f, 0.90f)
        hsv[2] = hsv[2].coerceIn(0.72f, 0.98f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }
}
