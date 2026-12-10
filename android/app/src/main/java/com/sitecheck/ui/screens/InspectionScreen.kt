package com.sitecheck.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.sitecheck.data.model.*
import com.sitecheck.viewmodel.InspectionViewModel
import java.io.File

@Composable
fun InspectionScreen(
    modele: FormTemplate,
    vm: InspectionViewModel,
    onTerminee: () -> Unit,
    modifier: Modifier = Modifier
) {
    var message by remember { mutableStateOf("") }
    val contexte = LocalContext.current
    var cheminEnCours by rememberSaveable { mutableStateOf("") }
    val lanceur = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) vm.ajouterPhoto(cheminEnCours) else File(cheminEnCours).delete()
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(modele.nom, style = MaterialTheme.typography.headlineSmall)

        Formulaires.sites.forEach { site ->
            FilterChip(
                selected = vm.siteId == site.id,
                onClick = { vm.choisirSite(site.id) },
                label = { Text(site.nom) }
            )
        }

        modele.questions.forEach { q ->
            Spacer(Modifier.height(16.dp))
            Text(q.texte + if (q.obligatoire) " *" else "")
            val valeur = vm.reponses[q.id].orEmpty()

            if (q.type == TypeQuestion.OUI_NON) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CONFORME" to "Conforme", "NON_CONFORME" to "Non conforme").forEach { (code, texte) ->
                        FilterChip(
                            selected = valeur == code,
                            onClick = { vm.repondre(q, code) },
                            label = { Text(texte) }
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = valeur,
                    onValueChange = { vm.repondre(q, it) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (q.type == TypeQuestion.NOMBRE) KeyboardType.Number else KeyboardType.Text
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = {
                val fichier = vm.nouveauFichierPhoto()
                cheminEnCours = fichier.absolutePath
                val uri = FileProvider.getUriForFile(contexte, "${contexte.packageName}.fileprovider", fichier)
                lanceur.launch(uri)
            },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Prendre une photo") }
        Text("${vm.photos.size} photo(s) ajoutée(s)")
        Text("${vm.nbAnomalies} anomalie(s) détectée(s)")
        Spacer(Modifier.height(16.dp))
        Text("Signature de l'inspecteur", style = MaterialTheme.typography.titleMedium)
        SignaturePad(
            onEnregistrer = { vm.enregistrerSignature(it.absolutePath) },
            nouveauFichier = { vm.nouveauFichierSignature() }
        )
        Text(if (vm.signee) "Signature enregistrée" else "Signature manquante")

        Spacer(Modifier.height(24.dp))
        if (message.isNotEmpty()) {
            Text(
                message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = {
                val erreur = vm.valider(modele.questions)
                if (erreur != null) {
                    message = erreur
                } else {
                    message = ""
                    vm.terminer {
                        Toast.makeText(contexte, "Inspection enregistrée, prête à synchroniser", Toast.LENGTH_LONG).show()
                        onTerminee()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Valider") }
        Spacer(Modifier.height(24.dp))
    }
}