package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.db.EstablishmentEntity
import com.example.data.db.newUid
import com.example.ui.components.DataUrlImage
import com.example.ui.components.ImageCropperDialog
import com.example.ui.components.ScreenHeaderCard
import com.example.ui.components.SolleCard
import com.example.ui.components.rememberImagePickerController
import com.example.ui.theme.SolleGray100
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGray600
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleRed800
import com.example.ui.theme.SolleYellow400

@Composable
fun EstablishmentScreen(
    establishment: EstablishmentEntity?,
    onSave: (EstablishmentEntity, (Boolean, String?) -> Unit) -> Unit,
    onMessage: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var logoUrl by remember { mutableStateOf<String?>(null) }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var schoolYear by remember { mutableStateOf("2025-2026") }
    var className by remember { mutableStateOf("") }
    var teacherName by remember { mutableStateOf("") }
    var directorName by remember { mutableStateOf("") }
    var motto by remember { mutableStateOf("") }
    var ministry by remember { mutableStateOf("MINISTERE DE L’ENSEIGNEMENT DE BASE, DE L’ALPHABETISATION ET DE LA PROMOTION DES LANGUES NATIONALES") }
    var region by remember { mutableStateOf("") }
    var regionalDirection by remember { mutableStateOf("") }
    var provincialDirection by remember { mutableStateOf("") }
    var province by remember { mutableStateOf("") }
    var ceb by remember { mutableStateOf("") }
    var signatureCity by remember { mutableStateOf("") }
    var signatureUrl by remember { mutableStateOf<String?>(null) }
    var healthEnabled by remember { mutableStateOf(false) }

    var errorMsg by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var cropTarget by remember { mutableStateOf<String?>(null) } // "logo" or "signature"
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(establishment) {
        if (establishment != null) {
            name = establishment.name
            logoUrl = establishment.logoUrl
            address = establishment.address.orEmpty()
            phone = establishment.phone.orEmpty()
            schoolYear = establishment.schoolYear
            className = establishment.className.orEmpty()
            teacherName = establishment.teacherName.orEmpty()
            directorName = establishment.directorName.orEmpty()
            motto = establishment.motto.orEmpty()
            ministry = establishment.ministry ?: ministry
            region = establishment.region.orEmpty()
            regionalDirection = establishment.regionalDirection.orEmpty()
            provincialDirection = establishment.provincialDirection.orEmpty()
            province = establishment.province.orEmpty()
            ceb = establishment.ceb.orEmpty()
            signatureCity = establishment.signatureCity.orEmpty()
            signatureUrl = establishment.signatureUrl
            healthEnabled = establishment.healthEnabled
        }
    }

    val picker = rememberImagePickerController(
        onImageLoaded = { bmp -> pendingCropBitmap = bmp },
        onMessage = onMessage,
    )

    if (pendingCropBitmap != null) {
        ImageCropperDialog(
            sourceBitmap = pendingCropBitmap!!,
            aspectRatio = 1f,
            maxWidthPx = 400,
            title = if (cropTarget == "signature") "Rogner la signature" else "Rogner le logo",
            onConfirm = { dataUrl ->
                if (cropTarget == "signature") signatureUrl = dataUrl else logoUrl = dataUrl
                pendingCropBitmap = null
            },
            onCancel = { pendingCropBitmap = null },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeaderCard(
            icon = Icons.Default.Business,
            title = "Configuration de l'établissement",
            subtitle = "Informations officielles et en-tête des bulletins",
            gradientColors = listOf(SolleRed700, SolleRed800),
        )

        // Logo card
        SolleCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Logo de l'établissement", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(72.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = SolleGray100,
                        border = BorderStroke(1.dp, Color(0xFFD1D5DB)),
                    ) {
                        DataUrlImage(
                            dataUrl = logoUrl,
                            contentDescription = "Logo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                            placeholder = {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Business, contentDescription = null, tint = SolleGray500, modifier = Modifier.size(30.dp))
                                }
                            },
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    cropTarget = "logo"
                                    picker.pickFromGallery()
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("est_logo_gallery_btn"),
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Galerie", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    cropTarget = "logo"
                                    picker.captureWithCamera()
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("est_logo_camera_btn"),
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Caméra", maxLines = 1)
                            }
                        }
                        if (!logoUrl.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { logoUrl = null },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("est_logo_remove_btn"),
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Supprimer le logo")
                            }
                        }
                    }
                }
            }
        }

        // General info
        SolleCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Informations générales", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom de l'établissement *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("est_name_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = schoolYear,
                        onValueChange = { schoolYear = it },
                        label = { Text("Année scolaire *") },
                        placeholder = { Text("2025-2026") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("est_year_input"),
                    )
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Classe") },
                        placeholder = { Text("CM2, CE1...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("est_class_input"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = teacherName,
                        onValueChange = { teacherName = it },
                        label = { Text("Nom de l'enseignant(e)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("est_teacher_input"),
                    )
                    OutlinedTextField(
                        value = directorName,
                        onValueChange = { directorName = it },
                        label = { Text("Nom du Directeur") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("est_director_input"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Adresse / Ville") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("est_address_input"),
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Téléphone") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("est_phone_input"),
                    )
                }
                OutlinedTextField(
                    value = motto,
                    onValueChange = { motto = it },
                    label = { Text("Devise de l'établissement (optionnel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("est_motto_input"),
                )
            }
        }

        // Official administrative hierarchy
        SolleCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Hiérarchie administrative & Documents officiels", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = ministry,
                    onValueChange = { ministry = it },
                    label = { Text("Ministère de tutelle") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("est_ministry_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = regionalDirection,
                        onValueChange = { regionalDirection = it },
                        label = { Text("Direction Régionale") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = provincialDirection,
                        onValueChange = { provincialDirection = it },
                        label = { Text("Direction Provinciale") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = region,
                        onValueChange = { region = it },
                        label = { Text("Région") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = province,
                        onValueChange = { province = it },
                        label = { Text("Province") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = ceb,
                        onValueChange = { ceb = it },
                        label = { Text("CEB") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = signatureCity,
                        onValueChange = { signatureCity = it },
                        label = { Text("Ville de signature") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dossier médical sur la Fiche de scolarité", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Active la saisie et l'impression de l'examen médical scolaire.", style = MaterialTheme.typography.bodySmall, color = SolleGray500)
                    }
                    Switch(
                        checked = healthEnabled,
                        onCheckedChange = { healthEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SolleGreen600),
                        modifier = Modifier.testTag("est_health_switch"),
                    )
                }

                HorizontalDivider()

                Text("Signature / Cachet du Directeur (Certificats)", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        modifier = Modifier.size(64.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = SolleGray100,
                        border = BorderStroke(1.dp, Color(0xFFD1D5DB)),
                    ) {
                        DataUrlImage(
                            dataUrl = signatureUrl,
                            contentDescription = "Signature",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                            placeholder = {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Draw, contentDescription = null, tint = SolleGray500)
                                }
                            },
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            cropTarget = "signature"
                            picker.pickFromGallery()
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("est_signature_pick_btn"),
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Importer signature")
                    }
                    if (!signatureUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { signatureUrl = null },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Effacer signature", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Live preview card
        SolleCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Aperçu de l'en-tête officiel", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("BURKINA FASO", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                Text("La patrie ou la mort, nous vaincrons !", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(0.6f).height(3.dp).clip(RoundedCornerShape(2.dp))) {
                    Box(Modifier.weight(1f).height(3.dp).background(SolleRed700))
                    Box(Modifier.weight(1f).height(3.dp).background(SolleYellow400))
                    Box(Modifier.weight(1f).height(3.dp).background(SolleGreen600))
                }
                Text(name.ifBlank { "Mon Établissement" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                Text("Année scolaire : ${schoolYear.ifBlank { "2025-2026" }}" + (className.takeIf { it.isNotBlank() }?.let { "  •  Classe : $it" } ?: ""), style = MaterialTheme.typography.bodySmall)
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            Surface(color = SolleRed50, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(errorMsg!!, color = SolleRed700, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        Button(
            onClick = {
                errorMsg = null
                saving = true
                val entity = EstablishmentEntity(
                    id = establishment?.id ?: newUid(),
                    name = name,
                    logoUrl = logoUrl,
                    address = address,
                    phone = phone,
                    schoolYear = schoolYear,
                    className = className,
                    teacherName = teacherName,
                    directorName = directorName,
                    motto = motto,
                    ministry = ministry,
                    region = region,
                    regionalDirection = regionalDirection,
                    provincialDirection = provincialDirection,
                    province = province,
                    ceb = ceb,
                    signatureCity = signatureCity,
                    signatureUrl = signatureUrl,
                    healthEnabled = healthEnabled,
                )
                onSave(entity) { ok, err ->
                    saving = false
                    if (!ok) errorMsg = err
                }
            },
            enabled = !saving,
            colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("est_save_button"),
        ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (saving) "Enregistrement..." else "Enregistrer l'établissement", fontWeight = FontWeight.Bold)
        }
    }
}
