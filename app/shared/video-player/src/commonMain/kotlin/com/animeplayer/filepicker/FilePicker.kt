package com.animeplayer.filepicker

import androidx.compose.runtime.Composable

@Composable
expect fun rememberVideoFilePicker(onFilePicked: (String) -> Unit): () -> Unit