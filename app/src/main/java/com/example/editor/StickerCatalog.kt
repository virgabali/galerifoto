package com.example.editor

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

enum class StickerCategory(val labelEn: String, val labelId: String) {
    SYMBOLS("Symbols", "Simbol"),
    EXPRESSIONS("Expressions", "Ekspresi"),
    ANIMALS("Animals", "Binatang"),
    FLAGS("Flags", "Bendera"),
    ACTION("Action", "Aksi"),
    FLOWERS("Flowers", "Bunga & Alam"),
    VEHICLES("Vehicles", "Kendaraan"),
    BUILDINGS("Buildings", "Bangunan"),
    OTHER("Aesthetic", "Lainnya"),
}

enum class VectorStickerType(
    val category: StickerCategory,
    val labelEn: String,
    val labelId: String,
) {
    // Symbols (Star, Cross, Moon, Rocket, etc.)
    SYMBOL_STAR(StickerCategory.SYMBOLS, "Star", "Bintang"),
    SYMBOL_SHOOTING_STAR(StickerCategory.SYMBOLS, "Shooting Star", "Bintang Jatuh"),
    SYMBOL_CROSS(StickerCategory.SYMBOLS, "Cross (X)", "Silang (X)"),
    SYMBOL_CRESCENT_MOON(StickerCategory.SYMBOLS, "Moon", "Bulan"),
    SYMBOL_FULL_MOON(StickerCategory.SYMBOLS, "Full Moon", "Bulan Purnama"),
    SYMBOL_ROCKET(StickerCategory.SYMBOLS, "Rocket", "Roket"),
    SYMBOL_SUN(StickerCategory.SYMBOLS, "Sun", "Matahari"),
    SYMBOL_CLOUD(StickerCategory.SYMBOLS, "Cloud", "Awan"),
    SYMBOL_ARROW(StickerCategory.SYMBOLS, "Arrow", "Panah"),
    SYMBOL_PIN(StickerCategory.SYMBOLS, "Location Pin", "Pin Lokasi"),
    SYMBOL_MUSIC(StickerCategory.SYMBOLS, "Music Note", "Musik"),
    SYMBOL_PLUS(StickerCategory.SYMBOLS, "Plus (+)", "Tambah (+)"),

    // Expressions
    EMOJI_GRIN(StickerCategory.EXPRESSIONS, "Happy", "Senang"),
    EMOJI_HEART_EYES(StickerCategory.EXPRESSIONS, "In Love", "Jatuh Cinta"),
    EMOJI_COOL(StickerCategory.EXPRESSIONS, "Cool", "Keren"),
    EMOJI_LAUGH_TEARS(StickerCategory.EXPRESSIONS, "LOL", "Ngakak"),
    EMOJI_STAR_EYES(StickerCategory.EXPRESSIONS, "Starry", "Kagum"),
    EMOJI_WINK(StickerCategory.EXPRESSIONS, "Wink", "Genit"),
    EMOJI_BLUSH_LOVE(StickerCategory.EXPRESSIONS, "Warm Love", "Sayang"),
    EMOJI_SHOCKED(StickerCategory.EXPRESSIONS, "Whoa!", "Kaget"),
    EMOJI_SLEEPY(StickerCategory.EXPRESSIONS, "Sleepy", "Ngantuk"),
    EMOJI_ANGRY(StickerCategory.EXPRESSIONS, "Angry", "Kesal"),
    EMOJI_PARTY(StickerCategory.EXPRESSIONS, "Party", "Pesta"),
    EMOJI_FIRE(StickerCategory.EXPRESSIONS, "Fire", "Keren Abis"),

    // Animals
    ANIMAL_CAT(StickerCategory.ANIMALS, "Cat", "Kucing"),
    ANIMAL_BUNNY(StickerCategory.ANIMALS, "Bunny", "Kelinci"),
    ANIMAL_SHIBA(StickerCategory.ANIMALS, "Shiba", "Anjing Shiba"),
    ANIMAL_PANDA(StickerCategory.ANIMALS, "Panda", "Panda"),
    ANIMAL_BEAR(StickerCategory.ANIMALS, "Bear", "Beruang"),
    ANIMAL_FOX(StickerCategory.ANIMALS, "Fox", "Rubah"),
    ANIMAL_FROG(StickerCategory.ANIMALS, "Frog", "Katak"),
    ANIMAL_OWL(StickerCategory.ANIMALS, "Owl", "Burung Hantu"),
    ANIMAL_PENGUIN(StickerCategory.ANIMALS, "Penguin", "Penguin"),
    ANIMAL_KOALA(StickerCategory.ANIMALS, "Koala", "Koala"),
    ANIMAL_BEE(StickerCategory.ANIMALS, "Bee", "Lebah"),
    ANIMAL_PAW(StickerCategory.ANIMALS, "Paw", "Cakar Imut"),

    // Country Flags
    FLAG_INDONESIA(StickerCategory.FLAGS, "Indonesia", "Indonesia"),
    FLAG_JAPAN(StickerCategory.FLAGS, "Japan", "Jepang"),
    FLAG_SOUTH_KOREA(StickerCategory.FLAGS, "South Korea", "Korea Selatan"),
    FLAG_PALESTINE(StickerCategory.FLAGS, "Palestine", "Palestina"),
    FLAG_MALAYSIA(StickerCategory.FLAGS, "Malaysia", "Malaysia"),
    FLAG_SINGAPORE(StickerCategory.FLAGS, "Singapore", "Singapura"),
    FLAG_THAILAND(StickerCategory.FLAGS, "Thailand", "Thailand"),
    FLAG_USA(StickerCategory.FLAGS, "USA", "Amerika"),
    FLAG_UK(StickerCategory.FLAGS, "UK", "Inggris"),
    FLAG_FRANCE(StickerCategory.FLAGS, "France", "Prancis"),
    FLAG_GERMANY(StickerCategory.FLAGS, "Germany", "Jerman"),
    FLAG_ITALY(StickerCategory.FLAGS, "Italy", "Italia"),
    FLAG_TURKEY(StickerCategory.FLAGS, "Turkey", "Turki"),
    FLAG_BRAZIL(StickerCategory.FLAGS, "Brazil", "Brasil"),
    FLAG_SWITZERLAND(StickerCategory.FLAGS, "Switzerland", "Swiss"),
    FLAG_COUNTRY(StickerCategory.FLAGS, "World Flag", "Bendera Negara"),

    // Action
    ACTION_POW(StickerCategory.ACTION, "POW!", "POW!"),
    ACTION_BOOM(StickerCategory.ACTION, "BOOM!", "BOOM!"),
    ACTION_WOW(StickerCategory.ACTION, "WOW!", "WOW!"),
    ACTION_OMG(StickerCategory.ACTION, "OMG!", "OMG!"),
    ACTION_BOLT(StickerCategory.ACTION, "Bolt", "Petir"),
    ACTION_ROCKET(StickerCategory.ACTION, "Rocket", "Roket"),
    ACTION_TROPHY(StickerCategory.ACTION, "Trophy", "Piala"),
    ACTION_TARGET(StickerCategory.ACTION, "Target", "Target"),
    ACTION_CHECK_BADGE(StickerCategory.ACTION, "Verified", "Mantap"),

    // Flowers & Nature
    FLOWER_SAKURA(StickerCategory.FLOWERS, "Sakura", "Sakura"),
    FLOWER_SUNFLOWER(StickerCategory.FLOWERS, "Sunflower", "Matahari"),
    FLOWER_ROSE(StickerCategory.FLOWERS, "Rose", "Mawar"),
    FLOWER_TULIP(StickerCategory.FLOWERS, "Tulip", "Tulip"),
    FLOWER_DAISY(StickerCategory.FLOWERS, "Daisy", "Daisy"),
    FLOWER_HIBISCUS(StickerCategory.FLOWERS, "Hibiscus", "Sepatu"),
    FLOWER_LEAF(StickerCategory.FLOWERS, "Leaf", "Daun"),
    FLOWER_CACTUS(StickerCategory.FLOWERS, "Cactus", "Kaktus"),
    NATURE_RAINBOW(StickerCategory.FLOWERS, "Rainbow", "Pelangi"),
    NATURE_SUNBURST(StickerCategory.FLOWERS, "Sunset", "Senja"),

    // Vehicles
    VEHICLE_CAR(StickerCategory.VEHICLES, "Car", "Mobil"),
    VEHICLE_SPORTS_CAR(StickerCategory.VEHICLES, "Sport", "Mobil Sport"),
    VEHICLE_VESPA(StickerCategory.VEHICLES, "Scooter", "Skuter"),
    VEHICLE_BICYCLE(StickerCategory.VEHICLES, "Bike", "Sepeda"),
    VEHICLE_BUS(StickerCategory.VEHICLES, "Bus", "Bus"),
    VEHICLE_TRAIN(StickerCategory.VEHICLES, "Train", "Kereta"),
    VEHICLE_AIRPLANE(StickerCategory.VEHICLES, "Plane", "Pesawat"),
    VEHICLE_HELICOPTER(StickerCategory.VEHICLES, "Heli", "Helikopter"),
    VEHICLE_SAILBOAT(StickerCategory.VEHICLES, "Sailboat", "Perahu"),
    VEHICLE_CAMPER(StickerCategory.VEHICLES, "Camper", "Camper"),

    // Buildings
    BUILDING_HOUSE(StickerCategory.BUILDINGS, "House", "Rumah"),
    BUILDING_TORII(StickerCategory.BUILDINGS, "Torii", "Torii"),
    BUILDING_CASTLE(StickerCategory.BUILDINGS, "Castle", "Kastil"),
    BUILDING_MOSQUE(StickerCategory.BUILDINGS, "Mosque", "Masjid"),
    BUILDING_EIFFEL(StickerCategory.BUILDINGS, "Eiffel", "Eiffel"),
    BUILDING_MONAS(StickerCategory.BUILDINGS, "Monas", "Monas"),
    BUILDING_CITY(StickerCategory.BUILDINGS, "City", "Kota"),
    BUILDING_CAFE(StickerCategory.BUILDINGS, "Cafe", "Kafe"),
    BUILDING_TENT(StickerCategory.BUILDINGS, "Tent", "Tenda"),

    // Other & Aesthetic
    DECOR_NEON_HEART(StickerCategory.OTHER, "Heart", "Hati"),
    DECOR_SPARKLES(StickerCategory.OTHER, "Sparkle", "Kilau"),
    DECOR_BUTTERFLY(StickerCategory.OTHER, "Butterfly", "Kupu-kupu"),
    DECOR_CROWN(StickerCategory.OTHER, "Crown", "Mahkota"),
    DECOR_COFFEE(StickerCategory.OTHER, "Latte", "Kopi"),
    DECOR_PIZZA(StickerCategory.OTHER, "Pizza", "Pizza"),
    DECOR_BOBA(StickerCategory.OTHER, "Boba", "Boba Tea"),
    DECOR_CAMERA(StickerCategory.OTHER, "Retro Cam", "Kamera"),
    DECOR_HEADPHONES(StickerCategory.OTHER, "Music", "Headphone"),
    DECOR_SPEECH_CUTE(StickerCategory.OTHER, "CUTE!", "LUCU!"),
    DECOR_SPEECH_VIBES(StickerCategory.OTHER, "Vibes", "Good Vibes"),
    DECOR_BADGE_100(StickerCategory.OTHER, "100%", "100%"),
}

