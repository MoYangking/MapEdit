package com.mapeditor.render.map

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.utils.Disposable
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.interfaces.renderer.map.IGridRenderer
import com.mapeditor.core.interfaces.renderer.map.ILayerRenderer
import com.mapeditor.core.interfaces.renderer.map.IMapRenderer
import com.mapeditor.core.interfaces.renderer.map.IObjectGroupRenderer


/**
 * 默认地图渲染器实现
 */
class DefaultMapRenderer(
    override var camera: OrthographicCamera,
    override var mapData: IMapData
) : IMapRenderer, Disposable {
    override var layerRenderers = mutableListOf<ILayerRenderer>()
    override var gridRenderer: IGridRenderer = GridRenderer(camera, mapData)
    override var objectGroupRenderers = mutableListOf<IObjectGroupRenderer>()


    override fun render(batch: Batch, delta: Float) {
        // 渲染图层
        for (renderer in layerRenderers) {
            if (renderer.layerData.isVisible) {
                renderer.render(batch, delta)
            }
        }
// 渲染网格
        if (gridRenderer.isVisible) {
            gridRenderer.render(batch, delta)
        }
        // 渲染对象组
        for (renderer in objectGroupRenderers) {
            if (renderer.isVisible) {
                renderer.render(batch, delta)
            }
        }


    }

    override fun addLayerRenderer(renderer: ILayerRenderer) {
        layerRenderers.add(renderer)
    }

    override fun removeLayerRenderer(index: Int) {
        if (index >= 0 && index < layerRenderers.size) {
            layerRenderers.removeAt(index)
        }
    }

    override fun addObjectGroupRenderer(renderer: IObjectGroupRenderer) {
        objectGroupRenderers.add(renderer)
    }

    override fun removeObjectGroupRenderer(index: Int) {
        if (index >= 0 && index < objectGroupRenderers.size) {
            objectGroupRenderers.removeAt(index)
        }
    }

    private val renderToTextureBatch: SpriteBatch = SpriteBatch()
    private var previewFrameBuffer: FrameBuffer? = null
    private var previewWidthPx: Int = 0
    private var previewHeightPx: Int = 0


    override fun renderToTexture(scale: Float): Texture {
        return renderToFrameBuffer(scale).colorBufferTexture
    }

    override fun renderToFrameBuffer(scale: Float): FrameBuffer {
        val mapWidthPixels = (mapData.width * mapData.tileWidth * scale).toInt()
        val mapHeightPixels = (mapData.height * mapData.tileHeight * scale).toInt()

        val safeWidth = mapWidthPixels.coerceAtLeast(1)
        val safeHeight = mapHeightPixels.coerceAtLeast(1)

        val frameBuffer = if (previewFrameBuffer == null || previewWidthPx != safeWidth || previewHeightPx != safeHeight) {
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

        val safeScale = scale.coerceAtLeast(0.0001f)
        val fullMapCamera = OrthographicCamera(safeWidth.toFloat(), safeHeight.toFloat())
        fullMapCamera.zoom = 1f / safeScale
        fullMapCamera.position.set(safeWidth / 2f / safeScale, safeHeight / 2f / safeScale, 0f)
        fullMapCamera.update()

        // 渲染所有图层
        for (renderer in layerRenderers) {
            if (renderer.layerData.isVisible && renderer is DefaultLayerRenderer) {
                renderer.renderWithCamera(0f, fullMapCamera)
            }
        }

        // 渲染所有对象组
        if (objectGroupRenderers.any { it.isVisible }) {
            renderToTextureBatch.projectionMatrix = fullMapCamera.combined
            renderToTextureBatch.begin()
            for (renderer in objectGroupRenderers) {
                if (!renderer.isVisible) continue

                // 临时切换到 fullMapCamera，确保在缩略图渲染时坐标正确
                val oldCamera = renderer.camera
                renderer.camera = fullMapCamera
                renderer.render(renderToTextureBatch, 0f)
                renderer.camera = oldCamera
            }
            renderToTextureBatch.end()
        }


        frameBuffer.end()
        return frameBuffer
    }

    override fun reloadAllCaches() {
        for (renderer in layerRenderers) {
            renderer.reloadCache()
        }
    }

    override fun dispose() {
        previewFrameBuffer?.dispose()
        previewFrameBuffer = null
        renderToTextureBatch.dispose()

        for (renderer in layerRenderers) {
            renderer.dispose()
        }
        for (renderer in objectGroupRenderers) {
            renderer.dispose()
        }
        gridRenderer.dispose()
    }
}
