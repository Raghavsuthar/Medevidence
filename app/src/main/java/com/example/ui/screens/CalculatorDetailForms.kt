package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.calculators.CalculatorId
import com.example.domain.calculators.CalculatorResult
import com.example.domain.calculators.ClinicalCalculators

/**
 * Interactive deterministic input forms for all 19 clinical calculators.
 * Updates results reactively with zero network or LLM dependency.
 */
@Composable
fun CalculatorFormHost(
    calculatorId: CalculatorId,
    onResultComputed: (CalculatorResult?) -> Unit
) {
    when (calculatorId) {
        CalculatorId.EGFR_CKD_EPI -> EgfrForm(onResultComputed)
        CalculatorId.COCKCROFT_GAULT -> CockcroftGaultForm(onResultComputed)
        CalculatorId.BMI_BSA -> BmiBsaForm(onResultComputed)
        CalculatorId.MELD_NA -> MeldNaForm(onResultComputed)
        CalculatorId.CHA2DS2_VASC -> Cha2ds2VascForm(onResultComputed)
        CalculatorId.HAS_BLED -> HasBledForm(onResultComputed)
        CalculatorId.CURB_65 -> Curb65Form(onResultComputed)
        CalculatorId.WELLS_DVT_PE -> WellsForm(onResultComputed)
        CalculatorId.GCS -> GcsForm(onResultComputed)
        CalculatorId.NEWS2 -> News2Form(onResultComputed)
        CalculatorId.APGAR -> ApgarForm(onResultComputed)
        CalculatorId.PAED_DOSE -> PaedDoseForm(onResultComputed)
        CalculatorId.CORRECTED_CALCIUM -> CorrectedCalciumForm(onResultComputed)
        CalculatorId.ANION_GAP -> AnionGapForm(onResultComputed)
        CalculatorId.MAP -> MapForm(onResultComputed)
        CalculatorId.QTC -> QtcForm(onResultComputed)
        CalculatorId.PHQ_9 -> Phq9Form(onResultComputed)
        CalculatorId.GAD_7 -> Gad7Form(onResultComputed)
        CalculatorId.AUDIT_C -> AuditCForm(onResultComputed)
        CalculatorId.CIWA_AR -> CiwaArForm(onResultComputed)
        CalculatorId.C_SSRS -> CSsrsForm(onResultComputed)
    }
}

@Composable
private fun NumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    unit: String = "",
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { next ->
            if (next.isEmpty() || next.matches(Regex("""^\d*\.?\d*$"""))) onValueChange(next)
        },
        label = { Text(label) },
        suffix = if (unit.isNotBlank()) ({ Text(unit, style = MaterialTheme.typography.labelSmall) }) else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun SexToggleRow(isFemale: Boolean, onChange: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilterChip(selected = !isFemale, onClick = { onChange(false) }, label = { Text("Male") })
        FilterChip(selected = isFemale, onClick = { onChange(true) }, label = { Text("Female") })
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit, ptsLabel: String = "") {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) }
            .minimumInteractiveComponentSize()
            .padding(vertical = 2.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = onToggle)
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        if (ptsLabel.isNotBlank()) {
            Text(
                text = ptsLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun EgfrForm(onResult: (CalculatorResult?) -> Unit) {
    var age by remember { mutableStateOf("54") }
    var cr by remember { mutableStateOf("1.6") }
    var isUmol by remember { mutableStateOf(false) }
    var isFemale by remember { mutableStateOf(false) }

    LaunchedEffect(age, cr, isUmol, isFemale) {
        val a = age.toDoubleOrNull()
        val cRaw = cr.toDoubleOrNull()
        val cMg = if (cRaw != null) (if (isUmol) cRaw / 88.4 else cRaw) else null
        onResult(if (a != null && a > 0 && cMg != null && cMg > 0) ClinicalCalculators.ckdEpi2021(a, cMg, isFemale) else null)
    }

    SexToggleRow(isFemale) { isFemale = it }
    NumericField("Age", age, { age = it }, "years")
    NumericField("Serum Creatinine", cr, { cr = it }, if (isUmol) "µmol/L" else "mg/dL")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !isUmol, onClick = { isUmol = false }, label = { Text("mg/dL") })
        FilterChip(selected = isUmol, onClick = { isUmol = true }, label = { Text("µmol/L") })
    }
}

