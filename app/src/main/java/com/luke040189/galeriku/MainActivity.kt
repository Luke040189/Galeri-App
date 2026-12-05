package com.luke040189.galeriku

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.luke040189.galeriku.data.GalleryMedia
import com.luke040189.galeriku.ui.GalleryViewModel
import com.luke040189.galeriku.ui.ZoomablePhoto

class MainActivity : ComponentActivity() {
    private val vm: GalleryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val media by vm.media.collectAsState()
                var selected by remember { mutableStateOf<GalleryMedia?>(null) }
                val ctx = LocalContext.current
                val perm = if (Build.VERSION.SDK_INT >= 33)
                    Manifest.permission.READ_MEDIA_IMAGES
                else Manifest.permission.READ_EXTERNAL_STORAGE
                val hasPerm = ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED

                if (selected != null) {
                    Box(Modifier.fillMaxSize()) {
                        ZoomablePhoto(media = selected!!)
                        Button(onClick = { selected = null }, modifier = Modifier.padding(16.dp)) {
                            Text("← Balik")
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Text("Galeriku", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(16.dp))
                        if (!hasPerm) {
                            Text("Kasih izin dulu bos biar foto muncul", modifier = Modifier.padding(16.dp))
                        } else if (media.isEmpty()) {
                            Text("Belum ada foto / loading...", modifier = Modifier.padding(16.dp))
                        } else {
                            LazyVerticalGrid(columns = GridCells.Fixed(3), contentPadding = PaddingValues(2.dp)) {
                                items(media) { item ->
                                    AsyncImage(
                                        model = item.uri,
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.aspectRatio(1f).padding(1.dp)
                                            .clickable { selected = item }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // Minta izin pas buka
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.READ_MEDIA_IMAGES), 100)
        } else {
            requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), 100)
        }
    }
}