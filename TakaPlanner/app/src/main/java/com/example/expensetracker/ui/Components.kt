package com.example.expensetracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Pad = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
private val MinH = 48.dp

/**
 * Flat panel with a 1dp border and no shadow. With a [title] it gets a header band, so sections
 * are easy to tell apart on a black screen.
 */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    title: String? = null,
    container: Color = MaterialTheme.colorScheme.surface,
    border: Color = LocalExtra.current.line,
    spacing: Int = 12,
    padded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(0.dp),
        border = BorderStroke(1.dp, border)
    ) {
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
            HorizontalDivider(color = border)
        }
        Column(
            if (padded) Modifier.padding(16.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(spacing.dp),
            content = content
        )
    }
}

/**
 * One line of text that shrinks until it fits the width it is given. If it still cannot fit at
 * [minSize], it wraps instead of being cut. Use it for every amount.
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    minSize: Float = 12f
) {
    val full = style.fontSize.value
    var size by remember(text, full) { mutableFloatStateOf(full) }
    var wrap by remember(text, full) { mutableStateOf(false) }
    var ready by remember(text, full) { mutableStateOf(false) }
    val lineHeight = if (style.lineHeight.isSpecified) (style.lineHeight.value * size / full).sp else style.lineHeight
    Text(
        text,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        color = color,
        textAlign = textAlign,
        style = style.copy(fontSize = size.sp, lineHeight = lineHeight),
        maxLines = if (wrap) 4 else 1,
        softWrap = wrap,
        onTextLayout = { r ->
            if (r.didOverflowWidth && !wrap) {
                if (size > minSize) size = maxOf(size * 0.9f, minSize) else wrap = true
            } else ready = true
        }
    )
}

/**
 * Label on the left, amount on the right. The amount can use up to 62% of the row and shrinks to
 * fit, the label wraps onto more lines, so nothing is ever cut off.
 */
@Composable
fun LabelValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    labelStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    labelWeight: FontWeight? = null,
    valueStyle: TextStyle = MaterialTheme.typography.titleSmall,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cap = maxWidth * 0.62f
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = labelStyle, color = labelColor, fontWeight = labelWeight)
            Spacer(Modifier.width(12.dp))
            FitText(value, valueStyle, Modifier.widthIn(max = cap), valueColor, TextAlign.End)
        }
    }
}

/** The signature line at the bottom of every tab. */
@Composable
fun Footer() {
    Text(
        "Taka planner by Ishti",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)
    )
}

@Composable
fun PrimaryButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    Button(
        onClick = onClick, modifier = modifier.heightIn(min = MinH), enabled = enabled,
        shape = MaterialTheme.shapes.small, contentPadding = Pad, content = content
    )

@Composable
fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    OutlinedButton(
        onClick = onClick, modifier = modifier.heightIn(min = MinH), enabled = enabled,
        shape = MaterialTheme.shapes.small, contentPadding = Pad,
        border = BorderStroke(1.dp, if (enabled) tint else MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = tint),
        content = content
    )
}

@Composable
fun QuietButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    content: @Composable RowScope.() -> Unit
) = TextButton(
    onClick = onClick, modifier = modifier.heightIn(min = MinH), enabled = enabled,
    shape = MaterialTheme.shapes.small,
    colors = ButtonDefaults.textButtonColors(
        contentColor = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    ),
    content = content
)

fun Modifier.full() = fillMaxWidth()


// ---------------------------------------------------------------- compact controls

/** Slim single-line input (40dp). The hint doubles as the label, so no space is lost above it. */
@Composable
fun CompactField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val c = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.height(40.dp).semantics { contentDescription = hint },
        singleLine = true,
        textStyle = CT.input.copy(color = c.onSurface),
        cursorBrush = SolidColor(c.primary),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxSize()
                    .border(1.dp, if (isError) c.error else c.outline, MaterialTheme.shapes.small)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (prefix != null) {
                    Text(prefix, style = CT.input, color = c.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(hint, style = CT.input, color = c.onSurfaceVariant.copy(alpha = 0.7f), maxLines = 1)
                    }
                    inner()
                }
            }
        }
    )
}

/** Very small dropdown (30dp). [fill] stretches it to the width it is given. */
@Composable
fun <T> CompactMenu(
    label: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fill: Boolean = false
) {
    var open by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    Box(modifier) {
        Row(
            (if (fill) Modifier.fillMaxWidth() else Modifier)
                .height(30.dp)
                .clip(MaterialTheme.shapes.small)
                .border(1.dp, c.outline, MaterialTheme.shapes.small)
                .clickable(role = Role.Button) { open = true }
                .padding(start = 8.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label, Modifier.weight(1f, fill = fill),
                style = CT.chip, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp), tint = c.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text, style = CT.input) },
                    modifier = Modifier.heightIn(min = 40.dp),
                    onClick = { onSelect(value); open = false }
                )
            }
        }
    }
}

/** Slim filled button (30dp). Put a short text or a single icon inside. */
@Composable
fun CompactButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val c = MaterialTheme.colorScheme
    val bg = if (enabled) c.primary else c.onSurface.copy(alpha = 0.12f)
    val fg = if (enabled) c.onPrimary else c.onSurface.copy(alpha = 0.38f)
    Row(
        modifier
            .height(30.dp)
            .clip(MaterialTheme.shapes.small)
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            ProvideTextStyleChip { content() }
        }
    }
}

@Composable
private fun ProvideTextStyleChip(content: @Composable () -> Unit) {
    androidx.compose.material3.ProvideTextStyle(CT.chip.copy(fontWeight = FontWeight.Bold), content)
}

/** Text-only action for dense rows. */
@Composable
fun TinyAction(text: String, onClick: () -> Unit, danger: Boolean = false) {
    Text(
        text,
        style = CT.chip.copy(fontWeight = FontWeight.Bold),
        color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        maxLines = 1,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    )
}

/** Small tick box with its label, 28dp high. */
@Composable
fun TickRow(checked: Boolean, onChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier
            .heightIn(min = 30.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (checked) c.primary else Color.Transparent)
                .border(1.5.dp, if (checked) c.primary else c.outline, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = c.onPrimary)
        }
        Spacer(Modifier.width(8.dp))
        Text(label, style = CT.chip, color = c.onSurface)
    }
}
