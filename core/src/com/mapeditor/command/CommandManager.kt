package com.mapeditor.command

import com.badlogic.gdx.Gdx
import com.mapeditor.core.interfaces.command.ICommand
import com.mapeditor.core.interfaces.command.ICommandManager
import com.mapeditor.event.Events
import com.mapeditor.event.MapEvent

/**
 * 命令管理器实现
 */
class CommandManager : ICommandManager {
    private val undoStack = mutableListOf<ICommand>()
    private val redoStack = mutableListOf<ICommand>()

    override fun execute(command: ICommand) {
        Gdx.app.log("CommandManager", "执行命令: ${command.getDescription()}")
        command.execute()
        undoStack.add(command)
        redoStack.clear()
        Gdx.app.log("CommandManager", "命令执行完成, 撤销栈大小: ${undoStack.size}, 重做栈大小: ${redoStack.size}")

        Events.fire(MapEvent.CommandExecuted(command.getDescription()))
    }

    override fun undo(): Boolean {
        if (undoStack.isEmpty()) {
            Gdx.app.log("CommandManager", "撤销失败: 撤销栈为空")
            return false
        }

        val command = undoStack.removeAt(undoStack.size - 1)
        Gdx.app.log("CommandManager", "撤销命令: ${command.getDescription()}")
        command.undo()
        redoStack.add(command)
        Gdx.app.log("CommandManager", "命令撤销完成, 撤销栈大小: ${undoStack.size}, 重做栈大小: ${redoStack.size}")

        Events.fire(MapEvent.CommandUndone(command.getDescription()))
        return true
    }

    override fun redo(): Boolean {
        if (redoStack.isEmpty()) {
            Gdx.app.log("CommandManager", "重做失败: 重做栈为空")
            return false
        }

        val command = redoStack.removeAt(redoStack.size - 1)
        Gdx.app.log("CommandManager", "重做命令: ${command.getDescription()}")
        command.execute()
        undoStack.add(command)
        Gdx.app.log("CommandManager", "命令重做完成, 撤销栈大小: ${undoStack.size}, 重做栈大小: ${redoStack.size}")

        Events.fire(MapEvent.CommandRedone(command.getDescription()))
        return true
    }

    override fun getUndoList(): List<ICommand> {
        return undoStack.toList()
    }

    override fun getRedoList(): List<ICommand> {
        return redoStack.toList()
    }

    /**
     * 清除命令历史
     */
    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    /**
     * 检查是否可以撤销
     */
    fun canUndo(): Boolean {
        return undoStack.isNotEmpty()
    }

    /**
     * 检查是否可以重做
     */
    fun canRedo(): Boolean {
        return redoStack.isNotEmpty()
    }
}