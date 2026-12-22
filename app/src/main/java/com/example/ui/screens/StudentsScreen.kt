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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.MedicalRecord
import com.example.data.db.StudentEntity
import com.example.data.db.newUid
import com.example.domain.SchoolCalculations
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DataUrlImage
import com.example.ui.components.ImageCropperDialog
import com.example.ui.components.ScreenHeaderCard
import com.example.ui.components.SolleCard
import com.example.ui.components.rememberImagePickerController
import com.example.ui.theme.SolleBlue50
import com.example.ui.theme.SolleBlue600
import com.example.ui.theme.SolleGray100
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGray600
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SollePink50
import com.example.ui.theme.SollePink600
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed700

@Composable
fun StudentsScreen(
    students: List<StudentEntity>,
    healthEnabled: Boolean,
    onAddStudent: (StudentEntity, (String?) -> Unit) -> Unit,
    onUpdateStudent: (StudentEntity, (String?) -> Unit) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onPrintList: (android.content.Context) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var editorStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var isCreating by remember { mutableStateOf(false) }
    var deletingStudent by remember { mutableStateOf<StudentEntity?>(null) }

    val sorted = remember(students) { SchoolCalculations.sortStudents(students) }
    val filtered = remember(sorted, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) sorted
        else sorted.filter {
            it.lastName.lowercase().contains(q) ||
                it.firstName.lowercase().contains(q) ||
                (it.matricule?.lowercase()?.contains(q) == true)
        }
    }

    val boysCount = sorted.count { it.sex == "M" }
    val girlsCount = sorted.count { it.sex == "F" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.Groups,
                title = "Gestion des élèves",
                subtitle = "Total : ${sorted.size}  •  Garçons : $boysCount  •  Filles : $girlsCount",
                gradientColors = listOf(SolleBlue600, Color(0xFF1E40AF)),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        isCreating = true
                        editorStudent = StudentEntity(id = newUid(), firstName = "", lastName = "")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("students_add_button"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nouvel élève", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onPrintList(context) },
                    enabled = sorted.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("students_print_button"),
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Imprimer")
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Rechercher par nom, prénom ou matricule...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("students_search_input"),
            )
        }

        if (filtered.isEmpty()) {
            item {
                SolleCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = SolleGray500, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(if (sorted.isEmpty()) "Aucun élève inscrit." else "Aucun résultat trouvé.", color = SolleGray500)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { st ->
                val isFemale = st.sex == "F"
                SolleCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp, 60.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            DataUrlImage(
                                dataUrl = st.photoUrl,
                                contentDescription = "Photo ${st.lastName}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                placeholder = {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                },
                            )
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${st.lastName} ${st.firstName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFemale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                if (!st.sex.isNullOrBlank()) {
                                    Surface(
                                        color = if (isFemale) SollePink50 else SolleBlue50,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = st.sex,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFemale) SollePink600 else SolleBlue600,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = listOfNotNull(
                                    st.matricule?.let { "Mle: $it" },
                                    st.birthDate?.let { "Né(e): $it" },
                                ).joinToString("  •  ").ifBlank { "Matricule non renseigné" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    isCreating = false
                                    editorStudent = st
                                },
                                modifier = Modifier.testTag("student_edit_${st.id}"),
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Modifier ${st.lastName}", tint = SolleBlue600)
                            }
                            IconButton(
                                onClick = { deletingStudent = st },
                                modifier = Modifier.testTag("student_delete_${st.id}"),
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Supprimer ${st.lastName}", tint = SolleRed700)
                            }
                        }
                    }
                }
            }
        }
    }

    editorStudent?.let { st ->
        StudentEditorDialog(
            initial = st,
            isNew = isCreating,
            healthEnabled = healthEnabled,
            onDismiss = { editorStudent = null },
            onSave = { updated, onErr ->
                if (isCreating) {
                    onAddStudent(updated) { err ->
                        if (err != null) onErr(err) else editorStudent = null
                    }
                } else {
                    onUpdateStudent(updated) { err ->
                        if (err != null) onErr(err) else editorStudent = null
                    }
                }
            },
            onMessage = onMessage,
        )
    }

    deletingStudent?.let { st ->
        ConfirmActionDialog(
            title = "Supprimer l'élève",
            message = "Supprimer ${st.lastName} ${st.firstName} effacera également ses notes et présences. Continuer ?",
            confirmLabel = "Supprimer",
            onConfirm = {
                onDeleteStudent(st.id)
                deletingStudent = null
            },
            onDismiss = { deletingStudent = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentEditorDialog(
    initial: StudentEntity,
    isNew: Boolean,
    healthEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (StudentEntity, (String) -> Unit) -> Unit,
    onMessage: (String) -> Unit,
) {
    var lastName by remember { mutableStateOf(initial.lastName) }
    var firstName by remember { mutableStateOf(initial.firstName) }
    var matricule by remember { mutableStateOf(initial.matricule.orEmpty()) }
    var sex by remember { mutableStateOf(initial.sex.orEmpty()) }
    var birthDate by remember { mutableStateOf(initial.birthDate.orEmpty()) }
    var birthPlace by remember { mutableStateOf(initial.birthPlace.orEmpty()) }
    var observation by remember { mutableStateOf(initial.observation.orEmpty()) }
    var photoUrl by remember { mutableStateOf(initial.photoUrl) }
    var repeating by remember { mutableStateOf(initial.repeating) }

    var fatherName by remember { mutableStateOf(initial.fatherName.orEmpty()) }
    var fatherProfession by remember { mutableStateOf(initial.fatherProfession.orEmpty()) }
    var motherName by remember { mutableStateOf(initial.motherName.orEmpty()) }
    var motherProfession by remember { mutableStateOf(initial.motherProfession.orEmpty()) }
    var homeAddress by remember { mutableStateOf(initial.homeAddress.orEmpty()) }
    var religion by remember { mutableStateOf(initial.religion.orEmpty()) }
    var guardianName by remember { mutableStateOf(initial.guardianName.orEmpty()) }
    var guardianAddress by remember { mutableStateOf(initial.guardianAddress.orEmpty()) }
    var entryDate by remember { mutableStateOf(initial.entryDate.orEmpty()) }
    var fromSchool by remember { mutableStateOf(initial.fromSchool.orEmpty()) }
    var exitDate by remember { mutableStateOf(initial.exitDate.orEmpty()) }
    var toSchool by remember { mutableStateOf(initial.toSchool.orEmpty()) }
    var departureReason by remember { mutableStateOf(initial.departureReason.orEmpty()) }
    var diplomas by remember { mutableStateOf(initial.diplomas.orEmpty()) }
    var directorObservations by remember { mutableStateOf(initial.directorObservations.orEmpty()) }

    val initMed = initial.medical ?: MedicalRecord()
    var medPhysicalExam by remember { mutableStateOf(initMed.physicalExam) }
    var medPhysicalObs by remember { mutableStateOf(initMed.physicalObservations) }
    var medFamilyHistory by remember { mutableStateOf(initMed.familyHistory) }
    var medPersonalMedical by remember { mutableStateOf(initMed.personalMedical) }
    var medVaccinations by remember { mutableStateOf(initMed.vaccinations) }
    var medSurgicalHistory by remember { mutableStateOf(initMed.surgicalHistory) }
    var medClinicalConstants by remember { mutableStateOf(initMed.clinicalConstants) }

    var errorMsg by remember { mutableStateOf<String?>(null) }
    var cropBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberImagePickerController(
        onImageLoaded = { bmp -> cropBitmap = bmp },
        onMessage = onMessage,
    )

    if (cropBitmap != null) {
        ImageCropperDialog(
            sourceBitmap = cropBitmap!!,
            aspectRatio = 0.75f,
            maxWidthPx = 600,
            title = "Rogner la photo de l'élève (3:4)",
            onConfirm = { dataUrl ->
                photoUrl = dataUrl
                cropBitmap = null
            },
            onCancel = { cropBitmap = null },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (isNew) "Nouvel élève" else "Modifier l'élève", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SolleRed700, titleContentColor = Color.White, navigationIconContentColor = Color.White),
                )
            },
        ) { innerPad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPad)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Photo section
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        modifier = Modifier.size(72.dp, 96.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = SolleGray100,
                        border = BorderStroke(1.dp, Color(0xFFD1D5DB)),
                    ) {
                        DataUrlImage(
                            dataUrl = photoUrl,
                            contentDescription = "Photo élève",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            placeholder = {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = SolleGray500, modifier = Modifier.size(32.dp))
                                }
                            },
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { picker.pickFromGallery() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("student_photo_gallery")) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Galerie")
                        }
                        OutlinedButton(onClick = { picker.captureWithCamera() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("student_photo_camera")) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Prendre photo")
                        }
                        if (!photoUrl.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { photoUrl = null },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) { Text("Retirer la photo") }
                        }
                    }
                }

                Text("Identité", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = { Text("Nom *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("student_lastname_input"),
                    )
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text("Prénom(s) *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("student_firstname_input"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = matricule,
                        onValueChange = { matricule = it },
                        label = { Text("Matricule") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        listOf("M" to "Garçon", "F" to "Fille").forEach { (code, lbl) ->
                            val active = sex == code
                            Button(
                                onClick = { sex = if (active) "" else code },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) (if (code == "F") SolleRed700 else SolleBlue600) else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text(lbl, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = birthDate,
                        onValueChange = { birthDate = it },
                        label = { Text("Date naiss. (AAAA-MM-JJ)") },
                        placeholder = { Text("2015-04-12") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = birthPlace,
                        onValueChange = { birthPlace = it },
                        label = { Text("Lieu de naissance") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = observation,
                    onValueChange = { observation = it },
                    label = { Text("Observation générale") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = repeating, onCheckedChange = { repeating = it })
                    Text("Redoublant(e) (2e fois dans la classe)", style = MaterialTheme.typography.bodySmall)
                }

                HorizontalDivider()
                Text("Parents, domicile & scolarité", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("Nom du père") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fatherProfession, onValueChange = { fatherProfession = it }, label = { Text("Profession père") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = motherName, onValueChange = { motherName = it }, label = { Text("Nom de la mère") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = motherProfession, onValueChange = { motherProfession = it }, label = { Text("Profession mère") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = homeAddress, onValueChange = { homeAddress = it }, label = { Text("Domicile") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = religion, onValueChange = { religion = it }, label = { Text("Religion") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = guardianName, onValueChange = { guardianName = it }, label = { Text("Nom du logeur/tuteur") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = guardianAddress, onValueChange = { guardianAddress = it }, label = { Text("Adresse logeur") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = entryDate, onValueChange = { entryDate = it }, label = { Text("Entré le (AAAA-MM-JJ)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fromSchool, onValueChange = { fromSchool = it }, label = { Text("Venant de") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = exitDate, onValueChange = { exitDate = it }, label = { Text("Sortie le (AAAA-MM-JJ)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = toSchool, onValueChange = { toSchool = it }, label = { Text("Allant à") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = departureReason, onValueChange = { departureReason = it }, label = { Text("Motif du départ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = diplomas, onValueChange = { diplomas = it }, label = { Text("Diplômes obtenus") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = directorObservations, onValueChange = { directorObservations = it }, label = { Text("Observations du Directeur") }, maxLines = 2, modifier = Modifier.fillMaxWidth())

                if (healthEnabled) {
                    HorizontalDivider()
                    Text("Dossier médical scolaire", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = medPhysicalExam, onValueChange = { medPhysicalExam = it }, label = { Text("Examen physique") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = medPhysicalObs, onValueChange = { medPhysicalObs = it }, label = { Text("Observations aptitude") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = medFamilyHistory, onValueChange = { medFamilyHistory = it }, label = { Text("Antécédents familiaux") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = medPersonalMedical, onValueChange = { medPersonalMedical = it }, label = { Text("Antécédents médicaux") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = medVaccinations, onValueChange = { medVaccinations = it }, label = { Text("Vaccinations") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = medSurgicalHistory, onValueChange = { medSurgicalHistory = it }, label = { Text("Antécédents chirurgicaux") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = medClinicalConstants, onValueChange = { medClinicalConstants = it }, label = { Text("Constantes cliniques") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                if (!errorMsg.isNullOrBlank()) {
                    Surface(color = SolleRed50, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(errorMsg!!, color = SolleRed700, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }

                Button(
                    onClick = {
                        val med = MedicalRecord(
                            physicalExam = medPhysicalExam,
                            physicalObservations = medPhysicalObs,
                            familyHistory = medFamilyHistory,
                            personalMedical = medPersonalMedical,
                            vaccinations = medVaccinations,
                            surgicalHistory = medSurgicalHistory,
                            clinicalConstants = medClinicalConstants,
                        ).takeIf { it.hasAnyContent() }

                        val entity = initial.copy(
                            firstName = firstName,
                            lastName = lastName,
                            matricule = matricule.ifBlank { null },
                            sex = sex.ifBlank { null },
                            birthDate = birthDate.ifBlank { null },
                            birthPlace = birthPlace.ifBlank { null },
                            observation = observation.ifBlank { null },
                            photoUrl = photoUrl,
                            repeating = repeating,
                            fatherName = fatherName.ifBlank { null },
                            fatherProfession = fatherProfession.ifBlank { null },
                            motherName = motherName.ifBlank { null },
                            motherProfession = motherProfession.ifBlank { null },
                            homeAddress = homeAddress.ifBlank { null },
                            religion = religion.ifBlank { null },
                            guardianName = guardianName.ifBlank { null },
                            guardianAddress = guardianAddress.ifBlank { null },
                            entryDate = entryDate.ifBlank { null },
                            fromSchool = fromSchool.ifBlank { null },
                            exitDate = exitDate.ifBlank { null },
                            toSchool = toSchool.ifBlank { null },
                            departureReason = departureReason.ifBlank { null },
                            diplomas = diplomas.ifBlank { null },
                            directorObservations = directorObservations.ifBlank { null },
                            medical = med,
                        )
                        onSave(entity) { err -> errorMsg = err }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("student_save_button"),
                ) {
                    Text(if (isNew) "Ajouter l'élève" else "Enregistrer les modifications", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
