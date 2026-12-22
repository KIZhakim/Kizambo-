package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.SolleCard
import com.example.ui.theme.SolleRed600
import com.example.ui.theme.SolleRed800

private data class PrivacySection(
    val icon: ImageVector,
    val title: String,
    val body: String,
)

private val PRIVACY_SECTIONS = listOf(
    PrivacySection(
        Icons.Default.Storage,
        "1. Données traitées",
        "Pour chaque élève : nom, prénom, matricule, sexe, date de naissance, photo, notes, absences et sanctions disciplinaires. Pour l'établissement : nom, localisation, coordonnées et informations des documents officiels. Ces données concernent en majorité des mineurs ; les informations disciplinaires et de santé éventuelles sont des données sensibles.",
    ),
    PrivacySection(
        Icons.Default.Visibility,
        "2. Finalités",
        "Les données servent uniquement à la gestion de l'école : suivi des élèves, bulletins, moyennes, classements, certificats et cartes scolaires. Elles ne sont ni vendues ni utilisées pour de la prospection.",
    ),
    PrivacySection(
        Icons.Default.Storage,
        "3. Où sont les données ?",
        "Les données sont enregistrées uniquement sur l'appareil de l'établissement (stockage local de l'application). Elles ne sont envoyées sur aucun serveur par KIZAMBO. Un transfert n'a lieu que si vous partagez vous-même un fichier (PDF, Excel, sauvegarde, WhatsApp).",
    ),
    PrivacySection(
        Icons.Default.Shield,
        "4. Accès",
        "L'application s'active avec un code d'activation délivré par l'administrateur KIZAMBO. Les documents officiels sont protégés par un code supplémentaire. Le directeur de l'établissement est responsable du traitement et doit limiter l'accès à l'appareil aux personnes habilitées.",
    ),
    PrivacySection(
        Icons.Default.Lock,
        "5. Sécurité et sauvegardes",
        "Toute donnée est contrôlée avant enregistrement. Des copies internes quotidiennes protègent contre les erreurs de manipulation ; elles ne protègent pas contre la perte de l'appareil. Faites régulièrement une sauvegarde chiffrée (mot de passe) et conservez-la en lieu sûr. En cas de violation de données, le responsable doit la notifier à l'autorité de protection des données dans les 48 heures.",
    ),
    PrivacySection(
        Icons.Default.VerifiedUser,
        "6. Vos droits",
        "Toute personne (ou son parent / représentant légal pour un mineur) peut demander l'accès, la rectification, la suppression ou la portabilité de ses données, et s'opposer à leur traitement pour motif légitime. La demande est adressée à la direction de l'établissement, qui répond dans un délai maximum de deux mois.",
    ),
    PrivacySection(
        Icons.Default.Visibility,
        "7. Conservation",
        "Les données sont conservées pendant la durée nécessaire à la scolarité et aux obligations d'archivage de l'établissement, puis supprimées ou anonymisées. La fonction de réinitialisation efface toutes les données de l'appareil.",
    ),
    PrivacySection(
        Icons.Default.Shield,
        "8. Cadre légal et contact",
        "Ce traitement est encadré par la loi n°037-2026/ALP du 3 août 2026 relative à la protection des données à caractère personnel. Pour toute question ou réclamation, contactez la direction de l'établissement ou l'autorité de contrôle compétente.",
    ),
)

@Composable
fun PrivacyScreen(
    embedded: Boolean,
    onBack: (() -> Unit)? = null,
) {
    if (!embedded && onBack != null) {
        BackHandler(onBack = onBack)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (!embedded) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!embedded && onBack != null) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("privacy_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retour")
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(SolleRed600, SolleRed800))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Politique de confidentialité",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "Mise à jour : 14 décembre 2026",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(4.dp))

            PRIVACY_SECTIONS.forEach { sec ->
                SolleCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.errorContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(sec.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                sec.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                sec.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (embedded && onBack != null) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("privacy_embedded_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retour au tableau de bord")
                    }
                }
            }
        }
    }
}
