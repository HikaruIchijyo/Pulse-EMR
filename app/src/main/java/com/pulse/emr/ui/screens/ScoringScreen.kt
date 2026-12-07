package com.pulse.emr.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.ui.components.*

data class ScoreCriterion(val label: String, val points: Int, val hint: String = "")
data class ScoreResult(val name: String, val score: Int, val max: Int, val interpretation: String, val detail: String)

/** One selectable clinical score, used by both the calculator screen and the visit sheet. */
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
fun ScoringScreen(onBack: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var lastResult by remember { mutableStateOf<ScoreResult?>(null) }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Extra / Scoring", "Clinical calculators", onBack = onBack) }
        item {
            PulseCard {
                Text("How to use", fontWeight = FontWeight.SemiBold)
                Text("Open a score, set each criterion to Yes or No, then copy the result. Format includes +ve/-ve and simple meaning.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                lastResult?.let { r ->
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    Text("Last result:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(r.detail.lines().firstOrNull() ?: "", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = { clipboard.setText(AnnotatedString(r.detail)) }) { Icon(Icons.Rounded.ContentCopy, null); Spacer(Modifier.width(6.dp)); Text("Copy result") }
                }
            }
        }

        items(ScoreDefs, key = { it.key }) { def ->
            ExpandableScoreCard(def.title, def.subtitle) { ScoreRunner(def.key) { lastResult = it } }
        }
        item { ExpandableScoreCard("BMI calculator", "Weight and height based") { BmiCard() } }
    }
}

@Composable
private fun ExpandableScoreCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    PulseCard {
        Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun ScoreRow(label: String, points: Int, checked: Boolean, onChange: (Boolean) -> Unit, hint: String = "") {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp)
            if (hint.isNotBlank()) Text(hint, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            (if (points >= 0) "+" else "") + "$points",
            modifier = Modifier.padding(start = 8.dp),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )
        Box(Modifier.padding(start = 8.dp)) {
            OutlinedButton(
                onClick = { menu = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp)
            ) { Text(if (checked) "Yes" else "No", fontSize = 12.sp) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("No") }, onClick = { onChange(false); menu = false })
                DropdownMenuItem(text = { Text("Yes") }, onClick = { onChange(true); menu = false })
            }
        }
    }
}

