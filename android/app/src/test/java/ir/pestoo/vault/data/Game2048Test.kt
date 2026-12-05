package ir.pestoo.vault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Game2048Test {

    private fun board(vararg rows: IntArray): Game2048 {
        val game = Game2048(4)
        game.load(rows.flatMap { it.toList() }.toIntArray())
        return game
    }

    @Test
    fun `merges a pair once and keeps the sum`() {
        val game = board(
            intArrayOf(2, 2, 0, 0),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
        )
        game.move(Game2048.Direction.LEFT)
        assertEquals(4, game.valueAt(0, 0))
        assertEquals(4, game.score)
    }

    @Test
    fun `does not merge the newly created tile again`() {
        // 2 2 2 2 must become 4 4, never 8.
        val game = board(
            intArrayOf(2, 2, 2, 2),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
        )
        game.move(Game2048.Direction.LEFT)
        assertEquals(4, game.valueAt(0, 0))
        assertEquals(4, game.valueAt(0, 1))
        assertEquals(8, game.score)
    }

    @Test
    fun `compacts without merging unequal values`() {
        val game = board(
            intArrayOf(2, 0, 4, 0),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
        )
        game.move(Game2048.Direction.LEFT)
        assertEquals(2, game.valueAt(0, 0))
        assertEquals(4, game.valueAt(0, 1))
        assertEquals(0, game.score)
    }

    @Test
    fun `moving right mirrors the result`() {
        val game = board(
            intArrayOf(2, 2, 0, 0),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
        )
        game.move(Game2048.Direction.RIGHT)
        assertEquals(4, game.valueAt(0, 3))
    }

    @Test
    fun `moving up and down work on columns`() {
        val up = board(
            intArrayOf(2, 0, 0, 0),
            intArrayOf(2, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
        )
        up.move(Game2048.Direction.UP)
        assertEquals(4, up.valueAt(0, 0))

        val down = board(
            intArrayOf(2, 0, 0, 0),
            intArrayOf(2, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
        )
        down.move(Game2048.Direction.DOWN)
        assertEquals(4, down.valueAt(3, 0))
    }

    @Test
    fun `a move that changes nothing reports false`() {
        val game = board(
            intArrayOf(2, 4, 8, 16),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0),
        )
        assertFalse(game.move(Game2048.Direction.LEFT))
        assertTrue(game.move(Game2048.Direction.RIGHT))
    }

    @Test
    fun `game over is detected on a full board with no merges`() {
        val game = board(
            intArrayOf(2, 4, 2, 4),
            intArrayOf(4, 2, 4, 2),
            intArrayOf(2, 4, 2, 4),
            intArrayOf(4, 2, 4, 2),
        )
        assertTrue(game.isOver())
    }

    @Test
    fun `a full board with a merge available is not over`() {
        val game = board(
            intArrayOf(2, 2, 4, 8),
            intArrayOf(4, 8, 16, 32),
            intArrayOf(2, 4, 8, 16),
            intArrayOf(4, 8, 16, 32),
        )
        assertFalse(game.isOver())
    }
}
