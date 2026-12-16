package com.example.mastermartini.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.mastermartini.BuildConfig
import com.example.mastermartini.data.model.Product
import com.example.mastermartini.data.remote.FotosMastermartini
import com.example.mastermartini.data.remote.VideoAccess
import com.example.mastermartini.ui.theme.MartiniGreen

const val MEDIA_PREFIX = "mm-media:"

/** Foto del producto: subida al backend, de mastermartini.cl o incluida en la app; sin ninguna, un ícono. */
@Composable
fun ProductImage(product: Product, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        val origen = product.imageUrl
        when {
            origen != null -> key(origen) {
                val url by produceState<String?>(null) {
                    value = if (origen.startsWith(MEDIA_PREFIX)) FotosMastermartini.url(origen.removePrefix(MEDIA_PREFIX).toLong()) else origen
                }
                Icon(Icons.Default.Inventory2, contentDescription = null, tint = MartiniGreen.copy(alpha = 0.35f), modifier = Modifier.size(40.dp))
                url?.let { u ->
                    val request = ImageRequest.Builder(LocalContext.current).data(u)
                        .apply { if (u.startsWith(BuildConfig.API_BASE_URL)) VideoAccess.headers().forEach { (k, v) -> addHeader(k, v) } }
                        .build()
                    AsyncImage(request, contentDescription = product.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                }
            }
            product.imageRes != null -> Image(painterResource(product.imageRes), contentDescription = product.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            else -> Icon(Icons.Default.Inventory2, contentDescription = null, tint = MartiniGreen.copy(alpha = 0.35f), modifier = Modifier.size(40.dp))
        }
    }
}
