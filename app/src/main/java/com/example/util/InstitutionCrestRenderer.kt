package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object InstitutionCrestRenderer {

  fun drawDefaultCrest(canvas: Canvas, bounds: RectF) {
    val w = bounds.width()
    val h = bounds.height()
    if (w <= 4f || h <= 4f) return

    val cx = bounds.centerX()
    val shieldTop = bounds.top + h * 0.03f
    val shieldBottom = bounds.top + h * 0.87f
    val shieldH = shieldBottom - shieldTop
    val outerLeft = bounds.left + w * 0.08f
    val outerRight = bounds.right - w * 0.08f
    val outerW = outerRight - outerLeft

    val outerPath = buildShieldPath(outerLeft, shieldTop, outerW, shieldH)
    val inset = minOf(w, h) * 0.05f
    val innerPath =
      buildShieldPath(
        outerLeft + inset,
        shieldTop + inset,
        outerW - inset * 2f,
        shieldH - inset * 2f,
      )

    // Outer white fill + dark frame
    val fillWhite =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
      }
    val strokeDark =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#222825")
        strokeWidth = (minOf(w, h) * 0.022f).coerceAtLeast(1f)
        strokeJoin = Paint.Join.ROUND
      }
    canvas.drawPath(outerPath, fillWhite)
    canvas.drawPath(outerPath, strokeDark)

    // Clip to inner shield
    canvas.save()
    canvas.clipPath(innerPath)

    val midY = shieldTop + shieldH * 0.48f
    val innerLeft = outerLeft + inset
    val innerRight = outerRight - inset
    val innerW = innerRight - innerLeft

    // Top sky background
    canvas.drawRect(innerLeft, shieldTop, innerRight, midY, fillWhite)

    // Bottom forest green background
    val greenFill =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#2A6D3C")
      }
    canvas.drawRect(innerLeft, midY, innerRight, shieldBottom, greenFill)

    // Sunburst rays + rising sun in upper half
    val sunCenterX = cx
    val sunCenterY = midY - shieldH * 0.06f
    val rayPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#F5C42E")
        strokeWidth = (minOf(w, h) * 0.018f).coerceAtLeast(0.8f)
        strokeCap = Paint.Cap.ROUND
      }
    val rayInnerR = innerW * 0.16f
    val rayOuterR = innerW * 0.34f
    for (angleDeg in 190..350 step 16) {
      val rad = angleDeg * PI / 180.0
      canvas.drawLine(
        (sunCenterX + cos(rad) * rayInnerR).toFloat(),
        (sunCenterY + sin(rad) * rayInnerR).toFloat(),
        (sunCenterX + cos(rad) * rayOuterR).toFloat(),
        (sunCenterY + sin(rad) * rayOuterR).toFloat(),
        rayPaint,
      )
    }
    val sunFill =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#F5C42E")
      }
    canvas.drawCircle(sunCenterX, sunCenterY, innerW * 0.14f, sunFill)

    // Open book centered on horizon
    val bookHalfW = innerW * 0.28f
    val bookTop = midY - shieldH * 0.13f
    val bookBottom = midY + shieldH * 0.03f
    val leftPage =
      Path().apply {
        moveTo(cx, bookTop + shieldH * 0.02f)
        quadTo(cx - bookHalfW * 0.55f, bookTop - shieldH * 0.03f, cx - bookHalfW, bookTop + shieldH * 0.01f)
        lineTo(cx - bookHalfW * 1.06f, bookBottom)
        quadTo(cx - bookHalfW * 0.55f, bookBottom - shieldH * 0.02f, cx, bookBottom + shieldH * 0.015f)
        close()
      }
    val rightPage =
      Path().apply {
        moveTo(cx, bookTop + shieldH * 0.02f)
        quadTo(cx + bookHalfW * 0.55f, bookTop - shieldH * 0.03f, cx + bookHalfW, bookTop + shieldH * 0.01f)
        lineTo(cx + bookHalfW * 1.06f, bookBottom)
        quadTo(cx + bookHalfW * 0.55f, bookBottom - shieldH * 0.02f, cx, bookBottom + shieldH * 0.015f)
        close()
      }
    val bookStroke =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#222825")
        strokeWidth = (minOf(w, h) * 0.016f).coerceAtLeast(0.8f)
      }
    canvas.drawPath(leftPage, fillWhite)
    canvas.drawPath(leftPage, bookStroke)
    canvas.drawPath(rightPage, fillWhite)
    canvas.drawPath(rightPage, bookStroke)

    // Vertical white stem below book
    val stemPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
        strokeWidth = (minOf(w, h) * 0.014f).coerceAtLeast(0.8f)
      }
    canvas.drawLine(cx, bookBottom + shieldH * 0.02f, cx, shieldBottom - inset, stemPaint)

    // Bottom left: crossed hammers emblem
    val leftEmblemX = cx - innerW * 0.24f
    val emblemY = midY + shieldH * 0.21f
    val arm = innerW * 0.11f
    val emblemStroke =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
        strokeWidth = (minOf(w, h) * 0.026f).coerceAtLeast(1f)
        strokeCap = Paint.Cap.ROUND
      }
    canvas.drawLine(leftEmblemX - arm, emblemY - arm * 0.85f, leftEmblemX + arm, emblemY + arm * 0.85f, emblemStroke)
    canvas.drawLine(leftEmblemX + arm, emblemY - arm * 0.85f, leftEmblemX - arm, emblemY + arm * 0.85f, emblemStroke)

    // Bottom right: mechanical gear / cogwheel
    val rightEmblemX = cx + innerW * 0.24f
    val gearOuterR = innerW * 0.125f
    val gearInnerR = innerW * 0.072f
    val gearToothPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
        strokeWidth = (minOf(w, h) * 0.024f).coerceAtLeast(1f)
      }
    for (deg in 0 until 360 step 45) {
      val rad = deg * PI / 180.0
      canvas.drawLine(
        (rightEmblemX + cos(rad) * gearInnerR).toFloat(),
        (emblemY + sin(rad) * gearInnerR).toFloat(),
        (rightEmblemX + cos(rad) * gearOuterR).toFloat(),
        (emblemY + sin(rad) * gearOuterR).toFloat(),
        gearToothPaint,
      )
    }
    canvas.drawCircle(rightEmblemX, emblemY, gearInnerR, fillWhite)
    canvas.drawCircle(rightEmblemX, emblemY, gearInnerR * 0.45f, greenFill)

    canvas.restore()

    // Inner shield outline
    canvas.drawPath(innerPath, strokeDark)

    // Curved gold scroll banner at base of shield
    val ribbonTop = shieldBottom - shieldH * 0.13f
    val ribbonBottom = bounds.bottom - h * 0.03f
    val ribbonLeft = bounds.left + w * 0.03f
    val ribbonRight = bounds.right - w * 0.03f
    val ribbonPath =
      Path().apply {
        moveTo(ribbonLeft, ribbonTop)
        quadTo(cx, ribbonTop + (ribbonBottom - ribbonTop) * 0.72f, ribbonRight, ribbonTop)
        lineTo(ribbonRight - w * 0.03f, ribbonBottom - h * 0.02f)
        quadTo(cx, ribbonBottom + h * 0.04f, ribbonLeft + w * 0.03f, ribbonBottom - h * 0.02f)
        close()
      }
    val ribbonFill =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#EAD04F")
      }
    val ribbonStroke =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#222825")
        strokeWidth = (minOf(w, h) * 0.016f).coerceAtLeast(0.8f)
      }
    canvas.drawPath(ribbonPath, ribbonFill)
    canvas.drawPath(ribbonPath, ribbonStroke)

    val mottoPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#222825")
        textSize = (h * 0.048f).coerceIn(3.5f, 8f)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val mottoY = (ribbonTop + ribbonBottom) / 2f + mottoPaint.textSize * 0.75f
    canvas.drawText("TRUTH & EXCELLENCE", cx, mottoY, mottoPaint)
  }

  private fun buildShieldPath(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
  ): Path {
    val right = left + width
    val cx = left + width / 2f
    val curveStartY = top + height * 0.56f
    val bottom = top + height
    return Path().apply {
      moveTo(left, top)
      lineTo(right, top)
      lineTo(right, curveStartY)
      cubicTo(
        right,
        top + height * 0.82f,
        cx + width * 0.18f,
        bottom - height * 0.05f,
        cx,
        bottom,
      )
      cubicTo(
        cx - width * 0.18f,
        bottom - height * 0.05f,
        left,
        top + height * 0.82f,
        left,
        curveStartY,
      )
      close()
    }
  }
}
