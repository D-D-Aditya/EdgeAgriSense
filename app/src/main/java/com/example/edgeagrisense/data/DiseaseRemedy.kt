package com.example.edgeagrisense.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "disease_remedies")
data class DiseaseRemedy(
    @PrimaryKey
    val id: Int,
    val canonicalKey: String,
    val diseaseNameEng: String,
    val diseaseNameLocal: String,
    val category: String,          // "Bacterial", "Fungal", "Healthy"
    val severityEn: String,        // "High Risk", "Moderate Risk", "Healthy"
    val severityMr: String,
    val isHealthy: Boolean,
    val summaryEn: String,
    val summaryMr: String,
    val symptomsEn: String,        // Newline-separated bullet points
    val symptomsMr: String,        // Newline-separated bullet points
    val chemicalHeadingEn: String,
    val chemicalHeadingMr: String,
    val chemicalTreatmentEn: String,
    val chemicalTreatmentMr: String,
    val organicHeadingEn: String,
    val organicHeadingMr: String,
    val organicCareEn: String,
    val organicCareMr: String,
    val preventionHeadingEn: String,
    val preventionHeadingMr: String,
    val preventionEn: String,
    val preventionMr: String
)
