package com.mapeditor.tools

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.mapeditor.command.commands.TileEditCommand
import com.mapeditor.core.EditorContext

/**
 * 橡皮擦工具实现
 */
class EraseTool(
    context: EditorContext,
    var brushSize: Int = 1
) : AbstractTool("橡皮擦", null, context) {

    private var lastTileX = -1
    private var lastTileY = -1
    private var isErasing = false

    override fun onTouchDown(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            val coords = screenToTileCoordinates(x, y)
            lastTileX = coords.x.toInt()
            lastTileY = coords.y.toInt()

            isErasing = true
            eraseTiles(lastTileX, lastTileY)

            return true
        }

        return false
    }

    override fun onDrag(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0 && isErasing) {
            val coords = screenToTileCoordinates(x, y)
            val tileX = coords.x.toInt()
            val tileY = coords.y.toInt()

            if (tileX != lastTileX || tileY != lastTileY) {
                lastTileX = tileX
                lastTileY = tileY
                eraseTiles(tileX, tileY)
            }

            return true
        }

        return false
    }

    override fun onTouchUp(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            isErasing = false
            return true
        }

        return false
    }

    override fun render(batch: Batch, parentAlpha: Float) {
        // 可以添加橡皮擦预览渲染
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
        TODO("Not yet implemented")
    }

    private fun eraseTiles(centerX: Int, centerY: Int) {
        val startX = centerX - brushSize / 2
        val startY = centerY - brushSize / 2
        val endX = startX + brushSize
        val endY = startY + brushSize

        val tiles = mutableListOf<Triple<Int, Int, Int>>()

        for (y in startY until endY) {
            for (x in startX until endX) {
                if (isValidTileCoordinate(x, y)) {
                    tiles.add(Triple(x, y, 0))  // 0 表示空瓦片
                }
            }
        }

        if (tiles.isNotEmpty()) {
            val command = TileEditCommand(context.getCurrentLayerRenderer(), tiles, context.mapData)
            context.commandManager.execute(command)
        }
    }

    override fun dispose() {
        // 清理资源

    }
}