package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.export.PendingExportFile
import com.example.security.LicensePayload
import com.example.ui.AuthState
import com.example.ui.MainViewModel
import com.example.ui.SolleRoute
import com.example.ui.components.SolleCard
import com.example.ui.screens.AnnualBulletinsScreen
import com.example.ui.screens.AttendanceDailyScreen
import com.example.ui.screens.AttendanceSummaryScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.BulletinsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DisciplineReportScreen
import com.example.ui.screens.DisciplinesScreen
import com.example.ui.screens.EstablishmentScreen
import com.example.ui.screens.GradeEntryScreen
import com.example.ui.screens.IdCardsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OfficialDocsGateScreen
import com.example.ui.screens.OfficialDocumentsScreen
import com.example.ui.screens.OfficialHubScreen
import com.example.ui.screens.PdfReportsScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.RankingScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleRed900
import com.example.ui.theme.SolleTheme
import com.example.ui.theme.SolleYellow400
import kotlinx.coroutines.launch

private enum class UnauthSubView { Login, Privacy }

private data class DrawerNavItem(
    val route: SolleRoute,
    val label: String,
    val icon: ImageVector,
)

private data class DrawerSection(
    val title: String,
    val items: List<DrawerNavItem>,
)

private val BOTTOM_NAV_ITEMS = listOf(
    DrawerNavItem(SolleRoute.Dashboard, "Accueil", Icons.Default.Dashboard),
    DrawerNavItem(SolleRoute.Students, "Élèves", Icons.Default.Groups),
    DrawerNavItem(SolleRoute.AttendanceDaily, "Appel", Icons.Default.EventAvailable),
    DrawerNavItem(SolleRoute.Grades, "Notes", Icons.Default.EditNote),
)

private val DRAWER_SECTIONS = listOf(
    DrawerSection(
        "Général",
        listOf(
            DrawerNavItem(SolleRoute.Dashboard, "Tableau de bord", Icons.Default.Dashboard),
            DrawerNavItem(SolleRoute.Establishment, "Établissement", Icons.Default.Business),
            DrawerNavItem(SolleRoute.Disciplines, "Disciplines", Icons.Default.Book),
            DrawerNavItem(SolleRoute.Students, "Élèves", Icons.Default.Groups),
        ),
    ),
    DrawerSection(
        "Suivi quotidien",
        listOf(
            DrawerNavItem(SolleRoute.AttendanceDaily, "Appel du jour", Icons.Default.EventAvailable),
            DrawerNavItem(SolleRoute.AttendanceSummary, "Bilan des absences", Icons.Default.EventBusy),
            DrawerNavItem(SolleRoute.Grades, "Saisie des notes", Icons.Default.EditNote),
        ),
    ),
    DrawerSection(
        "Résultats & Rapports",
        listOf(
            DrawerNavItem(SolleRoute.Bulletins, "Bulletins trimestriels", Icons.Default.ReceiptLong),
            DrawerNavItem(SolleRoute.DisciplineReport, "Rapports par matière", Icons.Default.Assessment),
            DrawerNavItem(SolleRoute.Ranking, "Classement", Icons.Default.EmojiEvents),
            DrawerNavItem(SolleRoute.AnnualBulletins, "Bulletins annuels", Icons.Default.School),
            DrawerNavItem(SolleRoute.PdfReports, "Rapports PDF & Excel", Icons.Default.PictureAsPdf),
        ),
    ),
    DrawerSection(
        "Administration & Système",
        listOf(
            DrawerNavItem(SolleRoute.OfficialHub, "Docs officiels", Icons.Default.Badge),
            DrawerNavItem(SolleRoute.OfficialDocuments, "Certificats & Fiches", Icons.Default.Description),
            DrawerNavItem(SolleRoute.IdCards, "Cartes scolaires", Icons.Default.CreditCard),
            DrawerNavItem(SolleRoute.BackupRestore, "Sauvegarde & Restauration", Icons.Default.Backup),
            DrawerNavItem(SolleRoute.Privacy, "Confidentialité", Icons.Default.Policy),
        ),
    ),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SolleTheme {
                SolleRootApp()
            }
        }
    }
}

