package com.example.domain.calculators

import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class CalculatorCategory(val label: String) {
    ALL("All"),
    RENAL("Renal"),
    CARDIO("Cardiology"),
    PULM_ICU("Pulm & ICU"),
    LIVER_GI("Liver & GI"),
    PAEDS_OB("Paeds & OB"),
    ELECTROLYTES("Electrolytes"),
    PSYCHIATRY("Psychiatry")
}

enum class CalculatorId(
    val title: String,
    val shortDescription: String,
    val category: CalculatorCategory,
    val formula: String,
    val reference: String
) {
    EGFR_CKD_EPI(
        title = "eGFR (CKD-EPI 2021)",
        shortDescription = "Race-free creatinine-based estimated GFR",
        category = CalculatorCategory.RENAL,
        formula = "142 × min(SCr/κ, 1)^α × max(SCr/κ, 1)^(-1.200) × 0.9938^Age × (1.012 if Female)",
        reference = "Inker LA et al. N Engl J Med. 2021;385:1737-1749."
    ),
    COCKCROFT_GAULT(
        title = "Cockcroft-Gault CrCl",
        shortDescription = "Creatinine clearance for renal drug dosing",
        category = CalculatorCategory.RENAL,
        formula = "[(140 − Age) × Weight(kg) / (72 × SCr)] × (0.85 if Female)",
        reference = "Cockcroft DW, Gault MH. Nephron. 1976;16(1):31-41."
    ),
    BMI_BSA(
        title = "BMI & BSA (Mosteller)",
        shortDescription = "Includes WHO/ICMR Asian-Indian BMI thresholds",
        category = CalculatorCategory.ELECTROLYTES,
        formula = "BMI = Weight(kg) / Height(m)² | BSA = √([Height(cm) × Weight(kg)] / 3600)",
        reference = "Mosteller RD. NEJM 1987; Consensus Statement for Asian Indians (Misra et al., JAPI 2009)."
    ),
    MELD_NA(
        title = "MELD / MELD-Na",
        shortDescription = "End-stage liver disease 90-day mortality score",
        category = CalculatorCategory.LIVER_GI,
        formula = "MELD = 3.78·ln(Bili) + 11.2·ln(INR) + 9.57·ln(Cr) + 6.43; MELD-Na adjusts for Na 125–137",
        reference = "Kamath PS et al. Hepatology 2001; UNOS/OPTN MELD-Na 2016."
    ),
    CHA2DS2_VASC(
        title = "CHA₂DS₂-VASc",
        shortDescription = "Stroke risk in non-valvular atrial fibrillation",
        category = CalculatorCategory.CARDIO,
        formula = "CHF(1) + HTN(1) + Age≥75(2) + DM(1) + Stroke/TIA(2) + Vascular(1) + Age 65–74(1) + Female(1)",
        reference = "Lip GYH et al. Chest. 2010;137(2):263-272."
    ),
    HAS_BLED(
        title = "HAS-BLED",
        shortDescription = "1-year major bleeding risk on anticoagulation",
        category = CalculatorCategory.CARDIO,
        formula = "HTN(1) + Abnormal Renal(1) + Liver(1) + Stroke(1) + Bleeding(1) + Labile INR(1) + Age>65(1) + Drugs(1) + Alcohol(1)",
        reference = "Pisters R et al. Chest. 2010;138(5):1093-1100."
    ),
    CURB_65(
        title = "CURB-65",
        shortDescription = "Community-acquired pneumonia severity & disposition",
        category = CalculatorCategory.PULM_ICU,
        formula = "Confusion + Urea >7 mmol/L (BUN >19) + RR ≥30 + BP <90/≤60 + Age ≥65",
        reference = "Lim WS et al. Thorax. 2003;58(5):377-382."
    ),
    WELLS_DVT_PE(
        title = "Wells Score (DVT & PE)",
        shortDescription = "Pre-test probability for DVT or Pulmonary Embolism",
        category = CalculatorCategory.PULM_ICU,
        formula = "Weighted clinical criteria sum (DVT: −2 to +9; PE: 0 to 12.5)",
        reference = "Wells PS et al. NEJM 2003 (DVT); Thromb Haemost 2000 (PE)."
    ),
    GCS(
        title = "Glasgow Coma Scale (GCS)",
        shortDescription = "Consciousness level (Eye + Verbal + Motor)",
        category = CalculatorCategory.PULM_ICU,
        formula = "GCS = Eye (1–4) + Verbal (1–5) + Motor (1–6); range 3–15",
        reference = "Teasdale G, Jennett B. Lancet. 1974;2(7872):81-84."
    ),
    NEWS2(
        title = "NEWS2",
        shortDescription = "National Early Warning Score 2 for acute illness",
        category = CalculatorCategory.PULM_ICU,
        formula = "Sum of 7 physiological sub-scores (RR, SpO₂, Air/O₂, SBP, HR, ACVPU, Temp)",
        reference = "Royal College of Physicians (UK). NEWS2 Standardising Assessment, 2017."
    ),
    APGAR(
        title = "APGAR Score",
        shortDescription = "Newborn vitality assessment at 1 & 5 minutes",
        category = CalculatorCategory.PAEDS_OB,
        formula = "Appearance + Pulse + Grimace + Activity + Respiration (each 0–2, max 10)",
        reference = "Apgar V. Curr Res Anesth Analg. 1953;32(4):260-267."
    ),
    PAED_DOSE(
        title = "Paediatric Weight Dose Helper",
        shortDescription = "Weight-based mg/kg dosing & suspension volume (mL)",
        category = CalculatorCategory.PAEDS_OB,
        formula = "Daily Dose = Weight(kg) × mg/kg/day; Per Dose = Daily / Freq; Vol(mL) = PerDose / Conc(mg/mL)",
        reference = "IAP Standard Treatment Guidelines & WHO Pocket Book of Hospital Care for Children."
    ),
    CORRECTED_CALCIUM(
        title = "Corrected Calcium",
        shortDescription = "Albumin-adjusted serum total calcium",
        category = CalculatorCategory.ELECTROLYTES,
        formula = "Corrected Ca (mg/dL) = Measured Ca + 0.8 × (4.0 − Albumin g/dL)",
        reference = "Payne RB et al. Br Med J. 1973;4(5893):643-646."
    ),
    ANION_GAP(
        title = "Anion Gap (Albumin-Adjusted)",
        shortDescription = "Metabolic acidosis evaluation with Figge correction",
        category = CalculatorCategory.ELECTROLYTES,
        formula = "AG = Na − (Cl + HCO₃); Corrected AG = AG + 2.5 × (4.0 − Albumin)",
        reference = "Figge J et al. Crit Care Med. 1998;26(11):1807-1810."
    ),
    MAP(
        title = "Mean Arterial Pressure (MAP)",
        shortDescription = "Systemic perfusion pressure estimate",
        category = CalculatorCategory.CARDIO,
        formula = "MAP = (SBP + 2 × DBP) / 3",
        reference = "Standard haemodynamic physiology (Surviving Sepsis target ≥65 mmHg)."
    ),
    QTC(
        title = "QTc (Bazett & Fridericia)",
        shortDescription = "Heart-rate corrected QT interval & TdP risk",
        category = CalculatorCategory.CARDIO,
        formula = "Bazett: QT / √(RR) | Fridericia: QT / RR^(1/3), where RR = 60 / HR (sec)",
        reference = "Bazett HC (Heart 1920); Fridericia LS (Acta Med Scand 1920)."
    ),
    PHQ_9(
        title = "PHQ-9 Depression Score",
        shortDescription = "9-item depression severity & Item 9 safety flag",
        category = CalculatorCategory.PSYCHIATRY,
        formula = "Sum of 9 items scored 0 (Not at all) to 3 (Nearly every day); range 0–27",
        reference = "Kroenke K, Spitzer RL, Williams JB. J Gen Intern Med. 2001;16(9):606-613."
    ),
    GAD_7(
        title = "GAD-7 Anxiety Score",
        shortDescription = "7-item generalized anxiety disorder screener",
        category = CalculatorCategory.PSYCHIATRY,
        formula = "Sum of 7 items scored 0 to 3; range 0–21",
        reference = "Spitzer RL et al. Arch Intern Med. 2006;166(10):1092-1097."
    ),
    AUDIT_C(
        title = "AUDIT-C Alcohol Screen",
        shortDescription = "3-item hazardous drinking screening tool",
        category = CalculatorCategory.PSYCHIATRY,
        formula = "Sum of 3 consumption items scored 0–4; range 0–12 (Positive: ≥4 men, ≥3 women)",
        reference = "Bush K et al. Arch Intern Med. 1998;158(16):1789-1795."
    ),
    CIWA_AR(
        title = "CIWA-Ar Alcohol Withdrawal",
        shortDescription = "10-item alcohol withdrawal severity & benzodiazepine guide",
        category = CalculatorCategory.PSYCHIATRY,
        formula = "Sum of 9 items (0–7) + Orientation (0–4); range 0–67 (<8 mild, 8–15 moderate, ≥16 severe)",
        reference = "Sullivan JT et al. Br J Addict. 1989;84(11):1353-1357."
    ),
    C_SSRS(
        title = "C-SSRS Suicide Risk Screener",
        shortDescription = "6-item Columbia suicide severity triage screener",
        category = CalculatorCategory.PSYCHIATRY,
        formula = "Structured Yes/No triage across passive/active ideation, intent, plan & suicidal behaviour",
        reference = "Posner K et al. Am J Psychiatry. 2011;168(12):1266-1277."
    )
}

