package com.example

import com.example.data.CameraAnchor
import com.example.data.CutoutConfidence
import com.example.data.IslandActivityMode
import com.example.data.IslandSettings
import com.example.overlay.CameraPositionEngine
import com.example.overlay.IslandStateBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraPositionEngineTest {

    @Test
    fun infinixCenterPunchHole_centersPillExactlyOnLens() {
        // Representative 1080x2436 display with 3.0x density and center punch-hole lens at y=28..96
        val metrics = CameraPositionEngine.computeMetricsFromRects(
            left = 506,
            top = 28,
            right = 574,
            bottom = 96,
            screenWidthPx = 1080,
            screenHeightPx = 2436,
            density = 3.0f,
            rotationDegrees = 0,
            statusBarHeightPx = 114,
            safeInsetTopPx = 102,
            deviceModel = "Infinix X6895",
        )

        assertTrue(metrics.detected)
        assertEquals(CutoutConfidence.EXACT_BOUNDING_RECT, metrics.confidence)
        assertEquals(CameraAnchor.CENTER, metrics.anchor)
        assertEquals(540f, metrics.cutoutCenterXPx, 0.5f)
        assertEquals(62f, metrics.cutoutCenterYPx, 0.5f)

        val settings = IslandSettings(useAutoCutoutAlignment = true, offsetXDp = 0f, offsetYDp = 0f)
        val layout = CameraPositionEngine.resolveOverlayLayout(
            metrics = metrics,
            settings = settings,
            targetWidthDp = 114f,
            targetHeightDp = 32f,
        )

        // Pill center must match exact physical lens center (540, 62)
        assertEquals(540f, layout.pillCenterXPx, 0.5f)
        assertEquals(62f, layout.pillCenterYPx, 0.5f)
        assertEquals(540 - (layout.pillWidthPx / 2), layout.windowLeftPx)
        assertEquals(62 - (layout.pillHeightPx / 2), layout.windowTopPx)
    }

    @Test
    fun leftPunchHole_detectsLeftAnchor() {
        val metrics = CameraPositionEngine.computeMetricsFromRects(
            left = 40,
            top = 24,
            right = 104,
            bottom = 88,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = 2.75f,
            rotationDegrees = 0,
            statusBarHeightPx = 100,
            safeInsetTopPx = 92,
        )
        assertEquals(CameraAnchor.LEFT, metrics.anchor)
    }

    @Test
    fun rightPunchHole_detectsRightAnchor() {
        val metrics = CameraPositionEngine.computeMetricsFromRects(
            left = 960,
            top = 24,
            right = 1024,
            bottom = 88,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = 2.75f,
            rotationDegrees = 0,
            statusBarHeightPx = 100,
            safeInsetTopPx = 92,
        )
        assertEquals(CameraAnchor.RIGHT, metrics.anchor)
    }

    @Test
    fun calibrationOffsets_shiftPillPredictably() {
        val metrics = CameraPositionEngine.computeMetricsFromRects(
            left = 500,
            top = 30,
            right = 580,
            bottom = 90,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = 3.0f,
            rotationDegrees = 0,
            statusBarHeightPx = 108,
            safeInsetTopPx = 96,
        )
        val settings = IslandSettings(
            useAutoCutoutAlignment = true,
            offsetXDp = 5f,
            offsetYDp = -2f,
        )
        val layout = CameraPositionEngine.resolveOverlayLayout(
            metrics = metrics,
            settings = settings,
            targetWidthDp = 120f,
            targetHeightDp = 32f,
        )
        assertEquals(540f + 15f, layout.pillCenterXPx, 0.5f)
        assertEquals(60f - 6f, layout.pillCenterYPx, 0.5f)
    }

    @Test
    fun safeInsetFallback_setsConfidenceAndCenters() {
        val metrics = CameraPositionEngine.computeSafeInsetFallback(
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = 3.0f,
            rotationDegrees = 0,
            statusBarHeightPx = 108,
            safeInsetTopPx = 108,
        )
        assertTrue(metrics.detected)
        assertEquals(CutoutConfidence.SAFE_INSET_FALLBACK, metrics.confidence)
        assertEquals(CameraAnchor.CENTER, metrics.anchor)
    }

    @Test
    fun expandedStates_areLargerThanCompactIdlePill() {
        val settings = IslandSettings(pillWidthDp = 114f, pillHeightDp = 32f)
        val (idleW, idleH) = IslandStateBridge.targetPillSizeDp(settings, IslandActivityMode.IDLE, false)
        val (musicW, musicH) = IslandStateBridge.targetPillSizeDp(settings, IslandActivityMode.MUSIC, true)
        val (unlockW, unlockH) = IslandStateBridge.targetPillSizeDp(settings, IslandActivityMode.UNLOCKING, false)
        assertTrue(musicW > idleW && musicH > idleH)
        assertTrue(unlockW > idleW && unlockH > idleH)
    }

    @Test
    fun tickOneSecond_advancesOnlyActiveCounters() {
        IslandStateBridge.resetTimer(10)
        IslandStateBridge.resetStopwatch()
        IslandStateBridge.stopRecording()

        // Nothing active -> no changes
        IslandStateBridge.tickOneSecond()
        assertEquals(10, IslandStateBridge.timerSeconds.value)
        assertEquals(0, IslandStateBridge.stopwatchSeconds.value)

        // Start timer + stopwatch
        IslandStateBridge.toggleTimerRunning()
        IslandStateBridge.toggleStopwatchRunning()
        IslandStateBridge.tickOneSecond()
        assertEquals(9, IslandStateBridge.timerSeconds.value)
        assertEquals(1, IslandStateBridge.stopwatchSeconds.value)

        // Clean reset
        IslandStateBridge.resetTimer(90)
        IslandStateBridge.resetStopwatch()
    }
}
