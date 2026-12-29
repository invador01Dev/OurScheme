package com.example.data.catalog

import com.example.data.model.GovernmentSourceInfo
import com.example.data.model.SchemeAuthority

object GovernmentSourceRegistry {
    val verificationWorkflowStages = listOf(
        "Discovered",
        "Extracted",
        "Pending Verification",
        "Approved",
        "Published"
    )

    val sources: List<GovernmentSourceInfo> = listOf(
        // Central Government Discovery & Core Portals
        GovernmentSourceInfo("src_myscheme", "myScheme National Platform", "myscheme.gov.in", "https://www.myscheme.gov.in", SchemeAuthority.CENTRAL, "Central & State scheme directory", "Official Portal / Permitted Datasets"),
        GovernmentSourceInfo("src_indiagov", "National Portal of India", "india.gov.in", "https://www.india.gov.in", SchemeAuthority.CENTRAL, "Official citizen services index", "Manual Verification & Official Notices"),

        // Women Entrepreneurship & Livelihoods
        GovernmentSourceInfo("src_standup", "Stand-Up India Portal", "standupmitra.in", "https://www.standupmitra.in", SchemeAuthority.CENTRAL, "Women & SC/ST entrepreneur loans", "Official Portal Verification"),
        GovernmentSourceInfo("src_nrlm", "DAY-NRLM (Aajeevika)", "aajeevika.gov.in", "https://aajeevika.gov.in", SchemeAuthority.CENTRAL, "Rural SHG & women livelihoods", "Official Portal Verification"),
        GovernmentSourceInfo("src_vishwakarma", "PM Vishwakarma Portal", "pmvishwakarma.gov.in", "https://pmvishwakarma.gov.in", SchemeAuthority.CENTRAL, "Traditional artisans, tailors & craftspeople", "Official Portal Verification"),
        GovernmentSourceInfo("src_tn_mahalir", "TNCDW / Mahalir Thittam", "tamilnadumahalir.org", "https://www.tamilnadumahalir.org", SchemeAuthority.TAMIL_NADU, "TN women SHG & micro-enterprise", "Official Portal Verification"),
        GovernmentSourceInfo("src_tn_kmut", "Kalaignar Magalir Urimai Thogai", "kmut.tn.gov.in", "https://kmut.tn.gov.in", SchemeAuthority.TAMIL_NADU, "Women family head monthly support", "Official Portal Verification"),

        // Agriculture, Fisheries & Allied Sectors
        GovernmentSourceInfo("src_pmkisan", "PM-KISAN Portal", "pmkisan.gov.in", "https://pmkisan.gov.in", SchemeAuthority.CENTRAL, "Direct farmer income support", "Official Portal Verification"),
        GovernmentSourceInfo("src_pmfby", "PMFBY Crop Insurance", "pmfby.gov.in", "https://pmfby.gov.in", SchemeAuthority.CENTRAL, "Crop insurance for farmers", "Official Portal Verification"),
        GovernmentSourceInfo("src_pmkusum", "PM-KUSUM Portal (MNRE)", "pmkusum.mnre.gov.in", "https://pmkusum.mnre.gov.in", SchemeAuthority.CENTRAL, "Solar agricultural pumps & feeders", "Official Portal Verification"),
        GovernmentSourceInfo("src_smam", "DBT in Agriculture / SMAM", "agrimachinery.nic.in", "https://agrimachinery.nic.in", SchemeAuthority.CENTRAL, "Farm mechanisation & tractor subsidies", "Official Portal Verification"),
        GovernmentSourceInfo("src_enam", "e-NAM National Agri Market", "enam.gov.in", "https://www.enam.gov.in", SchemeAuthority.CENTRAL, "Online agri trading & FPO market access", "Official Portal Verification"),
        GovernmentSourceInfo("src_maandhan", "Maandhan Pension Portal", "maandhan.in", "https://maandhan.in", SchemeAuthority.CENTRAL, "PM-KMY farmer & PM-SYM worker pensions", "Official Portal Verification"),
        GovernmentSourceInfo("src_pmmsy", "PMMSY Fisheries Portal", "pmmsy.dof.gov.in", "https://pmmsy.dof.gov.in", SchemeAuthority.CENTRAL, "Fisheries, aquaculture & fisher welfare", "Official Portal Verification"),
        GovernmentSourceInfo("src_ahidf", "AHIDF Portal (DAHD)", "ahidf.udyamimitra.in", "https://ahidf.udyamimitra.in", SchemeAuthority.CENTRAL, "Dairy, poultry & livestock infrastructure", "Official Portal Verification"),
        GovernmentSourceInfo("src_dahd", "Dept of Animal Husbandry & Dairying", "dahd.nic.in", "https://dahd.nic.in", SchemeAuthority.CENTRAL, "National Livestock Mission & dairy policy", "Official Guidelines Review"),
        GovernmentSourceInfo("src_tn_agri", "TN Agriculture & Farmers Welfare", "tnagrisnet.tn.gov.in", "https://www.tnagrisnet.tn.gov.in", SchemeAuthority.TAMIL_NADU, "Horticulture, micro-irrigation & TN agri", "Official Portal Verification"),

        // MSME, Startup & Business Development
        GovernmentSourceInfo("src_kvic", "PMEGP e-Portal (KVIC)", "kviconline.gov.in", "https://www.kviconline.gov.in", SchemeAuthority.CENTRAL, "Micro-enterprise capital subsidy", "Official Portal Verification"),
        GovernmentSourceInfo("src_mudra", "PM MUDRA Yojana", "mudra.org.in", "https://www.mudra.org.in", SchemeAuthority.CENTRAL, "Collateral-free micro-business loans", "Official Portal Verification"),
        GovernmentSourceInfo("src_cgtmse", "CGTMSE Credit Guarantee", "cgtmse.in", "https://www.cgtmse.in", SchemeAuthority.CENTRAL, "MSME collateral-free credit guarantee", "Official Portal Verification"),
        GovernmentSourceInfo("src_sisfs", "Startup India Seed Fund", "seedfund.startupindia.gov.in", "https://seedfund.startupindia.gov.in", SchemeAuthority.CENTRAL, "Early-stage startup grants & seed debt", "Official Portal Verification"),
        GovernmentSourceInfo("src_startuptn", "StartupTN Portal", "startuptn.in", "https://startuptn.in", SchemeAuthority.TAMIL_NADU, "TANSEED grants & TN startup ecosystem", "Official Portal Verification"),
        GovernmentSourceInfo("src_tn_msme", "MSME Online Tamil Nadu", "msmeonline.tn.gov.in", "https://msmeonline.tn.gov.in", SchemeAuthority.TAMIL_NADU, "UYEGP, NEEDS & TN entrepreneurship", "Official Portal Verification"),

        // Education & Skills
        GovernmentSourceInfo("src_nsp", "National Scholarship Portal", "scholarships.gov.in", "https://scholarships.gov.in", SchemeAuthority.CENTRAL, "Central, AICTE & State scholarships", "Official Academic Window Notices"),
        GovernmentSourceInfo("src_tnea", "TNEA Online (Tamil Nadu)", "tneaonline.org", "https://www.tneaonline.org", SchemeAuthority.TAMIL_NADU, "TN engineering & first-gen fee concession", "Official Counselling Guidelines"),
        GovernmentSourceInfo("src_skillindia", "Skill India Digital Hub", "skillindiadigital.gov.in", "https://www.skillindiadigital.gov.in", SchemeAuthority.CENTRAL, "PMKVY 4.0 vocational training & skilling", "Official Portal Verification"),
        GovernmentSourceInfo("src_naps", "Apprenticeship India (NAPS)", "apprenticeshipindia.gov.in", "https://www.apprenticeshipindia.gov.in", SchemeAuthority.CENTRAL, "Paid youth apprenticeships & stipends", "Official Portal Verification"),
        GovernmentSourceInfo("src_naanmudhalvan", "Naan Mudhalvan (TNSDC)", "naanmudhalvan.tn.gov.in", "https://www.naanmudhalvan.tn.gov.in", SchemeAuthority.TAMIL_NADU, "TN student & youth skill development", "Official Portal Verification"),

        // Health, Maternity & Social Security
        GovernmentSourceInfo("src_pmjay", "Ayushman Bharat PM-JAY", "pmjay.gov.in", "https://pmjay.gov.in", SchemeAuthority.CENTRAL, "National Health Protection (NHA)", "Official Portal Verification"),
        GovernmentSourceInfo("src_tn_cmchis", "CMCHIS Tamil Nadu", "cmchistn.com", "https://www.cmchistn.com", SchemeAuthority.TAMIL_NADU, "TN Chief Minister's Health Insurance", "Official Portal Verification"),
        GovernmentSourceInfo("src_pmmvy", "PMMVY Maternity Portal", "pmmvy.wcd.gov.in", "https://pmmvy.wcd.gov.in", SchemeAuthority.CENTRAL, "Central maternity cash benefit", "Official Portal Verification"),
        GovernmentSourceInfo("src_picme", "PICME / TN Health (MRMBS)", "picme.tn.gov.in", "https://picme.tn.gov.in", SchemeAuthority.TAMIL_NADU, "TN maternity & maternal health benefit", "Official Portal Verification"),
        GovernmentSourceInfo("src_tnuwwb", "TN Construction Workers Board", "tnuwwb.tn.gov.in", "https://tnuwwb.tn.gov.in", SchemeAuthority.TAMIL_NADU, "Unorganised & construction worker welfare", "Official Portal Verification"),
        GovernmentSourceInfo("src_tnpds", "TNPDS / NFSA Ration Portal", "tnpds.gov.in", "https://www.tnpds.gov.in", SchemeAuthority.TAMIL_NADU, "Smart ration cards & food security", "Official Portal Verification"),

        // Housing, Solar & Infrastructure
        GovernmentSourceInfo("src_pmayg", "PMAY-Gramin Portal", "pmayg.nic.in", "https://pmayg.nic.in", SchemeAuthority.CENTRAL, "Rural Housing (MoRD)", "Official Guidelines PDF Review"),
        GovernmentSourceInfo("src_pmay_urban", "PMAY-Urban 2.0 Portal", "pmay-urban.gov.in", "https://pmay-urban.gov.in", SchemeAuthority.CENTRAL, "Urban Housing (MoHUA)", "Official Guidelines PDF Review"),
        GovernmentSourceInfo("src_pmsuryaghar", "PM Surya Ghar Portal", "pmsuryaghar.gov.in", "https://pmsuryaghar.gov.in", SchemeAuthority.CENTRAL, "Rooftop Solar Subsidy (MNRE)", "Official Portal Verification"),
        GovernmentSourceInfo("src_jjm", "Jal Jeevan Mission", "jaljeevanmission.gov.in", "https://jaljeevanmission.gov.in", SchemeAuthority.CENTRAL, "Rural household tap water connections", "Official Portal Verification"),
        GovernmentSourceInfo("src_sbmg", "Swachh Bharat Mission (G)", "swachhbharatmission.ddws.gov.in", "https://swachhbharatmission.ddws.gov.in", SchemeAuthority.CENTRAL, "Household toilet & rural sanitation", "Official Portal Verification"),
        GovernmentSourceInfo("src_tn_gov", "Tamil Nadu Government Portal", "tn.gov.in", "https://www.tn.gov.in", SchemeAuthority.TAMIL_NADU, "State departments, G.O.s & welfare", "Official G.O. & Department Review"),
        GovernmentSourceInfo("src_tn_rd", "TN Rural Development & Panchayat Raj", "tnrd.tn.gov.in", "https://www.tnrd.tn.gov.in", SchemeAuthority.TAMIL_NADU, "Rural housing & village infrastructure", "Official Guidelines Verification")
    )
}
