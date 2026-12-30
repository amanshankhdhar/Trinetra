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

/**
 * Phase 1.5 premium "OPPO Games-style" splash, 1500 ms, pure AMOLED black, 3 beats:
 *  0.00-0.40  Energy Rise: saffron vertical beam rises over faint diamond grid
 *  0.40-0.75  Aura Blink Snap: eyelids snap shut + burst open, saffron shockwave ripple
 *  0.75-1.30  Slide & Wordmark: eye glides left + shrinks, TRINETRA fades/slides in beside it
 *  1.30-1.50  fade to black (so MainActivity crossfade has ZERO ghost underneath)
 * Zero per-frame allocations; paths built once at origin.
 */
class AuraBlinkView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onFinished: (() -> Unit)? = null

    private companion object {
        const val TOTAL = 1500f
        const val BEAM_END = 400f
        const val EYE_IN_START = 300f
        const val EYE_IN_END = 450f
        const val CLOSE_START = 400f
        const val CLOSE_END = 520f
        const val OPEN_END = 750f
        const val CLOSED = 0.05f
        const val RIPPLE_START = 505f
        const val RIPPLE_MS = 420f
        const val SLIDE_START = 750f
        const val SLIDE_END = 1150f
        const val WORD_START = 820f
        const val WORD_MS = 480f
        const val FADE_START = 1300f
        const val FADE_END = 1500f
        const val WORD = "TRINETRA"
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
        val g = 1f - easeOut(clamp01((t - FADE_START) / (FADE_END - FADE_START)))
        drawGrid(canvas, g)
        drawBeam(canvas, g)
        drawRipple(canvas, g)
        drawEye(canvas, g)
        drawWord(canvas, g)
    }

    private fun drawGrid(c: Canvas, g: Float) {
        val a = easeOut(clamp01(t / BEAM_END)) * (1f - easeOut(clamp01((t - SLIDE_START) / 400f)))
        gridPaint.alpha = (255 * 0.06f * a * g).toInt()
        if (gridPaint.alpha > 0) c.drawPath(gridPath, gridPaint)
    }

    private fun drawBeam(c: Canvas, g: Float) {
        val rise = easeOut(clamp01(t / BEAM_END))
        val fade = 1f - easeOut(clamp01((t - SLIDE_START) / 400f))
        val a = fade * g
        if (a <= 0f) return
        c.save()
        c.scale(1f, rise, cx, cy)
        beamGlow.alpha = (a * 90f).toInt()
        c.drawRect(cx - dp(15f), cy - beamH, cx + dp(15f), cy + beamH, beamGlow)
        beamCore.alpha = (a * 230f).toInt()
        c.drawRect(cx - dp(1.4f), cy - beamH, cx + dp(1.4f), cy + beamH, beamCore)
        c.restore()
    }

    private fun drawRipple(c: Canvas, g: Float) {
        val p = clamp01((t - RIPPLE_START) / RIPPLE_MS)
        if (p <= 0f || p >= 1f) return
        ripplePaint.alpha = ((1f - p) * 210f * g).toInt()
        ripplePaint.strokeWidth = dp(3f) * (1f - 0.6f * p)
        c.drawCircle(cx, cy, lerp(eyeHalfW * 0.6f, rippleMax, easeOut(p)), ripplePaint)
    }

    private fun drawEye(c: Canvas, g: Float) {
        val appear = easeOut(clamp01((t - EYE_IN_START) / (EYE_IN_END - EYE_IN_START)))
        if (appear <= 0f) return
        val slide = easeOut(clamp01((t - SLIDE_START) / (SLIDE_END - SLIDE_START)))
        val ex = lerp(cx, eyeFinalX, slide)
        val sc = lerp(1f, 0.6f, slide)
        val open = openFactor(t)
        val ignite = openInterp.getInterpolation(clamp01((t - CLOSE_START) / 120f))
        val alpha = (255 * appear * g).toInt()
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

    private fun drawWord(c: Canvas, g: Float) {
        val p = easeOut(clamp01((t - WORD_START) / WORD_MS))
        if (p <= 0f) return
        wordPaint.alpha = (255 * p * g).toInt()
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
