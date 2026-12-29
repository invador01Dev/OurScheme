package com.example.data.engine

import com.example.data.model.AppLanguage
import com.example.data.model.AreaType
import com.example.data.model.CitizenProfileInput
import com.example.data.model.CriterionCheck
import com.example.data.model.EligibilityOutcome
import com.example.data.model.EligibilityResult
import com.example.data.model.HousingStatus
import com.example.data.model.IncomeBracket
import com.example.data.model.OccupationType
import com.example.data.model.Scheme

object EligibilityEngine {

    fun evaluateAll(
        schemes: List<Scheme>,
        profile: CitizenProfileInput,
        lang: AppLanguage
    ): List<EligibilityResult> {
        return schemes.map { evaluate(it, profile, lang) }
            .sortedBy {
                when (it.outcome) {
                    EligibilityOutcome.POTENTIALLY_ELIGIBLE -> 0
                    EligibilityOutcome.MORE_INFO_REQUIRED -> 1
                    EligibilityOutcome.CANNOT_DETERMINE -> 2
                    EligibilityOutcome.LIKELY_NOT_ELIGIBLE -> 3
                }
            }
    }

    fun evaluate(
        scheme: Scheme,
        profile: CitizenProfileInput,
        lang: AppLanguage
    ): EligibilityResult {
        val rule = scheme.eligibilityRule
        val checks = mutableListOf<CriterionCheck>()

        var hasUnmet = false
        var hasUnknown = false

        // 1. State residency check
        if (rule.requiresTamilNaduResident) {
            val met = profile.isTamilNaduResident
            if (!met) hasUnmet = true
            checks.add(
                CriterionCheck(
                    label = "Residence",
                    matched = met,
                    detail = if (met) "Tamil Nadu resident matches requirement."
                    else "Applicable to Tamil Nadu residents only."
                )
            )
        }

        // 2. Rural / Urban area check
        if (rule.allowedAreas.size == 1) {
            val requiredArea = rule.allowedAreas.first()
            val met: Boolean? = if (profile.areaType == AreaType.ANY) null else profile.areaType == requiredArea
            if (met == false) hasUnmet = true
            if (met == null) hasUnknown = true
            checks.add(
                CriterionCheck(
                    label = "Area Type",
                    matched = met,
                    detail = when (met) {
                        true -> "Matches ${requiredArea.labelEn} requirement."
                        false -> "Requires ${requiredArea.labelEn} area classification."
                        null -> "Specify Rural or Urban to evaluate."
                    }
                )
            )
        }

        // 3. Age check
        if (rule.minAge != null || rule.maxAge != null) {
            val age = profile.age
            val met: Boolean? = when {
                age == null -> null
                rule.minAge != null && age < rule.minAge -> false
                rule.maxAge != null && age > rule.maxAge -> false
                else -> true
            }
            if (met == false) hasUnmet = true
            if (met == null) hasUnknown = true
            val rangeDesc = when {
                rule.minAge != null && rule.maxAge != null -> "${rule.minAge}–${rule.maxAge} yrs"
                rule.minAge != null -> "${rule.minAge}+ yrs"
                else -> "Up to ${rule.maxAge} yrs"
            }
            checks.add(
                CriterionCheck(
                    label = "Age ($rangeDesc)",
                    matched = met,
                    detail = when (met) {
                        true -> "Age $age falls within range."
                        false -> "Age $age is outside $rangeDesc."
                        null -> "Enter age to confirm."
                    }
                )
            )
        }

        // 4. Income ceiling check
        if (rule.maxAnnualIncomeInr != null) {
            val bracket = profile.incomeBracket
            val met: Boolean? = if (bracket == IncomeBracket.UNKNOWN) {
                null
            } else {
                val upper = bracket.maxAnnualInr ?: Long.MAX_VALUE
                if (upper <= rule.maxAnnualIncomeInr) true
                else if (bracket == IncomeBracket.ABOVE_8L && rule.maxAnnualIncomeInr < 800_000L) false
                else if (bracket == IncomeBracket.UP_TO_8L && rule.maxAnnualIncomeInr < 500_000L) false
                else if (bracket == IncomeBracket.UP_TO_5L && rule.maxAnnualIncomeInr < 250_000L) false
                else if (bracket == IncomeBracket.UP_TO_2_5L && rule.maxAnnualIncomeInr < 100_000L) false
                else null
            }
            if (met == false) hasUnmet = true
            if (met == null) hasUnknown = true
            val capLakhs = "%.1fL".format(rule.maxAnnualIncomeInr / 100_000.0)
            checks.add(
                CriterionCheck(
                    label = "Annual Income (≤ ₹$capLakhs)",
                    matched = met,
                    detail = when (met) {
                        true -> "Selected bracket (${bracket.labelEn}) appears within guideline."
                        false -> "Selected bracket exceeds indicative ceiling of ₹$capLakhs."
                        null -> "Confirm exact family income against official guidelines."
                    }
                )
            )
        }

        // 5. Occupation check
        if (rule.allowedOccupations.isNotEmpty()) {
            val met: Boolean? = if (profile.occupation == OccupationType.ANY) {
                null
            } else {
                profile.occupation in rule.allowedOccupations
            }
            if (met == false) hasUnmet = true
            if (met == null) hasUnknown = true
            val expected = rule.allowedOccupations.joinToString(" / ") { it.labelEn }
            checks.add(
                CriterionCheck(
                    label = "Occupation",
                    matched = met,
                    detail = when (met) {
                        true -> "${profile.occupation.labelEn} matches target group."
                        false -> "Intended primarily for: $expected."
                        null -> "Select occupation to confirm ($expected)."
                    }
                )
            )
        }

        // 6. Housing status check
        if (rule.requiresNoPuccaHouse) {
            val met: Boolean? = when (profile.housingStatus) {
                HousingStatus.UNKNOWN -> null
                HousingStatus.OWN_HOUSE -> false
                HousingStatus.NO_PUCCA_HOUSE, HousingStatus.RENTED, HousingStatus.OWN_LAND_NO_HOUSE -> true
            }
            if (met == false) hasUnmet = true
            if (met == null) hasUnknown = true
            checks.add(
                CriterionCheck(
                    label = "Housing Status",
                    matched = met,
                    detail = when (met) {
                        true -> "Indicates potential housing need."
                        false -> "Applicants owning a pucca house are typically excluded."
                        null -> "Specify current housing status."
                    }
                )
            )
        }

        if (rule.requiresOwnHouseOrRoof) {
            val met: Boolean? = when (profile.housingStatus) {
                HousingStatus.UNKNOWN -> null
                HousingStatus.OWN_HOUSE -> true
                HousingStatus.RENTED, HousingStatus.NO_PUCCA_HOUSE, HousingStatus.OWN_LAND_NO_HOUSE -> false
            }
            if (met == false) hasUnmet = true
            if (met == null) hasUnknown = true
            checks.add(
                CriterionCheck(
                    label = "Owned Roof / House",
                    matched = met,
                    detail = when (met) {
                        true -> "Own house available for rooftop solar installation."
                        false -> "Requires owning a house with suitable roof & domestic meter."
                        null -> "Specify whether you own a house with a roof."
                    }
                )
            )
        }

        // 7. Agricultural land check
        if (rule.requiresAgriculturalLand) {
            val met = profile.ownsAgriculturalLand
            if (met == false) hasUnmet = true
            if (met == null) hasUnknown = true
            checks.add(
                CriterionCheck(
                    label = "Agricultural Land",
                    matched = met,
                    detail = when (met) {
                        true -> "Landholding requirement indicated as met."
                        false -> "Requires cultivable agricultural land in official records."
                        null -> "Specify if household owns agricultural land."
                    }
                )
            )
        }

        // 8. Family circumstances check
        if (rule.requiredCircumstancesAny.isNotEmpty()) {
            val met: Boolean? = if (profile.circumstances.isEmpty()) {
                null
            } else {
                rule.requiredCircumstancesAny.any { it in profile.circumstances }
            }
            if (met == false) hasUnmet = true
            if (met == null) hasUnknown = true
            val reqLabels = rule.requiredCircumstancesAny.joinToString(" / ") { it.labelEn }
            checks.add(
                CriterionCheck(
                    label = "Special Criterion",
                    matched = met,
                    detail = when (met) {
                        true -> "Selected household criterion matches."
                        false -> "Targets: $reqLabels."
                        null -> "Confirm if applicable: $reqLabels."
                    }
                )
            )
        }

        val outcome = when {
            checks.isEmpty() -> EligibilityOutcome.CANNOT_DETERMINE
            hasUnmet -> EligibilityOutcome.LIKELY_NOT_ELIGIBLE
            hasUnknown -> EligibilityOutcome.MORE_INFO_REQUIRED
            else -> EligibilityOutcome.POTENTIALLY_ELIGIBLE
        }

        val explanation = buildString {
            when (outcome) {
                EligibilityOutcome.POTENTIALLY_ELIGIBLE ->
                    append("Based on the details provided, you appear to align with key screening criteria. Official approval depends on document verification.")
                EligibilityOutcome.MORE_INFO_REQUIRED ->
                    append("No disqualifying criteria found, but more profile details are needed to assess alignment accurately.")
                EligibilityOutcome.LIKELY_NOT_ELIGIBLE ->
                    append("One or more key screening criteria do not match your current inputs. Confirm exceptions on the official portal.")
                EligibilityOutcome.CANNOT_DETERMINE ->
                    append("Cannot determine from available inputs. Review official department guidelines.")
            }
            if (rule.specialNotes.isNotBlank()) {
                append(" Note: ${rule.specialNotes}")
            }
        }

        return EligibilityResult(
            scheme = scheme,
            outcome = outcome,
            explanation = explanation,
            checks = checks
        )
    }
}