@Composable
private fun ResultBlock(result: ScoreResult, onCopy: () -> Unit) {
    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
    Text("Score: ${result.score} / ${result.max}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    Text(result.interpretation, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    Text(result.detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 17.sp)
    TextButton(onClick = onCopy, contentPadding = PaddingValues(0.dp)) { Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Copy for prescription") }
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
        score <= 4 -> "Low risk (1-4): appendicitis less likely; observe / further workup as clinically indicated."
        score <= 6 -> "Equivocal / possible (5-6): compatible with appendicitis; observe, imaging or surgical review."
        score <= 8 -> "Probable appendicitis (7-8): high suspicion; surgical consult/imaging as per local protocol."
        else -> "Very probable appendicitis (9-10): strongly suggestive; urgent surgical assessment."
    }
    val sign = if (score >= 7) "+ve" else "-ve"
    val meaning = "Positive means: high chance of appendicitis. Negative means: appendicitis less likely."
    val detail = buildString {
        append("Alvarado score = $sign ($score/10). ")
        append(if (score >= 7) "Positive means: high chance of appendicitis. " else "Negative means: appendicitis less likely. ")
        append("Interpretation: $interp")
        append("\nMigratory pain = ${if (m) "+ve" else "-ve"}")
        append("\nAnorexia = ${if (a) "+ve" else "-ve"}")
        append("\nNausea/vomiting = ${if (n) "+ve" else "-ve"}")
        append("\nTenderness RLQ = ${if (tPain) "+ve" else "-ve"}")
        append("\nRebound tenderness = ${if (r) "+ve" else "-ve"}")
        append("\nFever = ${if (e) "+ve" else "-ve"}")
        append("\nLeukocytosis = ${if (l) "+ve" else "-ve"}")
        append("\nShift to left = ${if (s) "+ve" else "-ve"}")
    }
    val result = ScoreResult("Alvarado (MANTRELS)", score, 10, interp, detail)
    val clipboard = LocalClipboardManager.current
    Column {
        Text("Set each criterion to Yes or No.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        ScoreRow("M — Migration of pain to right iliac fossa", 1, m, { m = it })
        ScoreRow("A — Anorexia / acetone in urine", 1, a, { a = it })
        ScoreRow("N — Nausea / vomiting", 1, n, { n = it })
        ScoreRow("T — Tenderness in right iliac fossa", 2, tPain, { tPain = it })
        ScoreRow("R — Rebound tenderness", 1, r, { r = it })
        ScoreRow("E — Elevated temperature (>37.3°C / 99.1°F)", 1, e, { e = it })
        ScoreRow("L — Leukocytosis (>10,000/mm³)", 2, l, { l = it })
        ScoreRow("S — Shift to left (neutrophilia)", 1, s, { s = it })
        ResultBlock(result) { clipboard.setText(AnnotatedString(detail)); onResult(result) }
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
    val score = listOf(age,wbc,glucose,ast,ldh,hct,bun,ca,pao2,baseDef,sequestration).count { it }
    val interp = when {
        score <= 2 -> "Mild (0-2): low predicted mortality."
        score <= 4 -> "Moderate (3-4): increased severity; monitor closely."
        score <= 6 -> "Severe (5-6): significant mortality risk; ICU/HDU consideration."
        else -> "Very severe (7-11): high mortality risk; urgent intensive care."
    }
    val positives = listOfNotNull(
        "Age >55".takeIf { age }, "WBC >16,000".takeIf { wbc }, "Glucose >200 mg/dL".takeIf { glucose },
        "AST >250 IU/L".takeIf { ast }, "LDH >350 IU/L".takeIf { ldh }, "Hct fall >10%".takeIf { hct },
        "BUN rise >5 mg/dL".takeIf { bun }, "Calcium <8 mg/dL".takeIf { ca }, "PaO2 <60 mmHg".takeIf { pao2 },
        "Base deficit >4 mEq/L".takeIf { baseDef }, "Fluid sequestration >6 L".takeIf { sequestration }
    )
    val sign = if (score >= 3) "+ve" else "-ve"
    val detail = buildString {
        append("Ranson criteria = $sign ($score/11). ")
        append(if (score >= 3) "Positive means: higher risk of severe pancreatitis. " else "Negative means: lower risk right now. ")
        append("Interpretation: $interp")
        append("\nAge > 55 = ${if (age) "+ve" else "-ve"}")
        append("\nWBC > 16,000 = ${if (wbc) "+ve" else "-ve"}")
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
    val clipboard = LocalClipboardManager.current
    Column {
        Text("Set each criterion to Yes or No.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Text("At admission", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        ScoreRow("Age > 55 years", 1, age, { age = it })
        ScoreRow("WBC > 16,000/mm³", 1, wbc, { wbc = it })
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
        ResultBlock(result) { clipboard.setText(AnnotatedString(detail)); onResult(result) }
    }
}

@Composable
fun CentorCard(onResult: (ScoreResult) -> Unit) {
    var fever by remember { mutableStateOf(false) }
    var exudate by remember { mutableStateOf(false) }
    var nodes by remember { mutableStateOf(false) }
    var noCough by remember { mutableStateOf(false) }
    var ageGroup by remember { mutableStateOf(1) } // 0=<15, 1=15-44, 2>=45
    val centor = listOf(fever, exudate, nodes, noCough).count { it }
    val mcIsaac = centor + when (ageGroup) { 0 -> 1; 2 -> -1; else -> 0 }
    val interp = when {
        mcIsaac <= 0 -> "Low (≤0): strep unlikely; no routine testing/antibiotics."
        mcIsaac <= 1 -> "Low (1): low risk; usually no testing/antibiotics."
        mcIsaac <= 3 -> "Intermediate (2-3): consider rapid strep test/culture."
        else -> "High (≥4): high risk; consider empiric treatment per local guidance/testing."
    }
    val sign = if (mcIsaac >= 2) "+ve" else "-ve"
    val detail = buildString {
        append("Centor/McIsaac = $sign ($mcIsaac). ")
        append(if (mcIsaac >= 2) "Positive means: strep throat is more likely. " else "Negative means: strep throat is less likely. ")
        append("Interpretation: $interp")
        append("\nFever/history of fever = ${if (fever) "+ve" else "-ve"}")
        append("\nTonsillar exudates/swelling = ${if (exudate) "+ve" else "-ve"}")
        append("\nTender anterior cervical nodes = ${if (nodes) "+ve" else "-ve"}")
        append("\nAbsence of cough = ${if (noCough) "+ve" else "-ve"}")
        append("\nAge modifier = ${when(ageGroup){0->"+1 (3-14)";2->"-1 (>=45)";else->"0 (15-44)"}}")
    }
    val result = ScoreResult("Centor/McIsaac", mcIsaac, 5, interp, detail)
    val clipboard = LocalClipboardManager.current
    Column {
        Text("Set each criterion to Yes or No.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        ScoreRow("Fever or history of fever (>38°C)", 1, fever, { fever = it })
        ScoreRow("Tonsillar exudates or swelling", 1, exudate, { exudate = it })
        ScoreRow("Tender front neck glands", 1, nodes, { nodes = it })
        ScoreRow("No cough", 1, noCough, { noCough = it })
        Spacer(Modifier.height(6.dp))
        Text("Age (adjustment)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = ageGroup==0, onClick = { ageGroup=0 }, label = { Text("3-14 (+1)") })
            FilterChip(selected = ageGroup==1, onClick = { ageGroup=1 }, label = { Text("15-44 (0)") })
            FilterChip(selected = ageGroup==2, onClick = { ageGroup=2 }, label = { Text("≥45 (-1)") })
        }
        ResultBlock(result) { clipboard.setText(AnnotatedString(detail)); onResult(result) }
    }
}

@Composable
fun Curb65Card(onResult: (ScoreResult) -> Unit) {
    var confusion by remember { mutableStateOf(false) }
    var urea by remember { mutableStateOf(false) }
    var rr by remember { mutableStateOf(false) }
    var bp by remember { mutableStateOf(false) }
    var age by remember { mutableStateOf(false) }
    val score = listOf(confusion,urea,rr,bp,age).count { it }
    val interp = when {
        score <= 1 -> "Low risk (0-1): consider outpatient treatment."
        score == 2 -> "Moderate (2): consider short admission or close outpatient management."
        else -> "Severe (3-5): hospital admission; consider ICU if 4-5."
    }
    val sign = if (score >= 2) "+ve" else "-ve"
    val detail = buildString {
        append("CURB-65 = $sign ($score/5). ")
        append(if (score >= 2) "Positive means: pneumonia may be more severe. " else "Negative means: lower severity risk. ")
        append("Interpretation: $interp")
        append("\nConfusion = ${if (confusion) "+ve" else "-ve"}")
        append("\nUrea/BUN high = ${if (urea) "+ve" else "-ve"}")
        append("\nRespiratory rate >= 30 = ${if (rr) "+ve" else "-ve"}")
        append("\nLow BP = ${if (bp) "+ve" else "-ve"}")
        append("\nAge >= 65 = ${if (age) "+ve" else "-ve"}")
    }
    val result = ScoreResult("CURB-65", score, 5, interp, detail)
    val clipboard = LocalClipboardManager.current
    Column {
        Text("Set each criterion to Yes or No.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        ScoreRow("Confusion (new)", 1, confusion, { confusion = it })
        ScoreRow("Urea > 19 mg/dL (BUN > 7 mmol/L)", 1, urea, { urea = it })
        ScoreRow("Breathing rate ≥ 30/min", 1, rr, { rr = it })
        ScoreRow("Low BP (SBP < 90 or DBP ≤ 60 mmHg)", 1, bp, { bp = it })
        ScoreRow("Age ≥ 65 years", 1, age, { age = it })
        ResultBlock(result) { clipboard.setText(AnnotatedString(detail)); onResult(result) }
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
    val score = listOf(cancer,paralysis,bedridden,tenderness,swelling,calf,pitting,veins,prev).count{it} + (if (alt) -2 else 0)
    val interp = when {
        score <= 0 -> "Low probability (≤0)."
        score <= 2 -> "Moderate probability (1-2)."
        else -> "High probability (≥3): DVT likely; consider D-dimer/imaging per protocol."
    }
    val sign = if (score >= 2) "+ve" else "-ve"
    val detail = buildString {
        append("Wells DVT = $sign ($score). ")
        append(if (score >= 2) "Positive means: DVT is more likely. " else "Negative means: DVT is less likely. ")
        append("Interpretation: $interp")
        append("\nActive cancer = ${if (cancer) "+ve" else "-ve"}")
        append("\nLeg paralysis/immobilization = ${if (paralysis) "+ve" else "-ve"}")
        append("\nBedridden/surgery recently = ${if (bedridden) "+ve" else "-ve"}")
        append("\nTender deep veins = ${if (tenderness) "+ve" else "-ve"}")
        append("\nWhole leg swollen = ${if (swelling) "+ve" else "-ve"}")
        append("\nCalf swelling > 3 cm = ${if (calf) "+ve" else "-ve"}")
        append("\nPitting swelling (same leg) = ${if (pitting) "+ve" else "-ve"}")
        append("\nCollateral veins = ${if (veins) "+ve" else "-ve"}")
        append("\nPrevious DVT = ${if (prev) "+ve" else "-ve"}")
        append("\nOther diagnosis more likely = ${if (alt) "+ve" else "-ve"}")
    }
    val result = ScoreResult("Wells DVT", score, 8, interp, detail)
    val clipboard = LocalClipboardManager.current
    Column {
        Text("Set each criterion to Yes or No.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        ScoreRow("Active cancer", 1, cancer, { cancer = it })
        ScoreRow("Leg paralysis / recent plaster", 1, paralysis, { paralysis = it })
        ScoreRow("Bedridden >3 days or major surgery recently", 1, bedridden, { bedridden = it })
        ScoreRow("Tenderness along deep veins", 1, tenderness, { tenderness = it })
        ScoreRow("Whole leg swollen", 1, swelling, { swelling = it })
        ScoreRow("Calf swelling >3 cm compared to other leg", 1, calf, { calf = it })
        ScoreRow("Pitting swelling (same leg)", 1, pitting, { pitting = it })
        ScoreRow("Visible collateral veins (non-varicose)", 1, veins, { veins = it })
        ScoreRow("Previous DVT", 1, prev, { prev = it })
        ScoreRow("Another diagnosis is more likely", -2, alt, { alt = it })
        ResultBlock(result) { clipboard.setText(AnnotatedString(detail)); onResult(result) }
    }
}

@Composable
fun GcsCard(onResult: (ScoreResult) -> Unit) {
    var e by remember { mutableStateOf(4f) }
    var v by remember { mutableStateOf(5f) }
    var m by remember { mutableStateOf(6f) }
    val total = e.toInt() + v.toInt() + m.toInt()
    val interp = when { total >= 13 -> "Mild (13-15)"; total >= 9 -> "Moderate (9-12)"; else -> "Severe (3-8)" }
    val sign = if (total <= 12) "+ve" else "-ve"
    val detail = "GCS = $sign ($total/15). ${if (total <= 12) "Positive means: reduced consciousness. " else "Negative means: normal/full score. "}Interpretation: $interp\nEye = ${e.toInt()}/4\nVerbal = ${v.toInt()}/5\nMotor = ${m.toInt()}/6"
    val result = ScoreResult("GCS", total, 15, interp, detail)
    val clipboard = LocalClipboardManager.current
    Column {
        Text("Set eye, verbal, and motor response.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text("Eye: ${e.toInt()}  Verbal: ${v.toInt()}  Motor: ${m.toInt()}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(value = e, onValueChange = { e = it }, valueRange = 1f..4f, steps = 2); Text("Eye response (1-4)", fontSize = 12.sp)
        Slider(value = v, onValueChange = { v = it }, valueRange = 1f..5f, steps = 3); Text("Verbal response (1-5)", fontSize = 12.sp)
        Slider(value = m, onValueChange = { m = it }, valueRange = 1f..6f, steps = 4); Text("Motor response (1-6)", fontSize = 12.sp)
        ResultBlock(result) { clipboard.setText(AnnotatedString(detail)); onResult(result) }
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
    fun s(v: String) = v.trim().toDoubleOrNull()
    val score = listOfNotNull(
        s(rr)?.let { when { it <= 8 -> 3; it <= 11 -> 1; it <= 20 -> 0; it <= 24 -> 2; else -> 3 } },
        s(spo2)?.let { when { it <= 91 -> 3; it <= 93 -> 2; it <= 95 -> 1; else -> 0 } },
        s(temp)?.let { when { it <= 35.0 -> 3; it <= 36.0 -> 1; it <= 38.0 -> 0; it <= 39.0 -> 1; else -> 2 } },
        s(sbp)?.let { when { it <= 90 -> 3; it <= 100 -> 2; it <= 110 -> 1; it <= 219 -> 0; else -> 3 } },
        s(pulse)?.let { when { it <= 40 -> 3; it <= 50 -> 1; it <= 90 -> 0; it <= 110 -> 1; it <= 130 -> 2; else -> 3 } },
        if (!conscious) 3 else 0
    ).sum()
    val interp = when { score >= 7 -> "High (>=7): emergency response."; score >= 5 -> "Medium (5-6): urgent review."; score >= 1 -> "Low (1-4): routine monitoring."; else -> "0: routine monitoring." }
    val sign = if (score >= 5) "+ve" else "-ve"
    val detail = "NEWS2 = $sign ($score). ${if (score >= 5) "Positive means: patient may be unwell and needs urgent review. " else "Negative means: lower early-warning risk. "}Interpretation: $interp\nResp rate = ${rr.ifBlank{"-"} }\nSpO2 = ${spo2.ifBlank{"-"} }\nTemp = ${temp.ifBlank{"-"} }\nSBP = ${sbp.ifBlank{"-"} }\nPulse = ${pulse.ifBlank{"-"} }\nConfusion/reduced consciousness = ${if (!conscious) "+ve" else "-ve"}"
    val result = ScoreResult("NEWS2", score, 20, interp, detail)
    val clipboard = LocalClipboardManager.current
    Column {
        Text("Enter vitals. Higher score means more concern.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { SmallField("RR", rr, { rr = it }, Modifier.weight(1f)); SmallField("SpO2 %", spo2, { spo2 = it }, Modifier.weight(1f)); SmallField("Temp °C", temp, { temp = it }, Modifier.weight(1f)) }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { SmallField("SBP", sbp, { sbp = it }, Modifier.weight(1f)); SmallField("Pulse", pulse, { pulse = it }, Modifier.weight(1f)); Spacer(Modifier.weight(1f)) }
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = !conscious, onCheckedChange = { conscious = !it }); Text("New confusion / reduced consciousness (+3)") }
        ResultBlock(result) { clipboard.setText(AnnotatedString(detail)); onResult(result) }
    }
}

@Composable
private fun BmiCard() {
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    val w = weight.toDoubleOrNull()
    val hCm = height.toDoubleOrNull()
    val bmi = if (w != null && hCm != null && hCm > 0) w / ((hCm / 100.0) * (hCm / 100.0)) else null
    val cat = when {
        bmi == null -> ""
        bmi < 18.5 -> "Underweight"
        bmi < 25.0 -> "Normal"
        bmi < 30.0 -> "Overweight"
        else -> "Obese"
    }
    Column {
        Text("Enter weight and height.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallField("Weight (kg)", weight, { weight = it }, Modifier.weight(1f))
            SmallField("Height (cm)", height, { height = it }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Text(if (bmi != null) "BMI: ${"%.1f".format(bmi)} ($cat)" else "BMI: -", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
    }
}