enum class SeverityTone {
    NORMAL, CAUTION, HIGH_RISK
}

data class CalculatorResult(
    val primaryValue: String,
    val unit: String,
    val interpretation: String,
    val tone: SeverityTone,
    val secondaryDetails: List<Pair<String, String>> = emptyList(),
    val safetyAlert: String? = null
)

/**
 * Pure, deterministic clinical calculators — NO LLM involvement.
 * All formulas follow published peer-reviewed references.
 */
object ClinicalCalculators {

    /** 1. CKD-EPI 2021 Creatinine Equation (Race-Free) */
    fun ckdEpi2021(ageYears: Double, serumCrMgDl: Double, isFemale: Boolean): CalculatorResult {
        require(ageYears > 0 && serumCrMgDl > 0) { "Age and serum creatinine must be positive." }
        val kappa = if (isFemale) 0.7 else 0.9
        val alpha = if (isFemale) -0.241 else -0.302
        val sexFactor = if (isFemale) 1.012 else 1.0
        val ratio = serumCrMgDl / kappa
        val gfr = 142.0 *
            min(ratio, 1.0).pow(alpha) *
            max(ratio, 1.0).pow(-1.200) *
            0.9938.pow(ageYears) *
            sexFactor

        val (stage, tone) = when {
            gfr >= 90 -> "G1 — Normal or high (≥90)" to SeverityTone.NORMAL
            gfr >= 60 -> "G2 — Mildly decreased (60–89)" to SeverityTone.NORMAL
            gfr >= 45 -> "G3a — Mild to moderately decreased (45–59)" to SeverityTone.CAUTION
            gfr >= 30 -> "G3b — Moderately to severely decreased (30–44). Review renal drug dosing (e.g. metformin max 1000 mg/day)." to SeverityTone.CAUTION
            gfr >= 15 -> "G4 — Severely decreased (15–29). Avoid metformin, NSAIDs; nephrology referral." to SeverityTone.HIGH_RISK
            else -> "G5 — Kidney failure (<15). Renal replacement evaluation." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = String.format(java.util.Locale.US, "%.1f", gfr),
            unit = "mL/min/1.73 m²",
            interpretation = stage,
            tone = tone
        )
    }

