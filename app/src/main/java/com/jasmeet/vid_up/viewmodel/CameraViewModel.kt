package com.jasmeet.vid_up.viewmodel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.jasmeet.vid_up.BuildConfig
import com.jasmeet.vid_up.api.ApiClient
import com.jasmeet.vid_up.model.ProcessVideoRequest
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.UUID

class CameraViewModel : ViewModel() {

    private val firestore = FirebaseFirestore.getInstance()
    private val videoApi = ApiClient.videoApi

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _videoUri = MutableStateFlow<Uri?>(null)
    val videoUri: StateFlow<Uri?> = _videoUri.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _uploadProgress = MutableStateFlow(0f)
    val uploadProgress: StateFlow<Float> = _uploadProgress.asStateFlow()

    private val _processingStatus = MutableStateFlow<String?>(null)
    val processingStatus: StateFlow<String?> = _processingStatus.asStateFlow()

    private val _processingProgress = MutableStateFlow(0)
    val processingProgress: StateFlow<Int> = _processingProgress.asStateFlow()

    private val _hlsUrl = MutableStateFlow<String?>(null)
    val hlsUrl: StateFlow<String?> = _hlsUrl.asStateFlow()

    private var currentVideoId: String? = null

    fun onRecordingStarted() {
        _isRecording.value = true
    }

    fun onRecordingFinished(uri: Uri) {
        _isRecording.value = false
        _videoUri.value = uri
    }

    fun onRecordingError() {
        _isRecording.value = false
    }

    fun resetRecording() {
        _videoUri.value = null
        _uploadProgress.value = 0f
        _processingStatus.value = null
        _processingProgress.value = 0
        _hlsUrl.value = null
        currentVideoId = null
    }

    fun uploadVideo(context: Context, file: File) {
        if (!file.exists() || file.length() == 0L) return

        val videoId = UUID.randomUUID().toString()
        currentVideoId = videoId

        _isUploading.value = true
        _uploadProgress.value = 0f

        MediaManager.get().upload(file.absolutePath)
            .unsigned(BuildConfig.CLOUDINARY_UPLOAD_PRESET)
            .option("resource_type", "video")
            .callback(object : UploadCallback {
                override fun onStart(requestId: String) {}
                override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {
                    _uploadProgress.value =
                        if (totalBytes > 0) bytes.toFloat() / totalBytes else 0f
                }
                override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                    val rawVideoUrl = resultData["secure_url"] as? String ?: ""
                    _uploadProgress.value = 1f

                    createFirestoreDocument(videoId, rawVideoUrl)
                    callProcessApi(videoId, rawVideoUrl)
                    listenToFirestore(videoId)
                }
                override fun onError(requestId: String, error: ErrorInfo) {
                    _isUploading.value = false
                }
                override fun onReschedule(requestId: String, error: ErrorInfo) {}
            }).dispatch()
    }

    private fun createFirestoreDocument(videoId: String, rawVideoUrl: String) {
        val data = hashMapOf(
            "videoId" to videoId,
            "userId" to "anonymous",
            "rawVideoUrl" to rawVideoUrl,
            "thumbnailUrl" to null,
            "hlsUrl" to null,
            "status" to "uploaded",
            "progress" to 0,
            "error" to null,
            "createdAt" to Timestamp.now(),
            "updatedAt" to Timestamp.now(),
        )
        firestore.collection("videos").document(videoId).set(data)
    }

    private fun callProcessApi(videoId: String, rawVideoUrl: String) {
        viewModelScope.launch {
            try {
                val request = ProcessVideoRequest(
                    videoId = videoId,
                    userId = "anonymous",
                    rawVideoUrl = rawVideoUrl,
                )
                videoApi.processVideo(request)
            } catch (e: Exception) {
                _processingStatus.value = "failed"
            }
        }
    }

    private fun listenToFirestore(videoId: String) {
        firestore.collection("videos").document(videoId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener

                val status = snapshot.getString("status") ?: return@addSnapshotListener
                val progress = snapshot.getLong("progress")?.toInt() ?: 0
                val hls = snapshot.getString("hlsUrl")

                _processingStatus.value = status
                _processingProgress.value = progress

                if (status == "ready") {
                    _hlsUrl.value = hls
                    _isUploading.value = false
                } else if (status == "failed") {
                    _isUploading.value = false
                }
            }
    }

    fun copyUrl(context: Context) {
        val url = _hlsUrl.value ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("HLS URL", url))
        Toast.makeText(context, "HLS URL copied to clipboard", Toast.LENGTH_SHORT).show()
        _hlsUrl.value = null
    }

    fun dismissUrlDialog() {
        _hlsUrl.value = null
    }
}
