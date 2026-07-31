package com.mapeditor.core.models.map

import com.mapeditor.core.interfaces.data.IPropertiesData
import com.mapeditor.core.interfaces.data.IPropertyData
import com.mapeditor.core.models.map.converter.PropertyDataConverter
import org.simpleframework.xml.Attribute
import org.simpleframework.xml.ElementList
import org.simpleframework.xml.Root
import org.simpleframework.xml.Text
import org.simpleframework.xml.convert.Convert
import kotlin.collections.mutableListOf

/**
 * 属性数据类
 */
@Root(name = "properties", strict = false)
class PropertiesData: IPropertiesData {
    @field:ElementList(name = "property", inline = true, required = false)
    override var properties: MutableList<PropertyData> = mutableListOf<PropertyData>()
}


/**
 * 属性数据
 */
@Root(name = "property", strict = false)
@Convert(PropertyDataConverter::class)
class PropertyData: IPropertyData {
    @field:Attribute(name = "name", required = false)
    override var name: String? = null

    @field:Attribute(name = "value", required = false)
    override var value: String? = null

    @field:Text(required = false)
    override var content: String? = null
}