package com.mapeditor.core.interfaces.command
/**
 * 命令管理器接口
 */
interface ICommandManager {
    /**
     * 执行命令
     */
    fun execute(command: ICommand)

    /**
     * 撤销上一个命令
     */
    fun undo(): Boolean

    /**
     * 重做上一个撤销的命令
     */
    fun redo(): Boolean

    /**
     * 获取可撤销命令列表
     */
    fun getUndoList(): List<ICommand>

    /**
     * 获取可重做命令列表
     */
    fun getRedoList(): List<ICommand>
}