@Composable
private fun CockcroftGaultForm(onResult: (CalculatorResult?) -> Unit) {
    var age by remember { mutableStateOf("65") }
    var weight by remember { mutableStateOf("64") }
    var cr by remember { mutableStateOf("1.5") }
    var isFemale by remember { mutableStateOf(false) }

    LaunchedEffect(age, weight, cr, isFemale) {
        val a = age.toDoubleOrNull()
        val w = weight.toDoubleOrNull()
        val c = cr.toDoubleOrNull()
        onResult(if (a != null && w != null && c != null && a > 0 && w > 0 && c > 0) ClinicalCalculators.cockcroftGault(a, w, c, isFemale) else null)
    }

    SexToggleRow(isFemale) { isFemale = it }
    NumericField("Age", age, { age = it }, "years")
    NumericField("Weight", weight, { weight = it }, "kg")
    NumericField("Serum Creatinine", cr, { cr = it }, "mg/dL")
}

@Composable
private fun BmiBsaForm(onResult: (CalculatorResult?) -> Unit) {
    var weight by remember { mutableStateOf("68") }
    var height by remember { mutableStateOf("170") }

    LaunchedEffect(weight, height) {
        val w = weight.toDoubleOrNull()
        val h = height.toDoubleOrNull()
        onResult(if (w != null && h != null && w > 0 && h > 0) ClinicalCalculators.bmiAndBsa(w, h) else null)
    }

    NumericField("Weight", weight, { weight = it }, "kg")
    NumericField("Height", height, { height = it }, "cm")
}

@Composable
private fun MeldNaForm(onResult: (CalculatorResult?) -> Unit) {
    var bili by remember { mutableStateOf("2.8") }
    var inr by remember { mutableStateOf("1.6") }
    var cr by remember { mutableStateOf("1.4") }
    var na by remember { mutableStateOf("132") }
    var dialysis by remember { mutableStateOf(false) }

    LaunchedEffect(bili, inr, cr, na, dialysis) {
        val b = bili.toDoubleOrNull()
        val i = inr.toDoubleOrNull()
        val c = cr.toDoubleOrNull()
        val n = na.toDoubleOrNull()
        onResult(if (b != null && i != null && c != null && n != null && b > 0 && i > 0 && c > 0) {
            ClinicalCalculators.meldNa(b, i, c, n, dialysis)
        } else null)
    }

    NumericField("Total Bilirubin", bili, { bili = it }, "mg/dL")
    NumericField("INR", inr, { inr = it })
    NumericField("Serum Creatinine", cr, { cr = it }, "mg/dL")
    NumericField("Serum Sodium", na, { na = it }, "mEq/L")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Dialysis ≥2 times in past week", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = dialysis, onCheckedChange = { dialysis = it })
    }
}

@Composable
private fun Cha2ds2VascForm(onResult: (CalculatorResult?) -> Unit) {
    var chf by remember { mutableStateOf(false) }
    var htn by remember { mutableStateOf(true) }
    var age75 by remember { mutableStateOf(false) }
    var dm by remember { mutableStateOf(true) }
    var stroke by remember { mutableStateOf(false) }
    var vasc by remember { mutableStateOf(false) }
    var age65 by remember { mutableStateOf(true) }
    var female by remember { mutableStateOf(false) }

    LaunchedEffect(chf, htn, age75, dm, stroke, vasc, age65, female) {
        onResult(ClinicalCalculators.cha2ds2Vasc(chf, htn, age75, dm, stroke, vasc, age65, female))
    }

    CheckRow("Congestive Heart Failure / LV dysfunction", chf, { chf = it }, "+1")
    CheckRow("Hypertension", htn, { htn = it }, "+1")
    CheckRow("Age ≥75 years", age75, { age75 = it; if (it) age65 = false }, "+2")
    CheckRow("Diabetes mellitus", dm, { dm = it }, "+1")
    CheckRow("Prior Stroke / TIA / Thromboembolism", stroke, { stroke = it }, "+2")
    CheckRow("Vascular disease (MI, PAD, aortic plaque)", vasc, { vasc = it }, "+1")
    CheckRow("Age 65–74 years", age65, { age65 = it; if (it) age75 = false }, "+1")
    CheckRow("Female sex category", female, { female = it }, "+1")
}

