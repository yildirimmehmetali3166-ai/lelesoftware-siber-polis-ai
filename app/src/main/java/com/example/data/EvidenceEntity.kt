package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "delil_zinciri",
    indices = [Index(value = ["olayId"], unique = true)]
)
data class EvidenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val olayId: String,
    val ureticiEtiketi: String,
    val kaynakKanal: String,
    val kayitZamani: String,
    val riskSkoru: Double,
    val riskSeviyesi: String,
    val dolandiricilikTuru: String,
    val oncekiHash: String,
    val delilHash: String,
    val maskeliOzet: String,
    val raporJson: String
)
