package com.animeplayer.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animeplayer.filepicker.rememberVideoFilePicker
import com.animeplayer.history.PlayHistory
import com.animeplayer.source.VideoSource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    history: List<PlayHistory>,
    onPlaySource: (VideoSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    var url by remember { mutableStateOf("") }
    val pickFile = rememberVideoFilePicker { path ->
        onPlaySource(VideoSource.Local(path))
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("AnimePlayer") })
        },
        modifier = modifier,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Video URL") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                IconButton(
                    onClick = {
                        if (url.isNotBlank()) {
                            onPlaySource(VideoSource.Http(url.trim()))
                        }
                    },
                    enabled = url.isNotBlank(),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Play URL")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { pickFile() }) {
                    Icon(Icons.Default.Add, contentDescription = "Open File")
                }
                Text("Open Local File")
            }

            if (history.isNotEmpty()) {
                Text(
                    "Recent",
                    style = MaterialTheme.typography.titleMedium,
                )
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(history) { item ->
                        val sourceUrl = when (val source = item.source) {
                            is VideoSource.Http -> source.url
                            is VideoSource.Local -> source.uri
                            is VideoSource.Bangumi -> "Bangumi: ${source.animeId}"
                        }
                        ListItem(
                            headlineContent = { Text(item.title) },
                            supportingContent = { Text(sourceUrl) },
                            modifier = Modifier.clickable { onPlaySource(item.source) },
                        )
                    }
                }
            }
        }
    }
}