package com.luke040189.galeriku.ui

import android.app.Application
import android.content.ContentUris
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luke040189.galeriku.data.GalleryMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class GalleryViewModel(app: Application) : AndroidViewModel(app) {
    private val _media = MutableStateFlow<List<GalleryMedia>>(emptyList())
    val media: StateFlow<List<GalleryMedia>> = _media

    init { load() }

    fun load() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = mutableListOf<GalleryMedia>()
            val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val proj = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.MIME_TYPE,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME
            )
            val cursor = getApplication<Application>().contentResolver.query(
                uri, proj, null, null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )
            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val sizeCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val mimeCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val bucketCol = it.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

                while (it.moveToNext()) {
                    val id = it.getLong(idCol)
                    val bucket = if (bucketCol != -1) it.getString(bucketCol) else null
                    list.add(
                        GalleryMedia(
                            id = id,
                            uri = ContentUris.withAppendedId(uri, id),
                            name = it.getString(nameCol) ?: "Unknown",
                            date = it.getLong(dateCol),
                            size = it.getLong(sizeCol),
                            mimeType = it.getString(mimeCol) ?: "image/*",
                            bucketName = bucket ?: "Penyimpanan Internal"
                        )
                    )
                }
            }
            _media.value = list
        }
    }
}
