package io.github.luffy016.roottoreal.data

import android.content.Context
import androidx.room.withTransaction
import io.github.luffy016.rtr.Answers
import io.github.luffy016.rtr.Attempt
import io.github.luffy016.rtr.CardState
import io.github.luffy016.rtr.DayResult
import io.github.luffy016.rtr.DayStatus
import io.github.luffy016.rtr.Evaluation
import io.github.luffy016.rtr.Grade
import io.github.luffy016.rtr.LoadResult
import io.github.luffy016.rtr.Mission
import io.github.luffy016.rtr.MissionItem
import io.github.luffy016.rtr.Plan
import io.github.luffy016.rtr.Progress
import io.github.luffy016.rtr.Question
import io.github.luffy016.rtr.ReciteQueue
import io.github.luffy016.rtr.Response
import io.github.luffy016.rtr.RtrFile
import io.github.luffy016.rtr.RtrLoader
import io.github.luffy016.rtr.Schedule
import io.github.luffy016.rtr.Settings
import io.github.luffy016.rtr.SourceFile
import io.github.luffy016.rtr.SrScheduler
import io.github.luffy016.rtr.TaskState
import io.github.luffy016.rtr.Xp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** A recall card: a question asked forwards, or backwards when [reverse]. */
data class Card(val key: String, val question: Question, val reverse: Boolean) {
    val prompt get() = if (reverse) question.reverse!!.prompt else question.prompt
}

class Active(val enrollment: EnrollmentEntity, val roadmap: RtrFile, val schedule: Schedule, val plan: Plan) {
    val settings: Settings get() = roadmap.settings ?: Settings()
    val zone: ZoneId get() = ZoneId.of(enrollment.zoneId)
    fun today(now: Instant = Instant.now()): LocalDate = Schedule.logicalDate(now, zone, plan.dayStartsAt)
}

class Repo(private val ctx: Context, private val db: RtrDb) {
    private val dao = db.dao()
    private val cache = HashMap<Long, RtrFile>()

    suspend fun validate(files: List<SourceFile>): LoadResult = withContext(Dispatchers.Default) { RtrLoader.load(files) }

    /** Copies the source files into private storage and records the version (IMP-07/08). */
    suspend fun store(files: List<SourceFile>, r: RtrFile): Long = withContext(Dispatchers.IO) {
        val meta = r.roadmap!!
        val dir = File(ctx.filesDir, "roadmaps/${meta.id}/${meta.version}-${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            files.forEachIndexed { i, f -> File(dir, "$i.json").writeText(f.text) }
            dao.insertVersion(RoadmapVersionEntity(externalId = meta.id, version = meta.version, title = meta.title, dir = dir.path, importedAt = System.currentTimeMillis()))
        } catch (e: Exception) {
            dir.deleteRecursively(); throw e
        }
    }

    private suspend fun roadmap(versionId: Long): RtrFile = cache.getOrPut(versionId) {
        withContext(Dispatchers.IO) {
            val v = dao.version(versionId)!!
            val files = File(v.dir).listFiles()!!.sortedBy { it.name }.map { SourceFile(it.name, it.readText()) }
            (RtrLoader.load(files) as LoadResult.Ok).roadmap
        }
    }

    /** One active enrollment (ADR-0004): activating archives the previous one, keeping its history. */
    suspend fun activate(versionId: Long, startDate: LocalDate, joinDay: Int) {
        val r = roadmap(versionId)
        val dayStart = LocalTime.parse(r.settings?.profile?.dayStartsAt ?: "04:00")
        db.withTransaction {
            dao.archiveActive()
            dao.insertEnrollment(EnrollmentEntity(versionId = versionId, startDate = startDate.toString(), joinDay = joinDay,
                zoneId = ZoneId.systemDefault().id, dayStartMin = dayStart.hour * 60 + dayStart.minute, status = "active",
                lastClosedDate = null, createdAt = System.currentTimeMillis()))
        }
    }

    fun activeFlow() = dao.activeFlow()

    suspend fun active(): Active? {
        val e = dao.active() ?: return null
        val r = roadmap(e.versionId)
        val plan = Plan(LocalDate.parse(e.startDate), e.joinDay, dayStartsAt = LocalTime.of(e.dayStartMin / 60, e.dayStartMin % 60))
        return Active(e, r, Schedule(r), plan)
    }

    private suspend fun progressMap(e: Long): Map<String, Progress> = dao.progress(e).associate {
        it.instanceKey to Progress(it.instanceKey, it.taskKey, it.originDay, LocalDate.parse(it.assignedDate), TaskState.valueOf(it.state), it.carryCount)
    }

    suspend fun checked(e: Long): Map<String, Set<String>> =
        dao.progress(e).associate { it.instanceKey to it.checked.split(',').filter(String::isNotEmpty).toSet() }