@Composable
private fun HasBledForm(onResult: (CalculatorResult?) -> Unit) {
    var htn by remember { mutableStateOf(false) }
    var renal by remember { mutableStateOf(false) }
    var liver by remember { mutableStateOf(false) }
    var stroke by remember { mutableStateOf(false) }
    var bleed by remember { mutableStateOf(false) }
    var inr by remember { mutableStateOf(false) }
    var age65 by remember { mutableStateOf(true) }
    var drugs by remember { mutableStateOf(false) }
    var alcohol by remember { mutableStateOf(false) }

    LaunchedEffect(htn, renal, liver, stroke, bleed, inr, age65, drugs, alcohol) {
        onResult(ClinicalCalculators.hasBled(htn, renal, liver, stroke, bleed, inr, age65, drugs, alcohol))
    }

    CheckRow("Uncontrolled Hypertension (SBP >160 mmHg)", htn, { htn = it }, "+1")
    CheckRow("Abnormal Renal Function (dialysis / Cr >2.26)", renal, { renal = it }, "+1")
    CheckRow("Abnormal Liver Function (cirrhosis / Bili >2×)", liver, { liver = it }, "+1")
    CheckRow("Stroke History", stroke, { stroke = it }, "+1")
    CheckRow("Prior Major Bleeding or Predisposition", bleed, { bleed = it }, "+1")
    CheckRow("Labile INR (TTR <60% on warfarin)", inr, { inr = it }, "+1")
    CheckRow("Elderly (Age >65 years)", age65, { age65 = it }, "+1")
    CheckRow("Concomitant Antiplatelets or NSAIDs", drugs, { drugs = it }, "+1")
    CheckRow("Alcohol Use (≥8 drinks/week)", alcohol, { alcohol = it }, "+1")
}

@Composable
private fun Curb65Form(onResult: (CalculatorResult?) -> Unit) {
    var c by remember { mutableStateOf(false) }
    var u by remember { mutableStateOf(false) }
    var r by remember { mutableStateOf(true) }
    var b by remember { mutableStateOf(false) }
    var age by remember { mutableStateOf(true) }

    LaunchedEffect(c, u, r, b, age) {
        onResult(ClinicalCalculators.curb65(c, u, r, b, age))
    }

    CheckRow("Confusion (new disorientation / AMTS ≤8)", c, { c = it }, "+1")
    CheckRow("Urea >7 mmol/L (BUN >19 mg/dL or Serum Urea >42 mg/dL)", u, { u = it }, "+1")
    CheckRow("Respiratory Rate ≥30 breaths/min", r, { r = it }, "+1")
    CheckRow("Blood Pressure: SBP <90 or DBP ≤60 mmHg", b, { b = it }, "+1")
    CheckRow("Age ≥65 years", age, { age = it }, "+1")
}

