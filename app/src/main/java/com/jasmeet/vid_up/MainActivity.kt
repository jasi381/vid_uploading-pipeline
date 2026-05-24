package com.jasmeet.vid_up

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cloudinary.android.MediaManager
import com.jasmeet.vid_up.ui.CameraScreen
import com.jasmeet.vid_up.ui.theme.Vid_upTheme
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private val cameraExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        try {
            MediaManager.get()
        } catch (_: Exception) {
            val config = mapOf("cloud_name" to BuildConfig.CLOUDINARY_CLOUD_NAME)
            MediaManager.init(this, config as Map<String, Any>)
        }

        setContent {
            Vid_upTheme {
                CameraScreen(cameraExecutor)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}
