package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.AttendanceEntity
import com.example.data.db.DisciplineEntity
import com.example.data.db.EstablishmentEntity
import com.example.data.db.GradeEntity
import com.example.data.db.StudentEntity
import com.example.domain.SchoolCalculations
import com.example.security.LicensePayload
import com.example.ui.SolleRoute
import com.example.ui.components.BackupReminderBanner
import com.example.ui.components.DataUrlImage
import com.example.ui.components.SolleCard
import com.example.ui.theme.SolleBlue50
import com.example.ui.theme.SolleBlue600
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    license: LicensePayload,
    establishment: EstablishmentEntity?,
    disciplines: List<DisciplineEntity>,
    students: List<StudentEntity>,
    grades: List<GradeEntity>,
    attendances: List<AttendanceEntity>,
    selectedTrimester: Int,
    daysSinceExport: Int?,
    onNavigate: (SolleRoute) -> Unit,
) {
    val activeTrim = selectedTrimester.takeIf { it in 1..3 } ?: 1
    val totalCoeff = disciplines.sumOf { it.coefficient }
    val boysCount = students.count { it.sex == "M" }
    val girlsCount = students.count { it.sex == "F" }

    val todayIso = remember { SchoolCalculations.todayIso() }
    val todayAttendances = remember(attendances, todayIso) {
        attendances.filter { it.date == todayIso }
    }
    val todayAbsents = todayAttendances.count { it.status == "absent" }
    val todayLates = todayAttendances.count { it.status == "late" }

    val trimesterStats = remember(students, disciplines, grades, activeTrim) {
        val res = SchoolCalculations.computeTrimesterResults(students, disciplines, grades, activeTrim)
            .mapNotNull { it.average }
        val avg = if (res.isNotEmpty()) res.sum() / res.size else null
        val pass = res.count { it >= 5.0 }
        Triple(avg, pass, res.size)
    }

    val licenseValidityLabel = remember(license.exp) {
        if (license.exp == 0L) "Licence permanente"
        else {
            val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date(license.exp * 1000L))
            "Valide jusqu'au $fmt"
        }
    }

    val isEstConfigured = establishment != null && establishment.name.isNotBlank() && establishment.name != "Mon Établissement"
    val showOnboarding = !isEstConfigured || disciplines.isEmpty() || students.isEmpty()

    val quickActions = listOf(
        QuickActionItem(SolleRoute.Establishment, "Établissement", Icons.Default.Business, SolleRed700, SolleRed50, "dash_establishment"),
        QuickActionItem(SolleRoute.Disciplines, "Disciplines", Icons.Default.Book, SolleYellow600, SolleYellow50, "dash_disciplines"),
        QuickActionItem(SolleRoute.Students, "Élèves", Icons.Default.Groups, SolleBlue600, SolleBlue50, "dash_students"),
        QuickActionItem(SolleRoute.AttendanceDaily, "Appel du jour", Icons.Default.EventAvailable, SolleGreen600, SolleGreen50, "dash_attendance"),
        QuickActionItem(SolleRoute.Grades, "Saisie des notes", Icons.Default.EditNote, SolleGreen700, SolleGreen50, "dash_grades_t1"),
        QuickActionItem(SolleRoute.Bulletins, "Bulletins", Icons.Default.ReceiptLong, SolleRed700, SolleRed50, "dash_bulletins_t1"),
        QuickActionItem(SolleRoute.Ranking, "Classement", Icons.Default.EmojiEvents, SolleOrange600, SolleOrange100, "dash_ranking"),
        QuickActionItem(SolleRoute.PdfReports, "Rapports PDF", Icons.Default.PictureAsPdf, SollePurple600, Color(0xFFF3E8FF), "dash_pdf_reports"),
        QuickActionItem(SolleRoute.OfficialHub, "Docs officiels", Icons.Default.Badge, SolleRed700, SolleRed50, "dash_official_hub"),
        QuickActionItem(SolleRoute.BackupRestore, "Sauvegarde", Icons.Default.Backup, SolleBlue600, SolleBlue50, "dash_backup"),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val statColumns = if (maxWidth >= 600.dp) 4 else 2
        val actionColumns = when {
            maxWidth >= 840.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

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
                                    text = establishment?.name ?: license.school,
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
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("BURKINA FASO", style = MaterialTheme.typography.labelMedium, color = SolleYellow400, fontWeight = FontWeight.Bold)
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = SolleYellow400, modifier = Modifier.size(13.dp))
                                    Text(
                                        licenseValidityLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showOnboarding) {
                SolleCard(modifier = Modifier.fillMaxWidth().testTag("dash_onboarding_card")) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Bien démarrer avec SOLLE",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Complétez ces 3 étapes pour activer les bulletins, classements et cartes scolaires.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OnboardingStepRow(
                            done = isEstConfigured,
                            title = "1. Configurer l'établissement et la classe",
                            onClick = { onNavigate(SolleRoute.Establishment) },
                        )
                        OnboardingStepRow(
                            done = disciplines.isNotEmpty(),
                            title = "2. Ajouter les disciplines et coefficients",
                            onClick = { onNavigate(SolleRoute.Disciplines) },
                        )
                        OnboardingStepRow(
                            done = students.isNotEmpty(),
                            title = "3. Inscrire les élèves de la classe",
                            onClick = { onNavigate(SolleRoute.Students) },
                        )
                    }
                }
            }

            BackupReminderBanner(
                studentCount = students.size,
                daysSinceExport = daysSinceExport,
                onNavigateBackup = { onNavigate(SolleRoute.BackupRestore) },
            )

            // Responsive Stats grid
            val statTiles = listOf(
                StatTileSpec(
                    title = "Élèves inscrits",
                    value = students.size.toString(),
                    subtitle = "$boysCount G  •  $girlsCount F",
                    icon = Icons.Default.Groups,
                    tint = SolleBlue600,
                    bg = SolleBlue50,
                ),
                StatTileSpec(
                    title = "Disciplines",
                    value = disciplines.size.toString(),
                    subtitle = "Coeff. total : $totalCoeff",
                    icon = Icons.Default.Book,
                    tint = SolleYellow600,
                    bg = SolleYellow50,
                ),
                StatTileSpec(
                    title = "Appel du jour",
                    value = if (todayAttendances.isEmpty()) "En attente" else "${todayAbsents} abs. / ${todayLates} ret.",
                    subtitle = if (todayAttendances.isEmpty()) "Appuyer pour faire l'appel" else "${todayAttendances.size} relevé(s) aujourd'hui",
                    icon = Icons.Default.EventAvailable,
                    tint = SolleGreen600,
                    bg = SolleGreen50,
                    onClick = { onNavigate(SolleRoute.AttendanceDaily) },
                ),
                StatTileSpec(
                    title = "Moyenne classe T$activeTrim",
                    value = SchoolCalculations.formatNote(trimesterStats.first),
                    subtitle = if (trimesterStats.third > 0) "${trimesterStats.second}/${trimesterStats.third} admis (≥5)" else "Aucune note saisie",
                    icon = Icons.Default.Assessment,
                    tint = SolleRed700,
                    bg = SolleRed50,
                    onClick = { onNavigate(SolleRoute.Grades) },
                ),
            )

            statTiles.chunked(statColumns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowItems.forEach { tile ->
                        DashStatTile(
                            modifier = Modifier.weight(1f),
                            spec = tile,
                        )
                    }
                    repeat(statColumns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            Text(
                text = "Accès rapide",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            quickActions.chunked(actionColumns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowItems.forEach { item ->
                        SolleCard(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 64.dp)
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
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    repeat(actionColumns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private data class StatTileSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val onClick: (() -> Unit)? = null,
)

@Composable
private fun OnboardingStepRow(
    done: Boolean,
    title: String,
    onClick: () -> Unit,
) {
    Surface(
        color = if (done) SolleGreen50 else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (done) SolleGreen600 else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (done) FontWeight.Normal else FontWeight.SemiBold,
                color = if (done) SolleGreen700 else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (!done) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = "Configurer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun DashStatTile(
    modifier: Modifier,
    spec: StatTileSpec,
) {
    SolleCard(modifier = modifier, onClick = spec.onClick) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    spec.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(color = spec.bg, shape = RoundedCornerShape(8.dp), modifier = Modifier.size(30.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(spec.icon, contentDescription = null, tint = spec.tint, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Text(
                text = spec.value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
