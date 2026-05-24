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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jasmeet.vid_up.ui.components.CameraPreview
import com.jasmeet.vid_up.ui.components.RecordButton
import com.jasmeet.vid_up.ui.components.RecordingTimer
import com.jasmeet.vid_up.ui.components.UploadSection
import com.jasmeet.vid_up.ui.components.UrlDialog
import com.jasmeet.vid_up.ui.components.VideoPlayerView
import com.jasmeet.vid_up.ui.theme.Rose600
import com.jasmeet.vid_up.ui.theme.Slate950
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
    val processingStatus by viewModel.processingStatus.collectAsState()
    val processingProgress by viewModel.processingProgress.collectAsState()
    val hlsUrl by viewModel.hlsUrl.collectAsState()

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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Slate950,
                            Color(0xFF0A0A1A),
                            Color(0xFF0F0F23)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(20.dp))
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

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.4f)
                                    ),
                                    startY = 0f,
                                    endY = 200f
                                )
                            )
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                    )

                    RecordingTimer(
                        isRecording = isRecording,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )

                    if (!permissionsGranted) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.6f),
                                            Color.Black.copy(alpha = 0.85f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(32.dp)
                            ) {
                                Text(
                                    text = "Camera & Audio Access",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Permissions required to record video",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(24.dp))
                                Button(
                                    onClick = {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.CAMERA,
                                                Manifest.permission.RECORD_AUDIO
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Rose600
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth(0.6f)
                                        .height(50.dp)
                                ) {
                                    Text(
                                        text = "Grant Permissions",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = videoUri == null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!isRecording) {
                                Text(
                                    text = "Tap to record",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                                Spacer(Modifier.height(8.dp))
                            }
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
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = videoUri != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    UploadSection(
                        isUploading = isUploading,
                        uploadProgress = uploadProgress,
                        processingStatus = processingStatus,
                        processingProgress = processingProgress,
                        onUpload = { recordedFile?.let { viewModel.uploadVideo(context, it) } },
                        onRecordAgain = { viewModel.resetRecording() },
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }

    if (hlsUrl != null && processingStatus == "ready") {
        UrlDialog(
            url = hlsUrl!!,
            onDismiss = { viewModel.dismissUrlDialog() },
            onCopy = { viewModel.copyUrl(context) }
        )
    }
}