    /** 2. Cockcroft-Gault Creatinine Clearance */
    fun cockcroftGault(ageYears: Double, weightKg: Double, serumCrMgDl: Double, isFemale: Boolean): CalculatorResult {
        require(ageYears > 0 && weightKg > 0 && serumCrMgDl > 0)
        var crcl = ((140.0 - ageYears) * weightKg) / (72.0 * serumCrMgDl)
        if (isFemale) crcl *= 0.85
        val tone = when {
            crcl >= 60 -> SeverityTone.NORMAL
            crcl >= 30 -> SeverityTone.CAUTION
            else -> SeverityTone.HIGH_RISK
        }
        val interp = when {
            crcl >= 60 -> "Preserved clearance for most standard renal dosing tables."
            crcl >= 30 -> "Moderate renal impairment — verify dose adjustments for DOACs, antimicrobials, and renally cleared drugs."
            else -> "Severe impairment (<30 mL/min) — major drug dosing adjustments or contraindications apply."
        }
        return CalculatorResult(
            primaryValue = String.format(java.util.Locale.US, "%.1f", crcl),
            unit = "mL/min",
            interpretation = interp,
            tone = tone
        )
    }

    /** 3. BMI (Asian-Indian WHO/ICMR cutoffs + global WHO) & Mosteller BSA */
    fun bmiAndBsa(weightKg: Double, heightCm: Double): CalculatorResult {
        require(weightKg > 0 && heightCm > 0)
        val heightM = heightCm / 100.0
        val bmi = weightKg / (heightM * heightM)
        val bsa = sqrt((heightCm * weightKg) / 3600.0)

        val (indianClass, tone) = when {
            bmi < 18.5 -> "Underweight (<18.5)" to SeverityTone.CAUTION
            bmi < 23.0 -> "Normal — Asian-Indian cutoff (18.5–22.9)" to SeverityTone.NORMAL
            bmi < 25.0 -> "Overweight — Asian-Indian cutoff (23.0–24.9)" to SeverityTone.CAUTION
            bmi < 30.0 -> "Obese Class I — Asian-Indian cutoff (25.0–29.9)" to SeverityTone.HIGH_RISK
            else -> "Obese Class II — Asian-Indian cutoff (≥30.0)" to SeverityTone.HIGH_RISK
        }
        val whoClass = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        return CalculatorResult(
            primaryValue = String.format(java.util.Locale.US, "%.1f", bmi),
            unit = "kg/m²",
            interpretation = indianClass,
            tone = tone,
            secondaryDetails = listOf(
                "BSA (Mosteller)" to "${String.format(java.util.Locale.US, "%.2f", bsa)} m²",
                "Global WHO Class" to whoClass
            )
        )
    }

    /** 4. MELD & MELD-Na */
    fun meldNa(
        bilirubinMgDl: Double,
        inr: Double,
        creatinineMgDl: Double,
        sodiumMeqL: Double,
        dialysisTwiceInPastWeek: Boolean
    ): CalculatorResult {
        val bili = max(1.0, bilirubinMgDl)
        val inrClamped = max(1.0, inr)
        val cr = if (dialysisTwiceInPastWeek) 4.0 else creatinineMgDl.coerceIn(1.0, 4.0)

        val rawMeld = (3.78 * ln(bili) + 11.2 * ln(inrClamped) + 9.57 * ln(cr) + 6.43)
            .roundToInt().coerceIn(6, 40)

        val na = sodiumMeqL.coerceIn(125.0, 137.0)
        val meldNaScore = if (rawMeld > 11) {
            (rawMeld + 1.32 * (137.0 - na) - (0.033 * rawMeld * (137.0 - na)))
                .roundToInt().coerceIn(6, 40)
        } else {
            rawMeld
        }

        val (risk, tone) = when {
            meldNaScore <= 9 -> "Low 90-day mortality (~1.9%)" to SeverityTone.NORMAL
            meldNaScore <= 19 -> "Moderate 90-day mortality (~6.0%)" to SeverityTone.CAUTION
            meldNaScore <= 29 -> "High 90-day mortality (~19.6%) — transplant evaluation indicated" to SeverityTone.HIGH_RISK
            else -> "Very high 90-day mortality (≥52%) — urgent hepatology/transplant priority" to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = meldNaScore.toString(),
            unit = "points (MELD-Na)",
            interpretation = risk,
            tone = tone,
            secondaryDetails = listOf("Classic MELD" to "$rawMeld pts")
        )
    }

