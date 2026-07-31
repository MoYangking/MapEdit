package com.mapeditor.command.commands

import com.mapeditor.core.interfaces.command.ICommand
import com.mapeditor.core.interfaces.data.ILayerData

/**
 * 图层编辑命令
 */
class LayerEditCommand(
    private val layer: ILayerData,
    private val propertyName: String,
    private val oldValue: Any,
    private val newValue: Any
) : ICommand {

    override fun execute() {
        applyValue(newValue)
    }

    override fun undo() {
        applyValue(oldValue)
    }

    override fun getDescription(): String {
        return "修改图层属性: $propertyName"
    }

    private fun applyValue(value: Any) {
        when (propertyName) {
            "visible" -> layer.isVisible = value as Boolean
            "opacity" -> layer.opacity = value as Float
            // 可扩展其他属性
        }
    }
}