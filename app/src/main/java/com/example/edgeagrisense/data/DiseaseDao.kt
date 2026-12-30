package com.example.edgeagrisense.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiseaseDao {
    @Query("SELECT * FROM disease_remedies ORDER BY id ASC")
    fun observeAll(): Flow<List<DiseaseRemedy>>

    @Query("SELECT * FROM disease_remedies ORDER BY id ASC")
    suspend fun getAll(): List<DiseaseRemedy>

    @Query("SELECT * FROM disease_remedies WHERE id = :mlClassId LIMIT 1")
    suspend fun getRemedyById(mlClassId: Int): DiseaseRemedy?

    @Query("SELECT * FROM disease_remedies WHERE LOWER(canonicalKey) = LOWER(:key) LIMIT 1")
    suspend fun getRemedyByKey(key: String): DiseaseRemedy?

    @Query("SELECT COUNT(*) FROM disease_remedies")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(remedies: List<DiseaseRemedy>): List<Long>
}
