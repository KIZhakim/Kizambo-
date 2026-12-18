package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.DisciplineEntity
import com.example.data.db.GradeEntity
import com.example.data.db.StudentEntity
import com.example.data.db.newUid
import com.example.domain.SchoolCalculations
import com.example.ui.components.InfoBanner
import com.example.ui.components.ScreenHeaderCard
import com.example.ui.components.SolleCard
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SolleGreen50
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleGreen700
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed700

@Composable
fun GradeEntryScreen(
    trimester: Int,
    disciplines: List<DisciplineEntity>,
    students: List<StudentEntity>,
    grades: List<GradeEntity>,
    onSaveGrades: (Int, List<GradeEntity>, (String?) -> Unit) -> Unit,
    onExportPdf: (Int) -> Unit,
) {
    val sortedDisc = remember(disciplines) { disciplines.sortedBy { it.displayOrder } }
    val sortedStudents = remember(students) { SchoolCalculations.sortStudents(students) }

    var selectedDiscId by remember(sortedDisc) {
        mutableStateOf(sortedDisc.firstOrNull()?.id.orEmpty())
    }

    val draftNotes = remember { mutableStateMapOf<Pair<String, String>, String>() }
    var saving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(trimester, grades, sortedDisc, sortedStudents) {
        draftNotes.clear()
        grades.filter { it.trimester == trimester }.forEach { g ->
            draftNotes[g.studentId to g.disciplineId] = SchoolCalculations.formatNote(g.note)
        }
        if (selectedDiscId.isEmpty() || sortedDisc.none { it.id == selectedDiscId }) {
            selectedDiscId = sortedDisc.firstOrNull()?.id.orEmpty()
        }
    }

    val previewGrades = remember(draftNotes.toMap(), trimester) {
        draftNotes.entries.mapNotNull { (key, raw) ->
            val clean = raw.trim().replace(',', '.').toDoubleOrNull()
            if (clean != null && clean in 0.0..20.0) {
                GradeEntity(studentId = key.first, disciplineId = key.second, trimester = trimester, note = clean)
            } else {
                null
            }
        }
    }
    val liveResults = remember(sortedStudents, sortedDisc, previewGrades, trimester) {
        SchoolCalculations.computeTrimesterResults(sortedStudents, sortedDisc, previewGrades, trimester)
            .associateBy { it.student.id }
    }

    val activeDisc = sortedDisc.find { it.id == selectedDiscId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.EditNote,
                title = "Saisie des notes — Trimestre $trimester",
                subtitle = "${sortedStudents.size} élève(s)  •  ${sortedDisc.size} discipline(s)",
                gradientColors = listOf(SolleGreen600, SolleGreen700),
            )
        }

        if (sortedDisc.isEmpty() || sortedStudents.isEmpty()) {
            item {
                InfoBanner(
                    icon = Icons.Default.Info,
                    text = "Ajoutez d'abord des élèves et des disciplines pour saisir les notes.",
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            errorMsg = null
                            val invalid = draftNotes.entries.firstOrNull { (_, raw) ->
                                val t = raw.trim()
                                if (t.isEmpty()) false
                                else {
                                    val n = t.replace(',', '.').toDoubleOrNull()
                                    n == null || n !in 0.0..20.0
                                }
                            }
                            if (invalid != null) {
                                errorMsg = "Chaque note saisie doit être comprise entre 0 et 20."
                                return@Button
                            }
                            saving = true
                            val toSave = draftNotes.entries.mapNotNull { (k, raw) ->
                                val num = raw.trim().replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
                                GradeEntity(
                                    id = newUid(),
                                    studentId = k.first,
                                    disciplineId = k.second,
                                    trimester = trimester,
                                    note = num,
                                )
                            }
                            onSaveGrades(trimester, toSave) { err ->
                                saving = false
                                errorMsg = err
                            }
                        },
                        enabled = !saving,
                        colors = ButtonDefaults.buttonColors(containerColor = SolleGreen600),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("grades_save_button"),
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (saving) "Enregistrement..." else "Enregistrer", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onExportPdf(trimester) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("grades_pdf_button"),
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = SolleRed700, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF Grille")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sortedDisc.forEach { disc ->
                        val selected = disc.id == selectedDiscId
                        FilterChip(
                            selected = selected,
                            onClick = { selectedDiscId = disc.id },
                            label = { Text("${disc.name} (${disc.coefficient})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolleRed700,
                                selectedLabelColor = Color.White,
                            ),
                            modifier = Modifier.testTag("grades_disc_chip_${disc.id}"),
                        )
                    }
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                item {
                    Surface(color = SolleRed50, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(errorMsg!!, color = SolleRed700, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            if (activeDisc != null) {
                items(sortedStudents, key = { it.id }) { st ->
                    val rawVal = draftNotes[st.id to activeDisc.id].orEmpty()
                    val parsed = rawVal.trim().replace(',', '.').toDoubleOrNull()
                    val res = liveResults[st.id]
                    val isBad = rawVal.isNotBlank() && (parsed == null || parsed !in 0.0..20.0)

                    SolleCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = SchoolCalculations.formatStudentName(st),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (st.sex == "F") SolleRed700 else SolleGray800,
                                )
                                Text(
                                    text = "Moy. trim. : ${SchoolCalculations.formatNote(res?.average)}  •  Rang : ${SchoolCalculations.formatRank(res?.rank)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SolleGray500,
                                )
                            }

                            OutlinedTextField(
                                value = rawVal,
                                onValueChange = { input ->
                                    val filtered = input.filter { it.isDigit() || it == '.' || it == ',' }
                                    if (filtered.isEmpty()) {
                                        draftNotes.remove(st.id to activeDisc.id)
                                    } else {
                                        draftNotes[st.id to activeDisc.id] = filtered
                                    }
                                },
                                label = { Text("/20") },
                                isError = isBad,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .width(96.dp)
                                    .testTag("grade_input_${st.id}"),
                            )

                            if (parsed != null && parsed in 0.0..20.0) {
                                Surface(
                                    color = if (parsed >= 5.0) SolleGreen50 else SolleRed50,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = if (parsed >= 5.0) "≥5" else "<5",
                                        color = if (parsed >= 5.0) SolleGreen700 else SolleRed700,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
