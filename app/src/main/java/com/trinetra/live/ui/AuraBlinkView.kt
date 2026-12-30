package com.trinetra.live.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.trinetra.live.R
import kotlin.math.min
import kotlin.math.sin

/**
 * Trinetra premium splash — 2100 ms on pure #000000, four beats:
 *  0.00-0.45  saffron vertical energy rise + pulsing diamond grid
 *  0.45-0.85  sharp Aura Blink snap + saffron shockwave ripple
 *  0.85-1.45  eye glides left + TRINETRA wordmark fades/slides to full 1.0 alpha
 *  1.45-2.10  650 ms hold of locked eye + wordmark (fade-to-Main handled by SplashActivity)
 * Zero per-frame allocations; paths built once at origin.
 */
class AuraBlinkView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onFinished: (() -> Unit)? = null

    private companion object {
        const val TOTAL = 2100f
        const val BEAM_END = 450f
        const val GRID_FADE_END = 1000f
        const val EYE_IN_START = 280f
        const val EYE_IN_END = 450f
        const val CLOSE_START = 450f
        const val CLOSE_END = 580f
        const val OPEN_END = 850f
        const val CLOSED = 0.05f
        const val RIPPLE_START = 560f
        const val RIPPLE_MS = 520f
        const val SLIDE_START = 850f
        const val SLIDE_END = 1450f
        const val WORD_START = 900f
        const val WORD_MS = 550f
        const val IGNITE_MS = 140f
        const val WORD = "TRINETRA"
        val TWO_PI = (2.0 * Math.PI).toFloat()
    }

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    private val saffron = ContextCompat.getColor(context, R.color.saffron)
    private val white = ContextCompat.getColor(context, R.color.white)

    private var t = 0f
    private var animator: ValueAnimator? = null
    private val closeInterp = AccelerateInterpolator(1.8f)
    private val openInterp = OvershootInterpolator(2.4f)

    private var cx = 0f
    private var cy = 0f
    private var eyeFinalX = 0f
    private var eyeHalfW = 0f
    private var eyeHalfH = 0f
    private var beamH = 0f
    private var rippleMax = 1f
    private var wordX = 0f
    private var wordSize = 0f

    private val gridPath = Path()
    private val eyePath = Path()
    private val pupilPath = Path()
    private val haloPath = Path()

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = white
    }
    private val beamGlow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val beamCore = Paint(Paint.ANTI_ALIAS_FLAG)
    private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = white
    }
    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = saffron }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = saffron }
    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = saffron
    }
    private val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.poppins_bold)
        color = white
        letterSpacing = 0.12f
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w == 0 || h == 0) return
        cx = w / 2f
        cy = h * 0.45f
        eyeFinalX = w * 0.22f
        eyeHalfW = min(w * 0.20f, dp(96f))
        eyeHalfH = eyeHalfW * 0.42f
        beamH = h * 0.5f
        rippleMax = min(w, h) * 0.5f
        wordX = w * 0.36f

        gridPath.rewind()
        val s = dp(52f)
        val r = s * 0.34f
        var gy = s * 0.5f
        while (gy < h + s) {
            var gx = s * 0.5f
            while (gx < w + s) {
                gridPath.moveTo(gx, gy - r)
                gridPath.lineTo(gx + r, gy)
                gridPath.lineTo(gx, gy + r)
                gridPath.lineTo(gx - r, gy)
                gridPath.close()
                gx += s
            }
            gy += s
        }
        gridPaint.strokeWidth = dp(1f)

        eyePath.rewind()
        eyePath.moveTo(-eyeHalfW, 0f)
        eyePath.quadTo(0f, -2f * eyeHalfH, eyeHalfW, 0f)
        eyePath.quadTo(0f, 2f * eyeHalfH, -eyeHalfW, 0f)
        eyePath.close()
        eyePaint.strokeWidth = dp(3.4f)

        val dv = eyeHalfH * 0.80f
        val dh = eyeHalfH * 0.62f
        pupilPath.rewind()
        pupilPath.moveTo(0f, -dv); pupilPath.lineTo(dh, 0f)
        pupilPath.lineTo(0f, dv); pupilPath.lineTo(-dh, 0f); pupilPath.close()
        haloPath.rewind()
        haloPath.moveTo(0f, -dv * 1.6f); haloPath.lineTo(dh * 1.6f, 0f)
        haloPath.lineTo(0f, dv * 1.6f); haloPath.lineTo(-dh * 1.6f, 0f); haloPath.close()

        val grad = LinearGradient(
            cx, cy - beamH, cx, cy + beamH,
            intArrayOf(saffron and 0x00FFFFFF, saffron, saffron and 0x00FFFFFF),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
        )
        beamGlow.shader = grad
        beamCore.shader = grad

        wordSize = dp(30f)
        wordPaint.textSize = wordSize
        val maxW = w * 0.60f
        val mw = wordPaint.measureText(WORD)
        if (mw > maxW) {
            wordSize *= maxW / mw
            wordPaint.textSize = wordSize
        }
    }

    fun start() {
        if (animator != null) return
        animator = ValueAnimator.ofFloat(0f, TOTAL).apply {
            duration = TOTAL.toLong()
            interpolator = LinearInterpolator()
            addUpdateListener { t = it.animatedValue as Float; invalidate() }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) { post { onFinished?.invoke() } }
            })
        }
        post { animator?.start() }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel(); animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        drawGrid(canvas)
        drawBeam(canvas)
        drawRipple(canvas)
        drawEye(canvas)
        drawWord(canvas)
    }

    private fun drawGrid(c: Canvas) {
        val rise = easeOut(clamp01(t / BEAM_END))
        val pulse = 0.6f + 0.4f * sin(t * (TWO_PI / 240f))
        val fade = 1f - easeOut(clamp01((t - BEAM_END) / (GRID_FADE_END - BEAM_END)))
        gridPaint.alpha = (255 * 0.07f * rise * pulse * fade).toInt()
        if (gridPaint.alpha > 0) c.drawPath(gridPath, gridPaint)
    }

    private fun drawBeam(c: Canvas) {
        val rise = easeOut(clamp01(t / BEAM_END))
        val fade = 1f - easeOut(clamp01((t - SLIDE_START) / 400f))
        if (fade <= 0f) return
        c.save()
        c.scale(1f, rise, cx, cy)
        beamGlow.alpha = (fade * 90f).toInt()
        c.drawRect(cx - dp(15f), cy - beamH, cx + dp(15f), cy + beamH, beamGlow)
        beamCore.alpha = (fade * 230f).toInt()
        c.drawRect(cx - dp(1.4f), cy - beamH, cx + dp(1.4f), cy + beamH, beamCore)
        c.restore()
    }

    private fun drawRipple(c: Canvas) {
        val p = clamp01((t - RIPPLE_START) / RIPPLE_MS)
        if (p <= 0f || p >= 1f) return
        ripplePaint.alpha = ((1f - p) * 210f).toInt()
        ripplePaint.strokeWidth = dp(3f) * (1f - 0.6f * p)
        c.drawCircle(cx, cy, lerp(eyeHalfW * 0.6f, rippleMax, easeOut(p)), ripplePaint)
    }

    private fun drawEye(c: Canvas) {
        val appear = easeOut(clamp01((t - EYE_IN_START) / (EYE_IN_END - EYE_IN_START)))
        if (appear <= 0f) return
        val slide = easeOut(clamp01((t - SLIDE_START) / (SLIDE_END - SLIDE_START)))
        val ex = lerp(cx, eyeFinalX, slide)
        val sc = lerp(1f, 0.6f, slide)
        val open = openFactor(t)
        val ignite = openInterp.getInterpolation(clamp01((t - CLOSE_START) / IGNITE_MS))
        val alpha = (255 * appear).toInt()
        c.save()
        c.translate(ex, cy)
        c.scale(sc, sc * open)
        eyePaint.alpha = alpha
        c.drawPath(eyePath, eyePaint)
        if (ignite > 0f) {
            c.save()
            c.scale(ignite, ignite)
            haloPaint.alpha = (alpha * 0.22f).toInt()
            c.drawPath(haloPath, haloPaint)
            pupilPaint.alpha = alpha
            c.drawPath(pupilPath, pupilPaint)
            c.restore()
        }
        c.restore()
    }

    private fun drawWord(c: Canvas) {
        val p = easeOut(clamp01((t - WORD_START) / WORD_MS))
        if (p <= 0f) return
        wordPaint.alpha = (255 * p).toInt()
        val dx = dp(24f) * (1f - p)
        c.drawText(WORD, wordX + dx, cy + wordSize * 0.35f, wordPaint)
    }

    private fun openFactor(time: Float): Float = when {
        time < CLOSE_START -> 1f
        time < CLOSE_END -> 1f - (1f - CLOSED) * closeInterp.getInterpolation((time - CLOSE_START) / (CLOSE_END - CLOSE_START))
        time < OPEN_END -> CLOSED + (1f - CLOSED) * openInterp.getInterpolation((time - CLOSE_END) / (OPEN_END - CLOSE_END))
        else -> 1f
    }

    private fun clamp01(v: Float) = v.coerceIn(0f, 1f)
    private fun lerp(a: Float, b: Float, p: Float) = a + (b - a) * p
    private fun easeOut(p: Float): Float { val q = 1f - p; return 1f - q * q * q }
}
