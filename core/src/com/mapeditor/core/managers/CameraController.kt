package com.mapeditor.core.managers

import com.badlogic.gdx.graphics.OrthographicCamera

/**
 * 相机控制器，负责管理相机状态和操作
 */
class CameraController(
    private val camera: OrthographicCamera
) {
    /**
     * 更新相机
     */
    fun update() {
        camera.update()
    }

    /**
     * 更新视口尺寸
     */
    fun updateViewport(width: Float, height: Float) {
        if (width > 0 && height > 0) {
            camera.viewportWidth = width
            camera.viewportHeight = height
        }
    }
}
