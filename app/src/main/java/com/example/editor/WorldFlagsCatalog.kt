package com.example.editor

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

sealed interface FlagBadge {
    data class Star(val color: Int, val points: Int = 5, val scale: Float = 0.22f, val offsetX: Float = 0f, val offsetY: Float = 0f) : FlagBadge
    data class Circle(val color: Int, val radiusFraction: Float = 0.28f, val offsetX: Float = 0f, val ringColor: Int? = null) : FlagBadge
    data class CrescentStar(val color: Int, val tiltDeg: Float = 0f, val offsetX: Float = 0f) : FlagBadge
    data class Diamond(val outerColor: Int, val innerColor: Int? = null) : FlagBadge
    data class EmblemDisc(val outerColor: Int, val innerColor: Int, val accentColor: Int = outerColor) : FlagBadge
    data class CrossBadge(val color: Int, val innerColor: Int? = null) : FlagBadge
    data class SunRays(val color: Int, val rays: Int = 12, val radiusFraction: Float = 0.22f) : FlagBadge
    data class MultiStars(val color: Int, val count: Int) : FlagBadge
    data class CedarOrLeaf(val color: Int, val isMaple: Boolean = false) : FlagBadge
    data class StarOfDavid(val color: Int) : FlagBadge
}

sealed interface FlagSpec {
    data class HStripes(
        val colors: List<Int>,
        val weights: List<Float>? = null,
        val badge: FlagBadge? = null,
    ) : FlagSpec

    data class VStripes(
        val colors: List<Int>,
        val weights: List<Float>? = null,
        val badge: FlagBadge? = null,
    ) : FlagSpec

    data class Solid(
        val bg: Int,
        val badge: FlagBadge? = null,
    ) : FlagSpec

    data class LeftTriangle(
        val stripes: List<Int>,
        val triangleColor: Int,
        val badge: FlagBadge? = null,
        val triWidthFraction: Float = 0.42f,
    ) : FlagSpec

    data class NordicCross(
        val bg: Int,
        val crossColor: Int,
        val innerCrossColor: Int? = null,
    ) : FlagSpec

    data class CenterCross(
        val bg: Int,
        val crossColor: Int,
        val innerCrossColor: Int? = null,
        val squareEdges: Boolean = false,
        val cornerCrossColor: Int? = null,
    ) : FlagSpec

    data class Canton(
        val stripes: List<Int>,
        val cantonColor: Int,
        val cantonWidthFrac: Float = 0.46f,
        val cantonHeightFrac: Float = 0.54f,
        val emblem: String = "STAR",
    ) : FlagSpec

    data class Diagonal(
        val topLeftColor: Int,
        val bottomRightColor: Int,
        val bandColor: Int,
        val borderColor: Int? = null,
        val badge: FlagBadge? = null,
        val ascending: Boolean = true,
    ) : FlagSpec

    data class Saltire(
        val bg: Int,
        val crossColor: Int,
        val innerCrossColor: Int? = null,
        val altSideColor: Int? = null,
        val badge: FlagBadge? = null,
    ) : FlagSpec

    data class Special(val code: String) : FlagSpec
}

data class WorldFlagEntry(
    val iso: String,
    val nameEn: String,
    val nameId: String,
    val spec: FlagSpec,
)

object WorldFlagsCatalog {

    private fun rgb(r: Int, g: Int, b: Int) = Color.rgb(r, g, b)

    private val RED = rgb(216, 26, 36)
    private val CRIMSON = rgb(192, 16, 42)
    private val DARK_RED = rgb(158, 16, 38)
    private val BLUE = rgb(0, 82, 180)
    private val NAVY = rgb(12, 34, 98)
    private val SKY = rgb(48, 158, 232)
    private val GOLD = rgb(252, 206, 18)
    private val ORANGE = rgb(246, 132, 24)
    private val GREEN = rgb(0, 146, 68)
    private val DARK_GREEN = rgb(0, 96, 52)
    private val LIGHT_GREEN = rgb(62, 182, 74)
    private val WHITE = Color.WHITE
    private val BLACK = rgb(20, 22, 26)
    private val MAROON = rgb(138, 21, 56)