    /** 5. CHA2DS2-VASc */
    fun cha2ds2Vasc(
        chf: Boolean,
        hypertension: Boolean,
        age75OrOlder: Boolean,
        diabetes: Boolean,
        priorStrokeTia: Boolean,
        vascularDisease: Boolean,
        age65To74: Boolean,
        femaleSex: Boolean
    ): CalculatorResult {
        var score = 0
        if (chf) score += 1
        if (hypertension) score += 1
        if (age75OrOlder) score += 2 else if (age65To74) score += 1
        if (diabetes) score += 1
        if (priorStrokeTia) score += 2
        if (vascularDisease) score += 1
        if (femaleSex) score += 1

        val annualStrokePct = mapOf(
            0 to "0%", 1 to "1.3%", 2 to "2.2%", 3 to "3.2%", 4 to "4.0%",
            5 to "6.7%", 6 to "9.8%", 7 to "9.6%", 8 to "6.7%", 9 to "15.2%"
        )[score] ?: ">15%"

        val nonSexScore = if (femaleSex) score - 1 else score
        val (interp, tone) = when {
            nonSexScore == 0 -> "Low risk — oral anticoagulation generally not indicated." to SeverityTone.NORMAL
            nonSexScore == 1 -> "Intermediate risk — consider oral anticoagulation balancing bleeding risk." to SeverityTone.CAUTION
            else -> "High risk — oral anticoagulation recommended (DOAC preferred over warfarin in non-valvular AF unless contraindicated)." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = score.toString(),
            unit = "/ 9 points",
            interpretation = interp,
            tone = tone,
            secondaryDetails = listOf("Est. annual stroke risk" to annualStrokePct)
        )
    }

    /** 6. HAS-BLED */
    fun hasBled(
        uncontrolledHtn: Boolean,
        abnormalRenal: Boolean,
        abnormalLiver: Boolean,
        strokeHistory: Boolean,
        bleedingHistory: Boolean,
        labileInr: Boolean,
        ageOver65: Boolean,
        antiplateletOrNsaid: Boolean,
        alcoholUse: Boolean
    ): CalculatorResult {
        val score = listOf(
            uncontrolledHtn, abnormalRenal, abnormalLiver, strokeHistory,
            bleedingHistory, labileInr, ageOver65, antiplateletOrNsaid, alcoholUse
        ).count { it }

        val (interp, tone) = when {
            score <= 1 -> "Low bleeding risk (~1.0–1.1 bleeds / 100 patient-years)." to SeverityTone.NORMAL
            score == 2 -> "Moderate bleeding risk (~1.9 bleeds / 100 patient-years). Address modifiable risk factors." to SeverityTone.CAUTION
            else -> "High bleeding risk (≥3 points). Do NOT automatically withhold anticoagulation; correct modifiable factors and monitor closely." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = score.toString(),
            unit = "/ 9 points",
            interpretation = interp,
            tone = tone
        )
    }

    /** 7. CURB-65 */
    fun curb65(
        confusion: Boolean,
        ureaOver7MmolOrBunOver19: Boolean,
        respRate30OrMore: Boolean,
        lowBp: Boolean,
        age65OrOlder: Boolean
    ): CalculatorResult {
        val score = listOf(confusion, ureaOver7MmolOrBunOver19, respRate30OrMore, lowBp, age65OrOlder).count { it }
        val (interp, tone) = when (score) {
            0, 1 -> "Low severity (30-day mortality ~0.7–3.2%) — consider outpatient management if clinically stable." to SeverityTone.NORMAL
            2 -> "Moderate severity (~13% mortality) — short inpatient stay or closely supervised hospital-at-home." to SeverityTone.CAUTION
            else -> "Severe CAP (~17–57% mortality) — hospitalize urgently; assess for ICU admission (especially score 4–5)." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = score.toString(),
            unit = "/ 5 points",
            interpretation = interp,
            tone = tone
        )
    }

