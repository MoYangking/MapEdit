package com.mapeditor.ui.controller

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.Action
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.actions.Actions
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.Timer
import com.mapeditor.command.commands.ReorderLayerCommand
import com.mapeditor.core.EditorContext
import com.mapeditor.core.models.map.LayerData
import com.mapeditor.event.MapEvent
import com.mapeditor.event.UiEvent
import com.mapeditor.ui.components.button.LayerButtonView
import com.mapeditor.ui.components.button.LayerManagerItem
import com.mapeditor.ui.components.list.ExplorerList
import com.mapeditor.ui.components.list.ReorderableList
import com.mapeditor.ui.framework.EventSubscriptions
import com.mapeditor.ui.framework.UiGestureConfig
import com.mapeditor.ui.panels.RightSideDrawer
import com.mapeditor.ui.themes.EditorMetrics
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class RightSideDrawerController(private val view: RightSideDrawer, private val context: EditorContext) : Disposable {

    private val subscriptions = EventSubscriptions()
    private val reorderableList = ReorderableList(view.layerList.scrollPane)
    private val tmpVec2 = Vector2()

    private companion object {
        private const val REORDER_PREVIEW_ANIM_SECONDS = 0.12f
        private const val PREVIEW_TICK_SEC = 0.25f
    }

    private var buttonWidth: Float = 0f
    private var buttonHeight: Float = 0f
    private var previewScale: Float = 1f

    private var previewTickTask: Timer.Task? = null
    private var dirtyLayerIndex: Int = -1
    private var forceRefreshIcons: Boolean = false

    fun updateLayerButtons() {
        view.resizeToolbar()

        val screenW = Gdx.graphics.width.toFloat()
        val screenH = Gdx.graphics.height.toFloat()

        buttonWidth = screenW * 2f / 3f * 0.8f
        buttonHeight = screenH * 1f / 3f * 0.8f
        val hadExistingViews = view.layerList.contentTable.children.size > 0
        val previousPreviewScale = previewScale
        previewScale = computePreviewScale(buttonWidth, buttonHeight)
        forceRefreshIcons = hadExistingViews && previewScale != previousPreviewScale

        // itemHeight 用于列表布局的“行高步进”，包含旧实现中的 space(10f) 视觉间距。
        view.layerList.setItemHeight(buttonHeight)
        view.layerList.setItemSpacing(EditorMetrics.spacing)
        try {
            view.layerList.setData(buildLayerManagerItems())
        } finally {
            forceRefreshIcons = false
        }

        view.layout()
    }

    private fun buildLayerManagerItems(): List<LayerManagerItem> {
        val layers = context.renderingManager.layerRenderers
        val objectGroups = context.renderingManager.objectGroupRenderers

        val items = ArrayList<LayerManagerItem>(layers.size + objectGroups.size)
        layers.forEach { items.add(LayerManagerItem.TileLayer(it)) }
        objectGroups.forEach { items.add(LayerManagerItem.ObjectGroup(it)) }
        return items
    }

    init {
        // Prevent the ScrollPane from "stealing" touch focus during small finger jitter before long-press triggers.
        // This is important on mobile, otherwise flick-scroll may cancel the child gesture listener.
        view.layerList.scrollPane.setFlickScrollTapSquareSize(UiGestureConfig.tapSquareSize)
        view.layerList.scrollPane.setCancelTouchFocus(false)

        view.layerListAdapter = object : ExplorerList.Adapter<LayerManagerItem, LayerButtonView> {
            override fun createView(item: LayerManagerItem): LayerButtonView {
                val layerButton = LayerButtonView(
                    item.displayName,
                    item.renderToTexture(previewScale),
                    buttonWidth,
                    buttonHeight,
                    0.8f,
                    item
                )

                layerButton.layoutManager.setTxtSize((buttonHeight * 0.18f).coerceAtLeast(20f))

                // 可见性切换：使用 ClickListener（避免用 deltaTime 做时间戳）
                layerButton.viewImage.addListener(object : ClickListener() {
                    override fun clicked(event: InputEvent?, x: Float, y: Float) {
                        layerButton.isVisibleItem = !layerButton.isVisibleItem
                        event?.stop() // 避免冒泡触发图层选择/拖拽
                    }
                })

                layerButton.addListener(LayerItemDragListener(layerButton))
                return layerButton
            }

            override fun bindView(view: LayerButtonView, item: LayerManagerItem, index: Int, itemHeight: Float) {
                val previousIdentity = view.item.identity
                view.updateLabelText(item.displayName)

                view.item = item
                if (forceRefreshIcons || previousIdentity !== item.identity) {
                    view.updateIconTexture(item.renderToTexture(previewScale))
                }
                view.resize(buttonWidth, buttonHeight)

                view.isVisibleItem = item.isVisible
                view.isSelect = when (item) {
                    is LayerManagerItem.TileLayer -> context.renderingManager.layerRenderers.indexOf(item.renderer) == context.layerManager.currentLayerIndex
                    is LayerManagerItem.ObjectGroup -> false
                }

                view.layoutManager.setTxtSize((buttonHeight * 0.18f).coerceAtLeast(20f))
            }
        }

        updateLayerButtons()

        view.backButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                // Close directly to avoid event-bus dependency for core navigation.
                view.slidePanelContainer.close()
                onDrawerVisibilityChanged()
            }
        })

        view.addButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                addNewLayer()
            }
        })

        // Keep UI in sync with data changes (including undo/redo).
        subscriptions.on<MapEvent.LayerReordered> { _ -> Gdx.app.postRunnable { updateLayerButtons() } }
        subscriptions.on<MapEvent.LayerAdded> { _ -> Gdx.app.postRunnable { updateLayerButtons() } }
        subscriptions.on<MapEvent.LayerRemoved> { _ -> Gdx.app.postRunnable { updateLayerButtons() } }
        subscriptions.on<MapEvent.ObjectGroupAdded> { _ -> Gdx.app.postRunnable { updateLayerButtons() } }
        subscriptions.on<MapEvent.ObjectGroupRemoved> { _ -> Gdx.app.postRunnable { updateLayerButtons() } }
        subscriptions.on<MapEvent.LayerChanged> { _ -> Gdx.app.postRunnable { refreshSelection() } }
        subscriptions.on<MapEvent.LayerContentChanged> { e -> onLayerContentChanged(e) }

        subscriptions.on<UiEvent.PanelEvent.ToggleRightPanel> { _ -> Gdx.app.postRunnable { onDrawerVisibilityChanged() } }
        subscriptions.on<UiEvent.PanelEvent.OpenRightPanel> { _ -> Gdx.app.postRunnable { onDrawerVisibilityChanged() } }
        subscriptions.on<UiEvent.PanelEvent.CloseRightPanel> { _ -> Gdx.app.postRunnable { onDrawerVisibilityChanged() } }
    }

    private fun onLayerContentChanged(event: MapEvent.LayerContentChanged) {
        if (event.layerIndex != context.layerManager.currentLayerIndex) return

        dirtyLayerIndex = event.layerIndex
        if (!view.slidePanelContainer.isOpen()) return

        ensurePreviewTickTaskRunning()
    }

    private fun onDrawerVisibilityChanged() {
        if (!view.slidePanelContainer.isOpen()) {
            stopPreviewTickTask()
            return
        }

        renderDirtyLayerPreviewIfNeeded()
    }

    private fun ensurePreviewTickTaskRunning() {
        if (previewTickTask != null) return

        val task = object : Timer.Task() {
            override fun run() {
                if (!view.slidePanelContainer.isOpen()) {
                    stopPreviewTickTask()
                    return
                }

                val layerIndex = dirtyLayerIndex
                if (layerIndex < 0) {
                    stopPreviewTickTask()
                    return
                }

                if (layerIndex != context.layerManager.currentLayerIndex) {
                    dirtyLayerIndex = -1
                    stopPreviewTickTask()
                    return
                }

                val renderer = context.renderingManager.layerRenderers.getOrNull(layerIndex)
                if (renderer == null) {
                    dirtyLayerIndex = -1
                    stopPreviewTickTask()
                    return
                }

                renderer.renderToFrameBuffer(previewScale)
                dirtyLayerIndex = -1
            }
        }

        previewTickTask = task
        Timer.schedule(task, PREVIEW_TICK_SEC, PREVIEW_TICK_SEC)
    }

    private fun renderDirtyLayerPreviewIfNeeded() {
        val layerIndex = dirtyLayerIndex
        if (layerIndex < 0) return
        if (layerIndex != context.layerManager.currentLayerIndex) {
            dirtyLayerIndex = -1
            return
        }

        context.renderingManager.layerRenderers.getOrNull(layerIndex)?.renderToFrameBuffer(previewScale)
        dirtyLayerIndex = -1
    }

    private fun stopPreviewTickTask() {
        previewTickTask?.cancel()
        previewTickTask = null
    }

    private fun addNewLayer() {
        val w = context.mapData.width
        val h = context.mapData.height
        val nextIndex = context.mapData.layers.size + 1

        val layer = LayerData().apply {
            name = "新图层 $nextIndex"
            width = w
            height = h
            isVisible = true
            opacity = 1f

            data.encoding = "csv"
            data.compression = ""
            data.tileIds.clear()
            val total = (w * h).coerceAtLeast(0)
            repeat(total) { data.tileIds.add(0) }
        }

        context.addLayer(layer)
        context.setCurrentLayer(context.renderingManager.layerRenderers.size - 1)
    }

    private fun computePreviewScale(buttonWidth: Float, buttonHeight: Float): Float {
        val mapPxW = (context.mapData.width * context.mapData.tileWidth).toFloat()
        val mapPxH = (context.mapData.height * context.mapData.tileHeight).toFloat()
        val maxMapPx = max(mapPxW, mapPxH).coerceAtLeast(1f)

        val maxPreviewPx = min(
            256f,
            max(96f, min(buttonWidth, buttonHeight) * 0.6f)
        )

        return (maxPreviewPx / maxMapPx).coerceIn(0.05f, 1f)
    }

    private fun selectLayer(button: LayerButtonView) {
        val renderer = button.tileLayerRenderer ?: return
        val index = context.renderingManager.layerRenderers.indexOf(renderer)
        if (index < 0) return

        context.setCurrentLayer(index)
        refreshSelection()
    }

    private fun refreshSelection() {
        val selectedIndex = context.layerManager.currentLayerIndex
        view.layerList.contentTable.children.forEach { actor ->
            val btn = actor as? LayerButtonView ?: return@forEach
            val renderer = btn.tileLayerRenderer
            btn.isSelect = renderer != null && context.renderingManager.layerRenderers.indexOf(renderer) == selectedIndex
        }
    }

    private inner class LayerItemDragListener(
        private val itemView: LayerButtonView
    ) : InputListener() {
        private var pressedPointer = -1
        private var pressed = false
        private var dragging = false
        private var dragStartIndex = -1
        private var dragStartSlotIndex = -1
        private var previewToIndex = -1

        private var startStageX = 0f
        private var startStageY = 0f
        private var lastStageX = 0f
        private var lastStageY = 0f

        private var pendingLongPressAction: Action? = null

        // Drag preview animation uses the "slots" (original layout positions) as stable targets.
        private val slotActors = mutableListOf<LayerButtonView>()
        private var slotX = FloatArray(0)
        private var slotY = FloatArray(0)
        private var slotCenterY = FloatArray(0)
        private val slotIndexByActor = mutableMapOf<LayerButtonView, Int>()

        override fun touchDown(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int): Boolean {
            if (pressed) return false
            if (pointer == 0 && button != 0) return false

            pressed = true
            pressedPointer = pointer
            dragging = false
            dragStartIndex = -1
            dragStartSlotIndex = -1
            previewToIndex = -1

            startStageX = event?.stageX ?: 0f
            startStageY = event?.stageY ?: 0f
            lastStageX = startStageX
            lastStageY = startStageY

            scheduleLongPress()
            return true
        }

        override fun touchDragged(event: InputEvent?, x: Float, y: Float, pointer: Int) {
            if (!pressed || pointer != pressedPointer) return

            val stageX = event?.stageX ?: return
            val stageY = event.stageY

            val deltaY = stageY - lastStageY
            lastStageX = stageX
            lastStageY = stageY

            if (dragging) {
                itemView.moveBy(0f, deltaY)
                updatePreviewIndex()
                reorderableList.autoScroll(itemView.y + itemView.height / 2f)
                event.stop() // Prevent ScrollPane from processing drag as scroll while reordering.
                return
            }

            // If the user starts scrolling (large move) before long-press, cancel reorder intent.
            if (distanceFromStart(stageX, stageY) > UiGestureConfig.tapSquareSize) {
                cancelLongPress()
            }
        }

        override fun touchUp(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int) {
            if (pointer != pressedPointer) return

            pressed = false
            cancelLongPress()

            if (dragging) {
                event?.stop()
                finishDrag()
                return
            }

            // Treat as click only when finger didn't move much.
            val stageX = event?.stageX ?: startStageX
            val stageY = event?.stageY ?: startStageY
            if (distanceFromStart(stageX, stageY) <= UiGestureConfig.tapSquareSize) {
                selectLayer(itemView)
            }
        }

        private fun scheduleLongPress() {
            cancelLongPress()
            val action = Actions.sequence(
                Actions.delay(UiGestureConfig.longPressSeconds),
                Actions.run {
                    if (!pressed || dragging) return@run
                    if (distanceFromStart(lastStageX, lastStageY) > UiGestureConfig.tapSquareSize) return@run
                    startDrag()
                }
            )
            pendingLongPressAction = action
            itemView.addAction(action)
        }

        private fun cancelLongPress() {
            val action = pendingLongPressAction ?: return
            itemView.removeAction(action)
            pendingLongPressAction = null
        }

        private fun startDrag() {
            val renderer = itemView.tileLayerRenderer ?: return
            val fromIndex = context.renderingManager.layerRenderers.indexOf(renderer)
            if (fromIndex < 0) return

            // Freeze layout positions for stable drop-index calculations.
            view.layerList.contentTable.validate()
            captureSlots()
            dragStartSlotIndex = slotIndexByActor[itemView] ?: -1
            previewToIndex = dragStartSlotIndex

            dragStartIndex = fromIndex
            dragging = true
            view.layerList.scrollPane.cancel()
            view.layerList.scrollPane.isScroll = false
            itemView.toFront()
        }

        private fun finishDrag() {
            val fromIndex = dragStartIndex
            dragging = false
            view.layerList.scrollPane.isScroll = true

            if (fromIndex < 0) {
                Gdx.app.postRunnable { updateLayerButtons() }
                return
            }

            val toIndex = if (previewToIndex >= 0) {
                previewToIndex
            } else {
                // Fallback: 在混合列表中避免误算到对象组索引，直接保持原位置
                fromIndex
            }

            if (toIndex != fromIndex) {
                context.commandManager.execute(ReorderLayerCommand(context.layerManager, fromIndex, toIndex))
            }

            // Rebuild list to keep UI/data consistent and reset any manual position tweaks.
            Gdx.app.postRunnable { updateLayerButtons() }
        }

        private fun distanceFromStart(stageX: Float, stageY: Float): Float {
            val dx = stageX - startStageX
            val dy = stageY - startStageY
            return sqrt(dx * dx + dy * dy)
        }

        private fun captureSlots() {
            slotActors.clear()
            slotIndexByActor.clear()

            val children = view.layerList.contentTable.children
            for (i in 0 until children.size) {
                val child = children[i] as? LayerButtonView ?: continue
                // 只允许拖拽排序“普通瓦片图层”，对象组不参与排序
                if (child.tileLayerRenderer == null) continue
                slotActors.add(child)
            }

            // Top->bottom order by centerY (larger y is higher).
            slotActors.sortByDescending { it.y + it.height / 2f }

            slotX = FloatArray(slotActors.size)
            slotY = FloatArray(slotActors.size)
            slotCenterY = FloatArray(slotActors.size)

            for (i in slotActors.indices) {
                val actor = slotActors[i]
                slotIndexByActor[actor] = i
                slotX[i] = actor.x
                slotY[i] = actor.y
                slotCenterY[i] = actor.y + actor.height / 2f
            }
        }

        private fun updatePreviewIndex() {
            if (!dragging) return
            if (slotActors.size <= 1) return
            if (dragStartSlotIndex !in slotActors.indices) return

            tmpVec2.set(lastStageX, lastStageY)
            view.layerList.contentTable.stageToLocalCoordinates(tmpVec2)
            val pointerY = tmpVec2.y

            var aboveCount = 0
            for (i in slotActors.indices) {
                if (i == dragStartSlotIndex) continue
                if (slotCenterY[i] > pointerY) aboveCount++
            }

            val candidate = aboveCount.coerceIn(0, slotActors.size - 1)
            if (candidate == previewToIndex) return

            previewToIndex = candidate
            animatePreview(dragStartSlotIndex, previewToIndex)
        }

        private fun animatePreview(fromIndex: Int, toIndex: Int) {
            if (fromIndex == toIndex) {
                // Reset siblings back to original slots.
                for (i in slotActors.indices) {
                    val actor = slotActors[i]
                    if (actor == itemView) continue
                    actor.clearActions()
                    actor.addAction(
                        Actions.moveTo(slotX[i], slotY[i], REORDER_PREVIEW_ANIM_SECONDS, Interpolation.sineOut)
                    )
                }
                return
            }

            for (i in slotActors.indices) {
                val actor = slotActors[i]
                if (actor == itemView) continue

                val targetSlot = when {
                    fromIndex < toIndex && i in (fromIndex + 1)..toIndex -> i - 1
                    fromIndex > toIndex && i in toIndex until fromIndex -> i + 1
                    else -> i
                }

                actor.clearActions()
                actor.addAction(
                    Actions.moveTo(slotX[targetSlot], slotY[targetSlot], REORDER_PREVIEW_ANIM_SECONDS, Interpolation.sineOut)
                )
            }
        }
    }

    override fun dispose() {
        stopPreviewTickTask()
        subscriptions.dispose()
        view.layerListAdapter = null
    }
}
