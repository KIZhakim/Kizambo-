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
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.AttendanceEntity
import com.example.data.db.DisciplineEntity
import com.example.data.db.GradeEntity
import com.example.data.db.StudentEntity
import com.example.domain.SchoolCalculations
import com.example.domain.StudentTrimesterResult
import com.example.ui.components.InfoBanner
import com.example.ui.components.ScreenHeaderCard
import com.example.ui.components.SolleCard
import com.example.ui.components.TrimesterSelectorRow
import com.example.ui.theme.SolleGreen50
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleGreen700
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleRed800

@Composable
fun BulletinsScreen(
    trimester: Int,
    onSelectTrimester: (Int) -> Unit,
    students: List<StudentEntity>,
    disciplines: List<DisciplineEntity>,
    grades: List<GradeEntity>,
    attendances: List<AttendanceEntity>,
    onDownloadAll: (Int, Boolean) -> Unit,
    onDownloadOne: (StudentTrimesterResult, Int) -> Unit,
    onShareWhatsApp: (android.content.Context, StudentTrimesterResult, Int) -> Unit,
) {
    val context = LocalContext.current
    val sortedStudents = remember(students) { SchoolCalculations.sortStudents(students) }
    val results = remember(sortedStudents, disciplines, grades, trimester) {
        SchoolCalculations.computeTrimesterResults(sortedStudents, disciplines, grades, trimester)
    }

    var twoPerPage by remember { mutableStateOf(true) }
    var selectedStudentId by remember(results) {
        mutableStateOf(results.firstOrNull()?.student?.id.orEmpty())
    }
    val activeResult = results.find { it.student.id == selectedStudentId } ?: results.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.ReceiptLong,
                title = "Bulletins — Trimestre $trimester",
                subtitle = "${results.size} élève(s)  •  ${disciplines.size} discipline(s)",
                gradientColors = listOf(SolleRed700, SolleRed800),
            )
        }

        item {
            TrimesterSelectorRow(
                selectedTrimester = trimester,
                onSelect = onSelectTrimester,
                includeAnnual = false,
            )
        }

        if (results.isEmpty()) {
            item {
                InfoBanner(
                    icon = Icons.Default.Info,
                    text = "Aucun élève ou aucune discipline enregistrée pour générer les bulletins.",
                )
            }
        } else {
            item {
                SolleCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("2 bulletins par page (A4 paysage)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Recommandé pour économiser le papier à l'impression.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = twoPerPage,
                                onCheckedChange = { twoPerPage = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("bulletins_two_per_page_switch"),
                            )
                        }
                        Button(
                            onClick = { onDownloadAll(trimester, twoPerPage) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bulletins_download_all_btn"),
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Télécharger tous les bulletins (PDF)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    results.forEach { res ->
                        FilterChip(
                            selected = res.student.id == activeResult?.student?.id,
                            onClick = { selectedStudentId = res.student.id },
                            label = { Text("${res.student.lastName} ${res.student.firstName}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            activeResult?.let { res ->
                val att = SchoolCalculations.computeAttendanceTotals(attendances, res.student.id, trimester)
                val obs = when {
                    res.average == null -> "Non évalué"
                    res.average >= 5.0 -> "Admis"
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
                                        "Rang : ${SchoolCalculations.formatRank(res.rank)}  •  Moyenne : ${SchoolCalculations.formatNote(res.average)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    color = if ((res.average ?: 0.0) >= 5.0) SolleGreen50 else SolleRed50,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        obs,
                                        color = if ((res.average ?: 0.0) >= 5.0) SolleGreen700 else SolleRed700,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            HorizontalDivider()

                            res.grades.forEach { g ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${g.discipline.name} (c.${g.discipline.coefficient})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Text(
                                        text = g.note?.let { SchoolCalculations.formatNote(it) } ?: "-",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            g.note == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                            g.note >= 5.0 -> SolleGreen700
                                            else -> SolleRed700
                                        },
                                        modifier = Modifier.width(50.dp),
                                    )
                                    Text(
                                        text = g.points?.let { "${SchoolCalculations.formatNote(it)} pts" } ?: "-",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            HorizontalDivider()

                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "Total points : ${SchoolCalculations.formatNote(res.totalPoints)} / Coef. ${res.totalCoefficients}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        SchoolCalculations.formatAttendanceTotalsLine(att),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { onDownloadOne(res, trimester) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("bulletin_pdf_one_btn"),
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("PDF (A4)")
                                }
                                Button(
                                    onClick = { onShareWhatsApp(context, res, trimester) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SolleGreen600),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("bulletin_share_btn"),
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("WhatsApp (A5)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
