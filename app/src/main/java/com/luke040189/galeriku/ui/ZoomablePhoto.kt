package com.luke040189.galeriku.ui

import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.luke040189.galeriku.data.GalleryMedia

@Composable
fun ZoomablePhoto(media: GalleryMedia) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var rotation by remember { mutableStateOf(0f) }

    val state = rememberTransformableState { zoomChange, offsetChange, rotationChange ->
        scale = (scale * zoomChange).coerceIn(0.35f, 5f)
        offset += offsetChange
        rotation += rotationChange
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .transformable(state = state, canPan = { true })
            .pointerInput(media.id) {
                detectTapGestures(
                    onDoubleTap = {
                        scale = if (scale > 1f) 1f else 2.5f
                        offset = Offset.Zero
                        rotation = 0f
                    }
                )
            },
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(media.uri).crossfade(false).build(),
            contentDescription = media.name,
            modifier = Modifier.fillMaxSize()
                .graphicsLayer(
                    scaleX = scale, scaleY = scale,
                    translationX = offset.x, translationY = offset.y,
                    rotationZ = rotation,
                    transformOrigin = TransformOrigin.Center
                )
        )
    }
}