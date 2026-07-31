package com.mapeditor.ui.components.list

import java.io.File

/**
 * 文件数据适配器
 * 将 File 对象适配为 ListItemData 接口
 */
class FileListItemData(private val file: File) : ListItemData {

    override fun getDisplayText(): String = file.name

    override fun getIconPath(): String? {
        return when {
            file.isDirectory -> "icon/folder.png"
            file.isFile -> "icon/file.png"
            else -> "icon/none.png"
        }
    }

    override fun getUniqueId(): String = file.absolutePath

    override fun getSubText(): String? {
        return when {
            file.isDirectory -> "文件夹"
            file.isFile -> {
                val size = file.length()
                when {
                    size < 1024 -> "${size}B"
                    size < 1024 * 1024 -> "${size / 1024}KB"
                    size < 1024 * 1024 * 1024 -> "${size / (1024 * 1024)}MB"
                    else -> "${size / (1024 * 1024 * 1024)}GB"
                }
            }
            else -> null
        }
    }

    /**
     * 获取原始文件对象
     */
    fun getFile(): File = file
}
