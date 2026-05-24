package com.jasmeet.vid_up.api

import com.jasmeet.vid_up.model.ProcessVideoRequest
import com.jasmeet.vid_up.model.ProcessVideoResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface VideoApi {

    @POST("videos/process")
    suspend fun processVideo(@Body request: ProcessVideoRequest): ProcessVideoResponse
}
