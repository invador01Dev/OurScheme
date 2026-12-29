package com.example.data.catalog

import com.example.data.model.CategoryDefinition

/**
 * Configurable welfare category registry.
 * Mirrors the /scheme_categories Firestore collection so Admin Portal additions
 * can extend categories dynamically without modifying the mobile app UI logic.
 */
object CategoryRegistry {

    const val WOMEN_ENTREPRENEURSHIP = "women_entrepreneurship"
    const val AGRICULTURE = "agriculture"
    const val MSME_STARTUP = "msme_startup"
    const val EDUCATION = "education"
    const val EMPLOYMENT_SKILLS = "employment_skills"
    const val HEALTH = "health"
    const val SOCIAL_SECURITY = "social_security"
    const val PENSIONS = "pensions"
    const val HOUSING = "housing"
    const val SOLAR_ENERGY = "solar_energy"
    const val INFRASTRUCTURE = "infrastructure"
    const val FISHERIES_LIVESTOCK = "fisheries_livestock"

    val defaultCategories: List<CategoryDefinition> = listOf(
        CategoryDefinition(WOMEN_ENTREPRENEURSHIP, "Women & SHG", "பெண்கள் & மகளிர்", "महिला व स्वयं सहायता", "female", 1),
        CategoryDefinition(AGRICULTURE, "Agriculture", "விவசாயம்", "कृषि", "agriculture", 2),
        CategoryDefinition(MSME_STARTUP, "MSME & Startup", "தொழில் & ஸ்டார்ட்அப்", "MSME व स्टार्टअप", "business", 3),
        CategoryDefinition(EDUCATION, "Education", "கல்வி", "शिक्षा", "education", 4),
        CategoryDefinition(EMPLOYMENT_SKILLS, "Jobs & Skills", "வேலை & திறன்", "रोज़गार व कौशल", "work", 5),
        CategoryDefinition(HEALTH, "Health & Care", "மருத்துவம் & மகப்பேறு", "स्वास्थ्य व मातृत्व", "health", 6),
        CategoryDefinition(SOCIAL_SECURITY, "Social Security", "சமூக பாதுகாப்பு", "सामाजिक सुरक्षा", "shield", 7),
        CategoryDefinition(PENSIONS, "Pensions", "ஓய்வூதியம்", "पेंशन", "elderly", 8),
        CategoryDefinition(HOUSING, "Housing", "வீட்டுவசதி", "आवास", "housing", 9),
        CategoryDefinition(SOLAR_ENERGY, "Solar & Energy", "சூரிய & மின்சாரம்", "सौर व ऊर्जा", "solar", 10),
        CategoryDefinition(INFRASTRUCTURE, "Water & Infra", "குடிநீர் & சுகாதாரம்", "जल व स्वच्छता", "water", 11),
        CategoryDefinition(FISHERIES_LIVESTOCK, "Fisheries & Dairy", "மீன்வளம் & பால்வளம்", "मत्स्य व डेयरी", "livestock", 12)
    )

    fun findById(id: String, customCategories: List<CategoryDefinition> = emptyList()): CategoryDefinition {
        return customCategories.firstOrNull { it.id == id }
            ?: defaultCategories.firstOrNull { it.id == id }
            ?: CategoryDefinition(
                id = id,
                labelEn = id.replace("_", " ").replaceFirstChar { it.uppercase() },
                labelTa = id,
                labelHi = id,
                iconKey = "general",
                sortOrder = 99
            )
    }
}
