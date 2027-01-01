package com.mangawt.satrancasistani

import org.junit.Assert.assertEquals
import org.junit.Test

class BoardMapperTest {
    @Test
    fun usesBottomCenterNearThePieceBaseForSquareMapping() {
        val piece = BoardMapper.Piece(
            centerX = 120.0,
            centerY = 80.0,
            confidence = 0.91,
            bbox = doubleArrayOf(100.0, 40.0, 140.0, 140.0)
        )

        val contact = BoardMapper.contactPoint(piece)

        assertEquals(120.0, contact.first, 0.001)
        assertEquals(136.0, contact.second, 0.001)
    }

    @Test
    fun contactPointStaysInsideShortBoundingBoxes() {
        val piece = BoardMapper.Piece(
            centerX = 10.0,
            centerY = 10.0,
            confidence = 0.8,
            bbox = doubleArrayOf(5.0, 10.0, 15.0, 11.0)
        )

        val contact = BoardMapper.contactPoint(piece)

        assertEquals(10.0, contact.first, 0.001)
        assertEquals(10.0, contact.second, 0.001)
    }
}
