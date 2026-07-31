package com.mapeditor.tools

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.mapeditor.event.Events
import com.mapeditor.command.commands.TileEditCommand
import com.mapeditor.core.EditorContext

/**
 * 填充工具实现
 */
class FillTool(
    context: EditorContext,
    var brushSize: Int = 1
) : AbstractTool("填充", null, context) {
    private var isLongPress = false
    private val boundaryThreshold = 400f
    private val maxAutoScrollSpeed = 20f
    private var lastTileX = -1
    private var lastTileY = -1
    // 不再需要监听瓦片ID变更事件
    override fun onTouchDown(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            isLongPress = false

            val coords = screenToTileCoordinates(x, y)
            lastTileX = coords.x.toInt()
            lastTileY = coords.y.toInt()

            return false
        }

        return false
    }

    override fun onDrag(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            val coords = screenToTileCoordinates(x, y)
            val tileX = coords.x.toInt()
            val tileY = coords.y.toInt()

            if (isLongPress && (tileX != lastTileX || tileY != lastTileY)) {
                lastTileX = tileX
                lastTileY = tileY
                fillTiles(tileX, tileY)
                autoScrollIfNearBoundary(x, y)
                return true
            }
        }

        return false
    }

    override fun onTouchUp(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            if (!isLongPress) {
                val coords = screenToTileCoordinates(x, y)
                fillTiles(coords.x.toInt(), coords.y.toInt())
            }
            isLongPress = false
            allowMapZooming = true
            allowMapDragging = true
            return true
        }

        return false
    }

    override fun render(batch: Batch, parentAlpha: Float) {

    }

    private fun fillTiles(centerX: Int, centerY: Int) {
        val startX = centerX - brushSize / 2
        val startY = centerY - brushSize / 2
        val endX = startX + brushSize
        val endY = startY + brushSize

        val tiles = mutableListOf<Triple<Int, Int, Int>>()

        for (y in startY until endY) {
            for (x in startX until endX) {
                if (isValidTileCoordinate(x, y)) {
                    tiles.add(Triple(x, y, context.selectedTileId))
                }
            }
        }



        if (tiles.isNotEmpty()) {
            val command = TileEditCommand(context.getCurrentLayerRenderer(), tiles, context.mapData)
            context.commandManager.execute(command)
        }
    }

    private fun autoScrollIfNearBoundary(x: Float, y: Float) {
        val camera = context.mapCamera
        val viewportWidth = camera.viewportWidth
        val viewportHeight = camera.viewportHeight
        val zoom = camera.zoom

        var scrollX = 0f
        var scrollY = 0f

        // 水平方向自动滚动
        if (x < boundaryThreshold) {
            scrollX = -maxAutoScrollSpeed * (boundaryThreshold - x) / boundaryThreshold * zoom
        } else if (x > viewportWidth - boundaryThreshold) {
            scrollX = maxAutoScrollSpeed * (x - (viewportWidth - boundaryThreshold)) / boundaryThreshold * zoom
        }

        // 垂直方向自动滚动
        if (y < boundaryThreshold) {
            scrollY = -maxAutoScrollSpeed * (boundaryThreshold - y) / boundaryThreshold * zoom
        } else if (y > viewportHeight - boundaryThreshold) {
            scrollY = maxAutoScrollSpeed * (y - (viewportHeight - boundaryThreshold)) / boundaryThreshold * zoom
        }

        // 应用滚动
        if (scrollX != 0f || scrollY != 0f) {
            camera.translate(scrollX, scrollY)
            camera.update()
        }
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

    override fun onLongPress(event: InputEvent?,x: Float, y: Float): Boolean {
        isLongPress = true
        val coords = screenToTileCoordinates(x, y)
        fillTiles(coords.x.toInt(), coords.y.toInt())
        allowMapDragging = false
        allowMapZooming = false

        return true
    }

    override fun dispose() {

    }
}
