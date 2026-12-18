package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.prefs.IssuedCodeRecord
import com.example.export.FileExportHelper
import com.example.security.LicenseManager
import com.example.ui.theme.SolleGray100
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGray600
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SolleGreen50
import com.example.ui.theme.SolleGreen200
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleGreen700
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed200
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleRed800
import com.example.ui.theme.SolleRed900
import kotlinx.coroutines.launch
import java.nio.charset.StandardCharsets
import java.security.interfaces.ECPrivateKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DURATIONS = listOf(
    1 to "1 mois",
    3 to "3 mois",
    6 to "6 mois",
    12 to "12 mois",
    24 to "24 mois",
    0 to "Sans limite",
)

private fun fmtEpochSec(sec: Long): String {
    if (sec == 0L) return "Sans limite"
    return SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date(sec * 1000L))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    history: List<IssuedCodeRecord>,
    onAddHistory: suspend (IssuedCodeRecord) -> Unit,
    onClearHistory: suspend () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var privateKey by remember { mutableStateOf<ECPrivateKey?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var school by remember { mutableStateOf("") }
    var months by remember { mutableIntStateOf(12) }
    var durationExpanded by remember { mutableStateOf(false) }
    var lastCode by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }

    val keyPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        errorMsg = null
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalArgumentException("Impossible de lire le fichier.")
            if (bytes.size > 10_000) throw IllegalArgumentException("Fichier trop volumineux pour être une clé.")
            val jwk = String(bytes, StandardCharsets.UTF_8)
            privateKey = LicenseManager.importAdminKey(jwk)
        } catch (e: Exception) {
            privateKey = null
            errorMsg = e.message ?: "Clé illisible."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(SolleRed700, SolleRed800, SolleRed900)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.kizambo_logo),
                contentDescription = "KIZAMBO",
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.height(10.dp))
            Text("KIZAMBO · Administrateur", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Color.White)
            Text("Génération des codes d'activation", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFECACA))
            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    TextButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retour à l'activation")
                    }

                    if (privateKey == null) {
                        Text("1. Déverrouiller l'espace administrateur", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Choisissez votre fichier de clé privée (CLE_PRIVEE_licences….json). Il est lu sur cet appareil uniquement, n'est jamais envoyé ni enregistré, et est oublié quand vous quittez cette page.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SolleGray600,
                        )
                        Button(
                            onClick = { keyPicker.launch(arrayOf("application/json", "*/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_pick_key_button"),
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Choisir le fichier de clé", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Surface(
                            color = SolleGreen50,
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, SolleGreen200),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = SolleGreen700, modifier = Modifier.size(18.dp))
                                    Text("Clé administrateur valide", style = MaterialTheme.typography.bodySmall, color = SolleGreen700, fontWeight = FontWeight.SemiBold)
                                }
                                TextButton(
                                    onClick = {
                                        privateKey = null
                                        lastCode = null
                                        school = ""
                                    },
                                    modifier = Modifier.testTag("admin_lock_button"),
                                ) {
                                    Text("Verrouiller", color = SolleGreen700, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Text("2. Générer un code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        OutlinedTextField(
                            value = school,
                            onValueChange = { school = it },
                            label = { Text("École ou utilisateur") },
                            placeholder = { Text("Ex. École primaire de Tanghin") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_school_input"),
                        )

                        ExposedDropdownMenuBox(
                            expanded = durationExpanded,
                            onExpandedChange = { durationExpanded = it },
                        ) {
                            OutlinedTextField(
                                value = DURATIONS.find { it.first == months }?.second ?: "12 mois",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Durée de validité") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = durationExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("admin_duration_dropdown"),
                            )
                            ExposedDropdownMenu(
                                expanded = durationExpanded,
                                onDismissRequest = { durationExpanded = false },
                            ) {
                                DURATIONS.forEach { (m, lbl) ->
                                    DropdownMenuItem(
                                        text = { Text(lbl) },
                                        onClick = {
                                            months = m
                                            durationExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                errorMsg = null
                                copied = false
                                try {
                                    val generated = LicenseManager.generateLicenseCode(privateKey!!, school, months)
                                    lastCode = generated.code
                                    scope.launch {
                                        onAddHistory(
                                            IssuedCodeRecord(
                                                id = generated.payload.id,
                                                school = generated.payload.school,
                                                iat = generated.payload.iat,
                                                exp = generated.payload.exp,
                                            ),
                                        )
                                    }
                                } catch (e: Exception) {
                                    errorMsg = e.message ?: "Génération impossible."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_generate_button"),
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Générer le code", fontWeight = FontWeight.Bold)
                        }

                        if (!lastCode.isNullOrBlank()) {
                            Text("Code à envoyer au client :", style = MaterialTheme.typography.labelLarge, color = SolleGray800)
                            OutlinedTextField(
                                value = lastCode!!,
                                onValueChange = {},
                                readOnly = true,
                                maxLines = 5,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(lastCode!!))
                                        copied = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SolleGray800),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_copy_button"),
                                ) {
                                    Icon(if (copied) Icons.Default.Check else Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (copied) "Copié" else "Copier")
                                }
                                Button(
                                    onClick = {
                                        FileExportHelper.shareTextWhatsAppOrChooser(
                                            context,
                                            "Votre code d'activation KIZAMBO :\n\n$lastCode",
                                            "Partager le code",
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SolleGreen600),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_share_button"),
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Partager")
                                }
                            }
                        }

                        if (history.isNotEmpty()) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Codes générés sur cet appareil", style = MaterialTheme.typography.labelLarge)
                                TextButton(
                                    onClick = { scope.launch { onClearHistory() } },
                                    modifier = Modifier.testTag("admin_clear_history_button"),
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp), tint = SolleRed700)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Effacer", color = SolleRed700)
                                }
                            }
                            Surface(
                                color = SolleGray100,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    history.take(20).forEach { rec ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(rec.school, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                            Text("${fmtEpochSec(rec.iat)} → ${fmtEpochSec(rec.exp)}", style = MaterialTheme.typography.bodySmall, color = SolleGray500)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Surface(
                            color = SolleRed50,
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, SolleRed200),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = SolleRed700, modifier = Modifier.size(18.dp))
                                Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = SolleRed700)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Page réservée à l'administrateur. Ne partagez jamais votre fichier de clé.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFECACA),
            )
        }
    }
}
