package io.github.luffy016.roottoreal.widget

import android.content.Context
import android.widget.RemoteViews
import io.github.luffy016.roottoreal.R

/** One frame: a pose drawable nudged by (dx, dy) dp, which is how SWIGO bobs and trembles without extra images. */
data class Frame(val pose: Int, val dx: Int = 0, val dy: Int = 0)

enum class Speed(val layout: Int) {
    FAST(R.layout.swigo_flip_fast), MID(R.layout.swigo_flip_mid), SLOW(R.layout.swigo_flip_slow), SLEEPY(R.layout.swigo_flip_sleepy)
}

/** An 8-frame loop the launcher plays on its own (ViewFlipper autoStart), so SWIGO moves without the app running. */
data class Clip(val frames: List<Frame>, val speed: Speed) {
    init { require(frames.size == SLOTS) { "a clip has exactly $SLOTS frames" } }

    companion object { const val SLOTS = 8 }
}

object Clips {
    private fun bob(pose: Int, blink: Int?, speed: Speed = Speed.SLOW, amp: Int = 4) =
        Clip(listOf(0, amp / 2, amp, amp / 2, 0, amp / 2, amp, amp / 2).mapIndexed { i, y -> Frame(if (i == 6 && blink != null) blink else pose, 0, -y) }, speed)

    private fun tremble(pose: Int, blink: Int?, speed: Speed = Speed.FAST) =
        Clip((0 until Clip.SLOTS).map { i -> Frame(if (i == 7 && blink != null) blink else pose, if (i % 2 == 0) -2 else 2) }, speed)

    private fun wiggle(a: Int, b: Int) = Clip((0 until Clip.SLOTS).map { i -> if (i % 2 == 0) Frame(a) else Frame(b, 0, 2) }, Speed.MID)

    /** Celebration: sway side to side with little hops. */
    private val sway = Clip(listOf(
        Frame(R.drawable.swigo_celebrating), Frame(R.drawable.swigo_celebrating_r3, 0, -3), Frame(R.drawable.swigo_celebrating_r4, 0, -6),
        Frame(R.drawable.swigo_celebrating_r3, 0, -3), Frame(R.drawable.swigo_celebrating), Frame(R.drawable.swigo_celebrating_r2, 0, -3),
        Frame(R.drawable.swigo_celebrating_r1, 0, -6), Frame(R.drawable.swigo_celebrating_r2, 0, -3),
    ), Speed.MID)

    /** Idle loop for each mood. */
    fun mood(key: String): Clip = when (key) {
        "happy" -> bob(R.drawable.swigo_happy, null)                                  // sunglasses: no blink
        "angry" -> tremble(R.drawable.swigo_angry, R.drawable.swigo_angry_b, Speed.MID)
        "frustrated" -> tremble(R.drawable.swigo_frustrated, R.drawable.swigo_frustrated_b)
        "sleepy" -> bob(R.drawable.swigo_sleepy, null, Speed.SLEEPY, 3)
        "focused" -> bob(R.drawable.swigo_focused, R.drawable.swigo_focused_b, Speed.SLOW, 2)
        "proud" -> bob(R.drawable.swigo_proud, R.drawable.swigo_proud_b)
        "celebrating" -> sway
        "comeback" -> bob(R.drawable.swigo_comeback, R.drawable.swigo_comeback_b, Speed.MID, 6)
        "curious" -> bob(R.drawable.swigo_curious, R.drawable.swigo_curious_b)
        else -> bob(R.drawable.swigo_idle, R.drawable.swigo_idle_b)
    }

    /** Short reaction loops, shown for a few seconds after a tap. */
    fun reaction(key: String): Clip = when (key) {
        "pat" -> wiggle(R.drawable.swigo_pat, R.drawable.swigo_pat_squish)
        "love" -> bob(R.drawable.swigo_pat, R.drawable.swigo_pat_b, Speed.MID, 6)
        "dizzy" -> tremble(R.drawable.swigo_shocked, R.drawable.swigo_shocked_b)
        "tail" -> tremble(R.drawable.swigo_shocked, null, Speed.MID)
        "nope" -> tremble(R.drawable.swigo_angry, R.drawable.swigo_angry_b, Speed.MID)
        "pendant" -> bob(R.drawable.swigo_proud, R.drawable.swigo_proud_b, Speed.MID, 3)
        "undo" -> bob(R.drawable.swigo_disappointed, R.drawable.swigo_disappointed_b, Speed.SLOW, 2)
        "sleepy" -> bob(R.drawable.swigo_sleepy, null, Speed.SLEEPY, 2)
        "curious" -> bob(R.drawable.swigo_curious, R.drawable.swigo_curious_b, Speed.MID)
        else -> sway                                                                     // celebrate, alldone, streak
    }

    private val FRAME_IDS = intArrayOf(R.id.f0, R.id.f1, R.id.f2, R.id.f3, R.id.f4, R.id.f5, R.id.f6, R.id.f7)

    /** The clip as RemoteViews. Base padding [margin] dp leaves room for the nudges so frames never clip. */
    fun views(ctx: Context, clip: Clip, description: String, margin: Int = 6): RemoteViews {
        val rv = RemoteViews(ctx.packageName, clip.speed.layout)
        val px = ctx.resources.displayMetrics.density
        fun dp(v: Int) = (v * px).toInt()
        clip.frames.forEachIndexed { i, f ->
            rv.setImageViewResource(FRAME_IDS[i], f.pose)
            rv.setViewPadding(FRAME_IDS[i], dp(margin + f.dx), dp(margin + f.dy), dp(margin - f.dx), dp(margin - f.dy))
        }
        rv.setContentDescription(R.id.swigo_flip, description)
        return rv
    }
}
