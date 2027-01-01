package com.axondragonscale.wallmatic.core

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.Size
import android.view.WindowManager
import androidx.core.net.toUri
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.toBitmap
import com.axondragonscale.commons.Result
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.logD
import com.axondragonscale.commons.logW
import com.axondragonscale.wallmatic.database.entity.Wallpaper
import com.axondragonscale.wallmatic.model.TargetScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Created by Ronak Harkhani on 11/13/26
 */

/**
 * The Android half of a wallpaper change: decode, crop and hand off to the system. Selection and
 * persistence live in [WallpaperCycler].
 */
class WallpaperApplier(private val context: Context) {

    private val manager = WallpaperManager.getInstance(context)

    /**
     * Applies [wallpaper] to [target]; failures are returned as a [Result]. Cancellation and
     * [Error]s other than an [OutOfMemoryError] in the crop path propagate.
     *
     * A wallpaper without a custom crop is streamed straight to the system, which does its own
     * crop. A custom crop is decoded, cropped with [viewport] and applied as a bitmap; if any step
     * of that fails, the stream path is used instead so the wallpaper is still set.
     */
    suspend fun apply(wallpaper: Wallpaper, target: TargetScreen): Result<Unit, Exception> =
        applyScreens(wallpaper, target).let { outcome ->
            val error = outcome.error
            if (error != null) {
                Result.Failure(error)
            } else {
                Result.Success(Unit)
            }
        }

    /**
     * Applies [wallpaper] per screen and reports each screen independently. Home and Lock are
     * always set with single flags, so an unsupported or failed lock write is never recorded as a
     * successful combined write.
     */
    suspend fun applyScreens(wallpaper: Wallpaper, target: TargetScreen): ApplyOutcome {
        val screens = when (target) {
            TargetScreen.Home -> listOf(TargetScreen.Home)
            TargetScreen.Lock -> listOf(TargetScreen.Lock)
            TargetScreen.Both -> listOf(TargetScreen.Home, TargetScreen.Lock)
        }
        return if (wallpaper.hasCustomCrop) {
            applyCropped(wallpaper, screens)
        } else {
            applyStreamScreens(wallpaper, screens, usedStreamFallback = false)
        }
    }

    /**
     * The cropped apply target: the current window bounds, including the system bars.
     *
     * Cropped output is screen-sized by design, so the editor's frame and the applied wallpaper
     * share one aspect. A launcher that pans a wider virtual desktop may shift the framing.
     */
    fun applySize(): Size {
        val windowManager = context.getSystemService(WindowManager::class.java)
        val candidates = buildList {
            if (windowManager != null) {
                add(catching { windowManager.currentWindowMetrics.bounds }.getSuccessResultOrNull())
                add(catching { windowManager.maximumWindowMetrics.bounds }.getSuccessResultOrNull())
            }
            add(
                catching {
                    val metrics = context.resources.displayMetrics
                    if (metrics.widthPixels > 0 && metrics.heightPixels > 0) {
                        Rect(0, 0, metrics.widthPixels, metrics.heightPixels)
                    } else {
                        null
                    }
                }.getSuccessResultOrNull(),
            )
        }
        val bounds = candidates.firstOrNull { it != null && it.width() > 0 && it.height() > 0 }
        return bounds?.let { Size(it.width(), it.height()) } ?: Size(FALLBACK_WIDTH, FALLBACK_HEIGHT)
    }

