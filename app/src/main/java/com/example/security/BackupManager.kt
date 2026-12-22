package com.example.security

import android.content.Context
import androidx.room.withTransaction
import com.example.data.db.AttendanceEntity
import com.example.data.db.DisciplineEntity
import com.example.data.db.EstablishmentEntity
import com.example.data.db.GradeEntity
import com.example.data.db.MedicalRecord
import com.example.data.db.SnapshotEntity
import com.example.data.db.SolleDatabase
import com.example.data.db.StudentEntity
import com.example.data.db.newUid
import com.example.data.media.ImageFileStore
import com.example.domain.Validation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class ParsedBackupData(
    val version: Int,
    val exportedAt: String?,
    val establishment: EstablishmentEntity?,
    val disciplines: List<DisciplineEntity>,
    val students: List<StudentEntity>,
    val grades: List<GradeEntity>,
    val attendances: List<AttendanceEntity>,
)

class BackupManager(
    private val appContext: Context,
    private val db: SolleDatabase,
) {
    companion object {
        const val BACKUP_VERSION = 3
        const val MAX_BACKUP_BYTES = 150 * 1024 * 1024
        private const val SNAPSHOT_KEEP = 7
        private const val PBKDF2_ITERATIONS = 310_000
    }

    suspend fun collectBackupJson(includeHealth: Boolean): String = withContext(Dispatchers.IO) {
        val est = db.establishmentDao().getEstablishmentOnce()
        val disciplines = db.disciplineDao().getAllOnce()
        val students = db.studentDao().getAllOnce()
        val grades = db.gradeDao().getAllOnce()
        val attendances = db.attendanceDao().getAllOnce()

        JSONObject().apply {
            put("version", BACKUP_VERSION)
            put("exported_at", Instant.now().toString())
            put("establishment", est?.let { establishmentToJson(it) } ?: JSONObject.NULL)
            put("disciplines", JSONArray().apply { disciplines.forEach { put(disciplineToJson(it)) } })
            put(
                "students",
                JSONArray().apply {
                    students.forEach { s ->
                        put(studentToJson(if (includeHealth) s else s.copy(medical = null)))
                    }
                },
            )
            put("grades", JSONArray().apply { grades.forEach { put(gradeToJson(it)) } })
            put("attendances", JSONArray().apply { attendances.forEach { put(attendanceToJson(it)) } })
        }.toString()
    }

    fun isEncryptedBackup(text: String): Boolean = try {
        val env = JSONObject(text)
        env.optString("format") == "KIZAMBO-BACKUP" && env.optBoolean("encrypted", false)
    } catch (_: Exception) {
        false
    }

    suspend fun encryptBackup(json: String, passphrase: String): String = withContext(Dispatchers.Default) {
        require(passphrase.length >= 8) { "Le mot de passe doit contenir au moins 8 caractères." }
        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt, PBKDF2_ITERATIONS)
        val packed = gzip(json.toByteArray(StandardCharsets.UTF_8))

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(packed)

        val encoder = Base64.getEncoder()
        JSONObject().apply {
            put("format", "KIZAMBO-BACKUP")
            put("version", 1)
            put("encrypted", true)
            put("kdf", "PBKDF2-SHA256")
            put("iterations", PBKDF2_ITERATIONS)
            put("cipher", "AES-256-GCM")
            put("salt", encoder.encodeToString(salt))
            put("iv", encoder.encodeToString(iv))
            put("data", encoder.encodeToString(encrypted))
        }.toString()
    }

    private suspend fun decryptBackup(text: String, passphrase: String): String = withContext(Dispatchers.Default) {
        val env = JSONObject(text)
        val saltB64 = optStr(env, "salt")
        val ivB64 = optStr(env, "iv")
        val dataB64 = optStr(env, "data")
        val iterations = env.optInt("iterations", -1)
        if (saltB64 == null || ivB64 == null || dataB64 == null || iterations !in 100_000..5_000_000) {
            throw IllegalArgumentException("Fichier chiffré invalide.")
        }
        try {
            val decoder = Base64.getDecoder()
            val key = deriveAesKey(passphrase, decoder.decode(saltB64), iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, decoder.decode(ivB64)))
            val plainGz = cipher.doFinal(decoder.decode(dataB64))
            String(gunzip(plainGz), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            throw IllegalArgumentException("Mot de passe incorrect ou fichier endommagé.")
        }
    }

    suspend fun parseBackup(text: String, passphrase: String? = null): ParsedBackupData = withContext(Dispatchers.Default) {
        val jsonText = if (isEncryptedBackup(text)) {
            if (passphrase.isNullOrEmpty()) {
                throw IllegalArgumentException("Ce fichier est chiffré : saisissez son mot de passe.")
            }
            decryptBackup(text, passphrase)
        } else {
            text
        }

        val root = try {
            JSONObject(jsonText)
        } catch (_: Exception) {
            throw IllegalArgumentException("Fichier de sauvegarde illisible.")
        }

        val version = root.optInt("version", BACKUP_VERSION)
        val exportedAt = optStr(root, "exported_at")

        val estObj = if (!root.isNull("establishment")) root.optJSONObject("establishment") else null
        val establishment = estObj?.let { jsonToEstablishment(it) }

        val discArray = root.optJSONArray("disciplines")
            ?: throw IllegalArgumentException("Fichier de sauvegarde invalide : disciplines manquantes")
        require(discArray.length() <= 500) { "Trop de disciplines dans la sauvegarde" }
        val disciplines = buildList {
            for (i in 0 until discArray.length()) {
                val item = discArray.optJSONObject(i) ?: continue
                add(jsonToDiscipline(item))
            }
        }

        val stuArray = root.optJSONArray("students")
            ?: throw IllegalArgumentException("Fichier de sauvegarde invalide : élèves manquants")
        require(stuArray.length() <= 5_000) { "Trop d'élèves dans la sauvegarde" }
        val students = buildList {
            for (i in 0 until stuArray.length()) {
                val item = stuArray.optJSONObject(i) ?: continue
                add(jsonToStudent(item))
            }
        }

        val gradeArray = root.optJSONArray("grades") ?: JSONArray()
        require(gradeArray.length() <= 100_000) { "Trop de notes dans la sauvegarde" }
        val grades = buildList {
            for (i in 0 until gradeArray.length()) {
                val item = gradeArray.optJSONObject(i) ?: continue
                add(jsonToGrade(item))
            }
        }

        val attArray = root.optJSONArray("attendances") ?: JSONArray()
        require(attArray.length() <= 500_000) { "Trop de présences dans la sauvegarde" }
        val attendances = buildList {
            for (i in 0 until attArray.length()) {
                val item = attArray.optJSONObject(i) ?: continue
                add(jsonToAttendance(item))
            }
        }

        ParsedBackupData(
            version = version,
            exportedAt = exportedAt,
            establishment = establishment,
            disciplines = disciplines,
            students = students,
            grades = grades,
            attendances = attendances,
        )
    }

    suspend fun restoreBackup(data: ParsedBackupData) = withContext(Dispatchers.IO) {
        createSnapshot("before-restore")

        val oldRefs = buildSet {
            db.establishmentDao().getEstablishmentOnce()?.let { e ->
                e.logoUrl?.let(::add)
                e.signatureUrl?.let(::add)
            }
            db.studentDao().getAllOnce().forEach { s ->
                s.photoUrl?.let(::add)
            }
        }

        val discMap = mutableMapOf<String, String>()
        val stuMap = mutableMapOf<String, String>()

        val newDisciplines = data.disciplines.map { d ->
            val newId = newUid()
            if (d.id.isNotBlank()) discMap[d.id] = newId
            Validation.sanitizeDiscipline(d.copy(id = newId))
        }
        val newStudents = data.students.map { s ->
            val newId = newUid()
            if (s.id.isNotBlank()) stuMap[s.id] = newId
            val localPhoto = ImageFileStore.materializeToLocalFile(appContext, s.photoUrl)
            Validation.sanitizeStudent(s.copy(id = newId, photoUrl = localPhoto))
        }
        val newGrades = data.grades.mapNotNull { g ->
            val sid = stuMap[g.studentId] ?: return@mapNotNull null
            val did = discMap[g.disciplineId] ?: return@mapNotNull null
            Validation.sanitizeGrade(g.copy(id = newUid(), studentId = sid, disciplineId = did))
        }
        val newAttendances = data.attendances.mapNotNull { a ->
            val sid = stuMap[a.studentId] ?: return@mapNotNull null
            Validation.sanitizeAttendance(a.copy(id = newUid(), studentId = sid))
        }
        val newEst = data.establishment?.let {
            val localLogo = ImageFileStore.materializeToLocalFile(appContext, it.logoUrl)
            val localSig = ImageFileStore.materializeToLocalFile(appContext, it.signatureUrl)
            Validation.sanitizeEstablishment(
                it.copy(
                    id = it.id.ifBlank { newUid() },
                    logoUrl = localLogo,
                    signatureUrl = localSig,
                ),
            )
        }

        db.withTransaction {
            db.gradeDao().clear()
            db.attendanceDao().clear()
            db.studentDao().clear()
            db.disciplineDao().clear()
            db.establishmentDao().clear()
            if (newEst != null) db.establishmentDao().upsert(newEst)
            if (newDisciplines.isNotEmpty()) db.disciplineDao().insertAll(newDisciplines)
            if (newStudents.isNotEmpty()) db.studentDao().insertAll(newStudents)
            if (newGrades.isNotEmpty()) db.gradeDao().insertAll(newGrades)
            if (newAttendances.isNotEmpty()) db.attendanceDao().insertAll(newAttendances)
        }

        val keptRefs = buildSet {
            newEst?.logoUrl?.let(::add)
            newEst?.signatureUrl?.let(::add)
            newStudents.forEach { it.photoUrl?.let(::add) }
        }
        oldRefs.filter { it !in keptRefs }.forEach { ImageFileStore.deleteIfLocal(appContext, it) }
    }

    suspend fun createSnapshot(reason: String) = withContext(Dispatchers.IO) {
        val count = db.studentDao().countOnce()
        if (count == 0 && reason != "manual") return@withContext
        val json = collectBackupJson(includeHealth = true)
        val compressed = gzip(json.toByteArray(StandardCharsets.UTF_8))
        db.snapshotDao().insert(
            SnapshotEntity(
                id = newUid(),
                createdAt = Instant.now().toString(),
                reason = reason,
                studentsCount = count,
                data = compressed,
            ),
        )
        val all = db.snapshotDao().getAllAscOnce()
        val extraCount = (all.size - SNAPSHOT_KEEP).coerceAtLeast(0)
        if (extraCount > 0) {
            db.snapshotDao().deleteByIds(all.take(extraCount).map { it.id })
        }
    }

    suspend fun autoSnapshotIfDue() = withContext(Dispatchers.IO) {
        try {
            val latest = db.snapshotDao().getLatestOnce()
            if (latest != null) {
                val createdMs = Instant.parse(latest.createdAt).toEpochMilli()
                if (System.currentTimeMillis() - createdMs < 86_400_000L) return@withContext
            }
            createSnapshot("auto")
        } catch (_: Exception) {
            // Never block startup on snapshot creation
        }
    }

    suspend fun restoreSnapshot(id: String) = withContext(Dispatchers.IO) {
        val snap = db.snapshotDao().getByIdOnce(id) ?: throw IllegalArgumentException("Copie introuvable.")
        val json = String(gunzip(snap.data), StandardCharsets.UTF_8)
        val data = parseBackup(json)
        restoreBackup(data)
    }

    suspend fun exportSnapshotJson(id: String): String = withContext(Dispatchers.IO) {
        val snap = db.snapshotDao().getByIdOnce(id) ?: throw IllegalArgumentException("Copie introuvable.")
        String(gunzip(snap.data), StandardCharsets.UTF_8)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        val secret = factory.generateSecret(spec)
        return SecretKeySpec(secret.encoded, "AES")
    }

    private fun gzip(bytes: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { it.write(bytes) }
        return baos.toByteArray()
    }

    private fun gunzip(bytes: ByteArray): ByteArray {
        GZIPInputStream(ByteArrayInputStream(bytes)).use { return it.readBytes() }
    }

    private fun optStr(obj: JSONObject, key: String): String? =
        if (!obj.has(key) || obj.isNull(key)) null else obj.optString(key).takeIf { it.isNotEmpty() }

    private fun optStrExact(obj: JSONObject, key: String): String =
        if (!obj.has(key) || obj.isNull(key)) "" else obj.optString(key, "")

    private fun establishmentToJson(e: EstablishmentEntity) = JSONObject().apply {
        put("id", e.id)
        put("name", e.name)
        put("logo_url", ImageFileStore.toDataUrl(appContext, e.logoUrl) ?: JSONObject.NULL)
        put("address", e.address ?: JSONObject.NULL)
        put("phone", e.phone ?: JSONObject.NULL)
        put("school_year", e.schoolYear)
        put("class_name", e.className ?: JSONObject.NULL)
        put("teacher_name", e.teacherName ?: JSONObject.NULL)
        put("director_name", e.directorName ?: JSONObject.NULL)
        put("motto", e.motto ?: JSONObject.NULL)
        put("ministry", e.ministry ?: JSONObject.NULL)
        put("region", e.region ?: JSONObject.NULL)
        put("regional_direction", e.regionalDirection ?: JSONObject.NULL)
        put("provincial_direction", e.provincialDirection ?: JSONObject.NULL)
        put("province", e.province ?: JSONObject.NULL)
        put("ceb", e.ceb ?: JSONObject.NULL)
        put("signature_city", e.signatureCity ?: JSONObject.NULL)
        put("signature_url", ImageFileStore.toDataUrl(appContext, e.signatureUrl) ?: JSONObject.NULL)
        put("health_enabled", e.healthEnabled)
    }

    private fun jsonToEstablishment(obj: JSONObject): EstablishmentEntity = Validation.sanitizeEstablishment(
        EstablishmentEntity(
            id = optStr(obj, "id") ?: newUid(),
            name = optStr(obj, "name") ?: "Mon Établissement",
            logoUrl = optStr(obj, "logo_url"),
            address = optStr(obj, "address"),
            phone = optStr(obj, "phone"),
            schoolYear = optStr(obj, "school_year") ?: "2025-2026",
            className = optStr(obj, "class_name"),
            teacherName = optStr(obj, "teacher_name"),
            directorName = optStr(obj, "director_name"),
            motto = optStr(obj, "motto"),
            ministry = optStr(obj, "ministry")
                ?: "MINISTERE DE L’ENSEIGNEMENT DE BASE, DE L’ALPHABETISATION ET DE LA PROMOTION DES LANGUES NATIONALES",
            region = optStr(obj, "region"),
            regionalDirection = optStr(obj, "regional_direction"),
            provincialDirection = optStr(obj, "provincial_direction"),
            province = optStr(obj, "province"),
            ceb = optStr(obj, "ceb"),
            signatureCity = optStr(obj, "signature_city"),
            signatureUrl = optStr(obj, "signature_url"),
            healthEnabled = obj.optBoolean("health_enabled", false),
        ),
    )

    private fun disciplineToJson(d: DisciplineEntity) = JSONObject().apply {
        put("id", d.id)
        put("name", d.name)
        put("coefficient", d.coefficient)
        put("display_order", d.displayOrder)
    }

    private fun jsonToDiscipline(obj: JSONObject): DisciplineEntity = Validation.sanitizeDiscipline(
        DisciplineEntity(
            id = optStr(obj, "id") ?: newUid(),
            name = optStr(obj, "name") ?: throw IllegalArgumentException("Discipline sans nom"),
            coefficient = obj.optInt("coefficient", 1),
            displayOrder = obj.optInt("display_order", 0),
        ),
    )

    private fun studentToJson(s: StudentEntity) = JSONObject().apply {
        put("id", s.id)
        put("first_name", s.firstName)
        put("last_name", s.lastName)
        put("matricule", s.matricule ?: JSONObject.NULL)
        put("sex", s.sex ?: JSONObject.NULL)
        put("birth_date", s.birthDate ?: JSONObject.NULL)
        put("order_number", s.orderNumber ?: JSONObject.NULL)
        put("birth_place", s.birthPlace ?: JSONObject.NULL)
        put("observation", s.observation ?: JSONObject.NULL)
        put("photo_url", ImageFileStore.toDataUrl(appContext, s.photoUrl) ?: JSONObject.NULL)
        put("father_name", s.fatherName ?: JSONObject.NULL)
        put("mother_name", s.motherName ?: JSONObject.NULL)
        put("father_profession", s.fatherProfession ?: JSONObject.NULL)
        put("mother_profession", s.motherProfession ?: JSONObject.NULL)
        put("home_address", s.homeAddress ?: JSONObject.NULL)
        put("religion", s.religion ?: JSONObject.NULL)
        put("guardian_name", s.guardianName ?: JSONObject.NULL)
        put("guardian_address", s.guardianAddress ?: JSONObject.NULL)
        put("entry_date", s.entryDate ?: JSONObject.NULL)
        put("from_school", s.fromSchool ?: JSONObject.NULL)
        put("exit_date", s.exitDate ?: JSONObject.NULL)
        put("to_school", s.toSchool ?: JSONObject.NULL)
        put("departure_reason", s.departureReason ?: JSONObject.NULL)
        put("diplomas", s.diplomas ?: JSONObject.NULL)
        put("director_observations", s.directorObservations ?: JSONObject.NULL)
        put("repeating", s.repeating)
        put("medical", s.medical?.let { medicalToJson(it) } ?: JSONObject.NULL)
    }

    private fun jsonToStudent(obj: JSONObject): StudentEntity {
        val medObj = if (!obj.isNull("medical")) obj.optJSONObject("medical") else null
        val orderNum = if (!obj.has("order_number") || obj.isNull("order_number")) null else obj.optInt("order_number")
        return Validation.sanitizeStudent(
            StudentEntity(
                id = optStr(obj, "id") ?: newUid(),
                firstName = optStr(obj, "first_name") ?: throw IllegalArgumentException("Prénom manquant"),
                lastName = optStr(obj, "last_name") ?: throw IllegalArgumentException("Nom manquant"),
                matricule = optStr(obj, "matricule"),
                sex = optStr(obj, "sex"),
                birthDate = optStr(obj, "birth_date"),
                orderNumber = orderNum,
                birthPlace = optStr(obj, "birth_place"),
                observation = optStr(obj, "observation"),
                photoUrl = optStr(obj, "photo_url"),
                fatherName = optStr(obj, "father_name"),
                motherName = optStr(obj, "mother_name"),
                fatherProfession = optStr(obj, "father_profession"),
                motherProfession = optStr(obj, "mother_profession"),
                homeAddress = optStr(obj, "home_address"),
                religion = optStr(obj, "religion"),
                guardianName = optStr(obj, "guardian_name"),
                guardianAddress = optStr(obj, "guardian_address"),
                entryDate = optStr(obj, "entry_date"),
                fromSchool = optStr(obj, "from_school"),
                exitDate = optStr(obj, "exit_date"),
                toSchool = optStr(obj, "to_school"),
                departureReason = optStr(obj, "departure_reason"),
                diplomas = optStr(obj, "diplomas"),
                directorObservations = optStr(obj, "director_observations"),
                repeating = obj.optBoolean("repeating", false),
                medical = medObj?.let { jsonToMedical(it) },
            ),
        )
    }

    private fun medicalToJson(m: MedicalRecord) = JSONObject().apply {
        put("physical_exam", m.physicalExam)
        put("physical_observations", m.physicalObservations)
        put("family_history", m.familyHistory)
        put("personal_medical", m.personalMedical)
        put("vaccinations", m.vaccinations)
        put("surgical_history", m.surgicalHistory)
        put("clinical_constants", m.clinicalConstants)
    }

    private fun jsonToMedical(obj: JSONObject): MedicalRecord = MedicalRecord(
        physicalExam = optStrExact(obj, "physical_exam"),
        physicalObservations = optStrExact(obj, "physical_observations"),
        familyHistory = optStrExact(obj, "family_history"),
        personalMedical = optStrExact(obj, "personal_medical"),
        vaccinations = optStrExact(obj, "vaccinations"),
        surgicalHistory = optStrExact(obj, "surgical_history"),
        clinicalConstants = optStrExact(obj, "clinical_constants"),
    )

    private fun gradeToJson(g: GradeEntity) = JSONObject().apply {
        put("id", g.id)
        put("student_id", g.studentId)
        put("discipline_id", g.disciplineId)
        put("trimester", g.trimester)
        put("note", g.note)
    }

    private fun jsonToGrade(obj: JSONObject): GradeEntity = GradeEntity(
        id = optStr(obj, "id") ?: newUid(),
        studentId = optStr(obj, "student_id") ?: "",
        disciplineId = optStr(obj, "discipline_id") ?: "",
        trimester = obj.optInt("trimester", 1),
        note = obj.optDouble("note", 0.0),
    )

    private fun attendanceToJson(a: AttendanceEntity) = JSONObject().apply {
        put("id", a.id)
        put("student_id", a.studentId)
        put("date", a.date)
        put("period", a.period)
        put("status", a.status)
        put("justified", a.justified)
        put("reason", a.reason ?: JSONObject.NULL)
    }

    private fun jsonToAttendance(obj: JSONObject): AttendanceEntity = AttendanceEntity(
        id = optStr(obj, "id") ?: newUid(),
        studentId = optStr(obj, "student_id") ?: "",
        date = optStr(obj, "date") ?: "",
        period = optStr(obj, "period") ?: "morning",
        status = optStr(obj, "status") ?: "present",
        justified = obj.optBoolean("justified", false),
        reason = optStr(obj, "reason"),
    )
}
