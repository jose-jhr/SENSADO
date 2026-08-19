package com.example.sensado

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min


class TemperatureView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(
    context,
    attrs,
    defStyleAttr
) {

    private var temperature = 0f


    private val backgroundPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }


    private val linePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            strokeCap = Paint.Cap.ROUND
        }


    private val thermalPaint =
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


    private val tubeRect =
        RectF()


    // ------ actualizar temperatura ------

    fun setTemperature(
        value: Float
    ) {

        temperature = value

        invalidate()
    }


    override fun onDraw(
        canvas: Canvas
    ) {

        super.onDraw(canvas)


        val width = width.toFloat()
        val height = height.toFloat()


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


        // ------ dimensiones adaptativas ------

        val centerX =
            width / 2f

        val titleSize =
            min(
                width * 0.075f,
                24f
            )

        val valueSize =
            min(
                width * 0.16f,
                52f
            )

        val stateSize =
            min(
                width * 0.065f,
                20f
            )


        // ------ titulo ------

        smallTextPaint.color =
            0xFF6B7A90.toInt()

        smallTextPaint.textSize =
            titleSize

        canvas.drawText(
            "TEMPERATURE",
            centerX,
            height * 0.13f,
            smallTextPaint
        )


        // ------ area central del termometro ------

        val tubeWidth =
            min(
                width * 0.18f,
                54f
            )

        val tubeTop =
            height * 0.21f

        val tubeBottom =
            height * 0.68f

        val tubeHeight =
            tubeBottom - tubeTop


        val tubeLeft =
            centerX - tubeWidth / 2f


        tubeRect.set(
            tubeLeft,
            tubeTop,
            tubeLeft + tubeWidth,
            tubeBottom
        )


        // ------ cuerpo del tubo ------

        backgroundPaint.color =
            0xFFE8EEF5.toInt()

        canvas.drawRoundRect(
            tubeRect,
            tubeWidth / 2f,
            tubeWidth / 2f,
            backgroundPaint
        )


        // ------ normalizar temperatura ------

        val minTemperature =
            -10f

        val maxTemperature =
            50f

        val normalized =
            (
                    temperature - minTemperature
                    ) /
                    (
                            maxTemperature - minTemperature
                            )


        val progress =
            normalized.coerceIn(
                0f,
                1f
            )


        // ------ nivel termico ------

        val thermalHeight =
            tubeHeight * progress


        val thermalTop =
            tubeBottom - thermalHeight


        val thermalRect =
            RectF(
                tubeLeft + 7f,
                thermalTop,
                tubeLeft + tubeWidth - 7f,
                tubeBottom
            )


        thermalPaint.color =
            obtenerColorTemperatura()


        canvas.drawRoundRect(
            thermalRect,
            20f,
            20f,
            thermalPaint
        )


        // ------ escala lateral ------

        linePaint.color =
            0xFFB8C4D3.toInt()

        linePaint.strokeWidth =
            2f


        for (i in 0..6) {

            val y =
                tubeTop +
                        (tubeHeight / 6f) * i

            canvas.drawLine(
                tubeLeft - 20f,
                y,
                tubeLeft - 8f,
                y,
                linePaint
            )
        }


        // ------ valor principal ------

        textPaint.color =
            0xFF172337.toInt()

        textPaint.textSize =
            valueSize


        val valueBaseline =
            height * 0.84f


        canvas.drawText(
            String.format(
                "%.1f°",
                temperature
            ),
            centerX,
            valueBaseline,
            textPaint
        )


        // ------ estado ------

        smallTextPaint.color =
            obtenerColorTemperatura()

        smallTextPaint.textSize =
            stateSize


        val stateBaseline =
            height * 0.94f


        canvas.drawText(
            obtenerEstado(),
            centerX,
            stateBaseline,
            smallTextPaint
        )
    }


    // ------ color dependiendo de temperatura ------

    private fun obtenerColorTemperatura():
            Int {

        return when {

            temperature < 10f ->
                0xFF3B82F6.toInt()

            temperature < 25f ->
                0xFF06B6D4.toInt()

            temperature < 35f ->
                0xFFF59E0B.toInt()

            else ->
                0xFFEF4444.toInt()
        }
    }


    // ------ estado de temperatura ------

    private fun obtenerEstado():
            String {

        return when {

            temperature < 10f ->
                "FRIO"

            temperature < 25f ->
                "ESTABLE"

            temperature < 35f ->
                "CALIDO"

            else ->
                "ALTA TEMPERATURA"
        }
    }
}