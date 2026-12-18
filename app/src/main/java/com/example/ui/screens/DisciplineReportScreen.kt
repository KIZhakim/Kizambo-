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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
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
import com.example.domain.DisciplineStat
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
import com.example.ui.theme.SolleYellow500
import com.example.ui.theme.SolleYellow600

@Composable
fun DisciplineReportScreen(
    trimester: Int,
    disciplines: List<DisciplineEntity>,
    students: List<StudentEntity>,
    grades: List<GradeEntity>,
    onPdfOne: (DisciplineStat, Int) -> Unit,
    onPdfAll: (List<DisciplineStat>, Int) -> Unit,
    onPdfSynoptic: (Int) -> Unit,
) {
    val sortedStudents = remember(students) { SchoolCalculations.sortStudents(students) }
    val stats = remember(sortedStudents, disciplines, grades, trimester) {
        SchoolCalculations.computeDisciplineStats(sortedStudents, disciplines, grades, trimester)
    }

    var selectedId by remember(stats) { mutableStateOf(stats.firstOrNull()?.discipline?.id.orEmpty()) }
    val activeStat = stats.find { it.discipline.id == selectedId } ?: stats.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.Assessment,
                title = "Rapports par discipline — T$trimester",
                subtitle = "${stats.size} discipline(s)",
                gradientColors = listOf(SolleYellow500, SolleYellow600),
            )
        }

        if (stats.isEmpty()) {
            item {
                InfoBanner(icon = Icons.Default.Info, text = "Aucune discipline disponible.")
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onPdfAll(stats, trimester) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("disc_report_all_pdf"),
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = SolleRed700, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Toutes (PDF)", maxLines = 1)
                    }
                    Button(
                        onClick = { onPdfSynoptic(trimester) },
                        colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("disc_report_synoptic_pdf"),
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Synoptique PDF", maxLines = 1)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    stats.forEach { st ->
                        FilterChip(
                            selected = st.discipline.id == activeStat?.discipline?.id,
                            onClick = { selectedId = st.discipline.id },
                            label = { Text(st.discipline.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolleRed700,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
            }

            activeStat?.let { stat ->
                val girlsPass = stat.students.count { it.student.sex == "F" && it.note >= 5.0 }
                val boysPass = stat.students.count { it.student.sex == "M" && it.note >= 5.0 }
                val girlsFail = stat.students.count { it.student.sex == "F" && it.note < 5.0 }
                val boysFail = stat.students.count { it.student.sex == "M" && it.note < 5.0 }

                item {
                    SolleCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stat.discipline.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Button(
                                    onClick = { onPdfOne(stat, trimester) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SolleGreen600),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(48.dp).testTag("disc_report_one_pdf"),
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PDF")
                                }
                            }
                            HorizontalDivider()
                            StatPairRow("Moyenne classe", SchoolCalculations.formatNote(stat.classAverage))
                            StatPairRow("Meilleure / Plus faible", "${SchoolCalculations.formatNote(stat.bestNote)} / ${SchoolCalculations.formatNote(stat.worstNote)}")
                            StatPairRow("Ont la moyenne (≥5)", "${stat.passingCount} (${boysPass} G, ${girlsPass} F)", SolleGreen700)
                            StatPairRow("N'ont pas la moyenne (<5)", "${stat.failingCount} (${boysFail} G, ${girlsFail} F)", SolleRed700)
                            StatPairRow("Taux de réussite", stat.passRate?.let { "${SchoolCalculations.formatNote(it)}%" } ?: "-")
                        }
                    }
                }

                items(stat.students, key = { it.student.id }) { entry ->
                    SolleCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${SchoolCalculations.formatRank(entry.rank)} — ${SchoolCalculations.formatStudentName(entry.student)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (entry.student.sex == "F") SolleRed700 else SolleGray800,
                                )
                                Text(
                                    text = "Points : ${SchoolCalculations.formatNote(entry.points)} (coef. ${stat.discipline.coefficient})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SolleGray500,
                                )
                            }
                            Surface(
                                color = if (entry.note >= 5.0) SolleGreen50 else SolleRed50,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = SchoolCalculations.formatNote(entry.note),
                                    color = if (entry.note >= 5.0) SolleGreen700 else SolleRed700,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPairRow(label: String, value: String, valueColor: Color = SolleGray800) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SolleGray500)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
