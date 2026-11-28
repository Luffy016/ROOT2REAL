package io.github.luffy016.roottoreal.widget

import android.content.Context
import android.widget.RemoteViews
import io.github.luffy016.roottoreal.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

/** One frame: a pose drawable nudged by (dx, dy) dp, which is how SWIGO bobs and trembles without extra images. */
data class Frame(val pose: Int, val dx: Int = 0, val dy: Int = 0)

/** Frame interval is fixed per layout (ViewFlipper's interval can't be changed safely from RemoteViews). STILL = one image, no animation. */
enum class Speed(val layout: Int) {
    STILL(R.layout.swigo_char_still), FAST(R.layout.swigo_char_fast), MID(R.layout.swigo_char_mid), SLOW(R.layout.swigo_char_slow)
}

/** A still pose, or a 16-frame loop the launcher plays on its own (ViewFlipper autoStart) while SWIGO reacts. */
data class Clip(val frames: List<Frame>, val speed: Speed) {
    init { require(if (speed == Speed.STILL) frames.size == 1 else frames.size == SLOTS) { "a clip is 1 still frame or $SLOTS moving frames" } }

    companion object { const val SLOTS = 16 }
}

object Clips {
    /** Room around each frame for the nudges, so a bob never clips. */
    const val MARGIN = 9

    private fun slots(f: (Int) -> Frame) = (0 until Clip.SLOTS).map(f)

    /** Smooth up-and-down float (cosine), with one blink near the bottom of the swing. */
    private fun bob(pose: Int, blink: Int?, speed: Speed = Speed.SLOW, amp: Int = 8) = Clip(slots { i ->
        val y = (amp * (1 - cos(2 * PI * i / Clip.SLOTS)) / 2).roundToInt()
        Frame(if (i == 13 && blink != null) blink else pose, 0, -y)
    }, speed)

    private fun tremble(pose: Int, blink: Int?, speed: Speed = Speed.FAST, amp: Int = 3) =
        Clip(slots { i -> Frame(if (i == 15 && blink != null) blink else pose, if (i % 2 == 0) -amp else amp, if (i % 4 < 2) 0 else -1) }, speed)

    /** Happy squish: pressed down, springs back up. */
    private fun wiggle(a: Int, b: Int) = Clip(slots { i -> if (i % 4 < 2) Frame(a, 0, -3) else Frame(b, 0, 2) }, Speed.MID)

    /** Celebration: sway left and right with a hop as SWIGO passes the middle. */
    private val sway = run {
        val tilt = mapOf(0 to R.drawable.swigo_celebrating, 1 to R.drawable.swigo_celebrating_r3, 2 to R.drawable.swigo_celebrating_r4,
            -1 to R.drawable.swigo_celebrating_r2, -2 to R.drawable.swigo_celebrating_r1)
        val s = listOf(0, 1, 2, 2, 1, 0, -1, -2, -2, -1, 0, 1, 2, 1, 0, -1)
        Clip(s.map { t -> Frame(tilt.getValue(t), 0, -(8 - 4 * abs(t))) }, Speed.MID)
    }

    private fun still(pose: Int) = Clip(listOf(Frame(pose)), Speed.STILL)

    /** At rest SWIGO holds her mood's pose: no animation, so the home screen stays smooth. She moves when she reacts. */
    fun mood(key: String): Clip = still(when (key) {
        "happy" -> R.drawable.swigo_happy
        "angry" -> R.drawable.swigo_angry
        "frustrated" -> R.drawable.swigo_frustrated
        "sleepy" -> R.drawable.swigo_sleepy
        "focused" -> R.drawable.swigo_focused
        "proud" -> R.drawable.swigo_proud
        "celebrating" -> R.drawable.swigo_celebrating
        "comeback" -> R.drawable.swigo_comeback
        "curious" -> R.drawable.swigo_curious
        else -> R.drawable.swigo_idle
    })

    /** Short reaction loops, shown for a few seconds after a tap. */
    fun reaction(key: String): Clip = when (key) {
        "pat" -> wiggle(R.drawable.swigo_pat, R.drawable.swigo_pat_squish)
        "love" -> bob(R.drawable.swigo_pat, R.drawable.swigo_pat_b, Speed.FAST, 9)
        "dizzy" -> tremble(R.drawable.swigo_shocked, R.drawable.swigo_shocked_b, Speed.FAST, 4)
        "tail" -> tremble(R.drawable.swigo_shocked, null, Speed.FAST, 4)
        "nope" -> tremble(R.drawable.swigo_angry, R.drawable.swigo_angry_b, Speed.FAST)
        "pendant" -> bob(R.drawable.swigo_proud, null, Speed.MID, 5)
        "undo" -> bob(R.drawable.swigo_disappointed, R.drawable.swigo_disappointed_b, Speed.SLOW, 3)
        "sleepy" -> bob(R.drawable.swigo_sleepy, null, Speed.SLOW, 3)
        "curious" -> bob(R.drawable.swigo_curious, R.drawable.swigo_curious_b, Speed.MID)
        else -> sway                                                                     // celebrate, alldone, streak
    }

    private val FRAME_IDS = intArrayOf(R.id.f0, R.id.f1, R.id.f2, R.id.f3, R.id.f4, R.id.f5, R.id.f6, R.id.f7,
        R.id.f8, R.id.f9, R.id.f10, R.id.f11, R.id.f12, R.id.f13, R.id.f14, R.id.f15)

    /** The clip as RemoteViews (frames only; the caller wires the touch zones). */
    fun views(ctx: Context, clip: Clip, description: String): RemoteViews {
        val rv = RemoteViews(ctx.packageName, clip.speed.layout)
        val px = ctx.resources.displayMetrics.density
        fun dp(v: Int) = (v * px).toInt()
        clip.frames.forEachIndexed { i, f ->
            rv.setImageViewResource(FRAME_IDS[i], f.pose)
            rv.setViewPadding(FRAME_IDS[i], dp(MARGIN + f.dx), dp(MARGIN + f.dy), dp(MARGIN - f.dx), dp(MARGIN - f.dy))
        }
        rv.setContentDescription(if (clip.speed == Speed.STILL) R.id.f0 else R.id.swigo_flip, description)
        return rv
    }
}
