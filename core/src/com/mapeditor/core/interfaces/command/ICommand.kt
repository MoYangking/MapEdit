package com.mapeditor.core.interfaces.command

/**
 * 命令接口，用于实现撤销/重做功能
 */
interface ICommand {
    /**
     * 执行命令
     */
    fun execute()

    /**
     * 撤销命令
     */
    fun undo()

    /**
     * 获取命令描述
     */
    fun getDescription(): String
}
