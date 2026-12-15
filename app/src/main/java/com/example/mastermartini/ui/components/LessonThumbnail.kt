package com.example.mastermartini.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.example.mastermartini.util.youtubeThumbnailUrl
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.mastermartini.data.model.Lesson
import com.example.mastermartini.data.remote.VideoAccess

/** Miniatura del backend (pide sesión); sin miniatura o sin red queda el fondo verde con ícono de play. */
@Composable
fun LessonThumbnail(lesson: Lesson, modifier: Modifier = Modifier) {
    val id = lesson.backendId
    Box(modifier = modifier.background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(48.dp))
        if (lesson.hasThumbnail && id != null) {
            val request = ImageRequest.Builder(LocalContext.current)
                .data(VideoAccess.thumbnailUrl(id))
                .apply { VideoAccess.headers().forEach { (k, v) -> addHeader(k, v) } }
                .build()
            AsyncImage(model = request, contentDescription = lesson.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            val yt = lesson.youtubeId
            if (yt != null) {
                AsyncImage(model = youtubeThumbnailUrl(yt), contentDescription = lesson.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
