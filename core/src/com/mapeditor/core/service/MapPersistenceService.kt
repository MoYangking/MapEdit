package com.mapeditor.core.service

import com.mapeditor.core.models.map.MapData
import org.simpleframework.xml.Serializer
import org.simpleframework.xml.convert.AnnotationStrategy
import org.simpleframework.xml.core.Persister
import java.io.File

class MapPersistenceService {

    private val serializer: Serializer = Persister(AnnotationStrategy())

    fun loadFromTmx(filePath: String): MapData {
        val file = File(filePath)
        require(file.exists() && file.isFile) { "地图文件不存在: $filePath" }

        return file.reader(Charsets.UTF_8).use { reader ->
            serializer.read(MapData::class.java, reader)
        }
    }

    fun saveToTmx(mapData: MapData, filePath: String) {
        val file = File(filePath)
        val parent = file.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }

        file.writer(Charsets.UTF_8).use { writer ->
            serializer.write(mapData, writer)
        }
    }
}