@Composable
private fun WellsForm(onResult: (CalculatorResult?) -> Unit) {
    var isPe by remember { mutableStateOf(false) }
    // DVT items
    var cancer by remember { mutableStateOf(false) }
    var paralysis by remember { mutableStateOf(false) }
    var bedridden by remember { mutableStateOf(false) }
    var tenderness by remember { mutableStateOf(true) }
    var entireLeg by remember { mutableStateOf(false) }
    var calf3cm by remember { mutableStateOf(true) }
    var edema by remember { mutableStateOf(false) }
    var collateral by remember { mutableStateOf(false) }
    var prevDvt by remember { mutableStateOf(false) }
    var altDx by remember { mutableStateOf(false) }
    // PE items
    var peDvtSigns by remember { mutableStateOf(true) }
    var peMostLikely by remember { mutableStateOf(true) }
    var hr100 by remember { mutableStateOf(false) }
    var immob by remember { mutableStateOf(false) }
    var prevVte by remember { mutableStateOf(false) }
    var hemoptysis by remember { mutableStateOf(false) }
    var malignancy by remember { mutableStateOf(false) }

    LaunchedEffect(
        isPe, cancer, paralysis, bedridden, tenderness, entireLeg, calf3cm, edema, collateral, prevDvt, altDx,
        peDvtSigns, peMostLikely, hr100, immob, prevVte, hemoptysis, malignancy
    ) {
        onResult(
            if (!isPe) {
                ClinicalCalculators.wellsDvt(cancer, paralysis, bedridden, tenderness, entireLeg, calf3cm, edema, collateral, prevDvt, altDx)
            } else {
                ClinicalCalculators.wellsPe(peDvtSigns, peMostLikely, hr100, immob, prevVte, hemoptysis, malignancy)
            }
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !isPe, onClick = { isPe = false }, label = { Text("Wells DVT") })
        FilterChip(selected = isPe, onClick = { isPe = true }, label = { Text("Wells PE") })
    }

    if (!isPe) {
        CheckRow("Active cancer (within 6 months)", cancer, { cancer = it }, "+1")
        CheckRow("Paralysis, paresis, or recent plaster immobilization", paralysis, { paralysis = it }, "+1")
        CheckRow("Bedridden >3 days or major surgery within 12 weeks", bedridden, { bedridden = it }, "+1")
        CheckRow("Localized tenderness along deep venous system", tenderness, { tenderness = it }, "+1")
        CheckRow("Entire leg swollen", entireLeg, { entireLeg = it }, "+1")
        CheckRow("Calf swelling >3 cm compared to asymptomatic leg", calf3cm, { calf3cm = it }, "+1")
        CheckRow("Pitting edema confined to symptomatic leg", edema, { edema = it }, "+1")
        CheckRow("Collateral superficial veins (non-varicose)", collateral, { collateral = it }, "+1")
        CheckRow("Previously documented DVT", prevDvt, { prevDvt = it }, "+1")
        CheckRow("Alternative diagnosis at least as likely as DVT", altDx, { altDx = it }, "−2")
    } else {
        CheckRow("Clinical signs and symptoms of DVT", peDvtSigns, { peDvtSigns = it }, "+3")
        CheckRow("PE is #1 diagnosis or equally likely", peMostLikely, { peMostLikely = it }, "+3")
        CheckRow("Heart rate >100 bpm", hr100, { hr100 = it }, "+1.5")
        CheckRow("Immobilization ≥3 days or surgery in past 4 weeks", immob, { immob = it }, "+1.5")
        CheckRow("Previous DVT or PE", prevVte, { prevVte = it }, "+1.5")
        CheckRow("Haemoptysis", hemoptysis, { hemoptysis = it }, "+1")
        CheckRow("Malignancy (treatment within 6 months / palliative)", malignancy, { malignancy = it }, "+1")
    }
}

@Composable
private fun GcsForm(onResult: (CalculatorResult?) -> Unit) {
    var eye by remember { mutableIntStateOf(4) }
    var verbal by remember { mutableIntStateOf(5) }
    var motor by remember { mutableIntStateOf(6) }

    LaunchedEffect(eye, verbal, motor) { onResult(ClinicalCalculators.gcs(eye, verbal, motor)) }

    ScoreSelector(
        title = "Eye Opening (E)",
        options = listOf(4 to "4 — Spontaneous", 3 to "3 — To speech", 2 to "2 — To pressure/pain", 1 to "1 — None"),
        selected = eye,
        onSelect = { eye = it }
    )
    HorizontalDivider()
    ScoreSelector(
        title = "Verbal Response (V)",
        options = listOf(5 to "5 — Oriented", 4 to "4 — Confused", 3 to "3 — Words", 2 to "2 — Sounds", 1 to "1 — None"),
        selected = verbal,
        onSelect = { verbal = it }
    )
    HorizontalDivider()
    ScoreSelector(
        title = "Motor Response (M)",
        options = listOf(
            6 to "6 — Obeys commands", 5 to "5 — Localizing", 4 to "4 — Normal flexion",
            3 to "3 — Abnormal flexion", 2 to "2 — Extension", 1 to "1 — None"
        ),
        selected = motor,
        onSelect = { motor = it }
    )
}

@Composable
private fun News2Form(onResult: (CalculatorResult?) -> Unit) {
    var rr by remember { mutableStateOf("20") }
    var spo2 by remember { mutableStateOf("95") }
    var scale2 by remember { mutableStateOf(false) }
    var onO2 by remember { mutableStateOf(false) }
    var sbp by remember { mutableStateOf("118") }
    var hr by remember { mutableStateOf("92") }
    var alert by remember { mutableStateOf(true) }
    var temp by remember { mutableStateOf("37.8") }

    LaunchedEffect(rr, spo2, scale2, onO2, sbp, hr, alert, temp) {
        val r = rr.toIntOrNull()
        val s = spo2.toIntOrNull()
        val bp = sbp.toIntOrNull()
        val h = hr.toIntOrNull()
        val t = temp.toDoubleOrNull()
        onResult(if (r != null && s != null && bp != null && h != null && t != null) {
            ClinicalCalculators.news2(r, s, scale2, onO2, bp, h, alert, t)
        } else null)
    }

    NumericField("Respiratory Rate", rr, { rr = it }, "/min")
    NumericField("SpO₂", spo2, { spo2 = it }, "%")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Hypercapnic COPD target (Scale 2: 88–92%)", style = MaterialTheme.typography.bodySmall)
        Switch(checked = scale2, onCheckedChange = { scale2 = it })
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("On Supplemental Oxygen", style = MaterialTheme.typography.bodySmall)
        Switch(checked = onO2, onCheckedChange = { onO2 = it })
    }
    NumericField("Systolic Blood Pressure", sbp, { sbp = it }, "mmHg")
    NumericField("Heart Rate", hr, { hr = it }, "bpm")
    NumericField("Temperature", temp, { temp = it }, "°C")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Consciousness: Alert (uncheck for CVPU)", style = MaterialTheme.typography.bodySmall)
        Switch(checked = alert, onCheckedChange = { alert = it })
    }
}

