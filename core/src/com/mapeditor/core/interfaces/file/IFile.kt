package com.mapeditor.core.interfaces.file

interface IFile {
    /** 文件名 */
    val name: String
    /** 文件路径 */
    val path: String
    /** 是否为目录 */
    val isDirectory: Boolean
    /** 是否为文件 */
    val isFile: Boolean
}