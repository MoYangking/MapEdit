package com.mapeditor.core.interfaces.cache

import com.badlogic.gdx.utils.Disposable
import com.mapeditor.render.cache.CacheBounds

/**
 * 缓存管理器接口，负责瓦片缓存的管理
 */
interface ICacheManager : Disposable {
    val cacheWidth: Int  // 缓存块宽度
    val cacheHeight: Int  // 缓存块高度

    /**
     * 获取可见区域的缓存
     */
    fun getVisibleCaches(bounds: CacheBounds): List<CacheEntry>

    /**
     * 获取所有缓存
     */
    fun getAllCaches(): List<CacheEntry>

    /**
     * 标记需要更新的瓦片
     */
    fun markForUpdate(x: Int, y: Int)

    /**
     * 执行更新操作
     */
    fun update()

    /**
     * 重新加载所有缓存
     */
    fun reloadAll()

}

