package com.subhashh.lumen.data.edit

import kotlin.math.cos
import kotlin.math.sin

/**
 * The outline the finished crop keeps. [Rectangle] keeps every output pixel; [Circle] (an
 * inscribed ellipse, or a circle at 1:1) and [RoundedSquare] clear pixels outside the outline.
 */
enum class CropOutline(val code: Int) {
    Rectangle(0),
    Circle(1),
    RoundedSquare(2);

    val isShaped: Boolean get() = this != Rectangle

    companion object {
        const val RoundedCornerFraction = 0.2f

        fun named(name: String): CropOutline = entries.firstOrNull { it.name == name } ?: Rectangle
    }
}

/** Tilt-shift / lens blur focus shape. */
enum class LensBlurMode(val code: Int) {
    Off(0),
    Radial(1),
    Linear(2);

    companion object {
        fun named(name: String): LensBlurMode = entries.firstOrNull { it.name == name } ?: Off
    }
}

/**
 * Lens blur / tilt-shift parameters. [strength] is 0..1, [transition] widens the focus-to-blur
 * ramp (0.05..1), [centerX]/[centerY] place the focal point in output fractions (0..1), and
 * [angle] rotates the linear band in degrees (-90..90).
 */
data class LensBlur(
    val mode: LensBlurMode = LensBlurMode.Off,
    val strength: Float = 0f,
    val transition: Float = 0.5f,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val angle: Float = 0f,
) {
    val active: Boolean get() = mode != LensBlurMode.Off && strength > 0f

    fun encode(): String = "${mode.name},$strength,$transition,$centerX,$centerY,$angle"

    companion object {
        fun decode(text: String): LensBlur? = runCatching {
            if (text.isEmpty()) return null
            val p = text.split(",")
            if (p.size != 6) return null
            LensBlur(
                mode = LensBlurMode.named(p[0]),
                strength = p[1].toFloat().coerceIn(0f, 1f),
                transition = p[2].toFloat().coerceIn(0.05f, 1f),
                centerX = p[3].toFloat().coerceIn(0f, 1f),
                centerY = p[4].toFloat().coerceIn(0f, 1f),
                angle = p[5].toFloat().coerceIn(-90f, 90f),
            )
        }.getOrNull()
    }
}

/** Which tonal range wheel is active in 3-way colour grading. */
enum class GradeZone { Shadows, Midtones, Highlights }

/**
 * One tonal region's colour wheel: [hue] in degrees (0..360), [amount] (0..1), and
 * [luminance] (-1..1).
 */
data class ColorWheel(
    val hue: Float = 0f,
    val amount: Float = 0f,
    val luminance: Float = 0f,
) {
    val isNeutral: Boolean get() = amount == 0f && luminance == 0f

    /** Signed RGB tint vector (approx -1..1) for the shader and CPU colour pass. */
    fun tintRgb(): FloatArray {
        if (amount == 0f) return floatArrayOf(0f, 0f, 0f)
        val rad = Math.toRadians(hue.toDouble())
        // Map hue angle smoothly onto an RGB push vector centered around zero.
        val r = (cos(rad)).toFloat()
        val g = (cos(rad - 2.0 * Math.PI / 3.0)).toFloat()
        val b = (cos(rad - 4.0 * Math.PI / 3.0)).toFloat()
        return floatArrayOf(r * amount, g * amount, b * amount)
    }

    fun encode(): String = "$hue,$amount,$luminance"

    companion object {
        fun decode(text: String): ColorWheel? = runCatching {
            val p = text.split(",")
            if (p.size != 3) return null
            ColorWheel(
                hue = p[0].toFloat().mod(360f),
                amount = p[1].toFloat().coerceIn(0f, 1f),
                luminance = p[2].toFloat().coerceIn(-1f, 1f),
            )
        }.getOrNull()
    }
}

