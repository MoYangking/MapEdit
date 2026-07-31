package com.mapeditor.ui.components.list

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.mapeditor.ui.components.ScrollPane
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * 文件管理器式的列表组件：以数据源为中心（setData/refresh），由 Adapter 创建/绑定可复用的 item view。
 *
 * - 内置 [ScrollPane] 与 [contentTable]
 * - 支持三种模式：
 *   - FORCE_ALL：显示所有 item（不虚拟化）
 *   - FORCE_VIRTUALIZED：强制虚拟化
 *   - AUTO：当数据量超过可视范围时启用虚拟化
 *
 * 约定：绑定前会设置 [Actor.userObject] 为当前 item，便于 click listener 只注册一次并从 userObject 取数据。
 */
class ExplorerList<T, V : Actor>(
    itemHeight: Float,
    private val bufferItems: Int = 2,
    private val mode: Mode = Mode.AUTO,
    private val resetScrollOnSetData: Boolean = false,
    itemSpacing: Float = 0f,
    private val adapter: Adapter<T, V>
) : Table() {

    enum class Mode { AUTO, FORCE_ALL, FORCE_VIRTUALIZED }

    interface Adapter<T, V : Actor> {
        fun createView(item: T): V
        fun bindView(view: V, item: T, index: Int, itemHeight: Float)
        fun onViewRecycled(view: V) {}
    }

    val contentTable: Table = Table().apply { top().left() }
    val scrollPane: ScrollPane = ScrollPane(contentTable).apply {
        setScrollingDisabled(true, false)
        setFadeScrollBars(false)
        setOverscroll(false, false)
        setScrollBarPositions(true, true)
    }

    private var itemHeight: Float = itemHeight
    private var itemSpacing: Float = itemSpacing.coerceAtLeast(0f)
    private var allData: List<T> = emptyList()

    private val activeViews = mutableListOf<V>()
    private val recycledViews = java.util.ArrayDeque<V>()

    private var currentStartIndex: Int = 0
    private var lastScrollY: Float = Float.NaN
    private var lastViewportHeight: Float = Float.NaN
    private var currentMaxVisibleItems: Int = 0

    init {
        top().left()
        add(scrollPane).expand().fill()
    }

    fun setData(data: List<T>) {
        allData = data

        if (resetScrollOnSetData) {
            resetScroll()
        } else {
            currentStartIndex = currentStartIndex.coerceIn(0, max(0, allData.size - 1))
        }

        if (currentMaxVisibleItems == 0) {
            currentMaxVisibleItems = calculateMaxVisibleItems()
        }

        setupVisualization(rebind = true)
    }

    /**
     * 仅重新绑定/重排当前 active views（不重置滚动）。
     */
    fun refresh() {
        if (currentMaxVisibleItems == 0) {
            currentMaxVisibleItems = calculateMaxVisibleItems()
        }
        setupVisualization(rebind = true)
    }

    fun setItemHeight(height: Float) {
        if (height <= 0f) return
        itemHeight = height
        // 触发重新计算可见项目数
        currentMaxVisibleItems = 0
        lastViewportHeight = Float.NaN
    }

    fun setItemSpacing(spacing: Float) {
        itemSpacing = spacing.coerceAtLeast(0f)
        currentMaxVisibleItems = 0
        lastViewportHeight = Float.NaN
        lastScrollY = Float.NaN
    }

    fun dispose() {
        contentTable.clear()
        activeViews.forEach { adapter.onViewRecycled(it) }
        recycledViews.forEach { adapter.onViewRecycled(it) }
        activeViews.clear()
        recycledViews.clear()
        allData = emptyList()
        currentStartIndex = 0
    }

    override fun act(delta: Float) {
        super.act(delta)

        if (!shouldUseVirtualization()) return

        val viewportHeight = scrollPane.height
        if (viewportHeight != lastViewportHeight) {
            lastViewportHeight = viewportHeight
            currentMaxVisibleItems = calculateMaxVisibleItems()
            setupVirtualization(rebind = true)
        }

        val currentScrollY = scrollPane.scrollY
        if (currentScrollY != lastScrollY) {
            lastScrollY = currentScrollY
            updateVisibleRange()
        }
    }

    private fun itemStep(): Float = (itemHeight + itemSpacing).coerceAtLeast(1f)

    private fun calculateMaxVisibleItems(): Int {
        val viewportHeight = scrollPane.height
        if (viewportHeight <= 0f) return 10
        val inViewport = ceil(viewportHeight / itemStep()).toInt().coerceAtLeast(1)
        return (inViewport + bufferItems * 2).coerceAtLeast(1)
    }

    private fun shouldUseVirtualization(): Boolean {
        return when (mode) {
            Mode.FORCE_ALL -> false
            Mode.FORCE_VIRTUALIZED -> allData.isNotEmpty()
            Mode.AUTO -> currentMaxVisibleItems > 0 && allData.size > currentMaxVisibleItems
        }
    }

    private fun setupVisualization(rebind: Boolean) {
        if (allData.isEmpty()) {
            clearList()
            return
        }

        if (!shouldUseVirtualization() || mode == Mode.FORCE_ALL) {
            showAllItems(rebind)
        } else {
            setupVirtualization(rebind)
        }
    }

    private fun clearList() {
        contentTable.clear()
        // 保留 view 到池中，便于后续复用
        while (activeViews.isNotEmpty()) {
            recycleView(activeViews.removeAt(activeViews.lastIndex))
        }
        currentStartIndex = 0
    }

    private fun obtainView(sampleItem: T): V {
        val pooled = recycledViews.pollFirst()
        return pooled ?: adapter.createView(sampleItem)
    }

    private fun recycleView(view: V) {
        adapter.onViewRecycled(view)
        recycledViews.addLast(view)
    }

    private fun showAllItems(rebind: Boolean) {
        // 调整 active view 数量
        while (activeViews.size < allData.size) {
            activeViews.add(obtainView(allData[activeViews.size]))
        }
        while (activeViews.size > allData.size) {
            recycleView(activeViews.removeAt(activeViews.lastIndex))
        }

        if (rebind) {
            for (i in allData.indices) {
                val item = allData[i]
                val view = activeViews[i]
                view.userObject = item
                adapter.bindView(view, item, i, itemHeight)
                view.isVisible = true
            }
        }

        contentTable.clear()
        for (view in activeViews) {
            contentTable.add(view).height(itemHeight).padBottom(itemSpacing).expandX().left().top().row()
        }
    }

    private fun setupVirtualization(rebind: Boolean) {
        val targetCount = min(currentMaxVisibleItems.coerceAtLeast(1), allData.size)

        while (activeViews.size < targetCount) {
            activeViews.add(obtainView(allData[0]))
        }
        while (activeViews.size > targetCount) {
            recycleView(activeViews.removeAt(activeViews.lastIndex))
        }

        updateStartIndexFromScroll()
        if (rebind) {
            bindVisibleViews()
        }
        layoutVirtualized()
    }

    private fun updateStartIndexFromScroll() {
        if (allData.isEmpty() || activeViews.isEmpty()) {
            currentStartIndex = 0
            return
        }

        val maxStartIndex = max(0, allData.size - activeViews.size)
        val rawIndex = (scrollPane.scrollY / itemStep()).toInt() - bufferItems
        currentStartIndex = rawIndex.coerceIn(0, maxStartIndex)
    }

    private fun bindVisibleViews() {
        for (visibleIndex in activeViews.indices) {
            val dataIndex = currentStartIndex + visibleIndex
            val view = activeViews[visibleIndex]
            if (dataIndex in allData.indices) {
                val item = allData[dataIndex]
                view.userObject = item
                adapter.bindView(view, item, dataIndex, itemHeight)
                view.isVisible = true
            } else {
                view.isVisible = false
            }
        }
    }

    private fun updateVisibleRange() {
        if (allData.isEmpty() || activeViews.isEmpty()) return

        val oldStart = currentStartIndex
        updateStartIndexFromScroll()
        if (currentStartIndex == oldStart) return

        bindVisibleViews()
        layoutVirtualized()
    }

    private fun layoutVirtualized() {
        val step = itemStep()
        val topSpacerHeight = currentStartIndex * step
        val visibleCount = activeViews.count { it.isVisible }
        val bottomSpacerHeight = max(0f, (allData.size - currentStartIndex - visibleCount) * step)

        contentTable.clear()

        if (topSpacerHeight > 0f) {
            contentTable.add().height(topSpacerHeight).expandX().fillX().row()
        }

        activeViews.forEach { view ->
            if (view.isVisible) {
                contentTable.add(view).height(itemHeight).padBottom(itemSpacing).expandX().left().top().row()
            }
        }

        if (bottomSpacerHeight > 0f) {
            contentTable.add().height(bottomSpacerHeight).expandX().fillX().row()
        }
    }

    private fun resetScroll() {
        currentStartIndex = 0
        scrollPane.scrollY = 0f
        scrollPane.updateVisualScroll()
        lastScrollY = 0f
    }
}
