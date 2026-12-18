package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.DisciplineEntity
import com.example.data.db.EstablishmentEntity
import com.example.data.db.GradeEntity
import com.example.data.db.StudentEntity
import com.example.ui.SolleRoute
import com.example.ui.components.BackupReminderBanner
import com.example.ui.components.DataUrlImage
import com.example.ui.components.SolleCard
import com.example.ui.theme.SolleBlue50
import com.example.ui.theme.SolleBlue600
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SolleGreen50
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleGreen700
import com.example.ui.theme.SolleOrange100
import com.example.ui.theme.SolleOrange600
import com.example.ui.theme.SollePurple600
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleRed800
import com.example.ui.theme.SolleRed900
import com.example.ui.theme.SolleYellow400
import com.example.ui.theme.SolleYellow50
import com.example.ui.theme.SolleYellow600

private data class QuickActionItem(
    val route: SolleRoute,
    val title: String,
    val icon: ImageVector,
    val iconTint: Color,
    val bgTint: Color,
    val tag: String,
)

@Composable
fun DashboardScreen(
    establishment: EstablishmentEntity?,
    disciplines: List<DisciplineEntity>,
    students: List<StudentEntity>,
    grades: List<GradeEntity>,
    daysSinceExport: Int?,
    onNavigate: (SolleRoute) -> Unit,
) {
    val totalCoeff = disciplines.sumOf { it.coefficient }
    val boysCount = students.count { it.sex == "M" }
    val girlsCount = students.count { it.sex == "F" }

    val quickActions = listOf(
        QuickActionItem(SolleRoute.Establishment, "Établissement", Icons.Default.Business, SolleRed700, SolleRed50, "dash_establishment"),
        QuickActionItem(SolleRoute.Disciplines, "Disciplines", Icons.Default.Book, SolleYellow600, SolleYellow50, "dash_disciplines"),
        QuickActionItem(SolleRoute.Students, "Élèves", Icons.Default.Groups, SolleBlue600, SolleBlue50, "dash_students"),
        QuickActionItem(SolleRoute.AttendanceDaily, "Appel du jour", Icons.Default.EventAvailable, SolleGreen600, SolleGreen50, "dash_attendance"),
        QuickActionItem(SolleRoute.GradesT1, "Notes Trim. 1", Icons.Default.EditNote, SolleGreen700, SolleGreen50, "dash_grades_t1"),
        QuickActionItem(SolleRoute.BulletinsT1, "Bulletins T1", Icons.Default.ReceiptLong, SolleRed700, SolleRed50, "dash_bulletins_t1"),
        QuickActionItem(SolleRoute.RankingT1, "Classement", Icons.Default.EmojiEvents, SolleOrange600, SolleOrange100, "dash_ranking"),
        QuickActionItem(SolleRoute.PdfReports, "Rapports PDF", Icons.Default.PictureAsPdf, SollePurple600, Color(0xFFF3E8FF), "dash_pdf_reports"),
        QuickActionItem(SolleRoute.OfficialHub, "Docs officiels", Icons.Default.Badge, SolleRed700, SolleRed50, "dash_official_hub"),
        QuickActionItem(SolleRoute.BackupRestore, "Sauvegarde", Icons.Default.Backup, SolleBlue600, SolleBlue50, "dash_backup"),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(SolleRed700, SolleRed800, SolleRed900)))
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val logoModifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                        DataUrlImage(
                            dataUrl = establishment?.logoUrl,
                            contentDescription = "Logo établissement",
                            modifier = logoModifier,
                            contentScale = ContentScale.Fit,
                            placeholder = {
                                Image(
                                    painter = painterResource(id = R.drawable.kizambo_logo),
                                    contentDescription = "SOLLE",
                                    modifier = logoModifier,
                                    contentScale = ContentScale.Crop,
                                )
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = establishment?.name ?: "Mon Établissement",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                            )
                            Text(
                                text = "Année scolaire : ${establishment?.schoolYear ?: "2025-2026"}" +
                                    (establishment?.className?.takeIf { it.isNotBlank() }?.let { "  •  Classe : $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFECACA),
                            )
                            if (!establishment?.teacherName.isNullOrBlank()) {
                                Text(
                                    text = "Enseignant(e) : ${establishment?.teacherName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFEE2E2),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    ) {
                        Box(Modifier.weight(1f).height(4.dp).background(Color(0xFFDC2626)))
                        Box(Modifier.weight(1f).height(4.dp).background(SolleYellow400))
                        Box(Modifier.weight(1f).height(4.dp).background(SolleGreen600))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("BURKINA FASO", style = MaterialTheme.typography.labelMedium, color = SolleYellow400, fontWeight = FontWeight.Bold)
                        Text(
                            "La patrie ou la mort, nous vaincrons !",
                            style = MaterialTheme.typography.labelSmall,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFFFEE2E2),
                        )
                    }
                }
            }
        }

        BackupReminderBanner(
            studentCount = students.size,
            daysSinceExport = daysSinceExport,
            onNavigateBackup = { onNavigate(SolleRoute.BackupRestore) },
        )

        // Stats grid (2x2)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashStatTile(
                modifier = Modifier.weight(1f),
                title = "Élèves inscrits",
                value = students.size.toString(),
                subtitle = "$boysCount G  •  $girlsCount F",
                icon = Icons.Default.Groups,
                tint = SolleBlue600,
                bg = SolleBlue50,
            )
            DashStatTile(
                modifier = Modifier.weight(1f),
                title = "Disciplines",
                value = disciplines.size.toString(),
                subtitle = "Coeff. total : $totalCoeff",
                icon = Icons.Default.Book,
                tint = SolleYellow600,
                bg = SolleYellow50,
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashStatTile(
                modifier = Modifier.weight(1f),
                title = "Notes saisies",
                value = grades.size.toString(),
                subtitle = "3 trimestres",
                icon = Icons.Default.Assessment,
                tint = SolleGreen600,
                bg = SolleGreen50,
            )
            DashStatTile(
                modifier = Modifier.weight(1f),
                title = "Directeur",
                value = establishment?.directorName?.takeIf { it.isNotBlank() } ?: "—",
                subtitle = establishment?.ceb?.takeIf { it.isNotBlank() }?.let { "CEB : $it" } ?: "À configurer",
                icon = Icons.Default.Business,
                tint = SolleRed700,
                bg = SolleRed50,
            )
        }

        Text(
            text = "Accès rapide",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SolleGray800,
        )

        quickActions.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { item ->
                    SolleCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(item.tag),
                        onClick = { onNavigate(item.route) },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = item.bgTint,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(item.icon, contentDescription = item.title, tint = item.iconTint, modifier = Modifier.size(22.dp))
                                }
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = SolleGray800,
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DashStatTile(
    modifier: Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
) {
    SolleCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = SolleGray500)
                Surface(color = bg, shape = RoundedCornerShape(8.dp), modifier = Modifier.size(30.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = SolleGray800,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SolleGray500,
                maxLines = 1,
            )
        }
    }
}
