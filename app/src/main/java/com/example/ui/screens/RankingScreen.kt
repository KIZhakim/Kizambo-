package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.ui.components.TrimesterSelectorRow
import com.example.ui.theme.SolleGray100
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SolleGreen50
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleGreen700
import com.example.ui.theme.SolleOrange100
import com.example.ui.theme.SolleOrange600
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleYellow400

@Composable
fun RankingScreen(
    trimester: Int, // 1..3 for trimester, 0 for annual
    onSelectTrimester: (Int) -> Unit,
    students: List<StudentEntity>,
    disciplines: List<DisciplineEntity>,
    grades: List<GradeEntity>,
    onExportPdf: () -> Unit,
    onExportExcel: () -> Unit,
) {
    val isAnnual = trimester == 0
    val sortedStudents = remember(students) { SchoolCalculations.sortStudents(students) }

    val trimesterRanked = remember(sortedStudents, disciplines, grades, trimester) {
        if (isAnnual) emptyList()
        else SchoolCalculations.computeTrimesterResults(sortedStudents, disciplines, grades, trimester)
            .filter { it.average != null }
            .sortedByDescending { it.average ?: 0.0 }
    }
    val annualRanked = remember(sortedStudents, disciplines, grades, isAnnual) {
        if (!isAnnual) emptyList()
        else SchoolCalculations.computeAnnualResults(sortedStudents, disciplines, grades)
            .filter { it.annualAverage != null }
            .sortedByDescending { it.annualAverage ?: 0.0 }
    }

    val count = if (isAnnual) annualRanked.size else trimesterRanked.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.EmojiEvents,
                title = if (isAnnual) "Classement annuel" else "Classement — Trimestre $trimester",
                subtitle = "$count élève(s) classé(s)",
                gradientColors = listOf(SolleOrange600, SolleRed700),
            )
        }

        item {
            TrimesterSelectorRow(
                selectedTrimester = trimester,
                onSelect = onSelectTrimester,
                includeAnnual = true,
            )
        }

        if (count == 0) {
            item {
                InfoBanner(
                    icon = Icons.Default.Info,
                    text = "Aucune moyenne calculée pour cette période. Saisissez d'abord les notes.",
                )
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onExportPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ranking_pdf_btn"),
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Exporter PDF")
                    }
                    Button(
                        onClick = onExportExcel,
                        colors = ButtonDefaults.buttonColors(containerColor = SolleGreen600),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ranking_excel_btn"),
                    ) {
                        Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Exporter Excel")
                    }
                }
            }

            if (isAnnual) {
                items(annualRanked, key = { it.student.id }) { res ->
                    RankingRowCard(
                        rank = res.rank,
                        name = SchoolCalculations.formatStudentName(res.student),
                        isFemale = res.student.sex == "F",
                        subtitle = "T1: ${SchoolCalculations.formatNote(res.trimesterAverages[0])}  •  T2: ${SchoolCalculations.formatNote(res.trimesterAverages[1])}  •  T3: ${SchoolCalculations.formatNote(res.trimesterAverages[2])}",
                        average = res.annualAverage,
                    )
                }
            } else {
                items(trimesterRanked, key = { it.student.id }) { res ->
                    RankingRowCard(
                        rank = res.rank,
                        name = SchoolCalculations.formatStudentName(res.student),
                        isFemale = res.student.sex == "F",
                        subtitle = "Points : ${SchoolCalculations.formatNote(res.totalPoints)} / Coef. ${res.totalCoefficients}",
                        average = res.average,
                    )
                }
            }
        }
    }
}

@Composable
private fun RankingRowCard(
    rank: Int?,
    name: String,
    isFemale: Boolean,
    subtitle: String,
    average: Double?,
) {
    val badgeBg = when (rank) {
        1 -> SolleYellow400
        2 -> Color(0xFFE5E7EB)
        3 -> SolleOrange100
        else -> SolleGray100
    }
    val badgeFg = when (rank) {
        1 -> Color(0xFF713F12)
        3 -> SolleOrange600
        else -> SolleGray800
    }
    val passing = (average ?: 0.0) >= 5.0

    SolleCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(color = badgeBg, shape = CircleShape, modifier = Modifier.size(38.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = SchoolCalculations.formatRank(rank),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = badgeFg,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isFemale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    color = if (passing) SolleGreen50 else SolleRed50,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = SchoolCalculations.formatNote(average),
                        color = if (passing) SolleGreen700 else SolleRed700,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = if (passing) "Admis" else "Insuffisant",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (passing) SolleGreen700 else SolleRed700,
                )
            }
        }
    }
}
