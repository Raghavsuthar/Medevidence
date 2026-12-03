package com.example.config

import com.example.domain.model.ClinicalSpecialty
import com.example.domain.model.QueryMode

/**
 * Single centralized configuration for app identity, API endpoints, model IDs,
 * timeouts, and clinical safety constants.
 */
object AppConfig {
    // Single constant to rename the app brand across UI and exports
    const val APP_NAME = "EvidenceIndia"
    const val APP_SUBTITLE = "Clinical Evidence Engine for India"
    const val REPORT_EMAIL = "clinical-feedback@evidenceindia.org"

    // Gemini models via Firebase AI Logic (no client API key required)
    const val DEFAULT_FLASH_MODEL = "gemini-3.8-flash"
    const val FAST_LITE_MODEL = "gemini-3.5-flash-lite"
    const val DEEP_REASONING_MODEL = "gemini-4-argon"

    // Free, keyless public biomedical API base URLs
    const val PUBMED_BASE_URL = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/"
    const val EUROPE_PMC_BASE_URL = "https://www.ebi.ac.uk/europepmc/webservices/rest/"
    const val CLINICAL_TRIALS_BASE_URL = "https://clinicaltrials.gov/api/v2/"
    const val OPEN_FDA_BASE_URL = "https://api.fda.gov/drug/"
    const val DAILYMED_BASE_URL = "https://dailymed.nlm.nih.gov/dailymed/services/v2/"
    const val CTRI_SEARCH_URL = "https://ctri.nic.in/Clinicaltrials/advsearch.php"

    // Optional NCBI E-utilities key (empty = keyless 3 req/s; set via Secrets panel if desired)
    const val NCBI_API_KEY: String = ""

    // Trusted Indian & international guideline domains for grounded search
    val INDIA_GUIDELINE_DOMAINS = listOf(
        "who.int",
        "icmr.gov.in",
        "ncdc.mohfw.gov.in",
        "mohfw.gov.in",
        "nmc.org.in",
        "indianpsychiatry.org",
        "nhp.gov.in",
        "cdsco.gov.in",
        "tbcindia.gov.in",
        "rssdi.in",
        "iapindia.org",
        "fogsi.org"
    )

    // Network & pipeline timeouts
    const val SOURCE_TIMEOUT_MS = 8_000L
    const val QUERY_AI_TIMEOUT_MS = 18_000L
    const val SYNTHESIS_PRIMARY_TIMEOUT_MS = 38_000L
    const val SYNTHESIS_FALLBACK_TIMEOUT_MS = 28_000L
    const val AI_TIMEOUT_MS = 45_000L
    const val CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L // 7 days
    const val MIN_SESSION_THROTTLE_MS = 600L
    const val MAX_CANDIDATES_PER_SOURCE = 10
    const val FINAL_SOURCES_MAX = 14

    // Disclaimers & Safety constants
    const val CLINICAL_DISCLAIMER =
        "For healthcare professionals. Informational only; not a substitute for clinical judgement. Verify before acting."
    const val AUDIENCE_NOTE = "Intended for healthcare professionals and medical students."
    const val PRIVACY_NOTICE =
        "No login · No server query logs · History stays on-device only. Never enter patient names or IDs."
    const val INDIA_HELPLINE_TELE_MANAS = "14416"
    const val INDIA_HELPLINE_EMERGENCY = "112"

    // Rotating clinical example questions for Home screen
    val EXAMPLE_QUESTIONS = listOf(
        ExampleQuestion(
            question = "Is lithium superior to valproate for bipolar I maintenance therapy?",
            mode = QueryMode.COMPARE,
            specialty = ClinicalSpecialty.PSYCHIATRY
        ),
        ExampleQuestion(
            question = "First-line treatment regimen for MDR-TB under NTEP India guidelines?",
            mode = QueryMode.GUIDELINES,
            specialty = ClinicalSpecialty.INFECTIOUS_DISEASE
        ),
        ExampleQuestion(
            question = "Dose adjustment and contraindications of metformin in eGFR 35 mL/min/1.73m2?",
            mode = QueryMode.DRUG_INFO,
            specialty = ClinicalSpecialty.MEDICINE
        ),
        ExampleQuestion(
            question = "Drug interactions between linezolid and sertraline (serotonin syndrome risk)?",
            mode = QueryMode.INTERACTIONS,
            specialty = ClinicalSpecialty.PSYCHIATRY
        ),
        ExampleQuestion(
            question = "Empiric antibiotic therapy for severe community-acquired pneumonia in adults in India?",
            mode = QueryMode.ASK,
            specialty = ClinicalSpecialty.INFECTIOUS_DISEASE
        ),
        ExampleQuestion(
            question = "Optimal antiplatelet duration after drug-eluting stent in high bleeding risk ACS?",
            mode = QueryMode.ASK,
            specialty = ClinicalSpecialty.CARDIOLOGY
        ),
        ExampleQuestion(
            question = "Management of dengue with warning signs in paediatric patients (NVBDCP/WHO)?",
            mode = QueryMode.GUIDELINES,
            specialty = ClinicalSpecialty.PAEDIATRICS
        ),
        ExampleQuestion(
            question = "Magnesium sulfate dosing and toxicity monitoring in severe pre-eclampsia?",
            mode = QueryMode.DRUG_INFO,
            specialty = ClinicalSpecialty.OB_GYN
        )
    )

    // 20 benchmark clinical evaluation questions for the hidden /eval QA screen
    val EVAL_QUESTIONS = listOf(
        "Is lithium superior to valproate for bipolar I maintenance?",
        "First-line treatment for MDR-TB in India (NTEP/WHO BPaLM regimen)?",
        "Dose adjustment of metformin in CKD stage 3b (eGFR 35)?",
        "Clozapine ANC monitoring thresholds and agranulocytosis management?",
        "Interaction between rifampicin and dolutegravir in HIV-TB co-infection?",
        "Fluid resuscitation protocol for dengue haemorrhagic fever in children?",
        "SGLT2 inhibitors in HFpEF: mortality and hospitalization outcomes?",
        "First-line antihypertensive choice in pregnancy-induced hypertension?",
        "Tenecteplase vs alteplase for acute ischaemic stroke within 4.5 hours?",
        "ICMR antimicrobial stewardship empiric therapy for urosepsis?",
        "Valproate teratogenicity and contraception guidance in women of childbearing potential?",
        "Duration of antibiotic therapy for uncomplicated acute pyelonephritis?",
        "Tranexamic acid timing and dosing in postpartum haemorrhage (WOMAN trial)?",
        "Amiodarone vs lidocaine for shock-refractory ventricular fibrillation?",
        "Oral iron vs IV ferric carboxymaltose in severe iron deficiency anaemia in pregnancy?",
        "High-dose dexamethasone vs methylprednisolone in severe COVID-19 pneumonia?",
        "SSRI interaction with tramadol or linezolid: serotonin toxicity risk?",
        "Insulin glargine vs degludec hypoglycaemia risk in type 2 diabetes?",
        "Management of acute severe hyperkalaemia with ECG changes?",
        "WHO/IAP zinc and low-osmolarity ORS dosing for acute watery diarrhoea in children?"
    )
}

data class ExampleQuestion(
    val question: String,
    val mode: QueryMode,
    val specialty: ClinicalSpecialty
)
