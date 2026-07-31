package com.mapeditor.ui.listeners

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.mapeditor.ui.components.TileSelectorWidget
import com.mapeditor.ui.framework.UiLog
import java.util.Timer
import java.util.TimerTask

class TileSelectorInputListener(private val selector: TileSelectorWidget) : InputListener() {
    private var initialDistance = 0f
    private var initialZoom = 0f
    private val lastTouchPosition = Vector2()
    private val dragThreshold = 10f

    // 惯性相关属性
    private val INERTIA_DECAY = 0.8f        // 移动惯性衰减因子
    private val ZOOM_INERTIA_DECAY = 0.8f    // 缩放惯性衰减因子
    private val MIN_VELOCITY = 0.1f          // 最小速度阈值，低于此值停止惯性
    private var lastDragTime = 0L            // 上次拖动的时间戳
    private var lastZoomTime = 0L            // 上次缩放的时间戳
    private var zoomVelocity = 0f            // 缩放速度
    private var prevZoom = 0f                // 上一次的缩放值
    private var isInertiaActive = false      // 惯性是否激活
    private var isZoomInertiaActive = false  // 缩放惯性是否激活
    private var velocityX = 0f               // X轴方向速度
    private var velocityY = 0f               // Y轴方向速度
    private var isDragging = false           // 是否正在拖动
    private var isZooming = false            // 是否正在缩放

    // 长按相关属性
    private val LONG_PRESS_DURATION = 500L // 长按触发时间阈值(毫秒)
    private var isLongPressing = false
    private var longPressPointer = -1
    private var longPressTimer: Timer? = null
    private var longPressTask: TimerTask? = null

    // 初始化方法
    init {
        // 注册更新惯性的回调
        Gdx.app.postRunnable(object : Runnable {
            override fun run() {
                updateInertia()
                Gdx.app.postRunnable(this)
            }
        })
    }

    override fun touchDown(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int): Boolean {
        // 处理长按相关逻辑
        if (pointer == 0) {
            lastTouchPosition.set(x, y)
            isDragging = false

            // 当用户触摸屏幕时停止惯性
            isInertiaActive = false
            isZoomInertiaActive = false
            velocityX = 0f
            velocityY = 0f
            zoomVelocity = 0f

            // 初始化长按计时
            isLongPressing = false

            // 创建新的定时器任务
            cancelLongPressTimer()
            longPressTimer = Timer()
            longPressTask = object : TimerTask() {
                override fun run() {
                    // 在主线程中执行长按回调
                    Gdx.app.postRunnable {
                        if (!isLongPressing) {
                            isLongPressing = true
                            return@postRunnable onLongPress(event, lastTouchPosition.x, lastTouchPosition.y)
                        }
                    }
                }
            }
            longPressTimer?.schedule(longPressTask, LONG_PRESS_DURATION)
        }

        // 处理多点触摸
        if (pointer == 1) {
            event.let {
                initialDistance = lastTouchPosition.dst(it!!.stageX, it.stageY)
                initialZoom = selector.camera.zoom
                prevZoom = selector.camera.zoom
                isZooming = true
                lastZoomTime = System.currentTimeMillis()
            }
        }

        return true
    }

    override fun touchDragged(event: InputEvent?, x: Float, y: Float, pointer: Int) {
        val currentTime = System.currentTimeMillis()

        if (lastTouchPosition.dst(x, y) > dragThreshold) {
            cancelLongPressTimer()
        }

        // 处理瓦片选择器拖动
        if (pointer == 0) {
            val deltaX = lastTouchPosition.x - x
            val deltaY = lastTouchPosition.y - y

            if (deltaX * deltaX + deltaY * deltaY > dragThreshold) {
                isDragging = true

                selector.camera.translate(
                    deltaX * selector.camera.zoom,
                    deltaY * selector.camera.zoom
                )

                // 计算拖动的速度（考虑时间因素使运动更平滑）
                val deltaTimeInSeconds = Math.max(0.016f, (currentTime - lastDragTime) / 1000f)
                velocityX = (deltaX * selector.camera.zoom) / deltaTimeInSeconds
                velocityY = (deltaY * selector.camera.zoom) / deltaTimeInSeconds

                lastTouchPosition.set(x, y)
                lastDragTime = currentTime

                // 确保摄像机更新
                selector.camera.update()
            }
        }

        // 处理瓦片选择器缩放
        if (pointer == 1) {
            event.let {
                val currentDistance = lastTouchPosition.dst(it!!.stageX, it.stageY)
                val ratio = currentDistance / initialDistance
                val newZoom = initialZoom / ratio.coerceIn(0.25f, 4f)

                // 计算缩放的速度（已修正缩放惯性方向）
                val deltaTimeInSeconds = Math.max(0.016f, (currentTime - lastZoomTime) / 1000f)
                zoomVelocity = (newZoom - prevZoom) / deltaTimeInSeconds

                selector.camera.zoom = newZoom
                prevZoom = newZoom
                lastZoomTime = currentTime

                // 确保摄像机更新
                selector.camera.update()
            }
        }
    }

