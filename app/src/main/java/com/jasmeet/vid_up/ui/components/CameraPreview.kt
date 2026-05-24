package com.jasmeet.vid_up.ui.components

import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onPreviewViewCreated: (PreviewView) -> Unit = {}
) {
    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).also { view ->
                onPreviewViewCreated(view)
            }
        },
        modifier = modifier
    )
}
