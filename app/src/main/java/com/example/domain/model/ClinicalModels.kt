package com.example.domain.model

enum class QueryMode(val label: String, val shortHint: String) {
    ASK("Ask", "All-in-one: studies, guidelines, drug labels & CME"),
    GUIDELINES("Guidelines", "ICMR, MoHFW, IPS, WHO & specialty CPGs"),
    DRUG_INFO("Drug Info", "Dosing, renal/hepatic, warnings, NLEM"),
    INTERACTIONS("Interactions", "Multi-drug severity & mechanism check"),
    COMPARE("Compare", "Side-by-side interventions & effect sizes")
}

enum class ClinicalSpecialty(
    val displayName: String,
    val queryBias: String,
    val indianSocietyHint: String
) {
    ALL("All Specialties", "", "ICMR MoHFW WHO India"),
    PSYCHIATRY("Psychiatry", "psychiatry mental health", "Indian Psychiatric Society IPS CPG"),
    MEDICINE("Medicine", "internal medicine", "API Association of Physicians of India ICMR"),
    PAEDIATRICS("Paediatrics", "pediatrics children neonates", "IAP Indian Academy of Pediatrics"),
    OB_GYN("Ob-Gyn", "obstetrics gynecology pregnancy", "FOGSI MoHFW maternal health"),
    SURGERY("Surgery", "surgery perioperative", "ASI Association of Surgeons of India"),
    CARDIOLOGY("Cardiology", "cardiology cardiovascular", "CSI Cardiological Society of India"),
    NEUROLOGY("Neurology", "neurology stroke epilepsy", "IAN Indian Academy of Neurology"),
    INFECTIOUS_DISEASE("Infectious Disease", "infectious disease antimicrobial TB dengue", "ICMR AMR NTEP NCDC NVBDCP"),
    EMERGENCY("Emergency", "emergency medicine resuscitation toxicology", "AIIMS trauma emergency protocol India"),
    DERMATOLOGY("Dermatology", "dermatology skin", "IADVL Indian Association of Dermatologists"),
    PUBLIC_HEALTH("Public Health", "public health epidemiology immunization", "MoHFW NCDC NHM UIP India")
}

enum class EvidenceLevel(
    val label: String,
    val weight: Double
) {
    GUIDELINE("Guideline", 1.35),
    SYSTEMATIC_REVIEW("Systematic Review / MA", 1.30),
    RCT("RCT", 1.18),
    LABEL_REGULATORY("Label / Regulatory", 1.15),
    CLINICAL_TRIAL("Clinical Trial", 1.02),
    COHORT("Cohort", 0.95),
    CASE_CONTROL("Case-Control", 0.85),
    CASE_SERIES("Case Series / Report", 0.72),
    PREPRINT("Preprint (Not Peer-Reviewed)", 0.55),
    OTHER("Peer-Reviewed Literature", 0.88)
}

enum class SourceType(val displayName: String) {
    PUBMED("PubMed"),
    EUROPE_PMC("Europe PMC"),
    CLINICAL_TRIALS("ClinicalTrials.gov"),
    OPEN_FDA("openFDA"),
    DAILYMED("DailyMed"),
    INDIA_GUIDELINE("India / WHO Guidelines")
}

enum class ConfidenceLevel(val label: String) {
    HIGH("High Confidence"),
    MODERATE("Moderate Confidence"),
    LOW("Low Confidence")
}

enum class FeedbackVote {
    NONE, UP, DOWN
}

data class RetrievedSource(
    val id: String,
    val displayIndex: Int,
    val sourceType: SourceType,
    val title: String,
    val authors: String,
    val journal: String,
    val year: Int?,
    val pmid: String? = null,
    val doi: String? = null,
    val nctId: String? = null,
    val url: String,
    val abstractText: String,
    val evidenceLevel: EvidenceLevel,
    val isPreprint: Boolean = false,
    val relevanceScore: Double = 0.0,
    val supportingSnippet: String = ""
) {
    val externalIdentifierLabel: String
        get() = when {
            !pmid.isNullOrBlank() -> "PMID: $pmid"
            !nctId.isNullOrBlank() -> nctId
            !doi.isNullOrBlank() -> "DOI: $doi"
            else -> sourceType.displayName
        }
}

sealed interface SourceOutcome {
    data class Success(val count: Int) : SourceOutcome
    data class Failed(val reason: String) : SourceOutcome
    data object TimedOut : SourceOutcome
    data object Skipped : SourceOutcome
}

data class SourceStatusEntry(
    val sourceType: SourceType,
    val outcome: SourceOutcome
)

data class PicoElements(
    val population: String = "",
    val intervention: String = "",
    val comparator: String = "",
    val outcome: String = ""
)

