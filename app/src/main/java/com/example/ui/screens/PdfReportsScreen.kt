package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.DisciplineEntity
import com.example.data.db.GradeEntity
import com.example.data.db.StudentEntity
import com.example.domain.DisciplineStat
import com.example.domain.SchoolCalculations
import com.example.ui.components.ScreenHeaderCard
import com.example.ui.components.SolleCard
import com.example.ui.components.TrimesterSelectorRow
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SollePurple600
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleYellow600

@Composable
fun PdfReportsScreen(
    students: List<StudentEntity>,
    disciplines: List<DisciplineEntity>,
    grades: List<GradeEntity>,
    onAllBulletins: (Int, Boolean) -> Unit,
    onGradeEntryGrid: (Int) -> Unit,
    onAllDisciplineReports: (List<DisciplineStat>, Int) -> Unit,
    onSynoptic: (Int) -> Unit,
    onRankingPdf: (Int) -> Unit,
    onClassStats: (Int) -> Unit,
    onAllAnnualBulletins: () -> Unit,
    onAnnualRankingPdf: () -> Unit,
    onAnnualRankingExcel: () -> Unit,
) {
    var trimester by remember { mutableIntStateOf(1) }
    var twoPerPage by remember { mutableStateOf(true) }
    val stats = remember(students, disciplines, grades, trimester) {
        SchoolCalculations.computeDisciplineStats(SchoolCalculations.sortStudents(students), disciplines, grades, trimester)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.PictureAsPdf,
                title = "Centre des rapports PDF & Excel",
                subtitle = "Génération et exportation de tous les documents de classe",
                gradientColors = listOf(SollePurple600, Color(0xFF6B21A8)),
            )
        }

        item {
            TrimesterSelectorRow(
                selectedTrimester = trimester,
                onSelect = { trimester = it },
                includeAnnual = false,
            )
        }

        item {
            SolleCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("2 bulletins par page (A4 paysage)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Format économique pour l'impression des bulletins.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = twoPerPage,
                        onCheckedChange = { twoPerPage = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = SolleRed700),
                    )
                }
            }
        }

        item {
            ReportExportRow(
                icon = Icons.Default.ReceiptLong,
                title = "Bulletins du Trimestre $trimester",
                subtitle = if (twoPerPage) "Tous les élèves • 2 par page (A4 paysage)" else "Tous les élèves • 1 par page (A4 portrait)",
                buttonLabel = "Télécharger PDF",
                buttonColor = SolleRed700,
                tag = "pdf_reports_bulletins",
                onClick = { onAllBulletins(trimester, twoPerPage) },
            )
        }
        item {
            ReportExportRow(
                icon = Icons.Default.EditNote,
                title = "Grille des notes — Trimestre $trimester",
                subtitle = "Tableau récapitulatif paysage (notes vertes ≥5 / rouges <5)",
                buttonLabel = "PDF Grille",
                buttonColor = SolleGreen600,
                tag = "pdf_reports_grades",
                onClick = { onGradeEntryGrid(trimester) },
            )
        }
        item {
            ReportExportRow(
                icon = Icons.Default.Assessment,
                title = "Rapports par discipline — T$trimester",
                subtitle = "Classement et taux de réussite de chaque matière",
                buttonLabel = "PDF Disciplines",
                buttonColor = SolleYellow600,
                tag = "pdf_reports_disciplines",
                onClick = { onAllDisciplineReports(stats, trimester) },
            )
        }
        item {
            ReportExportRow(
                icon = Icons.Default.Assessment,
                title = "Tableau synoptique — T$trimester",
                subtitle = "Répartition 0 à 4,99 et 5 à 10 par Garçons / Filles / Total",
                buttonLabel = "PDF Synoptique",
                buttonColor = SolleRed700,
                tag = "pdf_reports_synoptic",
                onClick = { onSynoptic(trimester) },
            )
        }
        item {
            ReportExportRow(
                icon = Icons.Default.EmojiEvents,
                title = "Classement & Statistiques — T$trimester",
                subtitle = "Palmarès général du trimestre",
                buttonLabel = "PDF Classement",
                buttonColor = SolleRed700,
                tag = "pdf_reports_ranking",
                onClick = { onRankingPdf(trimester) },
            )
        }
        item {
            ReportExportRow(
                icon = Icons.Default.Assessment,
                title = "Statistiques de classe — T$trimester",
                subtitle = "Moyennes, min/max et taux de réussite par matière",
                buttonLabel = "PDF Stats",
                buttonColor = SollePurple600,
                tag = "pdf_reports_stats",
                onClick = { onClassStats(trimester) },
            )
        }
        item {
            ReportExportRow(
                icon = Icons.Default.School,
                title = "Bulletins annuels (Tous)",
                subtitle = "Bilan complet des 3 trimestres pour chaque élève",
                buttonLabel = "PDF Annuels",
                buttonColor = SolleRed700,
                tag = "pdf_reports_annual_bulletins",
                onClick = onAllAnnualBulletins,
            )
        }
        item {
            ReportExportRow(
                icon = Icons.Default.EmojiEvents,
                title = "Classement annuel (PDF)",
                subtitle = "Moyennes T1, T2, T3 et moyenne générale annuelle",
                buttonLabel = "PDF Classement",
                buttonColor = SolleGreen600,
                tag = "pdf_reports_annual_ranking",
                onClick = onAnnualRankingPdf,
            )
        }
        item {
            ReportExportRow(
                icon = Icons.Default.TableView,
                title = "Classement annuel (Excel .xlsx)",
                subtitle = "Tableur prêt à être ouvert dans LibreOffice ou Excel",
                buttonLabel = "Exporter .xlsx",
                buttonColor = SolleGreen600,
                tag = "pdf_reports_annual_excel",
                onClick = onAnnualRankingExcel,
            )
        }
    }
}

@Composable
private fun ReportExportRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    buttonLabel: String,
    buttonColor: Color,
    tag: String,
    onClick: () -> Unit,
) {
    SolleCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = buttonColor, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp).testTag(tag),
            ) {
                Text(buttonLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
