package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.ui.theme.SolleGray700
import com.example.ui.theme.SolleRed700
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

class ImagePickerController(
    val pickFromGallery: () -> Unit,
    val captureWithCamera: () -> Unit,
)

@Composable
fun rememberImagePickerController(
    onImageLoaded: (Bitmap) -> Unit,
    onMessage: (String) -> Unit,
): ImagePickerController {
    val context = LocalContext.current
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val bmp = decodeScaledBitmapFromUri(context, uri)
            if (bmp != null) onImageLoaded(bmp) else onMessage("Impossible de charger l'image.")
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = cameraUri
        if (success && uri != null) {
            val bmp = decodeScaledBitmapFromUri(context, uri)
            if (bmp != null) onImageLoaded(bmp) else onMessage("Photo introuvable.")
        }
    }

    val launchCamera = {
        val dir = File(context.cacheDir, "camera_tmp").apply { if (!exists()) mkdirs() }
        val photoFile = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
        cameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            onMessage("Autorisation caméra refusée. Utilisez la galerie.")
        }
    }

    return remember(context) {
        ImagePickerController(
            pickFromGallery = {
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            captureWithCamera = {
                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) launchCamera() else cameraPermLauncher.launch(Manifest.permission.CAMERA)
            },
        )
    }
}

fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1600): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ImageCropperDialog(
    sourceBitmap: Bitmap,
    aspectRatio: Float, // 1f for square, 0.75f for 3:4 portrait
    maxWidthPx: Int,
    title: String = "Rogner la photo",
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit,
    onRetake: (() -> Unit)? = null,
) {
    var rotationDeg by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var userZoom by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var offset by remember(sourceBitmap) { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }

    val baseScale = remember(sourceBitmap, canvasSize, rotationDeg) {
        if (canvasSize.width == 0 || canvasSize.height == 0) 1f
        else {
            val swap = (rotationDeg.roundToInt() % 180) != 0
            val imgW = (if (swap) sourceBitmap.height else sourceBitmap.width).toFloat()
            val imgH = (if (swap) sourceBitmap.width else sourceBitmap.height).toFloat()
            min(canvasSize.width / imgW, canvasSize.height / imgH).coerceAtMost(2f)
        }
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111827))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCancel, modifier = Modifier.testTag("cropper_close_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            userZoom = (userZoom * zoom).coerceIn(0.3f, 8f)
                            offset += pan
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cw = size.width
                    val ch = size.height
                    drawRect(Color(0xFF1A1A1A), size = size)

                    val totalScale = baseScale * userZoom
                    val cx = cw / 2f + offset.x
                    val cy = ch / 2f + offset.y

                    withTransform({
                        translate(cx, cy)
                        rotate(rotationDeg, pivot = Offset.Zero)
                        scale(totalScale, totalScale, pivot = Offset.Zero)
                    }) {
                        drawImage(
                            image = imageBitmap,
                            topLeft = Offset(-imageBitmap.width / 2f, -imageBitmap.height / 2f),
                        )
                    }

                    val cropW = min(cw * 0.8f, ch * 0.8f * aspectRatio)
                    val cropH = cropW / aspectRatio
                    val cropX = (cw - cropW) / 2f
                    val cropY = (ch - cropH) / 2f

                    val overlay = Color.Black.copy(alpha = 0.55f)
                    drawRect(overlay, topLeft = Offset.Zero, size = Size(cw, cropY))
                    drawRect(overlay, topLeft = Offset(0f, cropY), size = Size(cropX, cropH))
                    drawRect(overlay, topLeft = Offset(cropX + cropW, cropY), size = Size(cw - cropX - cropW, cropH))
                    drawRect(overlay, topLeft = Offset(0f, cropY + cropH), size = Size(cw, ch - cropY - cropH))

                    drawRect(
                        color = Color.White,
                        topLeft = Offset(cropX, cropY),
                        size = Size(cropW, cropH),
                        style = Stroke(width = 4f),
                    )
                    // Rule of thirds
                    val thirdColor = Color.White.copy(alpha = 0.4f)
                    drawLine(thirdColor, Offset(cropX + cropW / 3f, cropY), Offset(cropX + cropW / 3f, cropY + cropH), 1f)
                    drawLine(thirdColor, Offset(cropX + cropW * 2f / 3f, cropY), Offset(cropX + cropW * 2f / 3f, cropY + cropH), 1f)
                    drawLine(thirdColor, Offset(cropX, cropY + cropH / 3f), Offset(cropX + cropW, cropY + cropH / 3f), 1f)
                    drawLine(thirdColor, Offset(cropX, cropY + cropH * 2f / 3f), Offset(cropX + cropW, cropY + cropH * 2f / 3f), 1f)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111827))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Zoom", color = Color.White)
                    Slider(
                        value = userZoom,
                        onValueChange = { userZoom = it },
                        valueRange = 0.3f..8f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = SolleRed700, activeTrackColor = SolleRed700),
                    )
                    Button(
                        onClick = {
                            rotationDeg = (rotationDeg + 90f) % 360f
                            offset = Offset.Zero
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SolleGray700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("cropper_rotate_button"),
                    ) {
                        Icon(Icons.Default.RotateRight, contentDescription = "Rotation", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rotation")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    if (onRetake != null) {
                        Button(
                            onClick = onRetake,
                            colors = ButtonDefaults.buttonColors(containerColor = SolleGray700),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("cropper_retake_button"),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reprendre")
                        }
                    }
                    Button(
                        onClick = {
                            val dataUrl = renderCroppedDataUrl(
                                src = sourceBitmap,
                                canvasSize = canvasSize,
                                aspectRatio = aspectRatio,
                                maxWidthPx = maxWidthPx,
                                baseScale = baseScale,
                                userZoom = userZoom,
                                rotationDeg = rotationDeg,
                                offset = offset,
                            )
                            onConfirm(dataUrl)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("cropper_confirm_button"),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Valider", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onCancel,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4B5563)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("cropper_cancel_button"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Annuler")
                    }
                }
            }
        }
    }
}

