package com.mapeditor.utils

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.*
import java.util.zip.DeflaterOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.InflaterInputStream
import kotlin.collections.ArrayList


object Encoding {

    fun decodeGzip(str: String?): MutableList<Int>? {
        try {
            val gZIPInputStream = GZIPInputStream(ByteArrayInputStream(Base64.getDecoder().decode(str)))
            val byteArrayOutputStream = ByteArrayOutputStream()
            val bArr = ByteArray(1024)
            var i = 0
            while (i >= 0) {
                i = gZIPInputStream.read(bArr, 0, 1024)
                if (i > 0) {
                    byteArrayOutputStream.write(bArr, 0, i)
                }
            }
            val byteArray = byteArrayOutputStream.toByteArray()
            val arrayList: ArrayList<Int> = ArrayList()
            var i2 = 0
            while (i2 < byteArray.size) {
                val wrap =
                    ByteBuffer.wrap(byteArrayOf(byteArray[i2], byteArray[i2 + 1], byteArray[i2 + 2], byteArray[i2 + 3]))
                wrap.order(ByteOrder.LITTLE_ENDIAN)
                arrayList.add(wrap.getInt())
                i2 += 4
            }
            return arrayList
        } catch (unused: Exception) {
            return null
        }
    }


    fun encodeGzip(list: MutableList<Int>): String? {
        try {
            val byteArrayOutputStream = ByteArrayOutputStream()
            val gZIPOutputStream = GZIPOutputStream(byteArrayOutputStream)
            val byteBuffer = ByteBuffer.allocate(4 * list.size)
            byteBuffer.order(ByteOrder.LITTLE_ENDIAN)

            for (i in list) {
                byteBuffer.putInt(i)
            }

            byteBuffer.flip()
            gZIPOutputStream.write(byteBuffer.array())
            gZIPOutputStream.close()

            return Base64.getEncoder().encodeToString(byteArrayOutputStream.toByteArray())
        } catch (e: IOException) {
            e.printStackTrace()
            return null
        }
    }

    fun decodeZlib(str: String?): MutableList<Int>? {
        try {
            val inflaterInputStream = InflaterInputStream(ByteArrayInputStream(Base64.getDecoder().decode(str)))
            val byteArrayOutputStream = ByteArrayOutputStream()
            val buffer = ByteArray(1024)
            var len: Int
            while (inflaterInputStream.read(buffer).also { len = it } != -1) {
                byteArrayOutputStream.write(buffer, 0, len)
            }
            val byteArray = byteArrayOutputStream.toByteArray()
            val arrayList: ArrayList<Int> = ArrayList()
            var i = 0
            while (i < byteArray.size) {
                val wrap = ByteBuffer.wrap(byteArrayOf(byteArray[i], byteArray[i + 1], byteArray[i + 2], byteArray[i + 3]))
                wrap.order(ByteOrder.LITTLE_ENDIAN)
                arrayList.add(wrap.getInt())
                i += 4
            }
            return arrayList
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    fun encodeZlib(list: MutableList<Int>): String? {
        try {
            val byteArrayOutputStream = ByteArrayOutputStream()
            val deflaterOutputStream = DeflaterOutputStream(byteArrayOutputStream)
            val byteBuffer = ByteBuffer.allocate(4 * list.size)
            byteBuffer.order(ByteOrder.LITTLE_ENDIAN)

            for (i in list) {
                byteBuffer.putInt(i)
            }

            byteBuffer.flip()
            deflaterOutputStream.write(byteBuffer.array())
            deflaterOutputStream.close()

            return Base64.getEncoder().encodeToString(byteArrayOutputStream.toByteArray())
        } catch (e: IOException) {
            e.printStackTrace()
            return null
        }
    }

    fun decodeBase64(str: String?): MutableList<Int>? {
        try {
            val byteArray = Base64.getDecoder().decode(str)
            val arrayList: ArrayList<Int> = ArrayList()
            var i = 0
            while (i < byteArray.size) {
                val wrap = ByteBuffer.wrap(byteArrayOf(byteArray[i], byteArray[i + 1], byteArray[i + 2], byteArray[i + 3]))
                wrap.order(ByteOrder.LITTLE_ENDIAN)
                arrayList.add(wrap.getInt())
                i += 4
            }
            return arrayList
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    fun encodeBase64(list: MutableList<Int>): String? {
        try {
            val byteBuffer = ByteBuffer.allocate(4 * list.size)
            byteBuffer.order(ByteOrder.LITTLE_ENDIAN)

            for (i in list) {
                byteBuffer.putInt(i)
            }

            byteBuffer.flip()
            return Base64.getEncoder().encodeToString(byteBuffer.array())
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}