/** 3-way colour grading wheels for Shadows, Midtones, and Highlights. */
data class ColorGrade(
    val shadows: ColorWheel = ColorWheel(),
    val midtones: ColorWheel = ColorWheel(),
    val highlights: ColorWheel = ColorWheel(),
) {
    val isNeutral: Boolean get() = shadows.isNeutral && midtones.isNeutral && highlights.isNeutral

    fun wheel(zone: GradeZone): ColorWheel = when (zone) {
        GradeZone.Shadows -> shadows
        GradeZone.Midtones -> midtones
        GradeZone.Highlights -> highlights
    }

    fun with(zone: GradeZone, wheel: ColorWheel): ColorGrade = when (zone) {
        GradeZone.Shadows -> copy(shadows = wheel)
        GradeZone.Midtones -> copy(midtones = wheel)
        GradeZone.Highlights -> copy(highlights = wheel)
    }

    /** Packs shadows, midtones, highlights tint RGB + luminance into 12 floats (3 vec4s). */
    fun toUniforms(): FloatArray {
        val sr = shadows.tintRgb()
        val mr = midtones.tintRgb()
        val hr = highlights.tintRgb()
        return floatArrayOf(
            sr[0], sr[1], sr[2], shadows.luminance,
            mr[0], mr[1], mr[2], midtones.luminance,
            hr[0], hr[1], hr[2], highlights.luminance,
        )
    }

    fun encode(): String = if (isNeutral) "" else "${shadows.encode()};${midtones.encode()};${highlights.encode()}"

    companion object {
        fun decode(text: String): ColorGrade? = runCatching {
            if (text.isEmpty()) return ColorGrade()
            val p = text.split(";")
            if (p.size != 3) return null
            ColorGrade(
                shadows = ColorWheel.decode(p[0]) ?: ColorWheel(),
                midtones = ColorWheel.decode(p[1]) ?: ColorWheel(),
                highlights = ColorWheel.decode(p[2]) ?: ColorWheel(),
            )
        }.getOrNull()
    }
}

/** Freehand markup brush types (privacy redaction lives in the Redact mode of Markup). */
enum class MarkupTool { Pen, Highlighter }

/**
 * One freehand markup stroke in output picture fractions (0..1). [size] is the stroke width as a
 * fraction of the picture's longer side.
 */
data class MarkupStroke(
    val tool: MarkupTool,
    val points: List<Pair<Float, Float>>,
    val size: Float = 0.018f,
    val color: Int = DefaultColor,
    val opacity: Float = if (tool == MarkupTool.Highlighter) 0.42f else 1f,
) {
    fun encode(): String {
        val pts = points.joinToString(";") { "${it.first},${it.second}" }
        return "${tool.name}:$size:$color:$opacity:$pts"
    }

    companion object {
        const val Max = 120
        const val MinSize = 0.005f
        const val MaxSize = 0.08f
        const val DefaultColor: Int = 0xFFFF3B30.toInt()
        val PresetColors = listOf(
            0xFFFFFFFF.toInt(),
            0xFF000000.toInt(),
            0xFFFF3B30.toInt(),
            0xFFFF9500.toInt(),
            0xFFFFCC00.toInt(),
            0xFF34C759.toInt(),
            0xFF0A84FF.toInt(),
            0xFFAF52DE.toInt(),
        )
        val BorderPresetColors = listOf(
            0xFFFFFFFF.toInt(),
            0xFF000000.toInt(),
            0xFFF5F0E6.toInt(),
            0xFF1C1C1E.toInt(),
            0xFF0A84FF.toInt(),
        )

        fun decode(text: String): MarkupStroke? = runCatching {
            val p = text.split(":")
            if (p.size != 5 || p[4].isEmpty()) return null
            val tool = MarkupTool.entries.firstOrNull { it.name == p[0] } ?: return null
            val size = p[1].toFloat().coerceIn(MinSize, MaxSize)
            val color = p[2].toInt()
            val opacity = p[3].toFloat().coerceIn(0.05f, 1f)
            val pts = p[4].split(";").mapNotNull { pair ->
                val xy = pair.split(",")
                if (xy.size != 2) null else xy[0].toFloat() to xy[1].toFloat()
            }
            if (pts.isEmpty()) null else MarkupStroke(tool, pts, size, color, opacity)
        }.getOrNull()
    }
}
