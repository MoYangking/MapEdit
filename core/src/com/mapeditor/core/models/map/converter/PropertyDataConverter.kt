package com.mapeditor.core.models.map.converter

import com.mapeditor.core.models.map.PropertyData
import org.simpleframework.xml.convert.Converter
import org.simpleframework.xml.stream.InputNode
import org.simpleframework.xml.stream.OutputNode

class PropertyDataConverter : Converter<PropertyData> {

    override fun read(node: InputNode): PropertyData {
        val property = PropertyData()
        property.name = node.getAttribute("name")?.value.toString()
        property.value = node.getAttribute("value")?.value.toString()
        property.content = node.value

        return property
    }

    override fun write(
        node: OutputNode,
        value: PropertyData
    ) {
        node.setAttribute("name", value.name)
        node.setAttribute("value", value.value)
        node.value = value.content
    }


}