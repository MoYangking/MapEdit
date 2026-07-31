package com.mapeditor.utils

import com.badlogic.gdx.graphics.OrthographicCamera
import com.mapeditor.render.cache.CacheBounds
import com.mapeditor.core.interfaces.data.IMapData

object CoordinateUtils {
    /**
     * 计算相机可见范围内的瓦片坐标
     * @param camera LibGDX的正交相机
     * @param mapData 地图数据
     * @return 可见范围的瓦片坐标
     */
    fun calculateVisibleBounds(camera: OrthographicCamera, mapData: IMapData): CacheBounds {
        val zoom = camera.zoom
        val tileHeight = mapData.tileHeight
        val mapHeight = mapData.height

        // 计算视口的宽度和高度（以瓦片为单位）
        val visibleStartX = ((camera.position.x - (camera.viewportWidth * zoom) / 2) / mapData.tileWidth).toInt()
        val visibleEndX = ((camera.position.x + (camera.viewportWidth * zoom) / 2) / mapData.tileWidth).toInt()

        val visibleStartY = (mapHeight - ((camera.position.y + (camera.viewportHeight * zoom) / 2) / tileHeight).toInt())
        val visibleEndY = (mapHeight - ((camera.position.y - (camera.viewportHeight * zoom) / 2) / tileHeight).toInt())

        // 限制范围并返回结果
        return CacheBounds(visibleStartX, visibleEndX, visibleEndY, visibleStartY)
    }

    /**
     * 其他坐标转换相关的工具方法可以添加在这里
     * 比如：
     * - 屏幕坐标转世界坐标
     * - 世界坐标转瓦片坐标
     * - 瓦片坐标转世界坐标
     * 等等
     */
}
