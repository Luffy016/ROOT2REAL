package io.github.luffy016.roottoreal.widget

import android.content.Context
import io.github.luffy016.roottoreal.R
import kotlin.random.Random

/** One line of dialogue: mixed EN+JP, English, romaji, and an optional clean variant used while profanity is off. */
class Line(val mx: String, val en: String, val jp: String, val clean: String? = null)

/** A widget mood: pose image (glow baked in), nicknames and lines. Source of truth: widget/app.js MOODS. */
class Mood(val key: String, val label: String, val pose: Int, val nicks: List<String>, val lines: List<Line>)

object Swigo {
    val MOODS = listOf(
        Mood("happy", "Happy · Cool Boss", R.drawable.swigo_happy, listOf("Boss", "Legend", "Superstar"), listOf(
            Line("Yatta! Look at you, {n}!", "Nice work! Look at you, {n}!", "Yatta! Sugoi ne, {n}!"),
            Line("Ehehe~ That's my {n}!", "Hehe, that's my {n}!", "Ehehe~ Ore no {n} da!"))),
        Mood("angry", "Angry · Baka", R.drawable.swigo_angry, listOf("Baka", "Dummy"), listOf(
            Line("BAKA! You know what needs to be done!", "Hey! You know what needs to be done!", "BAKA! Yaru koto wakatteru deshou!"),
            Line("Mouuuu! Open your session!", "Ugh! Open your session!", "Mouuuu! Session hiraite!"))),
        Mood("frustrated", "Frustrated · Chaos", R.drawable.swigo_frustrated, listOf("Idiot", "You menace"), listOf(
            Line("YOU ASSHOLE. DO YOUR SESSION, YOU MF.", "YOU ABSOLUTE IDIOT. DO YOUR SESSION.", "BAKA BAKA BAKA! SESSION. IMA!", "YOU MENACE. DO YOUR SESSION. NOW."),
            Line("BOSS. THE SESSION. NOW.", "{N}. THE SESSION. NOW.", "BOSS. SESSION. IMA SUGU."))),
        Mood("sleepy", "Sleepy", R.drawable.swigo_sleepy, listOf("Sleepyhead"), listOf(
            Line("Oyasumi~ {n}, even stars need sleep.", "Good night~ {n}, even stars need sleep.", "Oyasumi~ {n}, hoshi mo nemuru no yo."))),
        Mood("focused", "Focused", R.drawable.swigo_focused, listOf("Soldier", "Champion"), listOf(
            Line("Yoshi! No distractions.", "Alright! No distractions, {n}.", "Yoshi! Shuuchuu da, {n}!"))),
        Mood("proud", "Proud", R.drawable.swigo_proud, listOf("My genius", "Big Boss"), listOf(
            Line("Sugoi! I'm genuinely proud of you.", "Amazing! I'm genuinely proud of you, {n}.", "Sugoi! Hontou ni hokorashii yo, {n}."))),
        Mood("celebrating", "Celebrating", R.drawable.swigo_celebrating, listOf("THE GOAT"), listOf(
            Line("YATTA!!! WE DID IT!", "WE DID IT!!!", "YATTA!!! YARIMASHITA!"))),
        Mood("comeback", "Comeback", R.drawable.swigo_comeback, listOf("Senpai", "You little rascal"), listOf(
            Line("OKAERIII, BOSS!", "WELCOME BACK, {n}!", "OKAERI NASAI, {n}!"))),
        Mood("curious", "Curious", R.drawable.swigo_curious, listOf("Boss"), listOf(
            Line("Nani?! What's this?", "Huh?! What's this?", "Nani kore?! Nani nani?"))),
    ).associateBy { it.key }

    val PATS = listOf(
        Line("Ehehe~ more pats, {n}!", "Hehe, more pats, {n}!", "Ehehe~ moto moto, {n}!"),
        Line("Nyaa~ ...don't stop.", "Mmm... don't stop.", "Nyaa~ yamenai de..."),
        Line("H-hey! ...okay, one more.", "H-hey! ...okay, one more.", "Chotto! ...mou ikkai."),
    )
    val CELEBRATE = Line("YATTA!!! WE DID IT!", "WE DID IT!!!", "YATTA!!! YARIMASHITA!")
    val ALL_DONE = Line("ALL DONE! Nothing left, {n}!", "ALL DONE! Nothing left, {n}!", "ZENBU OWATTA! {n}!")

