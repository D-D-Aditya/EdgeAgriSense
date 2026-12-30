package com.example.edgeagrisense.data

import com.example.edgeagrisense.ml.DiseaseClassifier
import com.example.edgeagrisense.ui.localization.StringsProvider
import org.junit.Assert.*
import org.junit.Test

class AppDatabaseDefaultsTest {
    @Test
    fun defaultRemediesCoverAllFourConditionsWithBilingualContent() {
        val remedies = AppDatabase.defaultRemedies()
        assertEquals(4, remedies.size)
        assertEquals(listOf(0, 1, 2, 3), remedies.map { it.id })
        assertEquals(
            DiseaseClassifier.LABELS.map { it.lowercase() },
            remedies.map { it.canonicalKey.lowercase() }
        )
        remedies.forEach { remedy ->
            assertTrue(remedy.diseaseNameEng.isNotBlank())
            assertTrue(remedy.diseaseNameLocal.isNotBlank())
            assertTrue(remedy.symptomsEn.isNotBlank())
            assertTrue(remedy.symptomsMr.isNotBlank())
            assertTrue(remedy.chemicalTreatmentEn.isNotBlank())
            assertTrue(remedy.chemicalTreatmentMr.isNotBlank())
            assertTrue(remedy.organicCareEn.isNotBlank())
            assertTrue(remedy.organicCareMr.isNotBlank())
            assertTrue(remedy.preventionEn.isNotBlank())
            assertTrue(remedy.preventionMr.isNotBlank())
        }
        assertTrue(remedies.last().isHealthy)
    }

    @Test
    fun localizationStringsProvideEnglishAndMarathiWithoutMixing() {
        val en = StringsProvider.get(isMarathi = false)
        val mr = StringsProvider.get(isMarathi = true)
        assertNotEquals(en.heroTitle, mr.heroTitle)
        assertNotEquals(en.scanRiceLeaf, mr.scanRiceLeaf)
        assertTrue(mr.navHome.isNotBlank())

        // Developer credit and app name stay in English in both modes
        assertEquals("Developed by ", mr.developedByPrefix)
        assertEquals("Aditya Dongre", mr.developerName)
        assertEquals("Developer Credit", mr.aboutDeveloperSectionTitle)
        assertTrue(mr.shareReportHeader.startsWith("EdgeAgriSense"))

        // English strings must not leak Devanagari script
        val englishOnlyFields = listOf(
            en.listenToRemedy,
            en.visualSymptoms,
            en.recommendedActions,
            en.aboutDesc,
            en.offlineTflitePill,
            en.tipsBody
        )
        englishOnlyFields.forEach { value ->
            assertFalse("Unexpected Devanagari in EN string: $value", value.any { it in '\u0900'..'\u097F' })
        }

        // Marathi UI copy must not leak Latin UI labels
        val marathiPureFields = listOf(
            mr.heroTitle,
            mr.heroDesc,
            mr.listenToRemedy,
            mr.visualSymptoms,
            mr.recommendedActions,
            mr.aboutDesc,
            mr.offlineTflitePill,
            mr.versionPill,
            mr.categoryBacterial,
            mr.categoryFungal,
            mr.categoryHealthy,
            mr.sourceCamera,
            mr.sourceGallery
        )
        marathiPureFields.forEach { value ->
            assertFalse("Unexpected Latin letters in MR string: $value", value.any { it in 'A'..'Z' || it in 'a'..'z' })
        }
    }
}