    override fun touchUp(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int) {
        // 取消长按状态
        cancelLongPressTimer()

        if (pointer == 0) {
            if (!isDragging) {

                // 单击选择瓦片
                val tileId = selector.getTileIdAt(x, y)
                if (tileId >= 0) {
                    selector.selectedTileId = tileId
                }
            } else {
                // 当拖动结束时，激活惯性
                isInertiaActive = true
                isDragging = false
                lastDragTime = System.currentTimeMillis()
            }
        }

        // 当缩放结束时，激活缩放惯性
        if (pointer == 1) {
            isZooming = false
            isZoomInertiaActive = true
            lastZoomTime = System.currentTimeMillis()
        }
    }

    override fun scrolled(event: InputEvent?, x: Float, y: Float, amountX: Float, amountY: Float): Boolean {

        // 处理滚轮缩放
        val oldZoom = selector.camera.zoom
        // 增大缩放系数，调整缩放方向
        val newZoom = (oldZoom * (1 - 0.2f * amountY)).coerceIn(0.1f, 4f)

        // 添加缩放惯性（已修正缩放惯性方向）
        zoomVelocity = (newZoom - oldZoom) * 2.0f
        isZoomInertiaActive = true
        lastZoomTime = System.currentTimeMillis()

        selector.camera.zoom = newZoom
        prevZoom = newZoom

        // 确保摄像机更新
        selector.camera.update()

        return true
    }

    // 更新惯性效果
    private fun updateInertia() {
        // 更新拖动惯性
        if (isInertiaActive) {
            // 应用移动惯性
            if (Math.abs(velocityX) > MIN_VELOCITY || Math.abs(velocityY) > MIN_VELOCITY) {
                // 移动摄像机
                selector.camera.translate(velocityX * Gdx.graphics.deltaTime, velocityY * Gdx.graphics.deltaTime)

                // 减少速度（施加阻尼）
                velocityX *= INERTIA_DECAY
                velocityY *= INERTIA_DECAY

                // 确保摄像机更新
                selector.camera.update()
            } else {
                // 速度太小时停止惯性
                isInertiaActive = false
                velocityX = 0f
                velocityY = 0f
            }
        }

        // 更新缩放惯性
        if (isZoomInertiaActive) {
            if (Math.abs(zoomVelocity) > MIN_VELOCITY * 0.01f) {
                // 应用缩放惯性
                val newZoom = (selector.camera.zoom + zoomVelocity * Gdx.graphics.deltaTime).coerceIn(0.1f, 4f)
                selector.camera.zoom = newZoom

                // 减少缩放速度
                zoomVelocity *= ZOOM_INERTIA_DECAY

                // 确保摄像机更新
                selector.camera.update()
            } else {
                // 速度太小时停止缩放惯性
                isZoomInertiaActive = false
                zoomVelocity = 0f
            }
        }
    }

    // 取消长按计时器
    private fun cancelLongPressTimer() {
        longPressTask?.cancel()
        longPressTimer?.cancel()
        longPressTimer?.purge()
        longPressTimer = null
        longPressTask = null
        isLongPressing = false
        longPressPointer = -1
    }

    // 长按回调方法
    private fun onLongPress(event: InputEvent?, x: Float, y: Float) {
        UiLog.d("TileSelectorInputListener", "瓦片选择器长按事件触发")
        // 这里可以添加长按的特定功能
    }

    // 清理资源
    fun dispose() {
        cancelLongPressTimer()
        isInertiaActive = false
        isZoomInertiaActive = false
    }
}
