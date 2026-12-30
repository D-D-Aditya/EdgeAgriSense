package com.example.edgeagrisense.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val diseaseId: Int,
    val diseaseNameEng: String,
    val diseaseNameLocal: String,
    val category: String,
    val isHealthy: Boolean,
    val confidence: Float,
    val probabilitiesJson: String, // JSON array of {label, score}
    val imagePath: String?,
    val source: String,            // "Camera" or "Gallery"
    val inferenceTimeMs: Long,
    val timestampMs: Long
)
