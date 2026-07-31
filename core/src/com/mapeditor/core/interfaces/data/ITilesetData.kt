package com.mapeditor.core.interfaces

import com.badlogic.gdx.graphics.Texture
import com.mapeditor.core.models.map.ImageData
import com.mapeditor.core.models.map.PropertiesData
import com.mapeditor.core.models.map.TileData

/**
 * 瓦片集数据接口
 */
interface ITilesetData {
    var firstGid: Int  // 第一个瓦片的ID
    var name: String?  // 瓦片集名称
    var spacing: Int  // 瓦片间距
    var margin: Int  // 瓦片边距
    var columns: Int  // 列数
    var tileCount: Int  // 瓦片总数
    var tileHeight: Int  // 瓦片高度
    var tileWidth: Int  // 瓦片宽度
    var source: String?  // 源文件路径
    var image: ImageData?  // 瓦片集图像数据
    var tiles: MutableList<TileData>?  // 瓦片数据列表
    var properties: PropertiesData?  // 属性数据
}

/**
 * 图像数据接口
 */
interface IImageData {
    var source: String?  // 图像源路径
    var width: Int  // 图像宽度
    var height: Int  // 图像高度
    var trans: String?  // 透明色
    var texture: Texture?
}

/**
 * 瓦片数据接口
 */
interface ITileData {
    var id: Int  // 瓦片ID
    var properties: PropertiesData // 瓦片属性
}