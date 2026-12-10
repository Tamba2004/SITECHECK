package com.sitecheck.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InspectionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserer(inspection: InspectionEntity)



    @Update
    suspend fun mettreAJour(inspection: InspectionEntity)

    // Liste de l'historique, la plus récente en premier (se met à jour toute seule)
    @Query("SELECT * FROM inspections ORDER BY creeLe DESC")
    fun toutes(): Flow<List<InspectionEntity>>

    @Query("SELECT * FROM inspections WHERE uuid = :uuid")
    suspend fun parUuid(uuid: String): InspectionEntity?

    // Pour la synchronisation : les inspections à envoyer (EN_ATTENTE ou ERREUR)
    @Query("SELECT * FROM inspections WHERE statutSync = :statut")
    suspend fun parStatut(statut: String): List<InspectionEntity>

    @Query("UPDATE inspections SET statutSync = :statut WHERE uuid = :uuid")
    suspend fun changerStatut(uuid: String, statut: String)
}

@Dao
interface AnswerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserer(reponse: AnswerEntity)

    @Query("DELETE FROM answers WHERE inspectionUuid = :uuid AND questionId = :questionId")
    suspend fun supprimerReponse(uuid: String, questionId: Int)

    @Query("SELECT * FROM answers WHERE inspectionUuid = :uuid")
    suspend fun parInspection(uuid: String): List<AnswerEntity>
}

@Dao
interface PhotoDao {
    @Insert
    suspend fun inserer(photo: PhotoEntity)

    @Query("SELECT * FROM photos WHERE inspectionUuid = :uuid")
    suspend fun parInspection(uuid: String): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE envoyee = 0")
    suspend fun nonEnvoyees(): List<PhotoEntity>

    @Query("UPDATE photos SET envoyee = 1 WHERE id = :id")
    suspend fun marquerEnvoyee(id: Int)
}

@Dao
interface FindingDao {
    @Insert
    suspend fun inserer(anomalie: FindingEntity)

    @Query("SELECT * FROM findings WHERE inspectionUuid = :uuid")
    suspend fun parInspection(uuid: String): List<FindingEntity>

    // Quand la réponse change, l'ancienne anomalie de cette question est retirée
    @Query("DELETE FROM findings WHERE inspectionUuid = :uuid AND questionId = :questionId")
    suspend fun supprimerParQuestion(uuid: String, questionId: Int)
}