package com.example.edgeagrisense.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [DiseaseRemedy::class, ScanRecord::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun diseaseDao(): DiseaseDao
    abstract fun scanHistoryDao(): ScanHistoryDao

    suspend fun ensureSeeded() {
        if (diseaseDao().count() == 0) {
            diseaseDao().insertAll(defaultRemedies())
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "edge_agrisense_v2.db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            scope.launch(Dispatchers.IO) {
                                INSTANCE?.ensureSeeded()
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun defaultRemedies(): List<DiseaseRemedy> = listOf(
            DiseaseRemedy(
                id = 0,
                canonicalKey = "bacterial leaf blight",
                diseaseNameEng = "Bacterial Leaf Blight",
                diseaseNameLocal = "जिवाणू करपा",
                category = "Bacterial",
                severityEn = "High Risk",
                severityMr = "अधिक धोका",
                isHealthy = false,
                summaryEn = "Yellowish stripes with wavy margins starting from leaf tips.",
                summaryMr = "पानांच्या टोकापासून सुरू होणारे पिवळसर व लाटांच्या कडांचे पट्टे.",
                symptomsEn = "Water-soaked yellowish stripes with wavy margins along leaf edges.\nLesions turn straw-yellow to white and cause rapid leaf drying in severe cases.",
                symptomsMr = "पानांच्या कडांवर पाण्याने भिजल्यासारखे पिवळसर लाटांच्या आकाराचे पट्टे दिसतात.\nतीव्र प्रादुर्भावात पाने पिवळी पडून लवकर सुकतात.",
                chemicalHeadingEn = "Bactericide Spray",
                chemicalHeadingMr = "जिवाणूनाशक फवारणी",
                chemicalTreatmentEn = "Spray Copper Hydroxide (2g/L) or Streptocycline / Agrimycin (0.1g/L) + Copper Oxychloride (2.5g/L) during cool hours.",
                chemicalTreatmentMr = "कॉपर हायड्रॉक्साइड (२ ग्रॅम/लिटर) किंवा स्ट्रेप्टोसायक्लीन (०.१ ग्रॅम) + कॉपर ऑक्सिक्लोराईड (२.५ ग्रॅम/लिटर) ची थंड वेळी फवारणी करा.",
                organicHeadingEn = "Field Hygiene & Biocontrol",
                organicHeadingMr = "सेंद्रिय व जैविक व्यवस्थापन",
                organicCareEn = "Drain excess standing water, avoid excessive nitrogen top-dressing, and apply Pseudomonas fluorescens (10g/L) foliar spray.",
                organicCareMr = "शेतातील जादा पाणी निचरा करा, अतिरिक्त नत्र खत टाळा आणि स्यूडोमोनास फ्लुरोसन्स (१० ग्रॅम/लिटर) फवारणी करा.",
                preventionHeadingEn = "Next-Season Prevention",
                preventionHeadingMr = "पुढील हंगामासाठी प्रतिबंध",
                preventionEn = "Use resistant paddy varieties, treat seeds before sowing, and maintain proper plant spacing for airflow.",
                preventionMr = "रोगप्रतिकारक वाण वापरा, पेरणीपूर्वी बीजप्रक्रिया करा आणि रोपांमध्ये योग्य अंतर ठेवा."
            ),
            DiseaseRemedy(
                id = 1,
                canonicalKey = "brown spot",
                diseaseNameEng = "Brown Spot",
                diseaseNameLocal = "तपकिरी ठिपके",
                category = "Fungal",
                severityEn = "Moderate Risk",
                severityMr = "मध्यम धोका",
                isHealthy = false,
                summaryEn = "Round to oval dark-brown lesions with yellow halos across leaves.",
                summaryMr = "पानांवर गोल ते अंडाकृती गडद तपकिरी ठिपके आणि भोवती पिवळे वलय.",
                symptomsEn = "Round to oval dark-brown spots with yellow halos across the leaf blade.\nSevere infection causes leaf tips to dry prematurely and lowers grain weight.",
                symptomsMr = "पानांवर गोल ते अंडाकृती गडद तपकिरी ठिपके आणि भोवती पिवळे वलय दिसते.\nतीव्र प्रादुर्भावात पानांची टोके सुकतात आणि दाण्यांचे वजन कमी होते.",
                chemicalHeadingEn = "Fungicide Spray",
                chemicalHeadingMr = "बुरशीनाशक फवारणी",
                chemicalTreatmentEn = "Spray Mancozeb 75% WP (2g/L water) or Propiconazole 25% EC (1ml/L) during cool evening hours.",
                chemicalTreatmentMr = "मॅन्कोझेब ७५% WP (२ ग्रॅम/लिटर) किंवा प्रोपिकोनाझोल २५% EC (१ मिली/लिटर) पाण्यात मिसळून संध्याकाळी फवारणी करा.",
                organicHeadingEn = "Cultural & Organic Care",
                organicHeadingMr = "सेंद्रिय व मशागत उपाय",
                organicCareEn = "Avoid water stress, apply balanced potash fertilizer, and spray Neem Seed Kernel Extract (5%) at early spotting.",
                organicCareMr = "पाण्याचा ताण टाळा, संतुलित पालाश खत द्या व सुरुवातीला ५% निंबोळी अर्क फवारा.",
                preventionHeadingEn = "Next-Season Prevention",
                preventionHeadingMr = "पुढील हंगामासाठी प्रतिबंध",
                preventionEn = "Use certified resistant seeds, treat seeds with Carbendazim before sowing, and clear infected stubble after harvest.",
                preventionMr = "प्रमाणीत बियाणे वापरा, पेरणीपूर्वी बीजप्रक्रिया करा व कापणीनंतर पीक अवशेष नष्ट करा."
            ),
            DiseaseRemedy(
                id = 2,
                canonicalKey = "leaf smut",
                diseaseNameEng = "Leaf Smut",
                diseaseNameLocal = "काजळी रोग",
                category = "Fungal",
                severityEn = "Moderate Risk",
                severityMr = "मध्यम धोका",
                isHealthy = false,
                summaryEn = "Small black powdery lesions scattered across mature rice leaves.",
                summaryMr = "जुनी पाने व पानांच्या वरच्या भागावर पसरलेले लहान काळे काजळीसारखे ठिपके.",
                symptomsEn = "Small, slightly raised black angular spots scattered on both sides of mature leaves.\nSpots may burst in humid weather to release dark powdery fungal spores.",
                symptomsMr = "पानांच्या दोन्ही बाजूंना लहान काळे काजळीसारखे ठिपके दिसतात.\nदमट हवामानात ठिपके फुटून काळी भुकटी बाहेर पडते.",
                chemicalHeadingEn = "Fungicide Spray",
                chemicalHeadingMr = "बुरशीनाशक फवारणी",
                chemicalTreatmentEn = "Spray Hexaconazole 5% EC (2ml/L) or Propiconazole 25% EC (1ml/L) if lesions spread rapidly across upper leaves.",
                chemicalTreatmentMr = "वरच्या पानांवर प्रसार वाढल्यास हेक्साकोनाझोल ५% EC (२ मिली/लिटर) किंवा प्रोपिकोनाझोल (१ मिली/लिटर) फवारा.",
                organicHeadingEn = "Cultural & Organic Care",
                organicHeadingMr = "सेंद्रिय व मशागत उपाय",
                organicCareEn = "Maintain balanced NPK nutrition, avoid dense canopy shading, and remove heavily affected lower leaves.",
                organicCareMr = "संतुलित नत्र-स्फुरद-पालाश खत द्या, दाट लागवड टाळा व अधिक बाधित खालची पाने काढून टाका.",
                preventionHeadingEn = "Next-Season Prevention",
                preventionHeadingMr = "पुढील हंगामासाठी प्रतिबंध",
                preventionEn = "Destroy infected crop residues after harvest, keep bunds weed-free, and rotate varieties.",
                preventionMr = "कापणीनंतर रोगट पेंढा नष्ट करा, बांध तणमुक्त ठेवा आणि सुधारित वाणांचा वापर करा."
            ),
            DiseaseRemedy(
                id = 3,
                canonicalKey = "healthy",
                diseaseNameEng = "Healthy Crop",
                diseaseNameLocal = "निरोगी पीक",
                category = "Healthy",
                severityEn = "Healthy",
                severityMr = "निरोगी",
                isHealthy = true,
                summaryEn = "Uniform green leaf blade with no visible bacterial or fungal lesions.",
                summaryMr = "एकसमान हिरवे पान, जिवाणू किंवा बुरशीजन्य रोगाची लक्षणे नाहीत.",
                symptomsEn = "Uniform healthy green color across the leaf blade without necrotic spots or streaks.\nNo chemical intervention is needed at this stage.",
                symptomsMr = "पानावर कोणतेही डाग, पट्टे किंवा करप्याची लक्षणे नाहीत.\nया टप्प्यावर कोणत्याही रासायनिक फवारणीची आवश्यकता नाही.",
                chemicalHeadingEn = "Chemical Action",
                chemicalHeadingMr = "रासायनिक उपाय",
                chemicalTreatmentEn = "No fungicide or bactericide spray required. Avoid unnecessary preventive spraying.",
                chemicalTreatmentMr = "कोणत्याही बुरशीनाशक किंवा जिवाणूनाशक फवारणीची गरज नाही. अनावश्यक फवारणी टाळा.",
                organicHeadingEn = "Standard Crop Care",
                organicHeadingMr = "नियमित पीक निगा",
                organicCareEn = "Maintain 2–5 cm shallow water level, apply scheduled split nitrogen/potash, and monitor weekly.",
                organicCareMr = "शेतात २–५ सेमी पाणी पातळी ठेवा, शिफारशीनुसार खत व्यवस्थापन करा आणि आठवड्यातून एकदा पाहणी करा.",
                preventionHeadingEn = "Ongoing Protection",
                preventionHeadingMr = "सतत प्रतिबंधक काळजी",
                preventionEn = "Keep field bunds clean and inspect lower leaves after heavy rain or high humidity.",
                preventionMr = "बांध स्वच्छ ठेवा आणि मुसळधार पाऊस किंवा दमट हवामानानंतर पानांची नियमित तपासणी करा."
            )
        )
    }
}
