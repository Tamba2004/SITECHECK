package com.sitecheck.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sitecheck.data.model.Formulaires

@Composable
fun FormListScreen(
    onChoisir: (Int) -> Unit,
    onHistorique: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text("Choisir un formulaire", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Formulaires.modeles.forEach { modele ->
            Card(
                onClick = { onChoisir(modele.id) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(modele.nom, style = MaterialTheme.typography.titleLarge)
                    Text("${modele.questions.size} questions")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = onHistorique,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Historique des inspections") }
    }
}