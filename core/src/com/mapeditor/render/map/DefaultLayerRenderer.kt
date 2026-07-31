package com.mapeditor.render.map

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.mapeditor.core.interfaces.data.ILayerData
import com.mapeditor.core.interfaces.renderer.map.ILayerRenderer
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.core.interfaces.cache.ICacheManager
import com.mapeditor.render.cache.DefaultCacheEntry
import com.mapeditor.utils.CoordinateUtils.calculateVisibleBounds
import com.mapeditor.render.cache.TileCacheManager



/**
 * 默认图层渲染器实现
 */

class DefaultLayerRenderer(
    override var camera: OrthographicCamera,
    private val mapData: IMapData,
    override val layerData: ILayerData,
    cacheWidth: Int = 50,
    cacheHeight: Int = 50
) : ILayerRenderer {
    override val cacheManager: ICacheManager =
        TileCacheManager(mapData, layerData, cacheWidth, cacheHeight)

    override fun render(batch: Batch, delta: Float) {
        if (!layerData.isVisible) return // 计算可见区域

        val visibleBounds = calculateVisibleBounds(camera, mapData) // 获取可见区域的缓存并渲染
         cacheManager.getVisibleCaches(visibleBounds).forEach { cache ->
             (cache as? DefaultCacheEntry)?.setProjectionMatrix(camera)
             cache.render()
         }

    }

    fun renderWithCamera(delta: Float, camera: OrthographicCamera) {
        if (!layerData.isVisible) return // 计算可见区域

        val visibleBounds = calculateVisibleBounds(camera, mapData) // 获取可见区域的缓存并渲染
        cacheManager.getVisibleCaches(visibleBounds).forEach { cache ->
            (cache as? DefaultCacheEntry)?.setProjectionMatrix(camera)
            cache.render()
        }

    }

        override fun updateTile(x: Int, y: Int, tileId: Int) {

            if (x < 0 || y < 0 || x >= mapData.width || y >= mapData.height) return

            layerData.data.tileIds[x + y * mapData.width] = tileId
            cacheManager.markForUpdate(x, y)
            cacheManager.update()
        }

        override fun updateTiles(tiles: List<Triple<Int, Int, Int>>) {
            Gdx.app.log("DefaultLayerRenderer", "更新瓦片: ${tiles.size} 个瓦片")

            tiles.forEach { (x, y, tileId) ->
                if (x >= 0 && y >= 0 && x < mapData.width && y < mapData.height) {
                    val index = x + y * mapData.width
                    val oldTileId = layerData.data.tileIds[index]
                    layerData.data.tileIds[index] = tileId
                    cacheManager.markForUpdate(x, y)
                    Gdx.app.log("DefaultLayerRenderer", "更新瓦片 - 位置: ($x, $y), 原始ID: $oldTileId, 新ID: $tileId")
                } else {
                    Gdx.app.log("DefaultLayerRenderer", "跳过无效瓦片位置: ($x, $y)")
                }
            }
            cacheManager.update()
            Gdx.app.log("DefaultLayerRenderer", "瓦片更新完成")
        }

        override fun reloadCache() {
            cacheManager.reloadAll()
        }

    override fun dispose() {
        cacheManager.dispose()
        previewFrameBuffer?.dispose()
        previewFrameBuffer = null
    }

    private var previewFrameBuffer: FrameBuffer? = null
    private var previewWidthPx: Int = 0
    private var previewHeightPx: Int = 0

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

        renderWithCamera(0f, fullMapCamera)

        frameBuffer.end()
        return frameBuffer
    }

    override fun renderToTexture(scale: Float): Texture {
        return renderToFrameBuffer(scale).colorBufferTexture
    }

}
