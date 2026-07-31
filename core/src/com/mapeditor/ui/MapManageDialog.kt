package com.mapeditor.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.Align
import com.mapeditor.core.models.map.PropertyData
import com.mapeditor.core.service.MapResizeAnchor
import com.mapeditor.ui.components.button.BaseImageButton
import com.mapeditor.ui.components.list.ExplorerList
import com.mapeditor.ui.components.list.ListItemData
import com.mapeditor.ui.components.list.UniversalListItem
import com.mapeditor.ui.themes.EditorFontManager
import com.mapeditor.ui.themes.EditorMetrics
import com.mapeditor.ui.themes.EditorStyles
import com.mapeditor.utils.TextureManager

data class MapManageState(
    var width: Int,
    var height: Int,
    var tileWidth: Int,
    var tileHeight: Int,
    var orientation: String,
    var renderOrder: String,
    var resizeAnchor: MapResizeAnchor,
    var properties: MutableList<PropertyData>,
    var currentFilePath: String?,
    var isDirty: Boolean
)

class MapManageDialog(
    private var state: MapManageState,
    style: WindowStyle,
    private val onApplyProperties: (MapManageState) -> Unit,
    private val onSave: () -> Unit,
    private val onSaveAs: () -> Unit,
    private val onImport: () -> Unit,
    private val onCreateNew: () -> Unit
) : Dialog(UiStrings.MapManageTitle, style) {

    private val renderOrders = listOf("right-down", "right-up", "left-down", "left-up")

    private val fileLabel = Label("", labelStyle())
    private val dirtyLabel = Label("", labelStyle())
    private val baseInfoLabel = Label("", labelStyle())
    private val renderOrderLabel = Label("", labelStyle())
    private val anchorLabel = Label("", labelStyle())
    private val propertyLabel = Label("", labelStyle())

    private var selectedPropertyIndex = -1

    private val propertyList = ExplorerList(
        itemHeight = EditorMetrics.listItemHeight * 0.58f,
        itemSpacing = EditorMetrics.spacing * 0.5f,
        mode = ExplorerList.Mode.AUTO,
        adapter = object : ExplorerList.Adapter<PropertyItemData, UniversalListItem> {
            override fun createView(item: PropertyItemData): UniversalListItem = UniversalListItem()

            override fun bindView(view: UniversalListItem, item: PropertyItemData, index: Int, itemHeight: Float) {
                view.bind(item, itemHeight) { clicked ->
                    val property = clicked as? PropertyItemData ?: return@bind
                    selectedPropertyIndex = property.index
                    updatePropertyButtons()
                }
            }

            override fun onViewRecycled(view: UniversalListItem) {
                view.resetView()
            }
        }
    )

    private val editBaseButton = actionButton(UiStrings.EditProperties, "icon/selection.png") {
        editBasePropertiesByInput()
    }

    private val renderOrderButton = actionButton(UiStrings.RenderOrder, "icon/rotateleft.png") {
        cycleRenderOrder()
    }

    private val anchorButton = actionButton(UiStrings.ResizeAnchor, "icon/move.png") {
        cycleAnchor()
    }

    private val addPropertyButton = actionButton(UiStrings.AddProperty, "icon/add.png") {
        addProperty()
    }

    private val editPropertyButton = actionButton(UiStrings.EditProperty, "icon/selection.png") {
        editProperty()
    }

    private val deletePropertyButton = actionButton(UiStrings.DeleteProperty, "icon/delete.png") {
        deleteProperty()
    }

    private val applyButton = actionButton(UiStrings.ApplyProperties, "icon/selection.png") {
        onApplyProperties.invoke(copyState())
    }

    private val saveButton = actionButton(UiStrings.Save, "icon/save.png") {
        onSave.invoke()
    }

    private val saveAsButton = actionButton(UiStrings.SaveAs, "icon/file.png") {
        onSaveAs.invoke()
    }

    private val importButton = actionButton(UiStrings.ImportMap, "icon/folder.png") {
        onImport.invoke()
    }

    private val newButton = actionButton(UiStrings.NewMap, "icon/add.png") {
        onCreateNew.invoke()
    }

    private val closeButton = actionButton(UiStrings.Cancel, "icon/cancel.png") {
        hide()
    }

    private val propertyActionBar = Table()

    init {
        buildLayout()
        refreshState(copyState())
        applyResponsiveSize()
    }

    fun refreshState(newState: MapManageState) {
        state = newState
        selectedPropertyIndex = -1
        fileLabel.setText("${UiStrings.CurrentFile}: ${state.currentFilePath ?: UiStrings.NoFile}")
        dirtyLabel.setText(if (state.isDirty) UiStrings.Unsaved else UiStrings.Saved)
        baseInfoLabel.setText(
            "${UiStrings.Width}:${state.width}  ${UiStrings.Height}:${state.height}    " +
                "${UiStrings.TileWidth}:${state.tileWidth}  ${UiStrings.TileHeight}:${state.tileHeight}    " +
                "${UiStrings.Orientation}:${state.orientation}"
        )
        renderOrderLabel.setText("${UiStrings.RenderOrder}: ${state.renderOrder}")
        anchorLabel.setText("${UiStrings.ResizeAnchor}: ${anchorDisplay(state.resizeAnchor)}")
        propertyLabel.setText("${UiStrings.CustomProperties}: ${state.properties.size}")

        val rows = state.properties.mapIndexed { index, property ->
            PropertyItemData(index, property.name.orEmpty(), property.value.orEmpty())
        }
        propertyList.setData(rows)
        updatePropertyButtons()
    }

    private fun buildLayout() {
        contentTable.clear()
        contentTable.pad(EditorMetrics.padding)

        val titleStyle = Label.LabelStyle(EditorFontManager.get(26, EditorFontManager.Role.Title, "font.ttf"), Color.WHITE)
        val sectionStyle = Label.LabelStyle(EditorFontManager.get(22, EditorFontManager.Role.Body, "font.ttf"), Color.WHITE)

        val baseTitle = Label(UiStrings.MapPropertiesTitle, titleStyle)
        val propTitle = Label(UiStrings.CustomProperties, titleStyle)

        fileLabel.setWrap(true)
        baseInfoLabel.setWrap(true)

        contentTable.add(fileLabel).left().expandX().fillX().row()
        contentTable.add(dirtyLabel).left().padBottom(EditorMetrics.spacing).row()

        contentTable.add(baseTitle).left().padTop(4f).row()
        contentTable.add(baseInfoLabel).left().expandX().fillX().padBottom(6f).row()
        contentTable.add(renderOrderLabel).left().padBottom(4f).row()
        contentTable.add(anchorLabel).left().padBottom(8f).row()

        val baseAction = Table().apply {
            add(editBaseButton).padRight(EditorMetrics.spacing)
            add(renderOrderButton).padRight(EditorMetrics.spacing)
            add(anchorButton)
        }
        contentTable.add(baseAction).left().expandX().fillX().padBottom(EditorMetrics.spacing).row()

        contentTable.add(propTitle).left().row()
        contentTable.add(propertyLabel).left().padBottom(4f).row()

        propertyActionBar.clear()
        propertyActionBar.add(addPropertyButton).padRight(EditorMetrics.spacing)
        propertyActionBar.add(editPropertyButton).padRight(EditorMetrics.spacing)
        propertyActionBar.add(deletePropertyButton)

        contentTable.add(propertyActionBar).left().padBottom(EditorMetrics.spacing).row()
        contentTable.add(propertyList)
            .expand()
            .fill()
            .padBottom(EditorMetrics.spacing)
            .row()

        val opBar = Table().apply {
            add(applyButton).padRight(EditorMetrics.spacing)
            add(saveButton).padRight(EditorMetrics.spacing)
            add(saveAsButton).padRight(EditorMetrics.spacing)
            add(importButton).padRight(EditorMetrics.spacing)
            add(newButton).padRight(EditorMetrics.spacing)
            add(closeButton)
        }

        contentTable.add(opBar).left().expandX().fillX().row()

        val infoLabel = Label(
            "${UiStrings.Orientation}: orthogonal（固定）",
            sectionStyle
        ).apply {
            setAlignment(Align.left)
            color = Color.LIGHT_GRAY
        }
        contentTable.add(infoLabel).left().padTop(EditorMetrics.spacing).row()
    }

    private fun actionButton(label: String, iconPath: String, onClick: () -> Unit): BaseImageButton {
        val button = BaseImageButton(
            label,
            TextureManager[iconPath],
            EditorStyles.BUTTON_SMALL_WiDTH * 0.56f,
            EditorStyles.BUTTON_SMALL_HEIGHT * 0.56f,
            0.52f
        )

        button.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                onClick.invoke()
            }
        })

        return button
    }

    private fun labelStyle(): Label.LabelStyle {
        return Label.LabelStyle(EditorFontManager.get(20, EditorFontManager.Role.Body, "font.ttf"), Color.WHITE)
    }

    private fun cycleRenderOrder() {
        val currentIndex = renderOrders.indexOf(state.renderOrder)
        val nextIndex = if (currentIndex == -1) 0 else (currentIndex + 1) % renderOrders.size
        state.renderOrder = renderOrders[nextIndex]
        refreshState(state)
    }

    private fun cycleAnchor() {
        state.resizeAnchor = when (state.resizeAnchor) {
            MapResizeAnchor.TOP_LEFT -> MapResizeAnchor.CENTER
            MapResizeAnchor.CENTER -> MapResizeAnchor.BOTTOM_RIGHT
            MapResizeAnchor.BOTTOM_RIGHT -> MapResizeAnchor.TOP_LEFT
        }
        refreshState(state)
    }

    private fun editBasePropertiesByInput() {
        val initial = "${state.width},${state.height},${state.tileWidth},${state.tileHeight}"
        requestText(UiStrings.MapPropertiesTitle, initial, UiStrings.InvalidNumber) { text ->
            val parts = text.split(",").map { it.trim() }
            if (parts.size != 4) {
                showError(UiStrings.InvalidNumber)
                return@requestText
            }

            val width = parts[0].toIntOrNull()
            val height = parts[1].toIntOrNull()
            val tileWidth = parts[2].toIntOrNull()
            val tileHeight = parts[3].toIntOrNull()

            if (width == null || height == null || tileWidth == null || tileHeight == null) {
                showError(UiStrings.InvalidNumber)
                return@requestText
            }

            if (width <= 0 || height <= 0 || tileWidth <= 0 || tileHeight <= 0) {
                showError(UiStrings.InvalidPositiveNumber)
                return@requestText
            }

            state.width = width
            state.height = height
            state.tileWidth = tileWidth
            state.tileHeight = tileHeight
            state.orientation = "orthogonal"
            refreshState(state)
        }
    }

    private fun addProperty() {
        requestText(UiStrings.PropertyNameHint, "", UiStrings.PropertyNameHint) { name ->
            val trimmedName = name.trim()
            if (trimmedName.isBlank()) {
                showError(UiStrings.PropertyNameHint)
                return@requestText
            }

            requestText(UiStrings.PropertyValueHint, "", UiStrings.PropertyValueHint) { value ->
                state.properties.add(
                    PropertyData().apply {
                        this.name = trimmedName
                        this.value = value
                    }
                )
                refreshState(state)
            }
        }
    }

    private fun editProperty() {
        if (selectedPropertyIndex !in state.properties.indices) {
            return
        }

        val target = state.properties[selectedPropertyIndex]
        requestText(UiStrings.PropertyNameHint, target.name.orEmpty(), UiStrings.PropertyNameHint) { name ->
            val trimmedName = name.trim()
            if (trimmedName.isBlank()) {
                showError(UiStrings.PropertyNameHint)
                return@requestText
            }

            requestText(UiStrings.PropertyValueHint, target.value.orEmpty(), UiStrings.PropertyValueHint) { value ->
                target.name = trimmedName
                target.value = value
                refreshState(state)
            }
        }
    }

    private fun deleteProperty() {
        if (selectedPropertyIndex !in state.properties.indices) {
            return
        }

        state.properties.removeAt(selectedPropertyIndex)
        selectedPropertyIndex = -1
        refreshState(state)
    }

    private fun updatePropertyButtons() {
        val selected = selectedPropertyIndex in state.properties.indices
        editPropertyButton.isDisabled = !selected
        deletePropertyButton.isDisabled = !selected
    }

    private fun showError(message: String) {
        SimpleMessageDialog(UiStrings.MapOpFailed, message, style).show(stage)
    }

    private fun requestText(title: String, initial: String, hint: String, onInput: (String) -> Unit) {
        Gdx.input.getTextInput(
            object : Input.TextInputListener {
                override fun input(text: String) {
                    onInput.invoke(text)
                }

                override fun canceled() {
                }
            },
            title,
            initial,
            hint
        )
    }

    private fun copyState(): MapManageState {
        val copiedProperties = state.properties.map {
            PropertyData().apply {
                name = it.name
                value = it.value
                content = it.content
            }
        }.toMutableList()

        return state.copy(properties = copiedProperties)
    }

    private fun anchorDisplay(anchor: MapResizeAnchor): String {
        return when (anchor) {
            MapResizeAnchor.TOP_LEFT -> UiStrings.AnchorTopLeft
            MapResizeAnchor.CENTER -> UiStrings.AnchorCenter
            MapResizeAnchor.BOTTOM_RIGHT -> UiStrings.AnchorBottomRight
        }
    }

    private fun applyResponsiveSize() {
        val stageWidth = stage?.viewport?.worldWidth ?: Gdx.graphics.width.toFloat()
        val stageHeight = stage?.viewport?.worldHeight ?: Gdx.graphics.height.toFloat()

        val dialogWidth = stageWidth * 0.94f
        val dialogHeight = stageHeight * 0.92f
        setSize(dialogWidth, dialogHeight)
        setPosition((stageWidth - dialogWidth) / 2f, (stageHeight - dialogHeight) / 2f)

        val buttonW = EditorStyles.BUTTON_SMALL_WiDTH * 0.56f
        val buttonH = EditorStyles.BUTTON_SMALL_HEIGHT * 0.56f

        listOf(
            editBaseButton,
            renderOrderButton,
            anchorButton,
            addPropertyButton,
            editPropertyButton,
            deletePropertyButton,
            applyButton,
            saveButton,
            saveAsButton,
            importButton,
            newButton,
            closeButton
        ).forEach { button ->
            button.resize(buttonW, buttonH)
        }

        propertyList.setItemHeight(EditorMetrics.listItemHeight * 0.58f)
        propertyList.setItemSpacing(EditorMetrics.spacing * 0.5f)
        propertyList.refresh()
    }

    override fun act(delta: Float) {
        super.act(delta)
        applyResponsiveSize()
    }

    private data class PropertyItemData(
        val index: Int,
        val propertyName: String,
        val propertyValue: String
    ) : ListItemData {
        override fun getDisplayText(): String = propertyName

        override fun getUniqueId(): String = "property-$index-$propertyName"

        override fun getSubText(): String = propertyValue
    }
}

