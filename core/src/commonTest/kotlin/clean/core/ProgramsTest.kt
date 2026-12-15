package clean.core

import clean.core.time.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class ProgramsTest {
    private val today = LocalDate.of(2026, 12, 15)
    private fun done(name: String, daysAgo: Long, time: String = "18:00:00") = Workout("1", "${today.minusDays(daysAgo)} $time", name, 3600, emptyList())
    private fun ref(id: Long, name: String) = TemplateRef(id, name, "")
    private val a = ref(1, "Push A")
    private val b = ref(2, "Pull A")
    private val c = ref(3, "Legs A")
    private val order = listOf(a, b, c)

    // --- Rotation ---

    @Test fun `nothing done starts at the first`() {
        val n = nextInProgram(order, emptyList(), today)!!
        assertEquals(a, n.template)
        assertEquals("never done", n.reason)
    }

    @Test fun `the one after the last done is next and the order wraps`() {
        assertEquals(c, nextInProgram(order, listOf(done("Push A", 5), done("Pull A", 2)), today)?.template)
        assertEquals(a, nextInProgram(order, listOf(done("Pull A", 5), done("Legs A", 2)), today)?.template)
    }

    @Test fun `starting another template moves Up next on from it`() {
        // Legs was done last although Push never was: next after Legs is Push, not Pull.
        val n = nextInProgram(order, listOf(done("Pull A", 9), done("Legs A", 1)), today)!!
        assertEquals(a, n.template)
        // Starting Push out of turn moves it on to Pull.
        assertEquals(b, nextInProgram(order, listOf(done("Pull A", 9), done("Legs A", 3), done("Push A", 0)), today)?.template)
    }

    @Test fun `the later of two on one day wins and others are ignored`() {
        val ws = listOf(done("Push A", 0, "08:00:00"), done("Pull A", 0, "19:00:00"), done("Other", 0, "22:00:00"))
        assertEquals(c, nextInProgram(order, ws, today)?.template)
    }

    @Test fun `skipped are passed over unless all are`() {
        val ws = listOf(done("Push A", 2))
        assertEquals(c, nextInProgram(order, ws, today, setOf(2L))?.template)
        assertEquals(b, nextInProgram(order, ws, today, setOf(1L, 2L, 3L))?.template)
        assertNull(nextInProgram(emptyList(), ws, today))
    }

    @Test fun `the reason says when the next one was last done`() {
        assertEquals("last done 9 days ago", nextInProgram(order, listOf(done("Push A", 9), done("Pull A", 3), done("Legs A", 1)), today)?.reason)
    }

    // --- Copies ---

    private val rows = listOf(
        ProgramTemplateRow(1, "Push A"), ProgramTemplateRow(2, "Pull A"), ProgramTemplateRow(3, "Legs A"),
        ProgramTemplateRow(10, "Push A", programId = 7, copyOf = 1, position = 0),
        ProgramTemplateRow(11, "Pull A", programId = 7, copyOf = 2, position = 1, note = "Slow down"),
    )

    @Test fun `members come in the program's order`() {
        assertEquals(listOf(10L, 11L), membersOf(rows, 7).map { it.id })
        assertEquals(listOf(11L, 10L), membersOf(listOf(rows[3].copy(position = 5), rows[4]), 7).map { it.id })
        assertTrue(membersOf(rows, 0).isEmpty())
    }

    @Test fun `adding a template makes a copy with the same name - a link and the last place`() {
        val plan = planCopy(rows, 7, 3) as CopyPlan.Copy
        assertEquals(ProgramTemplateRow(0, "Legs A", 7, 3, 2), plan.row)
    }

    @Test fun `a copy can be copied into another program and the link is to what it was copied from`() {
        val plan = planCopy(rows, 8, 10) as CopyPlan.Copy
        assertEquals(10L, plan.row.copyOf)
        assertEquals(8L, plan.row.programId)
        assertEquals(0, plan.row.position)
        assertEquals("", plan.row.note)
        val withIt = rows + plan.row.copy(id = 20)
        assertEquals(1L, originalOf(withIt, 20)?.id)
        assertNull(originalOf(withIt, 1))
    }

    @Test fun `one template of a name per program and a missing source is refused`() {
        assertTrue(planCopy(rows, 7, 1) is CopyPlan.Refused)
        assertTrue(planCopy(rows, 7, 99) is CopyPlan.Refused)
    }

    @Test fun `a copy whose source was deleted has no original`() {
        assertNull(originalOf(rows.filter { it.id != 1L }, 10))
    }

    @Test fun `moving a member renumbers the order`() {
        val three = rows + ProgramTemplateRow(12, "Legs A", 7, 3, 2)
        assertEquals(listOf(12L, 10L, 11L), reordered(three, 7, 12, 0).map { it.id })
        assertEquals(listOf(0, 1, 2), reordered(three, 7, 12, 0).map { it.position })
        assertEquals(listOf(11L, 12L, 10L), reordered(three, 7, 10, 99).map { it.id })
        assertEquals(listOf(10L, 11L), reordered(rows, 7, 555, 0).map { it.id })
    }

    // --- Whose workout it is ---

    private val programs = listOf(TrainingProgram(7, "PPL"), TrainingProgram(8, "Old"))

    @Test fun `a workout belongs to the copy in the program current on its day`() {
        val eras = listOf(
            ProgramEra("2026-10-01", "2026-11-01", "Old", setOf("Push A"), false, 8),
            ProgramEra("2026-11-01", null, "PPL", setOf("Push A", "Pull A"), true, 7),
        )
        val more = rows + ProgramTemplateRow(30, "Push A", programId = 8, copyOf = 1)
        assertEquals(10L, templateOfWorkout("Push A", "2026-12-01", eras, programs, more)?.id)
        assertEquals(30L, templateOfWorkout("Push A", "2026-10-15", eras, programs, more)?.id)
        assertEquals(11L, templateOfWorkout("Pull A", "2026-11-20", eras, programs, more)?.id)
    }

    @Test fun `outside any era a workout belongs to the plain template`() {
        val eras = listOf(ProgramEra("2026-11-01", null, "PPL", setOf("Push A"), true, 7))
        assertEquals(1L, templateOfWorkout("Push A", "2026-09-01", eras, programs, rows)?.id)
        // In the era but of a template the era did not hold.
        assertEquals(3L, templateOfWorkout("Legs A", "2026-12-01", eras, programs, rows)?.id)
        assertNull(templateOfWorkout("Nothing", "2026-12-01", eras, programs, rows))
    }

    @Test fun `an era written before ids is found by its label - and a deleted program falls back to the plain one`() {
        val old = listOf(ProgramEra("2026-11-01", null, "PPL", setOf("Push A"), true))
        assertEquals(10L, templateOfWorkout("Push A", "2026-12-01", old, programs, rows)?.id)
        assertEquals(1L, templateOfWorkout("Push A", "2026-12-01", old, emptyList(), rows)?.id)
        assertEquals(1L, templateOfWorkout("Push A", "2026-12-01", old, programs, rows.filter { it.programId == 0L })?.id)
    }

    // --- Eras keep working with ids ---

    @Test fun `an era entry with a program id round trips and an old one reads as before`() {
        val entries = listOf(EraEntry("2026-11-03", "Current split", listOf("Push A", "Pull A")), EraEntry("2026-12-01", "PPL", listOf("Push A"), 7))
        val text = encodeEras(entries)
        assertEquals("2026-11-03|Current split|Push A,Pull A;2026-12-01|PPL|Push A|7", text)
        assertEquals(entries, decodeEras(text))
    }

    @Test fun `renaming a program is not a new era but another program is`() {
        val last = EraEntry("2026-11-03", "PPL", listOf("Push A"), 7)
        assertTrue(withEra(listOf(last), EraEntry("2026-12-01", "PPL v2", listOf("Push A"), 7)).size == 1)
        assertEquals(2, withEra(listOf(last), EraEntry("2026-12-01", "PPL", listOf("Push A"), 9)).size)
        // An entry from before ids is the same program as a live one of that label.
        val legacy = EraEntry("2026-11-03", "Current split", listOf("Push A"))
        assertEquals(1, withEra(listOf(legacy), EraEntry("2026-12-01", "Current split", listOf("Push A"), 4)).size)
        assertEquals(2, withEra(listOf(legacy), EraEntry("2026-12-01", "Current split", listOf("Push A", "Pull A"), 4)).size)
    }

    @Test fun `eraOf names the program and its templates in order`() {
        assertEquals(EraEntry("", "PPL", listOf("Push A", "Pull A"), 7), eraOf(TrainingProgram(7, "PPL"), rows))
        assertNull(eraOf(TrainingProgram(9, "Empty"), rows))
    }

    @Test fun `the era the migration carries over is the same as the live one`() {
        // Before: Current split folder with Push A and Pull A, era label "Current split". After: program named like the folder, copies of the same names.
        val stored = listOf(EraEntry(ERA_BEGINNING, "Current split", listOf("Push A", "Pull A")))
        val live = eraOf(TrainingProgram(7, "Current split"), rows)!!
        val eras = programEras(stored, live, listOf(done("Push A", 3)), today.toString())
        assertEquals(1, eras.size)
        assertEquals(7L, eras[0].programId.takeIf { it != 0L } ?: 7L)
        assertEquals(stored, withEra(stored, live.copy(from = today.toString())))
    }

    // --- Migration ---

    private fun t(id: Long, name: String, folder: String = "", profile: Long = 1) = MigrationTemplate(id, profile, name, folder)

    @Test fun `the current split folder becomes the current program in order and others become programs that are not current`() {
        val input = MigrationInput(
            listOf(t(1, "Push A", "Current split"), t(2, "Loose"), t(3, "Pull A", "Current split"), t(4, "Upper", "Old"), t(5, "Lower", "Old")), true, emptyMap(),
        )
        val plan = planProgramMigration(input, "Current split")
        assertEquals(
            listOf(
                PlannedProgram(1, "Current split", "", true, listOf(1, 3)),
                PlannedProgram(1, "Old", "", false, listOf(4, 5)),
            ).sortedBy { it.name }, plan.sortedBy { it.name },
        )
    }

    @Test fun `with the switch off no program is current`() {
        val plan = planProgramMigration(MigrationInput(listOf(t(1, "Push A", "Current split"), t(2, "Pull A", "current split")), false, emptyMap()), "Current split")
        assertEquals(2, plan.size)
        assertTrue(plan.none { it.current })
        assertEquals(listOf(listOf(1L), listOf(2L)), plan.map { it.members })
    }

    @Test fun `a folder differing only in case is its own program and only one is current`() {
        val plan = planProgramMigration(MigrationInput(listOf(t(1, "A", "Current split"), t(2, "B", "current SPLIT")), true, emptyMap()), "Current split")
        assertEquals(2, plan.size)
        assertEquals(1, plan.count { it.current })
        assertEquals(2, plan.map { it.name }.toSet().size)
    }

    @Test fun `a weekly program becomes a program in weekday order and is not current`() {
        val monday = LocalDate.of(2026, 11, 2)
        val days = listOf(ProgramDay("Legs", 3, emptyList()), null, ProgramDay("Push", 1, emptyList()), ProgramDay("Renamed", 99, emptyList()), ProgramDay("Push again", 1, emptyList()), null, null)
        val input = MigrationInput(
            listOf(t(1, "Push"), t(2, "Pull"), t(3, "Legs"), t(4, "Renamed")),
            false, mapOf(1L to listOf(ProgramVersion(monday.minusWeeks(2), List(7) { null }), ProgramVersion(monday, days))),
        )
        val plan = planProgramMigration(input, "Current split").single()
        assertEquals(WEEKLY_PROGRAM_NAME, plan.name)
        assertEquals(listOf(3L, 1L, 4L), plan.members)
        assertFalse(plan.current)
    }

    @Test fun `an empty or deleted weekly program makes nothing and a taken name gets a number`() {
        val none = MigrationInput(listOf(t(1, "Push")), false, mapOf(1L to listOf(ProgramVersion(LocalDate.of(2026, 11, 2), List(7) { null }))))
        assertTrue(planProgramMigration(none, "Current split").isEmpty())
        val gone = MigrationInput(listOf(t(1, "Push")), false, mapOf(1L to listOf(ProgramVersion(LocalDate.of(2026, 11, 2), listOf(ProgramDay("X", 50, emptyList())) + List(6) { null }))))
        assertTrue(planProgramMigration(gone, "Current split").isEmpty())
        val clash = MigrationInput(listOf(t(1, "Push", WEEKLY_PROGRAM_NAME)), false, mapOf(1L to listOf(ProgramVersion(LocalDate.of(2026, 11, 2), listOf(ProgramDay("Push", 1, emptyList())) + List(6) { null }))))
        assertEquals(listOf(WEEKLY_PROGRAM_NAME, "$WEEKLY_PROGRAM_NAME (2)"), planProgramMigration(clash, "Current split").map { it.name })
    }

    @Test fun `profiles are kept apart and no folder means no program`() {
        val input = MigrationInput(listOf(t(1, "A", "X", 1), t(2, "B", "X", 2), t(3, "C", "", 2)), false, emptyMap())
        val plan = planProgramMigration(input, "Current split")
        assertEquals(listOf(1L to listOf(1L), 2L to listOf(2L)), plan.map { it.profileId to it.members })
        assertTrue(planProgramMigration(MigrationInput(emptyList(), true, emptyMap()), "Current split").isEmpty())
    }

    // --- The share file ---

    private val file = SharedProgram(
        "PPL  ", "Rohan ", "https://example.test/ppl", "Three days,\nsix weeks \"easy\"", "Notes\twith tab \\ and é ✓", "blue",
        listOf(
            SharedTemplate("Push A ", "Slow down", listOf(
                TemplateBlock("Bench Press ", listOf(SetType.WARMUP, SetType.NORMAL, SetType.FAILURE), "s1", listOf(null, SetTarget(null, 8), SetTarget(null, 6))),
                TemplateBlock("Fly", listOf(SetType.NORMAL, SetType.DROP)),
            )),
            SharedTemplate("Rest", "", emptyList()),
        ),
    )

    @Test fun `a program file round trips exactly`() {
        assertEquals(file, readProgramFile(writeProgramFile(file)))
        val bare = SharedProgram("X", "", "", "", "", "", emptyList())
        assertEquals(bare, readProgramFile(writeProgramFile(bare)))
    }

    @Test fun `the file carries no weights`() {
        val heavy = file.copy(templates = listOf(SharedTemplate("T", "", listOf(TemplateBlock("Squat", listOf(SetType.NORMAL), null, listOf(SetTarget(100.0, 5)))))))
        val text = writeProgramFile(heavy)
        assertFalse(text.contains("100"))
        assertEquals(listOf(SetTarget(null, 5)), readProgramFile(text).templates.single().blocks.single().targets)
        assertEquals(listOf(SetTarget(null, 5)), withoutWeights(heavy.templates.single().blocks).single().targets)
        // A weight in a file read is ignored.
        val withWeight = text.replace("\"reps\":[5]", "\"reps\":[5],\"kg\":[100]")
        assertEquals(listOf(SetTarget(null, 5)), readProgramFile(withWeight).templates.single().blocks.single().targets)
    }

    private fun refuses(text: String, part: String) {
        val e = assertFailsWith<ProgramFileException> { readProgramFile(text) }
        assertTrue(e.message!!.contains(part), e.message)
    }

    @Test fun `a malformed file is refused with a clear error`() {
        refuses("", "not valid JSON")
        refuses("{not json", "not valid JSON")
        refuses("[1,2]", "does not hold a program")
        refuses("{\"name\":\"X\",\"templates\":[]}", "no program version")
        refuses("{\"clean_program\":\"one\",\"name\":\"X\",\"templates\":[]}", "version")
        refuses("{\"clean_program\":1.5,\"name\":\"X\",\"templates\":[]}", "version")
        refuses("{\"clean_program\":1,\"templates\":[]}", "no name")
        refuses("{\"clean_program\":1,\"name\":\"\",\"templates\":[]}", "empty name")
        refuses("{\"clean_program\":1,\"name\":\"X\"}", "no list of templates")
        refuses("{\"clean_program\":1,\"name\":3,\"templates\":[]}", "not text")
        refuses("{\"clean_program\":1,\"name\":\"X\",\"templates\":[5]}", "template 1 is not an object")
        refuses("{\"clean_program\":1,\"name\":\"X\",\"templates\":[{\"name\":\"T\"}]}", "template 1 has no exercises")
        refuses("{\"clean_program\":1,\"name\":\"X\",\"templates\":[{\"exercises\":[]}]}", "no name")
        refuses("{\"clean_program\":1,\"name\":\"X\",\"templates\":[{\"name\":\"T\",\"exercises\":[{\"exercise\":\"A\",\"sets\":[\"Z\"]}]}]}", "unknown kind of set")
        refuses("{\"clean_program\":1,\"name\":\"X\",\"templates\":[{\"name\":\"T\",\"exercises\":[{\"exercise\":\"A\",\"sets\":[\"\"],\"reps\":[1,2]}]}]}", "more reps than sets")
        refuses("{\"clean_program\":1,\"name\":\"X\",\"templates\":[{\"name\":\"T\",\"exercises\":[{\"exercise\":\"A\",\"sets\":[\"\"],\"reps\":[\"x\"]}]}]}", "not numbers")
        refuses("{\"clean_program\":1,\"name\":\"X\",\"templates\":[{\"name\":\"T\",\"exercises\":[{\"sets\":[]}]}]}", "no exercise")
    }

    @Test fun `a file from a newer Clean is refused`() {
        refuses("{\"clean_program\":2,\"name\":\"X\",\"templates\":[]}", "newer version of Clean")
    }
}