    /** Stored pixel bounds of [uri], or null when the file cannot be read. */
    fun sourceSize(uri: String): Size? = catching {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri.toUri())?.use { BitmapFactory.decodeStream(it, null, options) }
        val width = options.outWidth
        val height = options.outHeight
        if (width > 0 && height > 0) Size(width, height) else null
    }.getSuccessResultOrNull()

    private suspend fun applyCropped(wallpaper: Wallpaper, screens: List<TargetScreen>): ApplyOutcome =
        withContext(Dispatchers.IO) {
            val cropped = try {
                croppedBitmap(wallpaper, applySize())
            } catch (e: CancellationException) {
                throw e
            } catch (e: OutOfMemoryError) {
                this@WallpaperApplier.logW { "Custom crop ran out of memory. wallpaperId: ${wallpaper.id}" }
                null
            } catch (e: Exception) {
                this@WallpaperApplier.logW { "Custom crop failed: ${e.message}. wallpaperId: ${wallpaper.id}" }
                null
            }
            if (cropped == null) {
                this@WallpaperApplier.logW { "Custom crop failed, falling back to stream. wallpaperId: ${wallpaper.id}" }
                return@withContext applyStreamScreens(wallpaper, screens, usedStreamFallback = true)
            }
            val bitmap = requireNotNull(cropped)
            try {
                this@WallpaperApplier.logD {
                    "Cropped output ${bitmap.width} × ${bitmap.height}. wallpaperId: ${wallpaper.id}"
                }
                applyBitmapScreens(bitmap, screens)
            } catch (e: CancellationException) {
                throw e
            } catch (e: OutOfMemoryError) {
                this@WallpaperApplier.logW { "Bitmap apply ran out of memory. wallpaperId: ${wallpaper.id}" }
                applyStreamScreens(wallpaper, screens, usedStreamFallback = true)
            } finally {
                bitmap.recycle()
            }
        }

    private fun applyBitmapScreens(bitmap: Bitmap, screens: List<TargetScreen>): ApplyOutcome {
        var homeApplied = false
        var lockApplied = false
        var error: Exception? = null
        for (screen in screens) {
            try {
                manager.setBitmap(bitmap, null, true, screen.singleFlag())
                if (screen == TargetScreen.Home) homeApplied = true else lockApplied = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                this.logW { "setBitmap failed. screen: $screen, error: ${e.message}" }
                if (error == null) error = e
            }
        }
        return ApplyOutcome(
            appliedHome = homeApplied,
            appliedLock = lockApplied,
            error = error,
            usedStreamFallback = false,
        )
    }

    private suspend fun applyStreamScreens(
        wallpaper: Wallpaper,
        screens: List<TargetScreen>,
        usedStreamFallback: Boolean,
    ): ApplyOutcome = withContext(Dispatchers.IO) {
        var homeApplied = false
        var lockApplied = false
        var error: Exception? = null
        for (screen in screens) {
            try {
                val stream = context.contentResolver.openInputStream(wallpaper.uri.toUri())
                    ?: error("Cannot open wallpaper. wallpaperId: ${wallpaper.id}")
                stream.use { manager.setStream(it, null, true, screen.singleFlag()) }
                if (screen == TargetScreen.Home) homeApplied = true else lockApplied = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                this@WallpaperApplier.logW { "setStream failed. screen: $screen, error: ${e.message}" }
                if (error == null) error = e
            }
        }
        ApplyOutcome(
            appliedHome = homeApplied,
            appliedLock = lockApplied,
            error = error,
            usedStreamFallback = usedStreamFallback,
        )
    }

    private suspend fun croppedBitmap(wallpaper: Wallpaper, target: Size): Bitmap {
        val uri = wallpaper.uri.toUri()
        val safeTarget = Size(target.width.coerceAtLeast(1), target.height.coerceAtLeast(1))
        val targetAspect = safeTarget.width.toFloat() / safeTarget.height.toFloat()

        // Probe first so the decode can be downsampled without ever allocating the full source.
        val sourceBounds = sourceSize(wallpaper.uri)
        val decode = sourceBounds?.let { decodeSize(it, safeTarget, wallpaper.crop.zoom) } ?: safeTarget

        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(decode.width, decode.height)
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .build()
        val source = SingletonImageLoader.get(context).execute(request).image?.toBitmap()
            ?: error("Cannot decode wallpaper. wallpaperId: ${wallpaper.id}")

        try {
            check(source.width > 0 && source.height > 0) {
                "Empty decoded wallpaper. wallpaperId: ${wallpaper.id}"
            }
            val crop = viewport(
                sourceWidth = source.width,
                sourceHeight = source.height,
                crop = wallpaper.crop,
                targetAspect = targetAspect,
            )
            check(!crop.isEmpty) { "Empty crop for wallpaper. wallpaperId: ${wallpaper.id}" }

            return Bitmap.createBitmap(safeTarget.width, safeTarget.height, Bitmap.Config.ARGB_8888).also { out ->
                Canvas(out).drawBitmap(
                    source,
                    crop,
                    Rect(0, 0, safeTarget.width, safeTarget.height),
                    Paint(Paint.FILTER_BITMAP_FLAG),
                )
            }
        } finally {
            source.recycle()
        }
    }

    private fun decodeSize(source: Size, target: Size, zoom: Float): Size {
        // Coil decodes the EXIF-rotated image, so the probed dimensions may be transposed. Covering
        // both orientations is cheaper than parsing EXIF and never requests less than the real one.
        val upright = neededDecodeSize(source, target, zoom)
        val transposed = neededDecodeSize(Size(source.height, source.width), target, zoom)
        val width = max(upright.width, transposed.width).toFloat().coerceAtLeast(1f)
        val height = max(upright.height, transposed.height).toFloat().coerceAtLeast(1f)

        // Budget guard only: at high zoom the crop region holds fewer pixels than the screen shows,
        // so it still upscales, but a pathological zoom cannot balloon the allocation.
        val maxPixels = decodeBudgetBytes(target).toDouble() / BYTES_PER_PIXEL
        val bound = min(
            MAX_DECODE_DIMENSION / max(width, height),
            sqrt(maxPixels / (width.toDouble() * height.toDouble())).toFloat(),
        )
        return if (bound.isFinite() && bound < 1f) {
            Size((width * bound).roundToInt().coerceAtLeast(1), (height * bound).roundToInt().coerceAtLeast(1))
        } else {
            Size(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
        }
    }

    /** Enough pixels for the crop region to land on the target at 1:1, capped at the source. */
    private fun neededDecodeSize(source: Size, target: Size, zoom: Float): Size {
        val safeZoom = zoom.coerceIn(MIN_CROP_ZOOM, MAX_CROP_ZOOM)
        val safeSourceWidth = source.width.coerceAtLeast(1).toFloat()
        val safeSourceHeight = source.height.coerceAtLeast(1).toFloat()
        val safeTargetWidth = target.width.coerceAtLeast(1).toFloat()
        val safeTargetHeight = target.height.coerceAtLeast(1).toFloat()
        val targetAspect = safeTargetWidth / safeTargetHeight
        val sourceAspect = safeSourceWidth / safeSourceHeight

        val width = min(safeSourceWidth, safeTargetWidth * safeZoom * max(1f, sourceAspect / targetAspect))
        val height = min(safeSourceHeight, safeTargetHeight * safeZoom * max(1f, targetAspect / sourceAspect))
        return Size(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
    }

    private fun TargetScreen.singleFlag(): Int = when (this) {
        TargetScreen.Home -> WallpaperManager.FLAG_SYSTEM
        TargetScreen.Lock -> WallpaperManager.FLAG_LOCK
        TargetScreen.Both -> error("Both screens must be applied separately")
    }

}

/** Per-screen outcome of one apply; [error] is set when any requested screen failed. */
data class ApplyOutcome(
    val appliedHome: Boolean = false,
    val appliedLock: Boolean = false,
    val error: Exception? = null,
    val usedStreamFallback: Boolean = false,
) {
    val appliedAny: Boolean get() = appliedHome || appliedLock
}

/**
 * Decode budget for the source bitmap. The peak also holds Coil's decode copy and the cropped
 * output bitmap, so half the heap is split between the two source copies and the output; the floor
 * scales down with small heaps instead of exceeding them.
 */
private fun decodeBudgetBytes(target: Size): Long {
    val maxMemory = Runtime.getRuntime().maxMemory().coerceAtLeast(1L)
    val outputBytes = target.width.toLong().coerceAtLeast(1L) *
        target.height.toLong().coerceAtLeast(1L) * BYTES_PER_PIXEL
    val sourceBudget = ((maxMemory / 2) - outputBytes).coerceAtLeast(0L) / 2
    val floor = min(MIN_DECODE_BUDGET_BYTES, maxMemory / 8).coerceAtLeast(1L)
    val ceiling = min(MAX_DECODE_BUDGET_BYTES, maxMemory / 2).coerceAtLeast(floor)
    return sourceBudget.coerceIn(floor, ceiling)
}

private const val MIN_DECODE_BUDGET_BYTES = 4L * 1024 * 1024
private const val MAX_DECODE_BUDGET_BYTES = 64L * 1024 * 1024
private const val BYTES_PER_PIXEL = 4L
private const val MAX_DECODE_DIMENSION = 4096f
private const val FALLBACK_WIDTH = 1080
private const val FALLBACK_HEIGHT = 1920
