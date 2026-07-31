package com.mapeditor.core.interfaces.data

import com.mapeditor.core.models.map.Data

/**
 * 图层数据接口
 */
interface ILayerData {
    var name: String  // 图层名称
    var isVisible: Boolean  // 是否可见
    var opacity: Float  // 不透明度
    var data: Data  // 编码数据
    var width: Int
    var height: Int

}

/**
 * 用于存储编码数据的接口
 */
interface IData {
    var encoding: String?  // 编码方式
    var compression: String  // 压缩方式
    var content: String  // 内容
    var tileIds: MutableList<Int>  // 瓦片ID列表
}