object StickerCatalog {

    /**
     * Draws resolution-independent HD 2D vector art centered at (0, 0) within [-radius, +radius].
     */
    fun drawSticker(
        canvas: Canvas,
        type: VectorStickerType,
        radius: Float,
        flagIsoCode: String? = null,
    ) {
        if (flagIsoCode != null || type == VectorStickerType.FLAG_COUNTRY) {
            WorldFlagsCatalog.drawFlagByIso(canvas, flagIsoCode, radius)
            return
        }
        when (type.category) {
            StickerCategory.SYMBOLS -> StickerDrawCollections.drawSymbol(canvas, type, radius)
            StickerCategory.FLAGS -> StickerDrawCollections.drawFlag(canvas, type, radius)
            StickerCategory.ACTION -> StickerDrawCollections.drawAction(canvas, type, radius)
            StickerCategory.FLOWERS -> StickerDrawCollections.drawFlowerOrNature(canvas, type, radius)
            StickerCategory.VEHICLES -> StickerDrawCollections.drawVehicle(canvas, type, radius)
            StickerCategory.BUILDINGS -> StickerDrawCollections.drawBuilding(canvas, type, radius)
            StickerCategory.EXPRESSIONS -> drawExpression(canvas, type, radius)
            StickerCategory.ANIMALS -> drawAnimal(canvas, type, radius)
            StickerCategory.OTHER -> drawOtherAesthetic(canvas, type, radius)
        }
    }

