package com.mapeditor.ui.panels

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.utils.Align
import com.mapeditor.core.models.map.TilesetData
import com.mapeditor.ui.UiStrings
import com.mapeditor.ui.components.list.ExplorerList
import com.mapeditor.ui.components.button.BaseImageButton
import com.mapeditor.ui.components.SlidePanelContainer
import com.mapeditor.ui.themes.EditorFontManager
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.utils.TextureManager

class LeftSideDrawer(val slidePanelContainer: SlidePanelContainer): Table() {

    var onTilesetClicked: ((TilesetData) -> Unit)? = null

    val tilesetList: ExplorerList<TilesetData, BaseImageButton> = ExplorerList(
        itemHeight = 200f,
        mode = ExplorerList.Mode.AUTO,
        resetScrollOnSetData = false,
        adapter = object : ExplorerList.Adapter<TilesetData, BaseImageButton> {
            override fun createView(item: TilesetData): BaseImageButton {
                val icon = item.image?.texture ?: TextureManager["icon/none.png"]
                val name = item.name ?: ""

                val screenW = Gdx.graphics.width.toFloat()
                val screenH = Gdx.graphics.height.toFloat()
                val buttonWidth = screenW * 2f / 3f * 0.8f
                val buttonHeight = screenH * 1f / 3f * 0.8f

                return BaseImageButton(
                    name,
                    icon,
                    buttonWidth,
                    buttonHeight,
                    0.8f,
                    0.07f
                ).apply {
                    addListener(object : com.badlogic.gdx.scenes.scene2d.utils.ClickListener() {
                        override fun clicked(event: com.badlogic.gdx.scenes.scene2d.InputEvent?, x: Float, y: Float) {
                            val tileset = userObject as? TilesetData ?: return
                            onTilesetClicked?.invoke(tileset)
                        }
                    })
                }
            }

            override fun bindView(view: BaseImageButton, item: TilesetData, index: Int, itemHeight: Float) {
                val icon = item.image?.texture ?: TextureManager["icon/none.png"]
                val name = item.name ?: ""

                view.updateLabelText(name)
                view.updateIconTexture(icon)

                val screenW = Gdx.graphics.width.toFloat()
                val screenH = Gdx.graphics.height.toFloat()
                val buttonWidth = screenW * 2f / 3f * 0.8f
                val buttonHeight = screenH * 1f / 3f * 0.8f
                view.resize(buttonWidth, buttonHeight)
            }
        }
    ).apply {
        // Keep parity with the previous ScrollPane settings.
        scrollPane.setScrollingDisabled(true, false)
        scrollPane.fadeScrollBars = false

        contentTable.padLeft(10f)
        contentTable.top().left()
    }

    val backButton = BaseImageButton(
        "", TextureManager["icon/redo.png"],
        EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT, 0.6f
    )

    private val titleLabel = Label(
        UiStrings.TilesManager,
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
        add(addButton).pad(10f).size(addButton.buttonWidth, addButton.buttonHeight)
        add(titlePill).expandX().center().pad(10f)
        add(backButton).pad(10f). size(backButton.buttonWidth, backButton.buttonHeight)
        setFillParent(false)
        setSize(this.width, EditorStyles.BUTTON_SMALL_HEIGHT + 20f)
        setPosition(0f, Gdx.graphics.height - height)
    }

    fun resizeToolbar() {
        addButton.resize(EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT)
        backButton.resize(EditorStyles.BUTTON_SMALL_WiDTH, EditorStyles.BUTTON_SMALL_HEIGHT)

        topToolbar.getCell(addButton)?.size(addButton.buttonWidth, addButton.buttonHeight)
        topToolbar.getCell(backButton)?.size(backButton.buttonWidth, backButton.buttonHeight)
        topToolbar.invalidateHierarchy()
    }

    init {
        align(Align.top)
        add(topToolbar).expandX().fillX().top().row()

        add(tilesetList).expand().fill()

    }
}
