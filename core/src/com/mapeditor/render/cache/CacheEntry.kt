package com.mapeditor.render.cache

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.SpriteCache
import com.badlogic.gdx.graphics.OrthographicCamera
import com.mapeditor.core.interfaces.cache.CacheEntry
import com.mapeditor.render.cache.CacheBounds

/**
 * 默认缓存条目实现
 */
class DefaultCacheEntry(
    private val spriteCache: SpriteCache,
    private val cacheId: Int,
    override val x: Int,
    override val y: Int,
    override val width: Int,
    override val height: Int
) : CacheEntry {
    override val id: Int
        get() = cacheId

    private var camera: OrthographicCamera? = null

    override fun render() {
        // 启用混合模式
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        spriteCache.begin()
        spriteCache.draw(cacheId)
        spriteCache.end()
    }

    override fun contains(tileX: Int, tileY: Int): Boolean {
        val startX = x * width
        val endX = startX + width
        val startY = y * height
        val endY = startY + height

        return tileX >= startX && tileX < endX && tileY >= startY && tileY < endY
    }

    override fun isVisible(bounds: CacheBounds): Boolean {
        val startX = x * width
        val endX = startX + width
        val startY = y * height
        val endY = startY + height

        return !(endX < bounds.startX || startX > bounds.endX ||
                endY < bounds.endY || startY > bounds.startY)
    }

    override fun dispose() {
        spriteCache.dispose()
    }

    /**
     * 设置投影矩阵
     */
    fun setProjectionMatrix(camera: OrthographicCamera) {
        this.camera = camera
        spriteCache.projectionMatrix = camera.combined
    }
}