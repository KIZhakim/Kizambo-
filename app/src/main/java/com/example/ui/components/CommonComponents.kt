package com.example.ui.components

import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.media.ImageFileStore
import com.example.ui.theme.SolleRed200
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed600
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleYellow200
import com.example.ui.theme.SolleYellow50
import com.example.ui.theme.SolleYellow600
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object BitmapUiCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun get(key: String): ImageBitmap? = cache.get(key)
    fun put(key: String, bmp: ImageBitmap) {
        cache.put(key, bmp)
    }
}

@Composable
fun DataUrlImage(
    dataUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    var imageBitmap by remember(dataUrl) {
        mutableStateOf(if (!dataUrl.isNullOrBlank()) BitmapUiCache.get(dataUrl) else null)
    }

    LaunchedEffect(dataUrl) {
        if (dataUrl.isNullOrBlank()) {
            imageBitmap = null
            return@LaunchedEffect
        }
        val cached = BitmapUiCache.get(dataUrl)
        if (cached != null) {
            imageBitmap = cached
            return@LaunchedEffect
        }
        val decoded = withContext(Dispatchers.IO) {
            ImageFileStore.decodeBitmap(context, dataUrl)?.asImageBitmap()
        }
        if (decoded != null) {
            BitmapUiCache.put(dataUrl, decoded)
        }
        imageBitmap = decoded
    }

    val loaded = imageBitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
    } else {
        placeholder()
    }
}

@Composable
fun ScreenHeaderCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    gradientColors: List<Color> = listOf(SolleRed600, SolleRed700),
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(gradientColors)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun BackupReminderBanner(
    studentCount: Int,
    daysSinceExport: Int?,
    onNavigateBackup: () -> Unit,
) {
    if (studentCount == 0) return
    val never = daysSinceExport == null
    val stale = daysSinceExport != null && daysSinceExport >= 7
    if (!never && !stale) return

    val bg = if (never) MaterialTheme.colorScheme.errorContainer else SolleYellow50
    val border = if (never) SolleRed200 else SolleYellow200
    val tint = if (never) MaterialTheme.colorScheme.primary else SolleYellow600
    val message = if (never) {
        "Aucune sauvegarde exportée pour l'instant : pensez à enregistrer vos données sur un support externe."
    } else {
        "Dernière sauvegarde il y a $daysSinceExport jour(s) : pensez à exporter une copie à jour."
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_reminder_banner"),
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = tint)
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (never) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF422006),
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onNavigateBackup,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("backup_reminder_button"),
            ) {
                Text("Sauvegarder", color = tint, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun InfoBanner(
    icon: ImageVector,
    text: String,
    containerColor: Color = SolleYellow50,
    borderColor: Color = SolleYellow200,
    contentColor: Color = SolleYellow600,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = containerColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
            Text(text = text, style = MaterialTheme.typography.bodySmall, color = contentColor)
        }
    }
}

@Composable
fun SolleCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        content()
    }
}

@Composable
fun TrimesterSelectorRow(
    selectedTrimester: Int,
    onSelect: (Int) -> Unit,
    includeAnnual: Boolean = false,
) {
    val options = if (includeAnnual) {
        listOf(1 to "Trim. 1", 2 to "Trim. 2", 3 to "Trim. 3", 0 to "Annuel")
    } else {
        listOf(1 to "Trimestre 1", 2 to "Trimestre 2", 3 to "Trimestre 3")
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            val selected = selectedTrimester == value
            Button(
                onClick = { onSelect(value) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("trimester_tab_$value"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                ),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirmer",
    confirmColor: Color = SolleRed700,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = confirmColor),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_dialog_ok"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_dialog_cancel"),
            ) {
                Text("Annuler")
            }
        },
    )
}
