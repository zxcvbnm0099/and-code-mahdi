package com.yugahashimoto.andcode.feature.update

import com.yugahashimoto.andcode.core.update.UpdateDownloadProgress
import java.io.File

sealed interface UpdateDialogStage {
    data object Idle : UpdateDialogStage

    data class Downloading(val progress: UpdateDownloadProgress) : UpdateDialogStage

    data class ReadyToInstall(val apkFile: File) : UpdateDialogStage

    data class Failed(val message: String) : UpdateDialogStage
}
