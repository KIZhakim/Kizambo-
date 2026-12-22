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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.db.AttendanceEntity
import com.example.data.db.StudentEntity
import com.example.data.db.newUid
import com.example.domain.SchoolCalculations
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ScreenHeaderCard
import com.example.ui.components.SolleCard
import com.example.ui.components.TrimesterSelectorRow
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleGreen700
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleYellow50
import com.example.ui.theme.SolleYellow600

private data class DailyDraft(
    val status: String = "present",
    val justified: Boolean = false,
    val reason: String = "",
)

@Composable
fun AttendanceDailyScreen(
    students: List<StudentEntity>,
    attendances: List<AttendanceEntity>,
    onSave: (String, String, List<AttendanceEntity>, (String?) -> Unit) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val sorted = remember(students) { SchoolCalculations.sortStudents(students) }
    var date by remember { mutableStateOf(SchoolCalculations.todayIso()) }
    var period by remember { mutableStateOf("morning") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val drafts = remember { mutableStateMapOf<String, DailyDraft>() }
    var hasUnsavedChanges by remember { mutableStateOf(false) }
    var syncNonce by remember { mutableIntStateOf(0) }
    var loadedContextKey by remember { mutableStateOf<Triple<String, String, Int>?>(null) }
    var pendingPeriodSwitch by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(date, period, attendances, sorted, syncNonce) {
        val currentKey = Triple(date, period, syncNonce)
        val existing = attendances.filter { it.date == date && it.period == period }.associateBy { it.studentId }
        if (loadedContextKey != currentKey) {
            drafts.clear()
            sorted.forEach { s ->
                val rec = existing[s.id]
                drafts[s.id] = if (rec != null) {
                    DailyDraft(rec.status, rec.justified, rec.reason.orEmpty())
                } else {
                    DailyDraft("present", false, "")
                }
            }
            loadedContextKey = currentKey
            hasUnsavedChanges = false
        } else {
            val activeIds = sorted.map { it.id }.toSet()
            drafts.keys.retainAll(activeIds)
            sorted.forEach { s ->
                if (s.id !in drafts) {
                    val rec = existing[s.id]
                    drafts[s.id] = if (rec != null) {
                        DailyDraft(rec.status, rec.justified, rec.reason.orEmpty())
                    } else {
                        DailyDraft("present", false, "")
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.EventAvailable,
                title = "Appel du jour",
                subtitle = "${sorted.size} élève(s)  •  ${if (period == "morning") "Matin" else "Après-midi"}",
                gradientColors = listOf(SolleGreen600, SolleGreen700),
            )
        }

        item {
            SolleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date (AAAA-MM-JJ)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("att_date_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("morning" to "Matin", "afternoon" to "Après-midi").forEach { (pKey, label) ->
                            val selected = period == pKey
                            Button(
                                onClick = {
                                    if (pKey != period) {
                                        if (hasUnsavedChanges) pendingPeriodSwitch = pKey
                                        else period = pKey
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("att_period_$pKey"),
                            ) { Text(label, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                sorted.forEach { drafts[it.id] = DailyDraft("present", false, "") }
                                hasUnsavedChanges = true
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("att_all_present_btn"),
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = SolleGreen600)
                            Spacer(Modifier.width(6.dp))
                            Text("Tous présents")
                        }
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                errorMsg = null
                                val list = sorted.map { st ->
                                    val d = drafts[st.id] ?: DailyDraft()
                                    AttendanceEntity(
                                        id = newUid(),
                                        studentId = st.id,
                                        date = date.trim(),
                                        period = period,
                                        status = d.status,
                                        justified = d.status == "absent" && d.justified,
                                        reason = if (d.status != "present") d.reason.ifBlank { null } else null,
                                    )
                                }
                                onSave(date.trim(), period, list) { err ->
                                    if (err == null) {
                                        hasUnsavedChanges = false
                                        syncNonce++
                                    } else {
                                        errorMsg = err
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SolleGreen600, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("att_save_btn"),
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (hasUnsavedChanges) "Enregistrer *" else "Enregistrer", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (hasUnsavedChanges) {
                        Text(
                            "Modifications non enregistrées",
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (!errorMsg.isNullOrBlank()) {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        items(sorted, key = { it.id }) { st ->
            val draft = drafts[st.id] ?: DailyDraft()
            SolleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = SchoolCalculations.formatStudentName(st),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (st.sex == "F") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        val statuses = listOf(
                            Triple("present", "Présent", SolleGreen600),
                            Triple("absent", "Absent", SolleRed700),
                            Triple("late", "Retard", SolleYellow600),
                        )
                        statuses.forEach { (key, lbl, activeColor) ->
                            val selected = draft.status == key
                            Button(
                                onClick = {
                                    drafts[st.id] = draft.copy(status = key)
                                    hasUnsavedChanges = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) activeColor else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text(lbl, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                        }
                    }
                    if (draft.status == "absent") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = draft.justified,
                                onCheckedChange = {
                                    drafts[st.id] = draft.copy(justified = it)
                                    hasUnsavedChanges = true
                                },
                            )
                            Text("Absence justifiée", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (draft.status != "present") {
                        OutlinedTextField(
                            value = draft.reason,
                            onValueChange = {
                                drafts[st.id] = draft.copy(reason = it)
                                hasUnsavedChanges = true
                            },
                            label = { Text("Motif (optionnel)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    pendingPeriodSwitch?.let { nextPeriod ->
        ConfirmActionDialog(
            title = "Modifications non enregistrées",
            message = "Vous avez des modifications d'appel non enregistrées pour ${if (period == "morning") "le matin" else "l'après-midi"}. Continuer sans enregistrer ?",
            confirmLabel = "Changer",
            onConfirm = {
                period = nextPeriod
                hasUnsavedChanges = false
                pendingPeriodSwitch = null
            },
            onDismiss = { pendingPeriodSwitch = null },
        )
    }
}

@Composable
fun AttendanceSummaryScreen(
    students: List<StudentEntity>,
    attendances: List<AttendanceEntity>,
) {
    val sorted = remember(students) { SchoolCalculations.sortStudents(students) }
    var trimesterFilter by remember { mutableIntStateOf(0) } // 0 = Année entière, 1..3 = Trimestre

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.EventBusy,
                title = "Bilan des présences",
                subtitle = if (trimesterFilter == 0) "Cumul de l'année scolaire" else "Trimestre $trimesterFilter",
                gradientColors = listOf(SolleGreen600, SolleGreen700),
            )
        }

        item {
            TrimesterSelectorRow(
                selectedTrimester = trimesterFilter,
                onSelect = { trimesterFilter = it },
                includeAnnual = true,
            )
        }

        if (sorted.isEmpty()) {
            item {
                SolleCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Aucun élève inscrit.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }
        } else {
            items(sorted, key = { it.id }) { st ->
                val totals = SchoolCalculations.computeAttendanceTotals(
                    attendances,
                    st.id,
                    trimester = trimesterFilter.takeIf { it in 1..3 },
                )
                SolleCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = SchoolCalculations.formatStudentName(st),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (st.sex == "F") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Justifiées : ${totals.justifiedAbsences}  •  Non justifiées : ${totals.unjustifiedAbsences}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = if (totals.totalAbsences > 0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "${totals.totalAbsences} Abs.",
                                    color = if (totals.totalAbsences > 0) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Surface(
                                color = SolleYellow50,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "${totals.late} Ret.",
                                    color = SolleYellow600,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

