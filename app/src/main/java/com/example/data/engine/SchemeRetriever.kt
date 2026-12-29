package com.example.data.engine

import com.example.data.catalog.CategoryRegistry
import com.example.data.model.AssistanceType
import com.example.data.model.Scheme

/**
 * Multilingual requirement-based semantic retriever (RAG retrieval step).
 * Maps real-life citizen situations in English, Tamil, and Hindi to relevant Central & TN schemes.
 */
object SchemeRetriever {

    private val categoryIntentBoosts: Map<String, List<String>> = mapOf(
        CategoryRegistry.WOMEN_ENTREPRENEURSHIP to listOf(
            "women", "woman", "female", "lady", "mother", "wife", "homemaker", "magalir", "shg", "self help",
            "tailor", "tailoring", "sewing", "bakery", "cake", "food processing", "home based", "boutique", "parlour",
            "kmut", "urimai", "mahalir", "stand up", "standup", "nrlm", "livelihood", "artisan", "craft", "weaver",
            "பெண்", "பெண்கள்", "மகளிர்", "தையல்", "பேக்கரி", "சுய உதவிக்குழு", "உரிமை", "கைவினை", "வீட்டில் தொழில்",
            "महिला", "औरत", "बेकरी", "सिलाई", "स्वयं सहायता", "गृहिणी", "महिला उद्यमी", "घरेलू व्यवसाय"
        ),
        CategoryRegistry.AGRICULTURE to listOf(
            "farm", "farmer", "agri", "agriculture", "crop", "paddy", "horticulture", "organic", "seed", "fertiliser",
            "fertilizer", "irrigation", "drip", "sprinkler", "tractor", "harvester", "machinery", "equipment",
            "mechanisation", "storage", "warehouse", "fpo", "enam", "mandi", "kisan", "pmfby", "kusum", "smam", "kmy",
            "solar pump", "agriculture solar", "agricultural solar", "water pump", "land",
            "விவசாயம்", "விவசாயி", "பயிர்", "பாசனம்", "சொட்டு நீர்", "டிராக்டர்", "இயந்திரம்", "சோலார் பம்ப்", "உரம்", "விதை", "கிசான்", "காப்பீடு",
            "किसान", "खेती", "कृषि", "फसल", "सिंचाई", "ड्रिप", "ट्रैक्टर", "मशीन", "सोलर पंप", "बीज", "खाद", "मंडी", "बीमा"
        ),
        CategoryRegistry.FISHERIES_LIVESTOCK to listOf(
            "fish", "fishery", "fisheries", "fisherman", "boat", "net", "aquaculture", "shrimp", "pond",
            "dairy", "milk", "cow", "buffalo", "cattle", "goat", "sheep", "poultry", "chicken", "egg", "livestock",
            "animal", "fodder", "pmmsy", "ahidf", "nlm", "aavin",
            "மீன்", "மீனவர்", "படகு", "பால்", "மாடு", "பால் பண்ணை", "ஆடு", "கோழி", "கால்நடை",
            "मछली", "मत्स्य", "नाव", "डेयरी", "दूध", "गाय", "भैंस", "बकरी", "मुर्गी", "पशुपालन", "पोल्ट्री"
        ),
        CategoryRegistry.MSME_STARTUP to listOf(
            "business", "startup", "msme", "enterprise", "factory", "shop", "bakery", "manufacturing", "service",
            "machinery", "expansion", "export", "capital", "seed fund", "tanseed", "needs", "pmegp", "mudra",
            "cgtmse", "collateral", "guarantee", "loan", "credit", "micro", "small business", "self employed",
            "தொழில்", "வணிகம்", "கடன்", "மானியம்", "ஸ்டார்ட்அப்", "கடை", "தொழிற்சாலை", "முத்ரா", "சுயதொழில்", "பேக்கரி",
            "व्यापार", "बिजनेस", "स्टार्टअप", "दुकान", "ऋण", "लोन", "उद्यम", "मुद्रा", "कारखाना", "पूंजी"
        ),
        CategoryRegistry.EDUCATION to listOf(
            "study", "student", "school", "college", "daughter", "son", "girl child", "scholarship", "degree",
            "engineering", "btech", "b.e", "medical", "mbbs", "diploma", "iti", "tuition", "fee", "first generation",
            "first gen", "overseas", "abroad", "foreign", "masters", "phd", "exam", "coaching", "pudhumai", "pragati", "nsp",
            "கல்வி", "படிப்பு", "மாணவர்", "மாணவி", "மகள்", "பொறியியல்", "இன்ஜினியரிங்", "கல்லூரி", "பள்ளி", "உதவித்தொகை", "வெளிநாடு", "புதுமை",
            "शिक्षा", "छात्र", "छात्रा", "बेटी", "इंजीनियरिंग", "कॉलेज", "स्कूल", "छात्रवृत्ति", "विदेश", "पढ़ाई", "फीस"
        ),
        CategoryRegistry.EMPLOYMENT_SKILLS to listOf(
            "job", "employment", "unemployed", "youth", "work", "career", "skill", "training", "vocational",
            "apprentice", "apprenticeship", "stipend", "placement", "uyegp", "pmkvy", "naps", "naan mudhalvan", "it", "coding",
            "வேலை", "வேலைவாய்ப்பு", "இளைஞர்", "வேலையற்ற", "திறன்", "பயிற்சி", "தொழிற்பயிற்சி", "நான் முதல்வன்",
            "रोज़गार", "नौकरी", "बेरोज़गार", "युवा", "कौशल", "प्रशिक्षण", "अप्रेंटिस"
        ),
        CategoryRegistry.HEALTH to listOf(
            "health", "hospital", "medical", "surgery", "doctor", "medicine", "treatment", "critical", "illness",
            "insurance", "ayushman", "pmjay", "cmchis", "maternity", "pregnant", "pregnancy", "delivery", "baby",
            "mother", "child", "nutrition", "disability health", "pmmvy", "mrmbs", "picme", "sick",
            "மருத்துவம்", "மருத்துவமனை", "காப்பீடு", "சிகிச்சை", "அறுவை", "கர்ப்பிணி", "மகப்பேறு", "பிரசவம்", "குழந்தை",
            "स्वास्थ्य", "अस्पताल", "इलाज", "बीमा", "चिकित्सा", "गर्भवती", "मातृत्व", "प्रसव", "बीमारी"
        ),
        CategoryRegistry.SOCIAL_SECURITY to listOf(
            "construction", "mason", "painter", "plumber", "electrician", "labour", "labor", "unorganised", "unorganized",
            "worker", "welfare board", "ration", "pds", "food", "rice", "smart card", "minority", "tribal", "sc", "st", "pm-sym",
            "கட்டுமானம்", "கொத்தனார்", "தொழிலாளர்", "நல வாரியம்", "ரேஷன்", "அரிசி", "ஸ்மார்ட் கார்டு",
            "निर्माण", "मजदूर", "श्रमिक", "राशन", "खाद्य", "असंगठित", "कल्याण बोर्ड"
        ),
        CategoryRegistry.PENSIONS to listOf(
            "pension", "senior", "old age", "elderly", "retired", "widow", "destitute", "disability", "disabled",
            "handicapped", "differently abled", "udid", "60", "monthly", "ignoaps", "oap", "dap", "allowance",
            "ஓய்வூதியம்", "முதியோர்", "மூத்த குடிமக்கள்", "விதவை", "மாற்றுத்திறனாளி", "வயதான", "மாத உதவி",
            "पेंशन", "बुजुर्ग", "वृद्ध", "वरिष्ठ", "विधवा", "दिव्यांग", "विकलांग", "मासिक सहायता"
        ),
        CategoryRegistry.HOUSING to listOf(
            "house", "home", "housing", "build", "construct", "hut", "flat", "roof", "shelter", "pmay", "kanavu", "illam", "plot",
            "வீடு", "குடிசை", "இல்லம்", "வீடு கட்ட", "கட்டுவதற்கு", "மனை",
            "घर", "मकान", "आवास", "बनाने", "झोपड़ी", "फ्लैट"
        ),
        CategoryRegistry.SOLAR_ENERGY to listOf(
            "solar", "rooftop", "electricity", "power", "bill", "panel", "surya", "bijli", "eb", "kw", "energy", "green",
            "சூரிய", "சோலார்", "மின்சாரம்", "மின்கட்டணம்", "கரண்ட்", "பேனல்",
            "सोलर", "सौर", "बिजली", "छत", "पैनल", "सूर्य"
        ),
        CategoryRegistry.INFRASTRUCTURE to listOf(
            "water", "tap", "drinking water", "pipe", "jjm", "jal jeevan", "toilet", "sanitation", "bathroom", "swachh", "sbm",
            "குடிநீர்", "குழாய்", "தண்ணீர்", "கழிப்பறை", "சுகாதாரம்",
            "पानी", "नल", "पेयजल", "शौचालय", "स्वच्छता"
        )
    )

