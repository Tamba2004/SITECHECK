package com.sitecheck.sync

import android.app.Application
import android.util.Base64
import com.sitecheck.data.local.AppDatabase
import com.sitecheck.data.local.InspectionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Synchro {
    // 10.0.2.2 = ton ordinateur, vu depuis l'émulateur
    const val URL_SERVEUR = "http://10.0.2.2:5000"

    class Resultat(val envoyees: Int, val erreurs: Int)

    suspend fun envoyerTout(app: Application): Resultat = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(app)
        val aEnvoyer = db.inspectionDao().parStatut("EN_ATTENTE") +
                db.inspectionDao().parStatut("ERREUR")
        var ok = 0
        var ko = 0
        for (i in aEnvoyer) {
            val reussi = try {
                envoyer(db, i)
            } catch (e: Exception) {
                false
            }
            db.inspectionDao().changerStatut(i.uuid, if (reussi) "SYNCHRONISEE" else "ERREUR")
            if (reussi) ok++ else ko++
        }
        Resultat(ok, ko)
    }

    private suspend fun envoyer(db: AppDatabase, i: InspectionEntity): Boolean {
        val reponses = JSONArray()
        db.answerDao().parInspection(i.uuid).forEach { r ->
            reponses.put(
                JSONObject()
                    .put("questionId", r.questionId)
                    .put("valeur", r.valeur)
                    .put("commentaire", r.commentaire ?: JSONObject.NULL)
            )
        }

        val anomalies = JSONArray()
        db.findingDao().parInspection(i.uuid).forEach { a ->
            anomalies.put(
                JSONObject()
                    .put("questionId", a.questionId)
                    .put("description", a.description)
                    .put("gravite", a.gravite)
                    .put("statut", a.statut)
            )
        }

        val photosBd = db.photoDao().parInspection(i.uuid)
        val photos = JSONArray()
        photosBd.forEach { p ->
            val fichier = File(p.chemin)
            if (fichier.exists()) {
                photos.put(
                    JSONObject()
                        .put("nom", fichier.name)
                        .put("questionId", p.questionId)
                        .put("donnees", enBase64(fichier))
                )
            }
        }

        val corps = JSONObject()
            .put("uuid", i.uuid)
            .put("templateId", i.templateId)
            .put("siteId", i.siteId)
            .put("userId", i.userId)
            .put("creeLe", i.creeLe)
            .put("signeLe", i.signeLe ?: JSONObject.NULL)
            .put("reponses", reponses)
            .put("anomalies", anomalies)
            .put("photos", photos)

        val fichierSignature = i.signature?.let { File(it) }?.takeIf { it.exists() }
        if (fichierSignature != null) {
            corps.put(
                "signature",
                JSONObject()
                    .put("nom", fichierSignature.name)
                    .put("donnees", enBase64(fichierSignature))
            )
        }

        if (!poster("$URL_SERVEUR/api/inspections", corps.toString())) return false

        photosBd.forEach { db.photoDao().marquerEnvoyee(it.id) }
        return true
    }

    private fun enBase64(fichier: File): String =
        Base64.encodeToString(fichier.readBytes(), Base64.NO_WRAP)

    private fun poster(adresse: String, json: String): Boolean {
        val connexion = URL(adresse).openConnection() as HttpURLConnection
        return try {
            val octets = json.toByteArray(Charsets.UTF_8)
            connexion.requestMethod = "POST"
            connexion.connectTimeout = 10_000
            connexion.readTimeout = 30_000
            connexion.doOutput = true
            connexion.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connexion.setFixedLengthStreamingMode(octets.size)
            connexion.outputStream.use { it.write(octets) }
            connexion.responseCode == 200
        } finally {
            connexion.disconnect()
        }
    }
}