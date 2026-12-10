package com.sitecheck.viewmodel

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sitecheck.data.local.*
import com.sitecheck.data.model.Question
import com.sitecheck.data.model.TypeQuestion
import com.sitecheck.sync.Synchro
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

class InspectionViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.getInstance(app)
    private val verrou = Mutex()   // une sauvegarde à la fois
    private var inspection = InspectionEntity(templateId = 1, siteId = 1, userId = 1)

    val reponses = mutableStateMapOf<Int, String>()
    val photos = mutableStateListOf<String>()
    val historique = db.inspectionDao().toutes()

    var synchroMessage by mutableStateOf("")
        private set
    var synchroEnCours by mutableStateOf(false)
        private set

    var signee by mutableStateOf(false)
        private set

    var siteId by mutableStateOf(1)
        private set

    // Nombre de réponses « Non conforme » (= anomalies créées)
    val nbAnomalies: Int get() = reponses.values.count { it == "NON_CONFORME" }

    fun nouvelle(templateId: Int) {
        inspection = InspectionEntity(templateId = templateId, siteId = 1, userId = 1)
        siteId = 1
        reponses.clear()
        photos.clear()
        signee = false
    }

    // Rouvre un brouillon : recharge l'inspection, les réponses et les photos
    fun reprendre(uuid: String, onPret: (Int) -> Unit) {
        viewModelScope.launch {
            val existante = db.inspectionDao().parUuid(uuid) ?: return@launch
            val reps = db.answerDao().parInspection(uuid)
            val phs = db.photoDao().parInspection(uuid)
            inspection = existante
            siteId = existante.siteId
            signee = existante.signature != null
            reponses.clear()
            reps.forEach { reponses[it.questionId] = it.valeur }
            photos.clear()
            phs.forEach { photos.add(it.chemin) }
            onPret(existante.templateId)
        }
    }

    fun choisirSite(id: Int) {
        siteId = id
        inspection = inspection.copy(siteId = id)
        val copie = inspection
        if (reponses.isNotEmpty() || photos.isNotEmpty()) viewModelScope.launch {
            verrou.withLock { db.inspectionDao().inserer(copie) }
        }
    }

    fun repondre(q: Question, valeur: String) {
        reponses[q.id] = valeur
        val copie = inspection
        viewModelScope.launch {
            verrou.withLock {
                db.inspectionDao().inserer(copie)
                db.answerDao().supprimerReponse(copie.uuid, q.id)
                db.answerDao().inserer(
                    AnswerEntity(inspectionUuid = copie.uuid, questionId = q.id, valeur = valeur)
                )
                // Anomalie automatique si « Non conforme », retirée sinon
                db.findingDao().supprimerParQuestion(copie.uuid, q.id)
                if (valeur == "NON_CONFORME") {
                    db.findingDao().inserer(
                        FindingEntity(
                            inspectionUuid = copie.uuid,
                            questionId = q.id,
                            description = q.texte,
                            gravite = q.gravite
                        )
                    )
                }
            }
        }
    }

    fun nouveauFichierPhoto(): File {
        val dossier = File(getApplication<Application>().filesDir, "photos").apply { mkdirs() }
        return File(dossier, "${inspection.uuid}_${System.currentTimeMillis()}.jpg")
    }

    fun ajouterPhoto(chemin: String) {
        photos.add(chemin)
        val copie = inspection
        viewModelScope.launch {
            verrou.withLock {
                db.inspectionDao().inserer(copie)
                // questionId 0 = photo générale de l'inspection
                db.photoDao().inserer(
                    PhotoEntity(inspectionUuid = copie.uuid, questionId = 0, chemin = chemin)
                )
            }
        }
    }

    fun nouveauFichierSignature(): File {
        val dossier = File(getApplication<Application>().filesDir, "signatures").apply { mkdirs() }
        return File(dossier, "${inspection.uuid}.png")
    }

    fun enregistrerSignature(chemin: String) {
        signee = true
        val maj = inspection.copy(signature = chemin, signeLe = System.currentTimeMillis())
        inspection = maj
        viewModelScope.launch {
            verrou.withLock { db.inspectionDao().inserer(maj) }
        }
    }

    // Envoie les inspections EN_ATTENTE ou ERREUR au serveur Flask
    fun synchroniser() {
        if (synchroEnCours) return
        synchroEnCours = true
        synchroMessage = "Envoi en cours..."
        viewModelScope.launch {
            val r = Synchro.envoyerTout(getApplication())
            synchroMessage = when {
                r.envoyees == 0 && r.erreurs == 0 -> "Rien à envoyer"
                r.erreurs == 0 -> "${r.envoyees} inspection(s) envoyée(s)"
                else -> "${r.envoyees} envoyée(s), ${r.erreurs} en erreur : vérifie le serveur"
            }
            synchroEnCours = false
        }
    }

    // Marque l'inspection comme terminée, puis tente l'envoi tout de suite
    fun terminer(onFini: () -> Unit) {
        val finale = inspection.copy(statutSync = "EN_ATTENTE")
        inspection = finale
        viewModelScope.launch {
            verrou.withLock { db.inspectionDao().inserer(finale) }
            onFini()
            synchroniser()
        }
    }

    // Retourne null si tout est correct, sinon un message d'erreur
    fun valider(questions: List<Question>): String? {
        for (q in questions) {
            val valeur = reponses[q.id].orEmpty()
            if (valeur.isBlank()) {
                if (q.obligatoire) return "Réponse obligatoire : ${q.texte}"
                continue
            }
            if (q.type == TypeQuestion.NOMBRE) {
                val n = valeur.toIntOrNull() ?: return "Nombre invalide : ${q.texte}"
                if ((q.min != null && n < q.min) || (q.max != null && n > q.max))
                    return "Valeur entre ${q.min} et ${q.max} : ${q.texte}"
            }
        }
        return null
    }
}