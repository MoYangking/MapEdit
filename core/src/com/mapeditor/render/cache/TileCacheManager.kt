package com.mapeditor.render.cache

import com.badlogic.gdx.graphics.g2d.SpriteCache
import com.mapeditor.render.cache.CacheBounds
import com.mapeditor.core.interfaces.cache.CacheEntry
import com.mapeditor.core.interfaces.cache.ICacheManager
import com.mapeditor.core.interfaces.data.ILayerData
import com.mapeditor.core.interfaces.data.IMapData
import com.mapeditor.render.cache.TextureInfo

/**
 * 瓦片缓存管理器实现
 */
class TileCacheManager(
    private val mapData: IMapData,
    private val layerData: ILayerData,
    override val cacheWidth: Int = 100,
    override val cacheHeight: Int = 100,
    private val buffers: Int = 8191
) : ICacheManager {
    private val tileCaches = mutableListOf<DefaultCacheEntry>()
    private val updateQueue = mutableSetOf<DefaultCacheEntry>()

    init {
        reloadAll()
    }

    override fun getVisibleCaches(bounds: CacheBounds): List<CacheEntry> {
        return tileCaches.filter { it.isVisible(bounds) }
    }

    override fun getAllCaches(): List<CacheEntry> {
        return tileCaches.toList()
    }

    override fun markForUpdate(x: Int, y: Int) {
        tileCaches.forEach { cache ->
            if (cache.contains(x, y)) {
                updateQueue.add(cache)
            }
        }
    }

    override fun update() {
        updateQueue.forEach { cache ->
            tileCaches.remove(cache)
            cache.dispose()

            val newCache = createCacheEntry(cache.x, cache.y)
            tileCaches.add(newCache)
        }
        updateQueue.clear()
    }

    override fun reloadAll() {
        // 清除现有缓存
        tileCaches.forEach { it.dispose() }
        tileCaches.clear()

        // 计算缓存块数量
        val cacheCountX = (mapData.width + cacheWidth - 1) / cacheWidth
        val cacheCountY = (mapData.height + cacheHeight - 1) / cacheHeight

        // 创建新的缓存块
        for (y in 0 until cacheCountY) {
            for (x in 0 until cacheCountX) {
                tileCaches.add(createCacheEntry(x, y))
            }
        }
    }

    override fun dispose() {
        tileCaches.forEach { it.dispose() }
        tileCaches.clear()
    }

    private fun createCacheEntry(cacheX: Int, cacheY: Int): DefaultCacheEntry {
        val cache = SpriteCache(buffers, true)
        cache.beginCache()

        populateCache(cache, cacheX, cacheY)

        val id = cache.endCache()
        return DefaultCacheEntry(cache, id, cacheX, cacheY, cacheWidth, cacheHeight)
    }

    private fun populateCache(cache: SpriteCache, cacheX: Int, cacheY: Int) {
        val startX = cacheX * cacheWidth
        val endX = (cacheX + 1) * cacheWidth
        val startY = cacheY * cacheHeight
        val endY = (cacheY + 1) * cacheHeight


        // 遍历缓存块内的瓦片
        for (y in startY until endY.coerceAtMost(mapData.height)) {
            for (x in startX until endX.coerceAtMost(mapData.width)) {
                val tileId = layerData.data.tileIds[x + y * mapData.width]
                if (tileId != 0) {
                    mapData.getTileTextureInfo(tileId)
                        ?.let<TextureInfo, Unit> { info: TextureInfo ->
                            // 计算屏幕坐标
                            val screenY =
                                mapData.height * mapData.tileHeight - y * mapData.tileHeight - mapData.tileHeight
                            // 添加到缓存
                            cache.add(
                                info.texture,
                                x * mapData.tileWidth.toFloat(),
                                screenY.toFloat(),
                                mapData.tileWidth.toFloat() / 2,
                                mapData.tileHeight.toFloat() / 2,
                                mapData.tileWidth.toFloat(),
                                mapData.tileHeight.toFloat(),
                                1f,
                                1f,
                                0f
                            )
                        }
                }
            }
        }
    }
}