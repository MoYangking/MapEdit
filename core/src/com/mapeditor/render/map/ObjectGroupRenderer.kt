package com.mapeditor.render.map

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.utils.BufferUtils
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.interfaces.data.IObjectGroupData
import com.mapeditor.core.interfaces.renderer.map.IObjectGroupRenderer
import com.mapeditor.render.cache.CacheBounds
import com.mapeditor.utils.CoordinateUtils

/**
 * 对象组渲染器实现
 */
class ObjectGroupRenderer(
    override var camera: OrthographicCamera,
    private val mapData: IMapData,
    override var objectGroupData: IObjectGroupData
) : IObjectGroupRenderer {
    override var isVisible: Boolean = true
    override var color: Color = Color(0.8f, 0.8f, 0.8f, 0.5f)
    override var lineWidth: Float = 5f


    private var fillColor = Color(0.5f, 0.5f, 0.5f, 0.5f)

    override fun setFillColor(color: Color) {
        fillColor.set(color)
    }

    override fun getFillColor(): Color {
        return Color(fillColor)
    }

    private val shapeRenderer = ShapeRenderer()
    private val minZoomForObjects = 0.2f // 最小缩放阈值，与GridRenderer保持一致

    private var previewFrameBuffer: FrameBuffer? = null
    private var previewWidthPx: Int = 0
    private var previewHeightPx: Int = 0

    override fun render(batch: Batch, delta: Float) {
        if (!isVisible || objectGroupData.mapObjects.isEmpty()) return
        if (!shouldRenderObjects(camera)) return

        val bounds = CoordinateUtils.calculateVisibleBounds(camera, mapData)

        // 结束批处理以便使用ShapeRenderer
        batch.end()

        setupRendering(camera, bounds)
        renderObjects(bounds)
        cleanupRendering()

        // 恢复批处理
        batch.begin()
    }

    private fun shouldRenderObjects(camera: OrthographicCamera): Boolean {
        return camera.zoom <= 1f / minZoomForObjects
    }

    fun renderToTexture(scale: Float = 1f): Texture {
        return renderToFrameBuffer(scale).colorBufferTexture
    }

    fun renderToFrameBuffer(scale: Float = 1f): FrameBuffer {
        val mapWidthPixels = (mapData.width * mapData.tileWidth * scale).toInt()
        val mapHeightPixels = (mapData.height * mapData.tileHeight * scale).toInt()

        val safeWidth = mapWidthPixels.coerceAtLeast(1)
        val safeHeight = mapHeightPixels.coerceAtLeast(1)

        val frameBuffer =
            if (previewFrameBuffer == null || previewWidthPx != safeWidth || previewHeightPx != safeHeight) {
                previewFrameBuffer?.dispose()
                previewWidthPx = safeWidth
                previewHeightPx = safeHeight
                FrameBuffer(Pixmap.Format.RGBA8888, safeWidth, safeHeight, false).also { previewFrameBuffer = it }
            } else {
                previewFrameBuffer!!
            }

        frameBuffer.begin()

        Gdx.gl.glClearColor(0f, 0f, 0f, 0f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        if (!isVisible || objectGroupData.mapObjects.isEmpty()) {
            frameBuffer.end()
            return frameBuffer
        }

        val safeScale = scale.coerceAtLeast(0.0001f)
        val fullMapCamera = OrthographicCamera(safeWidth.toFloat(), safeHeight.toFloat())
        fullMapCamera.zoom = 1f / safeScale
        fullMapCamera.position.set(safeWidth / 2f / safeScale, safeHeight / 2f / safeScale, 0f)
        fullMapCamera.update()

        val bounds = CoordinateUtils.calculateVisibleBounds(fullMapCamera, mapData)

        // 预览强制渲染（忽略缩放阈值），避免缩略图比例过小时对象不显示
        setupRendering(fullMapCamera, bounds)
        renderObjects(bounds)
        cleanupRendering()

        frameBuffer.end()
        return frameBuffer
    }

    private fun setupRendering(camera: OrthographicCamera, bounds: CacheBounds) {
        // 启用混合模式并设置正确的混合函数
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);


        // 设置投影矩阵
        shapeRenderer.projectionMatrix = camera.combined

        // 先绘制填充
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        shapeRenderer.color.set(fillColor.r, fillColor.g, fillColor.b, fillColor.a)

        // 渲染对象填充
        renderObjectsFill(bounds)

        // 结束填充绘制
        shapeRenderer.end()

        // 开始线框绘制
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line)
        shapeRenderer.color.set(color.r, color.g, color.b, color.a)

        Gdx.gl.glLineWidth(lineWidth)
    }

    private fun renderObjectsFill(bounds: CacheBounds) {

        for (mapObject in objectGroupData.mapObjects) {
            val objectX = mapObject.x.toInt() / mapData.tileWidth
            val objectY = mapObject.y.toInt() / mapData.tileHeight
            val objectWidth = mapObject.width.toInt() / mapData.tileWidth
            val objectHeight = mapObject.height.toInt() / mapData.tileHeight

            // 简单的可见性检查
            if (objectX + objectWidth < bounds.startX || objectX > bounds.endX ||
                objectY + objectHeight < bounds.endY || objectY > bounds.startY) {
                continue
            }
            // 绘制对象填充
            shapeRenderer.rect(
                mapObject.x,
                mapData.height * mapData.tileHeight - mapObject.y - mapObject.height,
                mapObject.width,
                mapObject.height
            )
        }
    }

    private fun renderObjects(bounds: CacheBounds) {
        for (mapObject in objectGroupData.mapObjects) {
            // 检查对象是否在可见范围内
            val objectX = mapObject.x.toInt() / mapData.tileWidth
            val objectY = mapObject.y.toInt() / mapData.tileHeight
            val objectWidth = mapObject.width.toInt() / mapData.tileWidth
            val objectHeight = mapObject.height.toInt() / mapData.tileHeight

            // 简单的可见性检查
            if (objectX + objectWidth < bounds.startX || objectX > bounds.endX ||
                objectY + objectHeight < bounds.endY || objectY > bounds.startY) {
                continue
            }

            // 绘制对象矩形边框
            shapeRenderer.rect(
                mapObject.x,
                mapData.height * mapData.tileHeight - mapObject.y - mapObject.height,
                mapObject.width,
                mapObject.height
            )

            // 如果对象有名称，可以在这里添加绘制名称的代码
        }
    }

    private fun cleanupRendering() {
        shapeRenderer.end()
        Gdx.gl.glDisable(GL20.GL_BLEND)
    }

    override fun dispose() {
        shapeRenderer.dispose()
        previewFrameBuffer?.dispose()
        previewFrameBuffer = null
    }
}
