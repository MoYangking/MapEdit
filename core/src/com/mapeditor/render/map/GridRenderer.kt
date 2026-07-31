package com.mapeditor.render.map

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.BufferUtils
import com.mapeditor.render.cache.CacheBounds
import com.mapeditor.core.interfaces.renderer.map.IGridRenderer
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.utils.CoordinateUtils

/**
 * 网格渲染器实现
 */
class GridRenderer(
    override var camera: OrthographicCamera,
    private val mapData: IMapData
) : IGridRenderer{
    override var isVisible: Boolean = true
    override var color: Color = Color(0f, 0f, 0f, 0.5f)
    override var lineWidth: Float = 2f

    private val shapeRenderer = ShapeRenderer()
    private val minZoomForGrid = 0.2f // 最小缩放阈值

    override fun render(batch: Batch, delta: Float) {
        if (!shouldRenderGrid(camera)) return

        val bounds = CoordinateUtils.calculateVisibleBounds(camera, mapData)

        setupRendering(camera)
        renderGridLines(bounds)
        cleanupRendering()
        Gdx.gl.glDisable(GL20.GL_BLEND)
    }

    private fun setupRendering(camera: OrthographicCamera) {
        // 启用混合模式并设置正确的混合函数
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        // 保存当前状态
        val previousLineWidth = BufferUtils.newFloatBuffer(1)
        Gdx.gl.glGetFloatv(GL20.GL_LINE_WIDTH, previousLineWidth, )

        // 设置绘制状态
        val alpha = (1f - (camera.zoom / (1f / minZoomForGrid))).coerceIn(0.1f, 1f)
        shapeRenderer.projectionMatrix = camera.combined
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line)
        shapeRenderer.color.set(color.r, color.g, color.b, alpha)

        val adjustedLineWidth = (lineWidth * (1f / camera.zoom)).coerceIn(1f, lineWidth)
        Gdx.gl.glLineWidth(adjustedLineWidth)
    }

    private fun cleanupRendering() {
        shapeRenderer.end()

        // 恢复混合模式和线宽
        Gdx.gl.glDisable(GL20.GL_BLEND)
        Gdx.gl.glLineWidth(1f)

        // 重置OpenGL状态
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private fun renderHorizontalLines(bounds: CacheBounds) {
        val mapWidthPixels = mapData.width * mapData.tileWidth.toFloat()

        // 增加步进值以避免绘制过多线条
        val maxLines = 200
        val stepY = ((bounds.endY - bounds.startY) / maxLines + 1).coerceAtLeast(1)

        for (y in 0..mapData.height step stepY) {
            val screenY = y * mapData.tileHeight
            shapeRenderer.line(
                0f,
                screenY.toFloat(),
                mapWidthPixels,
                screenY.toFloat()
            )
        }
    }



    private fun shouldRenderGrid(camera: OrthographicCamera): Boolean {
        return isVisible && camera.zoom <= 1f / minZoomForGrid
    }



    private fun renderGridLines(bounds: CacheBounds) {
        val maxLines = 200
        val stepX = ((bounds.endX - bounds.startX) / maxLines + 1).coerceAtLeast(1)
        val stepY = ((bounds.endY - bounds.startY) / maxLines + 1).coerceAtLeast(1)

        renderVerticalLines(bounds, stepX)
        renderHorizontalLines(bounds)
    }

    private fun renderVerticalLines(bounds: CacheBounds, stepX: Int) {
        val mapHeightPixels = mapData.height * mapData.tileHeight.toFloat()
        for (x in bounds.startX..bounds.endX step stepX) {
            // 确保只渲染地图宽度范围内的垂直线
            if (x < 0 || x >= mapData.width) continue

            val screenX = x * mapData.tileWidth
            shapeRenderer.line(
                screenX.toFloat(),
                0f,
                screenX.toFloat(),
                mapHeightPixels
            )
        }
    }





    override fun dispose() {
        shapeRenderer.dispose()
    }
}
