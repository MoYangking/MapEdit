package com.mapeditor.core.models.map.converter

import com.mapeditor.core.models.map.Data
import com.mapeditor.utils.Encoding
import org.simpleframework.xml.convert.Converter
import org.simpleframework.xml.stream.InputNode
import org.simpleframework.xml.stream.OutputNode

/**
 * 编码数据转换器
 */
class LayerDataConverter : Converter<Data> {
    override fun read(node: InputNode): Data {
        val data = Data()
        val encoding = node.getAttribute("encoding")?.value?.trim().orEmpty()
        val compression = node.getAttribute("compression")?.value?.trim().orEmpty()

        data.encoding = if (encoding.isBlank() || encoding == "null") "base64" else encoding
        data.compression = if (compression == "null") "" else compression
        data.content = node.value?.trim().orEmpty()

        val payload = data.content.replace("\n", "")
        val codec = if (data.compression.isBlank()) data.encoding ?: "base64" else data.compression

        data.tileIds = when (codec) {
            "gzip" -> Encoding.decodeGzip(payload)
            "zlib" -> Encoding.decodeZlib(payload)
            "base64" -> Encoding.decodeBase64(payload)
            else -> Encoding.decodeBase64(payload)
        } ?: mutableListOf()

        return data
    }

    override fun write(node: OutputNode, value: Data) {
        val compression = value.compression.takeIf { it.isNotBlank() && it != "null" }
        val encoding = value.encoding?.takeIf { it.isNotBlank() && it != "null" } ?: "base64"
        val finalEncoding = if (compression == null) encoding else "base64"
        val tileIds = value.tileIds

        node.setAttribute("encoding", finalEncoding)
        if (compression != null) {
            node.setAttribute("compression", compression)
        }

        node.value = when (compression ?: finalEncoding) {
            "gzip" -> Encoding.encodeGzip(tileIds)
            "zlib" -> Encoding.encodeZlib(tileIds)
            "base64" -> Encoding.encodeBase64(tileIds)
            else -> Encoding.encodeBase64(tileIds)
        } ?: ""
    }
}
