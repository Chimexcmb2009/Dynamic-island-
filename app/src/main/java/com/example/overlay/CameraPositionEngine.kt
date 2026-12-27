package com.example.overlay

import android.content.Context
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.DisplayCutout
import android.view.Surface
import android.view.WindowInsets
import android.view.WindowManager
import com.example.data.CameraAnchor
import com.example.data.CutoutConfidence
import com.example.data.CutoutMetrics
import com.example.data.IslandSettings
import com.example.data.ResolvedIslandLayout
import kotlin.math.roundToInt

/**
 * Adaptive camera/punch-hole positioning engine using real WindowMetrics,
 * WindowInsets, DisplayCutout.boundingRects, display rotation, and density.
 *
 * All geometry math is pure and unit-testable via [computeMetricsFromRects]
 * and [resolveOverlayLayout].
 */
object CameraPositionEngine {

    /**
     * Reads live display metrics and DisplayCutout directly from [WindowManager],
     * so overlay services can align accurately even if no Activity was opened.
     */
    fun measureFromWindowManager(
        context: Context,
        windowManager: WindowManager?,
        fallbackCutout: DisplayCutout? = null,
    ): CutoutMetrics {
        val dm = context.resources.displayMetrics
        val density = dm.density.coerceAtLeast(0.5f)
        val rotation = readRotationDegrees(context)
        val model = "${Build.MANUFACTURER} ${Build.MODEL}".trim()

        var widthPx = dm.widthPixels
        var heightPx = dm.heightPixels
        var statusBarHeightPx = readSystemStatusBarHeightPx(context)
        var cutout: DisplayCutout? = fallbackCutout

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null) {
            try {
                val wm = windowManager.currentWindowMetrics
                widthPx = wm.bounds.width()
                heightPx = wm.bounds.height()
                val insets = wm.windowInsets
                val statusInsets = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
                if (statusInsets.top > 0) statusBarHeightPx = statusInsets.top
                if (cutout == null) cutout = insets.displayCutout
            } catch (_: Exception) {
                // Fall back to resource metrics safely
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && cutout != null) {
            val rects = cutout.boundingRects
            val topRect = selectPrimaryTopCutout(rects, widthPx, heightPx)
            if (topRect != null) {
                return computeMetricsFromRects(
                    left = topRect.left,
                    top = topRect.top,
                    right = topRect.right,
                    bottom = topRect.bottom,
                    screenWidthPx = widthPx,
                    screenHeightPx = heightPx,
                    density = density,
                    rotationDegrees = rotation,
                    statusBarHeightPx = statusBarHeightPx,
                    safeInsetTopPx = cutout.safeInsetTop,
                    deviceModel = model,
                )
            }
            if (cutout.safeInsetTop > 0) {
                return computeSafeInsetFallback(
                    screenWidthPx = widthPx,
                    screenHeightPx = heightPx,
                    density = density,
                    rotationDegrees = rotation,
                    statusBarHeightPx = statusBarHeightPx,
                    safeInsetTopPx = cutout.safeInsetTop,
                    deviceModel = model,
                )
            }
        }

        return CutoutMetrics(
            detected = false,
            confidence = CutoutConfidence.MANUAL_CALIBRATION,
            anchor = CameraAnchor.CENTER,
            screenWidthPx = widthPx,
            screenHeightPx = heightPx,
            density = density,
            rotationDegrees = rotation,
            statusBarHeightPx = statusBarHeightPx,
            safeInsetTopPx = statusBarHeightPx,
            suggestedWidthDp = 114f,
            suggestedHeightDp = 32f,
            suggestedOffsetYDp = 0f,
            suggestedOffsetXDp = 0f,
            deviceModel = model,
        )
    }

    /**
     * Picks the camera punch-hole rectangle closest to the top edge of the display.
     * Filters out empty rects or bottom/navigation cutouts.
     */
    private fun selectPrimaryTopCutout(
        rects: List<Rect>,
        screenWidthPx: Int,
        screenHeightPx: Int,
    ): Rect? {
        val maxTopThreshold = (screenHeightPx * 0.25f).roundToInt().coerceAtLeast(160)
        return rects
            .filter { it.width() > 0 && it.height() > 0 && it.top <= maxTopThreshold }
            .minByOrNull { it.top * 10000 + kotlin.math.abs(it.centerX() - screenWidthPx / 2) }
    }