@Composable
private fun ApgarForm(onResult: (CalculatorResult?) -> Unit) {
    var a by remember { mutableIntStateOf(2) }
    var p by remember { mutableIntStateOf(2) }
    var g by remember { mutableIntStateOf(2) }
    var ac by remember { mutableIntStateOf(2) }
    var r by remember { mutableIntStateOf(2) }

    LaunchedEffect(a, p, g, ac, r) { onResult(ClinicalCalculators.apgar(a, p, g, ac, r)) }

    ScoreSelector("Appearance (Skin colour)", listOf(0 to "0 Blue/pale", 1 to "1 Acrocyanosis", 2 to "2 All pink"), a) { a = it }
    ScoreSelector("Pulse (Heart rate)", listOf(0 to "0 Absent", 1 to "1 <100 bpm", 2 to "2 ≥100 bpm"), p) { p = it }
    ScoreSelector("Grimace (Reflex irritability)", listOf(0 to "0 None", 1 to "1 Grimace", 2 to "2 Cry/active"), g) { g = it }
    ScoreSelector("Activity (Muscle tone)", listOf(0 to "0 Limp", 1 to "1 Some flexion", 2 to "2 Active motion"), ac) { ac = it }
    ScoreSelector("Respiration", listOf(0 to "0 Absent", 1 to "1 Slow/irregular", 2 to "2 Good cry"), r) { r = it }
}

@Composable
private fun PaedDoseForm(onResult: (CalculatorResult?) -> Unit) {
    var weight by remember { mutableStateOf("14") }
    var mgKgDay by remember { mutableStateOf("45") }
    var freq by remember { mutableStateOf("2") }
    var conc by remember { mutableStateOf("50") } // e.g. 250mg/5mL = 50 mg/mL
    var maxDaily by remember { mutableStateOf("1500") }

    LaunchedEffect(weight, mgKgDay, freq, conc, maxDaily) {
        val w = weight.toDoubleOrNull()
        val dose = mgKgDay.toDoubleOrNull()
        val f = freq.toIntOrNull()
        val c = conc.toDoubleOrNull()
        val cap = maxDaily.toDoubleOrNull()
        onResult(if (w != null && dose != null && f != null && w > 0 && dose > 0 && f > 0) {
            ClinicalCalculators.paediatricDose(w, dose, f, c, cap)
        } else null)
    }

    NumericField("Child Weight", weight, { weight = it }, "kg")
    NumericField("Target Daily Dose", mgKgDay, { mgKgDay = it }, "mg/kg/day")
    NumericField("Divided Doses per Day (e.g. 2 = BD, 3 = TDS)", freq, { freq = it }, "doses/day")
    NumericField("Syrup/Suspension Concentration (optional; 250mg/5mL = 50)", conc, { conc = it }, "mg/mL")
    NumericField("Max Adult/Daily Cap (optional)", maxDaily, { maxDaily = it }, "mg/day")
}

@Composable
private fun CorrectedCalciumForm(onResult: (CalculatorResult?) -> Unit) {
    var ca by remember { mutableStateOf("7.8") }
    var alb by remember { mutableStateOf("2.5") }

    LaunchedEffect(ca, alb) {
        val c = ca.toDoubleOrNull()
        val a = alb.toDoubleOrNull()
        onResult(if (c != null && a != null && c > 0 && a > 0) ClinicalCalculators.correctedCalcium(c, a) else null)
    }

    NumericField("Measured Total Serum Calcium", ca, { ca = it }, "mg/dL")
    NumericField("Serum Albumin", alb, { alb = it }, "g/dL")
}

