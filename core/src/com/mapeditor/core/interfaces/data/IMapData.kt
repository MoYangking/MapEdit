package com.mapeditor.core.interfaces.data

import com.mapeditor.core.interfaces.ITileData
import com.mapeditor.core.models.map.LayerData
import com.mapeditor.core.models.map.ObjectGroupData
import com.mapeditor.core.models.map.PropertiesData
import com.mapeditor.render.cache.TextureInfo
import com.mapeditor.core.models.map.TilesetData

/**
 * 地图数据接口，定义地图基本属性和操作
 */
interface IMapData {
    var width: Int  // 地图宽度(瓦片数)
    var height: Int  // 地图高度(瓦片数)
    var tileWidth: Int  // 瓦片宽度(像素)
    var tileHeight: Int  // 瓦片高度(像素)
    var layers: MutableList<LayerData>  // 图层列表
    var tileSets: MutableList<TilesetData>
    var orientation: String
    var renderOrder: String
    var tileTextureMap: MutableMap<Int, TextureInfo>
    var objectGroup: MutableList<ObjectGroupData>
    var properties: PropertiesData

    /**
     * 获取指定位置的瓦片
     */
    fun getTile(layerIndex: Int, x: Int, y: Int): ITileData?

    /**
     * 设置指定位置的瓦片
     */
    fun setTile(layerIndex: Int, x: Int, y: Int, tileId: Int): Boolean

    /**
     * 添加新图层
     */
    fun addLayer(layer: LayerData)

    /**
     * 移除指定图层
     */
    fun removeLayer(layerIndex: Int)

    /**
     * 获取指定瓦片ID的纹理信息
     */
    fun getTileTextureInfo(tileId: Int): TextureInfo?

    /**
     * 导出地图数据
     */
    fun exportData(): ByteArray

    /**
     * 导入地图数据
     */
    fun importData(data: ByteArray)
}


