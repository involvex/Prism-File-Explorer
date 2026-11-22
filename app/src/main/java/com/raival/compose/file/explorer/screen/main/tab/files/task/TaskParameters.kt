package com.raival.compose.file.explorer.screen.main.tab.files.task

import com.raival.compose.file.explorer.screen.main.tab.files.holder.ContentHolder

interface TaskParameters

data class CopyTaskParameters(
    val destHolder: ContentHolder
) : TaskParameters

class DeleteTaskParameters : TaskParameters

data class CompressTaskParameters(
    val destPath: String,
    val password: String = "",
    val format: CompressFormat = CompressFormat.ZIP
) : TaskParameters

enum class CompressFormat {
    ZIP,
    SEVEN_Z
}

data class RenameTaskParameters(
    val newName: String,
    val toFind: String,
    val toReplace: String,
    val useRegex: Boolean
) : TaskParameters

data class ApksMergeTaskParameters(
    val autoSign: Boolean
) : TaskParameters
