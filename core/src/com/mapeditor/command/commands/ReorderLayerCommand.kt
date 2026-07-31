package com.mapeditor.command.commands

import com.mapeditor.core.interfaces.command.ICommand
import com.mapeditor.core.managers.LayerManager

/**
 * 图层重新排序命令（支持撤销/重做）。
 */
class ReorderLayerCommand(
    private val layerManager: LayerManager,
    private val fromIndex: Int,
    private val toIndex: Int
) : ICommand {
    override fun execute() {
        layerManager.moveLayer(fromIndex, toIndex)
    }

    override fun undo() {
        layerManager.moveLayer(toIndex, fromIndex)
    }

    override fun getDescription(): String {
        return "重新排序图层: ${fromIndex + 1} -> ${toIndex + 1}"
    }
}

