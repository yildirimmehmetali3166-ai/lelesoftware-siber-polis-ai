package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EvidenceDao {

    @Query("SELECT * FROM delil_zinciri ORDER BY id DESC")
    fun observeAllDesc(): Flow<List<EvidenceEntity>>

    @Query("SELECT * FROM delil_zinciri ORDER BY id ASC")
    suspend fun getAllOrderedAsc(): List<EvidenceEntity>

    @Query("SELECT delilHash FROM delil_zinciri ORDER BY id DESC LIMIT 1")
    suspend fun getLatestHash(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: EvidenceEntity): Long

    @Query("DELETE FROM delil_zinciri")
    suspend fun clearAll()
}
