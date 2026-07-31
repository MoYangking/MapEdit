package com.mapeditor.core.interfaces.data

import com.mapeditor.core.models.map.MapObjectData
import com.mapeditor.core.models.map.PropertiesData

interface IObjectGroupData {

    /**
     * 宾语列表
     */
    var mapObjects: MutableList<MapObjectData>

    /**
     * 宾语名称
     */
    var name: String
}

interface IMapObjectData {
    var id: Int  // 对象ID
    var name: String  // 对象名称
    var type: String  // 对象类型
    var x: Float  // 对象X坐标
    var y: Float  // 对象Y坐标
    var width: Float  // 对象宽度
    var height: Float  // 对象高度
    var properties: PropertiesData  // 对象属性
}