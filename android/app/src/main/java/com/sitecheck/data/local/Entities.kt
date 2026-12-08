package com.sitecheck.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "inspections")
data class InspectionEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val templateId: Int,
    val siteId: Int,
    val userId: Int,
    val creeLe: Long = System.currentTimeMillis(),
    val signeLe: Long? = null,
    val signature: String? = null,        // chemin du fichier image de la signature
    val statutSync: String = "BROUILLON"  // BROUILLON, EN_ATTENTE, SYNCHRONISEE, ERREUR
)

@Entity(tableName = "answers")
data class AnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val inspectionUuid: String,
    val questionId: Int,
    val valeur: String,
    val commentaire: String? = null
)

@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val inspectionUuid: String,
    val questionId: Int,
    val chemin: String,
    val envoyee: Boolean = false
)

@Entity(tableName = "findings")
data class FindingEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val inspectionUuid: String,
    val questionId: Int,
    val description: String,
    val gravite: String,               // MINEURE, MAJEURE, CRITIQUE
    val statut: String = "OUVERTE"     // OUVERTE, CORRIGEE
)