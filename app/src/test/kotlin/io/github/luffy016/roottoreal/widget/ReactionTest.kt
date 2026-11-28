package io.github.luffy016.roottoreal.widget

import kotlin.test.Test
import kotlin.test.assertEquals

class ReactionTest {
    private fun r(zone: String = "head", combo: Int = 1, mood: String = "happy", pat: Int = 1) = Swigo.reaction(zone, combo, mood, pat).clip

    @Test fun zones() {
        assertEquals("pat", r())
        assertEquals("tail", r("tail"))
        assertEquals("pendant", r("pendant"))
        assertEquals("tail", r("tail", mood = "angry"))           // the tail always gets a yelp
    }

    @Test fun combosEscalate() {
        assertEquals("pat", r(combo = 3))
        assertEquals("love", r(combo = 4))
        assertEquals("dizzy", r(combo = 7))
        assertEquals("love", r(pat = 50))                           // every 50th pat is a milestone
    }

    @Test fun angrySwigoRefusesPatsUntilYouInsist() {
        assertEquals("nope", r(mood = "angry"))
        assertEquals("nope", r(mood = "frustrated", combo = 2))
        assertEquals("pat", r(mood = "angry", combo = 3))            // ...fine, ONE pat
        assertEquals("sleepy", r(mood = "sleepy", combo = 5))
    }

    @Test fun restingSwigoIsStillAndReactionsMove() {
        listOf("happy", "angry", "frustrated", "sleepy", "focused", "proud", "celebrating", "comeback", "curious", "idle")
            .forEach { assertEquals(Speed.STILL, Clips.mood(it).speed) }       // no constant animation at rest
        listOf("pat", "love", "dizzy", "tail", "nope", "pendant", "undo", "sleepy", "curious", "celebrate")
            .forEach { assertEquals(Clip.SLOTS, Clips.reaction(it).frames.size) }
    }
}