    val ALL_FLAGS: List<WorldFlagEntry> = listOf(
        // Highlight Indonesia & Popular First, then full global A-Z list (all sovereign countries + major territories)
        WorldFlagEntry("ID", "Indonesia", "Indonesia", FlagSpec.HStripes(listOf(RED, WHITE))),
        WorldFlagEntry("AF", "Afghanistan", "Afganistan", FlagSpec.VStripes(listOf(BLACK, RED, GREEN), badge = FlagBadge.EmblemDisc(GOLD, WHITE, GOLD))),
        WorldFlagEntry("AL", "Albania", "Albania", FlagSpec.Solid(RED, FlagBadge.EmblemDisc(BLACK, BLACK, CRIMSON))),
        WorldFlagEntry("DZ", "Algeria", "Aljazair", FlagSpec.VStripes(listOf(GREEN, WHITE), badge = FlagBadge.CrescentStar(RED))),
        WorldFlagEntry("AD", "Andorra", "Andorra", FlagSpec.VStripes(listOf(BLUE, GOLD, RED), badge = FlagBadge.EmblemDisc(GOLD, RED, BLUE))),
        WorldFlagEntry("AO", "Angola", "Angola", FlagSpec.HStripes(listOf(RED, BLACK), badge = FlagBadge.EmblemDisc(GOLD, BLACK, GOLD))),
        WorldFlagEntry("AG", "Antigua and Barbuda", "Antigua dan Barbuda", FlagSpec.Special("AG")),
        WorldFlagEntry("AR", "Argentina", "Argentina", FlagSpec.HStripes(listOf(SKY, WHITE, SKY), badge = FlagBadge.SunRays(GOLD, 12, 0.16f))),
        WorldFlagEntry("AM", "Armenia", "Armenia", FlagSpec.HStripes(listOf(RED, BLUE, ORANGE))),
        WorldFlagEntry("AU", "Australia", "Australia", FlagSpec.Canton(listOf(NAVY), NAVY, 0.48f, 0.52f, "AU")),
        WorldFlagEntry("AT", "Austria", "Austria", FlagSpec.HStripes(listOf(RED, WHITE, RED))),
        WorldFlagEntry("AZ", "Azerbaijan", "Azerbaijan", FlagSpec.HStripes(listOf(SKY, RED, GREEN), badge = FlagBadge.CrescentStar(WHITE))),
        WorldFlagEntry("BS", "Bahamas", "Bahama", FlagSpec.LeftTriangle(listOf(SKY, GOLD, SKY), BLACK)),
        WorldFlagEntry("BH", "Bahrain", "Bahrain", FlagSpec.Special("BH")),
        WorldFlagEntry("BD", "Bangladesh", "Bangladesh", FlagSpec.Solid(DARK_GREEN, FlagBadge.Circle(RED, 0.30f, -0.07f))),
        WorldFlagEntry("BB", "Barbados", "Barbados", FlagSpec.VStripes(listOf(NAVY, GOLD, NAVY), badge = FlagBadge.CrossBadge(BLACK))),
        WorldFlagEntry("BY", "Belarus", "Belarus", FlagSpec.Special("BY")),
        WorldFlagEntry("BE", "Belgium", "Belgia", FlagSpec.VStripes(listOf(BLACK, GOLD, RED))),
        WorldFlagEntry("BZ", "Belize", "Belize", FlagSpec.HStripes(listOf(RED, BLUE, RED), listOf(0.14f, 0.72f, 0.14f), FlagBadge.EmblemDisc(WHITE, GREEN, BLUE))),
        WorldFlagEntry("BJ", "Benin", "Benin", FlagSpec.Canton(listOf(GOLD, RED), GREEN, 0.38f, 1.0f, "NONE")),
        WorldFlagEntry("BT", "Bhutan", "Bhutan", FlagSpec.Diagonal(GOLD, ORANGE, GOLD, badge = FlagBadge.Circle(WHITE, 0.24f))),
        WorldFlagEntry("BO", "Bolivia", "Bolivia", FlagSpec.HStripes(listOf(RED, GOLD, GREEN), badge = FlagBadge.EmblemDisc(GOLD, GREEN, RED))),
        WorldFlagEntry("BA", "Bosnia and Herzegovina", "Bosnia & Herzegovina", FlagSpec.Special("BA")),
        WorldFlagEntry("BW", "Botswana", "Botswana", FlagSpec.HStripes(listOf(SKY, WHITE, BLACK, WHITE, SKY), listOf(0.36f, 0.06f, 0.16f, 0.06f, 0.36f))),
        WorldFlagEntry("BR", "Brazil", "Brasil", FlagSpec.Special("BR")),
        WorldFlagEntry("BN", "Brunei", "Brunei Darussalam", FlagSpec.Diagonal(GOLD, GOLD, BLACK, WHITE, FlagBadge.EmblemDisc(RED, GOLD, RED), ascending = false)),
        WorldFlagEntry("BG", "Bulgaria", "Bulgaria", FlagSpec.HStripes(listOf(WHITE, GREEN, RED))),
        WorldFlagEntry("BF", "Burkina Faso", "Burkina Faso", FlagSpec.HStripes(listOf(RED, GREEN), badge = FlagBadge.Star(GOLD))),
        WorldFlagEntry("BI", "Burundi", "Burundi", FlagSpec.Saltire(RED, WHITE, altSideColor = GREEN, badge = FlagBadge.Circle(WHITE, 0.24f, ringColor = GREEN))),
        WorldFlagEntry("CV", "Cabo Verde", "Tanjung Verde", FlagSpec.HStripes(listOf(BLUE, WHITE, RED, WHITE, BLUE), listOf(0.50f, 0.08f, 0.09f, 0.08f, 0.25f), FlagBadge.MultiStars(GOLD, 6))),
        WorldFlagEntry("KH", "Cambodia", "Kamboja", FlagSpec.HStripes(listOf(NAVY, RED, NAVY), listOf(0.25f, 0.50f, 0.25f), FlagBadge.EmblemDisc(WHITE, WHITE, WHITE))),
        WorldFlagEntry("CM", "Cameroon", "Kamerun", FlagSpec.VStripes(listOf(GREEN, RED, GOLD), badge = FlagBadge.Star(GOLD))),
        WorldFlagEntry("CA", "Canada", "Kanada", FlagSpec.VStripes(listOf(RED, WHITE, RED), listOf(0.25f, 0.50f, 0.25f), FlagBadge.CedarOrLeaf(RED, isMaple = true))),
        WorldFlagEntry("CF", "Central African Republic", "Republik Afrika Tengah", FlagSpec.Special("CF")),
        WorldFlagEntry("TD", "Chad", "Chad", FlagSpec.VStripes(listOf(NAVY, GOLD, RED))),
        WorldFlagEntry("CL", "Chile", "Chili", FlagSpec.Canton(listOf(WHITE, RED), BLUE, 0.36f, 0.50f, "SINGLE_STAR")),
        WorldFlagEntry("CN", "China", "Tiongkok", FlagSpec.Canton(listOf(RED), RED, 0.42f, 0.52f, "CN")),
        WorldFlagEntry("CO", "Colombia", "Kolombia", FlagSpec.HStripes(listOf(GOLD, BLUE, RED), listOf(0.50f, 0.25f, 0.25f))),
        WorldFlagEntry("KM", "Comoros", "Komoro", FlagSpec.LeftTriangle(listOf(GOLD, WHITE, RED, BLUE), GREEN, FlagBadge.CrescentStar(WHITE))),
        WorldFlagEntry("CG", "Congo", "Kongo", FlagSpec.Diagonal(GREEN, RED, GOLD, ascending = true)),
        WorldFlagEntry("CD", "DR Congo", "RD Kongo", FlagSpec.Diagonal(SKY, SKY, RED, GOLD, FlagBadge.Star(GOLD, offsetX = -0.32f, offsetY = -0.25f))),
        WorldFlagEntry("CR", "Costa Rica", "Kosta Rika", FlagSpec.HStripes(listOf(NAVY, WHITE, RED, WHITE, NAVY), listOf(0.16f, 0.16f, 0.36f, 0.16f, 0.16f))),
        WorldFlagEntry("CI", "Côte d'Ivoire", "Pantai Gading", FlagSpec.VStripes(listOf(ORANGE, WHITE, GREEN))),
        WorldFlagEntry("HR", "Croatia", "Kroasia", FlagSpec.HStripes(listOf(RED, WHITE, BLUE), badge = FlagBadge.EmblemDisc(RED, WHITE, BLUE))),
        WorldFlagEntry("CU", "Cuba", "Kuba", FlagSpec.LeftTriangle(listOf(BLUE, WHITE, BLUE, WHITE, BLUE), RED, FlagBadge.Star(WHITE))),
        WorldFlagEntry("CY", "Cyprus", "Siprus", FlagSpec.Solid(WHITE, FlagBadge.EmblemDisc(ORANGE, ORANGE, DARK_GREEN))),
        WorldFlagEntry("CZ", "Czechia", "Ceko", FlagSpec.LeftTriangle(listOf(WHITE, RED), NAVY)),
        WorldFlagEntry("DK", "Denmark", "Denmark", FlagSpec.NordicCross(RED, WHITE)),
        WorldFlagEntry("DJ", "Djibouti", "Jibuti", FlagSpec.LeftTriangle(listOf(SKY, GREEN), WHITE, FlagBadge.Star(RED))),
        WorldFlagEntry("DM", "Dominica", "Dominika", FlagSpec.CenterCross(DARK_GREEN, GOLD, WHITE, cornerCrossColor = RED)),
        WorldFlagEntry("DO", "Dominican Republic", "Republik Dominika", FlagSpec.Special("DO")),
        WorldFlagEntry("EC", "Ecuador", "Ekuador", FlagSpec.HStripes(listOf(GOLD, BLUE, RED), listOf(0.50f, 0.25f, 0.25f), FlagBadge.EmblemDisc(GOLD, BLUE, RED))),
        WorldFlagEntry("EG", "Egypt", "Mesir", FlagSpec.HStripes(listOf(RED, WHITE, BLACK), badge = FlagBadge.EmblemDisc(GOLD, GOLD, WHITE))),
        WorldFlagEntry("SV", "El Salvador", "El Salvador", FlagSpec.HStripes(listOf(BLUE, WHITE, BLUE), badge = FlagBadge.EmblemDisc(GOLD, SKY, DARK_GREEN))),
        WorldFlagEntry("GQ", "Equatorial Guinea", "Guinea Khatulistiwa", FlagSpec.LeftTriangle(listOf(GREEN, WHITE, RED), BLUE, FlagBadge.EmblemDisc(WHITE, GREEN, GOLD))),
        WorldFlagEntry("ER", "Eritrea", "Eritrea", FlagSpec.LeftTriangle(listOf(GREEN, SKY), RED, FlagBadge.EmblemDisc(GOLD, RED, GOLD), triWidthFraction = 0.72f)),
        WorldFlagEntry("EE", "Estonia", "Estonia", FlagSpec.HStripes(listOf(BLUE, BLACK, WHITE))),
        WorldFlagEntry("SZ", "Eswatini", "Eswatini", FlagSpec.HStripes(listOf(BLUE, GOLD, RED, GOLD, BLUE), listOf(0.20f, 0.08f, 0.44f, 0.08f, 0.20f), FlagBadge.EmblemDisc(BLACK, WHITE, BLACK))),
        WorldFlagEntry("ET", "Ethiopia", "Etiopia", FlagSpec.HStripes(listOf(GREEN, GOLD, RED), badge = FlagBadge.EmblemDisc(BLUE, GOLD, BLUE))),
        WorldFlagEntry("FJ", "Fiji", "Fiji", FlagSpec.Canton(listOf(SKY), NAVY, 0.46f, 0.50f, "UK_BADGE")),
        WorldFlagEntry("FI", "Finland", "Finlandia", FlagSpec.NordicCross(WHITE, NAVY)),
        WorldFlagEntry("FR", "France", "Prancis", FlagSpec.VStripes(listOf(NAVY, WHITE, RED))),
        WorldFlagEntry("GA", "Gabon", "Gabon", FlagSpec.HStripes(listOf(GREEN, GOLD, BLUE))),
        WorldFlagEntry("GM", "Gambia", "Gambia", FlagSpec.HStripes(listOf(RED, WHITE, NAVY, WHITE, GREEN), listOf(0.32f, 0.06f, 0.24f, 0.06f, 0.32f))),
        WorldFlagEntry("GE", "Georgia", "Georgia", FlagSpec.CenterCross(WHITE, RED, cornerCrossColor = RED)),
        WorldFlagEntry("DE", "Germany", "Jerman", FlagSpec.HStripes(listOf(BLACK, RED, GOLD))),
        WorldFlagEntry("GH", "Ghana", "Ghana", FlagSpec.HStripes(listOf(RED, GOLD, GREEN), badge = FlagBadge.Star(BLACK))),
        WorldFlagEntry("GR", "Greece", "Yunani", FlagSpec.Canton(listOf(BLUE, WHITE, BLUE, WHITE, BLUE, WHITE, BLUE, WHITE, BLUE), BLUE, 0.38f, 0.55f, "WHITE_CROSS")),
        WorldFlagEntry("GD", "Grenada", "Grenada", FlagSpec.Special("GD")),
        WorldFlagEntry("GT", "Guatemala", "Guatemala", FlagSpec.VStripes(listOf(SKY, WHITE, SKY), badge = FlagBadge.EmblemDisc(GREEN, GOLD, RED))),
        WorldFlagEntry("GN", "Guinea", "Guinea", FlagSpec.VStripes(listOf(RED, GOLD, GREEN))),
        WorldFlagEntry("GW", "Guinea-Bissau", "Guinea-Bissau", FlagSpec.Canton(listOf(GOLD, GREEN), RED, 0.38f, 1.0f, "BLACK_STAR")),
        WorldFlagEntry("GY", "Guyana", "Guyana", FlagSpec.LeftTriangle(listOf(GREEN), RED, triWidthFraction = 0.56f)),
        WorldFlagEntry("HT", "Haiti", "Haiti", FlagSpec.HStripes(listOf(NAVY, RED), badge = FlagBadge.EmblemDisc(WHITE, GREEN, RED))),
        WorldFlagEntry("HN", "Honduras", "Honduras", FlagSpec.HStripes(listOf(SKY, WHITE, SKY), badge = FlagBadge.MultiStars(SKY, 5))),
        WorldFlagEntry("HK", "Hong Kong", "Hong Kong", FlagSpec.Solid(RED, FlagBadge.Star(WHITE, 5, 0.28f))),
        WorldFlagEntry("HU", "Hungary", "Hungaria", FlagSpec.HStripes(listOf(RED, WHITE, DARK_GREEN))),
        WorldFlagEntry("IS", "Iceland", "Islandia", FlagSpec.NordicCross(BLUE, WHITE, RED)),
        WorldFlagEntry("IN", "India", "India", FlagSpec.HStripes(listOf(ORANGE, WHITE, DARK_GREEN), badge = FlagBadge.Circle(NAVY, 0.16f, ringColor = NAVY))),
        WorldFlagEntry("IR", "Iran", "Iran", FlagSpec.HStripes(listOf(GREEN, WHITE, RED), badge = FlagBadge.EmblemDisc(RED, WHITE, RED))),
        WorldFlagEntry("IQ", "Iraq", "Irak", FlagSpec.HStripes(listOf(RED, WHITE, BLACK), badge = FlagBadge.MultiStars(GREEN, 3))),
        WorldFlagEntry("IE", "Ireland", "Irlandia", FlagSpec.VStripes(listOf(GREEN, WHITE, ORANGE))),
        WorldFlagEntry("IL", "Israel", "Israel", FlagSpec.HStripes(listOf(WHITE, BLUE, WHITE, BLUE, WHITE), listOf(0.14f, 0.16f, 0.40f, 0.16f, 0.14f), FlagBadge.StarOfDavid(BLUE))),
        WorldFlagEntry("IT", "Italy", "Italia", FlagSpec.VStripes(listOf(GREEN, WHITE, RED))),
        WorldFlagEntry("JM", "Jamaica", "Jamaika", FlagSpec.Saltire(BLACK, GOLD, altSideColor = GREEN)),
        WorldFlagEntry("JP", "Japan", "Jepang", FlagSpec.Solid(WHITE, FlagBadge.Circle(CRIMSON, 0.30f))),
        WorldFlagEntry("JO", "Jordan", "Yordania", FlagSpec.LeftTriangle(listOf(BLACK, WHITE, GREEN), RED, FlagBadge.Star(WHITE, 7, 0.12f))),
        WorldFlagEntry("KZ", "Kazakhstan", "Kazakhstan", FlagSpec.Solid(SKY, FlagBadge.SunRays(GOLD, 16, 0.24f))),
        WorldFlagEntry("KE", "Kenya", "Kenya", FlagSpec.HStripes(listOf(BLACK, WHITE, RED, WHITE, DARK_GREEN), listOf(0.28f, 0.06f, 0.32f, 0.06f, 0.28f), FlagBadge.EmblemDisc(RED, BLACK, WHITE))),
        WorldFlagEntry("KI", "Kiribati", "Kiribati", FlagSpec.HStripes(listOf(RED, WHITE, BLUE, WHITE, BLUE), listOf(0.50f, 0.12f, 0.13f, 0.12f, 0.13f), FlagBadge.SunRays(GOLD, 12, 0.20f))),
        WorldFlagEntry("KP", "North Korea", "Korea Utara", FlagSpec.HStripes(listOf(BLUE, WHITE, RED, WHITE, BLUE), listOf(0.18f, 0.05f, 0.54f, 0.05f, 0.18f), FlagBadge.Circle(WHITE, 0.22f, -0.15f))),
        WorldFlagEntry("KR", "South Korea", "Korea Selatan", FlagSpec.Special("KR")),
        WorldFlagEntry("KW", "Kuwait", "Kuwait", FlagSpec.Special("KW")),
        WorldFlagEntry("KG", "Kyrgyzstan", "Kirgizstan", FlagSpec.Solid(RED, FlagBadge.SunRays(GOLD, 16, 0.24f))),
        WorldFlagEntry("LA", "Laos", "Laos", FlagSpec.HStripes(listOf(RED, NAVY, RED), listOf(0.25f, 0.50f, 0.25f), FlagBadge.Circle(WHITE, 0.22f))),
        WorldFlagEntry("LV", "Latvia", "Latvia", FlagSpec.HStripes(listOf(MAROON, WHITE, MAROON), listOf(0.40f, 0.20f, 0.40f))),
        WorldFlagEntry("LB", "Lebanon", "Lebanon", FlagSpec.HStripes(listOf(RED, WHITE, RED), listOf(0.25f, 0.50f, 0.25f), FlagBadge.CedarOrLeaf(GREEN))),
        WorldFlagEntry("LS", "Lesotho", "Lesotho", FlagSpec.HStripes(listOf(NAVY, WHITE, GREEN), badge = FlagBadge.EmblemDisc(BLACK, BLACK, WHITE))),
        WorldFlagEntry("LR", "Liberia", "Liberia", FlagSpec.Canton(listOf(RED, WHITE, RED, WHITE, RED, WHITE, RED, WHITE, RED, WHITE, RED), NAVY, 0.40f, 0.46f, "SINGLE_STAR")),
        WorldFlagEntry("LY", "Libya", "Libya", FlagSpec.HStripes(listOf(RED, BLACK, GREEN), listOf(0.25f, 0.50f, 0.25f), FlagBadge.CrescentStar(WHITE))),
        WorldFlagEntry("LI", "Liechtenstein", "Liechtenstein", FlagSpec.HStripes(listOf(NAVY, RED), badge = FlagBadge.EmblemDisc(GOLD, GOLD, NAVY))),
        WorldFlagEntry("LT", "Lithuania", "Lituania", FlagSpec.HStripes(listOf(GOLD, DARK_GREEN, RED))),
        WorldFlagEntry("LU", "Luxembourg", "Luksemburg", FlagSpec.HStripes(listOf(RED, WHITE, SKY))),
        WorldFlagEntry("MG", "Madagascar", "Madagaskar", FlagSpec.Canton(listOf(RED, GREEN), WHITE, 0.34f, 1.0f, "NONE")),
        WorldFlagEntry("MW", "Malawi", "Malawi", FlagSpec.HStripes(listOf(BLACK, RED, DARK_GREEN), badge = FlagBadge.SunRays(RED, 10, 0.17f))),
        WorldFlagEntry("MY", "Malaysia", "Malaysia", FlagSpec.Canton(listOf(RED, WHITE, RED, WHITE, RED, WHITE, RED, WHITE, RED, WHITE, RED, WHITE, RED, WHITE), NAVY, 0.50f, 0.57f, "MY")),
        WorldFlagEntry("MV", "Maldives", "Maladewa", FlagSpec.Special("MV")),
        WorldFlagEntry("ML", "Mali", "Mali", FlagSpec.VStripes(listOf(GREEN, GOLD, RED))),
        WorldFlagEntry("MT", "Malta", "Malta", FlagSpec.VStripes(listOf(WHITE, RED), badge = FlagBadge.CrossBadge(rgb(180, 186, 194)))),
        WorldFlagEntry("MH", "Marshall Islands", "Kepulauan Marshall", FlagSpec.Diagonal(NAVY, WHITE, ORANGE, badge = FlagBadge.SunRays(WHITE, 12, 0.18f))),
        WorldFlagEntry("MR", "Mauritania", "Mauritania", FlagSpec.HStripes(listOf(RED, DARK_GREEN, RED), listOf(0.20f, 0.60f, 0.20f), FlagBadge.CrescentStar(GOLD, tiltDeg = 90f))),
        WorldFlagEntry("MU", "Mauritius", "Mauritius", FlagSpec.HStripes(listOf(RED, NAVY, GOLD, GREEN))),
        WorldFlagEntry("MX", "Mexico", "Meksiko", FlagSpec.VStripes(listOf(DARK_GREEN, WHITE, RED), badge = FlagBadge.EmblemDisc(rgb(122, 74, 42), GOLD, DARK_GREEN))),
        WorldFlagEntry("FM", "Micronesia", "Mikronesia", FlagSpec.Solid(SKY, FlagBadge.MultiStars(WHITE, 4))),
        WorldFlagEntry("MD", "Moldova", "Moldova", FlagSpec.VStripes(listOf(BLUE, GOLD, RED), badge = FlagBadge.EmblemDisc(rgb(138, 86, 38), GOLD, RED))),
        WorldFlagEntry("MC", "Monaco", "Monako", FlagSpec.HStripes(listOf(CRIMSON, WHITE))),
        WorldFlagEntry("MN", "Mongolia", "Mongolia", FlagSpec.VStripes(listOf(RED, BLUE, RED), badge = FlagBadge.EmblemDisc(GOLD, RED, GOLD))),
        WorldFlagEntry("ME", "Montenegro", "Montenegro", FlagSpec.Special("ME")),
        WorldFlagEntry("MA", "Morocco", "Maroko", FlagSpec.Solid(CRIMSON, FlagBadge.Star(DARK_GREEN, 5, 0.28f))),
        WorldFlagEntry("MZ", "Mozambique", "Mozambik", FlagSpec.LeftTriangle(listOf(DARK_GREEN, BLACK, GOLD), RED, FlagBadge.Star(GOLD))),
        WorldFlagEntry("MM", "Myanmar", "Myanmar", FlagSpec.HStripes(listOf(GOLD, GREEN, RED), badge = FlagBadge.Star(WHITE, 5, 0.30f))),
        WorldFlagEntry("NA", "Namibia", "Namibia", FlagSpec.Diagonal(BLUE, DARK_GREEN, RED, WHITE, FlagBadge.SunRays(GOLD, 12, 0.14f))),
        WorldFlagEntry("NR", "Nauru", "Nauru", FlagSpec.HStripes(listOf(NAVY, GOLD, NAVY), listOf(0.45f, 0.10f, 0.45f), FlagBadge.Star(WHITE, 12, 0.18f, -0.25f, 0.24f))),
        WorldFlagEntry("NP", "Nepal", "Nepal", FlagSpec.Special("NP")),
        WorldFlagEntry("NL", "Netherlands", "Belanda", FlagSpec.HStripes(listOf(CRIMSON, WHITE, NAVY))),
        WorldFlagEntry("NZ", "New Zealand", "Selandia Baru", FlagSpec.Canton(listOf(NAVY), NAVY, 0.48f, 0.52f, "NZ")),
        WorldFlagEntry("NI", "Nicaragua", "Nikaragua", FlagSpec.HStripes(listOf(BLUE, WHITE, BLUE), badge = FlagBadge.EmblemDisc(GOLD, SKY, GREEN))),
        WorldFlagEntry("NE", "Niger", "Niger", FlagSpec.HStripes(listOf(ORANGE, WHITE, LIGHT_GREEN), badge = FlagBadge.Circle(ORANGE, 0.16f))),
        WorldFlagEntry("NG", "Nigeria", "Nigeria", FlagSpec.VStripes(listOf(DARK_GREEN, WHITE, DARK_GREEN))),
        WorldFlagEntry("MK", "North Macedonia", "Makedonia Utara", FlagSpec.Special("MK")),
        WorldFlagEntry("NO", "Norway", "Norwegia", FlagSpec.NordicCross(RED, WHITE, NAVY)),
        WorldFlagEntry("OM", "Oman", "Oman", FlagSpec.Canton(listOf(WHITE, RED, DARK_GREEN), RED, 0.28f, 1.0f, "OMAN")),
        WorldFlagEntry("PK", "Pakistan", "Pakistan", FlagSpec.Canton(listOf(DARK_GREEN), WHITE, 0.26f, 1.0f, "PK")),
        WorldFlagEntry("PW", "Palau", "Palau", FlagSpec.Solid(SKY, FlagBadge.Circle(GOLD, 0.28f, -0.07f))),
        WorldFlagEntry("PS", "Palestine", "Palestina", FlagSpec.LeftTriangle(listOf(BLACK, WHITE, DARK_GREEN), RED)),
        WorldFlagEntry("PA", "Panama", "Panama", FlagSpec.Special("PA")),
        WorldFlagEntry("PG", "Papua New Guinea", "Papua Nugini", FlagSpec.Diagonal(RED, BLACK, RED, badge = FlagBadge.MultiStars(WHITE, 5))),
        WorldFlagEntry("PY", "Paraguay", "Paraguay", FlagSpec.HStripes(listOf(RED, WHITE, BLUE), badge = FlagBadge.EmblemDisc(GOLD, NAVY, RED))),
        WorldFlagEntry("PE", "Peru", "Peru", FlagSpec.VStripes(listOf(RED, WHITE, RED))),
        WorldFlagEntry("PH", "Philippines", "Filipina", FlagSpec.LeftTriangle(listOf(BLUE, RED), WHITE, FlagBadge.SunRays(GOLD, 8, 0.18f))),
        WorldFlagEntry("PL", "Poland", "Polandia", FlagSpec.HStripes(listOf(WHITE, RED))),
        WorldFlagEntry("PT", "Portugal", "Portugal", FlagSpec.VStripes(listOf(DARK_GREEN, RED), listOf(0.40f, 0.60f), FlagBadge.EmblemDisc(GOLD, WHITE, BLUE))),
        WorldFlagEntry("QA", "Qatar", "Qatar", FlagSpec.Special("QA")),
        WorldFlagEntry("RO", "Romania", "Rumania", FlagSpec.VStripes(listOf(NAVY, GOLD, RED))),
        WorldFlagEntry("RU", "Russia", "Rusia", FlagSpec.HStripes(listOf(WHITE, BLUE, RED))),
        WorldFlagEntry("RW", "Rwanda", "Rwanda", FlagSpec.HStripes(listOf(SKY, GOLD, DARK_GREEN), listOf(0.50f, 0.25f, 0.25f), FlagBadge.SunRays(GOLD, 12, 0.14f))),
        WorldFlagEntry("KN", "Saint Kitts and Nevis", "Saint Kitts & Nevis", FlagSpec.Diagonal(GREEN, RED, BLACK, GOLD, FlagBadge.MultiStars(WHITE, 2))),
        WorldFlagEntry("LC", "Saint Lucia", "Saint Lucia", FlagSpec.Solid(SKY, FlagBadge.Diamond(BLACK, GOLD))),
        WorldFlagEntry("VC", "Saint Vincent", "Saint Vincent", FlagSpec.VStripes(listOf(BLUE, GOLD, GREEN), badge = FlagBadge.Diamond(GREEN))),
        WorldFlagEntry("WS", "Samoa", "Samoa", FlagSpec.Canton(listOf(RED), NAVY, 0.46f, 0.50f, "NZ")),
        WorldFlagEntry("SM", "San Marino", "San Marino", FlagSpec.HStripes(listOf(WHITE, SKY), badge = FlagBadge.EmblemDisc(GOLD, SKY, DARK_GREEN))),
        WorldFlagEntry("ST", "São Tomé and Príncipe", "Sao Tome & Principe", FlagSpec.LeftTriangle(listOf(GREEN, GOLD, GREEN), RED, FlagBadge.MultiStars(BLACK, 2))),
        WorldFlagEntry("SA", "Saudi Arabia", "Arab Saudi", FlagSpec.Special("SA")),
        WorldFlagEntry("SN", "Senegal", "Senegal", FlagSpec.VStripes(listOf(GREEN, GOLD, RED), badge = FlagBadge.Star(GREEN))),
        WorldFlagEntry("RS", "Serbia", "Serbia", FlagSpec.HStripes(listOf(RED, NAVY, WHITE), badge = FlagBadge.EmblemDisc(GOLD, RED, WHITE))),
        WorldFlagEntry("SC", "Seychelles", "Seychelles", FlagSpec.Special("SC")),
        WorldFlagEntry("SL", "Sierra Leone", "Sierra Leone", FlagSpec.HStripes(listOf(LIGHT_GREEN, WHITE, BLUE))),
        WorldFlagEntry("SG", "Singapore", "Singapura", FlagSpec.Special("SG")),
        WorldFlagEntry("SK", "Slovakia", "Slovakia", FlagSpec.HStripes(listOf(WHITE, BLUE, RED), badge = FlagBadge.EmblemDisc(RED, WHITE, BLUE))),
        WorldFlagEntry("SI", "Slovenia", "Slovenia", FlagSpec.HStripes(listOf(WHITE, BLUE, RED), badge = FlagBadge.EmblemDisc(BLUE, WHITE, GOLD))),
        WorldFlagEntry("SB", "Solomon Islands", "Kepulauan Solomon", FlagSpec.Diagonal(BLUE, DARK_GREEN, GOLD, badge = FlagBadge.MultiStars(WHITE, 5))),
        WorldFlagEntry("SO", "Somalia", "Somalia", FlagSpec.Solid(SKY, FlagBadge.Star(WHITE, 5, 0.28f))),
        WorldFlagEntry("ZA", "South Africa", "Afrika Selatan", FlagSpec.Special("ZA")),
        WorldFlagEntry("SS", "South Sudan", "Sudan Selatan", FlagSpec.LeftTriangle(listOf(BLACK, RED, DARK_GREEN), BLUE, FlagBadge.Star(GOLD))),
        WorldFlagEntry("ES", "Spain", "Spanyol", FlagSpec.HStripes(listOf(RED, GOLD, RED), listOf(0.25f, 0.50f, 0.25f), FlagBadge.EmblemDisc(GOLD, RED, GOLD))),
        WorldFlagEntry("LK", "Sri Lanka", "Sri Lanka", FlagSpec.Special("LK")),
        WorldFlagEntry("SD", "Sudan", "Sudan", FlagSpec.LeftTriangle(listOf(RED, WHITE, BLACK), DARK_GREEN)),
        WorldFlagEntry("SR", "Suriname", "Suriname", FlagSpec.HStripes(listOf(DARK_GREEN, WHITE, RED, WHITE, DARK_GREEN), listOf(0.20f, 0.10f, 0.40f, 0.10f, 0.20f), FlagBadge.Star(GOLD))),
        WorldFlagEntry("SE", "Sweden", "Swedia", FlagSpec.NordicCross(BLUE, GOLD)),
        WorldFlagEntry("CH", "Switzerland", "Swiss", FlagSpec.CenterCross(RED, WHITE, squareEdges = true)),
        WorldFlagEntry("SY", "Syria", "Suriah", FlagSpec.HStripes(listOf(RED, WHITE, BLACK), badge = FlagBadge.MultiStars(GREEN, 2))),
        WorldFlagEntry("TW", "Taiwan", "Taiwan", FlagSpec.Canton(listOf(RED), NAVY, 0.48f, 0.50f, "TW_SUN")),
        WorldFlagEntry("TJ", "Tajikistan", "Tajikistan", FlagSpec.HStripes(listOf(RED, WHITE, DARK_GREEN), listOf(0.28f, 0.44f, 0.28f), FlagBadge.EmblemDisc(GOLD, GOLD, GOLD))),
        WorldFlagEntry("TZ", "Tanzania", "Tanzania", FlagSpec.Diagonal(LIGHT_GREEN, SKY, BLACK, GOLD)),
        WorldFlagEntry("TH", "Thailand", "Thailand", FlagSpec.HStripes(listOf(CRIMSON, WHITE, NAVY, WHITE, CRIMSON), listOf(0.16f, 0.16f, 0.36f, 0.16f, 0.16f))),
        WorldFlagEntry("TL", "Timor-Leste", "Timor Leste", FlagSpec.LeftTriangle(listOf(RED), BLACK, FlagBadge.Star(WHITE), triWidthFraction = 0.38f)),
        WorldFlagEntry("TG", "Togo", "Togo", FlagSpec.Canton(listOf(DARK_GREEN, GOLD, DARK_GREEN, GOLD, DARK_GREEN), RED, 0.42f, 0.60f, "SINGLE_STAR")),
        WorldFlagEntry("TO", "Tonga", "Tonga", FlagSpec.Canton(listOf(RED), WHITE, 0.44f, 0.52f, "RED_CROSS")),
        WorldFlagEntry("TT", "Trinidad and Tobago", "Trinidad & Tobago", FlagSpec.Diagonal(RED, RED, BLACK, WHITE, ascending = false)),
        WorldFlagEntry("TN", "Tunisia", "Tunisia", FlagSpec.Solid(RED, FlagBadge.Circle(WHITE, 0.28f, ringColor = RED))),
        WorldFlagEntry("TR", "Turkey", "Turki", FlagSpec.Solid(RED, FlagBadge.CrescentStar(WHITE))),
        WorldFlagEntry("TM", "Turkmenistan", "Turkmenistan", FlagSpec.VStripes(listOf(MAROON, DARK_GREEN), listOf(0.22f, 0.78f), FlagBadge.CrescentStar(WHITE))),
        WorldFlagEntry("TV", "Tuvalu", "Tuvalu", FlagSpec.Canton(listOf(SKY), NAVY, 0.48f, 0.52f, "NZ")),
        WorldFlagEntry("UG", "Uganda", "Uganda", FlagSpec.HStripes(listOf(BLACK, GOLD, RED, BLACK, GOLD, RED), badge = FlagBadge.Circle(WHITE, 0.18f, ringColor = RED))),
        WorldFlagEntry("UA", "Ukraine", "Ukraina", FlagSpec.HStripes(listOf(BLUE, GOLD))),
        WorldFlagEntry("AE", "United Arab Emirates", "Uni Emirat Arab", FlagSpec.Special("AE")),
        WorldFlagEntry("GB", "United Kingdom", "Inggris (UK)", FlagSpec.Special("GB")),
        WorldFlagEntry("US", "United States", "Amerika Serikat", FlagSpec.Canton(listOf(RED, WHITE, RED, WHITE, RED, WHITE, RED, WHITE, RED, WHITE, RED, WHITE, RED), NAVY, 0.45f, 0.54f, "US")),
        WorldFlagEntry("UY", "Uruguay", "Uruguay", FlagSpec.Canton(listOf(WHITE, BLUE, WHITE, BLUE, WHITE, BLUE, WHITE, BLUE, WHITE), WHITE, 0.40f, 0.55f, "SUN")),
        WorldFlagEntry("UZ", "Uzbekistan", "Uzbekistan", FlagSpec.HStripes(listOf(SKY, RED, WHITE, RED, GREEN), listOf(0.32f, 0.03f, 0.30f, 0.03f, 0.32f), FlagBadge.CrescentStar(WHITE, offsetX = -0.25f))),
        WorldFlagEntry("VU", "Vanuatu", "Vanuatu", FlagSpec.LeftTriangle(listOf(RED, DARK_GREEN), BLACK, FlagBadge.Circle(GOLD, 0.16f))),
        WorldFlagEntry("VA", "Vatican City", "Vatikan", FlagSpec.VStripes(listOf(GOLD, WHITE), badge = FlagBadge.EmblemDisc(GOLD, WHITE, GOLD))),
        WorldFlagEntry("VE", "Venezuela", "Venezuela", FlagSpec.HStripes(listOf(GOLD, BLUE, RED), badge = FlagBadge.MultiStars(WHITE, 5))),
        WorldFlagEntry("VN", "Vietnam", "Vietnam", FlagSpec.Solid(RED, FlagBadge.Star(GOLD, 5, 0.30f))),
        WorldFlagEntry("YE", "Yemen", "Yaman", FlagSpec.HStripes(listOf(RED, WHITE, BLACK))),
        WorldFlagEntry("ZM", "Zambia", "Zambia", FlagSpec.Special("ZM")),
        WorldFlagEntry("ZW", "Zimbabwe", "Zimbabwe", FlagSpec.LeftTriangle(listOf(DARK_GREEN, GOLD, RED, BLACK, RED, GOLD, DARK_GREEN), WHITE, FlagBadge.Star(GOLD))),
    )

