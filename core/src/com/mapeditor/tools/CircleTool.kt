package com.mapeditor.tools

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.mapeditor.event.Events
import com.mapeditor.command.commands.TileEditCommand
import com.mapeditor.core.EditorContext
import kotlin.math.sqrt
import kotlin.math.roundToInt

/**
 * 圆形工具，长按确定圆心，拖动确定半径。
 * 预览阶段会用中点圆算法计算出圆周上的所有格子，
 * 单击仅作为拖拽操作，不会绘制。
 */
class CircleTool(
    context: EditorContext
) : AbstractTool("圆形", null, context) {

    private val shapeRenderer = ShapeRenderer()
    private var centerPoint = Vector2()
    private var edgePoint = Vector2()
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
            centerPoint.set(coords)
            edgePoint.set(coords)
        }
        return false
    }

    override fun onDrag(event: InputEvent, x: Float, y: Float, pointer: Int): Boolean {
        if (pointer == 0 && isLongPress) {
            val coords = screenToTileCoordinates(x, y)
            edgePoint.set(coords)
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
            drawCircle()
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
        centerPoint.set(coords)
        edgePoint.set(coords)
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

        // 保存当前batch状态
        val oldBlendSrcFunc = batch.blendSrcFunc
        val oldBlendDstFunc = batch.blendDstFunc

        // 结束batch以重置OpenGL状态
        batch.end()

        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        batch.begin()
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        // 1. 渲染圆形预览格子
        for (tile in previewTiles) {
            val tileX = tile.first
            val tileY = tile.second
            val textureInfo = mapData.getTileTextureInfo(tile.third)
            if (textureInfo != null) {
                val xPos = tileX * tileWidth
                val yPos = (mapData.height - tileY - 1) * tileHeight
                batch.setColor(1f, 1f, 1f, 0.8f)
                batch.draw(
                    textureInfo.texture,
                    xPos.toFloat(),
                    yPos.toFloat(),
                    tileWidth.toFloat(),
                    tileHeight.toFloat()
                )
                batch.setColor(1f, 1f, 1f, 1f)
            }
        }

        batch.end()

        // 2. 渲染预览边框
        shapeRenderer.projectionMatrix = context.mapCamera.combined
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line)
        shapeRenderer.color = Color(1f, 1f, 1f, 0.8f)
        Gdx.gl.glLineWidth(2f)

        for (tile in previewTiles) {
            val xPos = tile.first * tileWidth
            val yPos = (mapData.height - tile.second - 1) * tileHeight
            shapeRenderer.rect(
                xPos.toFloat(),
                yPos.toFloat(),
                tileWidth.toFloat(),
                tileHeight.toFloat()
            )
        }
        shapeRenderer.end()

        // 恢复默认线宽和batch状态
        Gdx.gl.glLineWidth(1f)
        batch.begin()
        batch.setBlendFunction(oldBlendSrcFunc, oldBlendDstFunc)
    }

    /**
     * 根据当前圆心和拖动点更新预览格子。
     * 使用中点圆算法计算圆周上所有点。
     */
    private fun updatePreviewTiles() {
        previewTiles.clear()

        val centerX = centerPoint.x.roundToInt()
        val centerY = centerPoint.y.roundToInt()
        val edgeX = edgePoint.x.roundToInt()
        val edgeY = edgePoint.y.roundToInt()

        // 计算半径（使用欧几里得距离）
        val dx = (edgeX - centerX).toDouble()
        val dy = (edgeY - centerY).toDouble()
        val radius = sqrt(dx * dx + dy * dy).roundToInt()

        // 中点圆算法
        var x = 0
        var y = radius
        var d = 1 - radius

        addCirclePoints(centerX, centerY, x, y)
        while (x < y) {
            x++
            if (d < 0) {
                d += 2 * x + 1
            } else {
                y--
                d += 2 * (x - y) + 1
            }
            addCirclePoints(centerX, centerY, x, y)
        }
    }

    /**
     * 根据圆心和对称计算出的点，添加圆周上8个对称点到预览列表中。
     */
    private fun addCirclePoints(centerX: Int, centerY: Int, x: Int, y: Int) {
        val points = listOf(
            Pair(centerX + x, centerY + y),
            Pair(centerX - x, centerY + y),
            Pair(centerX + x, centerY - y),
            Pair(centerX - x, centerY - y),
            Pair(centerX + y, centerY + x),
            Pair(centerX - y, centerY + x),
            Pair(centerX + y, centerY - x),
            Pair(centerX - y, centerY - x)
        )
        for ((px, py) in points) {
            if (isValidTileCoordinate(px, py)) {
                previewTiles.add(Triple(px, py, context.selectedTileId))
            }
        }
    }

    private fun drawCircle() {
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

    override fun deactivate() {
        super.deactivate()
        isDrawing = false
        previewTiles.clear()
        isLongPress = false
    }

    /**
     * 释放资源
     */
    override fun dispose() {
        shapeRenderer.dispose()
    }
}