    /** 8a. Wells Score for DVT */
    fun wellsDvt(
        activeCancer: Boolean,
        paralysisOrCast: Boolean,
        bedriddenOrMajorSurgery: Boolean,
        localizedTenderness: Boolean,
        entireLegSwollen: Boolean,
        calfSwellingOver3cm: Boolean,
        pittingEdema: Boolean,
        collateralSuperficialVeins: Boolean,
        previousDvt: Boolean,
        alternativeDiagnosisAsLikely: Boolean
    ): CalculatorResult {
        var score = listOf(
            activeCancer, paralysisOrCast, bedriddenOrMajorSurgery, localizedTenderness,
            entireLegSwollen, calfSwellingOver3cm, pittingEdema, collateralSuperficialVeins, previousDvt
        ).count { it }
        if (alternativeDiagnosisAsLikely) score -= 2

        val (interp, tone) = when {
            score <= 0 -> "Low probability (~5%) — high-sensitivity D-dimer can safely exclude DVT." to SeverityTone.NORMAL
            score in 1..2 -> "Moderate probability (~17%) — D-dimer or compression ultrasonography." to SeverityTone.CAUTION
            else -> "High probability (~53%) — proceed directly to proximal leg compression ultrasound." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = score.toString(),
            unit = "points (DVT)",
            interpretation = interp,
            tone = tone,
            secondaryDetails = listOf("2-tier simplified" to if (score >= 2) "DVT Likely" else "DVT Unlikely")
        )
    }

    /** 8b. Wells Score for PE */
    fun wellsPe(
        clinicalSignsDvt: Boolean,
        peMostLikelyDiagnosis: Boolean,
        heartRateOver100: Boolean,
        immobilizationOrSurgery: Boolean,
        previousDvtPe: Boolean,
        hemoptysis: Boolean,
        malignancy: Boolean
    ): CalculatorResult {
        var score = 0.0
        if (clinicalSignsDvt) score += 3.0
        if (peMostLikelyDiagnosis) score += 3.0
        if (heartRateOver100) score += 1.5
        if (immobilizationOrSurgery) score += 1.5
        if (previousDvtPe) score += 1.5
        if (hemoptysis) score += 1.0
        if (malignancy) score += 1.0

        val (interp, tone) = when {
            score <= 4.0 -> "PE Unlikely (≤4.0) — check high-sensitivity D-dimer (or PERC if very low risk)." to SeverityTone.NORMAL
            score <= 6.0 -> "PE Likely (Moderate: 4.5–6.0) — CT pulmonary angiography (CTPA) indicated." to SeverityTone.CAUTION
            else -> "PE Likely (High: >6.0) — proceed to CTPA; consider empiric anticoagulation if delay." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = String.format(java.util.Locale.US, "%.1f", score),
            unit = "points (PE)",
            interpretation = interp,
            tone = tone
        )
    }

    /** 9. Glasgow Coma Scale */
    fun gcs(eye: Int, verbal: Int, motor: Int): CalculatorResult {
        val e = eye.coerceIn(1, 4)
        val v = verbal.coerceIn(1, 5)
        val m = motor.coerceIn(1, 6)
        val total = e + v + m
        val (interp, tone) = when {
            total >= 13 -> "Mild impairment (13–15)." to SeverityTone.NORMAL
            total >= 9 -> "Moderate impairment (9–12) — close airway & neurological monitoring." to SeverityTone.CAUTION
            else -> "Severe impairment (≤8) — coma; assess urgently for definitive airway protection." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = total.toString(),
            unit = "/ 15 (E$e V$v M$m)",
            interpretation = interp,
            tone = tone
        )
    }

    /** 10. NEWS2 */
    fun news2(
        respRate: Int,
        spo2: Int,
        hypercapnicScale2: Boolean,
        onSupplementalO2: Boolean,
        systolicBp: Int,
        heartRate: Int,
        isAlert: Boolean,
        tempCelsius: Double
    ): CalculatorResult {
        val rrScore = when {
            respRate <= 8 || respRate >= 25 -> 3
            respRate in 21..24 -> 2
            respRate in 9..11 -> 1
            else -> 0
        }
        val spo2Score = if (!hypercapnicScale2) {
            when {
                spo2 <= 91 -> 3
                spo2 in 92..93 -> 2
                spo2 in 94..95 -> 1
                else -> 0
            }
        } else {
            when {
                spo2 <= 83 -> 3
                spo2 in 84..85 -> 2
                spo2 in 86..87 -> 1
                spo2 in 88..92 -> 0
                spo2 in 93..94 -> if (onSupplementalO2) 1 else 0
                spo2 in 95..96 -> if (onSupplementalO2) 2 else 0
                else -> if (onSupplementalO2) 3 else 0
            }
        }
        val o2Score = if (onSupplementalO2) 2 else 0
        val sbpScore = when {
            systolicBp <= 90 || systolicBp >= 220 -> 3
            systolicBp in 91..100 -> 2
            systolicBp in 101..110 -> 1
            else -> 0
        }
        val hrScore = when {
            heartRate <= 40 || heartRate >= 131 -> 3
            heartRate in 111..130 -> 2
            heartRate in 41..50 || heartRate in 91..110 -> 1
            else -> 0
        }
        val avpuScore = if (isAlert) 0 else 3
        val tempScore = when {
            tempCelsius <= 35.0 -> 3
            tempCelsius >= 39.1 -> 2
            tempCelsius in 35.1..36.0 || tempCelsius in 38.1..39.0 -> 1
            else -> 0
        }

        val subScores = listOf(rrScore, spo2Score, o2Score, sbpScore, hrScore, avpuScore, tempScore)
        val total = subScores.sum()
        val anyRedParam = subScores.any { it == 3 }

        val (interp, tone) = when {
            total >= 7 -> "High clinical risk (≥7) — emergency assessment by critical care/senior team." to SeverityTone.HIGH_RISK
            total in 5..6 -> "Medium clinical risk (5–6) — urgent clinician review within 1 hour." to SeverityTone.HIGH_RISK
            anyRedParam -> "Low-Medium risk (single parameter score = 3) — urgent ward-based review." to SeverityTone.CAUTION
            else -> "Low clinical risk (0–4) — routine monitoring per ward protocol." to SeverityTone.NORMAL
        }
        return CalculatorResult(
            primaryValue = total.toString(),
            unit = "points",
            interpretation = interp,
            tone = tone,
            secondaryDetails = listOf(
                "Sub-scores" to "RR:$rrScore SpO₂:$spo2Score O₂:$o2Score BP:$sbpScore HR:$hrScore CNS:$avpuScore T:$tempScore"
            )
        )
    }

