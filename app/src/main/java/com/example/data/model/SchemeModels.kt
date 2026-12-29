package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String, val nativeLabel: String, val localeTag: String) {
    ENGLISH("en", "English", "en-IN"),
    TAMIL("ta", "தமிழ்", "ta-IN"),
    HINDI("hi", "हिन्दी", "hi-IN");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class SchemeAuthority(val wireValue: String, val shortLabel: String) {
    CENTRAL("CENTRAL", "Central Govt"),
    TAMIL_NADU("TAMIL_NADU", "Tamil Nadu Govt")
}

/**
 * Clearly distinguishes assistance mechanisms so citizens never confuse loans with grants.
 */
enum class AssistanceType(
    val labelEn: String,
    val labelTa: String,
    val labelHi: String
) {
    DIRECT_GRANT("Direct Grant / DBT", "நேரடி நிதி உதவி", "प्रत्यक्ष अनुदान / DBT"),
    SUBSIDY("Subsidy", "மானியம்", "सब्सिडी"),
    LOAN("Subsidised Loan", "கடன் உதவி", "रियायती ऋण"),
    CREDIT_GUARANTEE("Credit Guarantee", "கடன் உத்தரவாதம்", "ऋण गारंटी"),
    INSURANCE("Insurance Cover", "காப்பீடு", "बीमा सुरक्षा"),
    PENSION("Monthly Pension", "ஓய்வூதியம்", "मासिक पेंशन"),
    SCHOLARSHIP("Scholarship / Fee Aid", "கல்வி உதவித்தொகை", "छात्रवृत्ति / शुल्क सहायता"),
    SKILL_TRAINING("Skill / Training", "திறன் பயிற்சி", "कौशल / प्रशिक्षण"),
    INFRASTRUCTURE("Public Service / Infra", "அடிப்படை வசதி", "बुनियादी सेवा");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.TAMIL -> labelTa
        AppLanguage.HINDI -> labelHi
    }
}

/**
 * Configurable category entity so new welfare categories can be added from the Admin Portal /
 * Firestore without updating the Android application binary.
 */
data class CategoryDefinition(
    val id: String,
    val labelEn: String,
    val labelTa: String,
    val labelHi: String,
    val iconKey: String,
    val sortOrder: Int = 0
) {
    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.TAMIL -> labelTa
        AppLanguage.HINDI -> labelHi
    }
}

enum class OperationalStatus(val label: String) {
    ACTIVE("Active · Verify Portal"),
    PERIODIC_WINDOW("Periodic Window"),
    VERIFY_PORTAL("Verify Current Status"),
    DISCONTINUED("Discontinued")
}

enum class VerificationStatus(val label: String) {
    PUBLISHED_REFERENCE("Reference Catalog (Verify Official Portal)"),
    PENDING_VERIFICATION("Pending Verification")
}

enum class AreaType(val wireValue: String, val labelEn: String, val labelTa: String, val labelHi: String) {
    ANY("", "Any", "எதுவும்", "कोई भी"),
    RURAL("rural", "Rural", "கிராமப்புறம்", "ग्रामीण"),
    URBAN("urban", "Urban", "நகர்ப்புறம்", "शहरी");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.TAMIL -> labelTa
        AppLanguage.HINDI -> labelHi
    }
}

enum class OccupationType(val labelEn: String, val labelTa: String, val labelHi: String) {
    ANY("Not specified", "குறிப்பிடப்படவில்லை", "निर्दिष्ट नहीं"),
    FARMER("Farmer", "விவசாயி", "किसान"),
    FISHER_DAIRY("Fisheries / Dairy / Livestock", "மீன்வளம் / பால்வளம்", "मत्स्य / डेयरी / पशुपालन"),
    DAILY_WAGE("Daily Wage / Construction", "தினக்கூலி / கட்டுமானம்", "दैनिक वेतन / निर्माण"),
    ARTISAN("Artisan / Tailor / Weaver", "கைவினைஞர் / தையல்காரர்", "कारीगर / दर्जी"),
    SELF_EMPLOYED("Self-Employed / Business", "சுயதொழில்", "स्वरोज़गार / व्यापार"),
    STUDENT("Student", "மாணவர்", "छात्र"),
    HOMEMAKER("Homemaker / SHG", "இல்லத்தரசி / சுய உதவிக்குழு", "गृहिणी / स्वयं सहायता"),
    SALARIED("Salaried Employee", "மாத சம்பளதாரர்", "वेतनभोगी"),
    UNEMPLOYED("Job Seeker / Unemployed", "வேலை தேடுபவர்", "बेरोज़गार"),
    RETIRED("Retired / Senior", "ஓய்வு பெற்றவர்", "सेवानिवृत्त");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.TAMIL -> labelTa
        AppLanguage.HINDI -> labelHi
    }
}

