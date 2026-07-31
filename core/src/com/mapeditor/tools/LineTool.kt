package com.mapeditor.tools

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.mapeditor.command.commands.TileEditCommand
import com.mapeditor.core.EditorContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * LineTool with long press trigger.
 * Long press will start line drawing.
 * A simple tap will be used for screen panning.
 */
class LineTool(
    context: EditorContext
) : AbstractTool("直线", null, context) {

    private val shapeRenderer = ShapeRenderer()
    private var startPoint = Vector2()
    private var endPoint = Vector2()
    private var isDrawing = false
    private var isLongPress = false
    private val boundaryThreshold = 400f
    private val maxAutoScrollSpeed = 20f
    private var previewTiles = mutableListOf<Triple<Int, Int, Int>>()
    // 不再需要监听瓦片ID变更事件
    override fun activate() {
        super.activate()
    }

    override fun onTouchDown(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            isLongPress = false
            isDrawing = false
            val coords = screenToTileCoordinates(x, y)
            startPoint.set(coords)
            endPoint.set(coords)
        }
        return false
    }

    override fun onDrag(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0 && isLongPress) {
            val coords = screenToTileCoordinates(x, y)
            endPoint.set(coords)
            updatePreviewTiles()
            autoScrollIfNearBoundary(x, y)
            return true
        }
        return false
    }

    override fun onTouchUp(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0) {
            if (!isLongPress) {
                // 单击时不执行任何操作
                return false
            }
            isDrawing = false
            drawLine()
            previewTiles.clear()
            isLongPress = false
            allowMapZooming = true
            allowMapDragging = true
            return true
        }
        return false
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
        isLongPress = true
        isDrawing = true
        val coords = screenToTileCoordinates(x, y)
        startPoint.set(coords)
        endPoint.set(coords)
        updatePreviewTiles()
        allowMapDragging = false
        allowMapZooming = false
        return true
    }

    override fun render(batch: Batch, parentAlpha: Float) {
        if (!isDrawing || previewTiles.isEmpty()) return

        val mapData = context.mapData
        val tileWidth = mapData.tileWidth
        val tileHeight = mapData.tileHeight

        // Save the current batch blend state
        val oldBlendSrcFunc = batch.blendSrcFunc
        val oldBlendDstFunc = batch.blendDstFunc

        // End current batch to reset OpenGL state
        batch.end()

        // Set up OpenGL blend state
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        // Begin batch with updated blend function
        batch.begin()
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        // 1. Render preview tiles for the line
        for (tile in previewTiles) {
            val tileX = tile.first
            val tileY = tile.second
            val textureInfo = mapData.getTileTextureInfo(tile.third)
            if (textureInfo != null) {
                val x = tileX * tileWidth
                val y = (mapData.height - tileY - 1) * tileHeight
                batch.setColor(1f, 1f, 1f, 0.8f)
                batch.draw(
                    textureInfo.texture,
                    x.toFloat(),
                    y.toFloat(),
                    tileWidth.toFloat(),
                    tileHeight.toFloat()
                )
                batch.setColor(1f, 1f, 1f, 1f)
            }
        }

        // End batch to render the selection outline
        batch.end()

        // 2. Render line preview (selection outline)
        shapeRenderer.projectionMatrix = context.mapCamera.combined
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line)
        shapeRenderer.color = Color(1f, 1f, 1f, 0.8f)
        Gdx.gl.glLineWidth(2f)

        for (tile in previewTiles) {
            val x = tile.first * tileWidth
            val y = (mapData.height - tile.second - 1) * tileHeight
            shapeRenderer.rect(
                x.toFloat(),
                y.toFloat(),
                tileWidth.toFloat(),
                tileHeight.toFloat()
            )
        }
        shapeRenderer.end()

        // Restore default line width and batch state
        Gdx.gl.glLineWidth(1f)
        batch.begin()
        batch.setBlendFunction(oldBlendSrcFunc, oldBlendDstFunc)
    }

    private fun updatePreviewTiles() {
        previewTiles.clear()

        val x1 = startPoint.x.roundToInt()
        val y1 = startPoint.y.roundToInt()
        val x2 = endPoint.x.roundToInt()
        val y2 = endPoint.y.roundToInt()

        val dx = abs(x2 - x1)
        val dy = abs(y2 - y1)
        val sx = if (x1 < x2) 1 else -1
        val sy = if (y1 < y2) 1 else -1
        var err = dx - dy

        var x = x1
        var y = y1

        while (true) {
            if (isValidTileCoordinate(x, y)) {
                previewTiles.add(Triple(x, y, context.selectedTileId))
            }
            if (x == x2 && y == y2) break
            val e2 = 2 * err
            if (e2 > -dy) {
                err -= dy
                x += sx
            }
            if (e2 < dx) {
                err += dx
                y += sy
            }
        }
    }

    private fun drawLine() {
        if (previewTiles.isNotEmpty()) {
            val command =
                TileEditCommand(context.getCurrentLayerRenderer(), previewTiles, context.mapData)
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
            scrollX =
                maxAutoScrollSpeed * (x - (viewportWidth - boundaryThreshold)) / boundaryThreshold * zoom
        }
        // 垂直方向自动滚动
        if (y < boundaryThreshold) {
            scrollY = -maxAutoScrollSpeed * (boundaryThreshold - y) / boundaryThreshold * zoom
        } else if (y > viewportHeight - boundaryThreshold) {
            scrollY =
                maxAutoScrollSpeed * (y - (viewportHeight - boundaryThreshold)) / boundaryThreshold * zoom
        }
        // 应用滚动
        if (scrollX != 0f || scrollY != 0f) {
            camera.translate(scrollX, scrollY)
            camera.update()
        }
    }

    override fun deactivate() {
        super.deactivate()
        isDrawing = false
        previewTiles.clear()
        isLongPress = false
    }

    /**
     * Dispose resources.
     */
    override fun dispose() {
        shapeRenderer.dispose()
    }
}

