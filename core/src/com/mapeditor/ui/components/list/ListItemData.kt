package com.mapeditor.ui.components.list

/**
 * 列表项数据接口
 * 任何想要在虚拟化列表中显示的数据都需要实现这个接口
 */
interface ListItemData {
    /**
     * 获取显示的主要文本
     */
    fun getDisplayText(): String

    /**
     * 获取显示的图标纹理路径（可选）
     */
    fun getIconPath(): String? = null

    /**
     * 获取唯一标识符，用于对象池的复用判断
     */
    fun getUniqueId(): String

    /**
     * 获取额外的显示信息（可选）
     */
    fun getSubText(): String? = null
}
