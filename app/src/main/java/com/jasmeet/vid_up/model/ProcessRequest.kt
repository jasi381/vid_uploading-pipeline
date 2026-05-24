package com.jasmeet.vid_up.model

data class ProcessVideoRequest(
    val videoId: String,
    val userId: String,
    val rawVideoUrl: String,
)

data class ProcessVideoResponse(
    val jobId: String,
    val videoId: String,
    val status: String,
)
