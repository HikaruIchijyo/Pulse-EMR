package com.pulse.emr.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.ui.components.*

data class ScoreCriterion(val label: String, val points: Int, val hint: String = "")
data class ScoreResult(val name: String, val score: Int, val max: Int, val interpretation: String, val detail: String)

/** One selectable clinical score, used by the visit "Add score" sheet. */
data class ScoreDef(val key: String, val title: String, val subtitle: String)

val ScoreDefs: List<ScoreDef> = listOf(
    ScoreDef("alvarado", "Alvarado (MANTRELS) — Appendicitis", "Higher score = more likely appendicitis"),
    ScoreDef("ranson", "Ranson criteria — Pancreatitis", "Higher score = higher risk of severe pancreatitis"),
    ScoreDef("centor", "Centor / McIsaac — Sore throat", "Helps decide strep throat likelihood"),
    ScoreDef("curb65", "CURB-65 — Pneumonia severity", "Higher score = more severe pneumonia"),
    ScoreDef("wells", "Wells score — DVT", "Higher score = DVT more likely"),
    ScoreDef("gcs", "GCS — Consciousness", "Eye + Verbal + Motor score"),
    ScoreDef("news2", "NEWS2 — Early warning", "Higher score = more unwell")
)

/** Renders the interactive criteria for [key] and reports the finished result. */
@Composable
fun ScoreRunner(key: String, onResult: (ScoreResult) -> Unit) {
    when (key) {
        "alvarado" -> AlvaradoCard(onResult)
        "ranson" -> RansonCard(onResult)
        "centor" -> CentorCard(onResult)
        "curb65" -> Curb65Card(onResult)
        "wells" -> WellsDvtCard(onResult)
        "gcs" -> GcsCard(onResult)
        "news2" -> News2Card(onResult)
    }
}

