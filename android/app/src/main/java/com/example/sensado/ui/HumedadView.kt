package com.example.sensado

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class HumedadView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(
    context,
    attrs,
    defStyleAttr
) {

    private var humidity = 0f

    private val backgroundPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

    private val ringPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

    private val dropletPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

    private val particlePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

    private val textPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

    private val smallTextPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }


    // ------ actualizar humedad ------

    fun setHumidity(
        value: Float
    ) {

        humidity =
            value.coerceIn(
                0f,
                100f
            )

        invalidate()
    }


    override fun onDraw(
        canvas: Canvas
    ) {

        super.onDraw(canvas)


        val width =
            width.toFloat()

        val height =
            height.toFloat()

        val centerX =
            width / 2f


        // ------ fondo ------

        backgroundPaint.color =
            0xFFF8FBFF.toInt()

        canvas.drawRoundRect(
            0f,
            0f,
            width,
            height,
            32f,
            32f,
            backgroundPaint
        )


        // ------ titulo ------

        smallTextPaint.color =
            0xFF6B7A90.toInt()

        smallTextPaint.textSize =
            25f

        canvas.drawText(
            "HUMIDITY",
            centerX,
            48f,
            smallTextPaint
        )


        // ------ centro del indicador ------

        val centerY =
            height * 0.47f


        // ------ tamaño del indicador ------

        val maxRadius =
            min(
                width,
                height
            ) * 0.27f


        val humidityFactor =
            humidity / 100f


        // ------ ondas exteriores ------

        ringPaint.color =
            0xFF38BDF8.toInt()

        ringPaint.strokeWidth =
            3f

        for (i in 1..4) {

            val radius =
                maxRadius *
                        (
                                0.45f +
                                        i * 0.13f *
                                        humidityFactor
                                )

            ringPaint.alpha =
                210 - i * 35

            canvas.drawCircle(
                centerX,
                centerY,
                radius,
                ringPaint
            )
        }

        ringPaint.alpha = 255


        // ------ particulas de agua ------

        particlePaint.color =
            0xFF0EA5E9.toInt()

        for (i in 0 until 12) {

            val angle =
                Math.toRadians(
                    (i * 30).toDouble()
                )

            val radius =
                maxRadius *
                        (
                                0.75f +
                                        humidityFactor * 0.15f
                                )

            val x =
                centerX +
                        cos(angle) * radius

            val y =
                centerY +
                        sin(angle) * radius

            val size =
                3f +
                        humidityFactor * 4f

            canvas.drawCircle(
                x.toFloat(),
                y.toFloat(),
                size,
                particlePaint
            )
        }


        // ------ gota central ------

        dibujarGota(
            canvas,
            centerX,
            centerY,
            maxRadius * 0.32f
        )


        // ------ valor principal ------

        textPaint.color =
            0xFF12304A.toInt()

        textPaint.textSize =
            52f

        canvas.drawText(
            String.format(
                "%.1f%%",
                humidity
            ),
            centerX,
            height * 0.82f,
            textPaint
        )


        // ------ estado ------

        smallTextPaint.color =
            0xFF0284C7.toInt()

        smallTextPaint.textSize =
            20f

        canvas.drawText(
            obtenerEstado(),
            centerX,
            height * 0.92f,
            smallTextPaint
        )
    }


    // ------ dibujar gota de agua ------

    private fun dibujarGota(
        canvas: Canvas,
        x: Float,
        y: Float,
        size: Float
    ) {

        val path =
            Path()


        path.moveTo(
            x,
            y - size
        )


        path.cubicTo(
            x - size * 0.8f,
            y,
            x - size * 0.8f,
            y + size,
            x,
            y + size * 1.15f
        )


        path.cubicTo(
            x + size * 0.8f,
            y + size,
            x + size * 0.8f,
            y,
            x,
            y - size
        )


        path.close()


        dropletPaint.color =
            0xFF0EA5E9.toInt()


        canvas.drawPath(
            path,
            dropletPaint
        )
    }


    // ------ estado de humedad ------

    private fun obtenerEstado():
            String {

        return when {

            humidity < 30f ->
                "SECO"

            humidity < 60f ->
                "CONFORTABLE"

            humidity < 80f ->
                "HUMEDO"

            else ->
                "MUY HUMEDO"
        }
    }
}