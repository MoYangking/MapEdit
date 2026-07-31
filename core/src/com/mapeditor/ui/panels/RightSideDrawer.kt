package com.mapeditor.ui.panels

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.utils.Align
import com.mapeditor.ui.UiStrings
import com.mapeditor.ui.components.button.BaseImageButton
import com.mapeditor.ui.components.list.ExplorerList
import com.mapeditor.ui.components.SlidePanelContainer
import com.mapeditor.ui.components.button.LayerButtonView
import com.mapeditor.ui.components.button.LayerManagerItem
import com.mapeditor.ui.themes.EditorFontManager
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.utils.TextureManager

class RightSideDrawer(val slidePanelContainer: SlidePanelContainer): Table() {

    var layerListAdapter: ExplorerList.Adapter<LayerManagerItem, LayerButtonView>? = null

    val layerList: ExplorerList<LayerManagerItem, LayerButtonView> = ExplorerList(
        itemHeight = 200f,
        mode = ExplorerList.Mode.FORCE_ALL,
        resetScrollOnSetData = false,
        adapter = object : ExplorerList.Adapter<LayerManagerItem, LayerButtonView> {
            override fun createView(item: LayerManagerItem): LayerButtonView {
                val delegate = requireNotNull(layerListAdapter) { "RightSideDrawer.layerListAdapter 未设置" }
                return delegate.createView(item)
            }

            override fun bindView(view: LayerButtonView, item: LayerManagerItem, index: Int, itemHeight: Float) {
                val delegate = requireNotNull(layerListAdapter) { "RightSideDrawer.layerListAdapter 未设置" }
                delegate.bindView(view, item, index, itemHeight)
            }

            override fun onViewRecycled(view: LayerButtonView) {
                layerListAdapter?.onViewRecycled(view)
            }
        }
    ).apply {
        scrollPane.setScrollingDisabled(true, false)
        scrollPane.fadeScrollBars = false

        contentTable.padLeft(10f)
        contentTable.top().left()
    }

    val backButton = BaseImageButton(
        "", TextureManager["icon/undo.png"],
        EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT, 0.6f
    )

    private val titleLabel = Label(
        UiStrings.LayerManager,
        Label.LabelStyle(EditorFontManager.get(24, EditorFontManager.Role.Title, "font.ttf"), Color.WHITE)
    ).apply {
        setAlignment(Align.center)
    }

    private val titlePill = Table().apply {
        background = EditorStyles.upDrawable
        add(titleLabel).pad(10f).center()
    }

    val addButton = BaseImageButton(
        "", TextureManager["icon/add.png"],
        EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT, 0.6f
    )

    val topToolbar = Table().apply {
        top().left()
        add(backButton).pad(10f).size(backButton.buttonWidth, backButton.buttonHeight)
        add(titlePill).expandX().center()
        add(addButton).pad(10f).size(addButton.buttonWidth, addButton.buttonHeight)
        setSize(this.width, EditorStyles.BUTTON_SMALL_HEIGHT + 20f)
    }

    fun resizeToolbar() {
        backButton.resize(EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT)
        addButton.resize(EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT)

        topToolbar.getCell(backButton)?.size(backButton.buttonWidth, backButton.buttonHeight)
        topToolbar.getCell(addButton)?.size(addButton.buttonWidth, addButton.buttonHeight)
        topToolbar.invalidateHierarchy()
    }

    init {
        align(Align.top)
        add(topToolbar).expandX().fillX().top().row()
        add(layerList).expand().fill()
    }

}