    private fun badgeColorOrNull(c: Int): Int? = c

    private val byIso: Map<String, WorldFlagEntry> = ALL_FLAGS.associateBy { it.iso.uppercase() }

    fun findByIso(iso: String?): WorldFlagEntry =
        byIso[iso?.uppercase()] ?: ALL_FLAGS.first()

    fun drawFlagByIso(canvas: Canvas, iso: String?, radius: Float) {
        val entry = findByIso(iso)
        val w = radius * 1.72f
        val h = radius * 1.16f
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)
        val corner = radius * 0.16f

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE
            setShadowLayer(max(3f, radius * 0.08f), 0f, radius * 0.04f, Color.argb(110, 0, 0, 0))
        }
        val outer = RectF(
            rect.left - radius * 0.06f,
            rect.top - radius * 0.06f,
            rect.right + radius * 0.06f,
            rect.bottom + radius * 0.06f,
        )
        canvas.drawRoundRect(outer, corner + radius * 0.04f, corner + radius * 0.04f, borderPaint)

        val clipPath = Path().apply {
            addRoundRect(rect, corner, corner, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        renderFlagSpec(canvas, rect, w, h, entry.spec)

        // Subtle satin sticker sheen
        val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                intArrayOf(Color.argb(42, 255, 255, 255), Color.TRANSPARENT, Color.argb(30, 0, 0, 0)),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(rect, shine)
        canvas.restore()
    }

    private fun renderFlagSpec(canvas: Canvas, rect: RectF, w: Float, h: Float, spec: FlagSpec) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (spec) {
            is FlagSpec.Solid -> {
                p.color = spec.bg
                canvas.drawRect(rect, p)
                spec.badge?.let { drawBadge(canvas, w, h, it) }
            }

            is FlagSpec.HStripes -> {
                val weights = spec.weights ?: List(spec.colors.size) { 1f / spec.colors.size }
                val total = weights.sum().coerceAtLeast(0.01f)
                var y = rect.top
                spec.colors.forEachIndexed { i, col ->
                    val sh = h * (weights[i] / total)
                    p.color = col
                    canvas.drawRect(rect.left, y, rect.right, y + sh + 0.5f, p)
                    y += sh
                }
                spec.badge?.let { drawBadge(canvas, w, h, it) }
            }

            is FlagSpec.VStripes -> {
                val weights = spec.weights ?: List(spec.colors.size) { 1f / spec.colors.size }
                val total = weights.sum().coerceAtLeast(0.01f)
                var x = rect.left
                spec.colors.forEachIndexed { i, col ->
                    val sw = w * (weights[i] / total)
                    p.color = col
                    canvas.drawRect(x, rect.top, x + sw + 0.5f, rect.bottom, p)
                    x += sw
                }
                spec.badge?.let { drawBadge(canvas, w, h, it) }
            }

            is FlagSpec.LeftTriangle -> {
                val stripeH = h / spec.stripes.size
                spec.stripes.forEachIndexed { i, col ->
                    p.color = col
                    canvas.drawRect(rect.left, rect.top + i * stripeH, rect.right, rect.top + (i + 1) * stripeH + 0.5f, p)
                }
                p.color = spec.triangleColor
                canvas.drawPath(Path().apply {
                    moveTo(rect.left, rect.top)
                    lineTo(rect.left + w * spec.triWidthFraction, 0f)
                    lineTo(rect.left, rect.bottom)
                    close()
                }, p)
                spec.badge?.let {
                    canvas.save()
                    canvas.translate(rect.left + w * (spec.triWidthFraction * 0.36f), 0f)
                    drawBadge(canvas, w * 0.72f, h * 0.72f, it)
                    canvas.restore()
                }
            }

            is FlagSpec.NordicCross -> {
                p.color = spec.bg
                canvas.drawRect(rect, p)
                val cx = rect.left + w * 0.36f
                p.color = spec.crossColor
                canvas.drawRect(cx - h * 0.13f, rect.top, cx + h * 0.13f, rect.bottom, p)
                canvas.drawRect(rect.left, -h * 0.13f, rect.right, h * 0.13f, p)
                if (spec.innerCrossColor != null) {
                    p.color = spec.innerCrossColor
                    canvas.drawRect(cx - h * 0.065f, rect.top, cx + h * 0.065f, rect.bottom, p)
                    canvas.drawRect(rect.left, -h * 0.065f, rect.right, h * 0.065f, p)
                }
            }

            is FlagSpec.CenterCross -> {
                p.color = spec.bg
                canvas.drawRect(rect, p)
                p.color = spec.crossColor
                if (spec.squareEdges) {
                    canvas.drawRect(-h * 0.10f, -h * 0.32f, h * 0.10f, h * 0.32f, p)
                    canvas.drawRect(-h * 0.32f, -h * 0.10f, h * 0.32f, h * 0.10f, p)
                } else {
                    canvas.drawRect(-h * 0.11f, rect.top, h * 0.11f, rect.bottom, p)
                    canvas.drawRect(rect.left, -h * 0.11f, rect.right, h * 0.11f, p)
                }
                if (spec.innerCrossColor != null) {
                    p.color = spec.innerCrossColor
                    canvas.drawRect(-h * 0.055f, rect.top, h * 0.055f, rect.bottom, p)
                    canvas.drawRect(rect.left, -h * 0.055f, rect.right, h * 0.055f, p)
                }
                if (spec.cornerCrossColor != null) {
                    p.color = spec.cornerCrossColor
                    val cs = h * 0.11f
                    val ct = h * 0.036f
                    listOf(-w * 0.28f to -h * 0.28f, w * 0.28f to -h * 0.28f, -w * 0.28f to h * 0.28f, w * 0.28f to h * 0.28f).forEach { (qx, qy) ->
                        canvas.drawRect(qx - ct, qy - cs, qx + ct, qy + cs, p)
                        canvas.drawRect(qx - cs, qy - ct, qx + cs, qy + ct, p)
                    }
                }
            }

            is FlagSpec.Canton -> {
                val sh = h / spec.stripes.size
                spec.stripes.forEachIndexed { i, col ->
                    p.color = col
                    canvas.drawRect(rect.left, rect.top + i * sh, rect.right, rect.top + (i + 1) * sh + 0.5f, p)
                }
                val cw = w * spec.cantonWidthFrac
                val ch = h * spec.cantonHeightFrac
                val cRect = RectF(rect.left, rect.top, rect.left + cw, rect.top + ch)
                p.color = spec.cantonColor
                canvas.drawRect(cRect, p)
                drawCantonEmblem(canvas, rect, cRect, w, h, spec.emblem)
            }

            is FlagSpec.Diagonal -> {
                p.color = spec.topLeftColor
                canvas.drawRect(rect, p)
                p.color = spec.bottomRightColor
                val tri = Path().apply {
                    if (spec.ascending) {
                        moveTo(rect.right, rect.top)
                        lineTo(rect.right, rect.bottom)
                        lineTo(rect.left, rect.bottom)
                    } else {
                        moveTo(rect.left, rect.bottom)
                        lineTo(rect.right, rect.bottom)
                        lineTo(rect.right, rect.top)
                    }
                    close()
                }
                canvas.drawPath(tri, p)
                val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.SQUARE
                }
                val sx = rect.left
                val sy = if (spec.ascending) rect.bottom else rect.top
                val ex = rect.right
                val ey = if (spec.ascending) rect.top else rect.bottom
                if (spec.borderColor != null) {
                    lineP.color = spec.borderColor
                    lineP.strokeWidth = h * 0.30f
                    canvas.drawLine(sx, sy, ex, ey, lineP)
                }
                lineP.color = spec.bandColor
                lineP.strokeWidth = h * 0.21f
                canvas.drawLine(sx, sy, ex, ey, lineP)
                spec.badge?.let { drawBadge(canvas, w, h, it) }
            }

            is FlagSpec.Saltire -> {
                p.color = spec.bg
                canvas.drawRect(rect, p)
                if (spec.altSideColor != null) {
                    p.color = spec.altSideColor
                    canvas.drawPath(Path().apply {
                        moveTo(rect.left, rect.top); lineTo(0f, 0f); lineTo(rect.left, rect.bottom); close()
                    }, p)
                    canvas.drawPath(Path().apply {
                        moveTo(rect.right, rect.top); lineTo(0f, 0f); lineTo(rect.right, rect.bottom); close()
                    }, p)
                }
                val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = spec.crossColor
                    strokeWidth = h * 0.17f
                }
                canvas.drawLine(rect.left, rect.top, rect.right, rect.bottom, sp)
                canvas.drawLine(rect.right, rect.top, rect.left, rect.bottom, sp)
                if (spec.innerCrossColor != null) {
                    sp.color = spec.innerCrossColor
                    sp.strokeWidth = h * 0.08f
                    canvas.drawLine(rect.left, rect.top, rect.right, rect.bottom, sp)
                    canvas.drawLine(rect.right, rect.top, rect.left, rect.bottom, sp)
                }
                spec.badge?.let { drawBadge(canvas, w, h, it) }
            }

            is FlagSpec.Special -> drawSpecialFlag(canvas, rect, w, h, spec.code)
        }
    }

    private fun drawCantonEmblem(
        canvas: Canvas,
        fullRect: RectF,
        cRect: RectF,
        w: Float,
        h: Float,
        emblem: String,
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = cRect.centerX()
        val cy = cRect.centerY()
        when (emblem) {
            "US" -> {
                p.color = WHITE
                for (r in 0 until 4) {
                    for (c in 0 until 5) {
                        val sx = cRect.left + cRect.width() * (0.12f + c * 0.19f)
                        val sy = cRect.top + cRect.height() * (0.16f + r * 0.22f)
                        canvas.drawCircle(sx, sy, h * 0.022f, p)
                    }
                }
            }
            "AU", "NZ" -> {
                drawUnionJackInto(canvas, cRect)
                val starColor = if (emblem == "AU") WHITE else RED
                StickerCatalog.drawStarPolygon(canvas, fullRect.right - w * 0.25f, -h * 0.18f, h * 0.065f, h * 0.028f, 5, starColor)
                StickerCatalog.drawStarPolygon(canvas, fullRect.right - w * 0.14f, 0f, h * 0.065f, h * 0.028f, 5, starColor)
                StickerCatalog.drawStarPolygon(canvas, fullRect.right - w * 0.36f, 0.04f * h, h * 0.065f, h * 0.028f, 5, starColor)
                StickerCatalog.drawStarPolygon(canvas, fullRect.right - w * 0.25f, h * 0.26f, h * 0.075f, h * 0.032f, 5, starColor)
            }
            "UK_BADGE" -> {
                drawUnionJackInto(canvas, cRect)
                p.color = WHITE
                canvas.drawRoundRect(RectF(fullRect.right - w * 0.32f, -h * 0.18f, fullRect.right - w * 0.14f, h * 0.20f), h * 0.04f, h * 0.04f, p)
            }
            "MY" -> {
                p.color = GOLD
                canvas.drawCircle(cx - cRect.width() * 0.08f, cy, h * 0.16f, p)
                p.color = NAVY
                canvas.drawCircle(cx - cRect.width() * 0.02f, cy, h * 0.135f, p)
                StickerCatalog.drawStarPolygon(canvas, cx + cRect.width() * 0.16f, cy, h * 0.10f, h * 0.045f, 12, GOLD)
            }
            "CN" -> {
                StickerCatalog.drawStarPolygon(canvas, cRect.left + cRect.width() * 0.28f, cy - cRect.height() * 0.05f, h * 0.14f, h * 0.055f, 5, GOLD)
                listOf(0.55f to 0.20f, 0.66f to 0.36f, 0.66f to 0.56f, 0.55f to 0.72f).forEach { (rx, ry) ->
                    StickerCatalog.drawStarPolygon(canvas, cRect.left + cRect.width() * rx, cRect.top + cRect.height() * ry, h * 0.05f, h * 0.022f, 5, GOLD)
                }
            }
            "SINGLE_STAR" -> StickerCatalog.drawStarPolygon(canvas, cx, cy, min(cRect.width(), cRect.height()) * 0.28f, min(cRect.width(), cRect.height()) * 0.12f, 5, WHITE)
            "BLACK_STAR" -> StickerCatalog.drawStarPolygon(canvas, cx, cy, h * 0.16f, h * 0.068f, 5, BLACK)
            "WHITE_CROSS" -> {
                p.color = WHITE
                canvas.drawRect(cx - h * 0.06f, cRect.top, cx + h * 0.06f, cRect.bottom, p)
                canvas.drawRect(cRect.left, cy - h * 0.06f, cRect.right, cy + h * 0.06f, p)
            }
            "RED_CROSS" -> {
                p.color = RED
                canvas.drawRect(cx - h * 0.065f, cRect.top + h * 0.08f, cx + h * 0.065f, cRect.bottom - h * 0.08f, p)
                canvas.drawRect(cRect.left + h * 0.08f, cy - h * 0.065f, cRect.right - h * 0.08f, cy + h * 0.065f, p)
            }
            "PK" -> {
                val gcX = fullRect.left + w * 0.63f
                p.color = WHITE
                canvas.drawCircle(gcX, 0f, h * 0.24f, p)
                p.color = DARK_GREEN
                canvas.drawCircle(gcX + h * 0.07f, -h * 0.04f, h * 0.20f, p)
                StickerCatalog.drawStarPolygon(canvas, gcX + h * 0.12f, -h * 0.08f, h * 0.09f, h * 0.036f, 5, WHITE)
            }
            "SUN", "TW_SUN" -> {
                val col = if (emblem == "SUN") GOLD else WHITE
                StickerCatalog.drawStarPolygon(canvas, cx, cy, h * 0.17f, h * 0.085f, 12, col)
                p.color = if (emblem == "SUN") GOLD else NAVY
                canvas.drawCircle(cx, cy, h * 0.095f, p)
                if (emblem == "TW_SUN") {
                    p.color = WHITE
                    canvas.drawCircle(cx, cy, h * 0.075f, p)
                }
            }
            "OMAN" -> {
                p.color = WHITE
                canvas.drawCircle(cx, -h * 0.26f, h * 0.10f, p)
            }
        }
    }

    private fun drawUnionJackInto(canvas: Canvas, rect: RectF) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val h = rect.height()
        p.color = NAVY
        canvas.drawRect(rect, p)
        val dw = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; strokeWidth = h * 0.19f }
        canvas.drawLine(rect.left, rect.top, rect.right, rect.bottom, dw)
        canvas.drawLine(rect.right, rect.top, rect.left, rect.bottom, dw)
        val dr = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CRIMSON; strokeWidth = h * 0.085f }
        canvas.drawLine(rect.left, rect.top, rect.right, rect.bottom, dr)
        canvas.drawLine(rect.right, rect.top, rect.left, rect.bottom, dr)
        p.color = WHITE
        canvas.drawRect(rect.left, rect.centerY() - h * 0.16f, rect.right, rect.centerY() + h * 0.16f, p)
        canvas.drawRect(rect.centerX() - rect.width() * 0.10f, rect.top, rect.centerX() + rect.width() * 0.10f, rect.bottom, p)
        p.color = CRIMSON
        canvas.drawRect(rect.left, rect.centerY() - h * 0.095f, rect.right, rect.centerY() + h * 0.095f, p)
        canvas.drawRect(rect.centerX() - rect.width() * 0.06f, rect.top, rect.centerX() + rect.width() * 0.06f, rect.bottom, p)
    }

    private fun drawSpecialFlag(canvas: Canvas, rect: RectF, w: Float, h: Float, code: String) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (code) {
            "GB" -> drawUnionJackInto(canvas, rect)
            "BR" -> {
                p.color = GREEN
                canvas.drawRect(rect, p)
                p.color = GOLD
                canvas.drawPath(Path().apply {
                    moveTo(0f, rect.top + h * 0.13f); lineTo(rect.right - w * 0.12f, 0f)
                    lineTo(0f, rect.bottom - h * 0.13f); lineTo(rect.left + w * 0.12f, 0f); close()
                }, p)
                p.color = NAVY
                canvas.drawCircle(0f, 0f, h * 0.22f, p)
                val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; style = Paint.Style.STROKE; strokeWidth = h * 0.042f }
                canvas.drawArc(RectF(-h * 0.24f, -h * 0.10f, h * 0.24f, h * 0.22f), 205f, 130f, false, arc)
            }
            "KR" -> {
                p.color = WHITE; canvas.drawRect(rect, p)
                val tr = h * 0.25f
                p.color = CRIMSON; canvas.drawArc(RectF(-tr, -tr, tr, tr), 180f, 180f, true, p)
                p.color = BLUE; canvas.drawArc(RectF(-tr, -tr, tr, tr), 0f, 180f, true, p)
                p.color = CRIMSON; canvas.drawCircle(-tr * 0.5f, 0f, tr * 0.5f, p)
                p.color = BLUE; canvas.drawCircle(tr * 0.5f, 0f, tr * 0.5f, p)
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BLACK; strokeWidth = h * 0.045f }
                listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f).forEach { (sx, sy) ->
                    canvas.save(); canvas.translate(sx * w * 0.30f, sy * h * 0.28f)
                    canvas.rotate(if (sx * sy > 0) 35f else -35f)
                    for (line in -1..1) canvas.drawLine(-w * 0.08f, line * h * 0.07f, w * 0.08f, line * h * 0.07f, bar)
                    canvas.restore()
                }
            }
            "SG" -> {
                p.color = RED; canvas.drawRect(rect.left, rect.top, rect.right, 0f, p)
                p.color = WHITE; canvas.drawRect(rect.left, 0f, rect.right, rect.bottom, p)
                val cx = rect.left + w * 0.22f; val cy = rect.top + h * 0.25f
                p.color = WHITE; canvas.drawCircle(cx, cy, h * 0.16f, p)
                p.color = RED; canvas.drawCircle(cx + h * 0.06f, cy, h * 0.145f, p)
                for (i in 0 until 5) {
                    val a = Math.toRadians((-90.0 + i * 72.0))
                    StickerCatalog.drawStarPolygon(canvas, cx + h * 0.09f + (cos(a) * h * 0.085f).toFloat(), cy + (sin(a) * h * 0.085f).toFloat(), h * 0.036f, h * 0.015f, 5, WHITE)
                }
            }
            "ZA" -> {
                p.color = RED; canvas.drawRect(rect.left, rect.top, rect.right, 0f, p)
                p.color = NAVY; canvas.drawRect(rect.left, 0f, rect.right, rect.bottom, p)
                val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
                sp.color = WHITE; sp.strokeWidth = h * 0.30f
                canvas.drawLine(rect.left, rect.top, 0f, 0f, sp); canvas.drawLine(rect.left, rect.bottom, 0f, 0f, sp); canvas.drawLine(0f, 0f, rect.right, 0f, sp)
                sp.color = DARK_GREEN; sp.strokeWidth = h * 0.20f
                canvas.drawLine(rect.left, rect.top, 0f, 0f, sp); canvas.drawLine(rect.left, rect.bottom, 0f, 0f, sp); canvas.drawLine(0f, 0f, rect.right, 0f, sp)
                p.color = GOLD
                canvas.drawPath(Path().apply { moveTo(rect.left, rect.top + h * 0.10f); lineTo(rect.left + w * 0.28f, 0f); lineTo(rect.left, rect.bottom - h * 0.10f); close() }, p)
                p.color = BLACK
                canvas.drawPath(Path().apply { moveTo(rect.left, rect.top + h * 0.20f); lineTo(rect.left + w * 0.21f, 0f); lineTo(rect.left, rect.bottom - h * 0.20f); close() }, p)
            }
            "SC" -> {
                val poly = listOf(BLUE, GOLD, RED, WHITE, DARK_GREEN)
                p.color = DARK_GREEN; canvas.drawRect(rect, p)
                poly.reversed().forEachIndexed { idx, col ->
                    val frac = 1f - idx * 0.2f
                    p.color = col
                    canvas.drawPath(Path().apply {
                        moveTo(rect.left, rect.bottom)
                        lineTo(rect.left + w * frac, rect.top)
                        lineTo(rect.left, rect.top)
                        close()
                    }, p)
                }
            }
            "QA", "BH" -> {
                val bg = if (code == "QA") MAROON else RED
                p.color = bg; canvas.drawRect(rect, p)
                p.color = WHITE
                val zig = Path().apply {
                    moveTo(rect.left, rect.top)
                    val xBase = rect.left + w * 0.30f
                    lineTo(xBase, rect.top)
                    val teeth = 9
                    val th = h / teeth
                    for (i in 0 until teeth) {
                        lineTo(xBase + w * 0.08f, rect.top + (i + 0.5f) * th)
                        lineTo(xBase, rect.top + (i + 1) * th)
                    }
                    lineTo(rect.left, rect.bottom)
                    close()
                }
                canvas.drawPath(zig, p)
            }
            "SA" -> {
                p.color = DARK_GREEN; canvas.drawRect(rect, p)
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; strokeWidth = h * 0.07f; strokeCap = Paint.Cap.ROUND }
                canvas.drawLine(-w * 0.26f, -h * 0.10f, w * 0.26f, -h * 0.10f, bar)
                canvas.drawLine(-w * 0.20f, -h * 0.22f, w * 0.20f, -h * 0.22f, bar)
                canvas.drawLine(-w * 0.28f, h * 0.18f, w * 0.28f, h * 0.18f, bar)
            }
            "AE", "KW" -> {
                val b = h / 3f
                p.color = DARK_GREEN; canvas.drawRect(rect.left, rect.top, rect.right, rect.top + b, p)
                p.color = WHITE; canvas.drawRect(rect.left, rect.top + b, rect.right, rect.top + b * 2f, p)
                p.color = BLACK; canvas.drawRect(rect.left, rect.top + b * 2f, rect.right, rect.bottom, p)
                p.color = if (code == "AE") RED else BLACK
                if (code == "AE") {
                    canvas.drawRect(rect.left, rect.top, rect.left + w * 0.26f, rect.bottom, p)
                } else {
                    canvas.drawPath(Path().apply {
                        moveTo(rect.left, rect.top); lineTo(rect.left + w * 0.26f, rect.top + b)
                        lineTo(rect.left + w * 0.26f, rect.top + b * 2f); lineTo(rect.left, rect.bottom); close()
                    }, p)
                }
            }
            "PA" -> {
                p.color = WHITE; canvas.drawRect(rect, p)
                p.color = RED; canvas.drawRect(0f, rect.top, rect.right, 0f, p)
                p.color = BLUE; canvas.drawRect(rect.left, 0f, 0f, rect.bottom, p)
                StickerCatalog.drawStarPolygon(canvas, -w * 0.25f, -h * 0.25f, h * 0.14f, h * 0.06f, 5, BLUE)
                StickerCatalog.drawStarPolygon(canvas, w * 0.25f, h * 0.25f, h * 0.14f, h * 0.06f, 5, RED)
            }
            "DO" -> {
                p.color = NAVY; canvas.drawRect(rect.left, rect.top, 0f, 0f, p); canvas.drawRect(0f, 0f, rect.right, rect.bottom, p)
                p.color = RED; canvas.drawRect(0f, rect.top, rect.right, 0f, p); canvas.drawRect(rect.left, 0f, 0f, rect.bottom, p)
                p.color = WHITE
                canvas.drawRect(-h * 0.10f, rect.top, h * 0.10f, rect.bottom, p)
                canvas.drawRect(rect.left, -h * 0.10f, rect.right, h * 0.10f, p)
                p.color = GOLD; canvas.drawCircle(0f, 0f, h * 0.09f, p)
            }
            "NP" -> {
                p.color = BLUE; canvas.drawRect(rect, p)
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE }
                canvas.drawRect(rect, border)
                val nepalPath = Path().apply {
                    moveTo(rect.left + w * 0.12f, rect.top + h * 0.08f)
                    lineTo(rect.right - w * 0.14f, -h * 0.04f)
                    lineTo(rect.left + w * 0.36f, -h * 0.04f)
                    lineTo(rect.right - w * 0.10f, rect.bottom - h * 0.08f)
                    lineTo(rect.left + w * 0.12f, rect.bottom - h * 0.08f)
                    close()
                }
                val outerP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = NAVY; style = Paint.Style.STROKE; strokeWidth = h * 0.08f
                }
                p.color = CRIMSON
                canvas.drawPath(nepalPath, p)
                canvas.drawPath(nepalPath, outerP)
                p.color = WHITE
                canvas.drawCircle(rect.left + w * 0.30f, -h * 0.18f, h * 0.08f, p)
                StickerCatalog.drawStarPolygon(canvas, rect.left + w * 0.30f, h * 0.24f, h * 0.11f, h * 0.05f, 10, WHITE)
            }
            "MK" -> {
                p.color = RED; canvas.drawRect(rect, p)
                p.color = GOLD
                for (i in 0 until 8) {
                    canvas.save()
                    canvas.rotate(i * 45f)
                    canvas.drawPath(Path().apply { moveTo(0f, 0f); lineTo(-w * 0.06f, -w); lineTo(w * 0.06f, -w); close() }, p)
                    canvas.restore()
                }
                p.color = RED; canvas.drawCircle(0f, 0f, h * 0.22f, p)
                p.color = GOLD; canvas.drawCircle(0f, 0f, h * 0.17f, p)
            }
            "AG" -> {
                p.color = RED; canvas.drawRect(rect, p)
                p.color = BLACK; canvas.drawPath(Path().apply { moveTo(rect.left, rect.top); lineTo(rect.right, rect.top); lineTo(0f, rect.bottom); close() }, p)
                p.color = BLUE; canvas.drawPath(Path().apply { moveTo(rect.left + w * 0.22f, rect.top + h * 0.44f); lineTo(rect.right - w * 0.22f, rect.top + h * 0.44f); lineTo(0f, rect.bottom); close() }, p)
                p.color = WHITE; canvas.drawPath(Path().apply { moveTo(rect.left + w * 0.33f, rect.top + h * 0.66f); lineTo(rect.right - w * 0.33f, rect.top + h * 0.66f); lineTo(0f, rect.bottom); close() }, p)
                p.color = GOLD; canvas.drawCircle(0f, -h * 0.12f, h * 0.14f, p)
            }
            "LK" -> {
                p.color = GOLD; canvas.drawRect(rect, p)
                p.color = DARK_GREEN; canvas.drawRect(rect.left + w * 0.05f, rect.top + h * 0.06f, rect.left + w * 0.18f, rect.bottom - h * 0.06f, p)
                p.color = ORANGE; canvas.drawRect(rect.left + w * 0.18f, rect.top + h * 0.06f, rect.left + w * 0.32f, rect.bottom - h * 0.06f, p)
                p.color = MAROON; canvas.drawRect(rect.left + w * 0.35f, rect.top + h * 0.06f, rect.right - w * 0.05f, rect.bottom - h * 0.06f, p)
                p.color = GOLD; canvas.drawCircle(w * 0.18f, 0f, h * 0.18f, p)
            }
            "MV" -> {
                p.color = RED; canvas.drawRect(rect, p)
                p.color = DARK_GREEN; canvas.drawRect(rect.left + w * 0.18f, rect.top + h * 0.20f, rect.right - w * 0.18f, rect.bottom - h * 0.20f, p)
                p.color = WHITE; canvas.drawCircle(w * 0.03f, 0f, h * 0.18f, p)
                p.color = DARK_GREEN; canvas.drawCircle(w * 0.08f, 0f, h * 0.15f, p)
            }
            "BY" -> {
                p.color = RED; canvas.drawRect(rect.left, rect.top, rect.right, h * 0.16f, p)
                p.color = GREEN; canvas.drawRect(rect.left, h * 0.16f, rect.right, rect.bottom, p)
                p.color = WHITE; canvas.drawRect(rect.left, rect.top, rect.left + w * 0.15f, rect.bottom, p)
                p.color = RED; canvas.drawRect(rect.left + w * 0.04f, rect.top, rect.left + w * 0.11f, rect.bottom, p)
            }
            "CF" -> {
                val b = h / 4f
                listOf(NAVY, WHITE, GREEN, GOLD).forEachIndexed { idx, col ->
                    p.color = col; canvas.drawRect(rect.left, rect.top + idx * b, rect.right, rect.top + (idx + 1) * b + 0.5f, p)
                }
                p.color = RED; canvas.drawRect(-w * 0.08f, rect.top, w * 0.08f, rect.bottom, p)
                StickerCatalog.drawStarPolygon(canvas, rect.left + w * 0.16f, rect.top + b * 0.5f, h * 0.09f, h * 0.04f, 5, GOLD)
            }
            "BA" -> {
                p.color = NAVY; canvas.drawRect(rect, p)
                p.color = GOLD; canvas.drawPath(Path().apply { moveTo(-w * 0.16f, rect.top); lineTo(w * 0.24f, rect.top); lineTo(w * 0.24f, rect.bottom); close() }, p)
                for (i in 0 until 5) {
                    StickerCatalog.drawStarPolygon(canvas, -w * 0.20f + i * w * 0.095f, rect.top + h * 0.12f + i * h * 0.18f, h * 0.06f, h * 0.025f, 5, WHITE)
                }
            }
            "GD" -> {
                p.color = RED; canvas.drawRect(rect, p)
                val inner = RectF(rect.left + w * 0.10f, rect.top + h * 0.12f, rect.right - w * 0.10f, rect.bottom - h * 0.12f)
                p.color = GREEN; canvas.drawRect(inner, p)
                p.color = GOLD
                canvas.drawPath(Path().apply { moveTo(inner.left, inner.top); lineTo(inner.right, inner.top); lineTo(0f, 0f); close() }, p)
                canvas.drawPath(Path().apply { moveTo(inner.left, inner.bottom); lineTo(inner.right, inner.bottom); lineTo(0f, 0f); close() }, p)
                p.color = RED; canvas.drawCircle(0f, 0f, h * 0.14f, p)
                StickerCatalog.drawStarPolygon(canvas, 0f, 0f, h * 0.10f, h * 0.042f, 5, GOLD)
            }
            "ME" -> {
                p.color = GOLD; canvas.drawRect(rect, p)
                p.color = RED; canvas.drawRect(rect.left + w * 0.06f, rect.top + h * 0.08f, rect.right - w * 0.06f, rect.bottom - h * 0.08f, p)
                p.color = GOLD; canvas.drawCircle(0f, 0f, h * 0.18f, p)
            }
            "ZM" -> {
                p.color = DARK_GREEN; canvas.drawRect(rect, p)
                val bw = w * 0.10f
                p.color = RED; canvas.drawRect(rect.right - bw * 3f, h * 0.02f, rect.right - bw * 2f, rect.bottom, p)
                p.color = BLACK; canvas.drawRect(rect.right - bw * 2f, h * 0.02f, rect.right - bw, rect.bottom, p)
                p.color = ORANGE; canvas.drawRect(rect.right - bw, h * 0.02f, rect.right, rect.bottom, p)
                canvas.drawCircle(rect.right - bw * 1.5f, -h * 0.18f, h * 0.11f, p)
            }
        }
    }

    private fun drawBadge(canvas: Canvas, w: Float, h: Float, badge: FlagBadge) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (badge) {
            is FlagBadge.Star -> StickerCatalog.drawStarPolygon(
                canvas, w * badge.offsetX, h * badge.offsetY,
                h * badge.scale, h * badge.scale * 0.42f, badge.points, badge.color,
            )
            is FlagBadge.Circle -> {
                p.color = badge.color
                canvas.drawCircle(w * badge.offsetX, 0f, h * badge.radiusFraction, p)
                if (badge.ringColor != null) {
                    p.color = badge.ringColor
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = h * 0.04f
                    canvas.drawCircle(w * badge.offsetX, 0f, h * badge.radiusFraction * 0.85f, p)
                }
            }
            is FlagBadge.CrescentStar -> {
                // Crisp bezier crescent without clipping artifacts
                canvas.save()
                canvas.translate(w * badge.offsetX, 0f)
                canvas.rotate(badge.tiltDeg)
                val r = h * 0.24f
                val path = Path().apply {
                    arcTo(RectF(-r, -r, r, r), 40f, 280f, false)
                    arcTo(RectF(-r * 0.42f, -r * 0.80f, r * 1.18f, r * 0.80f), 310f, -260f, false)
                    close()
                }
                p.color = badge.color
                canvas.drawPath(path, p)
                StickerCatalog.drawStarPolygon(canvas, r * 0.85f, 0f, h * 0.11f, h * 0.046f, 5, badge.color)
                canvas.restore()
            }
            is FlagBadge.Diamond -> {
                p.color = badge.outerColor
                canvas.drawPath(Path().apply {
                    moveTo(0f, -h * 0.36f); lineTo(w * 0.20f, 0f); lineTo(0f, h * 0.36f); lineTo(-w * 0.20f, 0f); close()
                }, p)
                if (badge.innerColor != null) {
                    p.color = badge.innerColor
                    canvas.drawPath(Path().apply {
                        moveTo(0f, -h * 0.20f); lineTo(w * 0.11f, 0f); lineTo(0f, h * 0.20f); lineTo(-w * 0.11f, 0f); close()
                    }, p)
                }
            }
            is FlagBadge.EmblemDisc -> {
                p.color = badge.outerColor
                canvas.drawCircle(0f, 0f, h * 0.17f, p)
                p.color = badge.innerColor
                canvas.drawCircle(0f, 0f, h * 0.115f, p)
                p.color = badge.accentColor
                canvas.drawCircle(0f, 0f, h * 0.06f, p)
            }
            is FlagBadge.CrossBadge -> {
                p.color = badge.color
                canvas.drawRect(-h * 0.06f, -h * 0.20f, h * 0.06f, h * 0.20f, p)
                canvas.drawRect(-h * 0.20f, -h * 0.06f, h * 0.20f, h * 0.06f, p)
            }
            is FlagBadge.SunRays -> {
                val r = h * badge.radiusFraction
                StickerCatalog.drawStarPolygon(canvas, 0f, 0f, r, r * 0.56f, badge.rays, badge.color)
                p.color = badge.color
                canvas.drawCircle(0f, 0f, r * 0.62f, p)
            }
            is FlagBadge.MultiStars -> {
                val span = w * 0.12f
                val mid = (badge.count - 1) / 2f
                for (i in 0 until badge.count) {
                    val x = (i - mid) * span
                    StickerCatalog.drawStarPolygon(canvas, x, 0f, h * 0.075f, h * 0.032f, 5, badge.color)
                }
            }
            is FlagBadge.CedarOrLeaf -> {
                p.color = badge.color
                val r = h * 0.22f
                val leaf = Path().apply {
                    moveTo(0f, -r)
                    lineTo(-r * 0.35f, -r * 0.2f)
                    lineTo(-r * 0.85f, -r * 0.3f)
                    lineTo(-r * 0.45f, r * 0.25f)
                    lineTo(-r * 0.65f, r * 0.6f)
                    lineTo(0f, r * 0.42f)
                    lineTo(r * 0.65f, r * 0.6f)
                    lineTo(r * 0.45f, r * 0.25f)
                    lineTo(r * 0.85f, -r * 0.3f)
                    lineTo(r * 0.35f, -r * 0.2f)
                    close()
                }
                canvas.drawPath(leaf, p)
                canvas.drawRect(-r * 0.10f, r * 0.40f, r * 0.10f, r * 0.85f, p)
            }
            is FlagBadge.StarOfDavid -> {
                val r = h * 0.20f
                val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = badge.color; style = Paint.Style.STROKE; strokeWidth = h * 0.042f
                }
                val t1 = Path().apply {
                    moveTo(0f, -r); lineTo(r * 0.86f, r * 0.5f); lineTo(-r * 0.86f, r * 0.5f); close()
                }
                val t2 = Path().apply {
                    moveTo(0f, r); lineTo(r * 0.86f, -r * 0.5f); lineTo(-r * 0.86f, -r * 0.5f); close()
                }
                canvas.drawPath(t1, sp)
                canvas.drawPath(t2, sp)
            }
        }
    }
}
