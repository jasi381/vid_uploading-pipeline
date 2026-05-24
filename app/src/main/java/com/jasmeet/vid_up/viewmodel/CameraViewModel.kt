package com.jasmeet.vid_up.viewmodel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.jasmeet.vid_up.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class CameraViewModel : ViewModel() {

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _videoUri = MutableStateFlow<Uri?>(null)
    val videoUri: StateFlow<Uri?> = _videoUri.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _uploadProgress = MutableStateFlow(0f)
    val uploadProgress: StateFlow<Float> = _uploadProgress.asStateFlow()

    private val _uploadedUrl = MutableStateFlow<String?>(null)
    val uploadedUrl: StateFlow<String?> = _uploadedUrl.asStateFlow()

    private val _showUrlDialog = MutableStateFlow(false)
    val showUrlDialog: StateFlow<Boolean> = _showUrlDialog.asStateFlow()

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
        _uploadedUrl.value = null
        _showUrlDialog.value = false
    }

    fun uploadVideo(context: Context, file: File) {
        if (!file.exists() || file.length() == 0L) {
            return
        }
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
                    val url = resultData["secure_url"] as? String ?: ""
                    _uploadedUrl.value = url
                    _isUploading.value = false
                    _uploadProgress.value = 1f
                    _showUrlDialog.value = true
                }
                override fun onError(requestId: String, error: ErrorInfo) {
                    _isUploading.value = false
                }
                override fun onReschedule(requestId: String, error: ErrorInfo) {}
            }).dispatch()
    }

    fun copyUrl(context: Context) {
        val url = _uploadedUrl.value ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Video URL", url))
        Toast.makeText(context, "URL copied to clipboard", Toast.LENGTH_SHORT).show()
        _showUrlDialog.value = false
    }

    fun dismissUrlDialog() {
        _showUrlDialog.value = false
    }
}
