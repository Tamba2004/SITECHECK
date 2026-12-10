package com.sitecheck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.sitecheck.data.model.Formulaires
import com.sitecheck.ui.screens.FormListScreen
import com.sitecheck.ui.screens.HistoryScreen
import com.sitecheck.ui.screens.InspectionScreen
import com.sitecheck.ui.screens.LoginScreen
import com.sitecheck.ui.theme.SiteCheckTheme
import com.sitecheck.viewmodel.InspectionViewModel

class MainActivity : ComponentActivity() {
    private val vm: InspectionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SiteCheckTheme {
                var connecte by rememberSaveable { mutableStateOf(false) }
                var modeleId by rememberSaveable { mutableStateOf(0) }
                var historique by rememberSaveable { mutableStateOf(false) }
                val modele = Formulaires.modeleParId(modeleId)

                // À la connexion, on renvoie les inspections en attente ou en erreur
                LaunchedEffect(connecte) {
                    if (connecte) vm.synchroniser()
                }

                BackHandler(enabled = modele != null || historique) {
                    if (modele != null) modeleId = 0 else historique = false
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { marges ->
                    if (!connecte) {
                        LoginScreen({ connecte = true }, Modifier.padding(marges))
                    } else if (historique) {
                        HistoryScreen(
                            vm,
                            onReprendre = { uuid ->
                                vm.reprendre(uuid) { id ->
                                    modeleId = id
                                    historique = false
                                }
                            },
                            modifier = Modifier.padding(marges)
                        )
                    } else if (modele == null) {
                        FormListScreen(
                            onChoisir = { vm.nouvelle(it); modeleId = it },
                            onHistorique = { historique = true },
                            modifier = Modifier.padding(marges)
                        )
                    } else {
                        InspectionScreen(modele, vm, { modeleId = 0 }, Modifier.padding(marges))
                    }
                }
            }
        }
    }
}