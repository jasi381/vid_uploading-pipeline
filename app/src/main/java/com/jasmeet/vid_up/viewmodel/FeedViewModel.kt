package com.jasmeet.vid_up.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.jasmeet.vid_up.model.VideoDocument
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FeedViewModel : ViewModel() {

    private val firestore = FirebaseFirestore.getInstance()

    private val _videos = MutableStateFlow<List<VideoDocument>>(emptyList())
    val videos: StateFlow<List<VideoDocument>> = _videos.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadVideos()
    }

    private fun loadVideos() {
        viewModelScope.launch {
            _isLoading.value = true
            firestore.collection("videos")
                .whereEqualTo("status", "ready")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        _isLoading.value = false
                        return@addSnapshotListener
                    }
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(VideoDocument::class.java)
                    }
                    _videos.value = list
                    _isLoading.value = false
                }
        }
    }
}
