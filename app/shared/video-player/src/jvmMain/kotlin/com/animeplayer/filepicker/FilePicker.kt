package com.animeplayer.filepicker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame

@Composable
actual fun rememberVideoFilePicker(onFilePicked: (String) -> Unit): () -> Unit {
    return remember {
        {
            val dialog = FileDialog(null as Frame?, "Select Video", FileDialog.LOAD)
            dialog.isVisible = true
            val file = dialog.file
            if (file != null) {
                onFilePicked("${dialog.directory}$file")
            }
        }
    }
}