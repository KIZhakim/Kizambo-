package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.DisciplineEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ScreenHeaderCard
import com.example.ui.components.SolleCard
import com.example.ui.theme.SolleBlue600
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleYellow500
import com.example.ui.theme.SolleYellow600

@Composable
fun DisciplinesScreen(
    disciplines: List<DisciplineEntity>,
    onAdd: (String, Int, Int, (String?) -> Unit) -> Unit,
    onUpdate: (DisciplineEntity, (String?) -> Unit) -> Unit,
    onDelete: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var coefficientText by remember { mutableStateOf("1") }
    var orderText by remember(disciplines.size) { mutableStateOf((disciplines.size + 1).toString()) }
    var formError by remember { mutableStateOf<String?>(null) }

    var editing by remember { mutableStateOf<DisciplineEntity?>(null) }
    var deleting by remember { mutableStateOf<DisciplineEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeaderCard(
                icon = Icons.Default.Book,
                title = "Disciplines scolaires",
                subtitle = "${disciplines.size} discipline(s) • Total coefficients : ${disciplines.sumOf { it.coefficient }}",
                gradientColors = listOf(SolleYellow500, SolleYellow600),
            )
        }

        item {
            SolleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ajouter une discipline", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nom de la discipline *") },
                        placeholder = { Text("Ex : Mathématiques, Rédaction...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("disc_name_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = coefficientText,
                            onValueChange = { coefficientText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Coefficient") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("disc_coef_input"),
                        )
                        OutlinedTextField(
                            value = orderText,
                            onValueChange = { orderText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Ordre d'affichage") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("disc_order_input"),
                        )
                    }
                    if (!formError.isNullOrBlank()) {
                        Surface(color = SolleRed50, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(formError!!, color = SolleRed700, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                    Button(
                        onClick = {
                            formError = null
                            val coef = coefficientText.toIntOrNull() ?: 1
                            val ord = orderText.toIntOrNull() ?: (disciplines.size + 1)
                            onAdd(name, coef, ord) { err ->
                                if (err != null) {
                                    formError = err
                                } else {
                                    name = ""
                                    coefficientText = "1"
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("disc_add_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ajouter la discipline", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (disciplines.isEmpty()) {
            item {
                SolleCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Default.Book, contentDescription = null, tint = SolleGray500, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Aucune discipline configurée.", color = SolleGray500)
                    }
                }
            }
        } else {
            items(disciplines, key = { it.id }) { disc ->
                SolleCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(disc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Coefficient : ${disc.coefficient}  •  Ordre : ${disc.displayOrder}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { editing = disc },
                                modifier = Modifier.testTag("disc_edit_${disc.id}"),
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Modifier ${disc.name}", tint = SolleBlue600)
                            }
                            IconButton(
                                onClick = { deleting = disc },
                                modifier = Modifier.testTag("disc_delete_${disc.id}"),
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Supprimer ${disc.name}", tint = SolleRed700)
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { disc ->
        var editName by remember(disc) { mutableStateOf(disc.name) }
        var editCoef by remember(disc) { mutableStateOf(disc.coefficient.toString()) }
        var editOrder by remember(disc) { mutableStateOf(disc.displayOrder.toString()) }
        var editErr by remember(disc) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Modifier la discipline", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Nom") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editCoef,
                        onValueChange = { editCoef = it.filter { c -> c.isDigit() } },
                        label = { Text("Coefficient") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editOrder,
                        onValueChange = { editOrder = it.filter { c -> c.isDigit() } },
                        label = { Text("Ordre d'affichage") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!editErr.isNullOrBlank()) {
                        Text(editErr!!, color = SolleRed700, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = disc.copy(
                            name = editName,
                            coefficient = editCoef.toIntOrNull() ?: disc.coefficient,
                            displayOrder = editOrder.toIntOrNull() ?: disc.displayOrder,
                        )
                        onUpdate(updated) { err ->
                            if (err != null) editErr = err else editing = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { editing = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Annuler") }
            },
        )
    }

    deleting?.let { disc ->
        ConfirmActionDialog(
            title = "Supprimer la discipline",
            message = "Supprimer « ${disc.name} » supprimera également toutes les notes associées à cette matière. Continuer ?",
            confirmLabel = "Supprimer",
            onConfirm = {
                onDelete(disc.id)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}
