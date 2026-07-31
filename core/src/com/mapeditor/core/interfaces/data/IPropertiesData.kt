package com.mapeditor.core.interfaces.data

import com.mapeditor.core.models.map.PropertyData

/**
 * 属性集合接口
 * 定义了属性集合的基本变量
 */
interface IPropertiesData {
    /**
     * 属性列表
     */
    var properties: MutableList<PropertyData>
}
/**
 * 单个属性接口
 * 定义了单个属性的基本变量
 */
interface IPropertyData {
    /**
     * 属性名称
     */
    var name: String?

    /**
     * 属性值
     */
    var value: String?

    /**
     * 属性内容
     */
    var content: String?
}