    /**
     * Pure calculation from an actual punch-hole bounding rectangle.
     * Centers the Dynamic Island horizontally AND vertically on the lens center.
     */
    fun computeMetricsFromRects(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        rotationDegrees: Int,
        statusBarHeightPx: Int,
        safeInsetTopPx: Int,
        deviceModel: String = "",
    ): CutoutMetrics {
        val safeDensity = density.coerceAtLeast(0.5f)
        val centerX = (left + right) / 2f
        val widthRatio = if (screenWidthPx > 0) centerX / screenWidthPx else 0.5f

        val anchor = when {
            widthRatio < 0.36f -> CameraAnchor.LEFT
            widthRatio > 0.64f -> CameraAnchor.RIGHT
            else -> CameraAnchor.CENTER
        }

        val cutoutWidthDp = (right - left).coerceAtLeast(1) / safeDensity
        val cutoutHeightDp = (bottom - top).coerceAtLeast(1) / safeDensity

        // Wrap slightly beyond the physical lens bezel (authentic iPhone 16 capsule ratio)
        val suggestedHeightDp = (cutoutHeightDp + 10f).coerceIn(28f, 44f)
        val suggestedWidthDp = (cutoutWidthDp + 86f).coerceIn(106f, 168f)

        val idealOffsetX = if (anchor == CameraAnchor.CENTER && screenWidthPx > 0) {
            ((centerX - screenWidthPx / 2f) / safeDensity).coerceIn(-80f, 80f)
        } else {
            0f
        }

        return CutoutMetrics(
            detected = true,
            confidence = CutoutConfidence.EXACT_BOUNDING_RECT,
            anchor = anchor,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            density = safeDensity,
            rotationDegrees = rotationDegrees,
            statusBarHeightPx = statusBarHeightPx,
            safeInsetTopPx = safeInsetTopPx.coerceAtLeast(bottom),
            cutoutLeftPx = left,
            cutoutTopPx = top,
            cutoutRightPx = right,
            cutoutBottomPx = bottom,
            suggestedWidthDp = suggestedWidthDp,
            suggestedHeightDp = suggestedHeightDp,
            suggestedOffsetYDp = 0f, // Auto mode already centers directly on cutoutCenterYPx
            suggestedOffsetXDp = idealOffsetX,
            deviceModel = deviceModel,
        )
    }

    fun computeSafeInsetFallback(
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        rotationDegrees: Int,
        statusBarHeightPx: Int,
        safeInsetTopPx: Int,
        deviceModel: String = "",
    ): CutoutMetrics {
        val safeDensity = density.coerceAtLeast(0.5f)
        val effectiveTop = safeInsetTopPx.coerceAtLeast(statusBarHeightPx).coerceAtLeast(1)
        val heightDp = ((effectiveTop / safeDensity) * 0.72f).coerceIn(28f, 38f)
        return CutoutMetrics(
            detected = true,
            confidence = CutoutConfidence.SAFE_INSET_FALLBACK,
            anchor = CameraAnchor.CENTER,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            density = safeDensity,
            rotationDegrees = rotationDegrees,
            statusBarHeightPx = statusBarHeightPx,
            safeInsetTopPx = effectiveTop,
            cutoutLeftPx = (screenWidthPx / 2 - (12 * safeDensity).roundToInt()),
            cutoutTopPx = (effectiveTop * 0.16f).roundToInt(),
            cutoutRightPx = (screenWidthPx / 2 + (12 * safeDensity).roundToInt()),
            cutoutBottomPx = (effectiveTop * 0.84f).roundToInt(),
            suggestedWidthDp = 114f,
            suggestedHeightDp = heightDp,
            suggestedOffsetYDp = 0f,
            suggestedOffsetXDp = 0f,
            deviceModel = deviceModel,
        )
    }

    /**
     * Resolves exact screen-space WindowManager top-left pixel coordinates and
     * pill center coordinates for any target width/height, honoring user calibration.
     */
    fun resolveOverlayLayout(
        metrics: CutoutMetrics,
        settings: IslandSettings,
        targetWidthDp: Float,
        targetHeightDp: Float,
        screenWidthOverridePx: Int = metrics.screenWidthPx,
        densityOverride: Float = metrics.density,
    ): ResolvedIslandLayout {
        val density = densityOverride.coerceAtLeast(0.5f)
        val screenW = screenWidthOverridePx.coerceAtLeast(320)
        val pillW = (targetWidthDp * density).roundToInt().coerceIn(48, screenW)
        val pillH = (targetHeightDp * density).roundToInt().coerceIn(24, (screenW * 0.7f).roundToInt())

        val calX = settings.offsetXDp * density
        val calY = settings.offsetYDp * density

        val baseCenterX = when {
            settings.useAutoCutoutAlignment && metrics.detected -> metrics.cutoutCenterXPx
            settings.anchor == CameraAnchor.LEFT -> (20f * density) + (settings.pillWidthDp * density) / 2f
            settings.anchor == CameraAnchor.RIGHT -> screenW - (20f * density) - (settings.pillWidthDp * density) / 2f
            else -> screenW / 2f
        }

        val baseCenterY = when {
            settings.useAutoCutoutAlignment && metrics.detected -> metrics.cutoutCenterYPx
            else -> {
                val safeBar = metrics.statusBarHeightPx.coerceAtLeast((36f * density).roundToInt())
                safeBar / 2f
            }
        }

        val desiredCenterX = baseCenterX + calX
        val desiredCenterY = baseCenterY + calY

        // Keep horizontal expansion balanced around the camera lens while staying on-screen
        val rawLeft = (desiredCenterX - pillW / 2f).roundToInt()
        val maxLeft = (screenW - pillW).coerceAtLeast(0)
        val clampedLeft = rawLeft.coerceIn(0, maxLeft)

        // Never shift above the top hardware edge of the display
        val rawTop = (desiredCenterY - pillH / 2f).roundToInt()
        val clampedTop = rawTop.coerceAtLeast(0)

        return ResolvedIslandLayout(
            windowLeftPx = clampedLeft,
            windowTopPx = clampedTop,
            pillCenterXPx = desiredCenterX,
            pillCenterYPx = desiredCenterY,
            pillWidthPx = pillW,
            pillHeightPx = pillH,
            confidence = metrics.confidence,
        )
    }

    fun readRotationDegrees(context: Context): Int {
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
            ?: Surface.ROTATION_0
        return when (rotation) {
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
    }

    private fun readSystemStatusBarHeightPx(context: Context): Int {
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId)
        else (36f * context.resources.displayMetrics.density).roundToInt()
    }
}
