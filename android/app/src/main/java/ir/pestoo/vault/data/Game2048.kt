package ir.pestoo.vault.data

/**
 * A small, self-contained 2048 game used as a cover screen.
 *
 * Pure Kotlin with no Android types so the move logic can be unit tested —
 * a broken game would be an obvious tell that the app is not what it claims.
 */
class Game2048(val size: Int = 4) {

    private val cells = IntArray(size * size)
    var score: Int = 0
        private set

    init {
        reset()
    }

    fun snapshot(): List<Int> = cells.toList()

    fun valueAt(row: Int, col: Int): Int = cells[row * size + col]

    fun reset() {
        cells.fill(0)
        score = 0
        spawn()
        spawn()
    }

    /**
     * Moves every line once. A line must be compacted and merged exactly one
     * time: running a second pass would merge the freshly created tiles again
     * (2 2 2 2 would become 8 instead of 4 4).
     */
    fun move(direction: Direction): Boolean {
        val before = cells.copyOf()
        when (direction) {
            Direction.LEFT -> for (row in 0 until size) writeRow(row, merge(readRow(row)))
            Direction.RIGHT -> for (row in 0 until size) writeRow(row, merge(readRow(row).reversed()).reversed())
            Direction.UP -> for (col in 0 until size) writeCol(col, merge(readCol(col)))
            Direction.DOWN -> for (col in 0 until size) writeCol(col, merge(readCol(col).reversed()).reversed())
        }
        val changed = !before.contentEquals(cells)
        if (changed) spawn()
        return changed
    }

    private fun readRow(row: Int): List<Int> = (0 until size).map { cells[row * size + it] }

    private fun writeRow(row: Int, values: List<Int>) {
        values.forEachIndexed { col, value -> cells[row * size + col] = value }
    }

    private fun readCol(col: Int): List<Int> = (0 until size).map { cells[it * size + col] }

    private fun writeCol(col: Int, values: List<Int>) {
        values.forEachIndexed { row, value -> cells[row * size + col] = value }
    }

    /** Compacts non-zero values to the front, then merges equal neighbours once. */
    private fun merge(line: List<Int>): List<Int> {
        val compact = line.filter { it != 0 }
        val out = mutableListOf<Int>()
        var index = 0
        while (index < compact.size) {
            val current = compact[index]
            val next = compact.getOrNull(index + 1)
            if (next != null && next == current) {
                val merged = current * 2
                out += merged
                score += merged
                index += 2
            } else {
                out += current
                index += 1
            }
        }
        while (out.size < size) out += 0
        return out
    }

    private fun spawn() {
        val empty = cells.indices.filter { cells[it] == 0 }
        if (empty.isEmpty()) return
        // 90% twos, 10% fours, like the original game.
        cells[empty.random()] = if ((0..9).random() == 0) 4 else 2
    }

    fun isOver(): Boolean {
        if (cells.any { it == 0 }) return false
        for (row in 0 until size) {
            for (col in 0 until size) {
                val value = valueAt(row, col)
                if (col + 1 < size && valueAt(row, col + 1) == value) return false
                if (row + 1 < size && valueAt(row + 1, col) == value) return false
            }
        }
        return true
    }

    /** Test-only helper so a board can be set up deterministically. */
    internal fun load(values: IntArray) {
        require(values.size == cells.size)
        values.copyInto(cells)
    }

    enum class Direction { LEFT, RIGHT, UP, DOWN }
}
