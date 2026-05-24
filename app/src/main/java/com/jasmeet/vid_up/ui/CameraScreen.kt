package com.jasmeet.vid_up.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jasmeet.vid_up.ui.components.CameraPreview
import com.jasmeet.vid_up.ui.components.RecordButton
import com.jasmeet.vid_up.ui.components.UploadSection
import com.jasmeet.vid_up.ui.components.UrlDialog
import com.jasmeet.vid_up.ui.components.VideoPlayerView
import com.jasmeet.vid_up.viewmodel.CameraViewModel
import java.io.File
import java.util.concurrent.ExecutorService

@Composable
fun CameraScreen(
    cameraExecutor: ExecutorService,
    viewModel: CameraViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val isRecording by viewModel.isRecording.collectAsState()
    val videoUri by viewModel.videoUri.collectAsState()
    val isUploading by viewModel.isUploading.collectAsState()
    val uploadProgress by viewModel.uploadProgress.collectAsState()
    val uploadedUrl by viewModel.uploadedUrl.collectAsState()
    val showUrlDialog by viewModel.showUrlDialog.collectAsState()

    var permissionsGranted by remember { mutableStateOf(false) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var recordedFile by remember { mutableStateOf<File?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result: Map<String, Boolean> ->
        permissionsGranted = result.values.all { it }
    }

    LaunchedEffect(Unit) {
        val missing = listOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        ).filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            permissionsGranted = true
        }
    }

    LaunchedEffect(previewView, permissionsGranted) {
        val view = previewView ?: return@LaunchedEffect
        if (!permissionsGranted) return@LaunchedEffect

        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = view.surfaceProvider
                }
                val recorder = Recorder.Builder().build()
                val capture = VideoCapture.Builder(recorder).build()
                videoCapture = capture
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture
                )
            } catch (_: Exception) { }
        }, ContextCompat.getMainExecutor(context))
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (videoUri != null) {
                    VideoPlayerView(
                        uri = videoUri!!,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CameraPreview(
                        onPreviewViewCreated = { previewView = it },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (!permissionsGranted) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Camera & Audio permissions\nrequired to record video",
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                fontSize = 16.sp
                            )
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.CAMERA,
                                            Manifest.permission.RECORD_AUDIO
                                        )
                                    )
                                },
                                modifier = Modifier.padding(top = 16.dp)
                            ) {
                                Text("Grant Permissions")
                            }
                        }
                    }
                }
            }

            if (videoUri == null) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    RecordButton(
                        isRecording = isRecording,
                        onClick = {
                            if (isRecording) {
                                activeRecording?.stop()
                                activeRecording = null
                            } else {
                                val capture = videoCapture ?: return@RecordButton
                                val file = File(
                                    context.cacheDir,
                                    "vid_${System.currentTimeMillis()}.mp4"
                                )
                                val outputOptions = FileOutputOptions.Builder(file).build()
                                val recording = capture.output
                                    .prepareRecording(context, outputOptions)
                                    .withAudioEnabled()
                                    .start(cameraExecutor) { event ->
                                        when (event) {
                                            is VideoRecordEvent.Start -> {
                                                viewModel.onRecordingStarted()
                                            }
                                            is VideoRecordEvent.Finalize -> {
                                                if (!event.hasError()) {
                                                    recordedFile = file
                                                    viewModel.onRecordingFinished(
                                                        event.outputResults.outputUri
                                                    )
                                                } else {
                                                    viewModel.onRecordingError()
                                                }
                                            }
                                            else -> { }
                                        }
                                    }
                                activeRecording = recording
                            }
                        },
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                UploadSection(
                    isUploading = isUploading,
                    uploadProgress = uploadProgress,
                    onUpload = { recordedFile?.let { viewModel.uploadVideo(context, it) } },
                    onRecordAgain = { viewModel.resetRecording() },
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }

    if (showUrlDialog && uploadedUrl != null) {
        UrlDialog(
            url = uploadedUrl!!,
            onDismiss = { viewModel.dismissUrlDialog() },
            onCopy = { viewModel.copyUrl(context) }
        )
    }
}
