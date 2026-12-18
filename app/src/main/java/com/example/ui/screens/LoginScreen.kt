package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.SolleGray500
import com.example.ui.theme.SolleGray600
import com.example.ui.theme.SolleGray800
import com.example.ui.theme.SolleGreen600
import com.example.ui.theme.SolleRed50
import com.example.ui.theme.SolleRed200
import com.example.ui.theme.SolleRed700
import com.example.ui.theme.SolleRed800
import com.example.ui.theme.SolleRed900
import com.example.ui.theme.SolleYellow400
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    initialError: String?,
    onActivate: suspend (String) -> String?,
    onOpenPrivacy: () -> Unit,
    onOpenAdmin: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var privacyAccepted by remember { mutableStateOf(false) }
    var errorMsg by remember(initialError) { mutableStateOf(initialError) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(SolleRed700, SolleRed800, SolleRed900),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.kizambo_logo),
                contentDescription = "Logo KIZAMBO SOLLE",
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "SOLLE",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = Color.White,
            )
            Text(
                text = "Gestion scolaire · Burkina Faso",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFFECACA),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .width(120.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
            ) {
                Box(Modifier.weight(1f).height(4.dp).background(Color(0xFFDC2626)))
                Box(Modifier.weight(1f).height(4.dp).background(SolleYellow400))
                Box(Modifier.weight(1f).height(4.dp).background(SolleGreen600))
            }

            Spacer(Modifier.height(22.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Activation de l'application",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SolleGray800,
                    )
                    Text(
                        text = "Collez le code d'activation fourni par l'administrateur KIZAMBO. Une fois validé, l'application fonctionne entièrement hors ligne.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SolleGray600,
                    )

                    OutlinedTextField(
                        value = code,
                        onValueChange = {
                            code = it
                            if (errorMsg != null) errorMsg = null
                        },
                        label = { Text("Code d'activation") },
                        placeholder = { Text("KZ1....") },
                        minLines = 3,
                        maxLines = 5,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_code_input"),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = privacyAccepted,
                            onCheckedChange = { privacyAccepted = it },
                            colors = CheckboxDefaults.colors(checkedColor = SolleRed700),
                            modifier = Modifier.testTag("login_privacy_checkbox"),
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { privacyAccepted = !privacyAccepted },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "J'accepte la ",
                                style = MaterialTheme.typography.bodySmall,
                                color = SolleGray800,
                            )
                            Text(
                                text = "politique de confidentialité",
                                style = MaterialTheme.typography.bodySmall,
                                color = SolleRed700,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable { onOpenPrivacy() }
                                    .padding(vertical = 8.dp)
                                    .testTag("login_privacy_link"),
                            )
                        }
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Surface(
                            color = SolleRed50,
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, SolleRed200),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = SolleRed700, modifier = Modifier.size(18.dp))
                                Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = SolleRed700)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (!privacyAccepted) {
                                errorMsg = "Veuillez accepter la politique de confidentialité pour continuer."
                                return@Button
                            }
                            if (code.isBlank()) {
                                errorMsg = "Veuillez coller votre code d'activation."
                                return@Button
                            }
                            busy = true
                            errorMsg = null
                            scope.launch {
                                val err = onActivate(code)
                                if (err != null) errorMsg = err
                                busy = false
                            }
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = SolleRed700),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("login_activate_button"),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Activer l'application", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(
                            onClick = onOpenPrivacy,
                            modifier = Modifier.testTag("login_privacy_button"),
                        ) {
                            Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(16.dp), tint = SolleGray600)
                            Spacer(Modifier.width(4.dp))
                            Text("Confidentialité", color = SolleGray600, style = MaterialTheme.typography.labelLarge)
                        }
                        TextButton(
                            onClick = onOpenAdmin,
                            modifier = Modifier.testTag("login_admin_button"),
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp), tint = SolleGray600)
                            Spacer(Modifier.width(4.dp))
                            Text("Administrateur", color = SolleGray600, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Toutes les données restent strictement stockées sur votre appareil.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFECACA),
                textAlign = TextAlign.Center,
            )
        }
    }
}
