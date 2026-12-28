package com.flashbulb.liquidglass.data

import android.graphics.ColorMatrix
import androidx.compose.ui.graphics.Color

data class FilterPreset(
    val id: String,
    val name: String,
    val blurb: String,
    val saturation: Float = 1f,
    val contrast: Float = 1f,
    val brightness: Float = 0f, // -100..100
    val warmth: Float = 0f,     // -1..1 (negative cool, positive warm)
    val sepia: Float = 0f,      // 0..1
    val grayscale: Boolean = false,
    val previewTint: Color = Color.Transparent,
    val swatchA: Color = Color(0xFFE4B14A),
    val swatchB: Color = Color(0xFFEF4B34),
    val swatchC: Color = Color(0xFFF4EADC)
) {
    /**
     * Build a 4x5 Android ColorMatrix blended with the original image by [intensity] (0f..1f).
     */
    fun toColorMatrix(intensity: Float = 1f): ColorMatrix {
        val t = intensity.coerceIn(0f, 1f)
        if (id == "clean" || t <= 0.001f) return ColorMatrix()

        val result = ColorMatrix()

        if (grayscale) {
            val sat = ColorMatrix().apply { setSaturation(1f - t) }
            result.postConcat(sat)
        } else {
            val blendedSat = 1f + (saturation - 1f) * t
            val sat = ColorMatrix().apply { setSaturation(blendedSat) }
            result.postConcat(sat)
        }

        if (sepia > 0f) {
            val s = sepia * t
            val sep = ColorMatrix(
                floatArrayOf(
                    1f - 0.607f * s, 0.769f * s, 0.189f * s, 0f, 0f,
                    0.349f * s, 1f - 0.314f * s, 0.168f * s, 0f, 0f,
                    0.272f * s, 0.534f * s, 1f - 0.869f * s, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(sep)
        }

        val c = 1f + (contrast - 1f) * t
        val b = brightness * t
        val w = warmth * 26f * t
        val translate = 128f * (1f - c) + b
        val rOff = translate + w
        val gOff = translate + w * 0.25f
        val bOff = translate - w

        val tone = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, rOff,
                0f, c, 0f, 0f, gOff,
                0f, 0f, c, 0f, bOff,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(tone)
        return result
    }
}

object FilterPresets {
    val ALL: List<FilterPreset> = listOf(
        FilterPreset(
            id = "clean",
            name = "Clean",
            blurb = "True color, crystal glass",
            previewTint = Color.Transparent,
            swatchA = Color(0xFF7DD3FC),
            swatchB = Color(0xFF6366F1),
            swatchC = Color(0xFFF8FAFC)
        ),
        FilterPreset(
            id = "honey",
            name = "Honey",
            blurb = "Warm booth glow",
            saturation = 1.28f,
            contrast = 1.06f,
            brightness = 8f,
            warmth = 0.45f,
            sepia = 0.24f,
            previewTint = Color(0x28F5B942),
            swatchA = Color(0xFFF59E0B),
            swatchB = Color(0xFFEA580C),
            swatchC = Color(0xFFFEF3C7)
        ),
        FilterPreset(
            id = "ice",
            name = "Ice",
            blurb = "Cool window refraction",
            saturation = 0.9f,
            contrast = 1.08f,
            brightness = 10f,
            warmth = -0.65f,
            previewTint = Color(0x2A38BDF8),
            swatchA = Color(0xFF38BDF8),
            swatchB = Color(0xFF0284C7),
            swatchC = Color(0xFFE0F2FE)
        ),
        FilterPreset(
            id = "noir",
            name = "Noir",
            blurb = "Hard monochrome film",
            contrast = 1.32f,
            brightness = -10f,
            grayscale = true,
            previewTint = Color(0x22000000),
            swatchA = Color(0xFF18181B),
            swatchB = Color(0xFF52525B),
            swatchC = Color(0xFFF4F4F5)
        ),
        FilterPreset(
            id = "fade",
            name = "Fade",
            blurb = "Soft washed print",
            saturation = 0.72f,
            contrast = 0.86f,
            brightness = 18f,
            warmth = 0.15f,
            previewTint = Color(0x1EE2E8F0),
            swatchA = Color(0xFFCBD5E1),
            swatchB = Color(0xFF94A3B8),
            swatchC = Color(0xFFF8FAFC)
        ),
        FilterPreset(
            id = "pop",
            name = "Pop",
            blurb = "Vivid studio color",
            saturation = 1.58f,
            contrast = 1.14f,
            brightness = 6f,
            previewTint = Color(0x1AF43F5E),
            swatchA = Color(0xFFF43F5E),
            swatchB = Color(0xFF8B5CF6),
            swatchC = Color(0xFFFDE047)
        ),
        FilterPreset(
            id = "amber",
            name = "Amber",
            blurb = "Late-night tungsten",
            saturation = 0.88f,
            contrast = 1.1f,
            brightness = -6f,
            warmth = 0.55f,
            sepia = 0.42f,
            previewTint = Color(0x30D97706),
            swatchA = Color(0xFFB45309),
            swatchB = Color(0xFF78350F),
            swatchC = Color(0xFFFDE68A)
        ),
        FilterPreset(
            id = "silver",
            name = "Silver",
            blurb = "Silky soft mono",
            contrast = 1.06f,
            brightness = 12f,
            grayscale = true,
            previewTint = Color(0x1ECBD5E1),
            swatchA = Color(0xFF64748B),
            swatchB = Color(0xFF94A3B8),
            swatchC = Color(0xFFFFFFFF)
        ),
        FilterPreset(
            id = "aurora",
            name = "Aurora",
            blurb = "Cyan-violet glass prism",
            saturation = 1.24f,
            contrast = 1.08f,
            brightness = 6f,
            warmth = -0.35f,
            previewTint = Color(0x288B5CF6),
            swatchA = Color(0xFF22D3EE),
            swatchB = Color(0xFFA855F7),
            swatchC = Color(0xFFE0E7FF)
        ),
        FilterPreset(
            id = "velvet",
            name = "Velvet",
            blurb = "Deep cinema rose tone",
            saturation = 1.12f,
            contrast = 1.22f,
            brightness = -8f,
            warmth = 0.30f,
            previewTint = Color(0x28BE185D),
            swatchA = Color(0xFFBE185D),
            swatchB = Color(0xFF4C1D95),
            swatchC = Color(0xFFFBCFE8)
        ),
        FilterPreset(
            id = "matcha",
            name = "Matcha",
            blurb = "Airy botanical film",
            saturation = 0.85f,
            contrast = 0.96f,
            brightness = 10f,
            warmth = -0.10f,
            previewTint = Color(0x2234D399),
            swatchA = Color(0xFF10B981),
            swatchB = Color(0xFF65A30D),
            swatchC = Color(0xFFD1FAE5)
        ),
        FilterPreset(
            id = "chrome",
            name = "Chrome",
            blurb = "Crisp metallic highlight",
            saturation = 0.65f,
            contrast = 1.28f,
            brightness = 8f,
            warmth = -0.40f,
            previewTint = Color(0x1E60A5FA),
            swatchA = Color(0xFF334155),
            swatchB = Color(0xFF38BDF8),
            swatchC = Color(0xFFF1F5F9)
        )
    )

    fun byId(id: String): FilterPreset = ALL.firstOrNull { it.id == id } ?: ALL.first()
}
