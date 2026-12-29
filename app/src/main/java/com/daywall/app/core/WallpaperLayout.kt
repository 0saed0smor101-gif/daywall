package com.daywall.app.core

/** Number of lines (1..[MAX_LINES]) [text] needs at [textSize] within [width] pixels. */
fun interface LineCounter {
    fun count(text: String, textSize: Float, width: Int): Int
}

const val MAX_LINES = 2
const val LINE_HEIGHT = 1.45f
const val RAISE_AFTER = 5
const val HOME_BOTTOM = 0.78f
const val LOCK_BOTTOM = 0.86f

data class Row(
    val task: Task,
    val boxLeft: Float,
    val boxTop: Float,
    val textTop: Float,
    val height: Float,
)

data class Layout(
    val titleSize: Float,
    val titleBaseline: Float,
    val textSize: Float,
    val boxSize: Float,
    val textLeft: Float,
    val textWidth: Int,
    val rows: List<Row>,
    val hidden: Int,
    val moreTop: Float,
)

/**
 * Places the title and tasks. The lock screen leaves the top free for the clock. The home screen
 * lifts the list for each task past [RAISE_AFTER] and ends above the search bar. Text shrinks as the list grows; past the minimum size the
 * remaining tasks are reported in [Layout.hidden].
 */
fun layoutWallpaper(
    tasks: List<Task>,
    width: Int,
    height: Int,
    home: Boolean = false,
    lines: LineCounter,
): Layout {
    val raised = if (home) (tasks.size - RAISE_AFTER).coerceAtLeast(0) * 0.03f else 0f
    val top = height * (0.29f - raised).coerceAtLeast(0.14f)
    val bottom = height * if (home) HOME_BOTTOM else LOCK_BOTTOM
    val scales = listOf(1f, 0.9f, 0.8f, 0.72f, 0.65f)
    for (scale in scales) {
        val layout = place(tasks, width, lines, scale, top, bottom)
        if (layout.hidden == 0 || scale == scales.last()) return layout
    }
    error("unreachable")
}

private fun place(
    tasks: List<Task>,
    width: Int,
    lines: LineCounter,
    scale: Float,
    titleBaseline: Float,
    bottom: Float,
): Layout {
    val margin = width * 0.08f
    val titleSize = width * 0.068f
    val textSize = width * 0.058f * scale
    val boxSize = textSize * 1.05f
    val spacing = textSize * 0.6f
    val lineHeight = textSize * LINE_HEIGHT

    // RTL: checkbox on the right, text to its left.
    val boxLeft = width - margin - boxSize
    val textWidth = (boxLeft - textSize * 0.7f - margin).toInt()

    var y = titleBaseline + titleSize * 1.3f
    val rows = mutableListOf<Row>()
    for ((index, task) in tasks.withIndex()) {
        val rowHeight = lines.count(task.title, textSize, textWidth).coerceIn(1, MAX_LINES) * lineHeight
        // Keep one line free for the "+N" note unless this is the last task.
        val reserve = if (index == tasks.lastIndex) 0f else spacing + lineHeight
        if (y + rowHeight + reserve > bottom) break
        rows += Row(task, boxLeft, y + (lineHeight - boxSize) / 2, y, rowHeight)
        y += rowHeight + spacing
    }
    return Layout(titleSize, titleBaseline, textSize, boxSize, margin, textWidth, rows, tasks.size - rows.size, y)
}