@Composable
private fun AnionGapForm(onResult: (CalculatorResult?) -> Unit) {
    var na by remember { mutableStateOf("138") }
    var cl by remember { mutableStateOf("100") }
    var hco3 by remember { mutableStateOf("18") }
    var alb by remember { mutableStateOf("3.0") }

    LaunchedEffect(na, cl, hco3, alb) {
        val n = na.toDoubleOrNull()
        val c = cl.toDoubleOrNull()
        val h = hco3.toDoubleOrNull()
        val a = alb.toDoubleOrNull()
        onResult(if (n != null && c != null && h != null) ClinicalCalculators.anionGap(n, c, h, a) else null)
    }

    NumericField("Sodium (Na⁺)", na, { na = it }, "mEq/L")
    NumericField("Chloride (Cl⁻)", cl, { cl = it }, "mEq/L")
    NumericField("Bicarbonate (HCO₃⁻)", hco3, { hco3 = it }, "mEq/L")
    NumericField("Serum Albumin (optional for Figge correction)", alb, { alb = it }, "g/dL")
}

@Composable
private fun MapForm(onResult: (CalculatorResult?) -> Unit) {
    var sbp by remember { mutableStateOf("110") }
    var dbp by remember { mutableStateOf("70") }

    LaunchedEffect(sbp, dbp) {
        val s = sbp.toDoubleOrNull()
        val d = dbp.toDoubleOrNull()
        onResult(if (s != null && d != null && s > 0 && d > 0) ClinicalCalculators.map(s, d) else null)
    }

    NumericField("Systolic BP", sbp, { sbp = it }, "mmHg")
    NumericField("Diastolic BP", dbp, { dbp = it }, "mmHg")
}

@Composable
private fun QtcForm(onResult: (CalculatorResult?) -> Unit) {
    var qt by remember { mutableStateOf("400") }
    var hr by remember { mutableStateOf("78") }

    LaunchedEffect(qt, hr) {
        val q = qt.toDoubleOrNull()
        val h = hr.toDoubleOrNull()
        onResult(if (q != null && h != null && q > 0 && h > 0) ClinicalCalculators.qtc(q, h) else null)
    }

    NumericField("Measured QT Interval", qt, { qt = it }, "ms")
    NumericField("Heart Rate", hr, { hr = it }, "bpm")
}

