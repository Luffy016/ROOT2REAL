package io.github.luffy016.rtr

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

enum class Severity { ERROR, WARNING, INFO }

data class Finding(val code: String, val severity: Severity, val file: String, val path: String, val message: String)

sealed interface LoadResult {
    data class Ok(val roadmap: RtrFile, val findings: List<Finding>) : LoadResult
    data class Failed(val findings: List<Finding>) : LoadResult
}

/** One input file: its display name and full text. Size is checked by the caller before reading (E101). */
data class SourceFile(val name: String, val text: String)

object RtrLoader {
    const val MAX_BYTES = 20 * 1024 * 1024
    const val SUPPORTED_MINOR = 0
    private const val MAX_DEPTH = 32
    private const val MAX_STRING = 20_000

    private val strict = Json { ignoreUnknownKeys = false }
    private val lenient = Json { ignoreUnknownKeys = true }

    fun load(files: List<SourceFile>): LoadResult {
        val findings = mutableListOf<Finding>()
        val parsed = files.mapNotNull { f -> parseOne(f, findings)?.let { f.name to it } }
        if (findings.any { it.severity == Severity.ERROR }) return LoadResult.Failed(findings)

        val mains = parsed.filter { it.second.kind == "roadmap" }
        val frags = parsed.filter { it.second.kind == "fragment" }
        if (mains.size != 1) {
            findings += err("E304", files.firstOrNull()?.name ?: "", "", if (mains.isEmpty()) "No main roadmap file was selected (only fragments)." else "More than one main roadmap file was selected.")
            return LoadResult.Failed(findings)
        }
        val (mainName, main) = mains.single()
        val meta = main.roadmap!!
        val expected = main.pkg?.parts ?: 0
        frags.forEach { (name, f) ->
            if (f.fragmentOf?.id != meta.id || f.fragmentOf.version != meta.version)
                findings += err("E301", name, "/fragmentOf", "This part belongs to ${f.fragmentOf?.id} ${f.fragmentOf?.version}, not ${meta.id} ${meta.version}.")
        }
        val indexes = frags.map { it.second.part!!.index }
        if (indexes.size != indexes.toSet().size || indexes.any { it !in 1..expected })
            findings += err("E303", mainName, "/package", "Part numbers must be 1 to $expected, each used once. Got: ${indexes.sorted()}.")
        val missing = (1..expected).toSet() - indexes.toSet()
        if (missing.isNotEmpty() || frags.size != expected)
            findings += err("E302", mainName, "/package/parts", "This roadmap has $expected part file(s); missing part(s): ${missing.sorted().ifEmpty { listOf("extra files given") }}. Select all parts together.")
        if (findings.any { it.severity == Severity.ERROR }) return LoadResult.Failed(findings)

        val merged = frags.map { it.second }.fold(main) { acc, f ->
            acc.copy(
                days = acc.days + f.days, routines = acc.routines + f.routines, resources = acc.resources + f.resources,
                projects = acc.projects + f.projects, milestones = acc.milestones + f.milestones, deadlines = acc.deadlines + f.deadlines,
                questions = acc.questions + f.questions, quizzes = acc.quizzes + f.quizzes,
                journalTemplates = acc.journalTemplates + f.journalTemplates, achievements = acc.achievements + f.achievements,
                notifications = acc.notifications + f.notifications,
            )
        }
        findings += Validator.validate(merged, mainName)
        return if (findings.any { it.severity == Severity.ERROR }) LoadResult.Failed(findings) else LoadResult.Ok(merged, findings)
    }

