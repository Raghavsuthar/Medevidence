package com.example

import com.example.domain.calculators.ClinicalCalculators
import com.example.domain.calculators.SeverityTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClinicalCalculatorsTest {

    @Test
    fun ckdEpi2021MatchesPublishedValues() {
        // 50yo male, SCr 1.2 mg/dL -> ~73.9 mL/min/1.73m2
        val male = ClinicalCalculators.ckdEpi2021(ageYears = 50.0, serumCrMgDl = 1.2, isFemale = false)
        assertEquals(73.9, male.primaryValue.toDouble(), 0.5)

        // 60yo female, SCr 1.8 mg/dL -> ~32.2 (G3b)
        val female = ClinicalCalculators.ckdEpi2021(ageYears = 60.0, serumCrMgDl = 1.8, isFemale = true)
        assertEquals(32.2, female.primaryValue.toDouble(), 0.6)
        assertEquals(SeverityTone.CAUTION, female.tone)
    }

    @Test
    fun cockcroftGaultComputesFemaleAdjustment() {
        // 60yo, 70kg, SCr 1.0 -> Male: (80*70)/72 = 77.8; Female: 77.8*0.85 = 66.1
        val male = ClinicalCalculators.cockcroftGault(60.0, 70.0, 1.0, false)
        val female = ClinicalCalculators.cockcroftGault(60.0, 70.0, 1.0, true)
        assertEquals(77.8, male.primaryValue.toDouble(), 0.2)
        assertEquals(66.1, female.primaryValue.toDouble(), 0.2)
    }

    @Test
    fun bmiUsesAsianIndianThresholdsAndMostellerBsa() {
        // 70 kg, 170 cm -> BMI 24.2 (Overweight in Asian-Indian cutoff 23-24.9)
        val res = ClinicalCalculators.bmiAndBsa(70.0, 170.0)
        assertEquals(24.2, res.primaryValue.toDouble(), 0.1)
        assertTrue(res.interpretation.contains("Overweight"))
        assertEquals(SeverityTone.CAUTION, res.tone)
    }

    @Test
    fun meldNaAppliesClampingAndSodiumAdjustment() {
        val low = ClinicalCalculators.meldNa(0.6, 0.9, 0.8, 140.0, false)
        assertEquals("6", low.primaryValue)

        val high = ClinicalCalculators.meldNa(4.5, 2.0, 2.0, 128.0, false)
        assertTrue(high.primaryValue.toInt() in 25..32)
        assertEquals(SeverityTone.HIGH_RISK, high.tone)
    }

    @Test
    fun cha2ds2VascAndHasBledAndCurb65Scores() {
        val chads = ClinicalCalculators.cha2ds2Vasc(
            chf = true, hypertension = true, age75OrOlder = true, diabetes = false,
            priorStrokeTia = true, vascularDisease = false, age65To74 = false, femaleSex = true
        )
        assertEquals("7", chads.primaryValue)

        val bled = ClinicalCalculators.hasBled(
            uncontrolledHtn = true, abnormalRenal = true, abnormalLiver = false, strokeHistory = false,
            bleedingHistory = true, labileInr = false, ageOver65 = false, antiplateletOrNsaid = false, alcoholUse = false
        )
        assertEquals("3", bled.primaryValue)
        assertEquals(SeverityTone.HIGH_RISK, bled.tone)

        val curb = ClinicalCalculators.curb65(
            confusion = true, ureaOver7MmolOrBunOver19 = true, respRate30OrMore = true,
            lowBp = false, age65OrOlder = true
        )
        assertEquals("4", curb.primaryValue)
        assertEquals(SeverityTone.HIGH_RISK, curb.tone)
    }

    @Test
    fun wellsDvtAndPeAndGcsAndNews2AndApgar() {
        val dvt = ClinicalCalculators.wellsDvt(
            activeCancer = true, paralysisOrCast = false, bedriddenOrMajorSurgery = true,
            localizedTenderness = true, entireLegSwollen = false, calfSwellingOver3cm = false,
            pittingEdema = false, collateralSuperficialVeins = false, previousDvt = false,
            alternativeDiagnosisAsLikely = true
        )
        assertEquals("1", dvt.primaryValue)

        val pe = ClinicalCalculators.wellsPe(
            clinicalSignsDvt = true, peMostLikelyDiagnosis = true, heartRateOver100 = true,
            immobilizationOrSurgery = false, previousDvtPe = false, hemoptysis = false, malignancy = false
        )
        assertEquals("7.5", pe.primaryValue)

        val gcs = ClinicalCalculators.gcs(2, 2, 4)
        assertEquals("8", gcs.primaryValue)
        assertEquals(SeverityTone.HIGH_RISK, gcs.tone)

        val news = ClinicalCalculators.news2(26, 90, false, true, 88, 135, false, 39.2)
        assertTrue(news.primaryValue.toInt() >= 15)
        assertEquals(SeverityTone.HIGH_RISK, news.tone)

        val apgar = ClinicalCalculators.apgar(2, 2, 2, 1, 2)
        assertEquals("9", apgar.primaryValue)
    }

    @Test
    fun paediatricDoseCapsAtMaxDailyAndComputesVolume() {
        val res = ClinicalCalculators.paediatricDose(
            weightKg = 10.0,
            mgPerKgPerDay = 50.0,
            dosesPerDay = 2,
            concentrationMgPerMl = 50.0, // 250mg/5mL
            maxDailyDoseMg = 1500.0
        )
        assertEquals("250.0", res.primaryValue)
        assertTrue(res.secondaryDetails.any { it.second == "5.00 mL" })

        val capped = ClinicalCalculators.paediatricDose(
            weightKg = 50.0,
            mgPerKgPerDay = 50.0,
            dosesPerDay = 2,
            concentrationMgPerMl = null,
            maxDailyDoseMg = 1500.0
        )
        assertEquals("750.0", capped.primaryValue)
        assertEquals(SeverityTone.CAUTION, capped.tone)
    }

    @Test
    fun electrolytesMapQtcAndPsychiatryScreeners() {
        // Corrected Ca: 7.8 + 0.8 * (4.0 - 2.5) = 9.00
        val ca = ClinicalCalculators.correctedCalcium(7.8, 2.5)
        assertEquals("9.00", ca.primaryValue)

        // Anion gap: 140 - (100 + 20) = 20; with Alb 2.0 -> 20 + 5 = 25.0
        val ag = ClinicalCalculators.anionGap(140.0, 100.0, 20.0, 2.0)
        assertEquals("25.0", ag.primaryValue)
        assertEquals(SeverityTone.HIGH_RISK, ag.tone)

        // MAP: (120 + 2*80) / 3 = 93.3
        val map = ClinicalCalculators.map(120.0, 80.0)
        assertEquals("93.3", map.primaryValue)

        // QTc at HR 60 -> RR = 1.0 -> Bazett == Fridericia == QT
        val qtc = ClinicalCalculators.qtc(420.0, 60.0)
        assertEquals("420", qtc.primaryValue)

        // PHQ-9 Item 9 safety flag
        val phqSafe = ClinicalCalculators.phq9(listOf(1, 1, 1, 0, 0, 0, 0, 0, 0))
        assertNull(phqSafe.safetyAlert)
        val phqAlert = ClinicalCalculators.phq9(listOf(1, 1, 0, 0, 0, 0, 0, 0, 2))
        assertNotNull(phqAlert.safetyAlert)
        assertTrue(phqAlert.safetyAlert!!.contains("14416"))

        // GAD-7 & AUDIT-C
        assertEquals("14", ClinicalCalculators.gad7(listOf(2, 2, 2, 2, 2, 2, 2)).primaryValue)
        assertEquals(SeverityTone.HIGH_RISK, ClinicalCalculators.auditC(2, 1, 0, isFemale = true).tone)
        assertEquals(SeverityTone.NORMAL, ClinicalCalculators.auditC(2, 1, 0, isFemale = false).tone)

        // CIWA-Ar
        val ciwaMod = ClinicalCalculators.ciwaAr(listOf(2, 2, 2, 2, 2, 0, 0, 0, 1, 0))
        assertEquals("11", ciwaMod.primaryValue)
        assertEquals(SeverityTone.CAUTION, ciwaMod.tone)

        val ciwaSevere = ClinicalCalculators.ciwaAr(listOf(3, 4, 3, 3, 3, 1, 0, 0, 2, 1))
        assertEquals("20", ciwaSevere.primaryValue)
        assertEquals(SeverityTone.HIGH_RISK, ciwaSevere.tone)

        // C-SSRS
        val cssrsNeg = ClinicalCalculators.cSsrs(false, false, false, false, false, false, false)
        assertEquals("No Risk Flag", cssrsNeg.primaryValue)
        assertNull(cssrsNeg.safetyAlert)

        val cssrsHigh = ClinicalCalculators.cSsrs(true, true, true, true, false, false, false)
        assertEquals("High Risk", cssrsHigh.primaryValue)
        assertEquals(SeverityTone.HIGH_RISK, cssrsHigh.tone)
        assertNotNull(cssrsHigh.safetyAlert)
    }
}
