package com.pulse.emr.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.emr.data.CustomScore
import com.pulse.emr.ui.components.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class ScoreCriterion(val label: String, val points: Int, val hint: String = "")
data class ScoreResult(val name: String, val score: Double, val max: Double, val interpretation: String, val detail: String)

/** One selectable clinical score, used by the visit "Add score" sheet. */
data class ScoreDef(val key: String, val title: String, val subtitle: String)

val ScoreDefs: List<ScoreDef> = listOf(
    ScoreDef("alvarado", "Alvarado (MANTRELS) — Appendicitis", "Higher score = more likely appendicitis"),
    ScoreDef("ranson", "Ranson criteria — Pancreatitis", "Higher score = higher risk of severe pancreatitis"),
    ScoreDef("centor", "Centor / McIsaac — Sore throat", "Helps decide strep throat likelihood"),
    ScoreDef("curb65", "CURB-65 — Pneumonia severity", "Higher score = more severe pneumonia"),
    ScoreDef("wells", "Wells score — DVT", "Higher score = DVT more likely"),
    ScoreDef("gcs", "GCS — Consciousness", "Eye + Verbal + Motor score"),
    ScoreDef("news2", "NEWS2 — Early warning", "Higher score = more unwell"),
    ScoreDef("wells_pe", "Wells score — Pulmonary embolism", "Higher score = PE more likely"),
    ScoreDef("perc", "PERC — PE rule-out", "All negative = PE ruled out in low-risk patients"),
    ScoreDef("qsofa", "qSOFA — Sepsis screen", "2 or more = high risk"),
    ScoreDef("heart", "HEART — Chest pain", "Higher score = higher cardiac risk"),
    ScoreDef("gbs", "Glasgow-Blatchford — Upper GI bleed", "Higher score = higher risk of intervention"),
    ScoreDef("rockall", "Rockall — Upper GI bleed", "Predicts rebleeding and mortality"),
    ScoreDef("air", "AIR — Appendicitis", "Appendicitis Inflammatory Response score"),
    ScoreDef("chads", "CHA2DS2-VASc — Stroke risk in AF", "Higher score = higher stroke risk"),
    ScoreDef("nihss", "Simplified NIHSS — Stroke severity", "Higher score = more severe stroke")
)

