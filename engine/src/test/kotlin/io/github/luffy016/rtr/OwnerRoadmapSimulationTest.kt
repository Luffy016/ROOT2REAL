package io.github.luffy016.rtr

import java.io.File
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Acceptance criterion 15: the owner's real roadmap runs day 1 → last day → maintenance.
 * The file is personal and git-ignored (private/), so the test is skipped where it's absent.
 */
class OwnerRoadmapSimulationTest {
    private val file = File("../private/cyber-to-germany.rtr.json")
    private val bank = File("../private/cyber-to-germany.cheatsheet.rtr-part.json")
    private fun sources() = listOf(file, bank).map { SourceFile(it.name, it.readText()) }

    private fun simulate(skipEvery: Int): Pair<List<DayRecord>, Map<String, Progress>> {
        val r = (RtrLoader.load(sources()) as? LoadResult.Ok)?.roadmap
            ?: error((RtrLoader.load(sources()) as LoadResult.Failed).findings.joinToString("\n"))
        val s = Schedule(r)
        val plan = Plan(LocalDate.parse(r.settings!!.profile.startDate!!))
        val progress = HashMap<String, Progress>()
        val records = ArrayList<DayRecord>()
        val seen = HashSet<String>()
        for (i in 0 until r.roadmap!!.durationDays + 3) {
            val date = plan.startDate.plusDays(i.toLong())
            val m = s.mission(date, plan, progress)
            if (m.status is DayStatus.Journey) {
                val day = (m.status as DayStatus.Journey).day
                val defined = r.days.single { it.day == day }.tasks.map { it.id }.toSet()
                assertTrue(m.items.map { it.instanceKey }.containsAll(defined), "day $day misses tasks")
                m.items.forEach { assertTrue(seen.add(it.instanceKey + "@" + date), "duplicate ${it.instanceKey} on $date") }
                assertTrue(m.items.none { it.carryCount > 0 }, "carryForward none: nothing may be carried")
            }
            if (skipEvery == 0 || (i + 1) % skipEvery != 0)
                m.items.forEach { progress[it.instanceKey] = Progress(it.instanceKey, Schedule.taskKeyOf(it.instanceKey), it.originDay, date, TaskState.COMPLETED) }
            val c = s.close(date, plan, progress)
            c.updates.forEach { progress[it.instanceKey] = it }
            assertTrue(s.close(date, plan, progress).updates.isEmpty(), "closing $date twice must change nothing")
            records += c.record
        }
        return records to progress
    }

    @Test fun cheatsheetAnswersGradeAsWritten() {
        if (!file.exists()) return
        val q = (RtrLoader.load(sources()) as LoadResult.Ok).roadmap.questions.associateBy { it.id }
        val r = Answers.Rules()
        assertTrue(Answers.evaluate(q.getValue("q-port-22"), false, Response.Text("ssh"), r, false).correct)
        assertTrue(Answers.evaluate(q.getValue("q-port-22"), true, Response.Text("22"), r, false).correct)
        assertTrue(!Answers.evaluate(q.getValue("q-port-22"), true, Response.Text("2222"), r, false).correct)
        assertTrue(Answers.evaluate(q.getValue("q-subnet-hosts-26"), false, Response.Text("62"), r, false).correct)
        assertTrue(Answers.evaluate(q.getValue("q-osi-4"), false, Response.Text("transport"), r, false).correct)
        assertTrue(Answers.evaluate(q.getValue("q-linux-show-current-folder"), false, Response.Text("pwd"), r, false).correct)
        assertEquals(170, q.size)
    }

    @Test fun perfectLearnerReachesMaintenance() {
        if (!file.exists()) return
        val (records, _) = simulate(0)
        assertEquals(309, records.count { it.result == DayResult.COMPLETE })
        assertEquals(DayResult.MAINTENANCE, records.last().result)
        assertEquals(309, Streaks.current(records.take(309), null))
    }

    @Test fun missedDaysGoToBacklogNeverDoubleUp() {
        if (!file.exists()) return
        val (records, progress) = simulate(5)
        val missed = records.count { it.result == DayResult.MISSED }
        assertEquals(61, missed) // every 5th of 309 days (61); maintenance days don't count
        assertTrue(progress.values.count { it.state == TaskState.BACKLOG } > 0)
    }
}