enum class IncomeBracket(val maxAnnualInr: Long?, val labelEn: String, val labelTa: String, val labelHi: String) {
    UNKNOWN(null, "Prefer not to say", "சொல்ல விரும்பவில்லை", "बताना नहीं चाहते"),
    UNDER_1L(100_000L, "Below ₹1,00,000", "₹1 லட்சம் கீழ்", "₹1 लाख से कम"),
    UP_TO_2_5L(250_000L, "₹1L – ₹2.5L", "₹1 – ₹2.5 லட்சம்", "₹1 – ₹2.5 लाख"),
    UP_TO_5L(500_000L, "₹2.5L – ₹5L", "₹2.5 – ₹5 லட்சம்", "₹2.5 – ₹5 लाख"),
    UP_TO_8L(800_000L, "₹5L – ₹8L", "₹5 – ₹8 லட்சம்", "₹5 – ₹8 लाख"),
    ABOVE_8L(1_200_000L, "Above ₹8L", "₹8 லட்சம் மேல்", "₹8 लाख से अधिक");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.TAMIL -> labelTa
        AppLanguage.HINDI -> labelHi
    }
}

enum class HousingStatus(val labelEn: String, val labelTa: String, val labelHi: String) {
    UNKNOWN("Not specified", "குறிப்பிடப்படவில்லை", "निर्दिष्ट नहीं"),
    NO_PUCCA_HOUSE("Kutcha / No pucca house", "கூரை வீடு / வீடு இல்லை", "कच्चा घर / पक्का घर नहीं"),
    RENTED("Living on rent", "வாடகை வீடு", "किराए का घर"),
    OWN_HOUSE("Own pucca house", "சொந்த பக்கா வீடு", "स्वयं का पक्का घर"),
    OWN_LAND_NO_HOUSE("Own plot, no house", "நிலம் உள்ளது, வீடு இல்லை", "भूमि है, घर नहीं");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.TAMIL -> labelTa
        AppLanguage.HINDI -> labelHi
    }
}

enum class FamilyCircumstance(val labelEn: String, val labelTa: String, val labelHi: String) {
    WOMAN_HEAD("Woman applicant / head", "பெண் விண்ணப்பதாரர்", "महिला आवेदक / मुखिया"),
    PREGNANT_MOTHER("Expectant / lactating mother", "கர்ப்பிணி / தாய்மார்கள்", "गर्भवती / धात्री माता"),
    SENIOR_CITIZEN("Senior citizen (60+)", "மூத்த குடிமக்கள் (60+)", "वरिष्ठ नागरिक (60+)"),
    DISABILITY("Person with disability", "மாற்றுத்திறனாளி", "दिव्यांगजन"),
    WIDOW("Widow / Destitute woman", "விதவை / ஆதரவற்ற பெண்", "विधवा / निराश्रित महिला"),
    FIRST_GEN_GRADUATE("First-generation graduate", "முதல் தலைமுறை பட்டதாரி", "प्रथम पीढ़ी स्नातक"),
    GOVT_SCHOOL_STUDENT("Studied in Govt school (TN)", "அரசுப் பள்ளியில் பயின்றவர்", "सरकारी स्कूल में पढ़ाई"),
    SC_ST_OBC("SC / ST / BC / MBC / Minority", "SC / ST / BC / MBC / சிறுபான்மை", "SC / ST / OBC / अल्पसंख्यक");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.TAMIL -> labelTa
        AppLanguage.HINDI -> labelHi
    }
}

