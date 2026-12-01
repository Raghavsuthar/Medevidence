package com.example

import com.example.domain.engine.CitationFormatter
import com.example.domain.engine.CitationValidator
import com.example.domain.model.CitedPoint
import com.example.domain.model.ConfidenceLevel
import com.example.domain.model.EvidenceLevel
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceType
import com.example.domain.model.SynthesizedAnswer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CitationValidatorTest {

    private val sampleSources = listOf(
        RetrievedSource(
            id = "S1",
            displayIndex = 1,
            sourceType = SourceType.PUBMED,
            title = "Lithium versus valproate in bipolar I maintenance therapy",
            authors = "Geddes JR, Goodwin GM, et al.",
            journal = "Lancet",
            year = 2010,
            pmid = "20004964",
            doi = "10.1016/S0140-6736(09)61828-6",
            url = "https://pubmed.ncbi.nlm.nih.gov/20004964/",
            abstractText = "Lithium monotherapy was more effective than valproate in preventing relapse.",
            evidenceLevel = EvidenceLevel.RCT
        ),
        RetrievedSource(
            id = "S2",
            displayIndex = 2,
            sourceType = SourceType.INDIA_GUIDELINE,
            title = "Indian Psychiatric Society Clinical Practice Guidelines for Bipolar Disorder",
            authors = "Indian Psychiatric Society (IPS)",
            journal = "indianpsychiatry.org",
            year = 2017,
            url = "https://indianpsychiatry.org/cpg-bipolar",
            abstractText = "Lithium remains first-line maintenance therapy with serum level monitoring.",
            evidenceLevel = EvidenceLevel.GUIDELINE
        )
    )

    @Test
    fun validatorKeepsValidCitedPointsAndNormalizesMarkers() {
        val raw = SynthesizedAnswer(
            bottomLine = "Lithium is superior to valproate for relapse prevention [S1] and is first-line in IPS guidance [S2].",
            bottomLineSourceIds = listOf("S1", "S2"),
            keyPoints = listOf(
                CitedPoint("BALANCE RCT showed lower relapse with lithium [S1].", listOf("S1")),
                CitedPoint("IPS CPG recommends serum lithium monitoring.", listOf("S2"))
            ),
            evidenceSummary = "Open-label randomized trial (n=330) favored lithium [S1].",
            evidenceSummarySourceIds = listOf("S1"),
            indiaContext = "IPS guidelines highlight lithium affordability and availability in India [S2].",
            indiaContextSourceIds = listOf("S2"),
            confidence = ConfidenceLevel.HIGH
        )

        val outcome = CitationValidator.validate(raw, sampleSources)
        assertFalse(outcome.shouldRetry)
        assertEquals(2, outcome.report.keptClaims)
        assertEquals(0, outcome.report.strippedClaims)
        assertTrue(outcome.validatedAnswer.bottomLine.contains("[1]"))
        assertTrue(outcome.validatedAnswer.bottomLine.contains("[2]"))
        assertTrue(outcome.validatedAnswer.keyPoints[1].text.contains("[2]"))
    }

    @Test
    fun validatorStripsHallucinatedOrUncitedPointsAndTriggersRetry() {
        val raw = SynthesizedAnswer(
            bottomLine = "Lithium prevents relapse [1].",
            bottomLineSourceIds = listOf("S1"),
            keyPoints = listOf(
                CitedPoint("Valid claim supported by RCT [1].", listOf("S1")),
                CitedPoint("Unsupported claim with no citations.", emptyList()),
                CitedPoint("Fabricated citation claim [99].", listOf("S99"))
            ),
            evidenceSummary = "RCT data [1].",
            evidenceSummarySourceIds = listOf("S1"),
            indiaContext = "Uncited Indian brand claim.",
            indiaContextSourceIds = emptyList(),
            confidence = ConfidenceLevel.MODERATE
        )

        val outcome = CitationValidator.validate(raw, sampleSources, alreadyRetried = false)
        assertEquals(1, outcome.report.keptClaims)
        assertEquals(2, outcome.report.strippedClaims)
        assertTrue("Expected retry when >35% claims stripped", outcome.shouldRetry)
        assertNull("Uncited indiaContext must be omitted", outcome.validatedAnswer.indiaContext)
        assertTrue("S99" in outcome.report.invalidSourceIdsFound || "[99]" in outcome.report.invalidSourceIdsFound)
    }

    @Test
    fun validatorDoesNotRetryTwice() {
        val raw = SynthesizedAnswer(
            bottomLine = "Claim without valid source.",
            bottomLineSourceIds = listOf("S99"),
            keyPoints = listOf(CitedPoint("Uncited", emptyList())),
            evidenceSummary = "",
            evidenceSummarySourceIds = emptyList()
        )
        val outcome = CitationValidator.validate(raw, sampleSources, alreadyRetried = true)
        assertFalse(outcome.shouldRetry)
        assertTrue(outcome.validatedAnswer.insufficientEvidence)
        assertEquals(ConfidenceLevel.LOW, outcome.validatedAnswer.confidence)
    }

    @Test
    fun citationFormatterParsesInlineTokensAndFormatsVancouver() {
        val segments = CitationFormatter.parseInlineCitations("Lithium reduces relapse [1][2] significantly.")
        assertEquals(4, segments.size)
        assertEquals(1, segments[1].citationIndex)
        assertEquals(2, segments[2].citationIndex)

        val vancouver = CitationFormatter.formatVancouver(sampleSources[0])
        assertTrue(vancouver.startsWith("1. Geddes JR, Goodwin GM, et al."))
        assertTrue(vancouver.contains("PMID: 20004964"))
        assertTrue(vancouver.contains("doi:10.1016/S0140-6736(09)61828-6"))
    }
}