    private val assistanceTypeKeywords: Map<AssistanceType, List<String>> = mapOf(
        AssistanceType.LOAN to listOf("loan", "credit", "borrow", "finance", "emi", "கடன்", "लोन", "ऋण"),
        AssistanceType.SUBSIDY to listOf("subsidy", "discount", "rebate", "capital subsidy", "மானியம்", "सब्सिडी"),
        AssistanceType.DIRECT_GRANT to listOf("grant", "cash", "dbt", "financial assistance", "seed grant", "உதவித்தொகை", "अनुदान"),
        AssistanceType.CREDIT_GUARANTEE to listOf("collateral", "guarantee", "without security", "உத்தரவாதம்", "गारंटी"),
        AssistanceType.INSURANCE to listOf("insurance", "cover", "claim", "hospital", "crop loss", "காப்பீடு", "बीमा"),
        AssistanceType.PENSION to listOf("pension", "old age", "monthly", "ஓய்வூதியம்", "पेंशन"),
        AssistanceType.SCHOLARSHIP to listOf("scholarship", "tuition", "fee", "study", "கல்வி உதவி", "छात्रवृत्ति"),
        AssistanceType.SKILL_TRAINING to listOf("skill", "training", "course", "vocational", "apprentice", "பயிற்சி", "प्रशिक्षण"),
        AssistanceType.INFRASTRUCTURE to listOf("tap", "toilet", "water", "market", "enam", "குடிநீர்", "கழிப்பறை", "शौचालय")
    )