private fun fmt(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

/** A single prescription-friendly criterion line: Label = +ve / -ve. */
private fun crit(label: String, present: Boolean): String = "$label = ${if (present) "+ve" else "-ve"}"

data class ParsedCriterion(val label: String, val points: Int)
data class ParsedBand(val min: Int, val max: Int, val label: String)

fun parseCriteria(json: String): List<ParsedCriterion> = runCatching {
    val arr = JSONArray(json)
    (0 until arr.length()).mapNotNull { i ->
        val o = arr.getJSONObject(i)
        val label = o.optString("label").trim()
        if (label.isBlank()) null else ParsedCriterion(label, o.optInt("points", 0))
    }
}.getOrDefault(emptyList())

fun parseBands(json: String): List<ParsedBand> = runCatching {
    if (json.isBlank()) return emptyList()
    val arr = JSONArray(json)
    (0 until arr.length()).mapNotNull { i ->
        val o = arr.getJSONObject(i)
        val label = o.optString("label").trim()
        if (label.isBlank()) null else ParsedBand(o.optInt("min", 0), o.optInt("max", 0), label)
    }
}.getOrDefault(emptyList())

/** Parses AI-generated custom-score JSON. Returns null when it is not usable. */
fun parseCustomScoreJson(text: String): CustomScore? {
    val o = runCatching { JSONObject(text.trim()) }.getOrNull() ?: return null
    val key = o.optString("key").trim().ifBlank { return null }
    val title = o.optString("title").trim().ifBlank { key }
    val subtitle = o.optString("subtitle").trim()
    val critArr = o.optJSONArray("criteria") ?: return null
    if (parseCriteria(critArr.toString()).isEmpty()) return null
    val bands = o.optJSONArray("bands")?.toString() ?: ""
    return CustomScore(key = key, title = title, subtitle = subtitle, criteriaJson = critArr.toString(), bandsJson = bands)
}

/** Renders the interactive criteria for [key] and reports the finished result. */
@Composable
fun ScoreRunner(key: String, customScores: List<CustomScore>, onResult: (ScoreResult) -> Unit) {
    when (key) {
        "alvarado" -> AlvaradoCard(onResult)
        "ranson" -> RansonCard(onResult)
        "centor" -> CentorCard(onResult)
        "curb65" -> Curb65Card(onResult)
        "wells" -> WellsDvtCard(onResult)
        "gcs" -> GcsCard(onResult)
        "news2" -> News2Card(onResult)
        "wells_pe" -> WellsPeCard(onResult)
        "perc" -> PercCard(onResult)
        "qsofa" -> QsofaCard(onResult)
        "heart" -> HeartCard(onResult)
        "gbs" -> GlasgowBlatchfordCard(onResult)
        "rockall" -> RockallCard(onResult)
        "air" -> AirCard(onResult)
        "chads" -> ChadsVascCard(onResult)
        "nihss" -> NihssCard(onResult)
        else -> {
            if (key.startsWith("custom:")) {
                val k = key.removePrefix("custom:")
                val score = customScores.firstOrNull { it.key == k }
                if (score != null) CustomScoreCard(score, onResult)
                else MissingScore()
            } else MissingScore()
        }
    }
}

@Composable
private fun MissingScore() {
    Text("This score is not available. Re-import it in Settings → Custom scores.", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun ScoreSummary(result: ScoreResult) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(result.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text("${fmt(result.score)} / ${fmt(result.max)}", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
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
private fun ScoreRow(
    label: String,
    points: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    hint: String = "",
    pointsLabel: String? = null
) {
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
            pointsLabel ?: ((if (points >= 0) "+" else "") + "$points"),
            modifier = Modifier.padding(top = 12.dp, start = 8.dp),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun Intro(text: String = "Tick the criteria present; the score updates live.") {
    Spacer(Modifier.height(10.dp))
    Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun ChoiceRow(label: String, options: List<Pair<String, Int>>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEachIndexed { i, (text, pts) ->
                FilterChip(
                    selected = selected == i,
                    onClick = { onSelect(i) },
                    label = { Text(if (pts == 0) text else "$text (${if (pts > 0) "+" else ""}$pts)") }
                )
            }
        }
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
    val detail = listOf(
        crit("Migratory pain to right iliac fossa", m),
        crit("Anorexia / acetone in urine", a),
        crit("Nausea / vomiting", n),
        crit("Tenderness in right iliac fossa", tPain),
        crit("Rebound tenderness", r),
        crit("Fever (>= 37.3 C)", e),
        crit("Leukocytosis (> 10,000/mm3)", l),
        crit("Neutrophilia (shift to left)", s)
    ).joinToString("\n")
    val result = ScoreResult("Alvarado (MANTRELS)", score.toDouble(), 10.0, interp, detail)
    Column {
        ScoreSummary(result)
        Intro()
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
    val detail = listOf(
        crit("Age > 55 years", age),
        crit("WBC > 16,000/mm3", wbc),
        crit("Glucose > 200 mg/dL", glucose),
        crit("AST > 250 IU/L", ast),
        crit("LDH > 350 IU/L", ldh),
        crit("Hematocrit fall > 10%", hct),
        crit("BUN rise > 5 mg/dL", bun),
        crit("Calcium < 8 mg/dL", ca),
        crit("PaO2 < 60 mmHg", pao2),
        crit("Base deficit > 4 mEq/L", baseDef),
        crit("Fluid sequestration > 6 L", sequestration)
    ).joinToString("\n")
    val result = ScoreResult("Ranson Criteria", score.toDouble(), 11.0, interp, detail)
    Column {
        ScoreSummary(result)
        Intro()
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
    val detail = listOf(
        crit("Fever or history of fever (> 38 C)", fever),
        crit("Tonsillar exudates or swelling", exudate),
        crit("Tender anterior cervical nodes", nodes),
        crit("Absence of cough", noCough),
        "Age 15-44 years = ${if (ageGroup == 1) "+ve" else "-ve"}"
    ).joinToString("\n")
    val result = ScoreResult("Centor / McIsaac", mcIsaac.toDouble(), 5.0, interp, detail)
    Column {
        ScoreSummary(result)
        Intro()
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
    val detail = listOf(
        crit("New confusion", confusion),
        crit("Urea > 7 mmol/L (BUN > 19 mg/dL)", urea),
        crit("Respiratory rate >= 30/min", rr),
        crit("Low BP (SBP < 90 or DBP <= 60 mmHg)", bp),
        crit("Age >= 65 years", age)
    ).joinToString("\n")
    val result = ScoreResult("CURB-65", score.toDouble(), 5.0, interp, detail)
    Column {
        ScoreSummary(result)
        Intro()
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
    val detail = listOf(
        crit("Active cancer (treatment/palliation within 6 months)", cancer),
        crit("Leg paralysis / paresis / recent plaster", paralysis),
        crit("Bedridden > 3 days or major surgery within 12 weeks", bedridden),
        crit("Tenderness along deep veins", tenderness),
        crit("Entire leg swollen", swelling),
        crit("Calf swelling > 3 cm (10 cm below tibial tuberosity)", calf),
        crit("Pitting edema confined to symptomatic leg", pitting),
        crit("Collateral superficial veins (non-varicose)", veins),
        crit("Previously documented DVT", prev),
        crit("Alternative diagnosis as likely or more likely (-2)", alt)
    ).joinToString("\n")
    val result = ScoreResult("Wells DVT", score.toDouble(), 9.0, interp, detail)
    Column {
        ScoreSummary(result)
        Intro()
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
    val eyeText = when (eye) { 4 -> "spontaneous"; 3 -> "to speech"; 2 -> "to pain"; else -> "none" }
    val verbalText = when (verbal) { 5 -> "oriented"; 4 -> "confused"; 3 -> "inappropriate words"; 2 -> "incomprehensible sounds"; else -> "none" }
    val motorText = when (motor) { 6 -> "obeys commands"; 5 -> "localizes pain"; 4 -> "withdraws"; 3 -> "flexion"; 2 -> "extension"; else -> "none" }
    val detail = listOf(
        crit("Eye opening (E$eye, $eyeText)", eye < 4),
        crit("Verbal response (V$verbal, $verbalText)", verbal < 5),
        crit("Motor response (M$motor, $motorText)", motor < 6)
    ).joinToString("\n")
    val result = ScoreResult("GCS", total.toDouble(), 15.0, interp, detail)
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
    val rrP = s(rr)?.let { when { it <= 8 -> 3; it <= 11 -> 1; it <= 20 -> 0; it <= 24 -> 2; else -> 3 } }
    val spo2P = s(spo2)?.let { when { it <= 91 -> 3; it <= 93 -> 2; it <= 95 -> 1; else -> 0 } }
    val tempP = s(temp)?.let { when { it <= 35.0 -> 3; it <= 36.0 -> 1; it <= 38.0 -> 0; it <= 39.0 -> 1; else -> 2 } }
    val sbpP = s(sbp)?.let { when { it <= 90 -> 3; it <= 100 -> 2; it <= 110 -> 1; it <= 219 -> 0; else -> 3 } }
    val pulseP = s(pulse)?.let { when { it <= 40 -> 3; it <= 50 -> 1; it <= 90 -> 0; it <= 110 -> 1; it <= 130 -> 2; else -> 3 } }
    val parts = listOfNotNull(rrP, spo2P, tempP, sbpP, pulseP, if (!conscious) 3 else 0, if (oxygen) 2 else 0)
    val score = parts.sum()
    val anyThree = parts.any { it == 3 }
    val interp = when {
        score >= 7 -> "High (>=7): emergency response."
        score >= 5 || anyThree -> "Medium (5-6 or any parameter scoring 3): urgent review."
        score >= 1 -> "Low (1-4): routine monitoring."
        else -> "0: routine monitoring."
    }
    val detail = listOf(
        crit("Resp rate (${rr.ifBlank { "-" }}/min)", (rrP ?: 0) > 0),
        crit("SpO2 (${spo2.ifBlank { "-" }}%)", (spo2P ?: 0) > 0),
        crit("Temperature (${temp.ifBlank { "-" }} C)", (tempP ?: 0) > 0),
        crit("Systolic BP (${sbp.ifBlank { "-" }} mmHg)", (sbpP ?: 0) > 0),
        crit("Pulse (${pulse.ifBlank { "-" }}/min)", (pulseP ?: 0) > 0),
        crit("New confusion", !conscious),
        crit("Supplemental oxygen", oxygen)
    ).joinToString("\n")
    val result = ScoreResult("NEWS2", score.toDouble(), 20.0, interp, detail)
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

@Composable
fun WellsPeCard(onResult: (ScoreResult) -> Unit) {
    var dvt by remember { mutableStateOf(false) }
    var alt by remember { mutableStateOf(false) }
    var hr by remember { mutableStateOf(false) }
    var immobile by remember { mutableStateOf(false) }
    var prev by remember { mutableStateOf(false) }
    var hemoptysis by remember { mutableStateOf(false) }
    var cancer by remember { mutableStateOf(false) }
    val score = (if (dvt) 3.0 else 0.0) + (if (alt) 3.0 else 0.0) + (if (hr) 1.5 else 0.0) +
        (if (immobile) 1.5 else 0.0) + (if (prev) 1.5 else 0.0) + (if (hemoptysis) 1.0 else 0.0) + (if (cancer) 1.0 else 0.0)
    val interp = when {
        score <= 4.0 -> "PE unlikely (<=4): D-dimer testing (age-adjusted) recommended."
        else -> "PE likely (>4): proceed to CT pulmonary angiography / V-Q scan."
    }
    val detail = listOf(
        crit("Clinical signs of DVT (leg swelling / pain)", dvt),
        crit("PE as or more likely than alternative diagnosis", alt),
        crit("Heart rate > 100/min", hr),
        crit("Immobilization >= 3 days or surgery in past 4 weeks", immobile),
        crit("Previous DVT / PE", prev),
        crit("Hemoptysis", hemoptysis),
        crit("Active malignancy", cancer)
    ).joinToString("\n")
    val result = ScoreResult("Wells PE", score, 12.5, interp, detail)
    Column {
        ScoreSummary(result)
        Intro()
        ScoreRow("Clinical signs of DVT (leg swelling / pain)", 3, dvt, { dvt = it })
        ScoreRow("PE as or more likely than alternative diagnosis", 3, alt, { alt = it })
        ScoreRow("Heart rate > 100/min", 2, hr, { hr = it }, pointsLabel = "+1.5")
        ScoreRow("Immobilization >= 3 days or surgery in past 4 weeks", 2, immobile, { immobile = it }, pointsLabel = "+1.5")
        ScoreRow("Previous DVT / PE", 2, prev, { prev = it }, pointsLabel = "+1.5")
        ScoreRow("Hemoptysis", 1, hemoptysis, { hemoptysis = it })
        ScoreRow("Active malignancy", 1, cancer, { cancer = it })
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun PercCard(onResult: (ScoreResult) -> Unit) {
    var young by remember { mutableStateOf(false) }
    var hr by remember { mutableStateOf(false) }
    var spo2 by remember { mutableStateOf(false) }
    var hemoptysis by remember { mutableStateOf(false) }
    var estrogen by remember { mutableStateOf(false) }
    var prev by remember { mutableStateOf(false) }
    var unilateral by remember { mutableStateOf(false) }
    var surgery by remember { mutableStateOf(false) }
    val positives = listOf(young, hr, spo2, hemoptysis, estrogen, prev, unilateral, surgery).count { it }
    val interp = if (positives == 0) "PERC negative: PE ruled out (low pre-test probability)." else "PERC positive: $positives criteria present; cannot rule out PE."
    val detail = listOf(
        crit("Age < 50 years", young),
        crit("Heart rate < 100/min", hr),
        crit("SpO2 >= 95%", spo2),
        crit("No hemoptysis", hemoptysis),
        crit("No estrogen use", estrogen),
        crit("No prior DVT / PE", prev),
        crit("No unilateral leg swelling", unilateral),
        crit("No surgery / trauma in past 4 weeks", surgery)
    ).joinToString("\n")
    val result = ScoreResult("PERC", positives.toDouble(), 8.0, interp, detail)
    Column {
        ScoreSummary(result)
        Text("Tick each criterion that is met. All eight met = PERC negative.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        ScoreRow("Age < 50 years", 1, young, { young = it })
        ScoreRow("Heart rate < 100/min", 1, hr, { hr = it })
        ScoreRow("SpO2 >= 95%", 1, spo2, { spo2 = it })
        ScoreRow("No hemoptysis", 1, hemoptysis, { hemoptysis = it })
        ScoreRow("No estrogen use", 1, estrogen, { estrogen = it })
        ScoreRow("No prior DVT / PE", 1, prev, { prev = it })
        ScoreRow("No unilateral leg swelling", 1, unilateral, { unilateral = it })
        ScoreRow("No surgery / trauma in past 4 weeks", 1, surgery, { surgery = it })
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun QsofaCard(onResult: (ScoreResult) -> Unit) {
    var rr by remember { mutableStateOf(false) }
    var mental by remember { mutableStateOf(false) }
    var sbp by remember { mutableStateOf(false) }
    val score = listOf(rr, mental, sbp).count { it }
    val interp = if (score >= 2) "High risk (>=2): suspect sepsis; escalate care and screen for organ dysfunction." else "Lower risk (<2): sepsis less likely by qSOFA alone."
    val detail = listOf(
        crit("Respiratory rate >= 22/min", rr),
        crit("Altered mentation (GCS < 15)", mental),
        crit("Systolic BP <= 100 mmHg", sbp)
    ).joinToString("\n")
    val result = ScoreResult("qSOFA", score.toDouble(), 3.0, interp, detail)
    Column {
        ScoreSummary(result)
        Intro()
        ScoreRow("Respiratory rate >= 22/min", 1, rr, { rr = it })
        ScoreRow("Altered mentation (GCS < 15)", 1, mental, { mental = it })
        ScoreRow("Systolic BP <= 100 mmHg", 1, sbp, { sbp = it })
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun HeartCard(onResult: (ScoreResult) -> Unit) {
    var history by remember { mutableStateOf(0) }
    var ecg by remember { mutableStateOf(0) }
    var age by remember { mutableStateOf(0) }
    var risk by remember { mutableStateOf(0) }
    var trop by remember { mutableStateOf(0) }
    val score = history + ecg + age + risk + trop
    val interp = when {
        score <= 3 -> "Low risk (0-3): consider early discharge with follow-up."
        score <= 6 -> "Moderate risk (4-6): admit for observation and serial troponins."
        else -> "High risk (7-10): urgent cardiology review."
    }
    val historyOpts = listOf("Slightly suspicious" to 0, "Moderately suspicious" to 1, "Highly suspicious" to 2)
    val ecgOpts = listOf("Normal" to 0, "Non-specific repolarization" to 1, "Significant ST deviation" to 2)
    val ageOpts = listOf("< 45 years" to 0, "45-64 years" to 1, ">= 65 years" to 2)
    val riskOpts = listOf("No risk factors" to 0, "1 risk factor" to 1, ">= 2 or atherosclerotic disease" to 2)
    val tropOpts = listOf("Normal" to 0, "1-3x normal" to 1, "> 3x normal" to 2)
    val detail = listOf(
        "History = ${historyOpts[history].first} (+${history})",
        "ECG = ${ecgOpts[ecg].first} (+${ecg})",
        "Age = ${ageOpts[age].first} (+${age})",
        "Risk factors = ${riskOpts[risk].first} (+${risk})",
        "Troponin = ${tropOpts[trop].first} (+${trop})"
    ).joinToString("\n")
    val result = ScoreResult("HEART", score.toDouble(), 10.0, interp, detail)
    Column {
        ScoreSummary(result)
        Spacer(Modifier.height(8.dp))
        ChoiceRow("History", historyOpts, history) { history = historyOpts[it].second }
        ChoiceRow("ECG", ecgOpts, ecg) { ecg = ecgOpts[it].second }
        ChoiceRow("Age", ageOpts, age) { age = ageOpts[it].second }
        ChoiceRow("Risk factors", riskOpts, risk) { risk = riskOpts[it].second }
        ChoiceRow("Troponin", tropOpts, trop) { trop = tropOpts[it].second }
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun GlasgowBlatchfordCard(onResult: (ScoreResult) -> Unit) {
    var bun by remember { mutableStateOf(0) }
    var hb by remember { mutableStateOf(0) }
    var sbp by remember { mutableStateOf(0) }
    var hr by remember { mutableStateOf(false) }
    var melena by remember { mutableStateOf(false) }
    var syncope by remember { mutableStateOf(false) }
    var hepatic by remember { mutableStateOf(false) }
    var cardiac by remember { mutableStateOf(false) }
    val bunOpts = listOf("< 18.2" to 0, "18.2-22.3" to 2, "22.4-27.9" to 3, "28-69.9" to 4, ">= 70" to 6)
    val hbOpts = listOf(">= 13.0" to 0, "12.0-12.9" to 1, "10.0-11.9" to 3, "< 10.0" to 6)
    val sbpOpts = listOf(">= 110" to 0, "100-109" to 1, "90-99" to 2, "< 90" to 3)
    val score = bunOpts[bun].second + hbOpts[hb].second + sbpOpts[sbp].second +
        (if (hr) 1 else 0) + (if (melena) 1 else 0) + (if (syncope) 2 else 0) +
        (if (hepatic) 2 else 0) + (if (cardiac) 2 else 0)
    val interp = when {
        score == 0 -> "Low risk (0): consider outpatient management."
        score <= 5 -> "Moderate (1-5): admit; consider endoscopy within 24 hours."
        else -> "High risk (>=6): urgent endoscopy and resuscitation."
    }
    val detail = listOf(
        "BUN (mg/dL) = ${bunOpts[bun].first} (+${bunOpts[bun].second})",
        "Hemoglobin (g/dL) = ${hbOpts[hb].first} (+${hbOpts[hb].second})",
        "Systolic BP = ${sbpOpts[sbp].first} (+${sbpOpts[sbp].second})",
        crit("Heart rate >= 100/min", hr),
        crit("Melena", melena),
        crit("Syncope", syncope),
        crit("Hepatic disease", hepatic),
        crit("Cardiac failure", cardiac)
    ).joinToString("\n")
    val result = ScoreResult("Glasgow-Blatchford", score.toDouble(), 23.0, interp, detail)
    Column {
        ScoreSummary(result)
        Text("Hemoglobin thresholds differ slightly by sex; use the closest row.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceRow("BUN (mg/dL)", bunOpts, bun) { bun = it }
        ChoiceRow("Hemoglobin (g/dL)", hbOpts, hb) { hb = it }
        ChoiceRow("Systolic BP (mmHg)", sbpOpts, sbp) { sbp = it }
        ScoreRow("Heart rate >= 100/min", 1, hr, { hr = it })
        ScoreRow("Melena", 1, melena, { melena = it })
        ScoreRow("Syncope", 2, syncope, { syncope = it })
        ScoreRow("Hepatic disease", 2, hepatic, { hepatic = it })
        ScoreRow("Cardiac failure", 2, cardiac, { cardiac = it })
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun RockallCard(onResult: (ScoreResult) -> Unit) {
    var age by remember { mutableStateOf(0) }
    var shock by remember { mutableStateOf(0) }
    var comorb by remember { mutableStateOf(0) }
    var diagnosis by remember { mutableStateOf(1) }
    var stigmata by remember { mutableStateOf(0) }
    val ageOpts = listOf("< 60 years" to 0, "60-79 years" to 1, ">= 80 years" to 2)
    val shockOpts = listOf("No shock" to 0, "Tachycardia" to 1, "Hypotension" to 2)
    val comorbOpts = listOf("None" to 0, "Cardiac failure / IHD" to 2, "Renal / liver failure / metastatic" to 3)
    val diagOpts = listOf("Mallory-Weiss" to 0, "All other diagnoses" to 1, "GI malignancy" to 2)
    val stigmataOpts = listOf("None / dark spot" to 0, "Blood, clot, vessel, spurting" to 2)
    val score = ageOpts[age].second + shockOpts[shock].second + comorbOpts[comorb].second + diagOpts[diagnosis].second + stigmataOpts[stigmata].second
    val interp = when {
        score <= 2 -> "Low risk (0-2): good prognosis."
        score <= 4 -> "Moderate (3-4): increased rebleeding / mortality risk."
        else -> "High (>=5): high risk; intensive management."
    }
    val detail = listOf(
        "Age = ${ageOpts[age].first} (+${ageOpts[age].second})",
        "Shock = ${shockOpts[shock].first} (+${shockOpts[shock].second})",
        "Comorbidity = ${comorbOpts[comorb].first} (+${comorbOpts[comorb].second})",
        "Diagnosis = ${diagOpts[diagnosis].first} (+${diagOpts[diagnosis].second})",
        "Stigmata = ${stigmataOpts[stigmata].first} (+${stigmataOpts[stigmata].second})"
    ).joinToString("\n")
    val result = ScoreResult("Rockall", score.toDouble(), 11.0, interp, detail)
    Column {
        ScoreSummary(result)
        ChoiceRow("Age", ageOpts, age) { age = it }
        ChoiceRow("Shock", shockOpts, shock) { shock = it }
        ChoiceRow("Comorbidity", comorbOpts, comorb) { comorb = it }
        ChoiceRow("Diagnosis", diagOpts, diagnosis) { diagnosis = it }
        ChoiceRow("Stigmata of recent hemorrhage", stigmataOpts, stigmata) { stigmata = it }
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun AirCard(onResult: (ScoreResult) -> Unit) {
    var vomiting by remember { mutableStateOf(false) }
    var rif by remember { mutableStateOf(false) }
    var rebound by remember { mutableStateOf(0) }
    var wbc by remember { mutableStateOf(0) }
    var crp by remember { mutableStateOf(0) }
    var pmn by remember { mutableStateOf(0) }
    var fever by remember { mutableStateOf(false) }
    val reboundOpts = listOf("None" to 0, "Mild" to 1, "Moderate" to 2, "Severe" to 3)
    val wbcOpts = listOf("< 10" to 0, "10-14.9" to 1, ">= 15" to 2)
    val crpOpts = listOf("< 10" to 0, "10-49" to 1, ">= 50" to 2)
    val pmnOpts = listOf("< 70%" to 0, "70-84%" to 1, ">= 85%" to 2)
    val score = (if (vomiting) 1 else 0) + (if (rif) 1 else 0) + reboundOpts[rebound].second +
        wbcOpts[wbc].second + crpOpts[crp].second + pmnOpts[pmn].second + (if (fever) 1 else 0)
    val interp = when {
        score <= 4 -> "Low risk (0-4): appendicitis unlikely."
        score <= 8 -> "Intermediate (5-8): imaging / surgical review."
        else -> "High risk (9-12): likely appendicitis; surgical assessment."
    }
    val detail = listOf(
        crit("Vomiting", vomiting),
        crit("Pain in right iliac fossa", rif),
        "Rebound tenderness / guarding = ${reboundOpts[rebound].first} (+${reboundOpts[rebound].second})",
        "WBC (x10^9/L) = ${wbcOpts[wbc].first} (+${wbcOpts[wbc].second})",
        "CRP (mg/L) = ${crpOpts[crp].first} (+${crpOpts[crp].second})",
        "Neutrophils = ${pmnOpts[pmn].first} (+${pmnOpts[pmn].second})",
        crit("Temperature >= 38.5 C", fever)
    ).joinToString("\n")
    val result = ScoreResult("AIR", score.toDouble(), 12.0, interp, detail)
    Column {
        ScoreSummary(result)
        ScoreRow("Vomiting", 1, vomiting, { vomiting = it })
        ScoreRow("Pain in right iliac fossa", 1, rif, { rif = it })
        ChoiceRow("Rebound tenderness / guarding", reboundOpts, rebound) { rebound = it }
        ChoiceRow("WBC (x10^9/L)", wbcOpts, wbc) { wbc = it }
        ChoiceRow("CRP (mg/L)", crpOpts, crp) { crp = it }
        ChoiceRow("Neutrophils", pmnOpts, pmn) { pmn = it }
        ScoreRow("Temperature >= 38.5 C", 1, fever, { fever = it })
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun ChadsVascCard(onResult: (ScoreResult) -> Unit) {
    var chf by remember { mutableStateOf(false) }
    var htn by remember { mutableStateOf(false) }
    var age75 by remember { mutableStateOf(false) }
    var dm by remember { mutableStateOf(false) }
    var stroke by remember { mutableStateOf(false) }
    var vascular by remember { mutableStateOf(false) }
    var age65 by remember { mutableStateOf(false) }
    var female by remember { mutableStateOf(false) }
    val score = (if (chf) 1 else 0) + (if (htn) 1 else 0) + (if (age75) 2 else 0) + (if (dm) 1 else 0) +
        (if (stroke) 2 else 0) + (if (vascular) 1 else 0) + (if (age65) 1 else 0) + (if (female) 1 else 0)
    val interp = when {
        score == 0 -> "Low risk (0): no anticoagulation usually needed."
        score == 1 -> "Low-moderate (1): consider anticoagulation based on bleeding risk."
        else -> "Elevated (>=2): anticoagulation generally recommended."
    }
    val detail = listOf(
        crit("Congestive heart failure", chf),
        crit("Hypertension", htn),
        crit("Age >= 75 years", age75),
        crit("Diabetes mellitus", dm),
        crit("Stroke / TIA / thromboembolism", stroke),
        crit("Vascular disease", vascular),
        crit("Age 65-74 years", age65),
        crit("Female sex", female)
    ).joinToString("\n")
    val result = ScoreResult("CHA2DS2-VASc", score.toDouble(), 9.0, interp, detail)
    Column {
        ScoreSummary(result)
        Intro()
        ScoreRow("Congestive heart failure", 1, chf, { chf = it })
        ScoreRow("Hypertension", 1, htn, { htn = it })
        ScoreRow("Age >= 75 years", 2, age75, { age75 = it; if (it) age65 = false })
        ScoreRow("Diabetes mellitus", 1, dm, { dm = it })
        ScoreRow("Stroke / TIA / thromboembolism", 2, stroke, { stroke = it })
        ScoreRow("Vascular disease", 1, vascular, { vascular = it })
        ScoreRow("Age 65-74 years", 1, age65, { age65 = it; if (it) age75 = false })
        ScoreRow("Female sex", 1, female, { female = it })
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun NihssCard(onResult: (ScoreResult) -> Unit) {
    var loc by remember { mutableStateOf(0) }
    var questions by remember { mutableStateOf(0) }
    var commands by remember { mutableStateOf(0) }
    var gaze by remember { mutableStateOf(0) }
    var visual by remember { mutableStateOf(0) }
    var facial by remember { mutableStateOf(0) }
    var armL by remember { mutableStateOf(0) }
    var armR by remember { mutableStateOf(0) }
    var legL by remember { mutableStateOf(0) }
    var legR by remember { mutableStateOf(0) }
    var ataxia by remember { mutableStateOf(0) }
    var sensory by remember { mutableStateOf(0) }
    var language by remember { mutableStateOf(0) }
    var dysarthria by remember { mutableStateOf(0) }
    var extinction by remember { mutableStateOf(0) }
    val locOpts = listOf("Alert" to 0, "Not alert, arousable" to 1, "Not alert, repeated stimulation" to 2, "Unresponsive" to 3)
    val qOpts = listOf("Both correct" to 0, "One correct" to 1, "None correct" to 2)
    val gazeOpts = listOf("Normal" to 0, "Partial gaze palsy" to 1, "Forced deviation" to 2)
    val visualOpts = listOf("No loss" to 0, "Partial hemianopia" to 1, "Complete hemianopia" to 2, "Bilateral / blind" to 3)
    val facialOpts = listOf("Normal" to 0, "Minor palsy" to 1, "Partial palsy" to 2, "Complete palsy" to 3)
    val motorOpts = listOf("No drift" to 0, "Drift" to 1, "Some effort vs gravity" to 2, "No effort vs gravity" to 3, "No movement" to 4)
    val ataxiaOpts = listOf("Absent" to 0, "One limb" to 1, "Two limbs" to 2)
    val sensoryOpts = listOf("Normal" to 0, "Mild-moderate loss" to 1, "Severe / total loss" to 2)
    val languageOpts = listOf("Normal" to 0, "Mild-moderate aphasia" to 1, "Severe aphasia" to 2, "Mute" to 3)
    val dysarthriaOpts = listOf("Normal" to 0, "Mild-moderate" to 1, "Severe" to 2)
    val extinctionOpts = listOf("None" to 0, "One modality" to 1, "Profound" to 2)
    val score = locOpts[loc].second + qOpts[questions].second + qOpts[commands].second + gazeOpts[gaze].second +
        visualOpts[visual].second + facialOpts[facial].second + motorOpts[armL].second + motorOpts[armR].second +
        motorOpts[legL].second + motorOpts[legR].second + ataxiaOpts[ataxia].second + sensoryOpts[sensory].second +
        languageOpts[language].second + dysarthriaOpts[dysarthria].second + extinctionOpts[extinction].second
    val interp = when {
        score == 0 -> "No stroke deficit."
        score <= 4 -> "Minor stroke (1-4)."
        score <= 15 -> "Moderate stroke (5-15)."
        score <= 20 -> "Moderate-severe stroke (16-20)."
        else -> "Severe stroke (21-42)."
    }
    val detail = listOf(
        "Level of consciousness = ${locOpts[loc].first} (+${locOpts[loc].second})",
        "LOC questions = ${qOpts[questions].first} (+${qOpts[questions].second})",
        "LOC commands = ${qOpts[commands].first} (+${qOpts[commands].second})",
        "Best gaze = ${gazeOpts[gaze].first} (+${gazeOpts[gaze].second})",
        "Visual fields = ${visualOpts[visual].first} (+${visualOpts[visual].second})",
        "Facial palsy = ${facialOpts[facial].first} (+${facialOpts[facial].second})",
        "Motor arm (left) = ${motorOpts[armL].first} (+${motorOpts[armL].second})",
        "Motor arm (right) = ${motorOpts[armR].first} (+${motorOpts[armR].second})",
        "Motor leg (left) = ${motorOpts[legL].first} (+${motorOpts[legL].second})",
        "Motor leg (right) = ${motorOpts[legR].first} (+${motorOpts[legR].second})",
        "Limb ataxia = ${ataxiaOpts[ataxia].first} (+${ataxiaOpts[ataxia].second})",
        "Sensory = ${sensoryOpts[sensory].first} (+${sensoryOpts[sensory].second})",
        "Language = ${languageOpts[language].first} (+${languageOpts[language].second})",
        "Dysarthria = ${dysarthriaOpts[dysarthria].first} (+${dysarthriaOpts[dysarthria].second})",
        "Extinction / inattention = ${extinctionOpts[extinction].first} (+${extinctionOpts[extinction].second})"
    ).joinToString("\n")
    val result = ScoreResult("Simplified NIHSS", score.toDouble(), 42.0, interp, detail)
    Column {
        ScoreSummary(result)
        Text("Select the best response for each item.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceRow("1a. Level of consciousness", locOpts, loc) { loc = it }
        ChoiceRow("1b. LOC questions", qOpts, questions) { questions = it }
        ChoiceRow("1c. LOC commands", qOpts, commands) { commands = it }
        ChoiceRow("2. Best gaze", gazeOpts, gaze) { gaze = it }
        ChoiceRow("3. Visual fields", visualOpts, visual) { visual = it }
        ChoiceRow("4. Facial palsy", facialOpts, facial) { facial = it }
        ChoiceRow("5a. Motor arm — left", motorOpts, armL) { armL = it }
        ChoiceRow("5b. Motor arm — right", motorOpts, armR) { armR = it }
        ChoiceRow("6a. Motor leg — left", motorOpts, legL) { legL = it }
        ChoiceRow("6b. Motor leg — right", motorOpts, legR) { legR = it }
        ChoiceRow("7. Limb ataxia", ataxiaOpts, ataxia) { ataxia = it }
        ChoiceRow("8. Sensory", sensoryOpts, sensory) { sensory = it }
        ChoiceRow("9. Best language", languageOpts, language) { language = it }
        ChoiceRow("10. Dysarthria", dysarthriaOpts, dysarthria) { dysarthria = it }
        ChoiceRow("11. Extinction / inattention", extinctionOpts, extinction) { extinction = it }
        ScoreSubmit { onResult(result) }
    }
}

@Composable
fun CustomScoreCard(score: CustomScore, onResult: (ScoreResult) -> Unit) {
    val criteria = remember(score.id, score.criteriaJson) { parseCriteria(score.criteriaJson) }
    val bands = remember(score.id, score.bandsJson) { parseBands(score.bandsJson) }
    var checked by remember(score.id) { mutableStateOf(List(criteria.size) { false }) }
    val total = criteria.mapIndexed { i, c -> if (checked.getOrElse(i) { false }) c.points else 0 }.sum()
    val max = criteria.sumOf { if (it.points > 0) it.points else 0 }
    val band = bands.firstOrNull { total >= it.min && total <= it.max }
    val interp = band?.label ?: ""
    val detail = criteria.mapIndexed { i, c -> crit(c.label, checked.getOrElse(i) { false }) }.joinToString("\n")
    val result = ScoreResult(score.title, total.toDouble(), max.toDouble(), interp, detail)
    Column {
        ScoreSummary(result)
        Intro()
        if (criteria.isEmpty()) {
            Text("This score has no criteria. Re-import it in Settings → Custom scores.", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
        } else {
            criteria.forEachIndexed { i, c ->
                ScoreRow(c.label, c.points, checked.getOrElse(i) { false }, { v ->
                    checked = checked.toMutableList().also { it[i] = v }
                })
            }
            ScoreSubmit { onResult(result) }
        }
    }
}
