package com.example.turnipcrossing

import com.example.turnipcrossing.domain.OcrToken
import com.example.turnipcrossing.domain.TurnipLogParser
import org.junit.Assert.assertEquals
import org.junit.Test

class TurnipLogParserTest {
    @Test
    fun readsPortalLogAndLeavesFutureSlotEmpty() {
        val tokens = buildList {
            add(token("16:38", 40, 20))
            add(token("85", 900, 20))
            add(token("AM", 40, 700))
            add(token("PM", 40, 780))
            listOf("12/21", "12/22", "12/23", "12/24", "12/25", "12/26").forEachIndexed { index, date ->
                add(token(date, 160 + index * 120, 640))
            }
            listOf(96, 86, 78, 70, 189, 195).forEachIndexed { index, price ->
                add(token(price.toString(), 160 + index * 120, 700))
            }
            listOf(91, 82, 74, 130, 602).forEachIndexed { index, price ->
                add(token(price.toString(), 160 + index * 120, 780))
            }
        }
        assertEquals(
            listOf(96, 91, 86, 82, 78, 74, 70, 130, 189, 602, 195, null),
            TurnipLogParser.parse(tokens, 1600),
        )
    }

    @Test
    fun fullwidthDigitsAreAccepted() {
        val tokens = listOf(
            token("AM", 20, 400),
            token("PM", 20, 470),
            token("１２/２１", 140, 340),
            token("１２/２２", 260, 340),
            token("９６", 140, 400),
            token("９１", 140, 470),
            token("８６", 260, 400),
            token("８２", 260, 470),
        )
        val parsed = TurnipLogParser.parse(tokens, 1000)
        assertEquals(96, parsed[0])
        assertEquals(91, parsed[1])
        assertEquals(86, parsed[2])
        assertEquals(82, parsed[3])
    }

    private fun token(text: String, x: Int, y: Int) = OcrToken(text, x - 24, y - 16, x + 24, y + 16)
}