    // Cross-domain real-life requirement synonyms so compound queries (e.g., "woman starting a bakery",
    // "agricultural solar panels", "daughter studying engineering") surface all relevant schemes together.
    private val crossDomainBoosts: List<Pair<List<String>, Set<String>>> = listOf(
        listOf("bakery", "food processing", "tailor", "tailoring", "sewing", "home based", "boutique", "பேக்கரி", "தையல்", "बेकरी", "सिलाई") to
            setOf("standup_india", "pm_mudra", "pmegp", "tn_cdw_mahalir", "pm_vishwakarma", "day_nrlm", "tn_uyegp"),
        listOf("tractor", "harvester", "rotavator", "farm equipment", "machinery", "டிராக்டர்", "ट्रैक्टर") to
            setOf("smam_mechanisation", "tn_horticulture_drip", "pm_kisan"),
        listOf("drip", "sprinkler", "micro irrigation", "horticulture", "சொட்டு நீர்", "ड्रिप") to
            setOf("tn_horticulture_drip", "pm_kusum", "pm_kisan"),
        listOf("solar pump", "agricultural solar", "agriculture solar", "farm solar", "சோலார் பம்ப்", "सोलर पंप") to
            setOf("pm_kusum", "pm_surya_ghar", "tn_horticulture_drip"),
        listOf("dairy", "milk", "cow", "buffalo", "poultry", "goat", "பால்", "மாடு", "கோழி", "डेयरी", "गाय", "मुर्गी") to
            setOf("ahidf_dairy_poultry", "tn_livestock_dairy", "day_nrlm", "pm_mudra"),
        listOf("engineering", "btech", "b.e", "daughter", "girl student", "பொறியியல்", "மகள்", "इंजीनियरिंग", "बेटी") to
            setOf("aicte_pragati_engineering", "tn_pudhumai_penn", "tn_first_gen_graduate", "nsp_scholarships"),
        listOf("startup", "seed fund", "tech business", "ஸ்டார்ட்அப்", "स्टार्टअप") to
            setOf("startup_india_sisfs", "tn_tanseed_startup", "tn_needs_business", "cgtmse_guarantee"),
        listOf("unemployed", "youth business", "small business", "வேலையற்ற", "சுயதொழில்", "बेरोज़गार") to
            setOf("tn_uyegp", "pmegp", "pm_mudra", "pmkvy_skills", "naps_apprenticeship"),
        listOf("pregnant", "maternity", "delivery", "baby", "கர்ப்பிணி", "மகப்பேறு", "गर्भवती", "मातृत्व") to
            setOf("pmmvy_maternity", "tn_mrmbs_maternity", "tn_cmchis"),
        listOf("fisher", "fish", "boat", "aquaculture", "மீனவர்", "மत्स्य", "मछली") to
            setOf("pmmsy_fisheries", "pm_sym_workers", "tn_cmchis")
    )

