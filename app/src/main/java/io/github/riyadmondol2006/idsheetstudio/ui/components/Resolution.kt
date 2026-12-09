package io.github.riyadmondol2006.idsheetstudio.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import io.github.riyadmondol2006.idsheetstudio.domain.model.PhotoItem
import io.github.riyadmondol2006.idsheetstudio.image.BitmapIO
import io.github.riyadmondol2006.idsheetstudio.image.CropMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Print resolution of the image a photo actually uses (cut-out or original), or null while unknown. */
@Composable
fun rememberPrintDpi(photo: PhotoItem): Int? {
    val dpi by produceState<Int?>(null, photo.activePath, photo.size, photo.transform) {
        val size = withContext(Dispatchers.IO) { BitmapIO.readSize(photo.activePath) }
        value = size?.let { (w, h) -> CropMath.effectiveDpi(w, h, photo.size.width, photo.size.height, photo.transform) }
    }
    return dpi
}