    /** Closes every unclosed logical date before today, one transaction each (RTR §16.5). */
    suspend fun catchUp(a: Active) {
        val today = a.today()
        var d = a.enrollment.lastClosedDate?.let { LocalDate.parse(it).plusDays(1) } ?: a.plan.startDate
        while (d < today) {
            val date = d
            val progress = progressMap(a.enrollment.id)
            val c = a.schedule.close(date, a.plan, progress)
            val now = System.currentTimeMillis()
            val recite = dao.attempts(a.enrollment.id).filter { it.logicalDate == date.toString() && it.scheduling }
            val score = Xp.dailyScore(c.record.requiredDone, c.record.requiredTotal, recite.count { it.correct }, recite.size,
                if (c.record.requiredTotal > 0) a.settings.quiz.dailyRecite.questionsPerDay else 0, 0, 0)
            db.withTransaction {
                dao.upsertProgress(c.updates.map { it.toEntity(a.enrollment.id, now, "") })
                dao.insertEvents(c.updates.map { TaskEventEntity(enrollmentId = a.enrollment.id, instanceKey = it.instanceKey, toState = it.state.name, cause = "closing", at = now, logicalDate = date.toString()) })
                dao.upsertDay(DayRecordEntity(a.enrollment.id, date.toString(), c.record.day, c.record.result.name, c.record.requiredDone, c.record.requiredTotal,
                    if (c.record.result in setOf(DayResult.PAUSED, DayResult.REST, DayResult.BEFORE_ENROLLMENT)) -1 else score))
                if (c.record.result == DayResult.COMPLETE)
                    dao.insertXp(XpEntity(enrollmentId = a.enrollment.id, sourceKey = "day:${a.enrollment.id}:$date", amount = a.settings.scoring.dayCompleteBonus.coerceIn(0, 200),
                        reason = "Day complete", reversesId = null, at = now, logicalDate = date.toString()))
                dao.setLastClosed(a.enrollment.id, date.toString())
            }
            d = d.plusDays(1)
        }
    }

    suspend fun mission(a: Active, date: LocalDate = a.today()): Mission = a.schedule.mission(date, a.plan, progressMap(a.enrollment.id))

    /** Any user state change, with its XP effect in the same transaction (03 §5.2). */
    suspend fun setState(a: Active, item: MissionItem, to: TaskState) {
        val e = a.enrollment.id
        val today = a.today()
        val now = System.currentTimeMillis()
        val checked = checked(e)[item.instanceKey].orEmpty().joinToString(",")
        val assigned = today // work counts on the date it is done
        db.withTransaction {
            dao.upsertProgress(listOf(TaskProgressEntity(e, item.instanceKey, Schedule.taskKeyOf(item.instanceKey), item.originDay, assigned.toString(), to.name, item.carryCount, checked, now)))
            dao.insertEvents(listOf(TaskEventEntity(enrollmentId = e, instanceKey = item.instanceKey, toState = to.name, cause = "user", at = now, logicalDate = today.toString())))
            val prefix = "task:$e:${item.instanceKey}:"
            val awards = dao.xpByPrefix(prefix)
            val reversed = dao.xpByPrefix("rev:").mapNotNull { it.reversesId }.toSet()
            val live = awards.filter { it.id !in reversed }
            if (to == TaskState.COMPLETED && live.isEmpty() && item.originDay >= a.plan.joinDay)
                dao.insertXp(XpEntity(enrollmentId = e, sourceKey = prefix + (awards.size + 1), amount = Xp.forTask(item.task, a.settings.scoring),
                    reason = item.task.title, reversesId = null, at = now, logicalDate = today.toString()))
            if (item.state == TaskState.COMPLETED && to != TaskState.COMPLETED)
                live.forEach { dao.insertXp(XpEntity(enrollmentId = e, sourceKey = "rev:${it.id}", amount = -it.amount, reason = "Reopened: ${item.task.title}", reversesId = it.id, at = now, logicalDate = today.toString())) }
        }
    }

    suspend fun toggleCheck(a: Active, item: MissionItem, checkId: String) {
        val e = a.enrollment.id
        val set = checked(e)[item.instanceKey].orEmpty().toMutableSet().apply { if (!add(checkId)) remove(checkId) }
        val state = if (item.state == TaskState.AVAILABLE) TaskState.IN_PROGRESS else item.state
        dao.upsertProgress(listOf(TaskProgressEntity(e, item.instanceKey, Schedule.taskKeyOf(item.instanceKey), item.originDay,
            a.today().toString(), state.name, item.carryCount, set.joinToString(","), System.currentTimeMillis())))
    }

    // ---- Daily Recite ----