private fun renderCroppedDataUrl(
    src: Bitmap,
    canvasSize: IntSize,
    aspectRatio: Float,
    maxWidthPx: Int,
    baseScale: Float,
    userZoom: Float,
    rotationDeg: Float,
    offset: Offset,
): String {
    val cw = canvasSize.width.coerceAtLeast(300).toFloat()
    val ch = canvasSize.height.coerceAtLeast(300).toFloat()
    val cropW = min(cw * 0.8f, ch * 0.8f * aspectRatio)
    val cropH = cropW / aspectRatio
    val cropX = (cw - cropW) / 2f
    val cropY = (ch - cropH) / 2f

    var outW = cropW.roundToInt().coerceAtLeast(1)
    var outH = cropH.roundToInt().coerceAtLeast(1)
    val ratio = outW.toFloat() / outH.toFloat()
    if (maxOf(outW, outH) > maxWidthPx) {
        if (outW >= outH) {
            outW = maxWidthPx
            outH = (maxWidthPx / ratio).roundToInt().coerceAtLeast(1)
        } else {
            outH = maxWidthPx
            outW = (maxWidthPx * ratio).roundToInt().coerceAtLeast(1)
        }
    }

    val outBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(outBitmap)
    canvas.drawColor(android.graphics.Color.WHITE)

    val outScaleX = outW / cropW
    val outScaleY = outH / cropH
    val totalScale = baseScale * userZoom
    val cx = (cw / 2f + offset.x - cropX) * outScaleX
    val cy = (ch / 2f + offset.y - cropY) * outScaleY

    val matrix = Matrix().apply {
        postTranslate(-src.width / 2f, -src.height / 2f)
        postRotate(rotationDeg)
        postScale(totalScale * outScaleX, totalScale * outScaleY)
        postTranslate(cx, cy)
    }
    canvas.drawBitmap(src, matrix, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))

    var quality = 75
    var bytes: ByteArray
    do {
        val baos = ByteArrayOutputStream()
        outBitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        bytes = baos.toByteArray()
        quality -= 10
    } while (bytes.size > 110_000 && quality >= 25)

    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
    return "data:image/jpeg;base64,$b64"
}