@Composable
private fun Phq9Form(onResult: (CalculatorResult?) -> Unit) {
    val items = listOf(
        "1. Little interest or pleasure in doing things",
        "2. Feeling down, depressed, or hopeless",
        "3. Trouble falling/staying asleep, or sleeping too much",
        "4. Feeling tired or having little energy",
        "5. Poor appetite or overeating",
        "6. Feeling bad about yourself / failure",
        "7. Trouble concentrating on reading/tasks",
        "8. Psychomotor retardation or restlessness",
        "9. Thoughts of being better off dead or self-harm"
    )
    val scores = remember { mutableStateListOf(0, 0, 0, 0, 0, 0, 0, 0, 0) }
    LaunchedEffect(scores.toList()) { onResult(ClinicalCalculators.phq9(scores)) }

    Text(
        text = "Over the last 2 weeks (0 = Not at all · 1 = Several days · 2 = >Half days · 3 = Nearly every day)",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    items.forEachIndexed { idx, prompt ->
        LikertRow(prompt, scores[idx], maxScore = 3) { scores[idx] = it }
    }
}

@Composable
private fun Gad7Form(onResult: (CalculatorResult?) -> Unit) {
    val items = listOf(
        "1. Feeling nervous, anxious, or on edge",
        "2. Not being able to stop or control worrying",
        "3. Worrying too much about different things",
        "4. Trouble relaxing",
        "5. Being so restless it is hard to sit still",
        "6. Becoming easily annoyed or irritable",
        "7. Feeling afraid as if something awful might happen"
    )
    val scores = remember { mutableStateListOf(0, 0, 0, 0, 0, 0, 0) }
    LaunchedEffect(scores.toList()) { onResult(ClinicalCalculators.gad7(scores)) }

    Text(
        text = "Over the last 2 weeks (0 = Not at all · 1 = Several days · 2 = >Half days · 3 = Nearly every day)",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    items.forEachIndexed { idx, prompt ->
        LikertRow(prompt, scores[idx], maxScore = 3) { scores[idx] = it }
    }
}

@Composable
private fun AuditCForm(onResult: (CalculatorResult?) -> Unit) {
    var isFemale by remember { mutableStateOf(false) }
    var q1 by remember { mutableIntStateOf(1) }
    var q2 by remember { mutableIntStateOf(0) }
    var q3 by remember { mutableIntStateOf(0) }

    LaunchedEffect(q1, q2, q3, isFemale) { onResult(ClinicalCalculators.auditC(q1, q2, q3, isFemale)) }

    SexToggleRow(isFemale) { isFemale = it }
    LikertRow("1. How often do you have a drink containing alcohol? (0 Never – 4 ≥4x/wk)", q1, 4) { q1 = it }
    LikertRow("2. Standard drinks on a typical drinking day? (0: 1–2 · 4: ≥10)", q2, 4) { q2 = it }
    LikertRow("3. How often ≥6 drinks on one occasion? (0 Never – 4 Daily)", q3, 4) { q3 = it }
}

@Composable
private fun CiwaArForm(onResult: (CalculatorResult?) -> Unit) {
    val items = listOf(
        "1. Nausea and vomiting (0 none – 7 constant)" to 7,
        "2. Tremor (0 none – 7 severe even with arms not extended)" to 7,
        "3. Paroxysmal sweats (0 none – 7 drenching sweats)" to 7,
        "4. Anxiety (0 none – 7 acute panic)" to 7,
        "5. Agitation (0 normal – 7 paces/thrashes constantly)" to 7,
        "6. Tactile disturbances (0 none – 7 continuous hallucinations)" to 7,
        "7. Auditory disturbances (0 none – 7 continuous hallucinations)" to 7,
        "8. Visual disturbances (0 none – 7 continuous hallucinations)" to 7,
        "9. Headache / fullness in head (0 none – 7 extremely severe)" to 7,
        "10. Orientation & clouding of sensorium (0 oriented – 4 disoriented)" to 4
    )
    val scores = remember { mutableStateListOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0) }
    LaunchedEffect(scores.toList()) { onResult(ClinicalCalculators.ciwaAr(scores)) }

    items.forEachIndexed { idx, (prompt, maxVal) ->
        LikertRow(prompt, scores[idx], maxScore = maxVal) { scores[idx] = it }
    }
}

@Composable
private fun CSsrsForm(onResult: (CalculatorResult?) -> Unit) {
    var q1 by remember { mutableStateOf(false) }
    var q2 by remember { mutableStateOf(false) }
    var q3 by remember { mutableStateOf(false) }
    var q4 by remember { mutableStateOf(false) }
    var q5 by remember { mutableStateOf(false) }
    var q6Lifetime by remember { mutableStateOf(false) }
    var q6Recent by remember { mutableStateOf(false) }

    LaunchedEffect(q1, q2, q3, q4, q5, q6Lifetime, q6Recent) {
        onResult(ClinicalCalculators.cSsrs(q1, q2, q3, q4, q5, q6Lifetime, q6Recent))
    }

    Text(
        text = "Past 1 month ideation & lifetime/3-month suicidal behaviour triage:",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    CheckRow("1. Have you wished you were dead or wished you could go to sleep and not wake up?", q1, { q1 = it })
    CheckRow("2. Have you actually had any thoughts of killing yourself?", q2, { q2 = it })
    CheckRow("3. Have you been thinking about how you might do this?", q3, { q3 = it })
    CheckRow("4. Have you had these thoughts and had some intention of acting on them?", q4, { q4 = it })
    CheckRow("5. Have you started to work out or worked out the details of how to kill yourself and intend to carry out this plan?", q5, { q5 = it })
    HorizontalDivider()
    CheckRow("6a. Ever done anything, started to do anything, or prepared to do anything to end your life (Lifetime)?", q6Lifetime, { q6Lifetime = it })
    CheckRow("6b. Did this suicidal behaviour occur in the past 3 months?", q6Recent, { q6Recent = it })
}

@Composable
private fun ScoreSelector(
    title: String,
    options: List<Pair<Int, String>>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        options.forEach { (value, label) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LikertRow(
    prompt: String,
    selected: Int,
    maxScore: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(prompt, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (v in 0..maxScore) {
                FilterChip(
                    selected = selected == v,
                    onClick = { onSelect(v) },
                    label = { Text("$v") }
                )
            }
        }
    }
}
