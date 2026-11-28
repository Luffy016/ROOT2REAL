package io.github.luffy016.rtr

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * ROADMAP_BLUEPRINT.md tells external AIs how to write .rtr.json files. This runs the app's real importer on
 * (1) every complete RTR example embedded in the blueprint and (2) every roadmap package under
 * spec/examples/blueprint/<case>/ (outputs produced by following the blueprint), so the document can't drift
 * from what the app accepts. It also checks the blueprint's gate rule: a day with a "gate" task is an
 * "assessment" day, and every assessment day has a gate task (the app uses both signals).
 */
class BlueprintTest {
    private val blueprint = File("../ROADMAP_BLUEPRINT.md")
    private val cases = File("../spec/examples/blueprint")

    private fun idOf(text: String): String {
        val o = Json.parseToJsonElement(text).jsonObject
        return (o["roadmap"] ?: o["fragmentOf"])!!.jsonObject["id"]!!.jsonPrimitive.content
    }

    private fun check(label: String, files: List<SourceFile>) {
        when (val r = RtrLoader.load(files)) {
            is LoadResult.Failed -> fail("$label was refused by the importer:\n" + r.findings.joinToString("\n") { "${it.code} ${it.file} ${it.path} ${it.message}" })
            is LoadResult.Ok -> {
                r.findings.forEach { println("$label: ${it.code} ${it.message}") }
                val n = r.roadmap.roadmap!!.durationDays
                r.roadmap.days.forEach { d ->
                    val gate = d.tasks.any { "gate" in it.tags }
                    assertTrue(gate == (d.type == "assessment"), "$label day ${d.day}: a gate task needs an assessment day and vice versa")
                    if (d.type == "rest") r.roadmap.routines.filter { it.priority == "required" && d.day in Occurrences.daysFor(it, n) }
                        .forEach { println("$label lint: required routine \"${it.id}\" falls on rest day ${d.day}") }
                }
                println("$label: OK, ${r.roadmap.days.size} days, ${r.roadmap.questions.size} questions, ${r.roadmap.routines.size} routines")
            }
        }
    }

    @Test fun blueprintExamplesImport() {
        val blocks = Regex("```json\\s*\\n(.*?)\\n```", RegexOption.DOT_MATCHES_ALL).findAll(blueprint.readText())
            .map { it.groupValues[1] }.filter { "\"rtr\"" in it && "\"kind\"" in it }.toList()
        assertTrue(blocks.isNotEmpty(), "no RTR examples found in the blueprint")
        blocks.withIndex().groupBy({ idOf(it.value) }) { SourceFile("block${it.index + 1}.json", it.value) }
            .forEach { (id, files) -> check("blueprint $id", files) }
    }

    @Test fun blueprintCaseOutputsImport() {
        val dirs = cases.listFiles { f -> f.isDirectory }.orEmpty().sortedBy { it.name }
        dirs.forEach { dir ->
            val files = dir.listFiles { f -> f.name.endsWith(".json") }.orEmpty().sortedBy { it.name }.map { SourceFile(it.name, it.readText()) }
            if (files.isNotEmpty()) check("case ${dir.name}", files)
        }
    }
}
