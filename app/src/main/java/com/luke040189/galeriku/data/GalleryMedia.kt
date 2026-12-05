package com.luke040189.galeriku.data

import android.net.Uri

data class GalleryMedia(
    val id: Long,
    val uri: Uri,
    val name: String,
    val date: Long,
    val size: Long,
    val mimeType: String,
    val bucketName: String = "Lainnya"
)
