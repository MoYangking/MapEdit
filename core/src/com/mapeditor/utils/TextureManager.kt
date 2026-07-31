package com.mapeditor.utils

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.ObjectMap

/**
 * 纹理资源管理器
 * 用于管理和缓存纹理资源，避免重复加载相同的纹理
 */
object TextureManager : Disposable {
    // 提供一个简单的静态访问方式
    @JvmStatic
    operator fun get(path: String): Texture = getTexture(path)

    private val TAG = "TextureManager"
    private val textureCache = ObjectMap<String, Texture>()

    /**
     * 获取纹理，如果缓存中存在则直接返回，否则加载并缓存
     * @param path 纹理路径
     * @return 纹理对象
     */
    fun getTexture(path: String): Texture {
        if (textureCache.containsKey(path)) {
            return textureCache.get(path)
        }

        try {
            val fileHandle = Gdx.files.internal(path)
            if (fileHandle.exists()) {
                val texture = Texture(fileHandle)
                textureCache.put(path, texture)
                return texture
            } else {
                Gdx.app.error(TAG, "纹理文件不存在: $path")
                // 返回一个默认纹理或者抛出异常
                throw RuntimeException("纹理文件不存在: $path")
            }
        } catch (e: Exception) {
            Gdx.app.error(TAG, "加载纹理失败: $path", e)
            throw e
        }
    }

    /**
     * 从Pixmap创建纹理并缓存
     * @param pixmap Pixmap对象
     * @param key 缓存键名
     * @return 纹理对象
     */
    fun createTexture(pixmap: Pixmap, key: String): Texture {
        if (textureCache.containsKey(key)) {
            return textureCache.get(key)
        }

        val texture = Texture(pixmap)
        textureCache.put(key, texture)
        return texture
    }

    /**
     * 从Base64字符串创建纹理并缓存
     * @param base64String Base64编码的图像数据
     * @param key 缓存键名
     * @return 纹理对象
     */
    fun createTextureFromBase64(base64String: String, key: String): Texture {
        if (textureCache.containsKey(key)) {
            return textureCache.get(key)
        }

        var pixmap: Pixmap? = null
        try {
            val decodedBytes = com.badlogic.gdx.utils.Base64Coder.decode(base64String)
            pixmap = Pixmap(decodedBytes, 0, decodedBytes.size)
            val texture = Texture(pixmap)
            textureCache.put(key, texture)
            return texture
        } catch (e: Exception) {
            Gdx.app.error(TAG, "Base64解码失败", e)
            throw RuntimeException("Base64解码失败: ${e.message}", e)
        } finally {
            pixmap?.dispose() // 释放pixmap以防止内存泄漏
        }
    }

    /**
     * 移除并释放指定的纹理
     * @param path 纹理路径
     */
    fun removeTexture(path: String) {
        if (textureCache.containsKey(path)) {
            val texture = textureCache.get(path)
            texture.dispose()
            textureCache.remove(path)
        }
    }

    /**
     * 检查纹理是否已缓存
     * @param path 纹理路径
     * @return 是否已缓存
     */
    fun hasTexture(path: String): Boolean {
        return textureCache.containsKey(path)
    }

    /**
     * 获取缓存中的纹理数量
     * @return 纹理数量
     */
    fun getTextureCount(): Int {
        return textureCache.size
    }

    /**
     * 释放所有纹理资源
     */
    override fun dispose() {
        for (texture in textureCache.values()) {
            texture.dispose()
        }
        textureCache.clear()
        Gdx.app.debug(TAG, "所有纹理资源已释放")
    }
}
