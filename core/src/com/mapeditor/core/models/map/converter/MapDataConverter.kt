package com.mapeditor.core.models.map.converter

import com.badlogic.gdx.Gdx
import com.mapeditor.core.models.map.MapObjectData
import com.mapeditor.core.models.map.LayerData
import com.mapeditor.core.models.map.MapData
import com.mapeditor.core.models.map.ObjectGroupData
import com.mapeditor.core.models.map.PropertyData
import com.mapeditor.core.models.map.PropertiesData
import com.mapeditor.core.models.map.TilesetData
import org.simpleframework.xml.convert.Converter
import org.simpleframework.xml.stream.InputNode
import org.simpleframework.xml.stream.OutputNode
import org.simpleframework.xml.convert.AnnotationStrategy
import org.simpleframework.xml.core.Persister

/**
 * 地图数据转换器，负责地图数据的序列化与反序列化
 * 支持任意顺序的节点读取
 */
class MapDataConverter : Converter<MapData> {
    private val TAG = "MapDataConverter"
    private val serializer = Persister(AnnotationStrategy())
    private val layerDataConverter = LayerDataConverter()
    private val tilesetDataConverter = TilesetDataConverter()

    override fun read(node: InputNode): MapData {
        val mapData = MapData()

        try {
            // 读取基本属性
            mapData.version = node.getAttribute("version")?.value ?: "1.2"
            mapData.nextObjectId = node.getAttribute("nextobjectid")?.value?.toIntOrNull() ?: 1
            mapData.width = node.getAttribute("width")?.value?.toIntOrNull() ?: 0
            mapData.height = node.getAttribute("height")?.value?.toIntOrNull() ?: 0
            mapData.tileWidth = node.getAttribute("tilewidth")?.value?.toIntOrNull() ?: 0
            mapData.tileHeight = node.getAttribute("tileheight")?.value?.toIntOrNull() ?: 0
            mapData.orientation = node.getAttribute("orientation")?.value ?: "orthogonal"
            mapData.renderOrder = node.getAttribute("renderorder")?.value ?: "right-down"

            // 读取子节点（可以是任意顺序的layer、tileset、objectgroup等）
            var childNode = node.next
            while (childNode != null) {
                try {
                    when (childNode.name) {
                        "layer" -> {
                            val layer = serializer.read(LayerData::class.java, childNode)
                            mapData.layers.add(layer)
                        }
                        "tileset" -> {
                            val tileset = serializer.read(TilesetData::class.java, childNode)
                            mapData.tileSets.add(tileset)
                        }
                        "objectgroup" -> {
                            val objectGroup = serializer.read(ObjectGroupData::class.java, childNode)
                            mapData.objectGroup.add(objectGroup)
                        }
                        "properties" -> {
                            val properties = serializer.read(PropertiesData::class.java, childNode)
                            mapData.properties = properties
                        }
                    }
                } catch (e: Exception) {
                    Gdx.app.error(TAG, "读取节点 ${childNode.name} 错误: ${e.message}", e)
                }

                childNode = node.next
            }
        } catch (e: Exception) {
            Gdx.app.error(TAG, "读取地图数据错误: ${e.message}", e)
        }

        mapData.registerTMXTextures()

        return mapData
    }

    override fun write(node: OutputNode, value: MapData) {
        try {
            // 写入基本属性
            node.setAttribute("version", value.version)
            node.setAttribute("nextobjectid", value.nextObjectId.toString())
            node.setAttribute("width", value.width.toString())
            node.setAttribute("height", value.height.toString())
            node.setAttribute("tilewidth", value.tileWidth.toString())
            node.setAttribute("tileheight", value.tileHeight.toString())
            node.setAttribute("orientation", value.orientation)
            node.setAttribute("renderorder", value.renderOrder)

            if (value.properties.properties.isNotEmpty()) {
                val propertiesNode = node.getChild("properties")
                writeProperties(propertiesNode, value.properties)
            }

            // 写入瓦片集（通常在前面）
            for (tileset in value.tileSets) {
                val tilesetNode = node.getChild("tileset")
                tilesetDataConverter.write(tilesetNode, tileset)
            }

            // 写入图层
            for (layer in value.layers) {
                val layerNode = node.getChild("layer")
                writeLayer(layerNode, layer)
            }

            // 写入对象组
            for (objectGroup in value.objectGroup) {
                val objectGroupNode = node.getChild("objectgroup")
                writeObjectGroup(objectGroupNode, objectGroup)
            }
        } catch (e: Exception) {
            Gdx.app.error(TAG, "写入地图数据错误: ${e.message}", e)
        }
    }

    private fun writeLayer(layerNode: OutputNode, layer: LayerData) {
        layerNode.setAttribute("name", layer.name)
        layerNode.setAttribute("width", layer.width.toString())
        layerNode.setAttribute("height", layer.height.toString())
        layerNode.setAttribute("visible", layer.isVisible.toString())
        layerNode.setAttribute("opacity", layer.opacity.toString())

        val dataNode = layerNode.getChild("data")
        layerDataConverter.write(dataNode, layer.data)
    }

    private fun writeObjectGroup(groupNode: OutputNode, objectGroup: ObjectGroupData) {
        if (objectGroup.name.isNotBlank()) {
            groupNode.setAttribute("name", objectGroup.name)
        }

        objectGroup.mapObjects.forEach { mapObject ->
            val objectNode = groupNode.getChild("object")
            writeMapObject(objectNode, mapObject)
        }
    }

    private fun writeMapObject(objectNode: OutputNode, mapObject: MapObjectData) {
        if (mapObject.name.isNotBlank()) {
            objectNode.setAttribute("name", mapObject.name)
        }
        objectNode.setAttribute("id", mapObject.id.toString())
        objectNode.setAttribute("x", mapObject.x.toString())
        objectNode.setAttribute("y", mapObject.y.toString())
        objectNode.setAttribute("width", mapObject.width.toString())
        objectNode.setAttribute("height", mapObject.height.toString())
        if (mapObject.type.isNotBlank()) {
            objectNode.setAttribute("type", mapObject.type)
        }

        if (mapObject.properties.properties.isNotEmpty()) {
            val propertiesNode = objectNode.getChild("properties")
            writeProperties(propertiesNode, mapObject.properties)
        }
    }

    private fun writeProperties(propertiesNode: OutputNode, propertiesData: PropertiesData) {
        propertiesData.properties.forEach { property ->
            val propertyNode = propertiesNode.getChild("property")
            writeProperty(propertyNode, property)
        }
    }

    private fun writeProperty(propertyNode: OutputNode, property: PropertyData) {
        property.name?.takeIf { it.isNotBlank() }?.let { propertyNode.setAttribute("name", it) }
        property.value?.let { propertyNode.setAttribute("value", it) }
        property.content?.takeIf { it.isNotBlank() }?.let { propertyNode.value = it }
    }
}
