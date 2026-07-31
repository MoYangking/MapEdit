package com.mapeditor.core.interfaces.cache

import com.mapeditor.render.cache.CacheBounds

/**
 * 缓存条目
 */
interface CacheEntry {
    val id: Int  // 缓存ID
    val x: Int  // X坐标
    val y: Int  // Y坐标
    val width: Int  // 宽度
    val height: Int  // 高度

    /**
     * 渲染缓存
     */
    fun render()

    /**
     * 包含指定瓦片坐标
     */
    fun contains(tileX: Int, tileY: Int): Boolean

    /**
     * 在可见区域内
     */
    fun isVisible(bounds: CacheBounds): Boolean

    /**
     * 释放资源
     */
    fun dispose()
}