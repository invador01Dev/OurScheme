package com.example.data.catalog

import com.example.data.model.Scheme

/**
 * Aggregated curated reference catalogue of 46 real Central Government and Tamil Nadu Government
 * welfare, entrepreneurship, subsidy, loan, insurance, pension, education, health, and
 * infrastructure schemes. Clearly labelled as reference data for guided discovery.
 */
object VerifiedSchemeCatalog {

    val allSchemes: List<Scheme> =
        CentralAndTnCatalogPart1.schemes + CentralAndTnCatalogPart2.schemes

    fun findById(id: String): Scheme? = allSchemes.firstOrNull { it.id == id }
}