    private fun drawExpression(canvas: Canvas, type: VectorStickerType, radius: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (type) {
            VectorStickerType.EMOJI_GRIN -> {
                drawEmojiBase(canvas, radius)
                stroke.color = Color.rgb(74, 42, 12)
                stroke.strokeWidth = radius * 0.11f
                canvas.drawArc(RectF(-radius * 0.48f, -radius * 0.34f, -radius * 0.14f, -radius * 0.04f), 195f, 150f, false, stroke)
                canvas.drawArc(RectF(radius * 0.14f, -radius * 0.34f, radius * 0.48f, -radius * 0.04f), 195f, 150f, false, stroke)
                drawRosyCheeks(canvas, radius)
                val mouthPath = Path().apply {
                    moveTo(-radius * 0.46f, radius * 0.08f)
                    lineTo(radius * 0.46f, radius * 0.08f)
                    arcTo(RectF(-radius * 0.46f, -radius * 0.16f, radius * 0.46f, radius * 0.58f), 0f, 180f, false)
                    close()
                }
                fill.color = Color.rgb(92, 34, 24)
                canvas.drawPath(mouthPath, fill)
                fill.color = Color.WHITE
                canvas.drawRoundRect(RectF(-radius * 0.38f, radius * 0.09f, radius * 0.38f, radius * 0.22f), radius * 0.05f, radius * 0.05f, fill)
                fill.color = Color.rgb(255, 112, 145)
                canvas.drawArc(RectF(-radius * 0.25f, radius * 0.30f, radius * 0.25f, radius * 0.62f), 180f, 180f, true, fill)
            }

            VectorStickerType.EMOJI_HEART_EYES -> {
                drawEmojiBase(canvas, radius)
                drawHeart(canvas, -radius * 0.34f, -radius * 0.20f, radius * 0.26f, Color.rgb(245, 36, 78))
                drawHeart(canvas, radius * 0.34f, -radius * 0.20f, radius * 0.26f, Color.rgb(245, 36, 78))
                drawRosyCheeks(canvas, radius)
                stroke.color = Color.rgb(88, 36, 20)
                stroke.strokeWidth = radius * 0.11f
                canvas.drawArc(RectF(-radius * 0.34f, radius * 0.04f, radius * 0.34f, radius * 0.46f), 15f, 150f, false, stroke)
            }

            VectorStickerType.EMOJI_COOL -> {
                drawEmojiBase(canvas, radius)
                fill.color = Color.rgb(24, 26, 32)
                canvas.drawRoundRect(RectF(-radius * 0.72f, -radius * 0.36f, -radius * 0.06f, radius * 0.10f), radius * 0.14f, radius * 0.14f, fill)
                canvas.drawRoundRect(RectF(radius * 0.06f, -radius * 0.36f, radius * 0.72f, radius * 0.10f), radius * 0.14f, radius * 0.14f, fill)
                stroke.color = Color.rgb(24, 26, 32)
                stroke.strokeWidth = radius * 0.10f
                canvas.drawLine(-radius * 0.90f, -radius * 0.24f, radius * 0.90f, -radius * 0.24f, stroke)
                stroke.color = Color.argb(140, 255, 255, 255)
                stroke.strokeWidth = radius * 0.06f
                canvas.drawLine(-radius * 0.56f, -radius * 0.28f, -radius * 0.36f, -radius * 0.04f, stroke)
                canvas.drawLine(radius * 0.22f, -radius * 0.28f, radius * 0.42f, -radius * 0.04f, stroke)
                stroke.color = Color.rgb(80, 42, 16)
                stroke.strokeWidth = radius * 0.10f
                canvas.drawArc(RectF(-radius * 0.28f, radius * 0.12f, radius * 0.36f, radius * 0.46f), 20f, 125f, false, stroke)
            }

            VectorStickerType.EMOJI_LAUGH_TEARS -> {
                drawEmojiBase(canvas, radius)
                stroke.color = Color.rgb(74, 42, 12)
                stroke.strokeWidth = radius * 0.10f
                canvas.drawLine(-radius * 0.48f, -radius * 0.30f, -radius * 0.20f, -radius * 0.18f, stroke)
                canvas.drawLine(-radius * 0.20f, -radius * 0.18f, -radius * 0.48f, -radius * 0.06f, stroke)
                canvas.drawLine(radius * 0.48f, -radius * 0.30f, radius * 0.20f, -radius * 0.18f, stroke)
                canvas.drawLine(radius * 0.20f, -radius * 0.18f, radius * 0.48f, -radius * 0.06f, stroke)
                fill.color = Color.rgb(92, 34, 24)
                val mouth = Path().apply {
                    moveTo(-radius * 0.46f, radius * 0.10f)
                    lineTo(radius * 0.46f, radius * 0.10f)
                    arcTo(RectF(-radius * 0.46f, -radius * 0.12f, radius * 0.46f, radius * 0.60f), 0f, 180f, false)
                    close()
                }
                canvas.drawPath(mouth, fill)
                fill.color = Color.WHITE
                canvas.drawRoundRect(RectF(-radius * 0.36f, radius * 0.11f, radius * 0.36f, radius * 0.23f), radius * 0.04f, radius * 0.04f, fill)
                drawTearDrop(canvas, -radius * 0.72f, -radius * 0.02f, radius * 0.22f, -35f)
                drawTearDrop(canvas, radius * 0.72f, -radius * 0.02f, radius * 0.22f, 35f)
            }

            VectorStickerType.EMOJI_STAR_EYES -> {
                drawEmojiBase(canvas, radius)
                drawFivePointStar(canvas, -radius * 0.34f, -radius * 0.18f, radius * 0.24f, Color.rgb(255, 86, 48), Color.rgb(255, 224, 92))
                drawFivePointStar(canvas, radius * 0.34f, -radius * 0.18f, radius * 0.24f, Color.rgb(255, 86, 48), Color.rgb(255, 224, 92))
                fill.color = Color.rgb(92, 34, 24)
                canvas.drawArc(RectF(-radius * 0.40f, radius * 0.06f, radius * 0.40f, radius * 0.56f), 0f, 180f, true, fill)
            }

            VectorStickerType.EMOJI_WINK -> {
                drawEmojiBase(canvas, radius)
                fill.color = Color.rgb(55, 32, 16)
                canvas.drawOval(RectF(-radius * 0.42f, -radius * 0.34f, -radius * 0.18f, -radius * 0.04f), fill)
                fill.color = Color.WHITE
                canvas.drawCircle(-radius * 0.33f, -radius * 0.25f, radius * 0.055f, fill)
                stroke.color = Color.rgb(74, 42, 12)
                stroke.strokeWidth = radius * 0.10f
                canvas.drawArc(RectF(radius * 0.16f, -radius * 0.28f, radius * 0.48f, -radius * 0.02f), 195f, 150f, false, stroke)
                drawRosyCheeks(canvas, radius)
                fill.color = Color.rgb(88, 34, 24)
                canvas.drawArc(RectF(-radius * 0.36f, radius * 0.04f, radius * 0.36f, radius * 0.48f), 0f, 180f, true, fill)
                fill.color = Color.rgb(255, 102, 146)
                canvas.drawRoundRect(RectF(-radius * 0.16f, radius * 0.20f, radius * 0.16f, radius * 0.58f), radius * 0.14f, radius * 0.14f, fill)
                stroke.color = Color.rgb(186, 48, 86)
                stroke.strokeWidth = radius * 0.035f
                canvas.drawLine(0f, radius * 0.26f, 0f, radius * 0.46f, stroke)
            }

            VectorStickerType.EMOJI_BLUSH_LOVE -> {
                drawEmojiBase(canvas, radius)
                stroke.color = Color.rgb(74, 42, 12)
                stroke.strokeWidth = radius * 0.095f
                canvas.drawArc(RectF(-radius * 0.46f, -radius * 0.30f, -radius * 0.14f, -radius * 0.02f), 195f, 150f, false, stroke)
                canvas.drawArc(RectF(radius * 0.14f, -radius * 0.30f, radius * 0.46f, -radius * 0.02f), 195f, 150f, false, stroke)
                drawRosyCheeks(canvas, radius)
                canvas.drawArc(RectF(-radius * 0.24f, radius * 0.08f, radius * 0.24f, radius * 0.34f), 20f, 140f, false, stroke)
                drawHeart(canvas, -radius * 0.64f, -radius * 0.52f, radius * 0.20f, Color.rgb(255, 76, 130))
                drawHeart(canvas, radius * 0.68f, -radius * 0.38f, radius * 0.17f, Color.rgb(255, 96, 148))
                drawHeart(canvas, radius * 0.52f, radius * 0.54f, radius * 0.16f, Color.rgb(255, 76, 130))
            }

            VectorStickerType.EMOJI_SHOCKED -> {
                drawEmojiBase(canvas, radius)
                fill.color = Color.WHITE
                canvas.drawCircle(-radius * 0.32f, -radius * 0.18f, radius * 0.20f, fill)
                canvas.drawCircle(radius * 0.32f, -radius * 0.18f, radius * 0.20f, fill)
                fill.color = Color.rgb(34, 34, 42)
                canvas.drawCircle(-radius * 0.32f, -radius * 0.16f, radius * 0.10f, fill)
                canvas.drawCircle(radius * 0.32f, -radius * 0.16f, radius * 0.10f, fill)
                fill.color = Color.WHITE
                canvas.drawCircle(-radius * 0.36f, -radius * 0.21f, radius * 0.045f, fill)
                canvas.drawCircle(radius * 0.28f, -radius * 0.21f, radius * 0.045f, fill)
                fill.color = Color.rgb(88, 34, 24)
                canvas.drawOval(RectF(-radius * 0.19f, radius * 0.12f, radius * 0.19f, radius * 0.56f), fill)
            }

            VectorStickerType.EMOJI_SLEEPY -> {
                drawEmojiBase(canvas, radius)
                stroke.color = Color.rgb(74, 42, 12)
                stroke.strokeWidth = radius * 0.09f
                canvas.drawArc(RectF(-radius * 0.46f, -radius * 0.24f, -radius * 0.14f, -radius * 0.02f), 15f, 150f, false, stroke)
                canvas.drawArc(RectF(radius * 0.14f, -radius * 0.24f, radius * 0.46f, -radius * 0.02f), 15f, 150f, false, stroke)
                fill.color = Color.rgb(92, 38, 28)
                canvas.drawCircle(0f, radius * 0.26f, radius * 0.14f, fill)
                val zPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(72, 158, 255)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    textSize = radius * 0.42f
                }
                canvas.drawText("Z", radius * 0.52f, -radius * 0.44f, zPaint)
                zPaint.textSize = radius * 0.30f
                canvas.drawText("z", radius * 0.78f, -radius * 0.68f, zPaint)
            }

            VectorStickerType.EMOJI_ANGRY -> {
                fill.shader = RadialGradient(
                    -radius * 0.28f, -radius * 0.32f, radius * 1.25f,
                    intArrayOf(Color.rgb(255, 168, 72), Color.rgb(245, 76, 36), Color.rgb(198, 24, 24)),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(0f, 0f, radius * 0.88f, fill)
                fill.shader = null
                stroke.color = Color.rgb(58, 18, 14)
                stroke.strokeWidth = radius * 0.10f
                canvas.drawLine(-radius * 0.52f, -radius * 0.34f, -radius * 0.14f, -radius * 0.16f, stroke)
                canvas.drawLine(radius * 0.52f, -radius * 0.34f, radius * 0.14f, -radius * 0.16f, stroke)
                fill.color = Color.rgb(58, 18, 14)
                canvas.drawCircle(-radius * 0.30f, -radius * 0.08f, radius * 0.095f, fill)
                canvas.drawCircle(radius * 0.30f, -radius * 0.08f, radius * 0.095f, fill)
                canvas.drawArc(RectF(-radius * 0.36f, radius * 0.22f, radius * 0.36f, radius * 0.60f), 195f, 150f, false, stroke)
            }

            VectorStickerType.EMOJI_PARTY -> {
                drawEmojiBase(canvas, radius)
                // Party hat
                fill.color = Color.rgb(56, 156, 255)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.38f, -radius * 0.62f)
                    lineTo(-radius * 0.12f, -radius * 0.96f)
                    lineTo(radius * 0.22f, -radius * 0.54f)
                    close()
                }, fill)
                fill.color = Color.rgb(255, 86, 148)
                canvas.drawCircle(-radius * 0.12f, -radius * 0.96f, radius * 0.09f, fill)
                stroke.color = Color.rgb(74, 42, 12)
                stroke.strokeWidth = radius * 0.09f
                canvas.drawArc(RectF(-radius * 0.44f, -radius * 0.26f, -radius * 0.14f, -radius * 0.02f), 195f, 150f, false, stroke)
                canvas.drawArc(RectF(radius * 0.14f, -radius * 0.26f, radius * 0.44f, -radius * 0.02f), 195f, 150f, false, stroke)
                // Confetti dots
                fill.color = Color.rgb(255, 76, 138)
                canvas.drawCircle(-radius * 0.78f, -radius * 0.44f, radius * 0.07f, fill)
                fill.color = Color.rgb(66, 214, 152)
                canvas.drawCircle(radius * 0.78f, -radius * 0.40f, radius * 0.07f, fill)
                fill.color = Color.rgb(72, 178, 255)
                canvas.drawCircle(radius * 0.74f, radius * 0.42f, radius * 0.065f, fill)
                fill.color = Color.rgb(92, 34, 24)
                canvas.drawArc(RectF(-radius * 0.34f, radius * 0.08f, radius * 0.34f, radius * 0.48f), 0f, 180f, true, fill)
            }

            VectorStickerType.EMOJI_FIRE -> {
                val outer = Path().apply {
                    moveTo(0f, -radius * 0.92f)
                    cubicTo(radius * 0.48f, -radius * 0.52f, radius * 0.76f, -radius * 0.06f, radius * 0.64f, radius * 0.42f)
                    cubicTo(radius * 0.54f, radius * 0.80f, radius * 0.24f, radius * 0.92f, 0f, radius * 0.92f)
                    cubicTo(-radius * 0.36f, radius * 0.92f, -radius * 0.68f, radius * 0.66f, -radius * 0.68f, radius * 0.26f)
                    cubicTo(-radius * 0.68f, -radius * 0.16f, -radius * 0.38f, -radius * 0.44f, -radius * 0.24f, -radius * 0.66f)
                    cubicTo(-radius * 0.12f, -radius * 0.42f, -radius * 0.04f, -radius * 0.70f, 0f, -radius * 0.92f)
                    close()
                }
                fill.shader = LinearGradient(
                    0f, -radius * 0.9f, 0f, radius * 0.9f,
                    intArrayOf(Color.rgb(255, 206, 48), Color.rgb(255, 102, 24), Color.rgb(232, 34, 48)),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawPath(outer, fill)
                fill.shader = null
                val inner = Path().apply {
                    moveTo(0f, -radius * 0.28f)
                    cubicTo(radius * 0.28f, radius * 0.04f, radius * 0.38f, radius * 0.42f, 0f, radius * 0.78f)
                    cubicTo(-radius * 0.34f, radius * 0.48f, -radius * 0.26f, radius * 0.08f, 0f, -radius * 0.28f)
                    close()
                }
                fill.color = Color.rgb(255, 240, 128)
                canvas.drawPath(inner, fill)
            }

            else -> Unit
        }
    }

    private fun drawAnimal(canvas: Canvas, type: VectorStickerType, radius: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (type) {
            VectorStickerType.ANIMAL_CAT -> {
                val leftEar = Path().apply {
                    moveTo(-radius * 0.70f, -radius * 0.20f)
                    lineTo(-radius * 0.76f, -radius * 0.86f)
                    lineTo(-radius * 0.22f, -radius * 0.56f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(radius * 0.70f, -radius * 0.20f)
                    lineTo(radius * 0.76f, -radius * 0.86f)
                    lineTo(radius * 0.22f, -radius * 0.56f)
                    close()
                }
                fill.color = Color.rgb(255, 248, 242)
                canvas.drawPath(leftEar, fill)
                canvas.drawPath(rightEar, fill)
                fill.color = Color.rgb(255, 158, 188)
                canvas.drawCircle(-radius * 0.56f, -radius * 0.56f, radius * 0.14f, fill)
                canvas.drawCircle(radius * 0.56f, -radius * 0.56f, radius * 0.14f, fill)
                fill.color = Color.rgb(255, 248, 242)
                canvas.drawOval(RectF(-radius * 0.82f, -radius * 0.62f, radius * 0.82f, radius * 0.76f), fill)
                stroke.color = Color.rgb(66, 48, 60)
                stroke.strokeWidth = radius * 0.06f
                canvas.drawOval(RectF(-radius * 0.82f, -radius * 0.62f, radius * 0.82f, radius * 0.76f), stroke)
                fill.color = Color.rgb(45, 36, 48)
                canvas.drawCircle(-radius * 0.30f, -radius * 0.04f, radius * 0.11f, fill)
                canvas.drawCircle(radius * 0.30f, -radius * 0.04f, radius * 0.11f, fill)
                fill.color = Color.WHITE
                canvas.drawCircle(-radius * 0.34f, -radius * 0.08f, radius * 0.042f, fill)
                canvas.drawCircle(radius * 0.26f, -radius * 0.08f, radius * 0.042f, fill)
                drawRosyCheeks(canvas, radius)
                fill.color = Color.rgb(255, 118, 158)
                canvas.drawOval(RectF(-radius * 0.09f, radius * 0.08f, radius * 0.09f, radius * 0.20f), fill)
                stroke.strokeWidth = radius * 0.055f
                canvas.drawArc(RectF(-radius * 0.20f, radius * 0.16f, 0f, radius * 0.36f), 0f, 180f, false, stroke)
                canvas.drawArc(RectF(0f, radius * 0.16f, radius * 0.20f, radius * 0.36f), 0f, 180f, false, stroke)
                canvas.drawLine(-radius * 0.56f, radius * 0.08f, -radius * 0.94f, radius * 0.02f, stroke)
                canvas.drawLine(-radius * 0.56f, radius * 0.22f, -radius * 0.94f, radius * 0.26f, stroke)
                canvas.drawLine(radius * 0.56f, radius * 0.08f, radius * 0.94f, radius * 0.02f, stroke)
                canvas.drawLine(radius * 0.56f, radius * 0.22f, radius * 0.94f, radius * 0.26f, stroke)
            }

            VectorStickerType.ANIMAL_BUNNY -> {
                fill.color = Color.rgb(255, 250, 253)
                canvas.drawOval(RectF(-radius * 0.44f, -radius * 0.96f, -radius * 0.12f, -radius * 0.18f), fill)
                canvas.drawOval(RectF(radius * 0.12f, -radius * 0.96f, radius * 0.44f, -radius * 0.18f), fill)
                fill.color = Color.rgb(255, 174, 208)
                canvas.drawOval(RectF(-radius * 0.36f, -radius * 0.84f, -radius * 0.20f, -radius * 0.28f), fill)
                canvas.drawOval(RectF(radius * 0.20f, -radius * 0.84f, radius * 0.36f, -radius * 0.28f), fill)
                fill.color = Color.rgb(255, 250, 253)
                canvas.drawOval(RectF(-radius * 0.74f, -radius * 0.36f, radius * 0.74f, radius * 0.80f), fill)
                stroke.color = Color.rgb(88, 66, 92)
                stroke.strokeWidth = radius * 0.055f
                canvas.drawOval(RectF(-radius * 0.74f, -radius * 0.36f, radius * 0.74f, radius * 0.80f), stroke)
                fill.color = Color.rgb(55, 36, 62)
                canvas.drawCircle(-radius * 0.26f, radius * 0.10f, radius * 0.095f, fill)
                canvas.drawCircle(radius * 0.26f, radius * 0.10f, radius * 0.095f, fill)
                fill.color = Color.argb(170, 255, 130, 176)
                canvas.drawCircle(-radius * 0.44f, radius * 0.28f, radius * 0.13f, fill)
                canvas.drawCircle(radius * 0.44f, radius * 0.28f, radius * 0.13f, fill)
                fill.color = Color.rgb(255, 120, 165)
                canvas.drawCircle(0f, radius * 0.24f, radius * 0.075f, fill)
                canvas.drawArc(RectF(-radius * 0.16f, radius * 0.26f, 0f, radius * 0.42f), 0f, 180f, false, stroke)
                canvas.drawArc(RectF(0f, radius * 0.26f, radius * 0.16f, radius * 0.42f), 0f, 180f, false, stroke)
            }

            VectorStickerType.ANIMAL_SHIBA -> {
                fill.color = Color.rgb(236, 152, 68)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.68f, -radius * 0.24f); lineTo(-radius * 0.74f, -radius * 0.84f); lineTo(-radius * 0.20f, -radius * 0.56f); close()
                }, fill)
                canvas.drawPath(Path().apply {
                    moveTo(radius * 0.68f, -radius * 0.24f); lineTo(radius * 0.74f, -radius * 0.84f); lineTo(radius * 0.20f, -radius * 0.56f); close()
                }, fill)
                canvas.drawOval(RectF(-radius * 0.80f, -radius * 0.56f, radius * 0.80f, radius * 0.76f), fill)
                fill.color = Color.rgb(255, 245, 228)
                canvas.drawOval(RectF(-radius * 0.68f, -radius * 0.02f, radius * 0.68f, radius * 0.76f), fill)
                canvas.drawCircle(-radius * 0.28f, -radius * 0.24f, radius * 0.08f, fill)
                canvas.drawCircle(radius * 0.28f, -radius * 0.24f, radius * 0.08f, fill)
                fill.color = Color.rgb(42, 32, 24)
                canvas.drawCircle(-radius * 0.28f, -radius * 0.02f, radius * 0.09f, fill)
                canvas.drawCircle(radius * 0.28f, -radius * 0.02f, radius * 0.09f, fill)
                canvas.drawOval(RectF(-radius * 0.11f, radius * 0.12f, radius * 0.11f, radius * 0.28f), fill)
                stroke.color = Color.rgb(42, 32, 24)
                stroke.strokeWidth = radius * 0.055f
                canvas.drawArc(RectF(-radius * 0.20f, radius * 0.26f, radius * 0.20f, radius * 0.50f), 15f, 150f, false, stroke)
            }

            VectorStickerType.ANIMAL_PANDA -> {
                fill.color = Color.rgb(34, 36, 42)
                canvas.drawCircle(-radius * 0.56f, -radius * 0.56f, radius * 0.24f, fill)
                canvas.drawCircle(radius * 0.56f, -radius * 0.56f, radius * 0.24f, fill)
                fill.color = Color.WHITE
                canvas.drawOval(RectF(-radius * 0.78f, -radius * 0.56f, radius * 0.78f, radius * 0.76f), fill)
                fill.color = Color.rgb(34, 36, 42)
                canvas.drawOval(RectF(-radius * 0.48f, -radius * 0.24f, -radius * 0.12f, radius * 0.16f), fill)
                canvas.drawOval(RectF(radius * 0.12f, -radius * 0.24f, radius * 0.48f, radius * 0.16f), fill)
                fill.color = Color.WHITE
                canvas.drawCircle(-radius * 0.28f, -radius * 0.06f, radius * 0.065f, fill)
                canvas.drawCircle(radius * 0.28f, -radius * 0.06f, radius * 0.065f, fill)
                fill.color = Color.rgb(34, 36, 42)
                canvas.drawOval(RectF(-radius * 0.12f, radius * 0.14f, radius * 0.12f, radius * 0.30f), fill)
                drawRosyCheeks(canvas, radius)
                stroke.color = Color.rgb(34, 36, 42)
                stroke.strokeWidth = radius * 0.055f
                canvas.drawArc(RectF(-radius * 0.18f, radius * 0.28f, radius * 0.18f, radius * 0.48f), 15f, 150f, false, stroke)
            }

            VectorStickerType.ANIMAL_BEAR -> {
                fill.color = Color.rgb(168, 108, 62)
                canvas.drawCircle(-radius * 0.56f, -radius * 0.56f, radius * 0.24f, fill)
                canvas.drawCircle(radius * 0.56f, -radius * 0.56f, radius * 0.24f, fill)
                fill.color = Color.rgb(228, 182, 138)
                canvas.drawCircle(-radius * 0.56f, -radius * 0.56f, radius * 0.13f, fill)
                canvas.drawCircle(radius * 0.56f, -radius * 0.56f, radius * 0.13f, fill)
                fill.color = Color.rgb(168, 108, 62)
                canvas.drawOval(RectF(-radius * 0.78f, -radius * 0.58f, radius * 0.78f, radius * 0.76f), fill)
                fill.color = Color.rgb(236, 204, 168)
                canvas.drawOval(RectF(-radius * 0.34f, 0f, radius * 0.34f, radius * 0.56f), fill)
                fill.color = Color.rgb(42, 28, 20)
                canvas.drawCircle(-radius * 0.28f, -radius * 0.10f, radius * 0.09f, fill)
                canvas.drawCircle(radius * 0.28f, -radius * 0.10f, radius * 0.09f, fill)
                canvas.drawOval(RectF(-radius * 0.12f, radius * 0.08f, radius * 0.12f, radius * 0.24f), fill)
                stroke.color = Color.rgb(42, 28, 20)
                stroke.strokeWidth = radius * 0.055f
                canvas.drawArc(RectF(-radius * 0.18f, radius * 0.24f, radius * 0.18f, radius * 0.42f), 15f, 150f, false, stroke)
            }

            VectorStickerType.ANIMAL_FOX -> {
                fill.color = Color.rgb(238, 112, 36)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.72f, -radius * 0.18f); lineTo(-radius * 0.78f, -radius * 0.86f); lineTo(-radius * 0.18f, -radius * 0.54f); close()
                }, fill)
                canvas.drawPath(Path().apply {
                    moveTo(radius * 0.72f, -radius * 0.18f); lineTo(radius * 0.78f, -radius * 0.86f); lineTo(radius * 0.18f, -radius * 0.54f); close()
                }, fill)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.82f, -radius * 0.12f)
                    quadTo(0f, -radius * 0.78f, radius * 0.82f, -radius * 0.12f)
                    lineTo(0f, radius * 0.76f)
                    close()
                }, fill)
                fill.color = Color.WHITE
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.82f, -radius * 0.12f)
                    quadTo(-radius * 0.32f, radius * 0.08f, 0f, radius * 0.76f)
                    quadTo(radius * 0.32f, radius * 0.08f, radius * 0.82f, -radius * 0.12f)
                    lineTo(0f, radius * 0.76f)
                    close()
                }, fill)
                fill.color = Color.rgb(34, 28, 28)
                canvas.drawCircle(-radius * 0.28f, -radius * 0.04f, radius * 0.085f, fill)
                canvas.drawCircle(radius * 0.28f, -radius * 0.04f, radius * 0.085f, fill)
                canvas.drawCircle(0f, radius * 0.58f, radius * 0.10f, fill)
            }

            VectorStickerType.ANIMAL_FROG -> {
                fill.color = Color.rgb(92, 206, 86)
                canvas.drawCircle(-radius * 0.44f, -radius * 0.44f, radius * 0.26f, fill)
                canvas.drawCircle(radius * 0.44f, -radius * 0.44f, radius * 0.26f, fill)
                canvas.drawOval(RectF(-radius * 0.82f, -radius * 0.36f, radius * 0.82f, radius * 0.72f), fill)
                fill.color = Color.WHITE
                canvas.drawCircle(-radius * 0.44f, -radius * 0.44f, radius * 0.16f, fill)
                canvas.drawCircle(radius * 0.44f, -radius * 0.44f, radius * 0.16f, fill)
                fill.color = Color.rgb(34, 38, 34)
                canvas.drawCircle(-radius * 0.44f, -radius * 0.44f, radius * 0.085f, fill)
                canvas.drawCircle(radius * 0.44f, -radius * 0.44f, radius * 0.085f, fill)
                drawRosyCheeks(canvas, radius)
                stroke.color = Color.rgb(34, 96, 36)
                stroke.strokeWidth = radius * 0.07f
                canvas.drawArc(RectF(-radius * 0.42f, -radius * 0.04f, radius * 0.42f, radius * 0.42f), 15f, 150f, false, stroke)
            }

            VectorStickerType.ANIMAL_OWL -> {
                fill.color = Color.rgb(122, 86, 156)
                canvas.drawOval(RectF(-radius * 0.72f, -radius * 0.68f, radius * 0.72f, radius * 0.80f), fill)
                fill.color = Color.rgb(228, 206, 248)
                canvas.drawOval(RectF(-radius * 0.44f, radius * 0.10f, radius * 0.44f, radius * 0.76f), fill)
                fill.color = Color.WHITE
                canvas.drawCircle(-radius * 0.28f, -radius * 0.18f, radius * 0.26f, fill)
                canvas.drawCircle(radius * 0.28f, -radius * 0.18f, radius * 0.26f, fill)
                fill.color = Color.rgb(38, 32, 48)
                canvas.drawCircle(-radius * 0.28f, -radius * 0.18f, radius * 0.12f, fill)
                canvas.drawCircle(radius * 0.28f, -radius * 0.18f, radius * 0.12f, fill)
                fill.color = Color.rgb(255, 186, 38)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.12f, -radius * 0.04f); lineTo(radius * 0.12f, -radius * 0.04f); lineTo(0f, radius * 0.18f); close()
                }, fill)
            }

            VectorStickerType.ANIMAL_PENGUIN -> {
                fill.color = Color.rgb(42, 48, 62)
                canvas.drawOval(RectF(-radius * 0.72f, -radius * 0.72f, radius * 0.72f, radius * 0.80f), fill)
                fill.color = Color.WHITE
                canvas.drawOval(RectF(-radius * 0.52f, -radius * 0.28f, radius * 0.52f, radius * 0.74f), fill)
                fill.color = Color.rgb(34, 38, 48)
                canvas.drawCircle(-radius * 0.24f, -radius * 0.16f, radius * 0.085f, fill)
                canvas.drawCircle(radius * 0.24f, -radius * 0.16f, radius * 0.085f, fill)
                fill.color = Color.rgb(255, 162, 38)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.18f, -radius * 0.02f); lineTo(radius * 0.18f, -radius * 0.02f); lineTo(0f, radius * 0.18f); close()
                }, fill)
                canvas.drawOval(RectF(-radius * 0.48f, radius * 0.66f, -radius * 0.10f, radius * 0.86f), fill)
                canvas.drawOval(RectF(radius * 0.10f, radius * 0.66f, radius * 0.48f, radius * 0.86f), fill)
            }

            VectorStickerType.ANIMAL_KOALA -> {
                fill.color = Color.rgb(154, 164, 176)
                canvas.drawCircle(-radius * 0.64f, -radius * 0.28f, radius * 0.30f, fill)
                canvas.drawCircle(radius * 0.64f, -radius * 0.28f, radius * 0.30f, fill)
                fill.color = Color.rgb(232, 236, 242)
                canvas.drawCircle(-radius * 0.64f, -radius * 0.28f, radius * 0.16f, fill)
                canvas.drawCircle(radius * 0.64f, -radius * 0.28f, radius * 0.16f, fill)
                fill.color = Color.rgb(154, 164, 176)
                canvas.drawOval(RectF(-radius * 0.66f, -radius * 0.56f, radius * 0.66f, radius * 0.72f), fill)
                fill.color = Color.rgb(46, 50, 58)
                canvas.drawOval(RectF(-radius * 0.16f, -radius * 0.12f, radius * 0.16f, radius * 0.32f), fill)
                canvas.drawCircle(-radius * 0.30f, -radius * 0.04f, radius * 0.08f, fill)
                canvas.drawCircle(radius * 0.30f, -radius * 0.04f, radius * 0.08f, fill)
            }

            VectorStickerType.ANIMAL_BEE -> {
                fill.color = Color.argb(215, 224, 244, 255)
                canvas.drawOval(RectF(-radius * 0.54f, -radius * 0.72f, -radius * 0.04f, -radius * 0.14f), fill)
                canvas.drawOval(RectF(radius * 0.04f, -radius * 0.72f, radius * 0.54f, -radius * 0.14f), fill)
                fill.color = Color.rgb(255, 214, 38)
                canvas.drawOval(RectF(-radius * 0.68f, -radius * 0.28f, radius * 0.68f, radius * 0.58f), fill)
                fill.color = Color.rgb(38, 34, 32)
                canvas.drawRect(-radius * 0.22f, -radius * 0.26f, -radius * 0.02f, radius * 0.56f, fill)
                canvas.drawRect(radius * 0.16f, -radius * 0.22f, radius * 0.36f, radius * 0.52f, fill)
                canvas.drawCircle(-radius * 0.44f, radius * 0.08f, radius * 0.08f, fill)
            }

            VectorStickerType.ANIMAL_PAW -> {
                fill.color = Color.WHITE
                stroke.color = Color.rgb(255, 118, 165)
                stroke.strokeWidth = radius * 0.06f
                canvas.drawCircle(0f, radius * 0.22f, radius * 0.44f, fill)
                canvas.drawCircle(0f, radius * 0.22f, radius * 0.44f, stroke)
                val toes = listOf(
                    -radius * 0.52f to -radius * 0.18f,
                    -radius * 0.19f to -radius * 0.44f,
                    radius * 0.19f to -radius * 0.44f,
                    radius * 0.52f to -radius * 0.18f,
                )
                toes.forEach { (tx, ty) ->
                    fill.color = Color.WHITE
                    canvas.drawCircle(tx, ty, radius * 0.20f, fill)
                    canvas.drawCircle(tx, ty, radius * 0.20f, stroke)
                    fill.color = Color.rgb(255, 148, 186)
                    canvas.drawCircle(tx, ty, radius * 0.11f, fill)
                }
                fill.color = Color.rgb(255, 134, 176)
                canvas.drawOval(RectF(-radius * 0.27f, radius * 0.02f, radius * 0.27f, radius * 0.44f), fill)
            }

            else -> Unit
        }
    }

    private fun drawOtherAesthetic(canvas: Canvas, type: VectorStickerType, radius: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (type) {
            VectorStickerType.DECOR_NEON_HEART -> {
                drawHeart(canvas, 0f, 0f, radius * 0.86f, Color.argb(110, 255, 64, 152))
                drawHeart(canvas, 0f, 0f, radius * 0.70f, Color.rgb(255, 58, 128))
                fill.color = Color.argb(135, 255, 255, 255)
                canvas.drawCircle(-radius * 0.28f, -radius * 0.28f, radius * 0.11f, fill)
            }

            VectorStickerType.DECOR_SPARKLES -> {
                drawFourPointStar(canvas, -radius * 0.12f, 0f, radius * 0.66f, Color.rgb(255, 216, 68))
                drawFourPointStar(canvas, radius * 0.52f, -radius * 0.48f, radius * 0.30f, Color.rgb(122, 232, 255))
                drawFourPointStar(canvas, radius * 0.46f, radius * 0.48f, radius * 0.22f, Color.rgb(255, 134, 206))
            }

            VectorStickerType.DECOR_BUTTERFLY -> {
                val wingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        -radius, -radius, radius, radius,
                        intArrayOf(Color.rgb(92, 214, 255), Color.rgb(168, 96, 255), Color.rgb(255, 96, 178)),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawOval(RectF(-radius * 0.84f, -radius * 0.72f, -radius * 0.06f, radius * 0.08f), wingPaint)
                canvas.drawOval(RectF(radius * 0.06f, -radius * 0.72f, radius * 0.84f, radius * 0.08f), wingPaint)
                canvas.drawOval(RectF(-radius * 0.66f, 0f, -radius * 0.06f, radius * 0.66f), wingPaint)
                canvas.drawOval(RectF(radius * 0.06f, 0f, radius * 0.66f, radius * 0.66f), wingPaint)
                fill.color = Color.rgb(42, 32, 62)
                canvas.drawRoundRect(RectF(-radius * 0.08f, -radius * 0.56f, radius * 0.08f, radius * 0.58f), radius * 0.08f, radius * 0.08f, fill)
            }

            VectorStickerType.DECOR_CROWN -> {
                val crown = Path().apply {
                    moveTo(-radius * 0.76f, radius * 0.44f)
                    lineTo(-radius * 0.82f, -radius * 0.34f)
                    lineTo(-radius * 0.36f, radius * 0.04f)
                    lineTo(0f, -radius * 0.62f)
                    lineTo(radius * 0.36f, radius * 0.04f)
                    lineTo(radius * 0.82f, -radius * 0.34f)
                    lineTo(radius * 0.76f, radius * 0.44f)
                    close()
                }
                fill.shader = LinearGradient(
                    0f, -radius * 0.6f, 0f, radius * 0.5f,
                    intArrayOf(Color.rgb(255, 232, 92), Color.rgb(245, 166, 28)),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawPath(crown, fill)
                fill.shader = null
                stroke.color = Color.rgb(168, 96, 12)
                stroke.strokeWidth = radius * 0.055f
                canvas.drawPath(crown, stroke)
                fill.color = Color.rgb(255, 214, 56)
                canvas.drawCircle(-radius * 0.82f, -radius * 0.34f, radius * 0.09f, fill)
                canvas.drawCircle(0f, -radius * 0.62f, radius * 0.11f, fill)
                canvas.drawCircle(radius * 0.82f, -radius * 0.34f, radius * 0.09f, fill)
                fill.color = Color.rgb(235, 38, 96)
                canvas.drawCircle(0f, radius * 0.16f, radius * 0.11f, fill)
            }

            VectorStickerType.DECOR_COFFEE -> {
                fill.color = Color.rgb(244, 240, 236)
                canvas.drawOval(RectF(-radius * 0.78f, radius * 0.42f, radius * 0.78f, radius * 0.74f), fill)
                stroke.color = Color.WHITE
                stroke.strokeWidth = radius * 0.12f
                canvas.drawArc(RectF(radius * 0.32f, -radius * 0.10f, radius * 0.80f, radius * 0.36f), -85f, 175f, false, stroke)
                fill.color = Color.rgb(255, 248, 242)
                val cup = Path().apply {
                    moveTo(-radius * 0.54f, -radius * 0.22f)
                    lineTo(radius * 0.54f, -radius * 0.22f)
                    cubicTo(radius * 0.48f, radius * 0.48f, radius * 0.28f, radius * 0.56f, 0f, radius * 0.56f)
                    cubicTo(-radius * 0.28f, radius * 0.56f, -radius * 0.48f, radius * 0.48f, -radius * 0.54f, -radius * 0.22f)
                    close()
                }
                canvas.drawPath(cup, fill)
                fill.color = Color.rgb(122, 72, 42)
                canvas.drawOval(RectF(-radius * 0.52f, -radius * 0.34f, radius * 0.52f, -radius * 0.08f), fill)
                drawHeart(canvas, 0f, -radius * 0.22f, radius * 0.12f, Color.rgb(255, 242, 224))
                stroke.color = Color.argb(200, 255, 255, 255)
                stroke.strokeWidth = radius * 0.06f
                canvas.drawArc(RectF(-radius * 0.30f, -radius * 0.84f, -radius * 0.06f, -radius * 0.44f), 90f, 180f, false, stroke)
                canvas.drawArc(RectF(radius * 0.06f, -radius * 0.88f, radius * 0.30f, -radius * 0.48f), -90f, 180f, false, stroke)
            }

            VectorStickerType.DECOR_PIZZA -> {
                val crust = Path().apply {
                    moveTo(-radius * 0.72f, -radius * 0.56f)
                    quadTo(0f, -radius * 0.86f, radius * 0.72f, -radius * 0.56f)
                    lineTo(0f, radius * 0.86f)
                    close()
                }
                fill.color = Color.rgb(255, 208, 68)
                canvas.drawPath(crust, fill)
                stroke.color = Color.rgb(206, 124, 38)
                stroke.strokeWidth = radius * 0.18f
                canvas.drawArc(RectF(-radius * 0.90f, -radius * 0.76f, radius * 0.90f, radius * 0.12f), 218f, 104f, false, stroke)
                fill.color = Color.rgb(218, 46, 38)
                canvas.drawCircle(-radius * 0.18f, -radius * 0.28f, radius * 0.14f, fill)
                canvas.drawCircle(radius * 0.20f, -radius * 0.18f, radius * 0.13f, fill)
                canvas.drawCircle(0f, radius * 0.20f, radius * 0.12f, fill)
            }

            VectorStickerType.DECOR_BOBA -> {
                stroke.color = Color.rgb(255, 96, 168)
                stroke.strokeWidth = radius * 0.11f
                canvas.drawLine(radius * 0.06f, -radius * 0.28f, radius * 0.28f, -radius * 0.88f, stroke)
                fill.color = Color.rgb(248, 224, 198)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.44f, -radius * 0.28f)
                    lineTo(radius * 0.44f, -radius * 0.28f)
                    lineTo(radius * 0.30f, radius * 0.76f)
                    lineTo(-radius * 0.30f, radius * 0.76f)
                    close()
                }, fill)
                fill.color = Color.rgb(255, 196, 148)
                canvas.drawRoundRect(RectF(-radius * 0.50f, -radius * 0.36f, radius * 0.50f, -radius * 0.20f), radius * 0.10f, radius * 0.10f, fill)
                fill.color = Color.rgb(42, 28, 24)
                for (bx in listOf(-radius * 0.16f, 0f, radius * 0.16f)) {
                    canvas.drawCircle(bx, radius * 0.62f, radius * 0.08f, fill)
                }
                canvas.drawCircle(-radius * 0.08f, radius * 0.44f, radius * 0.075f, fill)
                canvas.drawCircle(radius * 0.12f, radius * 0.46f, radius * 0.075f, fill)
            }

            VectorStickerType.DECOR_CAMERA -> {
                fill.color = Color.rgb(46, 50, 58)
                canvas.drawRoundRect(RectF(-radius * 0.82f, -radius * 0.50f, radius * 0.82f, radius * 0.58f), radius * 0.16f, radius * 0.16f, fill)
                fill.color = Color.rgb(228, 232, 238)
                canvas.drawRoundRect(RectF(-radius * 0.82f, -radius * 0.50f, radius * 0.82f, -radius * 0.18f), radius * 0.14f, radius * 0.14f, fill)
                fill.color = Color.rgb(232, 42, 54)
                canvas.drawCircle(-radius * 0.52f, -radius * 0.34f, radius * 0.08f, fill)
                fill.color = Color.rgb(28, 32, 38)
                canvas.drawCircle(radius * 0.06f, radius * 0.10f, radius * 0.36f, fill)
                fill.shader = RadialGradient(
                    radius * 0.06f, radius * 0.10f, radius * 0.28f,
                    intArrayOf(Color.rgb(86, 178, 255), Color.rgb(24, 38, 68)),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(radius * 0.06f, radius * 0.10f, radius * 0.25f, fill)
                fill.shader = null
            }

            VectorStickerType.DECOR_HEADPHONES -> {
                stroke.color = Color.rgb(72, 168, 255)
                stroke.strokeWidth = radius * 0.16f
                canvas.drawArc(RectF(-radius * 0.68f, -radius * 0.70f, radius * 0.68f, radius * 0.56f), 185f, 170f, false, stroke)
                fill.color = Color.rgb(38, 42, 56)
                canvas.drawRoundRect(RectF(-radius * 0.84f, -radius * 0.02f, -radius * 0.52f, radius * 0.58f), radius * 0.16f, radius * 0.16f, fill)
                canvas.drawRoundRect(RectF(radius * 0.52f, -radius * 0.02f, radius * 0.84f, radius * 0.58f), radius * 0.16f, radius * 0.16f, fill)
            }

            VectorStickerType.DECOR_SPEECH_CUTE -> drawBadgePill(canvas, radius, "CUTE!", Color.rgb(255, 72, 148), Color.WHITE)
            VectorStickerType.DECOR_SPEECH_VIBES -> drawBadgePill(canvas, radius, "VIBES", Color.rgb(22, 184, 152), Color.WHITE)
            VectorStickerType.DECOR_BADGE_100 -> drawBadgePill(canvas, radius, "100%", Color.rgb(233, 84, 32), Color.WHITE)
            else -> Unit
        }
    }

    private fun drawEmojiBase(canvas: Canvas, radius: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                -radius * 0.28f, -radius * 0.32f, radius * 1.25f,
                intArrayOf(Color.rgb(255, 240, 128), Color.rgb(255, 204, 48), Color.rgb(245, 148, 18)),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(0f, 0f, radius * 0.88f, fill)
        val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(85, 255, 255, 255)
        }
        canvas.drawOval(RectF(-radius * 0.48f, -radius * 0.74f, radius * 0.18f, -radius * 0.38f), shine)
    }

    private fun drawRosyCheeks(canvas: Canvas, radius: Float) {
        val blush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 255, 102, 142)
        }
        canvas.drawCircle(-radius * 0.50f, radius * 0.10f, radius * 0.14f, blush)
        canvas.drawCircle(radius * 0.50f, radius * 0.10f, radius * 0.14f, blush)
    }

    private fun drawHeart(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val path = Path().apply {
            moveTo(cx, cy + r * 0.78f)
            cubicTo(cx - r * 1.15f, cy + r * 0.10f, cx - r * 0.96f, cy - r * 0.78f, cx, cy - r * 0.28f)
            cubicTo(cx + r * 0.96f, cy - r * 0.78f, cx + r * 1.15f, cy + r * 0.10f, cx, cy + r * 0.78f)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawPath(path, paint)
    }

    private fun drawTearDrop(canvas: Canvas, cx: Float, cy: Float, r: Float, rotateDeg: Float) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(rotateDeg)
        val path = Path().apply {
            moveTo(0f, -r)
            cubicTo(r * 0.7f, -r * 0.1f, r * 0.72f, r * 0.8f, 0f, r * 0.8f)
            cubicTo(-r * 0.72f, r * 0.8f, -r * 0.7f, -r * 0.1f, 0f, -r)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 194, 255) }
        canvas.drawPath(path, paint)
        canvas.restore()
    }

    private fun drawFivePointStar(canvas: Canvas, cx: Float, cy: Float, outerR: Float, fillCol: Int, innerCol: Int) {
        drawStarPolygon(canvas, cx, cy, outerR, outerR * 0.45f, 5, fillCol)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = innerCol }
        canvas.drawCircle(cx, cy, outerR * 0.25f, p)
    }

    internal fun drawStarPolygon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerR: Float,
        innerR: Float,
        points: Int,
        color: Int,
    ) {
        val total = points * 2
        val path = Path()
        for (i in 0 until total) {
            val angle = Math.toRadians((-90.0 + i * (360.0 / total)))
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawPath(path, p)
    }

    private fun drawFourPointStar(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx, cy, cx + r, cy)
            quadTo(cx, cy, cx, cy + r)
            quadTo(cx, cy, cx - r, cy)
            quadTo(cx, cy, cx, cy - r)
            close()
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawPath(path, p)
    }

    internal fun drawCloud(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(cx - r * 0.45f, cy + r * 0.10f, r * 0.55f, p)
        canvas.drawCircle(cx + r * 0.45f, cy + r * 0.10f, r * 0.55f, p)
        canvas.drawCircle(cx, cy - r * 0.18f, r * 0.68f, p)
    }

    private fun drawBadgePill(canvas: Canvas, radius: Float, text: String, bgColor: Int, textColor: Int) {
        val rect = RectF(-radius * 0.88f, -radius * 0.46f, radius * 0.88f, radius * 0.46f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            setShadowLayer(max(4f, radius * 0.12f), 0f, radius * 0.08f, Color.argb(120, 0, 0, 0))
        }
        canvas.drawRoundRect(rect, radius * 0.36f, radius * 0.36f, bg)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = max(2f, radius * 0.07f)
        }
        canvas.drawRoundRect(rect, radius * 0.36f, radius * 0.36f, border)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = radius * 0.44f
        }
        val fm = tp.fontMetrics
        val textY = -(fm.ascent + fm.descent) / 2f
        canvas.drawText(text, 0f, textY, tp)
    }
}
