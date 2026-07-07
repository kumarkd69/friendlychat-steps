package com.inputmapper

import com.inputmapper.utils.CoordinateMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoordinateMapperTest {

    @Test
    fun isValid_acceptsInBounds() {
        assertTrue(CoordinateMapper.isValid(0, 0))
        assertTrue(CoordinateMapper.isValid(2560, 1440))
        assertTrue(CoordinateMapper.isValid(1280, 720))
    }

    @Test
    fun isValid_rejectsOutOfBounds() {
        assertFalse(CoordinateMapper.isValid(-1, 0))
        assertFalse(CoordinateMapper.isValid(0, -1))
        assertFalse(CoordinateMapper.isValid(2561, 0))
        assertFalse(CoordinateMapper.isValid(0, 1441))
    }

    @Test
    fun parse_returnsPointForValidInput() {
        val point = CoordinateMapper.parse(" 100 ", "200")
        assertEquals(CoordinateMapper.Point(100, 200), point)
    }

    @Test
    fun parse_returnsNullForNonNumeric() {
        assertNull(CoordinateMapper.parse("abc", "10"))
        assertNull(CoordinateMapper.parse("", ""))
    }

    @Test
    fun parse_returnsNullForOutOfBounds() {
        assertNull(CoordinateMapper.parse("5000", "10"))
    }

    @Test
    fun mapToScreen_scalesAndClamps() {
        // Center of design space maps to center of screen.
        val center = CoordinateMapper.mapToScreen(1280, 720, 1080, 2400)
        assertEquals(540, center.x)
        assertEquals(1200, center.y)

        // Max design coordinate clamps to the last on-screen pixel.
        val corner = CoordinateMapper.mapToScreen(2560, 1440, 1080, 2400)
        assertEquals(1079, corner.x)
        assertEquals(2399, corner.y)
    }

    @Test
    fun mapToScreen_handlesInvalidScreen() {
        assertEquals(CoordinateMapper.Point(0, 0), CoordinateMapper.mapToScreen(100, 100, 0, 0))
    }
}
