package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.db.EstablishmentEntity
import com.example.data.db.StudentEntity
import com.example.domain.SchoolCalculations
import com.example.export.OfficialDocumentsPdf
import com.example.ui.SolleRoute
import com.example.ui.components.DataUrlImage
import com.example.ui.components.InfoBanner
import com.example.ui.components.ScreenHeaderCard
import com.example.ui.components.SolleCard
import com.example.ui.theme.SolleBlue600
import com.example.ui.theme.SolleGray100
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGray600
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleGreen700
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleRed800
import com.example.ui.theme.SolleYellow50
import com.example.ui.theme.SolleYellow400
import kotlinx.coroutines.delay

@Composable
fun OfficialDocsGateScreen(
    lockedUntilMs: Long,
    errorMsg: String?,
    onSubmitPin: (String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var remainingSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(lockedUntilMs) {
        while (true) {
            val diff = ((lockedUntilMs - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
            remainingSec = diff
            if (diff <= 0) break
            delay(500L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        SolleCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(color = SolleRed50, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(56.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = SolleRed700, modifier = Modifier.size(28.dp))
                    }
                }
                Text("Documents officiels protégés", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Saisissez le code d'accès de la direction pour déverrouiller les certificats, fiches de scolarité et cartes scolaires.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolleGray500,
                    textAlign = TextAlign.Center,
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("Code d'accès") },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (visible) "Masquer" else "Afficher",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("official_gate_pin_input"),
                )

                if (remainingSec > 0) {
                    Text(
                        "Accès temporairement bloqué : réessayez dans $remainingSec s.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SolleRed700,
                    )
                } else if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg, style = MaterialTheme.typography.bodySmall, color = SolleRed700)
                }

                Button(
                    onClick = { onSubmitPin(pin) },
                    enabled = remainingSec <= 0 && pin.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("official_gate_submit_btn"),
                ) {
                    Text("Déverrouiller", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun OfficialHubScreen(
    onOpenDocuments: () -> Unit,
    onOpenIdCards: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeaderCard(
            icon = Icons.Default.Badge,
            title = "Espace Documents Officiels",
            subtitle = "Certificats, fiches de scolarité et cartes d'identité",
            gradientColors = listOf(SolleRed700, SolleRed800),
        )

        SolleCard(
            modifier = Modifier.fillMaxWidth().testTag("hub_official_docs_card"),
            onClick = onOpenDocuments,
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(color = SolleRed50, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Description, contentDescription = null, tint = SolleRed700)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Certificats & Fiches de scolarité", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Certificat de scolarité (A4) et Fiche de scolarité recto-verso avec volet médico-scolaire.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        SolleCard(
            modifier = Modifier.fillMaxWidth().testTag("hub_id_cards_card"),
            onClick = onOpenIdCards,
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(color = SolleYellow50, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CreditCard, contentDescription = null, tint = SolleRed700)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cartes d'identité scolaire", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Format CR80 (85,6 × 54 mm), 10 cartes par feuille A4 (recto/verso) avec traits de coupe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun OfficialDocumentsScreen(
    establishment: EstablishmentEntity?,
    students: List<StudentEntity>,
    onDownloadPdf: (StudentEntity, String, String?) -> Unit,
    onSharePdf: (android.content.Context, StudentEntity, String, String?) -> Unit,
) {
    val context = LocalContext.current
    val sorted = remember(students) { SchoolCalculations.sortStudents(students) }
    var docKind by remember { mutableStateOf("certificate") } // "certificate" or "school-record"
    var ministry by remember(establishment?.ministry) {
        mutableStateOf(establishment?.ministry ?: OfficialDocumentsPdf.MINISTRY_DEFAULT)
    }
    var search by remember { mutableStateOf("") }
    var selectedId by remember(sorted) { mutableStateOf(sorted.firstOrNull()?.id.orEmpty()) }

    val filtered = remember(sorted, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) sorted
        else sorted.filter {
            it.lastName.lowercase().contains(q) || it.firstName.lowercase().contains(q) || (it.matricule?.lowercase()?.contains(q) == true)
        }
    }
    val activeStudent = sorted.find { it.id == selectedId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.Description,
                title = "Documents officiels",
                subtitle = "Certificat de scolarité & Fiche de scolarité",
                gradientColors = listOf(SolleRed700, SolleRed800),
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("certificate" to "Certificat", "school-record" to "Fiche Recto-Verso").forEach { (key, lbl) ->
                    val active = docKind == key
                    Button(
                        onClick = { docKind = key },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("official_kind_$key"),
                    ) { Text(lbl, fontWeight = FontWeight.SemiBold) }
                }
            }
        }

        item {
            OutlinedTextField(
                value = ministry,
                onValueChange = { ministry = it },
                label = { Text("Ministère affiché en en-tête") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Rechercher un élève...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (activeStudent != null) {
            item {
                val est = establishment ?: EstablishmentEntity()
                SolleCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${activeStudent.lastName} ${activeStudent.firstName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Matricule : ${activeStudent.matricule ?: "—"}  •  Né(e) le : ${activeStudent.birthDate ?: "—"} à ${activeStudent.birthPlace ?: "—"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                OfficialDocumentsPdf.buildLeftHeaderLines(est, ministry).forEach { line ->
                                    Text(
                                        text = line.text,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (line.bold) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onDownloadPdf(activeStudent, docKind, ministry) },
                                colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("official_doc_pdf_btn"),
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Télécharger PDF")
                            }
                            Button(
                                onClick = { onSharePdf(context, activeStudent, docKind, ministry) },
                                colors = ButtonDefaults.buttonColors(containerColor = SolleGreen600),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("official_doc_share_btn"),
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Partager")
                            }
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { st ->
            val selected = st.id == selectedId
            SolleCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { selectedId = st.id },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            SchoolCalculations.formatStudentName(st),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (st.sex == "F") MaterialTheme.colorScheme.primary else if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(st.matricule ?: "Pas de matricule", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) {
                        Icon(Icons.Default.Check, contentDescription = "Sélectionné", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun IdCardsScreen(
    establishment: EstablishmentEntity?,
    students: List<StudentEntity>,
    onDownloadPdf: (List<StudentEntity>, String) -> Unit,
    onPrint: (android.content.Context, List<StudentEntity>, String) -> Unit,
) {
    val context = LocalContext.current
    val sorted = remember(students) { SchoolCalculations.sortStudents(students) }
    var search by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    var side by remember { mutableStateOf("recto") }
    var showPreview by remember { mutableStateOf(false) }

    val filtered = remember(sorted, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) sorted
        else sorted.filter {
            it.lastName.lowercase().contains(q) || it.firstName.lowercase().contains(q) || (it.matricule?.lowercase()?.contains(q) == true)
        }
    }
    val selectedStudents = remember(sorted, selectedIds) { sorted.filter { it.id in selectedIds } }
    val allSelected = sorted.isNotEmpty() && selectedIds.size == sorted.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.CreditCard,
                title = "Cartes d'identité scolaire",
                subtitle = "${selectedIds.size} élève(s) sélectionné(s) sur ${sorted.size}",
                gradientColors = listOf(SolleRed700, SolleRed800),
            )
        }

        if (establishment == null) {
            item {
                InfoBanner(
                    icon = Icons.Default.CreditCard,
                    text = "Configurez d'abord votre établissement pour générer les cartes.",
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("recto" to "Recto", "verso" to "Verso").forEach { (key, lbl) ->
                    val active = side == key
                    Button(
                        onClick = { side = key },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("idcard_side_$key"),
                    ) { Text(lbl, fontWeight = FontWeight.SemiBold) }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showPreview = !showPreview },
                    enabled = selectedStudents.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("idcard_preview_btn"),
                ) { Text(if (showPreview) "Masquer" else "Aperçu") }
                Button(
                    onClick = { onPrint(context, selectedStudents, side) },
                    enabled = selectedStudents.isNotEmpty() && establishment != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SolleBlue600),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("idcard_print_btn"),
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Imprimer")
                }
                Button(
                    onClick = { onDownloadPdf(selectedStudents, side) },
                    enabled = selectedStudents.isNotEmpty() && establishment != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("idcard_pdf_btn"),
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF")
                }
            }
        }

        if (showPreview && selectedStudents.isNotEmpty()) {
            item {
                val sample = selectedStudents.first()
                SolleCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Aperçu CR80 ($side) — ${sample.lastName} ${sample.firstName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFD1D5DB)),
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                if (side == "recto") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().background(SolleRed700).padding(8.dp),
                                    ) {
                                        Text(establishment?.name ?: "Établissement", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Box(
                                        modifier = Modifier.fillMaxWidth().background(Color(0xFFFEF3C7)).padding(4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("BURKINA FASO • La patrie ou la mort, nous vaincrons !", style = MaterialTheme.typography.labelSmall, fontStyle = FontStyle.Italic, color = Color(0xFF1F2937))
                                    }
                                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Surface(modifier = Modifier.size(48.dp, 60.dp), color = SolleGray100, shape = RoundedCornerShape(6.dp)) {
                                            DataUrlImage(dataUrl = sample.photoUrl, contentDescription = null, modifier = Modifier.fillMaxSize())
                                        }
                                        Column {
                                            Text("${sample.lastName} ${sample.firstName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = SolleGray800)
                                            Text("Né(e) le : ${sample.birthDate ?: "..."}", style = MaterialTheme.typography.labelSmall, color = SolleGray600)
                                            Text("À : ${sample.birthPlace ?: "..."}", style = MaterialTheme.typography.labelSmall, color = SolleGray600)
                                            Text("Sexe : ${sample.sex ?: "..."}", style = MaterialTheme.typography.labelSmall, color = SolleGray600)
                                        }
                                    }
                                } else {
                                    Box(modifier = Modifier.fillMaxWidth().background(SolleGreen700).padding(8.dp)) {
                                        Text("INFORMATIONS", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Personne à prévenir : ${establishment?.directorName ?: "..."}", style = MaterialTheme.typography.bodySmall, color = SolleGray800)
                                        Text("Téléphone : ${establishment?.phone ?: "..."}", style = MaterialTheme.typography.bodySmall, color = SolleGray800)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth().height(6.dp)) {
                                    Box(Modifier.weight(1f).height(6.dp).background(SolleRed700))
                                    Box(Modifier.weight(1f).height(6.dp).background(SolleYellow400))
                                    Box(Modifier.weight(1f).height(6.dp).background(SolleGreen600))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Rechercher...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = {
                        selectedIds = if (allSelected) emptySet() else sorted.map { it.id }.toSet()
                    },
                    modifier = Modifier.height(48.dp).testTag("idcard_select_all_btn"),
                ) {
                    Text(if (allSelected) "Aucun" else "Tous")
                }
            }
        }

        items(filtered, key = { it.id }) { st ->
            val checked = st.id in selectedIds
            SolleCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    selectedIds = if (checked) selectedIds - st.id else selectedIds + st.id
                },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { on ->
                            selectedIds = if (on) selectedIds + st.id else selectedIds - st.id
                        },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                    )
                    Surface(modifier = Modifier.size(36.dp, 44.dp), shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        DataUrlImage(
                            dataUrl = st.photoUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            placeholder = {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            },
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${st.lastName} ${st.firstName}",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(st.matricule ?: "Pas de matricule", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
