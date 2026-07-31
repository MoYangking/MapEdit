package com.mapeditor.ui

/**
 * Centralized UI strings (no Skin/i18n system).
 *
 * Keep this small and grow as needed to reduce scattered hard-coded text.
 */
object UiStrings {
    const val Layers = "图层"
    const val LayerManager = "图层管理"
    const val TilesManager = "图块管理"
    const val Map = "地图"
    const val Menu = "菜单"
    const val Dev = "开发中"

    const val Undo = "撤销"
    const val Redo = "重做"

    const val Back = "返回"
    const val Select = "选择"
    const val Cancel = "取消"
    const val Confirm = "确认"

    const val Tile = "地块"
    const val Unnamed = "未命名"

    const val MapManageTitle = "地图管理"
    const val MapPropertiesTitle = "地图属性"

    const val Save = "保存"
    const val SaveAs = "另存为"
    const val ImportMap = "导入地图"
    const val NewMap = "新建地图"
    const val ApplyProperties = "应用属性"
    const val EditProperties = "编辑属性"

    const val Width = "宽"
    const val Height = "高"
    const val TileWidth = "瓦片宽"
    const val TileHeight = "瓦片高"
    const val Orientation = "方向"
    const val RenderOrder = "渲染顺序"
    const val ResizeAnchor = "尺寸锚点"
    const val CustomProperties = "自定义属性"

    const val CurrentFile = "当前文件"
    const val Unsaved = "未保存"
    const val Saved = "已保存"

    const val NoFile = "未指定"
    const val InvalidNumber = "请输入有效数字"
    const val InvalidPositiveNumber = "请输入大于 0 的数字"
    const val NeedFilename = "请输入文件名"

    const val ConfirmImportWithUnsaved = "存在未保存修改，确认导入并覆盖当前地图吗？"
    const val ConfirmNewWithUnsaved = "存在未保存修改，确认新建地图并丢弃当前修改吗？"
    const val ConfirmOverwrite = "目标文件已存在，确认覆盖吗？"

    const val PathPickerOpenTitle = "选择地图文件"
    const val PathPickerSaveTitle = "选择保存目录"
    const val InputFilenameTitle = "输入文件名"
    const val InputFilenameHint = "请输入文件名（可不带 .tmx）"

    const val AnchorTopLeft = "左上"
    const val AnchorCenter = "中心"
    const val AnchorBottomRight = "右下"

    const val AddProperty = "添加属性"
    const val EditProperty = "编辑属性"
    const val DeleteProperty = "删除属性"
    const val PropertyNameHint = "属性名"
    const val PropertyValueHint = "属性值"

    const val MapOpSuccess = "操作成功"
    const val MapOpFailed = "操作失败"
}
