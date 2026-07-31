package com.mapeditor.core.models.map

import com.mapeditor.core.interfaces.data.IObjectGroupData
import org.simpleframework.xml.Attribute
import org.simpleframework.xml.ElementList
import com.mapeditor.core.interfaces.data.IMapObjectData
import org.simpleframework.xml.Element
import org.simpleframework.xml.Root

@Root(name = "objectgroup", strict = false)
class ObjectGroupData: IObjectGroupData {

    @field:ElementList(name = "object", inline = true, required = false)
    override var mapObjects: MutableList<MapObjectData> = mutableListOf()

    @field:Attribute(name = "name", required = false)
    override var name: String = ""
}


@Root(name = "object" , strict = false)
class MapObjectData: IMapObjectData {

    @field:Attribute(name = "name", required = false)
    override var name: String = ""

    @field:Attribute(name = "id", required = false)
    override var id: Int = 0

    @field:Attribute(name = "x", required = false)
    override var x: Float = 0f

    @field:Attribute(name = "y", required = false)
    override var y: Float = 0f

    @field:Attribute(name = "width", required = false)
    override var width: Float = 0f

    @field:Attribute(name = "height", required = false)
    override var height: Float = 0f

    @field:Attribute(name = "type", required = false)
    override var type: String = ""

    @field:Element(name = "properties", required = false)
    override var properties: PropertiesData = PropertiesData()
}