    /** 11. APGAR Score */
    fun apgar(appearance: Int, pulse: Int, grimace: Int, activity: Int, respiration: Int): CalculatorResult {
        val total = appearance.coerceIn(0, 2) +
            pulse.coerceIn(0, 2) +
            grimace.coerceIn(0, 2) +
            activity.coerceIn(0, 2) +
            respiration.coerceIn(0, 2)
        val (interp, tone) = when {
            total >= 7 -> "Reassuring (7–10) — routine newborn care." to SeverityTone.NORMAL
            total in 4..6 -> "Moderately abnormal (4–6) — stimulation, airway clearance, respiratory support as needed." to SeverityTone.CAUTION
            else -> "Critically low (0–3) — immediate neonatal resuscitation (NRP/IAP)." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = total.toString(),
            unit = "/ 10",
            interpretation = interp,
            tone = tone
        )
    }

    /** 12. Paediatric Weight-Based Dose Helper */
    fun paediatricDose(
        weightKg: Double,
        mgPerKgPerDay: Double,
        dosesPerDay: Int,
        concentrationMgPerMl: Double?,
        maxDailyDoseMg: Double?
    ): CalculatorResult {
        require(weightKg > 0 && mgPerKgPerDay > 0 && dosesPerDay > 0)
        val rawDaily = weightKg * mgPerKgPerDay
        val capped = maxDailyDoseMg != null && maxDailyDoseMg > 0 && rawDaily > maxDailyDoseMg
        val effectiveDaily = if (capped) maxDailyDoseMg else rawDaily
        val perDoseMg = effectiveDaily / dosesPerDay

        val details = mutableListOf(
            "Total Daily Dose" to "${String.format(java.util.Locale.US, "%.1f", effectiveDaily)} mg/day",
            "Frequency" to "$dosesPerDay dose(s)/day"
        )
        if (concentrationMgPerMl != null && concentrationMgPerMl > 0) {
            val volMl = perDoseMg / concentrationMgPerMl
            details.add("Liquid Volume / Dose" to "${String.format(java.util.Locale.US, "%.2f", volMl)} mL")
        }
        return CalculatorResult(
            primaryValue = String.format(java.util.Locale.US, "%.1f", perDoseMg),
            unit = "mg / dose",
            interpretation = if (capped) {
                "Capped at adult/maximum daily dose (${String.format(java.util.Locale.US, "%.0f", maxDailyDoseMg)} mg/day). Double-check formulation strength."
            } else {
                "Calculated weight-based single dose. Always verify against IAP/BNFC/product monograph max caps."
            },
            tone = if (capped) SeverityTone.CAUTION else SeverityTone.NORMAL,
            secondaryDetails = details
        )
    }

    /** 13. Corrected Calcium */
    fun correctedCalcium(totalCalciumMgDl: Double, albuminGDl: Double): CalculatorResult {
        val corrected = totalCalciumMgDl + 0.8 * (4.0 - albuminGDl)
        val (interp, tone) = when {
            corrected < 8.5 -> "Hypocalcaemia (<8.5 mg/dL) — evaluate ionized Ca, Mg, PTH, Vitamin D." to SeverityTone.HIGH_RISK
            corrected <= 10.5 -> "Normal corrected serum calcium (8.5–10.5 mg/dL)." to SeverityTone.NORMAL
            corrected <= 12.0 -> "Mild hypercalcaemia (10.6–12.0 mg/dL)." to SeverityTone.CAUTION
            else -> "Moderate-to-severe hypercalcaemia (>12.0 mg/dL) — urgent hydration & workup." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = String.format(java.util.Locale.US, "%.2f", corrected),
            unit = "mg/dL",
            interpretation = interp,
            tone = tone,
            secondaryDetails = listOf(
                "SI Conversion" to "${String.format(java.util.Locale.US, "%.2f", corrected * 0.2495)} mmol/L"
            )
        )
    }

