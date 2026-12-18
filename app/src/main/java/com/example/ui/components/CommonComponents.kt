package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SolleGray100
import com.example.ui.theme.SolleGray200
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleRed200
import com.example.ui.theme.SolleYellow50
import com.example.ui.theme.SolleYellow200
import com.example.ui.theme.SolleYellow600

@Composable
fun DataUrlImage(
    dataUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: @Composable () -> Unit = {},
) {
    val imageBitmap: ImageBitmap? = remember(dataUrl) {
        if (dataUrl.isNullOrBlank()) null
        else {
            val comma = dataUrl.indexOf(',')
            if (comma <= 0) null
            else try {
                val bytes = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }
    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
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
    gradientColors: List<Color> = listOf(Color(0xFFDC2626), SolleRed700),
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
                    color = SolleGray800,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SolleGray500,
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

    val bg = if (never) SolleRed50 else SolleYellow50
    val border = if (never) SolleRed200 else SolleYellow200
    val tint = if (never) SolleRed700 else SolleYellow600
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
                color = SolleGray800,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onNavigateBackup,
                modifier = Modifier.testTag("backup_reminder_button"),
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
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SolleGray200),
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
                    .testTag("trimester_tab_$value"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected) SolleRed700 else SolleGray100,
                    contentColor = if (selected) Color.White else SolleGray800,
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
                modifier = Modifier.testTag("confirm_dialog_ok"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("confirm_dialog_cancel"),
            ) {
                Text("Annuler")
            }
        },
    )
}
