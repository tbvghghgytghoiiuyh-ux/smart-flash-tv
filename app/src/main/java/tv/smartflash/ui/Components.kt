package tv.smartflash.ui

import android.graphics.drawable.Drawable
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import tv.smartflash.LocalApp

fun android.content.Context.toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

@Composable
fun NeonBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Neon.Bg, Neon.Navy, Neon.Bg)))
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                Brush.radialGradient(listOf(Neon.Blue.copy(alpha = 0.28f), Color.Transparent), center = Offset(size.width * 0.15f, size.height * 0.1f), radius = size.minDimension * 0.7f),
                radius = size.minDimension * 0.7f, center = Offset(size.width * 0.15f, size.height * 0.1f)
            )
            drawCircle(
                Brush.radialGradient(listOf(Neon.Purple.copy(alpha = 0.25f), Color.Transparent), center = Offset(size.width * 0.9f, size.height * 0.9f), radius = size.minDimension * 0.8f),
                radius = size.minDimension * 0.8f, center = Offset(size.width * 0.9f, size.height * 0.9f)
            )
        }
        content()
    }
}

/** Focusable glass card: scales and glows when focused with a TV remote or D-pad. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    selected: Boolean = false,
    background: Brush? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val anim = LocalApp.current.prefs.animations
    val s by animateFloatAsState(if (focused && anim) 1.05f else 1f, label = "focusScale")
    val borderColor = when {
        focused -> Neon.Cyan
        selected -> Neon.Purple
        else -> Neon.GlassBorder
    }
    Column(
        modifier
            .scale(s)
            .shadow(if (focused) 18.dp else 0.dp, shape, ambientColor = Neon.Blue, spotColor = Neon.Purple)
            .clip(shape)
            .background(background ?: Brush.linearGradient(listOf(Neon.Glass, Color(0x0DFFFFFF))))
            .border(BorderStroke(if (focused || selected) 3.dp else 1.dp, borderColor), shape)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun NeonButton(
    text: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(16.dp)
    val bg = when {
        !enabled -> Brush.linearGradient(listOf(Color(0x22FFFFFF), Color(0x22FFFFFF)))
        primary -> Brush.linearGradient(listOf(Neon.Blue, Neon.Purple))
        else -> Brush.linearGradient(listOf(Neon.Glass, Color(0x0DFFFFFF)))
    }
    Row(
        modifier
            .scale(if (focused) 1.06f else 1f)
            .shadow(if (focused) 16.dp else 0.dp, shape, ambientColor = Neon.Blue, spotColor = Neon.Purple)
            .clip(shape)
            .background(bg)
            .border(if (focused) 3.dp else 1.dp, if (focused) Neon.Cyan else Neon.GlassBorder, shape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (enabled) Color.White else Neon.Muted)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (enabled) Color.White else Neon.Muted)
    }
}

@Composable
fun ScreenHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            GlassCard(onClick = onBack, shape = RoundedCornerShape(50), contentPadding = PaddingValues(12.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Neon.Text)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Neon.Muted)
        }
        actions()
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleLarge, color = Neon.Text, modifier = modifier.padding(top = 18.dp, bottom = 10.dp))
}

@Composable
fun Pill(text: String, color: Color) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.18f)).border(1.dp, color, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp)) {
        Text(text, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StatusDot(color: Color, size: Dp = 12.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

@Composable
fun DrawableImage(d: Drawable?, modifier: Modifier = Modifier) {
    val bmp = remember(d) { d?.let { runCatching { it.toBitmap(128, 128).asImageBitmap() }.getOrNull() } }
    if (bmp != null) Image(bmp, null, modifier)
}

/** App logo: a television with a lightning bolt, drawn in code so it scales to any screen. */
@Composable
fun Logo(size: Dp = 96.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val stroke = w * 0.05f
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF11183F), Color(0xFF1B2360))),
            topLeft = Offset(w * 0.08f, h * 0.18f), size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Neon.Blue, Neon.Purple)),
            topLeft = Offset(w * 0.08f, h * 0.18f), size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f), style = Stroke(stroke)
        )
        drawLine(Neon.Purple, Offset(w * 0.35f, h * 0.86f), Offset(w * 0.65f, h * 0.86f), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val bolt = Path().apply {
            moveTo(w * 0.56f, h * 0.24f); lineTo(w * 0.38f, h * 0.49f); lineTo(w * 0.5f, h * 0.49f)
            lineTo(w * 0.44f, h * 0.68f); lineTo(w * 0.64f, h * 0.42f); lineTo(w * 0.52f, h * 0.42f); close()
        }
        drawPath(bolt, Neon.Yellow)
    }
}

@Composable
fun LetterTile(name: String, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.55f)))), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), color = Color.White, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
fun EmptyNote(text: String) {
    Text(text, color = Neon.Muted, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Start, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 5.dp), onClick = { onChange(!checked) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Neon.Text)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Neon.Muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Box(
                Modifier.size(width = 56.dp, height = 30.dp).clip(RoundedCornerShape(50))
                    .background(if (checked) Brush.linearGradient(listOf(Neon.Blue, Neon.Purple)) else Brush.linearGradient(listOf(Color(0x33FFFFFF), Color(0x33FFFFFF)))),
                contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
            ) { Box(Modifier.padding(4.dp).size(22.dp).clip(CircleShape).background(Color.White)) }
        }
    }
}

@Composable
fun rememberToast(): (String) -> Unit {
    val ctx = LocalContext.current
    return remember(ctx) { { msg: String -> ctx.toast(msg) } }
}
