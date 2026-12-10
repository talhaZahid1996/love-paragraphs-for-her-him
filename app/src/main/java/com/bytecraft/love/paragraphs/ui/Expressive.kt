package com.bytecraft.love.paragraphs.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.bytecraft.love.paragraphs.data.KnownTopic
import com.google.android.material.motion.MotionUtils
import com.google.android.material.R as MaterialR

/** Material 3 Expressive helpers: per-topic shapes and the theme's spring motion. */
object Expressive {

    /**
     * One expressive polygon per topic, behind the topic number on Home. Built with the public
     * androidx.graphics.shapes API (MDC's MaterialShapes presets are library-internal in 1.14.0).
     */
    fun shapeFor(topicKey: String): RoundedPolygon = when (KnownTopic.fromKey(topicKey)) {
        KnownTopic.LONG_LOVE -> RoundedPolygon.star(8, innerRadius = 0.78f, rounding = CornerRounding(0.15f))
        KnownTopic.GOODNIGHT -> RoundedPolygon.star(6, innerRadius = 0.8f, rounding = CornerRounding(0.2f))
        KnownTopic.GOOD_MORNING -> RoundedPolygon.star(12, innerRadius = 0.82f, rounding = CornerRounding(0.08f))
        KnownTopic.SORRY -> RoundedPolygon(4, rounding = CornerRounding(0.35f))
        KnownTopic.MISS_YOU -> RoundedPolygon.star(4, innerRadius = 0.6f, rounding = CornerRounding(0.35f))
        KnownTopic.ANNIVERSARY -> RoundedPolygon.star(5, innerRadius = 0.7f, rounding = CornerRounding(0.25f))
        KnownTopic.AFTER_FIGHT -> RoundedPolygon(6, rounding = CornerRounding(0.25f))
        KnownTopic.JUST_BECAUSE -> RoundedPolygon.star(9, innerRadius = 0.8f, rounding = CornerRounding(0.15f))
        // A topic added later in the API: one generic soft star.
        null -> RoundedPolygon.star(7, innerRadius = 0.76f, rounding = CornerRounding(0.2f))
    }

    fun shapeDrawable(polygon: RoundedPolygon, color: Int): Drawable = PolygonDrawable(polygon.normalized(), color)

    /** Fills a normalized (0..1) polygon scaled to the drawable bounds. */
    private class PolygonDrawable(polygon: RoundedPolygon, color: Int) : Drawable() {
        private val unitPath: Path = polygon.toPath()
        private val path = Path()
        private val matrix = Matrix()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

        override fun onBoundsChange(bounds: Rect) {
            matrix.setScale(bounds.width().toFloat(), bounds.height().toFloat())
            matrix.postTranslate(bounds.left.toFloat(), bounds.top.toFloat())
            unitPath.transform(matrix, path)
        }

        override fun draw(canvas: Canvas) = canvas.drawPath(path, paint)

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** The Expressive theme's default spatial spring (stiffness 380, damping 0.8 in MDC 1.14.0). */
    fun spatialSpring(context: Context): SpringForce =
        MotionUtils.resolveThemeSpringForce(
            context,
            MaterialR.attr.motionSpringDefaultSpatial,
            MaterialR.style.Motion_Material3_Spring_Expressive_Default_Spatial
        )

    /** Slides [view] in from [fromX] px with the theme spring and fades it in. */
    fun springIn(view: View, fromX: Float) {
        val spring = spatialSpring(view.context)
        view.translationX = fromX
        view.alpha = 0f
        SpringAnimation(view, DynamicAnimation.TRANSLATION_X, 0f).apply {
            setSpring(SpringForce(0f).setStiffness(spring.stiffness).setDampingRatio(spring.dampingRatio))
            start()
        }
        view.animate().alpha(1f).setDuration(180).start()
    }

    /** A small spring "pop" (e.g. the favourite heart). */
    fun pop(view: View) {
        val spring = spatialSpring(view.context)
        view.scaleX = 0.7f
        view.scaleY = 0.7f
        for (property in listOf(DynamicAnimation.SCALE_X, DynamicAnimation.SCALE_Y)) {
            SpringAnimation(view, property, 1f).apply {
                setSpring(
                    SpringForce(1f)
                        .setStiffness(spring.stiffness)
                        .setDampingRatio(SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY)
                )
                start()
            }
        }
    }
}
