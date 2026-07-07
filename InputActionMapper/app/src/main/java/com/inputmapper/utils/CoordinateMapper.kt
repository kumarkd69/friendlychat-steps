package com.inputmapper.utils

/**
 * Validation + mapping helpers for tap coordinates.
 *
 * The UI accepts a design space of 0..[MAX_X] by 0..[MAX_Y]; [mapToScreen] converts a stored
 * coordinate into the actual device pixel space so the preview and the dispatched gesture line up.
 */
object CoordinateMapper {

    const val MAX_X = 2560
    const val MAX_Y = 1440

    data class Point(val x: Int, val y: Int)

    /** True when [x],[y] are within the accepted design bounds. */
    fun isValid(x: Int, y: Int): Boolean = x in 0..MAX_X && y in 0..MAX_Y

    /** Parses free text into a validated [Point], or null if it is not a valid coordinate. */
    fun parse(xText: String, yText: String): Point? {
        val x = xText.trim().toIntOrNull() ?: return null
        val y = yText.trim().toIntOrNull() ?: return null
        return if (isValid(x, y)) Point(x, y) else null
    }

    /**
     * Maps a design-space coordinate onto a real screen of [screenWidth] x [screenHeight] pixels.
     * The result is always clamped to the screen so a dispatched gesture never lands off-display.
     */
    fun mapToScreen(x: Int, y: Int, screenWidth: Int, screenHeight: Int): Point {
        if (screenWidth <= 0 || screenHeight <= 0) return Point(0, 0)
        val mappedX = (x.toFloat() / MAX_X * screenWidth).toInt().coerceIn(0, screenWidth - 1)
        val mappedY = (y.toFloat() / MAX_Y * screenHeight).toInt().coerceIn(0, screenHeight - 1)
        return Point(mappedX, mappedY)
    }
}
