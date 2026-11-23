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
import androidx.compose.ui.unit.Dp
import com.pure.launcher.icon.PureIconOpticalRules

/**
 * PURE Hybrid Glyphs (Variant D)
 * Retains recognizable brand silhouettes forced into PURE's restrained monochrome system.
 */
@Composable
fun PureHybridGlyph(
    glyphKey: String,
    tint: Color,
    size: Dp = PureIconOpticalRules.glyphSize,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)

        when (glyphKey.lowercase()) {
            "youtube" -> {
                // Solid Play Triangle
                val play = Path().apply {
                    moveTo(w * 0.35f, h * 0.28f)
                    lineTo(w * 0.72f, h * 0.50f)
                    lineTo(w * 0.35f, h * 0.72f)
                    close()
                }
                drawPath(play, color = tint)
            }
            "play store" -> {
                // Iconic Google Play angled triangle
                val play = Path().apply {
                    moveTo(w * 0.22f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.22f, h * 0.82f)
                    close()
                }
                drawPath(play, color = tint)
            }
            "mail", "gmail" -> {
                // Stylized solid M
                val mPath = Path().apply {
                    moveTo(w * 0.20f, h * 0.24f)
                    lineTo(w * 0.50f, h * 0.52f)
                    lineTo(w * 0.80f, h * 0.24f)
                    lineTo(w * 0.80f, h * 0.76f)
                    lineTo(w * 0.65f, h * 0.76f)
                    lineTo(w * 0.65f, h * 0.44f)
                    lineTo(w * 0.50f, h * 0.58f)
                    lineTo(w * 0.35f, h * 0.44f)
                    lineTo(w * 0.35f, h * 0.76f)
                    lineTo(w * 0.20f, h * 0.76f)
                    close()
                }
                drawPath(mPath, color = tint)
            }
            "maps", "map" -> {
                // Solid Pin Silhouette
                val pin = Path().apply {
                    moveTo(w * 0.50f, h * 0.88f)
                    cubicTo(w * 0.25f, h * 0.60f, w * 0.20f, h * 0.38f, w * 0.20f, h * 0.32f)
                    cubicTo(w * 0.20f, h * 0.15f, w * 0.80f, h * 0.15f, w * 0.80f, h * 0.32f)
                    cubicTo(w * 0.80f, h * 0.38f, w * 0.75f, h * 0.60f, w * 0.50f, h * 0.88f)
                    close()
                }
                drawPath(pin, color = tint)
            }
            "chrome", "browser", "web" -> {
                // High contrast core + 3 segmented petals
                drawCircle(color = tint, radius = w * 0.38f, center = center)
            }
            "phone" -> {
                // Solid handset silhouette
                val path = Path().apply {
                    moveTo(w * 0.30f, h * 0.20f)
                    lineTo(w * 0.46f, h * 0.20f)
                    lineTo(w * 0.40f, h * 0.42f)
                    lineTo(w * 0.58f, h * 0.60f)
                    lineTo(w * 0.80f, h * 0.54f)
                    lineTo(w * 0.80f, h * 0.70f)
                    cubicTo(w * 0.80f, h * 0.86f, w * 0.14f, h * 0.86f, w * 0.30f, h * 0.20f)
                    close()
                }
                drawPath(path, color = tint)
            }
            "message", "messages", "chat" -> {
                // Solid chat bubble
                val path = Path().apply {
                    moveTo(w * 0.18f, h * 0.24f)
                    lineTo(w * 0.82f, h * 0.24f)
                    lineTo(w * 0.82f, h * 0.66f)
                    lineTo(w * 0.45f, h * 0.66f)
                    lineTo(w * 0.26f, h * 0.82f)
                    lineTo(w * 0.26f, h * 0.66f)
                    lineTo(w * 0.18f, h * 0.66f)
                    close()
                }
                drawPath(path, color = tint)
            }
            "camera" -> {
                // Solid camera body + negative inner circle
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.28f),
                    size = Size(w * 0.72f, h * 0.54f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawCircle(color = tint, radius = w * 0.18f, center = center)
            }
            "clock" -> {
                drawCircle(color = tint, radius = w * 0.38f, center = center)
            }
            "files", "file" -> {
                val folder = Path().apply {
                    moveTo(w * 0.15f, h * 0.30f)
                    lineTo(w * 0.42f, h * 0.30f)
                    lineTo(w * 0.50f, h * 0.38f)
                    lineTo(w * 0.85f, h * 0.38f)
                    lineTo(w * 0.85f, h * 0.76f)
                    lineTo(w * 0.15f, h * 0.76f)
                    close()
                }
                drawPath(folder, color = tint)
            }
            "settings" -> {
                drawCircle(color = tint, radius = w * 0.36f, center = center)
            }
            "photos", "gallery" -> {
                // Pinwheel flower silhouette
                drawCircle(color = tint, radius = w * 0.32f, center = center)
            }
            else -> {
                // Fallback smooth geometric symbol
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.20f),
                    size = Size(w * 0.60f, h * 0.60f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
    }
}
