package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.db.SnapshotHeader
import com.example.security.BackupManager
import com.example.security.ParsedBackupData
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ScreenHeaderCard
import com.example.ui.components.SolleCard
import com.example.ui.theme.SolleBlue600
import com.example.ui.theme.SolleGray100
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGray600
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed700
import kotlinx.coroutines.launch
import java.nio.charset.StandardCharsets

@Composable
fun BackupRestoreScreen(
    snapshots: List<SnapshotHeader>,
    daysSinceExport: Int?,
    isEncryptedBackup: (String) -> Boolean,
    parseBackup: suspend (String, String?) -> ParsedBackupData,
    onExportBackup: (Boolean, Boolean, String, (String?) -> Unit) -> Unit,
    onRestoreBackup: (ParsedBackupData, (String?) -> Unit) -> Unit,
    onCreateSnapshot: () -> Unit,
    onRestoreSnapshot: (String) -> Unit,
    onExportSnapshot: (String, String) -> Unit,
    onResetAll: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var includeHealth by remember { mutableStateOf(true) }
    var encryptExport by remember { mutableStateOf(true) }
    var exportPass by remember { mutableStateOf("") }
    var exportError by remember { mutableStateOf<String?>(null) }

    var pendingEncryptedText by remember { mutableStateOf<String?>(null) }
    var importPass by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var parsedToConfirm by remember { mutableStateOf<ParsedBackupData?>(null) }

    var snapshotToRestore by remember { mutableStateOf<SnapshotHeader?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importError = null
        scope.launch {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalArgumentException("Fichier illisible.")
                if (bytes.size > BackupManager.MAX_BACKUP_BYTES) {
                    throw IllegalArgumentException("Fichier trop volumineux.")
                }
                val text = String(bytes, StandardCharsets.UTF_8)
                if (isEncryptedBackup(text)) {
                    pendingEncryptedText = text
                    importPass = ""
                } else {
                    parsedToConfirm = parseBackup(text, null)
                }
            } catch (e: Exception) {
                importError = e.message ?: "Fichier de sauvegarde invalide."
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.Backup,
                title = "Sauvegarde & Restauration",
                subtitle = daysSinceExport?.let { "Dernier export il y a $it jour(s)" } ?: "Aucune sauvegarde exportée",
                gradientColors = listOf(SolleBlue600, Color(0xFF1E40AF)),
            )
        }

        // Export card
        item {
            SolleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Exporter une sauvegarde", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeHealth, onCheckedChange = { includeHealth = it })
                        Text("Inclure les dossiers médicaux des élèves", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = SolleGreen600, modifier = Modifier.size(18.dp))
                            Text("Chiffrer avec mot de passe (AES-256)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Switch(
                            checked = encryptExport,
                            onCheckedChange = { encryptExport = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = SolleGreen600),
                            modifier = Modifier.testTag("backup_encrypt_switch"),
                        )
                    }
                    if (encryptExport) {
                        OutlinedTextField(
                            value = exportPass,
                            onValueChange = { exportPass = it },
                            label = { Text("Mot de passe (8 caractères min.)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("backup_export_pass"),
                        )
                    }
                    if (!exportError.isNullOrBlank()) {
                        Text(exportError!!, color = SolleRed700, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            exportError = null
                            onExportBackup(includeHealth, encryptExport, exportPass) { err ->
                                exportError = err
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SolleBlue600),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("backup_export_btn"),
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (encryptExport) "Exporter (.kzb.json chiffré)" else "Exporter (.json clair)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Import card
        item {
            SolleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Importer une sauvegarde", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Accepte les fichiers .json ou .kzb.json chiffrés (PBKDF2 + AES-256-GCM). Une copie interne est automatiquement créée avant tout remplacement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SolleGray500,
                    )
                    if (!importError.isNullOrBlank()) {
                        Surface(color = SolleRed50, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(importError!!, color = SolleRed700, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                    OutlinedButton(
                        onClick = { importPicker.launch(arrayOf("application/json", "*/*")) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("backup_import_btn"),
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choisir un fichier de sauvegarde", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Internal snapshots header
        item {
            SolleCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                        Column {
                            Text("Copies internes (${snapshots.size}/7)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Sauvegardes locales automatiques", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    OutlinedButton(
                        onClick = onCreateSnapshot,
                        modifier = Modifier.height(48.dp).testTag("backup_snapshot_create_btn"),
                    ) { Text("Créer") }
                }
            }
        }

        items(snapshots, key = { it.id }) { snap ->
            val reasonLabel = when (snap.reason) {
                "auto" -> "Automatique"
                "before-restore" -> "Avant restauration"
                else -> "Manuelle"
            }
            SolleCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snap.createdAt.take(19).replace('T', ' '), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text("$reasonLabel  •  ${snap.studentsCount} élève(s)", style = MaterialTheme.typography.bodySmall, color = SolleGray500)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onExportSnapshot(snap.id, snap.createdAt.take(10)) },
                            modifier = Modifier.height(48.dp),
                        ) { Text("JSON") }
                        Button(
                            onClick = { snapshotToRestore = snap },
                            colors = ButtonDefaults.buttonColors(containerColor = SolleGreen600),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Restaurer")
                        }
                    }
                }
            }
        }

        // Danger reset card
        item {
            SolleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Réinitialisation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SolleRed700)
                    Text(
                        "Efface l'établissement, les disciplines, les élèves, les notes et les présences (une copie interne de secours reste conservée).",
                        style = MaterialTheme.typography.bodySmall,
                        color = SolleGray600,
                    )
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("backup_reset_btn"),
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Réinitialiser toutes les données", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Encrypted passphrase prompt
    pendingEncryptedText?.let { encText ->
        var decError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { pendingEncryptedText = null },
            title = { Text("Sauvegarde chiffrée", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saisissez le mot de passe pour déchiffrer ce fichier.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = importPass,
                        onValueChange = { importPass = it },
                        label = { Text("Mot de passe") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!decError.isNullOrBlank()) {
                        Text(decError!!, color = SolleRed700, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        decError = null
                        scope.launch {
                            try {
                                val parsed = parseBackup(encText, importPass)
                                pendingEncryptedText = null
                                parsedToConfirm = parsed
                            } catch (e: Exception) {
                                decError = e.message ?: "Mot de passe incorrect."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolleBlue600),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Déchiffrer") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { pendingEncryptedText = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Annuler") }
            },
        )
    }

    // Confirm parsed restore
    parsedToConfirm?.let { data ->
        AlertDialog(
            onDismissRequest = { parsedToConfirm = null },
            title = { Text("Confirmer la restauration", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Cette opération va remplacer les données actuelles par :")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("• Établissement : ${data.establishment?.name ?: "Aucun"}")
                    Text("• Élèves : ${data.students.size}")
                    Text("• Disciplines : ${data.disciplines.size}")
                    Text("• Notes : ${data.grades.size}")
                    Text("• Présences : ${data.attendances.size}")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreBackup(data) { err ->
                            if (err != null) importError = err
                            parsedToConfirm = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Restaurer") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { parsedToConfirm = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Annuler") }
            },
        )
    }

    snapshotToRestore?.let { snap ->
        ConfirmActionDialog(
            title = "Restaurer la copie interne",
            message = "Restaurer la sauvegarde du ${snap.createdAt.take(19).replace('T', ' ')} (${snap.studentsCount} élève(s)) ?",
            confirmLabel = "Restaurer",
            confirmColor = SolleGreen600,
            onConfirm = {
                onRestoreSnapshot(snap.id)
                snapshotToRestore = null
            },
            onDismiss = { snapshotToRestore = null },
        )
    }

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = "Réinitialiser l'application",
            message = "Toutes les données actuelles seront effacées (une copie de sécurité interne est conservée avant suppression). Continuer ?",
            confirmLabel = "Tout effacer",
            onConfirm = {
                onResetAll()
                showResetConfirm = false
            },
            onDismiss = { showResetConfirm = false },
        )
    }
}
