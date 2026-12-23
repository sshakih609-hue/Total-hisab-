package com.example

import com.example.data.MessageParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageParserTest {

    @Test
    fun parsesGluedMessageInheritingTopAndBottomPaise() {
        val result = MessageParser.parse("2.5034567.50")
        assertEquals(
            mapOf("2" to 50, "3" to 50, "4" to 50, "5" to 50, "6" to 50, "7" to 50),
            result.map1,
        )
        assertTrue(result.map2.isEmpty())
        assertTrue(result.map3.isEmpty())
        assertEquals(300, result.total)
        assertTrue(result.skippedTokens.isEmpty())
    }

    @Test
    fun parsesSpacedMessageInheritingTopAndBottomPaise() {
        val result = MessageParser.parse("2.50 3456 7.50")
        assertEquals(
            mapOf("2" to 50, "3" to 50, "4" to 50, "5" to 50, "6" to 50, "7" to 50),
            result.map1,
        )
        assertEquals(300, result.total)
        assertTrue(result.skippedTokens.isEmpty())
    }

    @Test
    fun parsesMultilineMessageInheritingTopAndBottomPaise() {
        val result = MessageParser.parse("2.50\n3456\n7.50")
        assertEquals(
            mapOf("2" to 50, "3" to 50, "4" to 50, "5" to 50, "6" to 50, "7" to 50),
            result.map1,
        )
        assertEquals(300, result.total)
        assertTrue(result.skippedTokens.isEmpty())
    }

    @Test
    fun parsesGluedThreeDotSegmentInheritingPaise() {
        val result = MessageParser.parse("2.503456.7.50")
        assertEquals(
            mapOf("2" to 50, "3" to 50, "4" to 50, "5" to 50, "6" to 50, "7" to 50),
            result.map1,
        )
        assertEquals(300, result.total)
        assertTrue(result.skippedTokens.isEmpty())
    }

    @Test
    fun parsesGluedJodiInheritingBelowPaise() {
        val result = MessageParser.parse("12.100345678.50")
        assertTrue(result.map1.isEmpty())
        assertEquals(
            mapOf("12" to 100, "34" to 50, "56" to 50, "78" to 50),
            result.map2,
        )
        assertEquals(250, result.total)
        assertTrue(result.skippedTokens.isEmpty())
    }

    @Test
    fun inheritsOnlyBelowOrOnlyAboveOrEmptyEquals() {
        val onlyBelow = MessageParser.parse("3456\n7.50")
        assertEquals(mapOf("3" to 50, "4" to 50, "5" to 50, "6" to 50, "7" to 50), onlyBelow.map1)
        assertEquals(250, onlyBelow.total)

        val onlyAbove = MessageParser.parse("2.50\n3456")
        assertEquals(mapOf("2" to 50, "3" to 50, "4" to 50, "5" to 50, "6" to 50), onlyAbove.map1)
        assertEquals(250, onlyAbove.total)

        val emptyEq = MessageParser.parse("2 = 50\n3 =\n4 = 50")
        assertEquals(mapOf("2" to 50, "3" to 50, "4" to 50), emptyEq.map1)
        assertEquals(150, emptyEq.total)

        val standaloneNoRate = MessageParser.parse("3456")
        assertEquals(0, standaloneNoRate.total)
        assertEquals(listOf("3", "4", "5", "6"), standaloneNoRate.skippedTokens)
    }

    @Test
    fun preservesNormalFormats() {
        val dotList = MessageParser.parse("1.2.3.50")
        assertEquals(mapOf("1" to 50, "2" to 50, "3" to 50), dotList.map1)
        assertEquals(150, dotList.total)

        val eq = MessageParser.parse("12 34 = 50")
        assertEquals(mapOf("12" to 50, "34" to 50), eq.map2)

        val sp = MessageParser.parse("1 sp 10")
        assertEquals(120, sp.s3)

        val fm = MessageParser.parse("12 fm 10")
        assertEquals(80, fm.s2)

        val hi = MessageParser.parse("12 34 रु 50 ने एकूण 100")
        assertEquals(mapOf("12" to 50, "34" to 50), hi.map2)
        assertEquals(100, hi.total)
    }
}