data class QueryAnalysis(
    val questionType: String,
    val englishQuery: String,
    val originalLanguage: String = "English",
    val pico: PicoElements = PicoElements(),
    val searchQueries: List<String> = emptyList(),
    val needsIndiaContext: Boolean = true,
    val drugNames: List<String> = emptyList(),
    val isRedFlagEmergency: Boolean = false,
    val isHarmfulRequest: Boolean = false,
    val redFlagReason: String = "",
    val refusalReason: String = ""
)

data class CitedPoint(
    val text: String,
    val sourceIds: List<String>
)

data class StructuredDrugCard(
    val drugName: String,
    val drugClass: String = "",
    val mechanism: String = "",
    val indications: String = "",
    val adultDosing: String = "",
    val paediatricDosing: String = "",
    val renalAdjustment: String = "",
    val hepaticAdjustment: String = "",
    val contraindications: String = "",
    val keyInteractions: String = "",
    val pregnancyLactation: String = "",
    val monitoring: String = "",
    val boxedWarnings: String = "",
    val indianBrandsAndNlem: String = "",
    val sourceIds: List<String> = emptyList()
)

data class ComparisonRow(
    val dimension: String,
    val optionA: String,
    val optionB: String,
    val sourceIds: List<String> = emptyList()
)

data class InteractionFinding(
    val drugPair: String,
    val severity: String, // Major, Moderate, Minor, None Found
    val summary: String,
    val management: String,
    val sourceIds: List<String> = emptyList()
)

data class ClinicalQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String,
    val sourceIds: List<String> = emptyList()
)

data class SynthesizedAnswer(
    val bottomLine: String,
    val bottomLineSourceIds: List<String>,
    val keyPoints: List<CitedPoint>,
    val evidenceSummary: String,
    val evidenceSummarySourceIds: List<String>,
    val indiaContext: String? = null,
    val indiaContextSourceIds: List<String> = emptyList(),
    val dosingAndSafety: String? = null,
    val dosingAndSafetySourceIds: List<String> = emptyList(),
    val clinicalPearls: List<CitedPoint> = emptyList(),
    val conflictsOrUncertainty: String = "",
    val conflictsSourceIds: List<String> = emptyList(),
    val confidence: ConfidenceLevel = ConfidenceLevel.MODERATE,
    val confidenceReason: String = "",
    val followUpQuestions: List<String> = emptyList(),
    val insufficientEvidence: Boolean = false,
    val drugCard: StructuredDrugCard? = null,
    val comparisonOptionAName: String? = null,
    val comparisonOptionBName: String? = null,
    val comparisonRows: List<ComparisonRow> = emptyList(),
    val interactionFindings: List<InteractionFinding> = emptyList(),
    val quizQuestion: ClinicalQuizQuestion? = null
)

data class ValidationCheckItem(
    val label: String,
    val passed: Boolean,
    val detail: String = ""
)

data class ValidationReport(
    val totalClaims: Int,
    val keptClaims: Int,
    val strippedClaims: Int,
    val retriedOnce: Boolean,
    val invalidSourceIdsFound: List<String> = emptyList(),
    val citationIntegrityPercent: Int = if (totalClaims > 0) ((keptClaims * 100) / totalClaims) else 100,
    val guidelineSourceCount: Int = 0,
    val metaOrRctCount: Int = 0,
    val regulatoryLabelCount: Int = 0,
    val clinicalTrialCount: Int = 0,
    val preprintCount: Int = 0,
    val checks: List<ValidationCheckItem> = emptyList()
)

data class ClinicalAnswerRecord(
    val id: String,
    val query: String,
    val mode: QueryMode,
    val specialty: ClinicalSpecialty,
    val searchedAtEpochMs: Long,
    val analysis: QueryAnalysis,
    val sources: List<RetrievedSource>,
    val sourceStatuses: List<SourceStatusEntry>,
    val answer: SynthesizedAnswer,
    val validationReport: ValidationReport,
    val translatedHindi: String? = null,
    val translatedGujarati: String? = null,
    val isSaved: Boolean = false,
    val feedback: FeedbackVote = FeedbackVote.NONE,
    val fromCache: Boolean = false,
    val modelUsed: String = ""
)

enum class PipelineStage(val message: String) {
    IDLE(""),
    UNDERSTANDING("Analysing clinical query & PICO…"),
    RETRIEVING("Searching PubMed, Europe PMC, Trials, Drug Labels & Indian Guidelines…"),
    RERANKING("Deduplicating, grading & ranking clinical evidence…"),
    SYNTHESIZING("Synthesising strictly cited clinical answer…"),
    VALIDATING("Validating every citation against retrieved sources…"),
    RETRYING_RATE_LIMIT("Rate limit reached — retrying automatically…"),
    DONE("Complete")
}
