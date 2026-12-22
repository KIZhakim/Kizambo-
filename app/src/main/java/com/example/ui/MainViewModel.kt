package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SolleApplication
import com.example.data.db.AttendanceEntity
import com.example.data.db.DisciplineEntity
import com.example.data.db.EstablishmentEntity
import com.example.data.db.GradeEntity
import com.example.data.db.SnapshotHeader
import com.example.data.db.StudentEntity
import com.example.data.repository.SolleRepository
import com.example.domain.DisciplineStat
import com.example.domain.SchoolCalculations
import com.example.domain.StudentTrimesterResult
import com.example.export.FileExportHelper
import com.example.export.IdCardsPdf
import com.example.export.OfficialDocumentsPdf
import com.example.export.PdfReportsGenerator
import com.example.export.PendingExportFile
import com.example.export.XlsxCell
import com.example.export.XlsxWriter
import com.example.security.LicenseCheckResult
import com.example.security.LicenseManager
import com.example.security.LicensePayload
import com.example.security.ParsedBackupData
import com.example.security.PinGateHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

sealed interface AuthState {
    data object Loading : AuthState
    data class Unauthenticated(val errorMessage: String? = null) : AuthState
    data class Authenticated(val payload: LicensePayload) : AuthState
}

enum class SolleRoute {
    Dashboard,
    Establishment,
    Disciplines,
    Students,
    AttendanceDaily,
    AttendanceSummary,
    Grades,
    Bulletins,
    DisciplineReport,
    Ranking,
    AnnualBulletins,
    PdfReports,
    OfficialHub,
    OfficialDocuments,
    IdCards,
    BackupRestore,
    Privacy,
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app: SolleApplication = application as SolleApplication
    val repo: SolleRepository = app.repository

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    val establishment: StateFlow<EstablishmentEntity?> = repo.establishmentFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val disciplines: StateFlow<List<DisciplineEntity>> = repo.disciplinesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<StudentEntity>> = repo.studentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val grades: StateFlow<List<GradeEntity>> = repo.gradesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attendances: StateFlow<List<AttendanceEntity>> = repo.attendancesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val snapshots: StateFlow<List<SnapshotHeader>> = repo.snapshotsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val daysSinceExport: StateFlow<Int?> = repo.lastExportIsoFlow
        .combine(_authState) { iso, _ ->
            if (iso.isNullOrBlank()) null
            else try {
                val ms = Instant.parse(iso).toEpochMilli()
                ((System.currentTimeMillis() - ms) / 86_400_000L).toInt().coerceAtLeast(0)
            } catch (_: Exception) {
                null
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // PIN Gate state for Official Hub
    private val _officialDocsUnlocked = MutableStateFlow(false)
    val officialDocsUnlocked: StateFlow<Boolean> = _officialDocsUnlocked.asStateFlow()

    private val _pinFailedAttempts = MutableStateFlow(0)
    val pinFailedAttempts: StateFlow<Int> = _pinFailedAttempts.asStateFlow()

    private val _pinLockedUntilMs = MutableStateFlow(0L)
    val pinLockedUntilMs: StateFlow<Long> = _pinLockedUntilMs.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _exportingLabel = MutableStateFlow<String?>(null)
    val exportingLabel: StateFlow<String?> = _exportingLabel.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val _pendingSaveFile = MutableSharedFlow<PendingExportFile>(extraBufferCapacity = 4)
    val pendingSaveFile = _pendingSaveFile.asSharedFlow()

    init {
        viewModelScope.launch {
            verifyStoredLicense()
            while (true) {
                delay(60_000L)
                val current = _authState.value
                if (current is AuthState.Authenticated) {
                    val saved = repo.prefs.getLicenseCode()
                    if (saved != null) {
                        val effectiveNowMs = repo.prefs.updateMonotonicEpochMs(System.currentTimeMillis())
                        val res = LicenseManager.verifyLicenseCode(saved, effectiveNowMs)
                        if (res is LicenseCheckResult.Error) {
                            repo.prefs.clearLicenseCode()
                            _authState.value = AuthState.Unauthenticated(res.message)
                        }
                    }
                }
            }
        }
    }

    private suspend fun verifyStoredLicense() {
        val code = repo.prefs.getLicenseCode()
        if (code.isNullOrBlank()) {
            _authState.value = AuthState.Unauthenticated()
            return
        }
        val effectiveNowMs = repo.prefs.updateMonotonicEpochMs(System.currentTimeMillis())
        when (val res = LicenseManager.verifyLicenseCode(code, effectiveNowMs)) {
            is LicenseCheckResult.Ok -> {
                _authState.value = AuthState.Authenticated(res.payload)
                repo.migrateLegacyImagesToFiles()
                repo.autoSnapshotIfDue()
            }
            is LicenseCheckResult.Error -> {
                repo.prefs.clearLicenseCode()
                _authState.value = AuthState.Unauthenticated(res.message)
            }
        }
    }

    suspend fun activateWithCode(rawCode: String): String? {
        val normalized = LicenseManager.normalizeCode(rawCode)
        val systemNow = System.currentTimeMillis()
        val effectiveNowMs = maxOf(systemNow, repo.prefs.getLastSeenEpochMs())
        return when (val res = LicenseManager.verifyLicenseCode(normalized, effectiveNowMs)) {
            is LicenseCheckResult.Ok -> {
                if (res.payload.iat > 0L && systemNow + 86_400_000L < res.payload.iat * 1000L) {
                    return "La date de votre appareil semble incorrecte. Vérifiez l'horloge système."
                }
                repo.prefs.updateMonotonicEpochMs(effectiveNowMs)
                repo.prefs.saveLicenseCode(normalized)
                _authState.value = AuthState.Authenticated(res.payload)
                repo.migrateLegacyImagesToFiles()
                repo.autoSnapshotIfDue()
                null
            }
            is LicenseCheckResult.Error -> res.message
        }
    }

    fun submitOfficialPin(pin: String) {
        val now = System.currentTimeMillis()
        if (now < _pinLockedUntilMs.value) return
        if (PinGateHelper.verifyPin(pin)) {
            _officialDocsUnlocked.value = true
            _pinFailedAttempts.value = 0
            _pinError.value = null
        } else {
            val attempts = _pinFailedAttempts.value + 1
            _pinFailedAttempts.value = attempts
            if (attempts >= PinGateHelper.MAX_ATTEMPTS) {
                _pinLockedUntilMs.value = now + PinGateHelper.LOCKOUT_SECONDS * 1000L
                _pinFailedAttempts.value = 0
                _pinError.value = "Trop d'essais incorrects. Patientez 30 secondes."
            } else {
                _pinError.value = "Code incorrect ($attempts/${PinGateHelper.MAX_ATTEMPTS})."
            }
        }
    }

    fun notifyMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    fun saveEstablishment(est: EstablishmentEntity, onDone: (Boolean, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                repo.saveEstablishment(est)
                notifyMessage("Établissement enregistré avec succès.")
                onDone(true, null)
            } catch (e: Exception) {
                onDone(false, e.message ?: "Erreur lors de l'enregistrement")
            }
        }
    }

    fun addDiscipline(name: String, coefficient: Int, order: Int, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repo.addDiscipline(name, coefficient, order)
                notifyMessage("Discipline ajoutée.")
                onResult(null)
            } catch (e: Exception) {
                onResult(e.message ?: "Erreur lors de l'ajout")
            }
        }
    }

    fun updateDiscipline(disc: DisciplineEntity, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repo.updateDiscipline(disc)
                notifyMessage("Discipline mise à jour.")
                onResult(null)
            } catch (e: Exception) {
                onResult(e.message ?: "Erreur lors de la modification")
            }
        }
    }

    fun deleteDiscipline(id: String) {
        viewModelScope.launch {
            try {
                repo.deleteDiscipline(id)
                notifyMessage("Discipline supprimée.")
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Suppression impossible")
            }
        }
    }

    fun addStudent(student: StudentEntity, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repo.addStudent(student)
                notifyMessage("Élève ajouté.")
                onResult(null)
            } catch (e: Exception) {
                onResult(e.message ?: "Erreur lors de l'ajout")
            }
        }
    }

    fun updateStudent(student: StudentEntity, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repo.updateStudent(student)
                notifyMessage("Fiche élève mise à jour.")
                onResult(null)
            } catch (e: Exception) {
                onResult(e.message ?: "Erreur lors de la modification")
            }
        }
    }

    fun deleteStudent(id: String) {
        viewModelScope.launch {
            try {
                repo.deleteStudent(id)
                notifyMessage("Élève supprimé.")
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Suppression impossible")
            }
        }
    }

    fun saveGrades(trimester: Int, entries: List<GradeEntity>, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repo.saveGradesForTrimester(trimester, entries)
                notifyMessage("Notes du Trimestre $trimester enregistrées.")
                onResult(null)
            } catch (e: Exception) {
                onResult(e.message ?: "Erreur d'enregistrement des notes")
            }
        }
    }

    fun saveAttendances(date: String, period: String, entries: List<AttendanceEntity>, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repo.saveAttendancesForDateAndPeriod(date, period, entries)
                notifyMessage("Présences enregistrées.")
                onResult(null)
            } catch (e: Exception) {
                onResult(e.message ?: "Erreur d'enregistrement des présences")
            }
        }
    }

    fun emitSaveFile(fileName: String, mimeType: String, bytes: ByteArray) {
        _pendingSaveFile.tryEmit(PendingExportFile(fileName, mimeType, bytes))
    }

    fun generateAndSavePdf(fileName: String, label: String = "Document PDF", generator: suspend () -> ByteArray) {
        if (_exportingLabel.value != null) return
        viewModelScope.launch {
            _exportingLabel.value = label
            try {
                val bytes = withContext(Dispatchers.Default) { generator() }
                emitSaveFile(fileName, "application/pdf", bytes)
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Erreur de génération PDF")
            } finally {
                _exportingLabel.value = null
            }
        }
    }

    fun generateAndPrintPdf(context: Context, jobName: String, fileName: String, generator: suspend () -> ByteArray) {
        if (_exportingLabel.value != null) return
        viewModelScope.launch {
            _exportingLabel.value = jobName
            try {
                val bytes = withContext(Dispatchers.Default) { generator() }
                FileExportHelper.printPdf(context, jobName, fileName, bytes)
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Erreur d'impression")
            } finally {
                _exportingLabel.value = null
            }
        }
    }

    fun generateAndSharePdf(context: Context, fileName: String, message: String, label: String = "Préparation du partage", generator: suspend () -> ByteArray) {
        if (_exportingLabel.value != null) return
        viewModelScope.launch {
            _exportingLabel.value = label
            try {
                val bytes = withContext(Dispatchers.Default) { generator() }
                FileExportHelper.shareFile(context, fileName, "application/pdf", bytes, message)
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Erreur de partage")
            } finally {
                _exportingLabel.value = null
            }
        }
    }

    fun exportRankingXlsx(trimester: Int) {
        if (_exportingLabel.value != null) return
        val stu = SchoolCalculations.sortStudents(students.value)
        val disc = disciplines.value
        val gr = grades.value
        viewModelScope.launch {
            _exportingLabel.value = "Classement Excel T$trimester"
            try {
                val bytes = withContext(Dispatchers.Default) {
                    val results = SchoolCalculations.computeTrimesterResults(stu, disc, gr, trimester)
                        .filter { it.average != null }
                        .sortedByDescending { it.average ?: 0.0 }
                    val rows = results.map { r ->
                        listOf(
                            XlsxCell.Text(SchoolCalculations.formatRank(r.rank)),
                            XlsxCell.Text(SchoolCalculations.formatStudentName(r.student)),
                            XlsxCell.NumberVal(r.totalCoefficients.toDouble()),
                            XlsxCell.NumberVal(r.totalPoints),
                            r.average?.let { XlsxCell.NumberVal(it) } ?: XlsxCell.Empty,
                            XlsxCell.Text(if ((r.average ?: 0.0) >= 5.0) "Admis" else "Insuffisant"),
                        )
                    }
                    XlsxWriter.buildXlsx(
                        sheetName = "Trimestre $trimester",
                        headers = listOf("Rang", "Élève", "Total Coef", "Total Points", "Moyenne", "Observation"),
                        rows = rows,
                    )
                }
                emitSaveFile("Classement_T$trimester.xlsx", XlsxWriter.XLSX_MIME, bytes)
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Erreur d'export Excel")
            } finally {
                _exportingLabel.value = null
            }
        }
    }

    fun exportAnnualRankingXlsx() {
        if (_exportingLabel.value != null) return
        val stu = SchoolCalculations.sortStudents(students.value)
        val disc = disciplines.value
        val gr = grades.value
        viewModelScope.launch {
            _exportingLabel.value = "Classement annuel Excel"
            try {
                val bytes = withContext(Dispatchers.Default) {
                    val results = SchoolCalculations.computeAnnualResults(stu, disc, gr)
                        .filter { it.annualAverage != null }
                        .sortedByDescending { it.annualAverage ?: 0.0 }
                    val rows = results.map { r ->
                        listOf(
                            XlsxCell.Text(SchoolCalculations.formatRank(r.rank)),
                            XlsxCell.Text(SchoolCalculations.formatStudentName(r.student)),
                            r.trimesterAverages[0]?.let { XlsxCell.NumberVal(it) } ?: XlsxCell.Empty,
                            r.trimesterAverages[1]?.let { XlsxCell.NumberVal(it) } ?: XlsxCell.Empty,
                            r.trimesterAverages[2]?.let { XlsxCell.NumberVal(it) } ?: XlsxCell.Empty,
                            r.annualAverage?.let { XlsxCell.NumberVal(it) } ?: XlsxCell.Empty,
                        )
                    }
                    XlsxWriter.buildXlsx(
                        sheetName = "Classement Annuel",
                        headers = listOf("Rang", "Élève", "Trimestre 1", "Trimestre 2", "Trimestre 3", "Moyenne Annuelle"),
                        rows = rows,
                    )
                }
                emitSaveFile("Classement_Annuel.xlsx", XlsxWriter.XLSX_MIME, bytes)
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Erreur d'export Excel")
            } finally {
                _exportingLabel.value = null
            }
        }
    }

    fun exportBackup(includeHealth: Boolean, encrypted: Boolean, passphrase: String, onDone: (String?) -> Unit) {
        if (_exportingLabel.value != null) return
        viewModelScope.launch {
            _exportingLabel.value = "Préparation de la sauvegarde"
            try {
                val json = repo.collectBackupJson(includeHealth)
                val outText = if (encrypted) repo.encryptBackup(json, passphrase) else json
                val bytes = outText.toByteArray(Charsets.UTF_8)
                val today = SchoolCalculations.todayIso()
                val fileName = if (encrypted) "solle-sauvegarde-chiffree-$today.kzb.json" else "solle-sauvegarde-$today.json"
                repo.markExportedNow()
                emitSaveFile(fileName, "application/json", bytes)
                onDone(null)
            } catch (e: Exception) {
                onDone(e.message ?: "Erreur lors de l'export")
            } finally {
                _exportingLabel.value = null
            }
        }
    }

    suspend fun parseBackupText(text: String, passphrase: String?): ParsedBackupData =
        repo.parseBackup(text, passphrase)

    fun restoreParsedBackup(data: ParsedBackupData, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repo.restoreBackup(data)
                notifyMessage("Données restaurées avec succès.")
                onDone(null)
            } catch (e: Exception) {
                onDone(e.message ?: "Restauration impossible")
            }
        }
    }

    fun createManualSnapshot() {
        viewModelScope.launch {
            try {
                repo.createManualSnapshot()
                notifyMessage("Copie de sécurité interne enregistrée.")
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Erreur")
            }
        }
    }

    fun restoreSnapshot(id: String) {
        viewModelScope.launch {
            try {
                repo.restoreSnapshot(id)
                notifyMessage("Copie restaurée avec succès.")
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Restauration impossible")
            }
        }
    }

    fun exportSnapshot(id: String, datePrefix: String) {
        viewModelScope.launch {
            try {
                val json = repo.exportSnapshotJson(id)
                emitSaveFile("solle-copie-$datePrefix.json", "application/json", json.toByteArray(Charsets.UTF_8))
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Export impossible")
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            try {
                repo.resetAllData()
                notifyMessage("Toutes les données ont été réinitialisées (une copie de sécurité a été conservée).")
            } catch (e: Exception) {
                notifyMessage(e.message ?: "Réinitialisation impossible")
            }
        }
    }

    // Convenience PDF builders for screens
    fun pdfAllBulletins(trimester: Int, twoPerPage: Boolean) {
        val est = establishment.value ?: EstablishmentEntity()
        val stu = students.value
        val disc = disciplines.value
        val gr = grades.value
        val att = attendances.value
        val name = if (twoPerPage) "Bulletins_Tous_T${trimester}_2par_page.pdf" else "Bulletins_Tous_T$trimester.pdf"
        generateAndSavePdf(name, "Bulletins du Trimestre $trimester") {
            PdfReportsGenerator.generateAllBulletinsPdf(est, stu, disc, gr, trimester, twoPerPage, att)
        }
    }

    fun pdfOneBulletin(result: StudentTrimesterResult, trimester: Int) {
        val est = establishment.value ?: EstablishmentEntity()
        val att = attendances.value
        val fileName = "Bulletin_${result.student.lastName}_${result.student.firstName}_T$trimester.pdf"
        generateAndSavePdf(fileName, "Bulletin de ${result.student.firstName}") {
            PdfReportsGenerator.generateBulletinPdf(est, result, trimester, att)
        }
    }

    fun shareOneBulletinWhatsApp(context: Context, result: StudentTrimesterResult, trimester: Int) {
        val est = establishment.value ?: EstablishmentEntity()
        val att = attendances.value
        val fileName = "Bulletin_${result.student.lastName}_${result.student.firstName}_T$trimester.pdf"
        val studentFull = "${result.student.firstName} ${result.student.lastName}"
        val msg = "Bonjour, voici le bulletin de $studentFull — ${est.name}"
        generateAndSharePdf(context, fileName, msg, "Bulletin A5 de ${result.student.firstName}") {
            PdfReportsGenerator.generateBulletinA5Pdf(est, result, trimester, att)
        }
    }

    fun pdfDisciplineReport(stat: DisciplineStat, trimester: Int) {
        val est = establishment.value ?: EstablishmentEntity()
        generateAndSavePdf("Rapport_${stat.discipline.name}_T$trimester.pdf", "Rapport ${stat.discipline.name}") {
            PdfReportsGenerator.generateDisciplineReportPdf(est, stat, trimester)
        }
    }

    fun pdfAllDisciplineReports(stats: List<DisciplineStat>, trimester: Int) {
        val est = establishment.value ?: EstablishmentEntity()
        generateAndSavePdf("Rapport_Toutes_Disciplines_T$trimester.pdf", "Rapports par discipline") {
            PdfReportsGenerator.generateAllDisciplineReportsPdf(est, stats, trimester)
        }
    }

    fun pdfSynopticDiscipline(trimester: Int) {
        val est = establishment.value ?: EstablishmentEntity()
        val disc = disciplines.value
        val stu = students.value
        val gr = grades.value
        generateAndSavePdf("Tableau_Synoptique_Moyennes_T$trimester.pdf", "Tableau synoptique T$trimester") {
            PdfReportsGenerator.generateSynopticDisciplinePdf(est, disc, stu, gr, trimester)
        }
    }

    fun pdfRanking(trimester: Int) {
        val est = establishment.value ?: EstablishmentEntity()
        val results = SchoolCalculations.computeTrimesterResults(SchoolCalculations.sortStudents(students.value), disciplines.value, grades.value, trimester)
        generateAndSavePdf("Classement_T$trimester.pdf", "Classement T$trimester") {
            PdfReportsGenerator.generateRankingPdf(est, results, trimester)
        }
    }

    fun pdfAnnualRanking() {
        val est = establishment.value ?: EstablishmentEntity()
        val results = SchoolCalculations.computeAnnualResults(SchoolCalculations.sortStudents(students.value), disciplines.value, grades.value)
        generateAndSavePdf("Classement_Annuel.pdf", "Classement annuel") {
            PdfReportsGenerator.generateAnnualRankingPdf(est, results)
        }
    }

    fun pdfClassStats(trimester: Int) {
        val est = establishment.value ?: EstablishmentEntity()
        val stats = SchoolCalculations.computeDisciplineStats(students.value, disciplines.value, grades.value, trimester)
        generateAndSavePdf("Statistiques_Classe_T$trimester.pdf", "Statistiques de classe T$trimester") {
            PdfReportsGenerator.generateClassStatsPdf(est, stats, trimester)
        }
    }

    fun pdfGradeEntry(trimester: Int) {
        val est = establishment.value ?: EstablishmentEntity()
        val disc = disciplines.value
        val stu = students.value
        val gr = grades.value
        generateAndSavePdf("Saisie_Notes_T$trimester.pdf", "Grille des notes T$trimester") {
            PdfReportsGenerator.generateGradeEntryPdf(est, disc, stu, gr, trimester)
        }
    }

    fun pdfAnnualBulletin(student: StudentEntity) {
        val est = establishment.value ?: EstablishmentEntity()
        val stu = students.value
        val disc = disciplines.value
        val gr = grades.value
        generateAndSavePdf("Bulletin_Annuel_${student.lastName}_${student.firstName}.pdf", "Bulletin annuel") {
            PdfReportsGenerator.generateAnnualBulletinPdf(est, student, stu, disc, gr)
        }
    }

    fun pdfAllAnnualBulletins() {
        val est = establishment.value ?: EstablishmentEntity()
        val stu = students.value
        val disc = disciplines.value
        val gr = grades.value
        generateAndSavePdf("Bulletins_Annuels_Tous.pdf", "Tous les bulletins annuels") {
            PdfReportsGenerator.generateAllAnnualBulletinsPdf(est, stu, disc, gr)
        }
    }

    fun printStudentsList(context: Context) {
        val est = establishment.value ?: EstablishmentEntity()
        val stu = students.value
        generateAndPrintPdf(context, "Liste des élèves", "Liste_Eleves.pdf") {
            PdfReportsGenerator.generateStudentsListPdf(est, stu)
        }
    }

    fun pdfOfficialDocument(student: StudentEntity, kind: String, ministryOverride: String?) {
        val est = establishment.value ?: EstablishmentEntity()
        val stu = students.value
        val disc = disciplines.value
        val gr = grades.value
        val base = "${student.lastName}_${student.firstName}".replace(Regex("\\s+"), "_")
        val fileName = if (kind == "certificate") "Certificat_Scolarite_$base.pdf" else "Fiche_Scolarite_Recto_Verso_$base.pdf"
        generateAndSavePdf(fileName, if (kind == "certificate") "Certificat de scolarité" else "Fiche de scolarité") {
            if (kind == "certificate") {
                OfficialDocumentsPdf.generateCertificatePdf(est, student, ministryOverride)
            } else {
                val annual = SchoolCalculations.computeAnnualResults(stu, disc, gr).find { it.student.id == student.id }
                OfficialDocumentsPdf.generateSchoolRecordPdf(est, student, annual, stu.size, includeHealth = true, ministryOverride = ministryOverride)
            }
        }
    }

    fun shareOfficialDocument(context: Context, student: StudentEntity, kind: String, ministryOverride: String?) {
        val est = establishment.value ?: EstablishmentEntity()
        val stu = students.value
        val disc = disciplines.value
        val gr = grades.value
        val base = "${student.lastName}_${student.firstName}".replace(Regex("\\s+"), "_")
        val fileName = if (kind == "certificate") "Certificat_Scolarite_$base.pdf" else "Fiche_Scolarite_Recto_Verso_$base.pdf"
        val label = if (kind == "certificate") "certificat de scolarité" else "fiche de scolarité"
        val msg = "Bonjour, voici le $label de ${student.firstName} ${student.lastName} — ${est.name}"
        generateAndSharePdf(context, fileName, msg, "Partage $label") {
            if (kind == "certificate") {
                OfficialDocumentsPdf.generateCertificatePdf(est, student, ministryOverride)
            } else {
                val annual = SchoolCalculations.computeAnnualResults(stu, disc, gr).find { it.student.id == student.id }
                OfficialDocumentsPdf.generateSchoolRecordPdf(est, student, annual, stu.size, includeHealth = true, ministryOverride = ministryOverride)
            }
        }
    }

    fun pdfIdCards(selectedStudents: List<StudentEntity>, side: String) {
        val est = establishment.value ?: EstablishmentEntity()
        generateAndSavePdf("Cartes_Identite_$side.pdf", "Cartes scolaires ($side)") {
            IdCardsPdf.generateIdCardsPdf(est, selectedStudents, side)
        }
    }

    fun printIdCards(context: Context, selectedStudents: List<StudentEntity>, side: String) {
        val est = establishment.value ?: EstablishmentEntity()
        generateAndPrintPdf(context, "Cartes d'identité scolaire ($side)", "Cartes_Identite_$side.pdf") {
            IdCardsPdf.generateIdCardsPdf(est, selectedStudents, side)
        }
    }
}