@Composable
private fun ScoreSummary(result: ScoreResult) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(result.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text("${result.score} / ${result.max}", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(4.dp))
            Text(result.interpretation, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ScoreSubmit(onClick: () -> Unit) {
    Spacer(Modifier.height(12.dp))
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) {
        Text("Save this score")
    }
}

@Composable
private fun ScoreRow(label: String, points: Int, checked: Boolean, onChange: (Boolean) -> Unit, hint: String = "") {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Column(Modifier.weight(1f).padding(top = 10.dp)) {
            Text(label, fontSize = 14.sp)
            if (hint.isNotBlank()) Text(hint, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            (if (points >= 0) "+" else "") + "$points",
            modifier = Modifier.padding(top = 12.dp, start = 8.dp),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun AlvaradoCard(onResult: (ScoreResult) -> Unit) {
    var m by remember { mutableStateOf(false) }
    var a by remember { mutableStateOf(false) }
    var n by remember { mutableStateOf(false) }
    var tPain by remember { mutableStateOf(false) }
    var r by remember { mutableStateOf(false) }
    var e by remember { mutableStateOf(false) }
    var l by remember { mutableStateOf(false) }
    var s by remember { mutableStateOf(false) }
    val score = (if (m) 1 else 0) + (if (a) 1 else 0) + (if (n) 1 else 0) + (if (tPain) 2 else 0) + (if (r) 1 else 0) + (if (e) 1 else 0) + (if (l) 2 else 0) + (if (s) 1 else 0)
    val interp = when {
        score <= 4 -> "Low risk (0-4): appendicitis less likely; observe / further workup as clinically indicated."
        score <= 6 -> "Compatible (5-6): possible appendicitis; observe, image or review surgically."
        score <= 8 -> "Probable (7-8): high suspicion; surgical consult / imaging per protocol."
        else -> "Very probable (9-10): strongly suggestive; urgent surgical assessment."
    }
    val sign = if (score >= 7) "+ve" else "-ve"
    val detail = buildString {
        append("Alvarado (MANTRELS) = $sign ($score/10). Interpretation: $interp")
        append("\nMigratory pain to right iliac fossa = ${if (m) "+ve" else "-ve"}")
        append("\nAnorexia / acetone in urine = ${if (a) "+ve" else "-ve"}")
        append("\nNausea / vomiting = ${if (n) "+ve" else "-ve"}")
        append("\nTenderness in right iliac fossa = ${if (tPain) "+ve" else "-ve"}")
        append("\nRebound tenderness = ${if (r) "+ve" else "-ve"}")
        append("\nFever (>= 37.3 C) = ${if (e) "+ve" else "-ve"}")
        append("\nLeukocytosis (> 10,000/mm3) = ${if (l) "+ve" else "-ve"}")
        append("\nNeutrophilia (shift to left) = ${if (s) "+ve" else "-ve"}")
    }
    val result = ScoreResult("Alvarado (MANTRELS)", score, 10, interp, detail)
    Column {
        ScoreSummary(result)
        Spacer(Modifier.height(10.dp))
        Text("Tick the criteria present; the score updates live.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        ScoreRow("M — Migration of pain to right iliac fossa", 1, m, { m = it })
        ScoreRow("A — Anorexia / acetone in urine", 1, a, { a = it })
        ScoreRow("N — Nausea / vomiting", 1, n, { n = it })
        ScoreRow("T — Tenderness in right iliac fossa", 2, tPain, { tPain = it })
        ScoreRow("R — Rebound tenderness", 1, r, { r = it })
        ScoreRow("E — Elevated temperature (>= 37.3 C)", 1, e, { e = it })
        ScoreRow("L — Leukocytosis (> 10,000/mm3)", 2, l, { l = it })
        ScoreRow("S — Shift to left / neutrophilia", 1, s, { s = it })
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun RansonCard(onResult: (ScoreResult) -> Unit) {
    var age by remember { mutableStateOf(false) }
    var wbc by remember { mutableStateOf(false) }
    var glucose by remember { mutableStateOf(false) }
    var ast by remember { mutableStateOf(false) }
    var ldh by remember { mutableStateOf(false) }
    var hct by remember { mutableStateOf(false) }
    var bun by remember { mutableStateOf(false) }
    var ca by remember { mutableStateOf(false) }
    var pao2 by remember { mutableStateOf(false) }
    var baseDef by remember { mutableStateOf(false) }
    var sequestration by remember { mutableStateOf(false) }
    val score = listOf(age, wbc, glucose, ast, ldh, hct, bun, ca, pao2, baseDef, sequestration).count { it }
    val interp = when {
        score <= 2 -> "Mild (0-2): low predicted mortality."
        score <= 4 -> "Moderate (3-4): increased severity; monitor closely, consider HDU."
        score <= 6 -> "Severe (5-6): high mortality risk; ICU / HDU care."
        else -> "Very severe (7-11): very high mortality risk; urgent intensive care."
    }
    val sign = if (score >= 3) "+ve" else "-ve"
    val detail = buildString {
        append("Ranson criteria = $sign ($score/11). Interpretation: $interp")
        append("\nAge > 55 years = ${if (age) "+ve" else "-ve"}")
        append("\nWBC > 16,000/mm3 = ${if (wbc) "+ve" else "-ve"}")
        append("\nGlucose > 200 mg/dL = ${if (glucose) "+ve" else "-ve"}")
        append("\nAST > 250 IU/L = ${if (ast) "+ve" else "-ve"}")
        append("\nLDH > 350 IU/L = ${if (ldh) "+ve" else "-ve"}")
        append("\nHematocrit fall > 10% = ${if (hct) "+ve" else "-ve"}")
        append("\nBUN rise > 5 mg/dL = ${if (bun) "+ve" else "-ve"}")
        append("\nCalcium < 8 mg/dL = ${if (ca) "+ve" else "-ve"}")
        append("\nPaO2 < 60 mmHg = ${if (pao2) "+ve" else "-ve"}")
        append("\nBase deficit > 4 mEq/L = ${if (baseDef) "+ve" else "-ve"}")
        append("\nFluid sequestration > 6 L = ${if (sequestration) "+ve" else "-ve"}")
    }
    val result = ScoreResult("Ranson Criteria", score, 11, interp, detail)
    Column {
        ScoreSummary(result)
        Spacer(Modifier.height(10.dp))
        Text("Tick the criteria present; the score updates live.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Text("At admission", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        ScoreRow("Age > 55 years", 1, age, { age = it })
        ScoreRow("WBC > 16,000/mm3", 1, wbc, { wbc = it })
        ScoreRow("Glucose > 200 mg/dL", 1, glucose, { glucose = it })
        ScoreRow("AST > 250 IU/L", 1, ast, { ast = it })
        ScoreRow("LDH > 350 IU/L", 1, ldh, { ldh = it })
        Spacer(Modifier.height(4.dp))
        Text("Within 48 hours", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        ScoreRow("Hematocrit fall > 10%", 1, hct, { hct = it })
        ScoreRow("BUN rise > 5 mg/dL", 1, bun, { bun = it })
        ScoreRow("Calcium < 8 mg/dL", 1, ca, { ca = it })
        ScoreRow("PaO2 < 60 mmHg", 1, pao2, { pao2 = it })
        ScoreRow("Base deficit > 4 mEq/L", 1, baseDef, { baseDef = it })
        ScoreRow("Fluid sequestration > 6 L", 1, sequestration, { sequestration = it })
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun CentorCard(onResult: (ScoreResult) -> Unit) {
    var fever by remember { mutableStateOf(false) }
    var exudate by remember { mutableStateOf(false) }
    var nodes by remember { mutableStateOf(false) }
    var noCough by remember { mutableStateOf(false) }
    var ageGroup by remember { mutableStateOf(1) } // 0=<15, 1=15-44, 2=>=45
    val centor = listOf(fever, exudate, nodes, noCough).count { it }
    val mcIsaac = centor + when (ageGroup) { 0 -> 1; 2 -> -1; else -> 0 }
    val interp = when {
        mcIsaac <= 0 -> "Low (<=0): strep unlikely; no routine testing or antibiotics."
        mcIsaac == 1 -> "Low (1): low risk; usually no testing or antibiotics."
        mcIsaac <= 3 -> "Intermediate (2-3): consider rapid strep test / culture."
        else -> "High (>=4): consider testing or empiric treatment per local guidance."
    }
    val sign = if (mcIsaac >= 2) "+ve" else "-ve"
    val detail = buildString {
        append("Centor / McIsaac = $sign ($mcIsaac/5). Interpretation: $interp")
        append("\nFever or history of fever (> 38 C) = ${if (fever) "+ve" else "-ve"}")
        append("\nTonsillar exudates or swelling = ${if (exudate) "+ve" else "-ve"}")
        append("\nTender anterior cervical nodes = ${if (nodes) "+ve" else "-ve"}")
        append("\nAbsence of cough = ${if (noCough) "+ve" else "-ve"}")
        append("\nAge modifier = ${when (ageGroup) { 0 -> "+1 (3-14)"; 2 -> "-1 (>=45)"; else -> "0 (15-44)" }}")
    }
    val result = ScoreResult("Centor / McIsaac", mcIsaac, 5, interp, detail)
    Column {
        ScoreSummary(result)
        Spacer(Modifier.height(10.dp))
        Text("Tick the criteria present; the score updates live.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        ScoreRow("Fever or history of fever (> 38 C)", 1, fever, { fever = it })
        ScoreRow("Tonsillar exudates or swelling", 1, exudate, { exudate = it })
        ScoreRow("Tender anterior cervical glands", 1, nodes, { nodes = it })
        ScoreRow("No cough", 1, noCough, { noCough = it })
        Spacer(Modifier.height(6.dp))
        Text("Age (adjustment)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = ageGroup == 0, onClick = { ageGroup = 0 }, label = { Text("3-14 (+1)") })
            FilterChip(selected = ageGroup == 1, onClick = { ageGroup = 1 }, label = { Text("15-44 (0)") })
            FilterChip(selected = ageGroup == 2, onClick = { ageGroup = 2 }, label = { Text(">=45 (-1)") })
        }
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun Curb65Card(onResult: (ScoreResult) -> Unit) {
    var confusion by remember { mutableStateOf(false) }
    var urea by remember { mutableStateOf(false) }
    var rr by remember { mutableStateOf(false) }
    var bp by remember { mutableStateOf(false) }
    var age by remember { mutableStateOf(false) }
    val score = listOf(confusion, urea, rr, bp, age).count { it }
    val interp = when {
        score <= 1 -> "Low risk (0-1): consider outpatient treatment."
        score == 2 -> "Moderate (2): consider short admission or close outpatient review."
        else -> "Severe (3-5): hospital admission; consider ICU if 4-5."
    }
    val sign = if (score >= 2) "+ve" else "-ve"
    val detail = buildString {
        append("CURB-65 = $sign ($score/5). Interpretation: $interp")
        append("\nNew confusion = ${if (confusion) "+ve" else "-ve"}")
        append("\nUrea > 7 mmol/L (BUN > 19 mg/dL) = ${if (urea) "+ve" else "-ve"}")
        append("\nRespiratory rate >= 30/min = ${if (rr) "+ve" else "-ve"}")
        append("\nLow BP (SBP < 90 or DBP <= 60 mmHg) = ${if (bp) "+ve" else "-ve"}")
        append("\nAge >= 65 years = ${if (age) "+ve" else "-ve"}")
    }
    val result = ScoreResult("CURB-65", score, 5, interp, detail)
    Column {
        ScoreSummary(result)
        Spacer(Modifier.height(10.dp))
        Text("Tick the criteria present; the score updates live.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        ScoreRow("Confusion (new onset)", 1, confusion, { confusion = it })
        ScoreRow("Urea > 7 mmol/L (BUN > 19 mg/dL)", 1, urea, { urea = it })
        ScoreRow("Breathing rate >= 30/min", 1, rr, { rr = it })
        ScoreRow("Low BP (SBP < 90 or DBP <= 60 mmHg)", 1, bp, { bp = it })
        ScoreRow("Age >= 65 years", 1, age, { age = it })
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun WellsDvtCard(onResult: (ScoreResult) -> Unit) {
    var cancer by remember { mutableStateOf(false) }
    var paralysis by remember { mutableStateOf(false) }
    var bedridden by remember { mutableStateOf(false) }
    var tenderness by remember { mutableStateOf(false) }
    var swelling by remember { mutableStateOf(false) }
    var calf by remember { mutableStateOf(false) }
    var pitting by remember { mutableStateOf(false) }
    var veins by remember { mutableStateOf(false) }
    var prev by remember { mutableStateOf(false) }
    var alt by remember { mutableStateOf(false) }
    val score = listOf(cancer, paralysis, bedridden, tenderness, swelling, calf, pitting, veins, prev).count { it } + (if (alt) -2 else 0)
    val interp = when {
        score <= 0 -> "DVT unlikely (<=0): consider D-dimer testing."
        score <= 2 -> "Moderate probability (1-2): high-sensitivity D-dimer, then ultrasound if positive."
        else -> "DVT likely (>=3): proceed to ultrasound; consider anticoagulation per protocol."
    }
    val sign = if (score >= 3) "+ve" else "-ve"
    val detail = buildString {
        append("Wells DVT = $sign ($score). Interpretation: $interp")
        append("\nActive cancer (treatment/palliation within 6 months) = ${if (cancer) "+ve" else "-ve"}")
        append("\nLeg paralysis / paresis / recent plaster = ${if (paralysis) "+ve" else "-ve"}")
        append("\nBedridden > 3 days or major surgery within 12 weeks = ${if (bedridden) "+ve" else "-ve"}")
        append("\nTenderness along deep veins = ${if (tenderness) "+ve" else "-ve"}")
        append("\nEntire leg swollen = ${if (swelling) "+ve" else "-ve"}")
        append("\nCalf swelling > 3 cm (10 cm below tibial tuberosity) = ${if (calf) "+ve" else "-ve"}")
        append("\nPitting edema confined to symptomatic leg = ${if (pitting) "+ve" else "-ve"}")
        append("\nCollateral superficial veins (non-varicose) = ${if (veins) "+ve" else "-ve"}")
        append("\nPreviously documented DVT = ${if (prev) "+ve" else "-ve"}")
        append("\nAlternative diagnosis as likely or more likely (-2) = ${if (alt) "+ve" else "-ve"}")
    }
    val result = ScoreResult("Wells DVT", score, 9, interp, detail)
    Column {
        ScoreSummary(result)
        Spacer(Modifier.height(10.dp))
        Text("Tick the criteria present; the score updates live.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        ScoreRow("Active cancer", 1, cancer, { cancer = it })
        ScoreRow("Leg paralysis / paresis / recent plaster", 1, paralysis, { paralysis = it })
        ScoreRow("Bedridden > 3 days or major surgery recently", 1, bedridden, { bedridden = it })
        ScoreRow("Tenderness along deep veins", 1, tenderness, { tenderness = it })
        ScoreRow("Entire leg swollen", 1, swelling, { swelling = it })
        ScoreRow("Calf swelling > 3 cm vs other leg", 1, calf, { calf = it })
        ScoreRow("Pitting edema (symptomatic leg)", 1, pitting, { pitting = it })
        ScoreRow("Collateral superficial veins", 1, veins, { veins = it })
        ScoreRow("Previously documented DVT", 1, prev, { prev = it })
        ScoreRow("Alternative diagnosis as likely or more likely", -2, alt, { alt = it })
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun GcsCard(onResult: (ScoreResult) -> Unit) {
    var e by remember { mutableStateOf(4f) }
    var v by remember { mutableStateOf(5f) }
    var m by remember { mutableStateOf(6f) }
    val eye = e.toInt()
    val verbal = v.toInt()
    val motor = m.toInt()
    val total = eye + verbal + motor
    val interp = when { total >= 13 -> "Mild (13-15)"; total >= 9 -> "Moderate (9-12)"; else -> "Severe (3-8)" }
    val sign = if (total <= 12) "+ve" else "-ve"
    val eyeText = when (eye) { 4 -> "spontaneous"; 3 -> "to speech"; 2 -> "to pain"; else -> "none" }
    val verbalText = when (verbal) { 5 -> "oriented"; 4 -> "confused"; 3 -> "inappropriate words"; 2 -> "incomprehensible sounds"; else -> "none" }
    val motorText = when (motor) { 6 -> "obeys commands"; 5 -> "localizes pain"; 4 -> "withdraws"; 3 -> "flexion"; 2 -> "extension"; else -> "none" }
    val detail = ("GCS = $sign ($total/15). Interpretation: $interp\n" +
        "Eye (E$eye) = ${if (eye < 4) "+ve" else "-ve"}: $eyeText\n" +
        "Verbal (V$verbal) = ${if (verbal < 5) "+ve" else "-ve"}: $verbalText\n" +
        "Motor (M$motor) = ${if (motor < 6) "+ve" else "-ve"}: $motorText")
    val result = ScoreResult("GCS", total, 15, interp, detail)
    Column {
        ScoreSummary(result)
        Spacer(Modifier.height(10.dp))
        Text("Set eye, verbal, and motor response.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text("Eye: $eye ($eyeText)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Slider(value = e, onValueChange = { e = it }, valueRange = 1f..4f, steps = 2)
        Text("Verbal: $verbal ($verbalText)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Slider(value = v, onValueChange = { v = it }, valueRange = 1f..5f, steps = 3)
        Text("Motor: $motor ($motorText)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Slider(value = m, onValueChange = { m = it }, valueRange = 1f..6f, steps = 4)
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun News2Card(onResult: (ScoreResult) -> Unit) {
    var rr by remember { mutableStateOf("") }
    var spo2 by remember { mutableStateOf("") }
    var temp by remember { mutableStateOf("") }
    var sbp by remember { mutableStateOf("") }
    var pulse by remember { mutableStateOf("") }
    var conscious by remember { mutableStateOf(true) }
    var oxygen by remember { mutableStateOf(false) }
    fun s(v: String) = v.trim().toDoubleOrNull()
    val parts = listOfNotNull(
        s(rr)?.let { when { it <= 8 -> 3; it <= 11 -> 1; it <= 20 -> 0; it <= 24 -> 2; else -> 3 } },
        s(spo2)?.let { when { it <= 91 -> 3; it <= 93 -> 2; it <= 95 -> 1; else -> 0 } },
        s(temp)?.let { when { it <= 35.0 -> 3; it <= 36.0 -> 1; it <= 38.0 -> 0; it <= 39.0 -> 1; else -> 2 } },
        s(sbp)?.let { when { it <= 90 -> 3; it <= 100 -> 2; it <= 110 -> 1; it <= 219 -> 0; else -> 3 } },
        s(pulse)?.let { when { it <= 40 -> 3; it <= 50 -> 1; it <= 90 -> 0; it <= 110 -> 1; it <= 130 -> 2; else -> 3 } },
        if (!conscious) 3 else 0,
        if (oxygen) 2 else 0
    )
    val score = parts.sum()
    val anyThree = parts.any { it == 3 }
    val interp = when {
        score >= 7 -> "High (>=7): emergency response."
        score >= 5 || anyThree -> "Medium (5-6 or any parameter scoring 3): urgent review."
        score >= 1 -> "Low (1-4): routine monitoring."
        else -> "0: routine monitoring."
    }
    val sign = if (score >= 5 || anyThree) "+ve" else "-ve"
    val detail = ("NEWS2 = $sign ($score/20). Interpretation: $interp\n" +
        "Resp rate = ${rr.ifBlank { "-" }}\n" +
        "SpO2 = ${spo2.ifBlank { "-" }}\n" +
        "Temp = ${temp.ifBlank { "-" }}\n" +
        "SBP = ${sbp.ifBlank { "-" }}\n" +
        "Pulse = ${pulse.ifBlank { "-" }}\n" +
        "New confusion = ${if (!conscious) "+ve" else "-ve"}\n" +
        "Supplemental oxygen = ${if (oxygen) "+ve" else "-ve"}")
    val result = ScoreResult("NEWS2", score, 20, interp, detail)
    Column {
        ScoreSummary(result)
        Spacer(Modifier.height(10.dp))
        Text("Enter vitals. Higher score means more concern.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallField("RR", rr, { rr = it }, Modifier.weight(1f))
            SmallField("SpO2 %", spo2, { spo2 = it }, Modifier.weight(1f))
            SmallField("Temp C", temp, { temp = it }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallField("SBP", sbp, { sbp = it }, Modifier.weight(1f))
            SmallField("Pulse", pulse, { pulse = it }, Modifier.weight(1f))
            Spacer(Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = !conscious, onCheckedChange = { conscious = !it })
            Text("New confusion / reduced consciousness (+3)", fontSize = 14.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = oxygen, onCheckedChange = { oxygen = it })
            Text("On supplemental oxygen (+2)", fontSize = 14.sp)
        }
        ScoreSubmit { onResult(result) }
    }
}