enum class EligibilityOutcome(val labelEn: String, val labelTa: String, val labelHi: String) {
    POTENTIALLY_ELIGIBLE("Potentially eligible", "தகுதி பெற வாய்ப்புள்ளது", "संभावित रूप से पात्र"),
    MORE_INFO_REQUIRED("More information required", "கூடுதல் தகவல் தேவை", "अधिक जानकारी आवश्यक"),
    LIKELY_NOT_ELIGIBLE("Likely not eligible", "தகுதி இல்லாமல் இருக்கலாம்", "संभवतः अपात्र"),
    CANNOT_DETERMINE("Cannot determine yet", "இப்போது தீர்மானிக்க இயலாது", "अभी निर्धारित नहीं किया जा सकता");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.TAMIL -> labelTa
        AppLanguage.HINDI -> labelHi
    }
}

data class SourceReference(
    val title: String,
    val url: String,
    val publisher: String,
    val verifiedDate: String
)

data class StructuredEligibilityRule(
    val requiresTamilNaduResident: Boolean = false,
    val allowedAreas: Set<AreaType> = setOf(AreaType.RURAL, AreaType.URBAN),
    val minAge: Int? = null,
    val maxAge: Int? = null,
    val maxAnnualIncomeInr: Long? = null,
    val allowedOccupations: Set<OccupationType> = emptySet(),
    val requiresNoPuccaHouse: Boolean = false,
    val requiresOwnHouseOrRoof: Boolean = false,
    val requiresAgriculturalLand: Boolean = false,
    val requiredCircumstancesAny: Set<FamilyCircumstance> = emptySet(),
    val specialNotes: String = ""
)

data class Scheme(
    val id: String,
    val schemeCode: String,
    val titleEn: String,
    val titleTa: String,
    val titleHi: String,
    val authority: SchemeAuthority,
    val departmentName: String,
    val categoryId: String,
    val assistanceType: AssistanceType,
    val operationalStatus: OperationalStatus,
    val verificationStatus: VerificationStatus = VerificationStatus.PUBLISHED_REFERENCE,
    val isRecentlyUpdated: Boolean = false,
    val objectiveEn: String,
    val objectiveTa: String,
    val objectiveHi: String,
    val benefitSummary: String,
    val targetBeneficiaries: String,
    val ageRestrictionLabel: String = "No strict age limit (verify portal)",
    val incomeRequirementLabel: String = "Refer official scheme guidelines",
    val eligibilityCriteria: List<String>,
    val exclusionConditions: List<String>,
    val requiredDocuments: List<String>,
    val applicationSteps: List<String>,
    val applicationMethod: String,
    val officialUrl: String,
    val helplineContact: String,
    val publicationInfo: String,
    val lastVerifiedDate: String,
    val sourceReferences: List<SourceReference>,
    val eligibilityRule: StructuredEligibilityRule,
    val keywords: List<String> = emptyList()
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.TAMIL -> titleTa
        AppLanguage.HINDI -> titleHi
    }

    fun objective(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> objectiveEn
        AppLanguage.TAMIL -> objectiveTa
        AppLanguage.HINDI -> objectiveHi
    }
}

data class CitizenProfileInput(
    val isTamilNaduResident: Boolean = true,
    val areaType: AreaType = AreaType.ANY,
    val age: Int? = null,
    val incomeBracket: IncomeBracket = IncomeBracket.UNKNOWN,
    val occupation: OccupationType = OccupationType.ANY,
    val housingStatus: HousingStatus = HousingStatus.UNKNOWN,
    val ownsAgriculturalLand: Boolean? = null,
    val circumstances: Set<FamilyCircumstance> = emptySet()
)

data class CriterionCheck(
    val label: String,
    val matched: Boolean?,
    val detail: String
)

data class EligibilityResult(
    val scheme: Scheme,
    val outcome: EligibilityOutcome,
    val explanation: String,
    val checks: List<CriterionCheck>
)

data class GovernmentSourceInfo(
    val id: String,
    val name: String,
    val domain: String,
    val url: String,
    val authority: SchemeAuthority,
    val coverage: String,
    val retrievalMethod: String
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val citedSchemes: List<Scheme> = emptyList(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

// --- Firestore Document Models (1:1 parity with firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredLanguage: String = "en",
    val residenceState: String = "Tamil Nadu",
    val areaType: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedSchemeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val schemeId: String = "",
    val schemeTitle: String = "",
    val authority: String = "CENTRAL",
    val officialUrl: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EligibilityCheckDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileSummary: String = "",
    val potentiallyEligibleCount: Long = 0L,
    val needsInfoCount: Long = 0L,
    val topSchemeIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)
