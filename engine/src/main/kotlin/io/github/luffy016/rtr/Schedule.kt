package io.github.luffy016.rtr

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class TaskState { LOCKED, AVAILABLE, IN_PROGRESS, COMPLETED, SKIPPED, CARRIED, BACKLOG, MISSED, BEFORE_ENROLLMENT }

/** Stored progress for one task instance (a task id, or routine@day). */
data class Progress(
    val instanceKey: String,
    val taskKey: String,
    val originDay: Int,
    val assignedDate: LocalDate,
    val state: TaskState,
    val carryCount: Int = 0,
)

/** Enrollment facts the schedule needs. Calendar mode only (RTR §6.2). */
data class Plan(
    val startDate: LocalDate,
    val joinDay: Int = 1,
    val pauses: List<ClosedRange<LocalDate>> = emptyList(),
    val dayStartsAt: LocalTime = LocalTime.of(4, 0),
)

sealed interface DayStatus {
    data object NotStarted : DayStatus
    data object Paused : DayStatus
    data class Journey(val day: Int) : DayStatus
    data class Maintenance(val index: Int) : DayStatus
}

data class MissionItem(val instanceKey: String, val task: Task, val originDay: Int, val state: TaskState, val carryCount: Int) {
    val done get() = state == TaskState.COMPLETED
}

data class Mission(val date: LocalDate, val status: DayStatus, val dayType: String, val title: String?, val notes: String?, val items: List<MissionItem>)

enum class DayResult { COMPLETE, PARTIAL, MISSED, REST, PAUSED, BEFORE_ENROLLMENT, MAINTENANCE }

data class DayRecord(val date: LocalDate, val day: Int?, val result: DayResult, val requiredDone: Int, val requiredTotal: Int)

data class Closing(val record: DayRecord, val updates: List<Progress>)

object Occurrences {
    /** Main-journey days a routine can occur on, ignoring weekday filters. */
    fun daysFor(r: Task, durationDays: Int): Set<Int> {
        val s = r.schedule ?: return emptySet()
        val from = s.fromDay ?: 1; val to = s.toDay ?: durationDays
        val base = s.days?.toSet() ?: (from..to step (s.every ?: 1)).toSet()
        return base.filter { it in from..to } .toSet() - s.exceptDays.toSet()
    }

    fun weekdayOk(s: RoutineSchedule?, date: LocalDate): Boolean =
        s?.daysOfWeek?.let { ds -> WEEKDAYS[date.dayOfWeek] in ds } ?: true

    private val WEEKDAYS = mapOf(
        DayOfWeek.MONDAY to "mon", DayOfWeek.TUESDAY to "tue", DayOfWeek.WEDNESDAY to "wed", DayOfWeek.THURSDAY to "thu",
        DayOfWeek.FRIDAY to "fri", DayOfWeek.SATURDAY to "sat", DayOfWeek.SUNDAY to "sun",
    )
}

class Schedule(val roadmap: RtrFile) {
    private val n = roadmap.roadmap!!.durationDays
    private val settings = roadmap.settings ?: Settings()
    private val daysByNumber = roadmap.days.associateBy { it.day }
    private val tasksById: Map<String, Task> =
        (roadmap.days.flatMap { it.tasks } + roadmap.routines + (roadmap.maintenance?.routines ?: emptyList())).associateBy { it.id }

    fun task(key: String): Task? = tasksById[key]

    companion object {
        /** RTR §16.1: the local date of (instant − dayStartsAt). */
        fun logicalDate(at: Instant, zone: ZoneId, dayStartsAt: LocalTime): LocalDate =
            at.atZone(zone).minusHours(dayStartsAt.hour.toLong()).minusMinutes(dayStartsAt.minute.toLong()).toLocalDate()

        fun taskKeyOf(instanceKey: String) = instanceKey.substringBefore('@')
    }

    fun status(date: LocalDate, plan: Plan): DayStatus {
        if (plan.pauses.any { date in it }) return DayStatus.Paused
        val paused = plan.pauses.sumOf { p ->
            val end = minOf(p.endInclusive, date.minusDays(1))
            if (end < p.start || p.start < plan.startDate) 0L else ChronoUnit.DAYS.between(p.start, end) + 1
        }
        val day = (ChronoUnit.DAYS.between(plan.startDate, date) - paused + 1).toInt()
        return when {
            day < 1 -> DayStatus.NotStarted
            day > n -> DayStatus.Maintenance(day - n)
            else -> DayStatus.Journey(day)
        }
    }

    /** The definition's instances for a date (RTR §16.3 parts 2–3), before applying progress. */
    private fun definedInstances(date: LocalDate, status: DayStatus): List<Pair<String, Task>> = when (status) {
        is DayStatus.Journey -> {
            val d = status.day
            daysByNumber[d]?.tasks.orEmpty().map { it.id to it } +
                roadmap.routines.filter { d in Occurrences.daysFor(it, n) && Occurrences.weekdayOk(it.schedule, date) }.map { "${it.id}@$d" to it }
        }
        is DayStatus.Maintenance -> {
            val m = status.index
            val cont = roadmap.routines.filter { it.schedule?.continueInMaintenance == true }
            (cont + (roadmap.maintenance?.routines ?: emptyList()))
                .filter { (m - 1) % (it.schedule?.every ?: 1) == 0 && Occurrences.weekdayOk(it.schedule, date) }
                .map { "${it.id}@m$m" to it }
        }
        else -> emptyList()
    }

