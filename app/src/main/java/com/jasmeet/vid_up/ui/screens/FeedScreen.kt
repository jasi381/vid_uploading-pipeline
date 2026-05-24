package com.jasmeet.vid_up.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jasmeet.vid_up.ui.components.HlsPlayerView
import com.jasmeet.vid_up.viewmodel.FeedViewModel

@Composable
fun FeedScreen(
    viewModel: FeedViewModel = viewModel(),
) {
    val videos by viewModel.videos.collectAsState()
    val listState = rememberLazyListState()

    val currentIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            if (layoutInfo.totalItemsCount > 0) {
                layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: 0
            } else 0
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
    ) {
        items(videos, key = { it.videoId }) { video ->
            FeedItem(
                videoId = video.videoId,
                hlsUrl = video.hlsUrl,
            )
        }
    }
}

@Composable
private fun FeedItem(
    videoId: String,
    hlsUrl: String?,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(0.dp),
    ) {
        if (hlsUrl != null) {
            HlsPlayerView(
                hlsUrl = hlsUrl,
                isMuted = true,
                loop = true,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
