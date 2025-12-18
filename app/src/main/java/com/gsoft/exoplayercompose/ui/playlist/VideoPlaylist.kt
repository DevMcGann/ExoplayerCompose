package com.gsoft.exoplayercompose.ui.playlist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gsoft.exoplayercompose.data.model.VideoItem

@Composable
fun VideoPlaylist(
    videos: List<VideoItem>,
    selectedIndex: Int,
    onVideoSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        itemsIndexed(videos) { index, video ->
            PlaylistItem(
                video = video,
                isSelected = index == selectedIndex,
                onClick = { onVideoSelected(index) }
            )
        }
    }
}

