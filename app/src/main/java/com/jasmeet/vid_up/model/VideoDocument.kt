package com.jasmeet.vid_up.model

import com.google.firebase.Timestamp

data class VideoDocument(
    val videoId: String = "",
    val userId: String = "",
    val rawVideoUrl: String = "",
    val thumbnailUrl: String? = null,
    val hlsUrl: String? = null,
    val status: String = "uploaded",
    val progress: Int = 0,
    val error: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)
