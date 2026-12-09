package io.github.riyadmondol2006.idsheetstudio.ui.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.riyadmondol2006.idsheetstudio.core.mmToPixels
import io.github.riyadmondol2006.idsheetstudio.domain.model.PhotoItem
import io.github.riyadmondol2006.idsheetstudio.image.DigitalPhotoExporter
import io.github.riyadmondol2006.idsheetstudio.ui.components.rememberPrintDpi
import kotlin.math.roundToInt

/**
 * Asks for the pixel width (and optional maximum file size) of a single digital photo, as online
 * passport and visa applications require. The height follows the photo's size so the proportions
 * match the printed photo.
 */
@Composable
fun DigitalPhotoDialog(
    photo: PhotoItem,
    onDismiss: () -> Unit,
    onSave: (widthPx: Int, maxKb: Int?) -> Unit,
) {
    var widthText by rememberSaveable(photo.id) { mutableStateOf(mmToPixels(photo.size.width, 300).toString()) }
    var kbText by rememberSaveable(photo.id) { mutableStateOf("") }
    val width = widthText.trim().toIntOrNull()?.takeIf { it in DigitalPhotoExporter.MIN_WIDTH..DigitalPhotoExporter.MAX_WIDTH }
    val kbBlank = kbText.isBlank()
    val kb = kbText.trim().toIntOrNull()?.takeIf { it in 5..20_000 }
    val kbValid = kbBlank || kb != null
    val height = width?.let { (it * photo.size.height / photo.size.width).roundToInt() }
    val sourceDpi = rememberPrintDpi(photo)
    // Pixels per inch the file would have at the printed size, compared with what the source holds.
    val outputDpi = width?.let { it / (photo.size.width / 25.4) }
    val upscaled = sourceDpi != null && outputDpi != null && outputDpi > sourceDpi * 1.05

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save as image") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "One cropped JPEG for online applications, using this photo's crop, rotation and background.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = widthText,
                    onValueChange = { widthText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Width (pixels)") },
                    singleLine = true,
                    isError = width == null,
                    supportingText = {
                        Text(
                            if (width == null) "Enter ${DigitalPhotoExporter.MIN_WIDTH}–${DigitalPhotoExporter.MAX_WIDTH}"
                            else "$width × $height px",
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("digital_width"),
                )
                OutlinedTextField(
                    value = kbText,
                    onValueChange = { kbText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Max file size (KB)") },
                    singleLine = true,
                    isError = !kbValid,
                    supportingText = { Text(if (kbValid) "Optional. Leave empty for the best quality." else "Enter 5–20000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("digital_kb"),
                )
                if (upscaled) {
                    Text(
                        "This is larger than the photo's own resolution, so it will be enlarged and may look soft.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (width != null && kbValid) onSave(width, kb) },
                enabled = width != null && kbValid,
                modifier = Modifier.testTag("digital_save"),
            ) { Text("Save…") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