    private fun originOf(status: DayStatus) = when (status) { is DayStatus.Journey -> status.day; is DayStatus.Maintenance -> n + status.index; else -> 0 }

    fun mission(date: LocalDate, plan: Plan, progress: Map<String, Progress>): Mission {
        val status = status(date, plan)
        val completed = progress.values.filter { it.state == TaskState.COMPLETED }.map { it.taskKey }.toSet()
        fun stateFor(t: Task, stored: TaskState?): TaskState = when {
            stored != null -> stored
            t.dependsOn.any { it !in completed } -> TaskState.LOCKED
            else -> TaskState.AVAILABLE
        }
        val origin = originOf(status)
        val beforeJoin = status is DayStatus.Journey && status.day < plan.joinDay
        val carried = progress.values
            .filter { it.assignedDate == date && it.originDay != origin && it.state in setOf(TaskState.CARRIED, TaskState.IN_PROGRESS, TaskState.COMPLETED, TaskState.SKIPPED) && it.carryCount > 0 }
            .mapNotNull { p -> tasksById[p.taskKey]?.let { MissionItem(p.instanceKey, it, p.originDay, p.state, p.carryCount) } }
        val own = if (beforeJoin) emptyList() else definedInstances(date, status).map { (key, t) ->
            val p = progress[key]
            MissionItem(key, t, origin, stateFor(t, p?.state), p?.carryCount ?: 0)
        }
        val dayDef = (status as? DayStatus.Journey)?.let { daysByNumber[it.day] }
        val backlog = if (dayDef?.type == "buffer") {
            val budget = (settings.profile.dailyMinutes ?: 0) - own.sumOf { it.task.durationMinutes }
            var used = 0
            progress.values.filter { it.state == TaskState.BACKLOG }.sortedBy { it.originDay }
                .mapNotNull { p -> tasksById[p.taskKey]?.let { MissionItem(p.instanceKey, it, p.originDay, p.state, p.carryCount) } }
                .takeWhile { used += it.task.durationMinutes; used <= budget }
        } else emptyList()
        return Mission(date, status, dayDef?.type ?: "study", dayDef?.title, dayDef?.notes, carried + own + backlog)
    }

    /** Closes one logical date (RTR §16.5, 05-engine-flows §3.1). Pure and deterministic. */
    fun close(date: LocalDate, plan: Plan, progress: Map<String, Progress>): Closing {
        val m = mission(date, plan, progress)
        val status = m.status
        val result0 = when {
            status is DayStatus.Paused -> DayResult.PAUSED
            status is DayStatus.NotStarted -> DayResult.BEFORE_ENROLLMENT
            status is DayStatus.Journey && status.day < plan.joinDay -> DayResult.BEFORE_ENROLLMENT
            else -> null
        }
        if (result0 != null) return Closing(DayRecord(date, (status as? DayStatus.Journey)?.day, result0, 0, 0), emptyList())

        val required = m.items.filter { it.task.priority == "required" }
        val done = required.count { it.done }
        val result = when {
            status is DayStatus.Maintenance -> if (required.isEmpty() || done == required.size) DayResult.MAINTENANCE else DayResult.PARTIAL
            m.dayType == "rest" -> DayResult.REST
            required.isEmpty() -> if (m.items.any { it.done }) DayResult.COMPLETE else DayResult.MISSED
            settings.dayCompletion.rule == "percentRequired" && done * 100 >= required.size * settings.dayCompletion.percent -> DayResult.COMPLETE
            done == required.size -> DayResult.COMPLETE
            done == 0 && m.items.none { it.done } -> DayResult.MISSED
            else -> DayResult.PARTIAL
        }

        val p = settings.missedDay
        // Only work still sitting on this date: re-closing an already closed date changes nothing (idempotent).
        val open = setOf(TaskState.LOCKED, TaskState.AVAILABLE, TaskState.IN_PROGRESS)
        val unfinished = m.items.filter { it.state in open || (it.state == TaskState.CARRIED && progress[it.instanceKey]?.assignedDate == date) }
        val candidates = unfinished.filter {
            when (p.carryForward) { "none" -> false; "required" -> it.task.priority == "required"; else -> true }
        }
        val live = candidates.filterNot { it.carryCount + 1 > p.carryExpiresAfterDays } // expired ones fall to backlog/missed
        val prio = mapOf("required" to 0, "recommended" to 1, "optional" to 2)
        var count = 0; var minutes = 0
        val carry = live.sortedWith(compareBy({ prio[it.task.priority] ?: 3 }, { it.originDay })).filter {
            val ok = count < p.maxCarriedTasks && minutes + it.task.durationMinutes <= p.maxCarriedMinutes
            if (ok) { count++; minutes += it.task.durationMinutes }
            ok
        }.toSet()
        val next = date.plusDays(1)
        val updates = unfinished.map { item ->
            val key = Schedule.taskKeyOf(item.instanceKey)
            when {
                item in carry -> Progress(item.instanceKey, key, item.originDay, next, TaskState.CARRIED, item.carryCount + 1)
                p.backlog && item.task.priority != "optional" -> Progress(item.instanceKey, key, item.originDay, date, TaskState.BACKLOG, item.carryCount)
                else -> Progress(item.instanceKey, key, item.originDay, date, TaskState.MISSED, item.carryCount)
            }
        }
        return Closing(DayRecord(date, (status as? DayStatus.Journey)?.day, result, done, required.size), updates)
    }
}
