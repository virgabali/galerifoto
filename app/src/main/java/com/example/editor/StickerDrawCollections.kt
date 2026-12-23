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

internal object StickerDrawCollections {

    fun drawFlag(canvas: Canvas, type: VectorStickerType, radius: Float) {
        val w = radius * 1.72f
        val h = radius * 1.16f
        val rect = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)
        val corner = radius * 0.16f

        // Drop shadow + die-cut white border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            setShadowLayer(max(3f, radius * 0.08f), 0f, radius * 0.04f, Color.argb(110, 0, 0, 0))
        }
        val outer = RectF(rect.left - radius * 0.06f, rect.top - radius * 0.06f, rect.right + radius * 0.06f, rect.bottom + radius * 0.06f)
        canvas.drawRoundRect(outer, corner + radius * 0.04f, corner + radius * 0.04f, borderPaint)

        val clipPath = Path().apply {
            addRoundRect(rect, corner, corner, Path.Direction.CW)
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.save()
        canvas.clipPath(clipPath)

        when (type) {
            VectorStickerType.FLAG_INDONESIA -> {
                fill.color = Color.rgb(218, 28, 36)
                canvas.drawRect(rect.left, rect.top, rect.right, 0f, fill)
                fill.color = Color.rgb(248, 249, 252)
                canvas.drawRect(rect.left, 0f, rect.right, rect.bottom, fill)
            }

            VectorStickerType.FLAG_JAPAN -> {
                fill.color = Color.WHITE
                canvas.drawRect(rect, fill)
                fill.color = Color.rgb(188, 0, 45)
                canvas.drawCircle(0f, 0f, h * 0.30f, fill)
            }

            VectorStickerType.FLAG_SOUTH_KOREA -> {
                fill.color = Color.WHITE
                canvas.drawRect(rect, fill)
                val tr = h * 0.25f
                fill.color = Color.rgb(205, 46, 58)
                canvas.drawArc(RectF(-tr, -tr, tr, tr), 180f, 180f, true, fill)
                fill.color = Color.rgb(0, 71, 160)
                canvas.drawArc(RectF(-tr, -tr, tr, tr), 0f, 180f, true, fill)
                fill.color = Color.rgb(205, 46, 58)
                canvas.drawCircle(-tr * 0.5f, 0f, tr * 0.5f, fill)
                fill.color = Color.rgb(0, 71, 160)
                canvas.drawCircle(tr * 0.5f, 0f, tr * 0.5f, fill)
                // Four corner trigrams
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(24, 24, 28)
                    strokeWidth = h * 0.045f
                }
                val offsets = listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)
                offsets.forEach { (sx, sy) ->
                    canvas.save()
                    canvas.translate(sx * w * 0.30f, sy * h * 0.28f)
                    canvas.rotate(if (sx * sy > 0) 35f else -35f)
                    for (line in -1..1) {
                        val y = line * h * 0.07f
                        canvas.drawLine(-w * 0.08f, y, w * 0.08f, y, bar)
                    }
                    canvas.restore()
                }
            }

            VectorStickerType.FLAG_PALESTINE -> {
                val band = h / 3f
                fill.color = Color.rgb(18, 18, 22)
                canvas.drawRect(rect.left, rect.top, rect.right, rect.top + band, fill)
                fill.color = Color.WHITE
                canvas.drawRect(rect.left, rect.top + band, rect.right, rect.top + band * 2f, fill)
                fill.color = Color.rgb(0, 122, 61)
                canvas.drawRect(rect.left, rect.top + band * 2f, rect.right, rect.bottom, fill)
                fill.color = Color.rgb(206, 17, 38)
                canvas.drawPath(Path().apply {
                    moveTo(rect.left, rect.top)
                    lineTo(rect.left + w * 0.36f, 0f)
                    lineTo(rect.left, rect.bottom)
                    close()
                }, fill)
            }

            VectorStickerType.FLAG_MALAYSIA -> {
                val stripeH = h / 14f
                for (i in 0 until 14) {
                    fill.color = if (i % 2 == 0) Color.rgb(204, 0, 1) else Color.WHITE
                    canvas.drawRect(rect.left, rect.top + i * stripeH, rect.right, rect.top + (i + 1) * stripeH, fill)
                }
                fill.color = Color.rgb(1, 0, 102)
                canvas.drawRect(rect.left, rect.top, rect.left + w * 0.50f, rect.top + h * (8f / 14f), fill)
                // Crescent + 14-point star
                val cx = rect.left + w * 0.21f
                val cy = rect.top + h * 0.28f
                fill.color = Color.rgb(255, 204, 0)
                canvas.drawCircle(cx, cy, h * 0.16f, fill)
                fill.color = Color.rgb(1, 0, 102)
                canvas.drawCircle(cx + h * 0.055f, cy, h * 0.135f, fill)
                StickerCatalog.drawStarPolygon(canvas, cx + h * 0.14f, cy, h * 0.10f, h * 0.045f, 12, Color.rgb(255, 204, 0))
            }

            VectorStickerType.FLAG_SINGAPORE -> {
                fill.color = Color.rgb(239, 51, 64)
                canvas.drawRect(rect.left, rect.top, rect.right, 0f, fill)
                fill.color = Color.WHITE
                canvas.drawRect(rect.left, 0f, rect.right, rect.bottom, fill)
                val cx = rect.left + w * 0.22f
                val cy = rect.top + h * 0.25f
                fill.color = Color.WHITE
                canvas.drawCircle(cx, cy, h * 0.16f, fill)
                fill.color = Color.rgb(239, 51, 64)
                canvas.drawCircle(cx + h * 0.06f, cy, h * 0.145f, fill)
                for (i in 0 until 5) {
                    val a = Math.toRadians((-90.0 + i * 72.0))
                    val sx = cx + h * 0.09f + (cos(a) * h * 0.085f).toFloat()
                    val sy = cy + (sin(a) * h * 0.085f).toFloat()
                    StickerCatalog.drawStarPolygon(canvas, sx, sy, h * 0.036f, h * 0.015f, 5, Color.WHITE)
                }
            }

            VectorStickerType.FLAG_THAILAND -> {
                val u = h / 6f
                fill.color = Color.rgb(165, 25, 49)
                canvas.drawRect(rect.left, rect.top, rect.right, rect.bottom, fill)
                fill.color = Color.WHITE
                canvas.drawRect(rect.left, rect.top + u, rect.right, rect.bottom - u, fill)
                fill.color = Color.rgb(45, 42, 74)
                canvas.drawRect(rect.left, rect.top + u * 2f, rect.right, rect.bottom - u * 2f, fill)
            }

            VectorStickerType.FLAG_USA -> {
                val stripeH = h / 13f
                for (i in 0 until 13) {
                    fill.color = if (i % 2 == 0) Color.rgb(178, 34, 52) else Color.WHITE
                    canvas.drawRect(rect.left, rect.top + i * stripeH, rect.right, rect.top + (i + 1) * stripeH, fill)
                }
                val cw = w * 0.44f
                val ch = stripeH * 7f
                fill.color = Color.rgb(60, 59, 110)
                canvas.drawRect(rect.left, rect.top, rect.left + cw, rect.top + ch, fill)
                fill.color = Color.WHITE
                for (r in 0 until 4) {
                    for (c in 0 until 5) {
                        val sx = rect.left + cw * (0.12f + c * 0.19f)
                        val sy = rect.top + ch * (0.16f + r * 0.22f)
                        canvas.drawCircle(sx, sy, stripeH * 0.28f, fill)
                    }
                }
            }

            VectorStickerType.FLAG_UK -> {
                fill.color = Color.rgb(1, 33, 105)
                canvas.drawRect(rect, fill)
                val diagWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    strokeWidth = h * 0.19f
                }
                canvas.drawLine(rect.left, rect.top, rect.right, rect.bottom, diagWhite)
                canvas.drawLine(rect.right, rect.top, rect.left, rect.bottom, diagWhite)
                val diagRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(200, 16, 46)
                    strokeWidth = h * 0.085f
                }
                canvas.drawLine(rect.left, rect.top, rect.right, rect.bottom, diagRed)
                canvas.drawLine(rect.right, rect.top, rect.left, rect.bottom, diagRed)
                fill.color = Color.WHITE
                canvas.drawRect(rect.left, -h * 0.16f, rect.right, h * 0.16f, fill)
                canvas.drawRect(-w * 0.10f, rect.top, w * 0.10f, rect.bottom, fill)
                fill.color = Color.rgb(200, 16, 46)
                canvas.drawRect(rect.left, -h * 0.095f, rect.right, h * 0.095f, fill)
                canvas.drawRect(-w * 0.06f, rect.top, w * 0.06f, rect.bottom, fill)
            }

            VectorStickerType.FLAG_FRANCE -> {
                val bw = w / 3f
                fill.color = Color.rgb(0, 85, 164)
                canvas.drawRect(rect.left, rect.top, rect.left + bw, rect.bottom, fill)
                fill.color = Color.WHITE
                canvas.drawRect(rect.left + bw, rect.top, rect.left + bw * 2f, rect.bottom, fill)
                fill.color = Color.rgb(239, 65, 53)
                canvas.drawRect(rect.left + bw * 2f, rect.top, rect.right, rect.bottom, fill)
            }

            VectorStickerType.FLAG_GERMANY -> {
                val bh = h / 3f
                fill.color = Color.rgb(20, 20, 22)
                canvas.drawRect(rect.left, rect.top, rect.right, rect.top + bh, fill)
                fill.color = Color.rgb(221, 0, 0)
                canvas.drawRect(rect.left, rect.top + bh, rect.right, rect.top + bh * 2f, fill)
                fill.color = Color.rgb(255, 206, 0)
                canvas.drawRect(rect.left, rect.top + bh * 2f, rect.right, rect.bottom, fill)
            }

            VectorStickerType.FLAG_ITALY -> {
                val bw = w / 3f
                fill.color = Color.rgb(0, 146, 70)
                canvas.drawRect(rect.left, rect.top, rect.left + bw, rect.bottom, fill)
                fill.color = Color.WHITE
                canvas.drawRect(rect.left + bw, rect.top, rect.left + bw * 2f, rect.bottom, fill)
                fill.color = Color.rgb(206, 43, 55)
                canvas.drawRect(rect.left + bw * 2f, rect.top, rect.right, rect.bottom, fill)
            }

            VectorStickerType.FLAG_TURKEY -> {
                fill.color = Color.rgb(227, 10, 23)
                canvas.drawRect(rect, fill)
                fill.color = Color.WHITE
                canvas.drawCircle(-w * 0.12f, 0f, h * 0.25f, fill)
                fill.color = Color.rgb(227, 10, 23)
                canvas.drawCircle(-w * 0.05f, 0f, h * 0.20f, fill)
                StickerCatalog.drawStarPolygon(canvas, w * 0.18f, 0f, h * 0.12f, h * 0.048f, 5, Color.WHITE)
            }

            VectorStickerType.FLAG_BRAZIL -> {
                fill.color = Color.rgb(0, 156, 59)
                canvas.drawRect(rect, fill)
                fill.color = Color.rgb(255, 223, 0)
                canvas.drawPath(Path().apply {
                    moveTo(0f, rect.top + h * 0.13f)
                    lineTo(rect.right - w * 0.12f, 0f)
                    lineTo(0f, rect.bottom - h * 0.13f)
                    lineTo(rect.left + w * 0.12f, 0f)
                    close()
                }, fill)
                fill.color = Color.rgb(0, 39, 118)
                canvas.drawCircle(0f, 0f, h * 0.21f, fill)
                val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = h * 0.042f
                }
                canvas.drawArc(RectF(-h * 0.24f, -h * 0.10f, h * 0.24f, h * 0.22f), 205f, 130f, false, arc)
            }

            VectorStickerType.FLAG_SWITZERLAND -> {
                fill.color = Color.rgb(218, 41, 28)
                canvas.drawRect(rect, fill)
                fill.color = Color.WHITE
                canvas.drawRect(-w * 0.09f, -h * 0.30f, w * 0.09f, h * 0.30f, fill)
                canvas.drawRect(-h * 0.30f, -h * 0.09f, h * 0.30f, h * 0.09f, fill)
            }

            else -> Unit
        }

        // Subtle satin shine over flag
        val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                intArrayOf(Color.argb(46, 255, 255, 255), Color.TRANSPARENT, Color.argb(34, 0, 0, 0)),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(rect, shine)
        canvas.restore()
    }

    fun drawAction(canvas: Canvas, type: VectorStickerType, radius: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (type) {
            VectorStickerType.ACTION_POW -> drawComicBurst(canvas, radius, "POW!", Color.rgb(255, 214, 34), Color.rgb(232, 34, 62))
            VectorStickerType.ACTION_BOOM -> drawComicBurst(canvas, radius, "BOOM!", Color.rgb(255, 118, 36), Color.rgb(34, 32, 44))
            VectorStickerType.ACTION_WOW -> drawComicBurst(canvas, radius, "WOW!", Color.rgb(66, 214, 255), Color.rgb(44, 26, 118))
            VectorStickerType.ACTION_OMG -> drawComicBurst(canvas, radius, "OMG!", Color.rgb(255, 92, 168), Color.rgb(255, 248, 224))

            VectorStickerType.ACTION_BOLT -> {
                val bolt = Path().apply {
                    moveTo(radius * 0.16f, -radius * 0.90f)
                    lineTo(-radius * 0.48f, radius * 0.04f)
                    lineTo(-radius * 0.04f, radius * 0.04f)
                    lineTo(-radius * 0.24f, radius * 0.90f)
                    lineTo(radius * 0.50f, -radius * 0.08f)
                    lineTo(radius * 0.04f, -radius * 0.08f)
                    close()
                }
                stroke.color = Color.WHITE
                stroke.strokeWidth = radius * 0.13f
                canvas.drawPath(bolt, stroke)
                fill.shader = LinearGradient(0f, -radius, 0f, radius, Color.rgb(255, 238, 72), Color.rgb(255, 146, 18), Shader.TileMode.CLAMP)
                canvas.drawPath(bolt, fill)
                fill.shader = null
            }

            VectorStickerType.ACTION_ROCKET -> {
                canvas.save()
                canvas.rotate(-35f)
                // Exhaust flame
                fill.color = Color.rgb(255, 128, 28)
                canvas.drawOval(RectF(-radius * 0.18f, radius * 0.40f, radius * 0.18f, radius * 0.92f), fill)
                fill.color = Color.rgb(255, 228, 86)
                canvas.drawOval(RectF(-radius * 0.10f, radius * 0.42f, radius * 0.10f, radius * 0.76f), fill)
                // Fins
                fill.color = Color.rgb(232, 48, 66)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.24f, radius * 0.12f)
                    lineTo(-radius * 0.52f, radius * 0.54f)
                    lineTo(-radius * 0.16f, radius * 0.46f)
                    close()
                }, fill)
                canvas.drawPath(Path().apply {
                    moveTo(radius * 0.24f, radius * 0.12f)
                    lineTo(radius * 0.52f, radius * 0.54f)
                    lineTo(radius * 0.16f, radius * 0.46f)
                    close()
                }, fill)
                // Body
                fill.color = Color.rgb(244, 246, 252)
                canvas.drawOval(RectF(-radius * 0.28f, -radius * 0.78f, radius * 0.28f, radius * 0.54f), fill)
                // Nose cone
                fill.color = Color.rgb(232, 48, 66)
                canvas.drawArc(RectF(-radius * 0.26f, -radius * 0.78f, radius * 0.26f, -radius * 0.22f), 180f, 180f, true, fill)
                // Window
                fill.color = Color.rgb(66, 178, 255)
                canvas.drawCircle(0f, -radius * 0.14f, radius * 0.13f, fill)
                canvas.restore()
            }

            VectorStickerType.ACTION_TROPHY -> {
                stroke.color = Color.rgb(238, 166, 22)
                stroke.strokeWidth = radius * 0.10f
                canvas.drawArc(RectF(-radius * 0.76f, -radius * 0.56f, -radius * 0.34f, 0f), 90f, 180f, false, stroke)
                canvas.drawArc(RectF(radius * 0.34f, -radius * 0.56f, radius * 0.76f, 0f), -90f, 180f, false, stroke)
                fill.shader = LinearGradient(0f, -radius * 0.7f, 0f, radius * 0.5f, Color.rgb(255, 234, 96), Color.rgb(232, 146, 18), Shader.TileMode.CLAMP)
                val cup = Path().apply {
                    moveTo(-radius * 0.50f, -radius * 0.68f)
                    lineTo(radius * 0.50f, -radius * 0.68f)
                    cubicTo(radius * 0.46f, radius * 0.14f, radius * 0.18f, radius * 0.28f, 0f, radius * 0.30f)
                    cubicTo(-radius * 0.18f, radius * 0.28f, -radius * 0.46f, radius * 0.14f, -radius * 0.50f, -radius * 0.68f)
                    close()
                }
                canvas.drawPath(cup, fill)
                canvas.drawRect(-radius * 0.12f, radius * 0.28f, radius * 0.12f, radius * 0.58f, fill)
                fill.shader = null
                fill.color = Color.rgb(112, 68, 32)
                canvas.drawRoundRect(RectF(-radius * 0.42f, radius * 0.56f, radius * 0.42f, radius * 0.80f), radius * 0.08f, radius * 0.08f, fill)
                StickerCatalog.drawStarPolygon(canvas, 0f, -radius * 0.24f, radius * 0.18f, radius * 0.08f, 5, Color.WHITE)
            }

            VectorStickerType.ACTION_TARGET -> {
                fill.color = Color.rgb(235, 42, 58)
                canvas.drawCircle(0f, 0f, radius * 0.82f, fill)
                fill.color = Color.WHITE
                canvas.drawCircle(0f, 0f, radius * 0.56f, fill)
                fill.color = Color.rgb(235, 42, 58)
                canvas.drawCircle(0f, 0f, radius * 0.30f, fill)
                // Dart arrow
                stroke.color = Color.rgb(34, 42, 58)
                stroke.strokeWidth = radius * 0.08f
                canvas.drawLine(0f, 0f, radius * 0.68f, -radius * 0.68f, stroke)
                fill.color = Color.rgb(52, 168, 255)
                canvas.drawCircle(radius * 0.68f, -radius * 0.68f, radius * 0.12f, fill)
            }

            VectorStickerType.ACTION_CHECK_BADGE -> {
                fill.color = Color.rgb(29, 155, 240)
                for (i in 0 until 12) {
                    val a = Math.toRadians(i * 30.0)
                    canvas.drawCircle((cos(a) * radius * 0.66f).toFloat(), (sin(a) * radius * 0.66f).toFloat(), radius * 0.22f, fill)
                }
                canvas.drawCircle(0f, 0f, radius * 0.66f, fill)
                stroke.color = Color.WHITE
                stroke.strokeWidth = radius * 0.15f
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.30f, 0f)
                    lineTo(-radius * 0.06f, radius * 0.24f)
                    lineTo(radius * 0.34f, -radius * 0.24f)
                }, stroke)
            }

            else -> Unit
        }
    }

    fun drawFlowerOrNature(canvas: Canvas, type: VectorStickerType, radius: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (type) {
            VectorStickerType.FLOWER_SAKURA -> {
                for (i in 0 until 5) {
                    canvas.save()
                    canvas.rotate(i * 72f)
                    val petal = Path().apply {
                        moveTo(0f, 0f)
                        cubicTo(-radius * 0.38f, -radius * 0.34f, -radius * 0.36f, -radius * 0.86f, -radius * 0.08f, -radius * 0.86f)
                        lineTo(0f, -radius * 0.72f)
                        lineTo(radius * 0.08f, -radius * 0.86f)
                        cubicTo(radius * 0.36f, -radius * 0.86f, radius * 0.38f, -radius * 0.34f, 0f, 0f)
                        close()
                    }
                    fill.color = Color.rgb(255, 184, 214)
                    canvas.drawPath(petal, fill)
                    canvas.restore()
                }
                fill.color = Color.rgb(255, 214, 72)
                canvas.drawCircle(0f, 0f, radius * 0.16f, fill)
            }

            VectorStickerType.FLOWER_SUNFLOWER -> {
                for (i in 0 until 12) {
                    canvas.save()
                    canvas.rotate(i * 30f)
                    fill.color = if (i % 2 == 0) Color.rgb(255, 208, 36) else Color.rgb(245, 174, 18)
                    canvas.drawOval(RectF(-radius * 0.18f, -radius * 0.90f, radius * 0.18f, -radius * 0.22f), fill)
                    canvas.restore()
                }
                fill.color = Color.rgb(102, 58, 28)
                canvas.drawCircle(0f, 0f, radius * 0.38f, fill)
                fill.color = Color.rgb(142, 86, 44)
                canvas.drawCircle(-radius * 0.10f, -radius * 0.10f, radius * 0.10f, fill)
            }

            VectorStickerType.FLOWER_ROSE -> {
                // Stem & leaves
                stroke.color = Color.rgb(42, 148, 72)
                stroke.strokeWidth = radius * 0.10f
                canvas.drawLine(0f, radius * 0.10f, 0f, radius * 0.88f, stroke)
                fill.color = Color.rgb(66, 178, 88)
                canvas.drawOval(RectF(-radius * 0.46f, radius * 0.36f, 0f, radius * 0.60f), fill)
                canvas.drawOval(RectF(0f, radius * 0.44f, radius * 0.46f, radius * 0.68f), fill)
                // Rose petals
                fill.color = Color.rgb(218, 28, 66)
                canvas.drawCircle(0f, -radius * 0.26f, radius * 0.48f, fill)
                fill.color = Color.rgb(245, 58, 96)
                canvas.drawCircle(-radius * 0.12f, -radius * 0.32f, radius * 0.34f, fill)
                fill.color = Color.rgb(255, 118, 148)
                canvas.drawCircle(radius * 0.06f, -radius * 0.28f, radius * 0.22f, fill)
                stroke.color = Color.rgb(154, 12, 42)
                stroke.strokeWidth = radius * 0.055f
                canvas.drawArc(RectF(-radius * 0.22f, -radius * 0.46f, radius * 0.22f, -radius * 0.04f), 20f, 250f, false, stroke)
            }

            VectorStickerType.FLOWER_TULIP -> {
                stroke.color = Color.rgb(46, 156, 78)
                stroke.strokeWidth = radius * 0.10f
                canvas.drawLine(0f, 0f, 0f, radius * 0.86f, stroke)
                fill.color = Color.rgb(72, 186, 98)
                canvas.drawPath(Path().apply {
                    moveTo(0f, radius * 0.80f)
                    quadTo(-radius * 0.46f, radius * 0.42f, -radius * 0.40f, radius * 0.16f)
                    quadTo(-radius * 0.10f, radius * 0.38f, 0f, radius * 0.80f)
                    close()
                }, fill)
                fill.color = Color.rgb(255, 92, 146)
                val cup = Path().apply {
                    moveTo(-radius * 0.44f, -radius * 0.64f)
                    lineTo(-radius * 0.20f, -radius * 0.42f)
                    lineTo(0f, -radius * 0.76f)
                    lineTo(radius * 0.20f, -radius * 0.42f)
                    lineTo(radius * 0.44f, -radius * 0.64f)
                    cubicTo(radius * 0.48f, radius * 0.14f, -radius * 0.48f, radius * 0.14f, -radius * 0.44f, -radius * 0.64f)
                    close()
                }
                canvas.drawPath(cup, fill)
            }

            VectorStickerType.FLOWER_DAISY -> {
                for (i in 0 until 8) {
                    canvas.save()
                    canvas.rotate(i * 45f)
                    fill.color = Color.WHITE
                    canvas.drawOval(RectF(-radius * 0.20f, -radius * 0.86f, radius * 0.20f, -radius * 0.16f), fill)
                    canvas.restore()
                }
                fill.color = Color.rgb(255, 206, 48)
                canvas.drawCircle(0f, 0f, radius * 0.28f, fill)
            }

            VectorStickerType.FLOWER_HIBISCUS -> {
                for (i in 0 until 5) {
                    canvas.save()
                    canvas.rotate(i * 72f)
                    fill.shader = LinearGradient(0f, 0f, 0f, -radius * 0.88f, Color.rgb(255, 194, 48), Color.rgb(255, 48, 108), Shader.TileMode.CLAMP)
                    canvas.drawOval(RectF(-radius * 0.34f, -radius * 0.88f, radius * 0.34f, -radius * 0.08f), fill)
                    canvas.restore()
                }
                fill.shader = null
                stroke.color = Color.rgb(255, 236, 128)
                stroke.strokeWidth = radius * 0.07f
                canvas.drawLine(0f, 0f, radius * 0.28f, -radius * 0.48f, stroke)
                fill.color = Color.rgb(255, 214, 48)
                canvas.drawCircle(radius * 0.28f, -radius * 0.48f, radius * 0.08f, fill)
            }

            VectorStickerType.FLOWER_LEAF -> {
                fill.color = Color.rgb(42, 178, 92)
                val leaf = Path().apply {
                    moveTo(-radius * 0.62f, radius * 0.62f)
                    cubicTo(-radius * 0.72f, -radius * 0.36f, radius * 0.10f, -radius * 0.82f, radius * 0.76f, -radius * 0.76f)
                    cubicTo(radius * 0.82f, -radius * 0.10f, radius * 0.36f, radius * 0.72f, -radius * 0.62f, radius * 0.62f)
                    close()
                }
                canvas.drawPath(leaf, fill)
                stroke.color = Color.rgb(188, 245, 196)
                stroke.strokeWidth = radius * 0.06f
                canvas.drawLine(-radius * 0.68f, radius * 0.68f, radius * 0.56f, -radius * 0.56f, stroke)
            }

            VectorStickerType.FLOWER_CACTUS -> {
                // Pot
                fill.color = Color.rgb(218, 108, 56)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.44f, radius * 0.36f)
                    lineTo(radius * 0.44f, radius * 0.36f)
                    lineTo(radius * 0.34f, radius * 0.84f)
                    lineTo(-radius * 0.34f, radius * 0.84f)
                    close()
                }, fill)
                // Cactus arms + body
                fill.color = Color.rgb(58, 178, 92)
                canvas.drawRoundRect(RectF(-radius * 0.22f, -radius * 0.64f, radius * 0.22f, radius * 0.38f), radius * 0.22f, radius * 0.22f, fill)
                canvas.drawRoundRect(RectF(-radius * 0.54f, -radius * 0.34f, -radius * 0.18f, radius * 0.08f), radius * 0.14f, radius * 0.14f, fill)
                canvas.drawRoundRect(RectF(radius * 0.18f, -radius * 0.44f, radius * 0.54f, -radius * 0.02f), radius * 0.14f, radius * 0.14f, fill)
                // Cute pink blossom on top
                fill.color = Color.rgb(255, 102, 168)
                canvas.drawCircle(0f, -radius * 0.68f, radius * 0.14f, fill)
            }

            VectorStickerType.NATURE_RAINBOW -> {
                val bands = listOf(
                    Color.rgb(255, 86, 108),
                    Color.rgb(255, 178, 56),
                    Color.rgb(92, 214, 138),
                    Color.rgb(72, 178, 255),
                )
                val step = radius * 0.14f
                bands.forEachIndexed { idx, col ->
                    val r = radius * 0.76f - idx * step
                    stroke.color = col
                    stroke.strokeWidth = step * 0.96f
                    canvas.drawArc(RectF(-r, -r * 0.75f, r, r * 0.95f), 180f, 180f, false, stroke)
                }
                StickerCatalog.drawCloud(canvas, -radius * 0.56f, radius * 0.18f, radius * 0.30f)
                StickerCatalog.drawCloud(canvas, radius * 0.56f, radius * 0.18f, radius * 0.30f)
            }

            VectorStickerType.NATURE_SUNBURST -> {
                fill.shader = LinearGradient(
                    0f, -radius * 0.8f, 0f, radius * 0.8f,
                    intArrayOf(Color.rgb(255, 224, 72), Color.rgb(255, 96, 72), Color.rgb(172, 42, 168)),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(0f, 0f, radius * 0.78f, fill)
                fill.shader = null
                fill.color = Color.argb(190, 255, 255, 255)
                canvas.drawRect(-radius * 0.70f, radius * 0.14f, radius * 0.70f, radius * 0.22f, fill)
                canvas.drawRect(-radius * 0.62f, radius * 0.32f, radius * 0.62f, radius * 0.40f, fill)
                canvas.drawRect(-radius * 0.46f, radius * 0.50f, radius * 0.46f, radius * 0.56f, fill)
            }

            else -> Unit
        }
    }

    fun drawVehicle(canvas: Canvas, type: VectorStickerType, radius: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (type) {
            VectorStickerType.VEHICLE_CAR -> {
                fill.color = Color.rgb(235, 64, 58)
                canvas.drawRoundRect(RectF(-radius * 0.84f, 0f, radius * 0.84f, radius * 0.44f), radius * 0.18f, radius * 0.18f, fill)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.54f, 0f)
                    lineTo(-radius * 0.34f, -radius * 0.40f)
                    lineTo(radius * 0.30f, -radius * 0.40f)
                    lineTo(radius * 0.54f, 0f)
                    close()
                }, fill)
                fill.color = Color.rgb(172, 224, 255)
                canvas.drawRoundRect(RectF(-radius * 0.30f, -radius * 0.32f, radius * 0.28f, -radius * 0.04f), radius * 0.08f, radius * 0.08f, fill)
                drawWheels(canvas, -radius * 0.48f, radius * 0.44f, radius * 0.48f, radius * 0.44f, radius * 0.18f)
            }

            VectorStickerType.VEHICLE_SPORTS_CAR -> {
                fill.color = Color.rgb(255, 196, 28)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.88f, radius * 0.34f)
                    lineTo(-radius * 0.82f, -radius * 0.02f)
                    lineTo(-radius * 0.42f, -radius * 0.10f)
                    lineTo(-radius * 0.12f, -radius * 0.38f)
                    lineTo(radius * 0.32f, -radius * 0.38f)
                    lineTo(radius * 0.56f, -radius * 0.06f)
                    lineTo(radius * 0.88f, radius * 0.08f)
                    lineTo(radius * 0.86f, radius * 0.38f)
                    close()
                }, fill)
                fill.color = Color.rgb(34, 42, 58)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.10f, -radius * 0.30f)
                    lineTo(radius * 0.26f, -radius * 0.30f)
                    lineTo(radius * 0.44f, -radius * 0.08f)
                    lineTo(-radius * 0.28f, -radius * 0.08f)
                    close()
                }, fill)
                drawWheels(canvas, -radius * 0.50f, radius * 0.40f, radius * 0.50f, radius * 0.40f, radius * 0.18f)
            }

            VectorStickerType.VEHICLE_VESPA -> {
                drawWheels(canvas, -radius * 0.48f, radius * 0.44f, radius * 0.48f, radius * 0.44f, radius * 0.18f)
                fill.color = Color.rgb(52, 188, 178)
                canvas.drawOval(RectF(-radius * 0.66f, -radius * 0.04f, -radius * 0.06f, radius * 0.42f), fill)
                canvas.drawRoundRect(RectF(-radius * 0.20f, radius * 0.20f, radius * 0.38f, radius * 0.40f), radius * 0.10f, radius * 0.10f, fill)
                stroke.color = Color.rgb(52, 188, 178)
                stroke.strokeWidth = radius * 0.16f
                canvas.drawLine(radius * 0.36f, radius * 0.32f, radius * 0.28f, -radius * 0.44f, stroke)
                fill.color = Color.rgb(122, 68, 36)
                canvas.drawRoundRect(RectF(-radius * 0.52f, -radius * 0.12f, -radius * 0.08f, radius * 0.04f), radius * 0.08f, radius * 0.08f, fill)
                fill.color = Color.rgb(255, 224, 96)
                canvas.drawCircle(radius * 0.36f, -radius * 0.36f, radius * 0.11f, fill)
            }

            VectorStickerType.VEHICLE_BICYCLE -> {
                stroke.color = Color.rgb(42, 48, 56)
                stroke.strokeWidth = radius * 0.07f
                canvas.drawCircle(-radius * 0.48f, radius * 0.26f, radius * 0.28f, stroke)
                canvas.drawCircle(radius * 0.48f, radius * 0.26f, radius * 0.28f, stroke)
                stroke.color = Color.rgb(255, 108, 56)
                stroke.strokeWidth = radius * 0.08f
                canvas.drawLine(-radius * 0.48f, radius * 0.26f, -radius * 0.06f, radius * 0.26f, stroke)
                canvas.drawLine(-radius * 0.06f, radius * 0.26f, radius * 0.26f, -radius * 0.22f, stroke)
                canvas.drawLine(radius * 0.48f, radius * 0.26f, radius * 0.20f, -radius * 0.34f, stroke)
                canvas.drawLine(-radius * 0.48f, radius * 0.26f, -radius * 0.22f, -radius * 0.22f, stroke)
                canvas.drawLine(-radius * 0.22f, -radius * 0.22f, radius * 0.26f, -radius * 0.22f, stroke)
            }

            VectorStickerType.VEHICLE_BUS -> {
                fill.color = Color.rgb(255, 194, 34)
                canvas.drawRoundRect(RectF(-radius * 0.84f, -radius * 0.46f, radius * 0.84f, radius * 0.38f), radius * 0.16f, radius * 0.16f, fill)
                fill.color = Color.rgb(164, 218, 255)
                for (i in -1..1) {
                    val x = i * radius * 0.50f
                    canvas.drawRoundRect(RectF(x - radius * 0.20f, -radius * 0.34f, x + radius * 0.20f, 0f), radius * 0.06f, radius * 0.06f, fill)
                }
                drawWheels(canvas, -radius * 0.48f, radius * 0.42f, radius * 0.48f, radius * 0.42f, radius * 0.17f)
            }

            VectorStickerType.VEHICLE_TRAIN -> {
                fill.color = Color.rgb(244, 246, 252)
                canvas.drawRoundRect(RectF(-radius * 0.88f, -radius * 0.36f, radius * 0.88f, radius * 0.34f), radius * 0.28f, radius * 0.28f, fill)
                fill.color = Color.rgb(36, 118, 224)
                canvas.drawRect(-radius * 0.84f, radius * 0.08f, radius * 0.84f, radius * 0.22f, fill)
                fill.color = Color.rgb(34, 42, 58)
                canvas.drawRoundRect(RectF(radius * 0.34f, -radius * 0.24f, radius * 0.72f, 0f), radius * 0.08f, radius * 0.08f, fill)
                canvas.drawRoundRect(RectF(-radius * 0.56f, -radius * 0.22f, radius * 0.20f, 0f), radius * 0.06f, radius * 0.06f, fill)
                fill.color = Color.rgb(120, 128, 142)
                canvas.drawRect(-radius * 0.90f, radius * 0.38f, radius * 0.90f, radius * 0.46f, fill)
            }

            VectorStickerType.VEHICLE_AIRPLANE -> {
                canvas.save()
                canvas.rotate(-28f)
                fill.color = Color.rgb(244, 248, 255)
                // Wings & tail
                fill.color = Color.rgb(68, 162, 248)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.10f, -radius * 0.12f)
                    lineTo(-radius * 0.44f, -radius * 0.74f)
                    lineTo(-radius * 0.18f, -radius * 0.74f)
                    lineTo(radius * 0.22f, -radius * 0.10f)
                    close()
                }, fill)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.10f, radius * 0.12f)
                    lineTo(-radius * 0.44f, radius * 0.74f)
                    lineTo(-radius * 0.18f, radius * 0.74f)
                    lineTo(radius * 0.22f, radius * 0.10f)
                    close()
                }, fill)
                fill.color = Color.rgb(246, 248, 252)
                canvas.drawOval(RectF(-radius * 0.84f, -radius * 0.16f, radius * 0.88f, radius * 0.16f), fill)
                fill.color = Color.rgb(36, 52, 82)
                canvas.drawArc(RectF(radius * 0.42f, -radius * 0.10f, radius * 0.80f, radius * 0.10f), -60f, 120f, true, fill)
                canvas.restore()
            }

            VectorStickerType.VEHICLE_HELICOPTER -> {
                stroke.color = Color.rgb(220, 228, 238)
                stroke.strokeWidth = radius * 0.08f
                canvas.drawLine(-radius * 0.76f, -radius * 0.52f, radius * 0.76f, -radius * 0.52f, stroke)
                canvas.drawLine(0f, -radius * 0.52f, 0f, -radius * 0.28f, stroke)
                canvas.drawLine(-radius * 0.36f, radius * 0.48f, radius * 0.48f, radius * 0.48f, stroke)
                fill.color = Color.rgb(46, 184, 128)
                canvas.drawRoundRect(RectF(-radius * 0.78f, -radius * 0.12f, -radius * 0.18f, radius * 0.04f), radius * 0.06f, radius * 0.06f, fill)
                canvas.drawOval(RectF(-radius * 0.32f, -radius * 0.30f, radius * 0.62f, radius * 0.34f), fill)
                fill.color = Color.rgb(172, 228, 255)
                canvas.drawArc(RectF(radius * 0.04f, -radius * 0.24f, radius * 0.56f, radius * 0.16f), -90f, 140f, true, fill)
            }

            VectorStickerType.VEHICLE_SAILBOAT -> {
                fill.color = Color.WHITE
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.04f, -radius * 0.78f)
                    lineTo(-radius * 0.04f, radius * 0.22f)
                    lineTo(-radius * 0.64f, radius * 0.22f)
                    close()
                }, fill)
                fill.color = Color.rgb(255, 118, 92)
                canvas.drawPath(Path().apply {
                    moveTo(radius * 0.04f, -radius * 0.62f)
                    lineTo(radius * 0.04f, radius * 0.22f)
                    lineTo(radius * 0.58f, radius * 0.22f)
                    close()
                }, fill)
                fill.color = Color.rgb(142, 82, 42)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.78f, radius * 0.28f)
                    lineTo(radius * 0.78f, radius * 0.28f)
                    lineTo(radius * 0.54f, radius * 0.64f)
                    lineTo(-radius * 0.54f, radius * 0.64f)
                    close()
                }, fill)
                stroke.color = Color.rgb(66, 178, 248)
                stroke.strokeWidth = radius * 0.09f
                canvas.drawLine(-radius * 0.84f, radius * 0.74f, radius * 0.84f, radius * 0.74f, stroke)
            }

            VectorStickerType.VEHICLE_CAMPER -> {
                fill.color = Color.rgb(255, 148, 86)
                canvas.drawRoundRect(RectF(-radius * 0.82f, -radius * 0.44f, radius * 0.82f, radius * 0.36f), radius * 0.22f, radius * 0.22f, fill)
                fill.color = Color.rgb(255, 246, 232)
                canvas.drawRoundRect(RectF(-radius * 0.80f, -radius * 0.42f, radius * 0.80f, 0f), radius * 0.20f, radius * 0.20f, fill)
                fill.color = Color.rgb(154, 214, 255)
                canvas.drawRoundRect(RectF(-radius * 0.52f, -radius * 0.30f, -radius * 0.04f, -radius * 0.06f), radius * 0.06f, radius * 0.06f, fill)
                canvas.drawRoundRect(RectF(radius * 0.14f, -radius * 0.30f, radius * 0.64f, -radius * 0.06f), radius * 0.06f, radius * 0.06f, fill)
                drawWheels(canvas, -radius * 0.46f, radius * 0.40f, radius * 0.46f, radius * 0.40f, radius * 0.17f)
            }

            else -> Unit
        }
    }

    fun drawBuilding(canvas: Canvas, type: VectorStickerType, radius: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (type) {
            VectorStickerType.BUILDING_HOUSE -> {
                fill.color = Color.rgb(255, 242, 220)
                canvas.drawRect(-radius * 0.58f, -radius * 0.06f, radius * 0.58f, radius * 0.72f, fill)
                fill.color = Color.rgb(224, 72, 56)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.76f, 0f)
                    lineTo(0f, -radius * 0.68f)
                    lineTo(radius * 0.76f, 0f)
                    close()
                }, fill)
                fill.color = Color.rgb(132, 78, 42)
                canvas.drawRoundRect(RectF(-radius * 0.16f, radius * 0.22f, radius * 0.16f, radius * 0.72f), radius * 0.06f, radius * 0.06f, fill)
                fill.color = Color.rgb(122, 198, 255)
                canvas.drawRect(-radius * 0.44f, radius * 0.16f, -radius * 0.24f, radius * 0.40f, fill)
                canvas.drawRect(radius * 0.24f, radius * 0.16f, radius * 0.44f, radius * 0.40f, fill)
            }

            VectorStickerType.BUILDING_TORII -> {
                fill.color = Color.rgb(226, 42, 42)
                canvas.drawRect(-radius * 0.48f, -radius * 0.46f, -radius * 0.32f, radius * 0.76f, fill)
                canvas.drawRect(radius * 0.32f, -radius * 0.46f, radius * 0.48f, radius * 0.76f, fill)
                canvas.drawRect(-radius * 0.68f, -radius * 0.26f, radius * 0.68f, -radius * 0.12f, fill)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.86f, -radius * 0.66f)
                    quadTo(0f, -radius * 0.48f, radius * 0.86f, -radius * 0.66f)
                    lineTo(radius * 0.76f, -radius * 0.42f)
                    lineTo(-radius * 0.76f, -radius * 0.42f)
                    close()
                }, fill)
                fill.color = Color.rgb(28, 30, 36)
                canvas.drawRect(-radius * 0.56f, radius * 0.64f, -radius * 0.24f, radius * 0.78f, fill)
                canvas.drawRect(radius * 0.24f, radius * 0.64f, radius * 0.56f, radius * 0.78f, fill)
            }

            VectorStickerType.BUILDING_CASTLE -> {
                fill.color = Color.rgb(228, 224, 236)
                canvas.drawRect(-radius * 0.64f, -radius * 0.12f, radius * 0.64f, radius * 0.74f, fill)
                canvas.drawRect(-radius * 0.24f, -radius * 0.46f, radius * 0.24f, radius * 0.74f, fill)
                fill.color = Color.rgb(72, 128, 232)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.70f, -radius * 0.12f); lineTo(-radius * 0.46f, -radius * 0.54f); lineTo(-radius * 0.22f, -radius * 0.12f); close()
                }, fill)
                canvas.drawPath(Path().apply {
                    moveTo(radius * 0.22f, -radius * 0.12f); lineTo(radius * 0.46f, -radius * 0.54f); lineTo(radius * 0.70f, -radius * 0.12f); close()
                }, fill)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.28f, -radius * 0.46f); lineTo(0f, -radius * 0.88f); lineTo(radius * 0.28f, -radius * 0.46f); close()
                }, fill)
                fill.color = Color.rgb(112, 72, 42)
                canvas.drawRoundRect(RectF(-radius * 0.16f, radius * 0.30f, radius * 0.16f, radius * 0.74f), radius * 0.16f, radius * 0.16f, fill)
            }

            VectorStickerType.BUILDING_MOSQUE -> {
                fill.color = Color.rgb(246, 244, 238)
                canvas.drawRect(-radius * 0.56f, 0f, radius * 0.56f, radius * 0.72f, fill)
                canvas.drawRect(-radius * 0.76f, -radius * 0.36f, -radius * 0.58f, radius * 0.72f, fill)
                canvas.drawRect(radius * 0.58f, -radius * 0.36f, radius * 0.76f, radius * 0.72f, fill)
                fill.color = Color.rgb(34, 168, 122)
                canvas.drawArc(RectF(-radius * 0.44f, -radius * 0.56f, radius * 0.44f, radius * 0.14f), 180f, 180f, true, fill)
                canvas.drawArc(RectF(-radius * 0.78f, -radius * 0.56f, -radius * 0.56f, -radius * 0.24f), 180f, 180f, true, fill)
                canvas.drawArc(RectF(radius * 0.56f, -radius * 0.56f, radius * 0.78f, -radius * 0.24f), 180f, 180f, true, fill)
                fill.color = Color.rgb(255, 206, 56)
                canvas.drawCircle(0f, -radius * 0.66f, radius * 0.08f, fill)
                fill.color = Color.rgb(28, 92, 74)
                canvas.drawRoundRect(RectF(-radius * 0.16f, radius * 0.26f, radius * 0.16f, radius * 0.72f), radius * 0.16f, radius * 0.16f, fill)
            }

            VectorStickerType.BUILDING_EIFFEL -> {
                fill.color = Color.rgb(168, 118, 72)
                canvas.drawPath(Path().apply {
                    moveTo(0f, -radius * 0.88f)
                    lineTo(radius * 0.12f, -radius * 0.10f)
                    lineTo(radius * 0.56f, radius * 0.76f)
                    lineTo(radius * 0.28f, radius * 0.76f)
                    quadTo(0f, radius * 0.34f, -radius * 0.28f, radius * 0.76f)
                    lineTo(-radius * 0.56f, radius * 0.76f)
                    lineTo(-radius * 0.12f, -radius * 0.10f)
                    close()
                }, fill)
                fill.color = Color.rgb(122, 82, 48)
                canvas.drawRect(-radius * 0.32f, radius * 0.20f, radius * 0.32f, radius * 0.28f, fill)
                canvas.drawRect(-radius * 0.18f, -radius * 0.16f, radius * 0.18f, -radius * 0.08f, fill)
            }

            VectorStickerType.BUILDING_MONAS -> {
                // Monas Jakarta
                fill.color = Color.rgb(242, 240, 232)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.07f, -radius * 0.60f)
                    lineTo(radius * 0.07f, -radius * 0.60f)
                    lineTo(radius * 0.13f, radius * 0.48f)
                    lineTo(-radius * 0.13f, radius * 0.48f)
                    close()
                }, fill)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.44f, radius * 0.48f)
                    lineTo(radius * 0.44f, radius * 0.48f)
                    lineTo(radius * 0.30f, radius * 0.70f)
                    lineTo(-radius * 0.30f, radius * 0.70f)
                    close()
                }, fill)
                canvas.drawRect(-radius * 0.58f, radius * 0.68f, radius * 0.58f, radius * 0.80f, fill)
                // Golden flame
                fill.shader = LinearGradient(0f, -radius * 0.90f, 0f, -radius * 0.58f, Color.rgb(255, 240, 112), Color.rgb(245, 166, 22), Shader.TileMode.CLAMP)
                canvas.drawPath(Path().apply {
                    moveTo(0f, -radius * 0.90f)
                    cubicTo(radius * 0.16f, -radius * 0.76f, radius * 0.14f, -radius * 0.60f, 0f, -radius * 0.58f)
                    cubicTo(-radius * 0.14f, -radius * 0.60f, -radius * 0.16f, -radius * 0.76f, 0f, -radius * 0.90f)
                    close()
                }, fill)
                fill.shader = null
            }

            VectorStickerType.BUILDING_CITY -> {
                fill.color = Color.rgb(68, 92, 134)
                canvas.drawRect(-radius * 0.76f, -radius * 0.24f, -radius * 0.24f, radius * 0.76f, fill)
                fill.color = Color.rgb(88, 128, 186)
                canvas.drawRect(-radius * 0.28f, -radius * 0.72f, radius * 0.28f, radius * 0.76f, fill)
                fill.color = Color.rgb(56, 78, 116)
                canvas.drawRect(radius * 0.24f, -radius * 0.40f, radius * 0.76f, radius * 0.76f, fill)
                fill.color = Color.rgb(255, 226, 108)
                for (row in -2..2) {
                    canvas.drawRect(-radius * 0.16f, row * radius * 0.24f, -radius * 0.04f, row * radius * 0.24f + radius * 0.12f, fill)
                    canvas.drawRect(radius * 0.04f, row * radius * 0.24f, radius * 0.16f, row * radius * 0.24f + radius * 0.12f, fill)
                }
            }

            VectorStickerType.BUILDING_CAFE -> {
                fill.color = Color.rgb(255, 244, 228)
                canvas.drawRect(-radius * 0.66f, -radius * 0.10f, radius * 0.66f, radius * 0.72f, fill)
                // Awning stripes
                for (i in 0 until 4) {
                    fill.color = if (i % 2 == 0) Color.rgb(232, 72, 62) else Color.WHITE
                    val left = -radius * 0.76f + i * radius * 0.38f
                    canvas.drawRect(left, -radius * 0.44f, left + radius * 0.38f, -radius * 0.08f, fill)
                }
                fill.color = Color.rgb(122, 72, 44)
                canvas.drawRect(-radius * 0.14f, radius * 0.22f, radius * 0.18f, radius * 0.72f, fill)
                fill.color = Color.rgb(142, 212, 255)
                canvas.drawRect(-radius * 0.52f, radius * 0.14f, -radius * 0.24f, radius * 0.46f, fill)
            }

            VectorStickerType.BUILDING_TENT -> {
                fill.color = Color.rgb(255, 146, 38)
                canvas.drawPath(Path().apply {
                    moveTo(0f, -radius * 0.64f)
                    lineTo(radius * 0.78f, radius * 0.66f)
                    lineTo(-radius * 0.78f, radius * 0.66f)
                    close()
                }, fill)
                fill.color = Color.rgb(66, 48, 38)
                canvas.drawPath(Path().apply {
                    moveTo(0f, -radius * 0.08f)
                    lineTo(radius * 0.26f, radius * 0.66f)
                    lineTo(-radius * 0.26f, radius * 0.66f)
                    close()
                }, fill)
            }

            else -> Unit
        }
    }

    fun drawSymbol(canvas: Canvas, type: VectorStickerType, radius: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            setShadowLayer(max(3f, radius * 0.09f), 0f, radius * 0.04f, Color.argb(120, 0, 0, 0))
        }

        when (type) {
            VectorStickerType.SYMBOL_STAR -> {
                // Die-cut golden star with glossy inner highlight
                val starPath = Path()
                for (i in 0 until 10) {
                    val a = Math.toRadians((-90.0 + i * 36.0))
                    val r = if (i % 2 == 0) radius * 0.88f else radius * 0.40f
                    val x = (cos(a) * r).toFloat()
                    val y = (sin(a) * r).toFloat()
                    if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                }
                starPath.close()
                outline.strokeWidth = radius * 0.14f
                canvas.drawPath(starPath, outline)
                fill.shader = LinearGradient(
                    -radius * 0.5f, -radius * 0.8f, radius * 0.5f, radius * 0.8f,
                    intArrayOf(Color.rgb(255, 242, 108), Color.rgb(255, 198, 28), Color.rgb(236, 134, 16)),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawPath(starPath, fill)
                fill.shader = null
                fill.color = Color.argb(120, 255, 255, 255)
                canvas.drawCircle(-radius * 0.14f, -radius * 0.24f, radius * 0.14f, fill)
            }

            VectorStickerType.SYMBOL_SHOOTING_STAR -> {
                canvas.save()
                canvas.rotate(-24f)
                // Rainbow-gold comet trail
                val trail = Path().apply {
                    moveTo(-radius * 0.10f, -radius * 0.16f)
                    lineTo(-radius * 0.90f, -radius * 0.04f)
                    lineTo(-radius * 0.72f, radius * 0.10f)
                    lineTo(-radius * 0.88f, radius * 0.24f)
                    lineTo(-radius * 0.06f, radius * 0.18f)
                    close()
                }
                fill.shader = LinearGradient(
                    -radius * 0.90f, 0f, 0f, 0f,
                    intArrayOf(Color.rgb(255, 96, 146), Color.rgb(255, 196, 48), Color.rgb(255, 238, 128)),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawPath(trail, fill)
                fill.shader = null
                StickerCatalog.drawStarPolygon(canvas, radius * 0.26f, 0f, radius * 0.56f, radius * 0.24f, 5, Color.WHITE)
                StickerCatalog.drawStarPolygon(canvas, radius * 0.26f, 0f, radius * 0.48f, radius * 0.21f, 5, Color.rgb(255, 210, 38))
                canvas.restore()
            }

            VectorStickerType.SYMBOL_CROSS -> {
                // Bold red glossy X / Cross
                val arm = radius * 0.58f
                outline.strokeWidth = radius * 0.40f
                canvas.drawLine(-arm, -arm, arm, arm, outline)
                canvas.drawLine(arm, -arm, -arm, arm, outline)
                stroke.color = Color.rgb(232, 34, 48)
                stroke.strokeWidth = radius * 0.26f
                canvas.drawLine(-arm, -arm, arm, arm, stroke)
                canvas.drawLine(arm, -arm, -arm, arm, stroke)
                stroke.color = Color.argb(110, 255, 255, 255)
                stroke.strokeWidth = radius * 0.06f
                canvas.drawLine(-arm * 0.7f, -arm * 0.7f, -arm * 0.2f, -arm * 0.2f, stroke)
                canvas.drawLine(arm * 0.7f, -arm * 0.7f, arm * 0.2f, -arm * 0.2f, stroke)
            }

            VectorStickerType.SYMBOL_CRESCENT_MOON -> {
                // Golden crescent moon + mini twinkling stars
                val r = radius * 0.74f
                val moon = Path().apply {
                    arcTo(RectF(-r, -r, r, r), -55f, 255f, false)
                    arcTo(RectF(-r * 0.24f, -r * 0.92f, r * 1.18f, r * 0.62f), 192f, -238f, false)
                    close()
                }
                outline.strokeWidth = radius * 0.12f
                canvas.drawPath(moon, outline)
                fill.shader = LinearGradient(
                    -radius * 0.6f, -radius * 0.6f, radius * 0.4f, radius * 0.6f,
                    intArrayOf(Color.rgb(255, 244, 152), Color.rgb(255, 198, 42)),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawPath(moon, fill)
                fill.shader = null
                fill.color = Color.argb(95, 214, 146, 22)
                canvas.drawCircle(-radius * 0.36f, -radius * 0.08f, radius * 0.10f, fill)
                canvas.drawCircle(-radius * 0.22f, radius * 0.34f, radius * 0.07f, fill)
                StickerCatalog.drawStarPolygon(canvas, radius * 0.46f, -radius * 0.34f, radius * 0.18f, radius * 0.075f, 4, Color.rgb(255, 232, 92))
                StickerCatalog.drawStarPolygon(canvas, radius * 0.26f, radius * 0.12f, radius * 0.12f, radius * 0.05f, 4, Color.rgb(255, 248, 186))
            }

            VectorStickerType.SYMBOL_FULL_MOON -> {
                fill.color = Color.WHITE
                canvas.drawCircle(0f, 0f, radius * 0.84f, fill)
                fill.shader = RadialGradient(
                    -radius * 0.24f, -radius * 0.26f, radius * 1.1f,
                    intArrayOf(Color.rgb(255, 250, 218), Color.rgb(232, 226, 198), Color.rgb(196, 190, 168)),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(0f, 0f, radius * 0.76f, fill)
                fill.shader = null
                fill.color = Color.argb(120, 168, 162, 142)
                canvas.drawCircle(-radius * 0.28f, -radius * 0.16f, radius * 0.16f, fill)
                canvas.drawCircle(radius * 0.24f, -radius * 0.26f, radius * 0.11f, fill)
                canvas.drawCircle(radius * 0.18f, radius * 0.24f, radius * 0.20f, fill)
                canvas.drawCircle(-radius * 0.26f, radius * 0.34f, radius * 0.09f, fill)
            }

            VectorStickerType.SYMBOL_ROCKET -> {
                canvas.save()
                canvas.rotate(32f)
                // Flame
                fill.color = Color.rgb(255, 118, 32)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.18f, radius * 0.44f)
                    lineTo(0f, radius * 0.94f)
                    lineTo(radius * 0.18f, radius * 0.44f)
                    close()
                }, fill)
                fill.color = Color.rgb(255, 226, 68)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.10f, radius * 0.44f)
                    lineTo(0f, radius * 0.76f)
                    lineTo(radius * 0.10f, radius * 0.44f)
                    close()
                }, fill)
                // Fins
                fill.color = Color.rgb(232, 46, 72)
                canvas.drawPath(Path().apply {
                    moveTo(-radius * 0.28f, radius * 0.12f)
                    lineTo(-radius * 0.54f, radius * 0.52f)
                    lineTo(-radius * 0.22f, radius * 0.46f)
                    close()
                }, fill)
                canvas.drawPath(Path().apply {
                    moveTo(radius * 0.28f, radius * 0.12f)
                    lineTo(radius * 0.54f, radius * 0.52f)
                    lineTo(radius * 0.22f, radius * 0.46f)
                    close()
                }, fill)
                // Rocket body
                fill.color = Color.rgb(246, 248, 252)
                canvas.drawPath(Path().apply {
                    moveTo(0f, -radius * 0.86f)
                    cubicTo(radius * 0.40f, -radius * 0.42f, radius * 0.36f, radius * 0.16f, radius * 0.24f, radius * 0.46f)
                    lineTo(-radius * 0.24f, radius * 0.46f)
                    cubicTo(-radius * 0.36f, radius * 0.16f, -radius * 0.40f, -radius * 0.42f, 0f, -radius * 0.86f)
                    close()
                }, fill)
                // Red nose cone
                fill.color = Color.rgb(232, 46, 72)
                canvas.drawPath(Path().apply {
                    moveTo(0f, -radius * 0.86f)
                    lineTo(radius * 0.20f, -radius * 0.46f)
                    lineTo(-radius * 0.20f, -radius * 0.46f)
                    close()
                }, fill)
                // Window
                fill.color = Color.rgb(52, 168, 255)
                canvas.drawCircle(0f, -radius * 0.12f, radius * 0.16f, fill)
                stroke.color = Color.rgb(42, 56, 84)
                stroke.strokeWidth = radius * 0.055f
                canvas.drawCircle(0f, -radius * 0.12f, radius * 0.16f, stroke)
                canvas.restore()
            }

            VectorStickerType.SYMBOL_SUN -> {
                StickerCatalog.drawStarPolygon(canvas, 0f, 0f, radius * 0.88f, radius * 0.58f, 12, Color.rgb(255, 164, 24))
                fill.shader = RadialGradient(
                    -radius * 0.15f, -radius * 0.15f, radius * 0.65f,
                    intArrayOf(Color.rgb(255, 246, 122), Color.rgb(255, 198, 28)),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(0f, 0f, radius * 0.52f, fill)
                fill.shader = null
            }

            VectorStickerType.SYMBOL_CLOUD -> {
                fill.color = Color.argb(110, 0, 0, 0)
                StickerCatalog.drawCloud(canvas, 0f, radius * 0.14f, radius * 0.70f)
                StickerCatalog.drawCloud(canvas, 0f, radius * 0.08f, radius * 0.70f)
            }

            VectorStickerType.SYMBOL_ARROW -> {
                outline.strokeWidth = radius * 0.20f
                val arrow = Path().apply {
                    moveTo(-radius * 0.76f, -radius * 0.20f)
                    lineTo(radius * 0.12f, -radius * 0.20f)
                    lineTo(radius * 0.12f, -radius * 0.54f)
                    lineTo(radius * 0.80f, 0f)
                    lineTo(radius * 0.12f, radius * 0.54f)
                    lineTo(radius * 0.12f, radius * 0.20f)
                    lineTo(-radius * 0.76f, radius * 0.20f)
                    close()
                }
                canvas.drawPath(arrow, outline)
                fill.color = Color.rgb(255, 122, 34)
                canvas.drawPath(arrow, fill)
            }

            VectorStickerType.SYMBOL_PIN -> {
                val pin = Path().apply {
                    moveTo(0f, radius * 0.86f)
                    cubicTo(-radius * 0.58f, radius * 0.24f, -radius * 0.62f, -radius * 0.18f, -radius * 0.54f, -radius * 0.36f)
                    arcTo(RectF(-radius * 0.54f, -radius * 0.82f, radius * 0.54f, radius * 0.24f), 195f, 150f, false)
                    cubicTo(radius * 0.62f, -radius * 0.18f, radius * 0.58f, radius * 0.24f, 0f, radius * 0.86f)
                    close()
                }
                outline.strokeWidth = radius * 0.12f
                canvas.drawPath(pin, outline)
                fill.color = Color.rgb(232, 42, 68)
                canvas.drawPath(pin, fill)
                fill.color = Color.WHITE
                canvas.drawCircle(0f, -radius * 0.26f, radius * 0.20f, fill)
            }

            VectorStickerType.SYMBOL_MUSIC -> {
                outline.strokeWidth = radius * 0.16f
                val stem = Path().apply {
                    moveTo(-radius * 0.30f, radius * 0.50f)
                    lineTo(-radius * 0.30f, -radius * 0.54f)
                    lineTo(radius * 0.46f, -radius * 0.70f)
                    lineTo(radius * 0.46f, radius * 0.34f)
                }
                canvas.drawPath(stem, outline)
                stroke.color = Color.rgb(122, 72, 248)
                stroke.strokeWidth = radius * 0.13f
                canvas.drawPath(stem, stroke)
                fill.color = Color.rgb(122, 72, 248)
                canvas.drawOval(RectF(-radius * 0.62f, radius * 0.32f, -radius * 0.20f, radius * 0.66f), fill)
                canvas.drawOval(RectF(radius * 0.14f, radius * 0.16f, radius * 0.56f, radius * 0.50f), fill)
            }

            VectorStickerType.SYMBOL_PLUS -> {
                val arm = radius * 0.62f
                outline.strokeWidth = radius * 0.42f
                canvas.drawLine(-arm, 0f, arm, 0f, outline)
                canvas.drawLine(0f, -arm, 0f, arm, outline)
                stroke.color = Color.rgb(24, 178, 96)
                stroke.strokeWidth = radius * 0.26f
                canvas.drawLine(-arm, 0f, arm, 0f, stroke)
                canvas.drawLine(0f, -arm, 0f, arm, stroke)
            }

            else -> Unit
        }
    }

    private fun drawWheels(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, r: Float) {
        val tire = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 36, 42) }
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 224, 232) }
        canvas.drawCircle(x1, y1, r, tire)
        canvas.drawCircle(x1, y1, r * 0.52f, rim)
        canvas.drawCircle(x2, y2, r, tire)
        canvas.drawCircle(x2, y2, r * 0.52f, rim)
    }

    private fun drawComicBurst(canvas: Canvas, radius: Float, text: String, bgColor: Int, textColor: Int) {
        val burst = Path()
        val points = 16
        for (i in 0 until points) {
            val a = Math.toRadians((i * 360.0 / points))
            val r = if (i % 2 == 0) radius * 0.92f else radius * 0.64f
            val x = (cos(a) * r).toFloat()
            val y = (sin(a) * r).toFloat()
            if (i == 0) burst.moveTo(x, y) else burst.lineTo(x, y)
        }
        burst.close()

        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 24, 28)
            style = Paint.Style.STROKE
            strokeWidth = radius * 0.10f
            strokeJoin = Paint.Join.ROUND
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawPath(burst, outline)
        canvas.drawPath(burst, fill)

        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = radius * if (text.length > 4) 0.34f else 0.40f
        }
        val fm = tp.fontMetrics
        canvas.save()
        canvas.rotate(-8f)
        canvas.drawText(text, 0f, -(fm.ascent + fm.descent) / 2f, tp)
        canvas.restore()
    }
}
