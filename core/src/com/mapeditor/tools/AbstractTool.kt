package com.mapeditor.tools

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.mapeditor.core.EditorContext
import com.mapeditor.core.interfaces.tool.ITool
import com.mapeditor.event.Events
import com.mapeditor.event.MapEvent

/**
 * 抽象工具基类
 */
abstract class AbstractTool(
    override var name: String,
    override var icon: Texture? = null,
    protected val context: EditorContext,
) : ITool {
    protected var isActive = false
    override var allowMapDragging: Boolean = true  // 是否允许地图拖动
    override var allowMapZooming: Boolean = true  // 是否允许地图缩放

    /**
     * 将屏幕坐标转换为瓦片坐标
     */
    protected open fun screenToTileCoordinates(x: Float, y: Float): Vector2 {
        val camera = context.mapCamera
        val mapData = context.mapData

        // 转换为舞台坐标
        val stageCoords = context.stage.stageToScreenCoordinates(Vector2(x, y))


        // 转换为世界坐标
        val worldCoords = camera.unproject(Vector3(stageCoords.x, stageCoords.y, 0f))

        // 调整Y轴计算方式，使用和第二个方法一样的逻辑
        val adjustedCoords = Vector2(
            worldCoords.x,
            mapData.height * mapData.tileHeight - worldCoords.y
        )


        // 直接除以瓦片尺寸，保留浮点数精度
        val tileX = adjustedCoords.x / mapData.tileWidth
        val tileY = adjustedCoords.y / mapData.tileHeight



        return Vector2(tileX, tileY)
    }

    /*
    将瓦片坐标转换为屏幕坐标
     */
    protected fun tileToScreenCoordinates(x: Int, y: Int): Vector2 {
        val camera = context.mapCamera
        val mapData = context.mapData

        // 计算瓦片中心点的世界坐标
        val worldX = x * mapData.tileWidth + mapData.tileWidth / 2
        val worldY = (mapData.height - y) * mapData.tileHeight - mapData.tileHeight / 2

        // 转换为屏幕坐标
        val screenCoords = camera.project(Vector3(worldX.toFloat(), worldY.toFloat(), 0f))

        return Vector2(screenCoords.x, screenCoords.y)
    }

    /**
     * 检查瓦片坐标是否有效
     */
    protected fun isValidTileCoordinate(x: Int, y: Int): Boolean {
        val mapData = context.mapData
        return x >= 0 && x < mapData.width && y >= 0 && y < mapData.height
    }

    override fun activate() {
        isActive = true
        Events.fire(MapEvent.ToolActivated(this))
    }

    override fun deactivate() {
        isActive = false
        Events.fire(MapEvent.ToolDeactivated(this))
    }
}