    fun retrieve(
        query: String,
        schemes: List<Scheme>,
        topK: Int = 6
    ): List<Scheme> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return schemes.take(topK)

        val tokens = trimmed.split(Regex("[\\s,.;:!?()/]+")).filter { it.length >= 2 }

        val boostedIds = mutableSetOf<String>()
        for ((triggers, schemeIds) in crossDomainBoosts) {
            if (triggers.any { trimmed.contains(it) }) {
                boostedIds.addAll(schemeIds)
            }
        }

        val scored = schemes.map { scheme ->
            var score = 0
            val searchable = buildString {
                append(scheme.schemeCode).append(' ')
                append(scheme.titleEn).append(' ')
                append(scheme.titleTa).append(' ')
                append(scheme.titleHi).append(' ')
                append(scheme.objectiveEn).append(' ')
                append(scheme.objectiveTa).append(' ')
                append(scheme.objectiveHi).append(' ')
                append(scheme.departmentName).append(' ')
                append(scheme.targetBeneficiaries).append(' ')
                append(scheme.assistanceType.labelEn).append(' ')
                append(scheme.keywords.joinToString(" "))
            }.lowercase()

            if (searchable.contains(trimmed)) score += 12

            for (token in tokens) {
                if (scheme.schemeCode.lowercase().contains(token)) score += 9
                if (scheme.titleEn.lowercase().contains(token) ||
                    scheme.titleTa.lowercase().contains(token) ||
                    scheme.titleHi.lowercase().contains(token)
                ) score += 6
                if (scheme.keywords.any { it.lowercase().contains(token) }) score += 5
                if (searchable.contains(token)) score += 2
            }

            if (scheme.id in boostedIds) score += 16

            val categoryTerms = categoryIntentBoosts[scheme.categoryId].orEmpty()
            for (term in categoryTerms) {
                if (trimmed.contains(term)) score += 6
            }

            val assistTerms = assistanceTypeKeywords[scheme.assistanceType].orEmpty()
            for (term in assistTerms) {
                if (trimmed.contains(term)) score += 4
            }

            // Explicit gender/role overlap for women entrepreneurship queries
            if ((trimmed.contains("woman") || trimmed.contains("women") || trimmed.contains("பெண்") || trimmed.contains("महिला")) &&
                (scheme.categoryId == CategoryRegistry.WOMEN_ENTREPRENEURSHIP ||
                    scheme.keywords.any { it.contains("women", true) || it.contains("woman", true) })
            ) {
                score += 6
            }

            if (trimmed.contains("tamil nadu") || Regex("\\btn\\b").containsMatchIn(trimmed) ||
                trimmed.contains("தமிழ்நாடு") || trimmed.contains("तमिलनाडु")
            ) {
                if (scheme.authority.wireValue == "TAMIL_NADU") score += 4
            }
            if (trimmed.contains("central") || trimmed.contains("india") ||
                trimmed.contains("மத்திய") || trimmed.contains("केंद्र")
            ) {
                if (scheme.authority.wireValue == "CENTRAL") score += 3
            }

            scheme to score
        }

        val positives = scored.filter { it.second > 0 }.sortedByDescending { it.second }
        return if (positives.isNotEmpty()) {
            positives.take(topK).map { it.first }
        } else {
            emptyList()
        }
    }

    fun filterForHome(
        schemes: List<Scheme>,
        query: String
    ): List<Scheme> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return schemes
        return retrieve(trimmed, schemes, topK = schemes.size)
    }
}
