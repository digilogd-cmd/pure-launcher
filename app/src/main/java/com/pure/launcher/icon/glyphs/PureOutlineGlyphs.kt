package com.pure.launcher.icon.glyphs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.pure.launcher.icon.PureIconOpticalRules

/**
 * PURE Outline Glyphs (Variant C)
 * Pure, restrained, geometric outline language.
 * Strict 1.75dp stroke width, no unnecessary decoration.
 */
@Composable
fun PureOutlineGlyph(
    glyphKey: String,
    tint: Color,
    size: Dp = PureIconOpticalRules.glyphSize,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = PureIconOpticalRules.strokeWidth.toPx())
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)

        when (glyphKey.lowercase()) {
            "phone" -> {
                // Diagonal handset arc
                val path = Path().apply {
                    moveTo(w * 0.30f, h * 0.20f)
                    lineTo(w * 0.45f, h * 0.20f)
                    lineTo(w * 0.40f, h * 0.45f)
                    lineTo(w * 0.55f, h * 0.60f)
                    lineTo(w * 0.80f, h * 0.55f)
                    lineTo(w * 0.80f, h * 0.70f)
                    cubicTo(w * 0.80f, h * 0.85f, w * 0.15f, h * 0.85f, w * 0.30f, h * 0.20f)
                    close()
                }
                drawPath(path, color = tint, style = stroke)
            }
            "message", "messages", "chat" -> {
                // Rounded message bubble with clean pointer
                val path = Path().apply {
                    moveTo(w * 0.15f, h * 0.22f)
                    lineTo(w * 0.85f, h * 0.22f)
                    lineTo(w * 0.85f, h * 0.68f)
                    lineTo(w * 0.45f, h * 0.68f)
                    lineTo(w * 0.25f, h * 0.82f)
                    lineTo(w * 0.25f, h * 0.68f)
                    lineTo(w * 0.15f, h * 0.68f)
                    close()
                }
                drawPath(path, color = tint, style = stroke)
            }
            "camera" -> {
                // Geometric camera body + concentric lens
                val body = Path().apply {
                    moveTo(w * 0.12f, h * 0.32f)
                    lineTo(w * 0.32f, h * 0.32f)
                    lineTo(w * 0.38f, h * 0.22f)
                    lineTo(w * 0.62f, h * 0.22f)
                    lineTo(w * 0.68f, h * 0.32f)
                    lineTo(w * 0.88f, h * 0.32f)
                    lineTo(w * 0.88f, h * 0.82f)
                    lineTo(w * 0.12f, h * 0.82f)
                    close()
                }
                drawPath(body, color = tint, style = stroke)
                drawCircle(color = tint, radius = w * 0.18f, center = Offset(center.x, h * 0.57f), style = stroke)
            }
            "chrome", "browser", "web" -> {
                // 3-segmented geometric circle
                drawCircle(color = tint, radius = w * 0.40f, center = center, style = stroke)
                drawCircle(color = tint, radius = w * 0.18f, center = center, style = stroke)
                drawLine(color = tint, start = Offset(w * 0.50f, h * 0.10f), end = Offset(w * 0.68f, h * 0.40f), strokeWidth = stroke.width)
                drawLine(color = tint, start = Offset(w * 0.85f, h * 0.65f), end = Offset(w * 0.52f, h * 0.68f), strokeWidth = stroke.width)
                drawLine(color = tint, start = Offset(w * 0.18f, h * 0.62f), end = Offset(w * 0.38f, h * 0.42f), strokeWidth = stroke.width)
            }
            "mail", "gmail" -> {
                // Envelope with M-geometry
                val rect = Path().apply {
                    moveTo(w * 0.12f, h * 0.25f)
                    lineTo(w * 0.88f, h * 0.25f)
                    lineTo(w * 0.88f, h * 0.75f)
                    lineTo(w * 0.12f, h * 0.75f)
                    close()
                }
                drawPath(rect, color = tint, style = stroke)
                val folds = Path().apply {
                    moveTo(w * 0.12f, h * 0.28f)
                    lineTo(w * 0.50f, h * 0.55f)
                    lineTo(w * 0.88f, h * 0.28f)
                }
                drawPath(folds, color = tint, style = stroke)
            }
            "maps", "map" -> {
                // Pin geometry
                val pin = Path().apply {
                    moveTo(w * 0.50f, h * 0.88f)
                    cubicTo(w * 0.25f, h * 0.60f, w * 0.20f, h * 0.38f, w * 0.20f, h * 0.32f)
                    cubicTo(w * 0.20f, h * 0.15f, w * 0.80f, h * 0.15f, w * 0.80f, h * 0.32f)
                    cubicTo(w * 0.80f, h * 0.38f, w * 0.75f, h * 0.60f, w * 0.50f, h * 0.88f)
                    close()
                }
                drawPath(pin, color = tint, style = stroke)
                drawCircle(color = tint, radius = w * 0.12f, center = Offset(center.x, h * 0.36f), style = stroke)
            }
            "calendar" -> {
                // Calendar sheet + 2 binder pegs
                val sheet = Path().apply {
                    moveTo(w * 0.15f, h * 0.25f)
                    lineTo(w * 0.85f, h * 0.25f)
                    lineTo(w * 0.85f, h * 0.82f)
                    lineTo(w * 0.15f, h * 0.82f)
                    close()
                }
                drawPath(sheet, color = tint, style = stroke)
                drawLine(color = tint, start = Offset(w * 0.15f, h * 0.42f), end = Offset(w * 0.85f, h * 0.42f), strokeWidth = stroke.width)
                drawLine(color = tint, start = Offset(w * 0.32f, h * 0.14f), end = Offset(w * 0.32f, h * 0.25f), strokeWidth = stroke.width)
                drawLine(color = tint, start = Offset(w * 0.68f, h * 0.14f), end = Offset(w * 0.68f, h * 0.25f), strokeWidth = stroke.width)
            }
            "clock" -> {
                // Dial + 10:10 hands
                drawCircle(color = tint, radius = w * 0.40f, center = center, style = stroke)
                drawLine(color = tint, start = center, end = Offset(w * 0.35f, h * 0.30f), strokeWidth = stroke.width)
                drawLine(color = tint, start = center, end = Offset(w * 0.68f, h * 0.38f), strokeWidth = stroke.width)
            }
            "settings" -> {
                // Modern hexagonal gear
                drawCircle(color = tint, radius = w * 0.18f, center = center, style = stroke)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.15f, h * 0.15f),
                    size = Size(w * 0.70f, h * 0.70f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = stroke
                )
            }
            "files", "file" -> {
                // Clean folder line
                val folder = Path().apply {
                    moveTo(w * 0.15f, h * 0.30f)
                    lineTo(w * 0.40f, h * 0.30f)
                    lineTo(w * 0.50f, h * 0.38f)
                    lineTo(w * 0.85f, h * 0.38f)
                    lineTo(w * 0.85f, h * 0.78f)
                    lineTo(w * 0.15f, h * 0.78f)
                    close()
                }
                drawPath(folder, color = tint, style = stroke)
            }
            "photos", "gallery" -> {
                // Frame + geometric peaks
                val frame = Path().apply {
                    moveTo(w * 0.15f, h * 0.20f)
                    lineTo(w * 0.85f, h * 0.20f)
                    lineTo(w * 0.85f, h * 0.80f)
                    lineTo(w * 0.15f, h * 0.80f)
                    close()
                }
                drawPath(frame, color = tint, style = stroke)
                val peaks = Path().apply {
                    moveTo(w * 0.22f, h * 0.68f)
                    lineTo(w * 0.42f, h * 0.48f)
                    lineTo(w * 0.55f, h * 0.60f)
                    lineTo(w * 0.68f, h * 0.42f)
                    lineTo(w * 0.80f, h * 0.68f)
                }
                drawPath(peaks, color = tint, style = stroke)
            }
            "youtube" -> {
                // Pill monitor + play triangle
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.26f),
                    size = Size(w * 0.76f, h * 0.48f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = stroke
                )
                val play = Path().apply {
                    moveTo(w * 0.42f, h * 0.40f)
                    lineTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.42f, h * 0.60f)
                    close()
                }
                drawPath(play, color = tint, style = stroke)
            }
            else -> {
                // Fallback geometric glyph: clean stroked rectangle
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.15f, h * 0.15f),
                    size = Size(w * 0.70f, h * 0.70f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = stroke
                )
            }
        }
    }
}