    /** 14. Anion Gap & Albumin-Corrected Anion Gap */
    fun anionGap(sodium: Double, chloride: Double, bicarbonate: Double, albuminGDl: Double?): CalculatorResult {
        val ag = sodium - (chloride + bicarbonate)
        val correctedAg = if (albuminGDl != null && albuminGDl > 0) {
            ag + 2.5 * (4.0 - albuminGDl)
        } else ag
        val primary = if (albuminGDl != null && albuminGDl > 0) correctedAg else ag
        val (interp, tone) = when {
            primary > 12.0 -> "Elevated anion gap (>12 mEq/L) — evaluate HAGMA causes (GOLDMARK: ketoacidosis, lactic acidosis, uraemia, toxic alcohols, salicylates)." to SeverityTone.HIGH_RISK
            primary < 6.0 -> "Low anion gap (<6 mEq/L) — consider hypoalbuminaemia, lithium, paraproteinaemia, or lab error." to SeverityTone.CAUTION
            else -> "Normal anion gap (6–12 mEq/L)." to SeverityTone.NORMAL
        }
        val details = if (albuminGDl != null && albuminGDl > 0) {
            listOf("Uncorrected AG" to "${String.format(java.util.Locale.US, "%.1f", ag)} mEq/L")
        } else emptyList()
        return CalculatorResult(
            primaryValue = String.format(java.util.Locale.US, "%.1f", primary),
            unit = if (albuminGDl != null) "mEq/L (Albumin-corrected)" else "mEq/L",
            interpretation = interp,
            tone = tone,
            secondaryDetails = details
        )
    }

    /** 15. Mean Arterial Pressure (MAP) */
    fun map(sbp: Double, dbp: Double): CalculatorResult {
        val mapVal = (sbp + 2.0 * dbp) / 3.0
        val (interp, tone) = when {
            mapVal < 65.0 -> "Hypoperfusion risk (<65 mmHg) — below standard sepsis resuscitation target." to SeverityTone.HIGH_RISK
            mapVal <= 100.0 -> "Normal systemic perfusion pressure (65–100 mmHg)." to SeverityTone.NORMAL
            else -> "Elevated MAP (>100 mmHg) — evaluate for hypertension or hypertensive urgency." to SeverityTone.CAUTION
        }
        return CalculatorResult(
            primaryValue = String.format(java.util.Locale.US, "%.1f", mapVal),
            unit = "mmHg",
            interpretation = interp,
            tone = tone,
            secondaryDetails = listOf("Pulse Pressure" to "${String.format(java.util.Locale.US, "%.0f", sbp - dbp)} mmHg")
        )
    }

    /** 16. QTc (Bazett & Fridericia) */
    fun qtc(qtMs: Double, heartRateBpm: Double): CalculatorResult {
        require(qtMs > 0 && heartRateBpm > 0)
        val rrSec = 60.0 / heartRateBpm
        val bazett = qtMs / sqrt(rrSec)
        val fridericia = qtMs / rrSec.pow(1.0 / 3.0)

        // Fridericia is preferred at heart rates <60 or >100 bpm
        val preferred = if (heartRateBpm < 60 || heartRateBpm > 100) fridericia else bazett
        val (interp, tone) = when {
            preferred >= 500 -> "Markedly prolonged (≥500 ms) — high Torsades de Pointes risk! Review QT-prolonging drugs, K⁺, Mg²⁺." to SeverityTone.HIGH_RISK
            preferred >= 470 -> "Prolonged (470–499 ms) — caution with antipsychotics, macrolides, fluoroquinolones, ondansetron." to SeverityTone.CAUTION
            preferred >= 450 -> "Borderline (450–469 ms; prolonged in males >450 ms, borderline in females)." to SeverityTone.CAUTION
            else -> "Normal QTc (<450 ms)." to SeverityTone.NORMAL
        }
        return CalculatorResult(
            primaryValue = String.format(java.util.Locale.US, "%.0f", fridericia),
            unit = "ms (Fridericia)",
            interpretation = interp,
            tone = tone,
            secondaryDetails = listOf(
                "Bazett QTc" to "${String.format(java.util.Locale.US, "%.0f", bazett)} ms",
                "RR Interval" to "${String.format(java.util.Locale.US, "%.2f", rrSec)} s"
            )
        )
    }

    /** 17. PHQ-9 */
    fun phq9(itemScores: List<Int>): CalculatorResult {
        val normalized = itemScores.take(9).map { it.coerceIn(0, 3) }
        val total = normalized.sum()
        val item9Positive = (normalized.getOrNull(8) ?: 0) > 0
        val (interp, tone) = when {
            total <= 4 -> "Minimal or no depression (0–4)." to SeverityTone.NORMAL
            total <= 9 -> "Mild depression (5–9) — watchful waiting, repeat PHQ-9." to SeverityTone.CAUTION
            total <= 14 -> "Moderate depression (10–14) — consider psychotherapy and/or pharmacotherapy." to SeverityTone.CAUTION
            total <= 19 -> "Moderately severe depression (15–19) — active treatment with antidepressant and/or psychotherapy." to SeverityTone.HIGH_RISK
            else -> "Severe depression (20–27) — immediate pharmacotherapy + specialist psychiatry care." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = total.toString(),
            unit = "/ 27",
            interpretation = interp,
            tone = if (item9Positive) SeverityTone.HIGH_RISK else tone,
            safetyAlert = if (item9Positive) {
                "Item 9 (suicidal/self-harm ideation) is positive — perform immediate structured suicide risk assessment. India Tele-MANAS: 14416."
            } else null
        )
    }

