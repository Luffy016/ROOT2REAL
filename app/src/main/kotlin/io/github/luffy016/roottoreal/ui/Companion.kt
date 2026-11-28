package io.github.luffy016.roottoreal.ui

import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import io.github.luffy016.roottoreal.R

/** True when the user turned animations off in system settings; infinite effects then stay still. */
@Composable
fun rememberReducedMotion(): Boolean {
    val cr = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/**
 * SWIGO in the app, using the same rendered poses as the widget. [float] makes her drift gently; the offset is
 * applied in the draw layer, so the surrounding screen never recomposes per frame.
 */
@Composable
fun SwigoPortrait(pose: Int, size: Dp, modifier: Modifier = Modifier, float: Boolean = true, description: String? = null) {
    val still = !float || rememberReducedMotion()
    val px = with(LocalDensity.current) { 5f * density }
    val t = if (still) null else rememberInfiniteTransition(label = "swigo").animateFloat(-1f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "drift")
    Image(painterResource(pose), contentDescription = description,
        modifier = modifier.size(size, size * 332f / 400f).graphicsLayer { translationY = (t?.value ?: 0f) * px })
}

/** What SWIGO says on the Quests screen. One line per state of the day; she never talks on a timer. */
enum class Beat(val pose: Int) {
    NotStarted(R.drawable.swigo_curious), Night(R.drawable.swigo_sleepy), Comeback(R.drawable.swigo_comeback),
    Retry(R.drawable.swigo_focused), Boss(R.drawable.swigo_shocked), Waiting(R.drawable.swigo_curious),
    Progress(R.drawable.swigo_happy), Cleared(R.drawable.swigo_proud), GateCleared(R.drawable.swigo_celebrating),
    Rest(R.drawable.swigo_sleepy), Maintenance(R.drawable.swigo_proud), Camp(R.drawable.swigo_sleepy), BossNear(R.drawable.swigo_focused),
}

/** Pure: the day's state decides the beat (unit-tested). [hour] is local 0-23. */
fun companionBeat(started: Boolean, maintenance: Boolean, dayType: String, attempt: Int, done: Int, required: Int,
    cleared: Boolean, missedYesterday: Boolean, hour: Int, paused: Boolean = false, bossInDays: Long? = null): Beat = when {
    paused -> Beat.Camp                                         // a planned break: never guilt
    !started -> Beat.NotStarted
    maintenance -> Beat.Maintenance
    cleared && dayType == "assessment" -> Beat.GateCleared
    cleared -> Beat.Cleared
    hour >= 23 || hour < 5 -> Beat.Night
    dayType == "rest" || required == 0 -> Beat.Rest          // nothing you must do today
    done == 0 && missedYesterday -> Beat.Comeback
    attempt > 0 -> Beat.Retry
    dayType == "assessment" -> Beat.Boss
    bossInDays != null && bossInDays in 1..2 && done == 0 -> Beat.BossNear
    done == 0 -> Beat.Waiting
    else -> Beat.Progress
}

fun companionLine(beat: Beat, left: Int, next: String?): String = when (beat) {
    Beat.NotStarted -> "The gates open soon. I'm ready when you are."
    Beat.Night -> "Oyasumi~ Tomorrow we continue."
    Beat.Comeback -> "OKAERIII! You came back! One quest and the streak starts again."
    Beat.Retry -> "Rematch training. We'll beat that gate this time."
    Beat.Boss -> "Ooooh... this one looks serious. Boss gate today."
    Beat.Waiting -> next?.let { "Boss... \"$it\" is waiting for us." } ?: "Boss... today's floor is waiting for us."
    Beat.Progress -> "YATTA! Another one cleared! $left to go."
    Beat.Cleared -> "Floor cleared. Rest up, Boss. Tomorrow we go deeper."
    Beat.GateCleared -> "BOSS!!! WE ACTUALLY DID IT!"
    Beat.Rest -> "Camp day. Even ghosts rest."
    Beat.Maintenance -> "Journey done! Now we keep it sharp, a little every day."
    Beat.Camp -> "Resting at camp. Get well, recharge. I'll keep watch over the dungeon."
    Beat.BossNear -> "A boss gate is close. Let's get stronger today, Boss."
}
