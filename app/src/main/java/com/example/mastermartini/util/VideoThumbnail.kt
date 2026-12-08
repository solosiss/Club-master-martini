package com.example.mastermartini.util

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.ByteArrayOutputStream

/** Un fotograma del video (al segundo 1, o el primero si es más corto) como JPEG de hasta 640 px de ancho; null si no se puede leer. */
fun extractThumbnailJpeg(context: Context, uri: Uri): ByteArray? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(0L) ?: return null
        val scaled = if (frame.width > 640) Bitmap.createScaledBitmap(frame, 640, frame.height * 640 / frame.width, true) else frame
        ByteArrayOutputStream().also { scaled.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
    } catch (e: Exception) {
        null
    } finally {
        retriever.release()
    }
}
