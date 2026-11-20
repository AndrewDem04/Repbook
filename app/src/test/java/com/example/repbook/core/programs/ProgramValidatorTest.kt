package com.example.repbook.core.programs

import com.example.repbook.TestFiles
import com.example.repbook.core.model.ExtraItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgramValidatorTest {

    private fun parse(text: String) = ProgramParser.parse(text)

    private fun errorsOf(fixture: String): List<String> {
        val result = parse(TestFiles.resource("programs/$fixture"))
        assertTrue("Expected errors for $fixture but got $result", result is ProgramParseResult.Invalid)
        return (result as ProgramParseResult.Invalid).errors
    }

    @Test
    fun `every bundled program is valid`() {
        val index = Json.parseToJsonElement(TestFiles.asset("programs/index.json"))
        index.jsonObject["programs"]!!.jsonArray.forEach { entry ->
            val file = entry.jsonObject["file"]!!.jsonPrimitive.content
            val result = parse(TestFiles.asset("programs/$file"))
            assertTrue("$file should be valid but was $result", result is ProgramParseResult.Success)
        }
    }

    @Test
    fun `bundled 3-day program has 3 days with 25, 26 and 26 base sets`() {
        val result = parse(TestFiles.asset("programs/aesthetic-3-day.json")) as ProgramParseResult.Success
        val program = result.program
        assertEquals("3-Day Aesthetic Split", program.name)
        assertEquals(listOf(25, 26, 26), program.days.map { it.baseSetCount })
        assertEquals("Ανοίγματα", program.days[0].exercises[0].local)
        assertEquals(2, program.extras.size)
    }

    @Test
    fun `template parses`() {
        val result = parse(TestFiles.asset("examples/template.json"))
        assertTrue(result is ProgramParseResult.Success)
        val program = (result as ProgramParseResult.Success).program
        assertEquals(2, program.days.size)
        assertEquals(ExtraItem("Plank", "3 × 60 s"), program.extras[0].groups[0].items[0])
    }

    @Test
    fun `text that is not JSON is reported as such`() {
        assertTrue(parse("{ name: ") is ProgramParseResult.NotJson)
    }

    @Test
    fun `a JSON array is not a program`() {
        assertEquals(listOf("The file must contain one JSON object, starting with {."), errorsOf("not-an-object.json"))
    }

    @Test
    fun `missing name and days`() {
        assertEquals(
            listOf("Add a \"name\" for the program.", "Add a \"days\" list with at least one day."),
            errorsOf("missing-name-and-days.json"),
        )
    }

    @Test
    fun `day errors`() {
        assertEquals(
            listOf("Day 1 must be an object.", "Day 2: add an \"exercises\" list."),
            errorsOf("bad-day.json"),
        )
    }

    @Test
    fun `exercise errors`() {
        assertEquals(
            listOf(
                "Day 1, exercise 1: needs a \"name\".",
                "Day 1, exercise 2 (Squat): \"sets\" must be a whole number from 1 to 20.",
                "Day 1, exercise 2 (Squat): \"optionalSets\" must be 0 to 5.",
                "Day 1, exercise 3 (Bench): \"sets\" must be a whole number from 1 to 20.",
                "Day 1, exercise 3 (Bench): \"optionalSets\" must be 0 to 5.",
            ),
            errorsOf("bad-exercises.json"),
        )
    }

    @Test
    fun `defaults and clean-up match the web app`() {
        val program = (parse(TestFiles.resource("programs/defaults.json")) as ProgramParseResult.Success).program
        assertEquals("Minimal", program.name)

        val day1 = program.days[0]
        assertEquals("Day 1", day1.name)
        assertEquals("#ff6b4a", day1.color)
        val squat = day1.exercises[0]
        assertEquals(4, squat.sets) // "4" is accepted, like Number("4") in JavaScript
        assertEquals("8", squat.reps)
        assertEquals(600, squat.rest)

        val day2 = program.days[1]
        assertEquals("Day 2", day2.name)
        assertEquals("#3d8bfd", day2.color) // invalid color → palette
        val row = day2.exercises[0]
        assertEquals(3, row.sets)
        assertEquals("10", row.reps)
        assertEquals(90, row.rest)
        assertEquals(listOf("A", "B"), row.alternatives)

        assertEquals(1, program.extras.size)
        assertEquals(listOf(ExtraItem("Plank", "60 s"), ExtraItem("Crunch", "")), program.extras[0].groups[0].items)
    }

    @Test
    fun `stored JSON reads back the same program`() {
        val program = (parse(TestFiles.asset("programs/aesthetic-3-day.json")) as ProgramParseResult.Success).program
        assertEquals(program, ProgramParser.fromStoredJson(ProgramParser.toJson(program)))
    }
}
