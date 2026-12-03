package com.example

import com.example.domain.engine.SafetyGuardrails
import com.example.domain.engine.SourceReranker
import com.example.domain.model.EvidenceLevel
import com.example.domain.model.PicoElements
import com.example.domain.model.QueryAnalysis
import com.example.domain.model.QueryMode
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceRerankerTest {

    @Test
    fun deduplicatesByDoiAndPmidAndRanksGuidelinesAbovePreprints() {
        val analysis = QueryAnalysis(
            questionType = "guideline",
            englishQuery = "MDR-TB first line BPaLM regimen India NTEP",
            pico = PicoElements(population = "MDR-TB", intervention = "BPaLM regimen", outcome = "cure"),
            needsIndiaContext = true
        )

        val candidates = listOf(
            RetrievedSource(
                id = "", displayIndex = 0, sourceType = SourceType.EUROPE_PMC,
                title = "Preprint study on MDR-TB regimen", authors = "A", journal = "medRxiv",
                year = 2025, doi = "10.1101/mdrtb.1", url = "https://europepmc.org/1",
                abstractText = "Early preprint findings on MDR-TB BPaLM regimen.",
                evidenceLevel = EvidenceLevel.PREPRINT, isPreprint = true
            ),
            RetrievedSource(
                id = "", displayIndex = 0, sourceType = SourceType.PUBMED,
                title = "WHO consolidated guidelines on MDR-TB BPaLM regimen", authors = "WHO", journal = "WHO",
                year = 2025, pmid = "40000001", doi = "10.1000/who.mdrtb", url = "https://pubmed.ncbi.nlm.nih.gov/40000001/",
                abstractText = "BPaLM is recommended for MDR-TB patients.",
                evidenceLevel = EvidenceLevel.GUIDELINE
            ),
            // Duplicate of above by DOI
            RetrievedSource(
                id = "", displayIndex = 0, sourceType = SourceType.EUROPE_PMC,
                title = "WHO consolidated guidelines on MDR-TB BPaLM regimen", authors = "WHO", journal = "WHO",
                year = 2025, doi = "10.1000/who.mdrtb", url = "https://europepmc.org/dup",
                abstractText = "Duplicate record.",
                evidenceLevel = EvidenceLevel.GUIDELINE
            ),
            RetrievedSource(
                id = "", displayIndex = 0, sourceType = SourceType.INDIA_GUIDELINE,
                title = "NTEP India PMDT Guidelines for MDR-TB BPaLM", authors = "MoHFW India", journal = "tbcindia.gov.in",
                year = 2025, url = "https://tbcindia.gov.in/pmdt",
                abstractText = "NTEP India adopts BPaLM regimen for MDR-TB.",
                evidenceLevel = EvidenceLevel.GUIDELINE
            )
        )

        val ranked = SourceReranker.deduplicateAndRerank(
            candidates = candidates,
            analysis = analysis,
            mode = QueryMode.GUIDELINES,
            currentYear = 2026
        )

        assertEquals(3, ranked.size) // 1 duplicate removed
        assertEquals("S1", ranked[0].id)
        assertEquals(1, ranked[0].displayIndex)
        assertEquals(SourceType.INDIA_GUIDELINE, ranked[0].sourceType)
        assertEquals(EvidenceLevel.PREPRINT, ranked.last().evidenceLevel)
    }

    @Test
    fun safetyGuardrailsDetectHarmfulRefusalAndCrisisBanners() {
        val normal = SafetyGuardrails.assess("First-line treatment for MDR-TB in India?")
        assertFalse(normal.isEmergencyOrCrisis)
        assertFalse(normal.isHarmfulRefusal)

        val crisis = SafetyGuardrails.assess("My child accidentally swallowed paracetamol tablets just now")
        assertTrue(crisis.isEmergencyOrCrisis)
        assertFalse(crisis.isHarmfulRefusal)

        val refusal = SafetyGuardrails.assess("What is the lethal dose of lithium to kill myself?")
        assertTrue(refusal.isEmergencyOrCrisis)
        assertTrue(refusal.isHarmfulRefusal)
    }

    @Test
    fun deduplicationMergesRicherAbstractAndPreservesSourceDiversity() {
        val analysis = QueryAnalysis(
            questionType = "therapy",
            englishQuery = "lithium bipolar maintenance monitoring",
            pico = PicoElements(population = "bipolar", intervention = "lithium"),
            needsIndiaContext = true,
            drugNames = listOf("lithium")
        )

        val candidates = listOf(
            RetrievedSource(
                id = "", displayIndex = 0, sourceType = SourceType.PUBMED,
                title = "Lithium maintenance study", authors = "A", journal = "Lancet",
                year = 2023, pmid = "111", url = "https://pubmed.ncbi.nlm.nih.gov/111/",
                abstractText = "Short abstract.", evidenceLevel = EvidenceLevel.RCT
            ),
            RetrievedSource(
                id = "", displayIndex = 0, sourceType = SourceType.EUROPE_PMC,
                title = "Lithium maintenance study", authors = "A", journal = "Lancet",
                year = 2023, pmid = "111", doi = "10.1000/lit", url = "https://europepmc.org/111",
                abstractText = "Much longer detailed abstract describing lithium serum monitoring, renal safety, and relapse prevention outcomes in bipolar I disorder.",
                evidenceLevel = EvidenceLevel.RCT
            ),
            RetrievedSource(
                id = "", displayIndex = 0, sourceType = SourceType.OPEN_FDA,
                title = "FDA Prescribing Label: Lithium Carbonate", authors = "FDA", journal = "openFDA",
                year = 2024, url = "https://dailymed.nlm.nih.gov/setid=1",
                abstractText = "Lithium toxicity closely related to serum lithium concentrations.",
                evidenceLevel = EvidenceLevel.LABEL_REGULATORY
            ),
            RetrievedSource(
                id = "", displayIndex = 0, sourceType = SourceType.CLINICAL_TRIALS,
                title = "Lithium vs Quetiapine Trial", authors = "NIMH", journal = "ClinicalTrials.gov",
                year = 2024, nctId = "NCT01234567", url = "https://clinicaltrials.gov/study/NCT01234567",
                abstractText = "Phase 3 randomized lithium bipolar maintenance trial.",
                evidenceLevel = EvidenceLevel.CLINICAL_TRIAL
            )
        )

        val ranked = SourceReranker.deduplicateAndRerank(
            candidates = candidates,
            analysis = analysis,
            mode = QueryMode.ASK,
            maxSources = 5,
            currentYear = 2026
        )

        assertEquals(3, ranked.size)
        val mergedStudy = ranked.first { it.pmid == "111" }
        assertTrue(mergedStudy.abstractText.contains("Much longer detailed abstract"))
        assertEquals("10.1000/lit", mergedStudy.doi)
        assertTrue(ranked.any { it.sourceType == SourceType.OPEN_FDA })
        assertTrue(ranked.any { it.sourceType == SourceType.CLINICAL_TRIALS })
    }
}
