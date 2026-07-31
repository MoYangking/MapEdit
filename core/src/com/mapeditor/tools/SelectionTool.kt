package com.mapeditor.tools

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.Stage
import com.mapeditor.event.MapEvent
import com.mapeditor.command.commands.TileEditCommand
import com.mapeditor.core.EditorContext
import com.mapeditor.event.Events
import com.mapeditor.event.UiEvent
import com.mapeditor.ui.framework.EventSubscriptions
import com.mapeditor.ui.components.PasteConfirmMenu
import com.mapeditor.ui.components.SelectionMenu
import java.util.Timer
import java.util.TimerTask

/**
 * 选择工具实现，支持长按选择和拖动粘贴
 */
class SelectionTool(context: EditorContext) :
    AbstractTool("选择", null, context) {

    private val subscriptions = EventSubscriptions()
    private val shapeRenderer = ShapeRenderer()
    private var selectionStart = Vector2()
    private var selectionEnd = Vector2()
    private var isSelecting = false
    private var selectedArea: Rectangle? = null

    // 长按相关
    private val LONG_PRESS_DURATION = 500L // 长按判定时间（毫秒）
    private var longPressTimer: Timer? = null
    private var isLongPressed = false
    private var touchStartX = 0f
    private var touchStartY = 0f

    // 选择操作菜单
    private var selectionMenu: SelectionMenu
    private var pasteConfirmMenu: PasteConfirmMenu

    // 剪贴板，用于存储复制或剪切的瓦片数据
    private val clipboard = mutableListOf<Triple<Int, Int, Int>>()
    private var clipboardWidth = 0
    private var clipboardHeight = 0
    private var clipboardOriginX = 0
    private var clipboardOriginY = 0

    // 粘贴模式状态
    private var isPasteMode = false
    private var isCutOperation = false  // 标记是否为剪切操作
    private var isDraggingPaste = false // 标记是否正在拖动粘贴内容
    private var pastePreviewX = 0
    private var pastePreviewY = 0
    private var dragOffsetX = 0
    private var dragOffsetY = 0

    private val stageKeyListener = object : InputListener() {
        override fun keyDown(event: InputEvent?, keycode: Int): Boolean {
            if (keycode == Input.Keys.ESCAPE) {
                if (isPasteMode) {
                    cancelPasteMode()
                    return true
                } else if (selectedArea != null) {
                    clearSelection()
                    return true
                }
            }
            return false
        }
    }

    // 初始化菜单
    init {
        selectionMenu = SelectionMenu()
        pasteConfirmMenu = PasteConfirmMenu()

        // 添加ESC键监听，用于取消粘贴模式
        context.stage.addActor(selectionMenu)
        context.stage.addActor(pasteConfirmMenu)

        // 设置菜单的Z轴顺序，确保其显示在最上层
        selectionMenu.setZIndex(1000)
        pasteConfirmMenu.setZIndex(1000)
        context.stage.addListener(stageKeyListener)

        // 注册事件监听器（可回收）
        subscriptions.on<UiEvent.SelectionToolEvent.StartPasteMode> { event ->
            startPasteMode(event.isCut)
        }

        subscriptions.on<UiEvent.SelectionToolEvent.ConfirmPaste> { _ ->
            confirmPaste()
        }

        subscriptions.on<UiEvent.SelectionToolEvent.CancelPaste> { _ ->
            cancelPasteMode()
        }

        subscriptions.on<UiEvent.SelectionToolEvent.DeleteSelection> { _ ->
            deleteSelection()
        }

        subscriptions.on<UiEvent.SelectionToolEvent.HideSelectionMenu> { _ ->
            selectionMenu.hide()
        }
    }

    override fun onTouchDown(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            // 记录触摸开始位置
            touchStartX = x
            touchStartY = y

            // 如果菜单可见，点击其他区域隐藏菜单
            if (selectionMenu.isVisible) {
                selectionMenu.hide()
                return true
            }

            // 如果在粘贴模式下，检查是否点击在预览区域内
            if (isPasteMode) {
                val coords = screenToTileCoordinates(x, y)
                val tileX = coords.x.toInt()
                val tileY = coords.y.toInt()

                // 检查是否点击在预览区域内
                val isInPreviewArea = tileX >= pastePreviewX &&
                        tileX < pastePreviewX + clipboardWidth &&
                        tileY >= pastePreviewY &&
                        tileY < pastePreviewY + clipboardHeight

                if (isInPreviewArea) {
                    isDraggingPaste = true
                    // 计算拖动偏移
                    dragOffsetX = tileX - pastePreviewX
                    dragOffsetY = tileY - pastePreviewY
                } else {
                    // 点击在预览区域外，更新预览位置
                    pastePreviewX = tileX
                    pastePreviewY = tileY
                    // 隐藏任何可能显示的确认菜单
                    pasteConfirmMenu.hide()
                }
                return true
            }

            // 启动长按计时器
            isLongPressed = false
            startLongPressTimer(x, y)

            return true
        }

        return false
    }

    /**
     * 启动长按计时器
     */
    private fun startLongPressTimer(x: Float, y: Float) {
        cancelLongPressTimer()

        longPressTimer = Timer()
        longPressTimer!!.schedule(object : TimerTask() {
            override fun run() {
                Gdx.app.postRunnable {
                    if (!isSelecting && !isPasteMode) {
                        isLongPressed = true
                        startSelection(x, y)
                    }
                }
            }
        }, LONG_PRESS_DURATION)
    }

    /**
     * 取消长按计时器
     */
    private fun cancelLongPressTimer() {
        longPressTimer?.cancel()
        longPressTimer?.purge()
        longPressTimer = null
    }

    /**
     * 开始选择操作
     */
    private fun startSelection(x: Float, y: Float) {
        val coords = screenToTileCoordinates(x, y)
        selectionStart.set(coords)
        selectionEnd.set(coords)
        isSelecting = true
        selectedArea = null
    }

    override fun onDrag(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            // 如果移动距离过大，取消长按计时
            val distance = Vector2.dst(touchStartX, touchStartY, x, y)
            if (distance > 10 && !isLongPressed && !isSelecting) {
                cancelLongPressTimer()
                return false
            }

            // 如果正在选择，更新选择区域
            if (isSelecting) {
                val coords = screenToTileCoordinates(x, y)
                selectionEnd.set(coords)
                return true
            }

            // 如果正在拖动粘贴内容
            if (isPasteMode && isDraggingPaste) {
                val coords = screenToTileCoordinates(x, y)
                pastePreviewX = coords.x.toInt() - dragOffsetX
                pastePreviewY = coords.y.toInt() - dragOffsetY
                // 隐藏确认菜单，因为位置正在改变
                pasteConfirmMenu.hide()
                return true
            }
        }

        return false
    }

    override fun onTouchUp(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            // 取消长按计时器
            cancelLongPressTimer()

            // 如果正在拖动粘贴内容，结束拖动并显示确认菜单
            if (isPasteMode && isDraggingPaste) {
                isDraggingPaste = false
                // 显示确认菜单
                showPasteConfirmMenu(event.stageX, event.stageY)
                return true
            }

            // 如果在粘贴模式下，但不是拖动，显示确认菜单
            if (isPasteMode && !pasteConfirmMenu.isVisible) {
                showPasteConfirmMenu(event.stageX, event.stageY)
                return true
            }

            // 如果正在选择，完成选择
            if (isSelecting) {
                isSelecting = false

                // 创建选区矩形
                val left = Math.min(selectionStart.x, selectionEnd.x).toInt()
                val top = Math.min(selectionStart.y, selectionEnd.y).toInt()
                val width = Math.abs(selectionEnd.x - selectionStart.x).toInt() + 1
                val height = Math.abs(selectionEnd.y - selectionStart.y).toInt() + 1

                // 如果选择区域有效（不是单击）
                if (width > 1 || height > 1) {
                    selectedArea = Rectangle(left.toFloat(), top.toFloat(), width.toFloat(), height.toFloat())

                    // 发布选区选择事件
                    Events.fire(MapEvent.SelectionChanged(selectedArea!!))

                    // 显示操作菜单
                    val menuX = event.stageX + 10 // 偏移一点，避免遮挡选择区域
                    val menuY = event.stageY - 10
                    showSelectionMenu(menuX, menuY)
                } else {
                    // 单击时，不显示菜单，清除选择
                    clearSelection()
                }

                return true
            }
        }

        return false
    }

    override fun render(batch: Batch, parentAlpha: Float) {
        batch.end()

        // 设置投影矩阵
        shapeRenderer.projectionMatrix = context.mapCamera.combined

        // 绘制选择框
        if (isSelecting || selectedArea != null) {
            val mapData = context.mapData
            val tileWidth = mapData.tileWidth
            val tileHeight = mapData.tileHeight

            shapeRenderer.begin(ShapeRenderer.ShapeType.Line)
            shapeRenderer.color = Color.WHITE

            if (isSelecting) {
                // 绘制实时选择框
                val left = Math.min(selectionStart.x, selectionEnd.x).toInt()
                val top = Math.min(selectionStart.y, selectionEnd.y).toInt()
                val width = Math.abs(selectionEnd.x - selectionStart.x).toInt() + 1
                val height = Math.abs(selectionEnd.y - selectionStart.y).toInt() + 1

                shapeRenderer.rect(
                    left * tileWidth.toFloat(),
                    (mapData.height - top - height) * tileHeight.toFloat(),
                    width * tileWidth.toFloat(),
                    height * tileHeight.toFloat()
                )
            } else if (selectedArea != null && !isPasteMode) {
                // 绘制已选区域（在非粘贴模式下）
                val area = selectedArea!!

                shapeRenderer.rect(
                    area.x * tileWidth.toFloat(),
                    (mapData.height - area.y - area.height) * tileHeight.toFloat(),
                    area.width * tileWidth.toFloat(),
                    area.height * tileHeight.toFloat()
                )
            }

            shapeRenderer.end()
        }

        batch.begin()

        // 如果处于粘贴模式，渲染粘贴预览
        if (isPasteMode && clipboard.isNotEmpty()) {
            renderPastePreview(batch)
        }
    }

    /**
     * 渲染粘贴预览
     */
    private fun renderPastePreview(batch: Batch) {
        val mapData = context.mapData
        val tileWidth = mapData.tileWidth
        val tileHeight = mapData.tileHeight

        // 设置半透明效果
        val alpha = if (isDraggingPaste) 0.5f else 0.7f
        batch.setColor(1f, 1f, 1f, alpha)

        for (entry in clipboard) {
            val x = pastePreviewX + entry.first
            val y = pastePreviewY + entry.second
            val tileId = entry.third

            if (isValidTileCoordinate(x, y) && tileId > 0) {
                val textureInfo = mapData.getTileTextureInfo(tileId) ?: continue

                // 计算屏幕坐标进行绘制
                val screenX = x * tileWidth
                val screenY = (mapData.height - y - 1) * tileHeight

                batch.draw(
                    textureInfo.texture,
                    screenX.toFloat(),
                    screenY.toFloat(),
                    tileWidth.toFloat(),
                    tileHeight.toFloat()
                )
            }
        }

        // 绘制预览区域边框（用一个不同颜色的边框帮助用户定位）
        val previewWidth = clipboardWidth
        val previewHeight = clipboardHeight

        // 渲染矩形边框
        batch.end()
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line)
        // 拖动时使用不同颜色
        shapeRenderer.color = if (isDraggingPaste) Color.GREEN else Color.YELLOW
        shapeRenderer.rect(
            pastePreviewX * tileWidth.toFloat(),
            (mapData.height - pastePreviewY - previewHeight) * tileHeight.toFloat(),
            previewWidth * tileWidth.toFloat(),
            previewHeight * tileHeight.toFloat()
        )
        shapeRenderer.end()
        batch.begin()

        // 恢复颜色
        batch.setColor(1f, 1f, 1f, 1f)
    }

    /**
     * 获取当前选区
     */
    fun getSelection(): Rectangle? {
        return selectedArea
    }

    /**
     * 清除选区
     */
    fun clearSelection() {
        selectedArea = null
        selectionMenu.hide()
        pasteConfirmMenu.hide()
        Events.fire(MapEvent.SelectionCleared())
    }

    /**
     * 显示选择操作菜单
     */
    private fun showSelectionMenu(x: Float, y: Float) {
        // 触发显示选择菜单事件
        Events.fire(UiEvent.SelectionToolEvent.ShowSelectionMenu(Vector2(x, y)))
        selectionMenu.show(x, y)
    }

    /**
     * 显示粘贴确认菜单
     */
    private fun showPasteConfirmMenu(x: Float, y: Float) {
        pasteConfirmMenu.show(x + 10, y - 10)
    }

    /**
     * 开始粘贴模式
     * @param isCut 是否为剪切操作
     */
    fun startPasteMode(isCut: Boolean) {
        // 复制选区内容到剪贴板
        copyToClipboard()
        if (clipboard.isEmpty()) return

        // 标记为粘贴模式
        isPasteMode = true
        isCutOperation = isCut
        isDraggingPaste = false

        // 如果是剪切操作，删除原始内容
        if (isCut) {
            deleteSelection()
        }

        // 初始预览位置为选区右侧
        val selection = selectedArea ?: return
        pastePreviewX = (selection.x + selection.width).toInt()
        pastePreviewY = selection.y.toInt()
    }

    /**
     * 确认粘贴
     */
    fun confirmPaste() {
        if (!isPasteMode || clipboard.isEmpty()) return

        val tiles = mutableListOf<Triple<Int, Int, Int>>()

        for (entry in clipboard) {
            val x = pastePreviewX + entry.first
            val y = pastePreviewY + entry.second
            val tileId = entry.third

            if (isValidTileCoordinate(x, y)) {
                tiles.add(Triple(x, y, tileId))
            }
        }

        if (tiles.isNotEmpty()) {
            val command = TileEditCommand(context.getCurrentLayerRenderer(), tiles, context.mapData)
            context.commandManager.execute(command)

            // 设置新的选择区域
            selectedArea = Rectangle(
                pastePreviewX.toFloat(),
                pastePreviewY.toFloat(),
                clipboardWidth.toFloat(),
                clipboardHeight.toFloat()
            )

            Events.fire(MapEvent.SelectionChanged(selectedArea!!))
        }

        // 退出粘贴模式
        isPasteMode = false
        pasteConfirmMenu.hide()
    }

    /**
     * 取消粘贴模式
     */
    fun cancelPasteMode() {
        // 如果是剪切操作被取消，需要恢复原始数据
        if (isPasteMode && isCutOperation) {
            // 恢复原始选区的数据
            val tiles = mutableListOf<Triple<Int, Int, Int>>()

            for (entry in clipboard) {
                val x = clipboardOriginX + entry.first
                val y = clipboardOriginY + entry.second
                val tileId = entry.third

                if (isValidTileCoordinate(x, y)) {
                    tiles.add(Triple(x, y, tileId))
                }
            }

            if (tiles.isNotEmpty()) {
                val command = TileEditCommand(context.getCurrentLayerRenderer(), tiles, context.mapData)
                context.commandManager.execute(command)
            }
        }

        // 退出粘贴模式
        isPasteMode = false
        isDraggingPaste = false
        pasteConfirmMenu.hide()
    }

    /**
     * 将选区内容复制到剪贴板
     */
    private fun copyToClipboard() {
        clipboard.clear()

        val selection = selectedArea ?: return
        val mapData = context.mapData
        val layerIndex = context.layerManager.currentLayerIndex
        val layerData = mapData.layers[layerIndex]

        clipboardWidth = selection.width.toInt()
        clipboardHeight = selection.height.toInt()
        clipboardOriginX = selection.x.toInt()
        clipboardOriginY = selection.y.toInt()

        for (y in 0 until clipboardHeight) {
            for (x in 0 until clipboardWidth) {
                val tileX = clipboardOriginX + x
                val tileY = clipboardOriginY + y

                if (isValidTileCoordinate(tileX, tileY)) {
                    val index = tileX + tileY * mapData.width
                    val tileId = layerData.data.tileIds[index]
                    clipboard.add(Triple(x, y, tileId))
                }
            }
        }
    }

    /**
     * 删除选中区域的瓦片
     */
    fun deleteSelection() {
        val selection = selectedArea ?: return

        val tiles = mutableListOf<Triple<Int, Int, Int>>()

        for (y in 0 until selection.height.toInt()) {
            for (x in 0 until selection.width.toInt()) {
                val tileX = selection.x.toInt() + x
                val tileY = selection.y.toInt() + y

                if (isValidTileCoordinate(tileX, tileY)) {
                    tiles.add(Triple(tileX, tileY, 0)) // 0 表示空瓦片
                }
            }
        }

        if (tiles.isNotEmpty()) {
            val command = TileEditCommand(context.getCurrentLayerRenderer(), tiles, context.mapData)
            context.commandManager.execute(command)
        }
    }

    override fun deactivate() {
        super.deactivate()
        // 取消任何进行中的操作
        cancelLongPressTimer()
        if (isPasteMode) {
            cancelPasteMode()
        }
        clearSelection()
    }

    /**
     * 释放资源
     */
    override fun dispose() {
        shapeRenderer.dispose()
        cancelLongPressTimer()
        subscriptions.dispose()
        try {
            context.stage.removeListener(stageKeyListener)
        } catch (_: Exception) {
        }
        selectionMenu.remove()
        pasteConfirmMenu.remove()
    }

    override fun onScroll(
        event: InputEvent,
        x: Float,
        y: Float,
        amountX: Float,
        amountY: Float
    ): Boolean {
        return false
    }

    override fun onLongPress(event: InputEvent?, x: Float, y: Float): Boolean {
        // 此方法是从AbstractTool继承的，但我们使用自己的长按检测逻辑
        return false
    }
}
