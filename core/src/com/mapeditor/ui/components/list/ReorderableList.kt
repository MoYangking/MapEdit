package com.mapeditor.ui.components.list

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.utils.SnapshotArray
import com.mapeditor.ui.components.ScrollPane
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Helper for long-press reorder interactions inside a scroll pane.
 *
 * This is intentionally UI-framework-agnostic (no Skin).
 */
class ReorderableList(
    private val scrollPane: ScrollPane,
    private val minScrollSpeed: Float = 10f,
    private val maxScrollSpeed: Float = 100f,
    private val sensitiveAreaRatio: Float = 0.2f
) {
    /**
     * Compute the target insertion index (top->bottom order) for a dragged item.
     *
     * @return index in range [0, otherItemsCount] (compatible with remove+add semantics).
     */
    fun computeDropIndex(children: SnapshotArray<Actor>, dragged: Actor, draggedCenterY: Float): Int {
        val others = mutableListOf<Actor>()
        for (i in 0 until children.size) {
            val child = children[i]
            if (child == dragged) continue
            if (!child.isVisible) continue
            others.add(child)
        }

        // Sort top->bottom by centerY (larger y is higher).
        others.sortByDescending { it.y + it.height / 2f }

        val aboveCount = others.count { (it.y + it.height / 2f) > draggedCenterY }
        return aboveCount.coerceIn(0, others.size)
    }

    fun autoScroll(draggedCenterY: Float) {
        val bottomY = abs(scrollPane.maxY - scrollPane.scrollY)
        val topY = bottomY + scrollPane.height

        val sensitiveAreaSize = scrollPane.height * sensitiveAreaRatio

        if (draggedCenterY < bottomY + sensitiveAreaSize) {
            val distance = bottomY + sensitiveAreaSize - draggedCenterY
            val dynamicSpeed = minScrollSpeed + (maxScrollSpeed - minScrollSpeed) * (distance / sensitiveAreaSize)
            scrollPane.amountY = min(scrollPane.amountY + dynamicSpeed, scrollPane.maxY)
        }

        if (draggedCenterY > topY - sensitiveAreaSize) {
            val distance = draggedCenterY - (topY - sensitiveAreaSize)
            val dynamicSpeed = minScrollSpeed + (maxScrollSpeed - minScrollSpeed) * (distance / sensitiveAreaSize)
            scrollPane.amountY = max(scrollPane.amountY - dynamicSpeed, 0f)
        }
    }
}
