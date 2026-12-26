package com.example.features.photo

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.CropAspect
import com.example.data.PhotoEditParams
import com.example.data.SpotHealStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

object PhotoRepairEngine {

    suspend fun loadAndScaleBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1280
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val oriented = applyExifOrientation(context, uri, raw)
            scaleDownIfNeeded(oriented, maxDimension)
        } catch (_: Exception) {
            null
        }
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
                else -> return bitmap
            }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    fun scaleDownIfNeeded(source: Bitmap, maxDim: Int): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxDim) return source
        val scale = maxDim.toFloat() / longest.toFloat()
        val w = max(1, (source.width * scale).roundToInt())
        val h = max(1, (source.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    suspend fun applyEdits(source: Bitmap, params: PhotoEditParams): Bitmap =
        withContext(Dispatchers.Default) {
            var working = source.copy(Bitmap.Config.ARGB_8888, true)

            // 1. Spot healing / blemish repair (applied in normalized original coordinates)
            if (params.spotHeals.isNotEmpty()) {
                working = applySpotHeals(working, params.spotHeals)
            }

            // 2. Geometry: 90-degree rotations, flip, straighten, and crop aspect
            working = applyGeometry(working, params)

            // 3. Smooth / denoise pass (light blend with fast blurred version)
            if (params.smooth > 0.02f) {
                val blurred = fastBlur(working, max(2, (params.smooth * 5).roundToInt()))
                val blended = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
                val c = Canvas(blended)
                c.drawBitmap(working, 0f, 0f, null)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = (params.smooth.coerceIn(0f, 1f) * 140f).roundToInt()
                }
                c.drawBitmap(blurred, 0f, 0f, p)
                working = blended
            }

            // 4. Exposure, Shadows, Highlights, Contrast, White Balance, Saturation/Vibrance, Grayscale
            working = applyToneAndColor(working, params)

            // 5. Crisp sharpening (unsharp mask)
            if (params.sharpness > 0.02f) {
                working = applyUnsharpMask(working, params.sharpness * 0.9f)
            }

            // 6. Portrait background blur (smooth radial bokeh leaving center sharp)
            if (params.portraitBlur > 0.02f) {
                working = applyPortraitBlur(working, params.portraitBlur)
            }

            // 7. Subtle vignette
            if (params.vignette > 0.02f) {
                working = applyVignette(working, params.vignette)
            }

            working
        }

    private fun applySpotHeals(bitmap: Bitmap, strokes: List<SpotHealStroke>): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val minSide = min(w, h).toFloat()
        val out = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(w * h)
        out.getPixels(pixels, 0, w, 0, 0, w, h)
        val original = pixels.clone()

        for (stroke in strokes.take(40)) {
            val cx = (stroke.xNorm.coerceIn(0f, 1f) * w).roundToInt()
            val cy = (stroke.yNorm.coerceIn(0f, 1f) * h).roundToInt()
            val r = max(4, (stroke.radiusNorm.coerceIn(0.015f, 0.15f) * minSide).roundToInt())

            // Compute average color from surrounding ring just outside the spot
            var sumR = 0L
            var sumG = 0L
            var sumB = 0L
            var count = 0L
            val innerR = (r * 1.15f).roundToInt()
            val outerR = (r * 1.55f).roundToInt()
            val minY = max(0, cy - outerR)
            val maxY = min(h - 1, cy + outerR)
            val minX = max(0, cx - outerR)
            val maxX = min(w - 1, cx + outerR)

            var y = minY
            while (y <= maxY) {
                val dy = y - cy
                var x = minX
                while (x <= maxX) {
                    val dx = x - cx
                    val d2 = dx * dx + dy * dy
                    if (d2 in (innerR * innerR)..(outerR * outerR)) {
                        val p = original[y * w + x]
                        sumR += Color.red(p)
                        sumG += Color.green(p)
                        sumB += Color.blue(p)
                        count++
                    }
                    x += 2
                }
                y += 2
            }
            if (count == 0L) continue
            val avgR = (sumR / count).toFloat()
            val avgG = (sumG / count).toFloat()
            val avgB = (sumB / count).toFloat()

            // Blend smoothly toward surrounding patch texture + ring color
            val rSq = (r * r).toFloat()
            for (py in max(0, cy - r)..min(h - 1, cy + r)) {
                val dy = py - cy
                for (px in max(0, cx - r)..min(w - 1, cx + r)) {
                    val dx = px - cx
                    val dSq = (dx * dx + dy * dy).toFloat()
                    if (dSq <= rSq) {
                        val t = 1f - (kotlin.math.sqrt(dSq) / r.toFloat())
                        val smoothT = (t * t * (3f - 2f * t)) * 0.92f
                        val sampleX = (px + r * 2).coerceIn(0, w - 1)
                        val sampleY = py.coerceIn(0, h - 1)
                        val tex = original[sampleY * w + sampleX]
                        val targetR = avgR * 0.72f + Color.red(tex) * 0.28f
                        val targetG = avgG * 0.72f + Color.green(tex) * 0.28f
                        val targetB = avgB * 0.72f + Color.blue(tex) * 0.28f

                        val curr = pixels[py * w + px]
                        val nr = (Color.red(curr) * (1f - smoothT) + targetR * smoothT).roundToInt().coerceIn(0, 255)
                        val ng = (Color.green(curr) * (1f - smoothT) + targetG * smoothT).roundToInt().coerceIn(0, 255)
                        val nb = (Color.blue(curr) * (1f - smoothT) + targetB * smoothT).roundToInt().coerceIn(0, 255)
                        pixels[py * w + px] = Color.argb(Color.alpha(curr), nr, ng, nb)
                    }
                }
            }
        }
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyGeometry(source: Bitmap, params: PhotoEditParams): Bitmap {
        var bmp = source
        val totalRotate = (params.rotate90Count % 4) * 90f
        if (totalRotate != 0f || params.flipHorizontal || kotlin.math.abs(params.straightenDeg) > 0.2f) {
            val matrix = Matrix()
            if (params.flipHorizontal) {
                matrix.postScale(-1f, 1f, bmp.width / 2f, bmp.height / 2f)
            }
            if (totalRotate != 0f) {
                matrix.postRotate(totalRotate)
            }
            val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
            if (kotlin.math.abs(params.straightenDeg) > 0.2f) {
                val angle = params.straightenDeg.coerceIn(-45f, 45f)
                val rad = Math.toRadians(kotlin.math.abs(angle).toDouble())
                val w = rotated.width.toFloat()
                val h = rotated.height.toFloat()
                // Compute safe zoom so rotated corners never show black triangles
                val zoom = max(
                    (w * cos(rad) + h * sin(rad)) / w,
                    (w * sin(rad) + h * cos(rad)) / h
                ).toFloat()
                val straightenBmp = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(straightenBmp)
                val m = Matrix()
                m.postTranslate(-w / 2f, -h / 2f)
                m.postRotate(angle)
                m.postScale(zoom, zoom)
                m.postTranslate(w / 2f, h / 2f)
                canvas.drawBitmap(rotated, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                bmp = straightenBmp
            } else {
                bmp = rotated
            }
        }

        val targetRatio = params.cropAspect.ratio ?: return bmp
        val currentRatio = bmp.width.toFloat() / bmp.height.toFloat()
        if (kotlin.math.abs(currentRatio - targetRatio) < 0.01f) return bmp

        val (cropW, cropH) = if (currentRatio > targetRatio) {
            (bmp.height * targetRatio).roundToInt().coerceIn(1, bmp.width) to bmp.height
        } else {
            bmp.width to (bmp.width / targetRatio).roundToInt().coerceIn(1, bmp.height)
        }
        val left = (bmp.width - cropW) / 2
        val top = (bmp.height - cropH) / 2
        return Bitmap.createBitmap(bmp, left, top, cropW, cropH)
    }

    private fun applyToneAndColor(source: Bitmap, params: PhotoEditParams): Bitmap {
        val hasMatrix = params.contrast != 0f || params.saturation != 0f ||
            params.vibrance != 0f || params.temperature != 0f ||
            params.tint != 0f || params.grayscale || params.exposure != 0f
        val hasCurves = params.shadows != 0f || params.highlights != 0f
        if (!hasMatrix && !hasCurves) return source

        // Fast hardware color matrix for exposure, contrast, white balance, saturation/grayscale
        val cm = ColorMatrix()
        val exposureMul = 2f.pow(params.exposure * 1.15f)
        val contrastMul = (1f + params.contrast * 0.65f).coerceIn(0.4f, 1.8f)
        val contrastOffset = 128f * (1f - contrastMul)

        val warmR = 1f + params.temperature * 0.22f
        val warmB = 1f - params.temperature * 0.24f
        val tintG = 1f - params.tint * 0.14f

        val toneMatrix = ColorMatrix(
            floatArrayOf(
                exposureMul * contrastMul * warmR, 0f, 0f, 0f, contrastOffset,
                0f, exposureMul * contrastMul * tintG, 0f, 0f, contrastOffset,
                0f, 0f, exposureMul * contrastMul * warmB, 0f, contrastOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(toneMatrix)

        val satMatrix = ColorMatrix()
        if (params.grayscale) {
            satMatrix.setSaturation(0f)
        } else {
            val sat = (1f + params.saturation * 0.85f + params.vibrance * 0.45f).coerceIn(0f, 2.2f)
            satMatrix.setSaturation(sat)
        }
        cm.postConcat(satMatrix)

        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
        canvas.drawBitmap(source, 0f, 0f, paint)

        // Shadows / Highlights LUT curve (subtle, fast, natural recovery)
        if (hasCurves) {
            val lut = IntArray(256)
            val sh = params.shadows * 58f
            val hi = params.highlights * 58f
            for (i in 0..255) {
                val x = i / 255f
                val shadowWeight = (1f - x) * (1f - x)
                val highlightWeight = x * x
                val v = (i + shadowWeight * sh + highlightWeight * hi).roundToInt().coerceIn(0, 255)
                lut[i] = v
            }
            val w = out.width
            val h = out.height
            val pixels = IntArray(w * h)
            out.getPixels(pixels, 0, w, 0, 0, w, h)
            for (i in pixels.indices) {
                val p = pixels[i]
                pixels[i] = Color.argb(
                    Color.alpha(p),
                    lut[Color.red(p)],
                    lut[Color.green(p)],
                    lut[Color.blue(p)]
                )
            }
            out.setPixels(pixels, 0, w, 0, 0, w, h)
        }
        return out
    }

    private fun applyUnsharpMask(source: Bitmap, amount: Float): Bitmap {
        val w = source.width
        val h = source.height
        val blurred = fastBlur(source, 2)
        val srcPx = IntArray(w * h)
        val blurPx = IntArray(w * h)
        source.getPixels(srcPx, 0, w, 0, 0, w, h)
        blurred.getPixels(blurPx, 0, w, 0, 0, w, h)

        for (i in srcPx.indices) {
            val s = srcPx[i]
            val b = blurPx[i]
            val r = (Color.red(s) + ((Color.red(s) - Color.red(b)) * amount).roundToInt()).coerceIn(0, 255)
            val g = (Color.green(s) + ((Color.green(s) - Color.green(b)) * amount).roundToInt()).coerceIn(0, 255)
            val bl = (Color.blue(s) + ((Color.blue(s) - Color.blue(b)) * amount).roundToInt()).coerceIn(0, 255)
            srcPx[i] = Color.argb(Color.alpha(s), r, g, bl)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(srcPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyPortraitBlur(source: Bitmap, strength: Float): Bitmap {
        val w = source.width
        val h = source.height
        val radius = max(3, (strength * 14f).roundToInt())
        val blurred = fastBlur(source, radius)

        // Mask: center oval sharp, edges smoothly blurred
        val out = blurred.copy(Bitmap.Config.ARGB_8888, true)
        val sharpMasked = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(sharpMasked)
        val maxR = max(w, h) * 0.52f
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f,
                h * 0.44f,
                maxR,
                intArrayOf(Color.BLACK, Color.BLACK, Color.TRANSPARENT),
                floatArrayOf(0f, 0.46f, 0.92f),
                Shader.TileMode.CLAMP
            )
        }
        maskCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), maskPaint)
        val xfer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        maskCanvas.drawBitmap(source, 0f, 0f, xfer)

        Canvas(out).drawBitmap(sharpMasked, 0f, 0f, null)
        return out
    }

    private fun applyVignette(source: Bitmap, strength: Float): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val radius = max(w, h) * 0.72f
        val edgeAlpha = (strength.coerceIn(0f, 1f) * 165f).roundToInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f,
                h / 2f,
                radius,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(edgeAlpha, 0, 0, 0)),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, paint)
        return out
    }

    // Fast downscale-upscale blur approximating Gaussian bokeh cleanly on CPU
    private fun fastBlur(source: Bitmap, radius: Int): Bitmap {
        val div = (1 + radius).coerceIn(2, 16)
        val smallW = max(1, source.width / div)
        val smallH = max(1, source.height / div)
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val pass2 = Bitmap.createScaledBitmap(small, max(1, smallW / 2), max(1, smallH / 2), true)
        val mid = Bitmap.createScaledBitmap(pass2, smallW, smallH, true)
        return Bitmap.createScaledBitmap(mid, source.width, source.height, true)
    }

    suspend fun saveToGallery(context: Context, bitmap: Bitmap): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val filename = "SuperAI_${System.currentTimeMillis()}.jpg"
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/SuperAI"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Could not create gallery entry"))

                resolver.openOutputStream(uri)?.use { stream ->
                    val bos = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, bos)
                    stream.write(bos.toByteArray())
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                Result.success("Saved HD photo to Pictures/SuperAI")
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
