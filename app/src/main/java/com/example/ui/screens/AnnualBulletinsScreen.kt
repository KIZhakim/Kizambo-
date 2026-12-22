package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.DisciplineEntity
import com.example.data.db.GradeEntity
import com.example.data.db.StudentEntity
import com.example.domain.SchoolCalculations
import com.example.ui.components.InfoBanner
import com.example.ui.components.ScreenHeaderCard
import com.example.ui.components.SolleCard
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleGreen700
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleRed800

@Composable
fun AnnualBulletinsScreen(
    students: List<StudentEntity>,
    disciplines: List<DisciplineEntity>,
    grades: List<GradeEntity>,
    onDownloadAll: () -> Unit,
    onDownloadOne: (StudentEntity) -> Unit,
) {
    val sortedStudents = remember(students) { SchoolCalculations.sortStudents(students) }
    val sortedDisc = remember(disciplines) { disciplines.sortedBy { it.displayOrder } }
    val annualResults = remember(sortedStudents, sortedDisc, grades) {
        SchoolCalculations.computeAnnualResults(sortedStudents, sortedDisc, grades)
    }

    var selectedId by remember(annualResults) { mutableStateOf(annualResults.firstOrNull()?.student?.id.orEmpty()) }
    val active = annualResults.find { it.student.id == selectedId } ?: annualResults.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.School,
                title = "Bilan annuel des bulletins",
                subtitle = "${sortedStudents.size} élève(s)  •  Moyennes des 3 trimestres",
                gradientColors = listOf(SolleRed700, SolleRed800),
            )
        }

        if (annualResults.isEmpty()) {
            item {
                InfoBanner(icon = Icons.Default.Info, text = "Aucun élève ou aucune discipline enregistrée.")
            }
        } else {
            item {
                Button(
                    onClick = onDownloadAll,
                    colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("annual_bulletins_all_btn"),
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Télécharger tous les bulletins annuels (PDF)", fontWeight = FontWeight.Bold)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    annualResults.forEach { res ->
                        FilterChip(
                            selected = res.student.id == active?.student?.id,
                            onClick = { selectedId = res.student.id },
                            label = { Text("${res.student.lastName} ${res.student.firstName}") },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }
            }

            active?.let { res ->
                val passing = (res.annualAverage ?: 0.0) >= 5.0
                val obs = when {
                    res.annualAverage == null -> "Non évalué"
                    passing -> "Admis"
                    else -> "Insuffisant"
                }
                item {
                    SolleCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        SchoolCalculations.formatStudentName(res.student),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (res.student.sex == "F") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        "Rang annuel : ${SchoolCalculations.formatRank(res.rank)}  •  Moy. annuelle : ${SchoolCalculations.formatNote(res.annualAverage)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    color = if (passing) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        obs,
                                        color = if (passing) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    Text("T1 : ${SchoolCalculations.formatNote(res.trimesterAverages[0])}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text("T2 : ${SchoolCalculations.formatNote(res.trimesterAverages[1])}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text("T3 : ${SchoolCalculations.formatNote(res.trimesterAverages[2])}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider()

                            sortedDisc.forEach { disc ->
                                val t1 = grades.find { it.studentId == res.student.id && it.disciplineId == disc.id && it.trimester == 1 }?.note
                                val t2 = grades.find { it.studentId == res.student.id && it.disciplineId == disc.id && it.trimester == 2 }?.note
                                val t3 = grades.find { it.studentId == res.student.id && it.disciplineId == disc.id && it.trimester == 3 }?.note
                                val list = listOfNotNull(t1, t2, t3)
                                val avg = if (list.isNotEmpty()) SchoolCalculations.round2(list.sum() / list.size) else null

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(disc.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Text(
                                        "${SchoolCalculations.formatNote(t1)} / ${SchoolCalculations.formatNote(t2)} / ${SchoolCalculations.formatNote(t3)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        SchoolCalculations.formatNote(avg),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            avg == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                            avg >= 5.0 -> SolleGreen600
                                            else -> MaterialTheme.colorScheme.error
                                        },
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { onDownloadOne(res.student) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("annual_bulletin_one_btn"),
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = SolleRed700, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Télécharger le bulletin annuel (PDF)")
                            }
                        }
                    }
                }
            }
        }
    }
}
