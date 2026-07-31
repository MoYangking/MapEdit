package com.mapeditor.ui.panels

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.scenes.scene2d.ui.Container
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.VerticalGroup
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Disposable
import com.mapeditor.core.EditorContext
import com.mapeditor.core.interfaces.tool.ITool
import com.mapeditor.tools.AutoTileTool
import com.mapeditor.tools.CircleTool
import com.mapeditor.tools.EraseTool
import com.mapeditor.tools.FillTool
import com.mapeditor.tools.LineTool
import com.mapeditor.tools.MoveTool
import com.mapeditor.tools.SelectionTool
import com.mapeditor.tools.SymmetryTool
import com.mapeditor.ui.components.ScrollPane
import com.mapeditor.ui.components.button.SelectableImageButton
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.utils.TextureManager

class RightToolbar(private val context: EditorContext) : Table(), Disposable {
    // 使用VerticalGroup组织按钮，设置更紧凑的间距
    private val buttonGroup = VerticalGroup().apply {
        space(8f) // 较小的间距
        align(Align.center)
    }

    // 滚动面板
    val scrollPane = ScrollPane(buttonGroup).apply {
        setScrollingDisabled(true, false)  // 禁用水平滚动，只启用垂直滚动
        setFadeScrollBars(false)           // 滚动条始终可见
        setOverscroll(false, false)        // 禁用过度滚动效果
        setScrollBarPositions(true, true)  // 滚动条位置：底部和右侧
    }

    private val toolButtonMap = mutableMapOf<SelectableImageButton, ITool>()
    private var currentSelectedButton: SelectableImageButton? = null

    // 定义更小的按钮尺寸
    private val buttonWidth = EditorStyles.BUTTON_SMALL_WiDTH * 0.7f
    private val buttonHeight = EditorStyles.BUTTON_SMALL_HEIGHT * 0.7f

    init {
        align(Align.top)

        // 添加滚动面板到主表格
        add(scrollPane).fill().expand()

        // 添加编辑工具按钮
        addToolButton("移动", "icon/move.png", MoveTool(context))
        addToolButton("填充", "icon/brush.png", FillTool(context))
        addToolButton("自动平铺", "icon/brush.png", AutoTileTool(context))
        addToolButton("擦除", "icon/erase.png", EraseTool(context))
        addToolButton("线条", "icon/line.png", LineTool(context))
        addToolButton("圆形", "icon/circle.png", CircleTool(context))
        addToolButton("对称", "icon/brush.png", SymmetryTool(context))
        addToolButton("选择", "icon/selection.png", SelectionTool(context))

        // 设置背景和尺寸
        width = buttonWidth * 1.5f  // 更窄的工具栏
        height = Gdx.graphics.height / 2.5f  // 适当高度

        // 添加焦点管理
        addListener(object : InputListener() {
            override fun touchDown(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int): Boolean {
                // 当点击工具栏时，设置scrollPane为滚动焦点
                stage?.setScrollFocus(scrollPane)
                return false // 返回false以继续传播事件
            }
        })


    }

    private fun addToolButton(name: String, iconPath: String, tool: ITool) {
        // 创建更小的按钮
        val button = SelectableImageButton(
            name, TextureManager[iconPath],
            buttonWidth, buttonHeight, 0.5f
        )

        // 使用Container包装按钮，便于管理
        val container = Container(button)
        container.size(buttonWidth, buttonHeight)

        // 添加点击事件
        button.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                selectTool(button, tool)
            }
        })

        buttonGroup.addActor(container)
        toolButtonMap[button] = tool

        // 如果是SymmetryTool，默认选中
        if (tool is SymmetryTool) {
            selectTool(button, tool)
        }
    }

    private fun selectTool(button: SelectableImageButton, tool: ITool) {
        // 取消所有按钮的选择状态
        buttonGroup.children.forEach { actor ->
            if (actor is Container<*> && actor.actor is SelectableImageButton) {
                (actor.actor as SelectableImageButton).isSelect = false
            }
        }

        // 设置当前按钮为选中状态
        button.isSelect = true
        currentSelectedButton = button

        // 滚动到选中的按钮位置
        scrollPane.scrollTo(button.x, button.y, button.width, button.height, false, true)

        // 切换到新工具
        context.currentTool = tool


    }

    // 动态调整大小方法
    fun resize() {
        // 重新计算按钮尺寸
        val newButtonWidth = EditorStyles.BUTTON_SMALL_WiDTH * 0.7f
        val newButtonHeight = EditorStyles.BUTTON_SMALL_HEIGHT * 0.7f

        // 调整所有按钮容器的大小
        buttonGroup.children.forEach { actor ->
            if (actor is Container<*> && actor.actor is SelectableImageButton) {
                val btn = actor.actor as SelectableImageButton
                btn.resize(newButtonWidth, newButtonHeight)
                actor.size(newButtonWidth, newButtonHeight)
            }
        }

        // 更新工具栏尺寸
        width = newButtonWidth * 1.3f
        height = Gdx.graphics.height / 2.5f
    }

    override fun dispose() {
        // Stop using any tool instances before disposing them.
        context.currentTool = null

        // Dispose created tools to avoid leaking event subscriptions and GL resources.
        toolButtonMap.values.toSet().forEach { tool ->
            try {
                tool.dispose()
            } catch (_: Exception) {
            }
        }
        toolButtonMap.clear()
    }
}