    private fun cards(a: Active, mission: Mission): List<Card> {
        val day = when (val s = mission.status) { is DayStatus.Journey -> s.day; is DayStatus.Maintenance -> Int.MAX_VALUE; else -> 0 }
        val completedTasks = mission.items.filter { it.done }.map { it.task.id }.toSet()
        val tracks = a.settings.quiz.dailyRecite.tracks
        return a.roadmap.questions.filter { q ->
            q.review?.enabled != false && (tracks == null || q.track in tracks) && when {
                q.unlock?.day != null -> q.unlock!!.day!! <= day
                q.unlock?.task != null -> q.unlock!!.task in completedTasks || day == Int.MAX_VALUE
                else -> true
            }
        }.flatMap { q -> listOfNotNull(Card(q.id, q, false), q.reverse?.let { Card("${q.id}~r", q, true) }) }
    }

    private suspend fun cardHistory(e: Long): Map<String, List<Attempt>> {
        val overridden = dao.overrides(e).toSet()
        return dao.attempts(e).groupBy({ it.cardKey }) {
            Attempt(LocalDate.parse(it.logicalDate), Grade.valueOf(it.grade), it.scheduling, it.id in overridden)
        }
    }

    suspend fun reciteQueue(a: Active): List<Card> {
        val today = a.today()
        val mission = mission(a)
        val all = cards(a, mission).associateBy { it.key }
        val sr = SrScheduler(a.settings.quiz.spacedRepetition.preset, a.settings.quiz.spacedRepetition.maxIntervalDays)
        val history = cardHistory(a.enrollment.id)
        val states: Map<String, CardState> = history.mapValues { (k, at) -> sr.replay(k, at) }
        val doneToday = history.filter { (_, at) -> at.any { it.date == today && it.scheduling } }.keys
        val newToday = history.count { (_, at) -> at.first().date == today }
        val cfg = if (mission.status is DayStatus.Maintenance) a.roadmap.maintenance?.dailyRecite ?: a.settings.quiz.dailyRecite else a.settings.quiz.dailyRecite
        val remaining = cfg.questionsPerDay - doneToday.size
        if (remaining <= 0) return emptyList()
        return ReciteQueue.build(all.keys.filter { it !in doneToday }, states - doneToday, today, remaining, cfg.maxNewPerDay, newToday)
            .mapNotNull { all[it] }
    }

    fun evaluate(a: Active, card: Card, response: Response): Evaluation {
        val q = a.settings.quiz
        val base = Answers.Rules().with(q.normalization)
        return Answers.evaluate(card.question, card.reverse, response, base, q.decimalComma)
    }

    /** Stores the attempt immediately (never lost), awards answer XP within the daily cap, completes recite tasks. Returns the attempt id. */
    suspend fun submit(a: Active, card: Card, response: String, grade: Grade, correct: Boolean, ms: Long): Long {
        val e = a.enrollment.id
        val today = a.today().toString()
        val now = System.currentTimeMillis()
        val id = db.withTransaction {
            val id = dao.insertAttempt(AttemptEntity(enrollmentId = e, cardKey = card.key, response = response, grade = grade.name, correct = correct,
                scheduling = true, responseMs = ms, at = now, logicalDate = today))
            val cap = a.settings.scoring.answerXp.dailyCap.coerceAtMost(1000)
            val xp = a.settings.scoring.answerXp.correctReview.coerceIn(0, 20)
            if (correct && dao.xpOn(today, "ans:") + xp <= cap)
                dao.insertXp(XpEntity(enrollmentId = e, sourceKey = "ans:$id", amount = xp, reason = "Correct answer", reversesId = null, at = now, logicalDate = today))
            id
        }
        completeReciteTasks(a)
        return id
    }

    suspend fun overrideAttempt(attemptId: Long) = dao.insertOverride(OverrideEntity(attemptId, System.currentTimeMillis()))

    private suspend fun completeReciteTasks(a: Active) {
        val today = a.today()
        val answered = dao.attempts(a.enrollment.id).count { it.logicalDate == today.toString() && it.scheduling }
        val noMore = reciteQueue(a).isEmpty()
        mission(a).items.filter { it.task.completion.mode == "recite" && !it.done && it.state != TaskState.SKIPPED }
            .filter { answered >= (it.task.completion.count ?: 0) || noMore }
            .forEach { setState(a, it, TaskState.COMPLETED) }
    }

    // ---- statistics: read-only streams of stored records ----
    fun xpFlow() = dao.xpFlow()
    fun daysFlow(e: Long) = dao.daysFlow(e)
    fun attemptsFlow(e: Long) = dao.attemptsFlow(e)
    fun progressFlow(e: Long) = dao.progressFlow(e)
}

private fun Progress.toEntity(e: Long, now: Long, checked: String) =
    TaskProgressEntity(e, instanceKey, taskKey, originDay, assignedDate.toString(), state.name, carryCount, checked, now)
