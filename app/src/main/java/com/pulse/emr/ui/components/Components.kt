package com.pulse.emr.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Avatar(initials: String, size: Dp = 42.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.36f)).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) { Text(initials, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun StatusChip(text: String, color: Color? = null, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    val c = MaterialTheme.colorScheme
    val fg = when { selected -> c.onPrimary; color != null -> color; else -> c.onSurfaceVariant }
    val bg = when { selected -> c.primary; else -> c.surfaceContainerHigh }
    val border = if (color != null && !selected) BorderStroke(1.dp, color.copy(alpha = 0.6f)) else null
    Surface(onClick = onClick ?: {}, enabled = onClick != null, shape = CircleShape, color = bg, border = border) {
        Text(text, color = fg, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
    }
}

fun statusColor(status: String, c: ColorScheme): Color? = when (status) {
    "due" -> Color(0xFFFBBF24)
    "overdue" -> c.error
    "done" -> Color(0xFF4ADE80)
    "upcoming" -> c.primary
    else -> null
}

@Composable
fun PulseCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit
) {
    val stream = com.pulse.emr.ui.theme.LocalPulse.current.stream
    val shape = if (stream) RoundedCornerShape(24.dp) else RoundedCornerShape(20.dp)
    val m = if (onClick != null) modifier.fillMaxWidth().clickable(onClick = onClick) else modifier.fillMaxWidth()
    Surface(modifier = m, shape = shape, color = color, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(if (stream) 16.dp else 14.dp), content = content)
    }
}

@Composable
fun RxRow(item: com.pulse.emr.data.RxItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    val isInjection = item.route.equals("IV", true) || item.route.equals("IM", true) || item.route.equals("SC", true) || item.dosageForm.equals("Inj", true) || item.dosageForm.equals("Infusion", true)
    val line = buildString {
        append(item.dosageForm)
        if (item.name.isNotBlank()) append(" ").append(item.name)
        if (item.strength.isNotBlank()) append(" ").append(item.strength)
        if (isInjection && item.fluid.isNotBlank()) append(" in ").append(item.fluid)
        else if (item.dose.isNotBlank()) append(" - ").append(item.dose)
    }.trim()
    val meta = listOfNotNull(item.route.takeIf { it.isNotBlank() }, item.frequency.takeIf { it.isNotBlank() }, item.duration.takeIf { it.isNotBlank() }).joinToString(" · ")
    PulseCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(line, fontWeight = FontWeight.Medium, maxLines = 2)
                Text(meta.ifBlank { "No details" }, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                if (item.instruction.isNotBlank()) Text(item.instruction, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, maxLines = 2)
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.Edit, "Edit") }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (action != null) Text(action, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.clickable(onClick = onAction).padding(start = 8.dp))
    }
}

@Composable
fun IconBox(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, desc, tint = MaterialTheme.colorScheme.onSurface) }
}

@Composable
fun ScreenHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) { IconBox(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

@Composable
fun ListRow(initials: String, title: String, subtitle: String, onClick: () -> Unit = {}, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(initials)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, lines: Int = 1, placeholder: String = "") {
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = modifier.fillMaxWidth(),
        label = { Text(label) }, placeholder = { if (placeholder.isNotEmpty()) Text(placeholder) },
        // One line by default; grows with the text instead of scrolling inside a fixed box.
        minLines = lines, maxLines = if (lines == 1) 8 else lines + 3, shape = RoundedCornerShape(14.dp)
    )
}

@Composable
fun SmallField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "") {
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = modifier,
        label = { Text(label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = { if (placeholder.isNotEmpty()) Text(placeholder, maxLines = 1) },
        singleLine = true, shape = RoundedCornerShape(12.dp)
    )
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

fun initials(name: String): String = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).map { it.first().uppercase() }.joinToString("").ifBlank { "P" }

fun norm(value: String, fallback: String = "Normal"): String = value.trim().ifBlank { fallback }