    /** 18. GAD-7 */
    fun gad7(itemScores: List<Int>): CalculatorResult {
        val total = itemScores.take(7).sumOf { it.coerceIn(0, 3) }
        val (interp, tone) = when {
            total <= 4 -> "Minimal anxiety (0–4)." to SeverityTone.NORMAL
            total <= 9 -> "Mild anxiety (5–9)." to SeverityTone.CAUTION
            total <= 14 -> "Moderate anxiety (10–14) — further diagnostic assessment warranted." to SeverityTone.CAUTION
            else -> "Severe anxiety (15–21) — active treatment recommended." to SeverityTone.HIGH_RISK
        }
        return CalculatorResult(
            primaryValue = total.toString(),
            unit = "/ 21",
            interpretation = interp,
            tone = tone
        )
    }

    /** 19. AUDIT-C */
    fun auditC(q1: Int, q2: Int, q3: Int, isFemale: Boolean): CalculatorResult {
        val total = q1.coerceIn(0, 4) + q2.coerceIn(0, 4) + q3.coerceIn(0, 4)
        val threshold = if (isFemale) 3 else 4
        val positive = total >= threshold
        val (interp, tone) = if (positive) {
            "Positive screen (≥$threshold for ${if (isFemale) "women" else "men"}) — indicates hazardous drinking or possible alcohol use disorder; administer full AUDIT-10 & brief intervention." to SeverityTone.HIGH_RISK
        } else {
            "Negative screen (<$threshold) — lower-risk alcohol consumption." to SeverityTone.NORMAL
        }
        return CalculatorResult(
            primaryValue = total.toString(),
            unit = "/ 12",
            interpretation = interp,
            tone = tone
        )
    }

    /** 20. CIWA-Ar Alcohol Withdrawal Scale */
    fun ciwaAr(itemScores: List<Int>): CalculatorResult {
        val first9 = (0 until 9).sumOf { idx -> (itemScores.getOrNull(idx) ?: 0).coerceIn(0, 7) }
        val orientation = (itemScores.getOrNull(9) ?: 0).coerceIn(0, 4)
        val total = first9 + orientation

        val (interp, tone) = when {
            total >= 16 -> "Severe withdrawal (≥16) — high risk of delirium tremens/seizures; urgent pharmacotherapy, parenteral thiamine, and close inpatient monitoring." to SeverityTone.HIGH_RISK
            total >= 8 -> "Moderate withdrawal (8–15) — initiate symptom-triggered benzodiazepine therapy and oral/parenteral thiamine." to SeverityTone.CAUTION
            else -> "Mild / minimal withdrawal (<8) — supportive care and serial reassessment; routine benzodiazepines usually not required." to SeverityTone.NORMAL
        }
        return CalculatorResult(
            primaryValue = total.toString(),
            unit = "/ 67",
            interpretation = interp,
            tone = tone,
            secondaryDetails = listOf(
                "Severity Band" to when {
                    total >= 16 -> "Severe (≥16)"
                    total >= 8 -> "Moderate (8–15)"
                    else -> "Minimal/Mild (0–7)"
                }
            )
        )
    }

    /** 21. C-SSRS 6-Item Suicide Risk Triage Screener */
    fun cSsrs(
        q1WishDead: Boolean,
        q2SuicidalThoughts: Boolean,
        q3ThoughtsWithMethod: Boolean,
        q4IntentWithoutPlan: Boolean,
        q5PlanAndIntent: Boolean,
        q6BehaviourLifetime: Boolean,
        q6BehaviourPast3Months: Boolean
    ): CalculatorResult {
        val anyPositive = q1WishDead || q2SuicidalThoughts || q3ThoughtsWithMethod ||
            q4IntentWithoutPlan || q5PlanAndIntent || q6BehaviourLifetime || q6BehaviourPast3Months

        val (level, interp, tone) = when {
            q4IntentWithoutPlan || q5PlanAndIntent || q6BehaviourPast3Months -> Triple(
                "High Risk",
                "High acute suicide risk (intent, plan, or recent behaviour within 3 months) — immediate psychiatric crisis intervention, continuous observation, and lethal-means restriction.",
                SeverityTone.HIGH_RISK
            )
            q3ThoughtsWithMethod || q6BehaviourLifetime -> Triple(
                "Moderate Risk",
                "Moderate suicide risk (ideation with method or lifetime suicidal behaviour) — prompt specialist psychiatric evaluation and structured safety planning.",
                SeverityTone.HIGH_RISK
            )
            q1WishDead || q2SuicidalThoughts -> Triple(
                "Low Risk",
                "Low risk (passive wish to die or non-specific thoughts without method/intent/plan) — outpatient mental health evaluation, crisis contacts, and safety planning.",
                SeverityTone.CAUTION
            )
            else -> Triple(
                "No Risk Flag",
                "Negative screen — no suicidal ideation or behaviour endorsed on C-SSRS triage items.",
                SeverityTone.NORMAL
            )
        }

        return CalculatorResult(
            primaryValue = level,
            unit = "C-SSRS Triage",
            interpretation = interp,
            tone = tone,
            safetyAlert = if (anyPositive) {
                "Positive suicide risk screen — perform immediate clinical risk formulation & safety planning. India Tele-MANAS: 14416 · Emergency: 112."
            } else null
        )
    }
}
