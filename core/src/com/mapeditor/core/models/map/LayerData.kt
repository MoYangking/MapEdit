package com.mapeditor.core.models.map

import com.mapeditor.core.interfaces.data.IData
import com.mapeditor.core.interfaces.data.ILayerData
import com.mapeditor.core.models.map.converter.LayerDataConverter
import org.simpleframework.xml.Attribute
import org.simpleframework.xml.Element
import org.simpleframework.xml.Root
import org.simpleframework.xml.Text
import org.simpleframework.xml.Transient
import org.simpleframework.xml.convert.Convert

/**
 * 图层数据实现类
 */
@Root(name = "layer", strict = false)
class LayerData(
) : ILayerData {
    @field:Attribute(name = "name", required = false)
    override var name: String = ""

    @field:Attribute(name = "width", required = false)
    override var width: Int = 0

    @field:Attribute(name = "height", required = false)
    override var height: Int = 0

    @field:Attribute(name = "visible", required = false)
    override var isVisible: Boolean = true

    @field:Attribute(name = "opacity", required = false)
    override var opacity: Float = 1.0f

    @field:Element(name = "data", required = false)
    override var data: Data = Data()
}

/**
 * 用于存储编码数据的类
 */
@Root(name = "data", strict = false)
@Convert(LayerDataConverter::class)
class Data : IData {
    @field:Attribute(name = "encoding", required = false)
    override var encoding: String?  = ""

    @field:Attribute(name = "compression", required = false)
    override var compression: String = ""

    @field:Text(required = false)
    override var content: String = ""

    @field:Transient
    override var tileIds: MutableList<Int> = ArrayList()
}