    const val PAT_MS = 1800L
    const val CELEBRATE_MS = 2400L

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("swigo", Context.MODE_PRIVATE)

    // ---- settings (defaults chosen by the owner: mixed, normal, clean) ----
    fun lang(ctx: Context) = prefs(ctx).getString("lang", "mx")!!          // mx | en | jp
    fun intensity(ctx: Context) = prefs(ctx).getString("inten", "normal")!! // calm | normal | chaotic
    fun profanity(ctx: Context) = prefs(ctx).getBoolean("prof", false)
    fun moodOverride(ctx: Context) = prefs(ctx).getString("mood", "auto")!!
    fun pats(ctx: Context) = prefs(ctx).getInt("pats", 0)
    fun set(ctx: Context, key: String, value: Any) = prefs(ctx).edit().apply {
        when (value) { is String -> putString(key, value); is Boolean -> putBoolean(key, value); is Int -> putInt(key, value) }
        remove("line") // re-pick the line so the change shows at once
    }.apply()

    fun format(ctx: Context, l: Line, nick: String) = format(l, nick, lang(ctx), intensity(ctx), profanity(ctx))

    /** Formats a line per language, profanity and intensity (handoff §6). Pure, so it is unit-tested. */
    fun format(l: Line, nick: String, lang: String, intensity: String, profanity: Boolean): String {
        var t = when (lang) { "en" -> l.en; "jp" -> l.jp; else -> l.mx }
        if (!profanity && l.clean != null) t = l.clean
        t = t.replace("{n}", nick).replace("{N}", nick.uppercase())
        return when (intensity) {
            "calm" -> t.replace(Regex("!+"), ".").let { if (it == it.uppercase()) it.first() + it.drop(1).lowercase() else it }
            "normal" -> t.replace(Regex("!{2,}"), "!")
            else -> t.replace(Regex("[.!]+$"), "") + "!!"
        }
    }

    /** The mood's line and nickname stay put until the mood changes, so the bubble doesn't reshuffle on every refresh. */
    fun lineFor(ctx: Context, mood: Mood): Pair<String, String> {
        val p = prefs(ctx)
        val saved = p.getString("line", null)?.split('|')
        if (saved != null && saved.size == 3 && saved[0] == mood.key) {
            val l = mood.lines.getOrNull(saved[1].toInt()); if (l != null) return format(ctx, l, saved[2]) to saved[2]
        }
        val i = Random.nextInt(mood.lines.size); val nick = mood.nicks.random()
        p.edit().putString("line", "${mood.key}|$i|$nick").apply()
        return format(ctx, mood.lines[i], nick) to nick
    }

    // ---- temporary reactions (head pat, completion), shown until [until] ----
    data class Temp(val pose: Int, val text: String, val until: Long)

    fun temp(ctx: Context, now: Long = System.currentTimeMillis()): Temp? {
        val p = prefs(ctx); val until = p.getLong("tempUntil", 0)
        if (now >= until) return null
        return Temp(p.getInt("tempPose", R.drawable.swigo_pat), p.getString("tempText", "")!!, until)
    }

    fun setTemp(ctx: Context, pose: Int, line: Line, ms: Long, suffix: String = "") {
        val nick = prefs(ctx).getString("line", null)?.split('|')?.getOrNull(2) ?: "Boss"
        prefs(ctx).edit().putInt("tempPose", pose).putString("tempText", format(ctx, line, nick) + suffix)
            .putLong("tempUntil", System.currentTimeMillis() + ms).apply()
    }

    fun pat(ctx: Context) {
        prefs(ctx).edit().putInt("pats", pats(ctx) + 1).apply()
        setTemp(ctx, R.drawable.swigo_pat, PATS.random(), PAT_MS)
    }
}
