package com.sitecheck.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sitecheck.data.model.Formulaires
import com.sitecheck.viewmodel.InspectionViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun libelleStatut(statut: String): String = when (statut) {
    "BROUILLON" -> "Brouillon"
    "EN_ATTENTE" -> "En attente d'envoi"
    "SYNCHRONISEE" -> "Synchronisée"
    "ERREUR" -> "Erreur de synchronisation"
    else -> statut
}

@Composable
fun HistoryScreen(
    vm: InspectionViewModel,
    onReprendre: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val inspections by vm.historique.collectAsState(initial = emptyList())
    val format = remember { SimpleDateFormat("d MMM yyyy, HH:mm", Locale.CANADA_FRENCH) }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("Historique", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { vm.synchroniser() },
            enabled = !vm.synchroEnCours,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Synchroniser") }
        if (vm.synchroMessage.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(vm.synchroMessage, style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(16.dp))

        if (inspections.isEmpty()) {
            Text("Aucune inspection enregistrée")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(inspections, key = { it.uuid }) { i ->
                val formulaire = Formulaires.modeleParId(i.templateId)?.nom ?: "Formulaire ${i.templateId}"
                val site = Formulaires.siteParId(i.siteId)?.nom ?: "Site ${i.siteId}"
                val brouillon = i.statutSync == "BROUILLON"
                Card(
                    onClick = { onReprendre(i.uuid) },
                    enabled = brouillon,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(formulaire, style = MaterialTheme.typography.titleMedium)
                        Text(site)
                        Text(format.format(Date(i.creeLe)))
                        Text(
                            libelleStatut(i.statutSync),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (i.statutSync == "ERREUR") MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                        if (brouillon) Text("Touchez pour reprendre")
                    }
                }
            }
        }
    }
}