    private fun parseOne(f: SourceFile, out: MutableList<Finding>): RtrFile? {
        if (f.text.length > MAX_BYTES) { out += err("E101", f.name, "", "The file is larger than 20 MB."); return null }
        val depth = maxDepth(f.text)
        if (depth > MAX_DEPTH) { out += err("E104", f.name, "", "The JSON is nested $depth levels deep; the limit is $MAX_DEPTH."); return null }
        val tree = try {
            // shortcut: duplicate member names (E106) aren't detected yet; the last value wins.
            Json.parseToJsonElement(f.text.removePrefix("﻿"))
        } catch (e: SerializationException) {
            out += err("E103", f.name, "", "Not valid JSON: ${e.message?.lineSequence()?.firstOrNull()}"); return null
        }
        if (tree !is JsonObject) { out += err("E107", f.name, "", "The file must contain a JSON object."); return null }
        longStringPath(tree, "")?.let { out += err("E105", f.name, it, "A text value is longer than $MAX_STRING characters."); return null }

        val version = (tree["rtr"] as? JsonPrimitive)?.content
        val m = version?.let { Regex("""^(\d+)\.(\d+)$""").matchEntire(it) }
        if (m == null) { out += err("E201", f.name, "/rtr", "Missing or invalid \"rtr\" version (expected \"1.0\")."); return null }
        val (major, minor) = m.destructured
        if (major != "1") { out += err("E202", f.name, "/rtr", "This file uses RTR $version. This app supports RTR 1.x; a newer app version is needed."); return null }
        val isLenient = minor.toInt() > SUPPORTED_MINOR
        if (isLenient) out += Finding("W203", Severity.WARNING, f.name, "/rtr", "This file uses RTR $version, newer than this app (1.$SUPPORTED_MINOR). Unknown fields are ignored.")
        val kind = (tree["kind"] as? JsonPrimitive)?.content
        if (kind != "roadmap" && kind != "fragment") { out += err("E207", f.name, "/kind", "\"kind\" must be \"roadmap\" or \"fragment\"."); return null }

        val file = try {
            (if (isLenient) lenient else strict).decodeFromJsonElement(RtrFile.serializer(), stripExtensions(tree))
        } catch (e: SerializationException) {
            out += err("E205", f.name, "", friendly(e.message ?: "Structure error")); return null
        } catch (e: IllegalArgumentException) {
            out += err("E206", f.name, "", friendly(e.message ?: "Structure error")); return null
        }
        if (kind == "roadmap" && file.roadmap == null) out += err("E205", f.name, "/roadmap", "A roadmap file needs a \"roadmap\" section.")
        if (kind == "fragment") {
            if (file.fragmentOf == null || file.part == null) out += err("E205", f.name, "", "A part file needs \"fragmentOf\" and \"part\".")
            val mainOnly = listOf("roadmap" to file.roadmap, "package" to file.pkg, "settings" to file.settings, "maintenance" to file.maintenance, "features" to file.features)
                .filter { it.second != null }.map { it.first } +
                listOf("tracks" to file.tracks, "phases" to file.phases).filter { it.second.isNotEmpty() }.map { it.first }
            if (mainOnly.isNotEmpty()) out += err("E211", f.name, "", "A part file can't contain: ${mainOnly.joinToString()}. Put these in the main file.")
        }
        return file
    }

    /** kotlinx messages name the unknown key and JSON path; add a "did you mean" hint (E204). */
    private fun friendly(msg: String): String {
        val first = msg.lineSequence().first().trim()
        val unknown = Regex("""Encountered an unknown key '([^']+)'""").find(first)?.groupValues?.get(1) ?: return first
        val hint = KNOWN_KEYS.minByOrNull { editDistance(it, unknown) }?.takeIf { editDistance(it, unknown) <= 3 }
        val path = Regex("""at (?:offset \d+ at )?path:? ?(\S+)""").find(first)?.groupValues?.get(1).orEmpty()
        return "Unknown field \"$unknown\"${if (path.isNotEmpty()) " at $path" else ""}." + (hint?.let { " Did you mean \"$it\"?" } ?: "")
    }

    private val KNOWN_KEYS = listOf(
        "durationMinutes", "dependsOn", "instructions", "completion", "resources", "priority", "track", "title", "type",
        "schedule", "fromDay", "toDay", "every", "daysOfWeek", "exceptDays", "continueInMaintenance", "minMinutes",
        "checklist", "journalTemplate", "minScorePercent", "renamedFrom", "durationDays", "createdAt", "authors",
        "language", "subject", "version", "accepted", "explanation", "unlock", "reverse", "prompt", "answer", "tags",
        "difficulty", "maxCarriedTasks", "maxCarriedMinutes", "carryForward", "carryExpiresAfterDays", "dayStartsAt",
        "dailyMinutes", "questionsPerDay", "maxNewPerDay", "missedGate", "repeatDays", "maxRepeats", "fragmentOf", "description", "notes", "tasks", "day",
    )

    private fun stripExtensions(e: JsonElement): JsonElement = when (e) {
        is JsonObject -> JsonObject(e.filterKeys { !it.startsWith("x-") }.mapValues { stripExtensions(it.value) })
        is JsonArray -> JsonArray(e.map { stripExtensions(it) })
        else -> e
    }

    private fun longStringPath(e: JsonElement, path: String): String? = when (e) {
        is JsonObject -> e.entries.firstNotNullOfOrNull { (k, v) -> longStringPath(v, "$path/$k") }
        is JsonArray -> e.withIndex().firstNotNullOfOrNull { (i, v) -> longStringPath(v, "$path/$i") }
        is JsonPrimitive -> if (e.isString && e.content.length > MAX_STRING) path else null
    }

    /** Bracket depth outside strings, scanned before parsing so hostile nesting can't overflow the parser. */
    internal fun maxDepth(text: String): Int {
        var depth = 0; var max = 0; var inStr = false; var esc = false
        for (c in text) {
            if (inStr) { if (esc) esc = false else if (c == '\\') esc = true else if (c == '"') inStr = false; continue }
            when (c) { '"' -> inStr = true; '{', '[' -> { depth++; if (depth > max) max = depth }; '}', ']' -> depth-- }
        }
        return max
    }

    internal fun err(code: String, file: String, path: String, msg: String) = Finding(code, Severity.ERROR, file, path, msg)
}

internal fun editDistance(a: String, b: String): Int {
    val d = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = d[0]; d[0] = i
        for (j in 1..b.length) {
            val tmp = d[j]
            d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
            prev = tmp
        }
    }
    return d[b.length]
}