@Composable
private fun SolleRootApp(vm: MainViewModel = viewModel()) {
    val authState by vm.authState.collectAsStateWithLifecycle()
    var unauthViewName by rememberSaveable { mutableStateOf(UnauthSubView.Login.name) }
    val unauthView = runCatching { UnauthSubView.valueOf(unauthViewName) }.getOrDefault(UnauthSubView.Login)

    when (val state = authState) {
        AuthState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        is AuthState.Unauthenticated -> {
            when (unauthView) {
                UnauthSubView.Login -> LoginScreen(
                    initialError = state.errorMessage,
                    onActivate = { code -> vm.activateWithCode(code) },
                    onOpenPrivacy = { unauthViewName = UnauthSubView.Privacy.name },
                )
                UnauthSubView.Privacy -> PrivacyScreen(
                    embedded = false,
                    onBack = { unauthViewName = UnauthSubView.Login.name },
                )
            }
        }
        is AuthState.Authenticated -> {
            AuthenticatedShell(vm = vm, license = state.payload)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    vm: MainViewModel,
    license: LicensePayload,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val establishment by vm.establishment.collectAsStateWithLifecycle()
    val disciplines by vm.disciplines.collectAsStateWithLifecycle()
    val students by vm.students.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    val attendances by vm.attendances.collectAsStateWithLifecycle()
    val snapshots by vm.snapshots.collectAsStateWithLifecycle()
    val daysSinceExport by vm.daysSinceExport.collectAsStateWithLifecycle()
    val officialUnlocked by vm.officialDocsUnlocked.collectAsStateWithLifecycle()
    val pinLockedUntil by vm.pinLockedUntilMs.collectAsStateWithLifecycle()
    val pinError by vm.pinError.collectAsStateWithLifecycle()
    val exportingLabel by vm.exportingLabel.collectAsStateWithLifecycle()

    var currentRouteName by rememberSaveable { mutableStateOf(SolleRoute.Dashboard.name) }
    val currentRoute = runCatching { SolleRoute.valueOf(currentRouteName) }.getOrDefault(SolleRoute.Dashboard)
    val navigateTo: (SolleRoute) -> Unit = { route -> currentRouteName = route.name }

    var selectedTrimester by rememberSaveable { mutableIntStateOf(1) }
    var rankingTrimester by rememberSaveable { mutableIntStateOf(1) }
    var pendingSave by remember { mutableStateOf<PendingExportFile?>(null) }

    val saveDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val file = pendingSave
        pendingSave = null
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null && file != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(file.bytes)
                }
                vm.notifyMessage("Fichier enregistré : ${file.fileName}")
            } catch (e: Exception) {
                vm.notifyMessage(e.message ?: "Impossible d'enregistrer le fichier")
            }
        }
    }

    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(vm) {
        vm.pendingSaveFile.collect { file ->
            pendingSave = file
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = file.mimeType
                putExtra(Intent.EXTRA_TITLE, file.fileName)
            }
            saveDocLauncher.launch(intent)
        }
    }

    if (currentRoute != SolleRoute.Dashboard) {
        BackHandler {
            val next = when (currentRoute) {
                SolleRoute.OfficialDocuments, SolleRoute.IdCards -> SolleRoute.OfficialHub
                else -> SolleRoute.Dashboard
            }
            navigateTo(next)
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)

    val routeTitle = remember(currentRoute) {
        DRAWER_SECTIONS.flatMap { it.items }.find { it.route == currentRoute }?.label ?: "SOLLE"
    }

    val drawerContent: @Composable (Boolean) -> Unit = { closeOnNav ->
        SolleDrawerContent(
            license = license,
            currentRoute = currentRoute,
            onSelect = { route ->
                navigateTo(route)
                if (closeOnNav) {
                    scope.launch { drawerState.close() }
                }
            },
        )
    }

    val screenContent: @Composable (Boolean) -> Unit = { showCompactNav ->
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(routeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(license.school, style = MaterialTheme.typography.labelSmall, color = Color(0xFFFECACA), maxLines = 1)
                        }
                    },
                    navigationIcon = {
                        if (showCompactNav) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("drawer_menu_button"),
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = "Ouvrir le menu")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = SolleRed700,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                    ),
                )
            },
            bottomBar = {
                if (showCompactNav) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                    ) {
                        BOTTOM_NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("bottom_nav_${item.route.name}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when (currentRoute) {
                    SolleRoute.Dashboard -> DashboardScreen(
                        license = license,
                        establishment = establishment,
                        disciplines = disciplines,
                        students = students,
                        grades = grades,
                        attendances = attendances,
                        selectedTrimester = selectedTrimester,
                        daysSinceExport = daysSinceExport,
                        onNavigate = navigateTo,
                    )
                    SolleRoute.Establishment -> EstablishmentScreen(
                        establishment = establishment,
                        onSave = vm::saveEstablishment,
                        onMessage = vm::notifyMessage,
                    )
                    SolleRoute.Disciplines -> DisciplinesScreen(
                        disciplines = disciplines,
                        onAdd = vm::addDiscipline,
                        onUpdate = vm::updateDiscipline,
                        onDelete = vm::deleteDiscipline,
                    )
                    SolleRoute.Students -> StudentsScreen(
                        students = students,
                        healthEnabled = establishment?.healthEnabled == true,
                        onAddStudent = vm::addStudent,
                        onUpdateStudent = vm::updateStudent,
                        onDeleteStudent = vm::deleteStudent,
                        onPrintList = vm::printStudentsList,
                        onMessage = vm::notifyMessage,
                    )
                    SolleRoute.AttendanceDaily -> AttendanceDailyScreen(
                        students = students,
                        attendances = attendances,
                        onSave = vm::saveAttendances,
                    )
                    SolleRoute.AttendanceSummary -> AttendanceSummaryScreen(
                        students = students,
                        attendances = attendances,
                    )
                    SolleRoute.Grades -> GradeEntryScreen(
                        trimester = selectedTrimester,
                        onSelectTrimester = { selectedTrimester = it },
                        disciplines = disciplines,
                        students = students,
                        grades = grades,
                        onSaveGrades = vm::saveGrades,
                        onExportPdf = vm::pdfGradeEntry,
                    )
                    SolleRoute.Bulletins -> BulletinsScreen(
                        trimester = selectedTrimester,
                        onSelectTrimester = { selectedTrimester = it },
                        students = students,
                        disciplines = disciplines,
                        grades = grades,
                        attendances = attendances,
                        onDownloadAll = vm::pdfAllBulletins,
                        onDownloadOne = vm::pdfOneBulletin,
                        onShareWhatsApp = vm::shareOneBulletinWhatsApp,
                    )
                    SolleRoute.DisciplineReport -> DisciplineReportScreen(
                        trimester = selectedTrimester,
                        onSelectTrimester = { selectedTrimester = it },
                        disciplines = disciplines,
                        students = students,
                        grades = grades,
                        onPdfOne = vm::pdfDisciplineReport,
                        onPdfAll = vm::pdfAllDisciplineReports,
                        onPdfSynoptic = vm::pdfSynopticDiscipline,
                    )
                    SolleRoute.Ranking -> RankingScreen(
                        trimester = rankingTrimester,
                        onSelectTrimester = { rankingTrimester = it },
                        students = students,
                        disciplines = disciplines,
                        grades = grades,
                        onExportPdf = {
                            if (rankingTrimester == 0) vm.pdfAnnualRanking() else vm.pdfRanking(rankingTrimester)
                        },
                        onExportExcel = {
                            if (rankingTrimester == 0) vm.exportAnnualRankingXlsx() else vm.exportRankingXlsx(rankingTrimester)
                        },
                    )
                    SolleRoute.AnnualBulletins -> AnnualBulletinsScreen(
                        students = students,
                        disciplines = disciplines,
                        grades = grades,
                        onDownloadAll = vm::pdfAllAnnualBulletins,
                        onDownloadOne = vm::pdfAnnualBulletin,
                    )
                    SolleRoute.PdfReports -> PdfReportsScreen(
                        students = students,
                        disciplines = disciplines,
                        grades = grades,
                        onAllBulletins = vm::pdfAllBulletins,
                        onGradeEntryGrid = vm::pdfGradeEntry,
                        onAllDisciplineReports = vm::pdfAllDisciplineReports,
                        onSynoptic = vm::pdfSynopticDiscipline,
                        onRankingPdf = vm::pdfRanking,
                        onClassStats = vm::pdfClassStats,
                        onAllAnnualBulletins = vm::pdfAllAnnualBulletins,
                        onAnnualRankingPdf = vm::pdfAnnualRanking,
                        onAnnualRankingExcel = vm::exportAnnualRankingXlsx,
                    )
                    SolleRoute.OfficialHub,
                    SolleRoute.OfficialDocuments,
                    SolleRoute.IdCards,
                    -> {
                        if (!officialUnlocked) {
                            OfficialDocsGateScreen(
                                lockedUntilMs = pinLockedUntil,
                                errorMsg = pinError,
                                onSubmitPin = vm::submitOfficialPin,
                            )
                        } else {
                            when (currentRoute) {
                                SolleRoute.OfficialHub -> OfficialHubScreen(
                                    onOpenDocuments = { navigateTo(SolleRoute.OfficialDocuments) },
                                    onOpenIdCards = { navigateTo(SolleRoute.IdCards) },
                                )
                                SolleRoute.OfficialDocuments -> OfficialDocumentsScreen(
                                    establishment = establishment,
                                    students = students,
                                    onDownloadPdf = vm::pdfOfficialDocument,
                                    onSharePdf = vm::shareOfficialDocument,
                                )
                                SolleRoute.IdCards -> IdCardsScreen(
                                    establishment = establishment,
                                    students = students,
                                    onDownloadPdf = vm::pdfIdCards,
                                    onPrint = vm::printIdCards,
                                )
                                else -> {}
                            }
                        }
                    }
                    SolleRoute.BackupRestore -> BackupRestoreScreen(
                        snapshots = snapshots,
                        daysSinceExport = daysSinceExport,
                        isEncryptedBackup = vm.repo::isEncryptedBackup,
                        parseBackup = vm::parseBackupText,
                        onExportBackup = vm::exportBackup,
                        onRestoreBackup = vm::restoreParsedBackup,
                        onCreateSnapshot = vm::createManualSnapshot,
                        onRestoreSnapshot = vm::restoreSnapshot,
                        onExportSnapshot = vm::exportSnapshot,
                        onResetAll = vm::resetAllData,
                    )
                    SolleRoute.Privacy -> PrivacyScreen(
                        embedded = true,
                        onBack = { navigateTo(SolleRoute.Dashboard) },
                    )
                }
            }
        }
    }

    if (exportingLabel != null) {
        Dialog(onDismissRequest = {}) {
            SolleCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Génération en cours...", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            exportingLabel!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp
        if (isExpanded) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        modifier = Modifier.width(280.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        drawerContent(false)
                    }
                },
            ) {
                screenContent(false)
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(300.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        drawerContent(true)
                    }
                },
            ) {
                screenContent(true)
            }
        }
    }
}

@Composable
private fun SolleDrawerContent(
    license: LicensePayload,
    currentRoute: SolleRoute,
    onSelect: (SolleRoute) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(SolleRed900)
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.kizambo_logo),
                        contentDescription = "SOLLE",
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Column {
                        Text("SOLLE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Color.White)
                        Text(license.school, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFECACA), maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                ) {
                    Box(Modifier.weight(1f).height(3.dp).background(Color(0xFFDC2626)))
                    Box(Modifier.weight(1f).height(3.dp).background(SolleYellow400))
                    Box(Modifier.weight(1f).height(3.dp).background(SolleGreen600))
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        DRAWER_SECTIONS.forEach { section ->
            Text(
                text = section.title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            section.items.forEach { item ->
                val selected = currentRoute == item.route
                NavigationDrawerItem(
                    label = { Text(item.label, style = MaterialTheme.typography.bodyMedium) },
                    icon = { Icon(item.icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    selected = selected,
                    onClick = { onSelect(item.route) },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp).testTag("nav_${item.route.name}"),
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
        Spacer(Modifier.height(12.dp))
    }
}
