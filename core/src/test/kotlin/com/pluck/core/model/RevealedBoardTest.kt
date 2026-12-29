package com.pluck.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RevealedBoardTest {

    @Test fun encode_then_decode_round_trips() {
        val board = RevealedBoard(
            listOf(
                RevealedBoardRow(row = 1, multiplier = 1.23, bombColumns = listOf(2)),
                RevealedBoardRow(row = 5, multiplier = 4.02, bombColumns = listOf(1, 3)),
                RevealedBoardRow(row = 10, multiplier = 349.68, bombColumns = listOf(0, 1, 2, 3)),
            ),
        )
        val decoded = RevealedBoard.decode(board.encode())
        assertEquals(board, decoded)
    }

    @Test fun encode_shape_is_stable_and_locale_independent() {
        val board = RevealedBoard(
            listOf(RevealedBoardRow(row = 5, multiplier = 4.02, bombColumns = listOf(1, 3))),
        )
        // row:multiplier(2dp, dot):cols(csv)
        assertEquals("5:4.02:1,3", board.encode())
    }

    @Test fun empty_board_round_trips_through_blank() {
        assertEquals("", RevealedBoard.EMPTY.encode())
        assertTrue(RevealedBoard.decode("").isEmpty)
        assertTrue(RevealedBoard.decode(null).isEmpty)
    }

    @Test fun a_row_with_no_bomb_keeps_an_empty_column_list() {
        val board = RevealedBoard(listOf(RevealedBoardRow(row = 2, multiplier = 1.54, bombColumns = emptyList())))
        assertEquals("2:1.54:", board.encode())
        val decoded = RevealedBoard.decode(board.encode())
        assertEquals(1, decoded.rows.size)
        assertTrue(decoded.rows[0].bombColumns.isEmpty())
        assertEquals(1.54, decoded.rows[0].multiplier, 1e-9)
    }

    @Test fun an_unresolved_row_index_is_zero_and_survives() {
        val board = RevealedBoard(listOf(RevealedBoardRow(row = 0, multiplier = 11.18, bombColumns = listOf(4))))
        assertEquals(board, RevealedBoard.decode(board.encode()))
    }

    @Test fun garbled_fields_are_dropped_not_thrown() {
        // middle entry has too few fields; it is skipped, the valid ones survive.
        val decoded = RevealedBoard.decode("1:1.23:2|garbage|5:4.02:1,3")
        assertEquals(2, decoded.rows.size)
        assertEquals(1, decoded.rows[0].row)
        assertEquals(5, decoded.rows[1].row)
    }
}
