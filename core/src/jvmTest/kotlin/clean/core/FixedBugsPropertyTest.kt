package clean.core

import io.kotest.property.Arb
import io.kotest.property.PropTestConfig
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.orNull
import io.kotest.property.checkAll
import io.kotest.common.runBlocking
import clean.core.time.monthLength
import kotlinx.datetime.number
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Fixed bugs (docs/issues.md) and the hard rules, checked over many generated inputs instead of one hand-picked example (2026-12-04).
 * A pass is evidence over the inputs tried, not a proof. Every input is invented; nothing comes from `original/`.
 * A failure prints the seed and the smallest input kotest shrank it to.
 */
class FixedBugsPropertyTest {
    private val config = PropTestConfig(iterations = 400)

    /** Runs a property check to the end; JUnit wants a test that returns nothing. */
    private fun prop(check: suspend () -> Unit) { runBlocking { check() } }

    // --- Text ---------------------------------------------------------------------------------------------------------------

    /** Pieces chosen to break a CSV writer: the separator, quotes, line breaks, spaces at the ends, accents and a four-byte emoji. */
    private val awkward = Arb.list(Arb.element("a", "Z", "7", ".", ";", "\"", "\"\"", "\n", "\r\n", " ", "\t", "é", "ß", "😀", "Squat (Barbell)", ""), 0..6)
        .map { it.joinToString("") }

    private val anyRow = Arb.list(awkward, 13..13).map { f -> WorkoutRow(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9], f[10], f[11], f[12]) }

    /** Hard rule (round trip) and "never trim imported text": any rows written and read back are the same rows, and a second write is the same bytes. */
    @Test fun `any rows survive a write and a read unchanged, byte for byte`() = prop {
        checkAll(config, Arb.list(anyRow, 0..8)) { rows ->
            val bytes = WorkoutCsv.serialise(rows)
            val back = WorkoutCsv.parse(bytes)
            assertEquals(rows, back)
            assertTrue(bytes.contentEquals(WorkoutCsv.serialise(back)))
        }
    }

    // --- Numbers and units --------------------------------------------------------------------------------------------------

    /** Stored numbers are never rewritten: a weight with up to four decimals is written so it reads back as the same number. */
    @Test fun `a number written the way Strong writes it reads back as the same number`() = prop {
        checkAll(config, Arb.int(-10_000_000..10_000_000)) { tenThousandths ->
            val x = tenThousandths / 10_000.0
            val text = decimalText(x)
            assertEquals(x, text.toDouble(), text)
            assertTrue('.' in text, text)
        }
    }

    /** Pounds typed on the half-pound grid are stored in kg (four decimals) and shown again as the same pounds. */
    @Test fun `pounds stored as kilograms show as the pounds typed`() = prop {
        checkAll(config, Arb.int(0..4000)) { halves ->
            val lb = halves / 2.0
            assertEquals(lb, kgToLb(lbToKg(lb)))
        }
    }

    // --- Rows into workouts -------------------------------------------------------------------------------------------------

    private val setType = Arb.enum<SetType>()
    private val newSet = Arb.bind(setType, Arb.int(0..800).orNull(0.2), Arb.int(0..30).orNull(0.2)) { type, quarters, reps ->
        NewSet(type, quarters?.let { it / 4.0 }, reps)
    }
    private val newItem = Arb.bind(Arb.int(0..9), newSet, awkward) { pick, set, text ->
        when (pick) { 0 -> NewNote(text); 1 -> NewRest(60 + text.length); else -> set }
    }
    private val newBlock = Arb.bind(Arb.element("Squat (Barbell)", "Bench Press (Barbell)", "Plank", "Pull Up (Assisted)"), Arb.list(newItem, 0..7), Arb.boolean()) { name, items, paired ->
        NewBlock(name, items, paired)
    }

    /** Everything shown is derived from the stored rows: building workouts keeps every row exactly once, in order, untouched. */
    @Test fun `building workouts keeps every row once, in order, unchanged`() = prop {
        checkAll(config, Arb.list(Arb.list(newBlock, 1..4), 1..4)) { days ->
            val rows = days.flatMapIndexed { i, blocks -> rowsFor(i + 1, "2025-01-${(i + 10)} 10:00:00", "Day ${i + 1}", 3600, blocks) }
            val workouts = buildWorkouts(rows)
            val again = workouts.flatMap { w -> w.blocks.flatMap { b -> b.items.map { it.row } } }
            assertEquals(rows, again)
            assertTrue(workouts.flatMap { w -> w.blocks.flatMap { b -> b.items } }.zip(again).all { (item, row) -> item.row === row || item.row == row })
        }
    }

    // --- Left and right (I-039, I-040, I-043) -------------------------------------------------------------------------------

    private val shapes = Arb.list(Arb.enum<RoundShape>(), 0..8)

    /** I-043: a layout is written so it reads back as itself; the plain marker is used only when it means the same thing. */
    @Test fun `a sides marker reads back as the layout it was written for`() = prop {
        checkAll(config, shapes) { layout ->
            val marker = sidesMarker(layout)
            assertTrue(isSidesMarker(marker))
            if (marker == SIDES_NOTE) {
                assertTrue(layout.withIndex().all { (i, s) -> s == RoundShape.LEFT_RIGHT || (s == RoundShape.LEFT_ONLY && i == layout.lastIndex) }, "$layout")
            } else {
                assertEquals(layout, sidesLayout(marker))
            }
        }
    }

    /** I-043, end to end: a left and right block saved with any layout is read back with each set on the side it was done on. */
    @Test fun `a paired block saved with any layout reads its sides back`() = prop {
        checkAll(config, shapes) { layout ->
            val count = layout.sumOf { it.sides.size }
            val sets = (1..count).map { NewSet(SetType.NORMAL, 20.0 + it, 8) }
            val rows = rowsFor(1, "2025-02-01 09:00:00", "w", 600, listOf(NewBlock("Curl (Dumbbell)", sets, paired = true, shapes = layout)))
            val block = buildWorkouts(rows).single().blocks.single()
            assertTrue(block.paired)
            assertEquals(layout.flatMap { it.sides }, block.setSides)
            assertEquals(layout.size, block.rounds.size)
            for ((round, shape) in block.rounds.zip(layout)) {
                assertEquals(Side.LEFT in shape.sides, round.left != null, "$layout")
                assertEquals(Side.RIGHT in shape.sides, round.right != null, "$layout")
                assertEquals(shape == RoundShape.RIGHT_LEFT, round.rightFirst)
            }
            // I-040: a round counts as one set, a half round as half of one.
            assertEquals(count / 2.0, block.workingCount)
        }
    }

    /** I-039 and I-040: on the back end a left and right block is ordinary sets; marking it and taking the mark away gives the rows back. */
    @Test fun `marking a block left and right and back changes nothing else`() = prop {
        checkAll(config, Arb.list(newBlock.map { it.copy(paired = false) }, 1..4), Arb.int(0..3)) { blocks, pick ->
            val rows = rowsFor(1, "2025-03-01 08:00:00", "w", 900, blocks)
            // Cards with nothing in them write no rows: no workout to mark.
            val counted = buildWorkouts(rows).singleOrNull()?.blocks ?: return@checkAll
            val target = counted[pick % counted.size]
            val nth = counted.take(pick % counted.size).count { it.exercise == target.exercise }
            val marked = withSidesMarker(rows, target.exercise, nth, true) ?: return@checkAll
            assertEquals(rows.size + 1, marked.size)
            assertEquals(rows, withSidesMarker(marked, target.exercise, nth, false))
        }
    }

    /** The card's pairs hold every set once, and "Add set" always leaves whole pairs. */
    @Test fun `pairs hold every set once and adding a pair leaves whole pairs`() = prop {
        checkAll(config, Arb.list(Arb.boolean(), 0..20)) { isSet ->
            val held = sidePairs(isSet).flatMap { listOfNotNull(it.first, it.second) }
            assertEquals(isSet.indices.filter { isSet[it] }, held)
            val count = isSet.count { it }
            assertEquals(0, (count + setsToAddPair(count)) % 2)
            assertEquals(0, (count + setsToCompletePairs(count)) % 2)
        }
    }

    // --- Records (I-001, I-018, I-038) --------------------------------------------------------------------------------------

    private fun day(i: Int) = "2025-04-${(10 + i)} 10:00:00"
    private val lift = Arb.bind(Arb.int(1..80), Arb.int(1..15)) { halves, reps -> NewSet(SetType.NORMAL, halves * 2.5, reps) }
    private val session = Arb.list(lift, 1..5)

    private fun log(sessions: List<List<NewSet>>) =
        sessions.mapIndexed { i, sets -> buildWorkouts(rowsFor(i + 1, day(i), "w", 600, listOf(NewBlock("x", sets))))[0] }

    /** I-038: one weight badge per exercise per workout, never a PR and a match together. */
    @Test fun `a workout carries at most one weight badge for an exercise`() = prop {
        checkAll(config, Arb.list(session, 1..6)) { sessions ->
            for (kinds in prsOf(log(sessions), OneRm.DEFAULT).values) {
                val weight = kinds.flatten().filter { it == PrKind.WEIGHT || it == PrKind.WEIGHT_MATCHED }
                assertTrue(weight.size <= 1, "$sessions gave $kinds")
            }
        }
    }

    /** I-018: be generous, a new exercise's first workout earns its reps and volume records; after it, a weight heavier than ever is a weight PR, not a match (a first workout has no weight to pass, by design). */
    @Test fun `a first workout earns its records and a weight heavier than ever is a weight PR`() = prop {
        checkAll(config, Arb.list(session, 1..6)) { sessions ->
            val prs = prsOf(log(sessions), OneRm.DEFAULT)
            var heaviest = 0.0
            for ((i, sets) in sessions.withIndex()) {
                val top = sets.maxOf { it.weightKg!! }
                val kinds = prs.getValue(day(i)).flatten()
                if (i == 0) assertTrue(PrKind.REPS in kinds && PrKind.VOLUME in kinds, "$sessions gave $kinds")
                else if (top > heaviest) assertTrue(PrKind.WEIGHT in kinds, "workout $i of $sessions gave $kinds")
                heaviest = maxOf(heaviest, top)
            }
        }
    }

    /** I-001: for an assisted lift less help is the better lift, so a lighter assistance than ever is a weight PR. */
    @Test fun `less assistance than ever is a weight PR for an assisted lift`() = prop {
        checkAll(config, Arb.list(session, 1..6)) { sessions ->
            val prs = prsOf(log(sessions), OneRm.DEFAULT, { LoadType.ASSISTED })
            var least = Double.MAX_VALUE
            for ((i, sets) in sessions.withIndex()) {
                val lightest = sets.minOf { it.weightKg!! }
                val kinds = prs.getValue(day(i)).flatten()
                if (i > 0 && lightest < least) assertTrue(PrKind.WEIGHT in kinds, "workout $i of $sessions gave $kinds")
                least = minOf(least, lightest)
            }
        }
    }

    /** The heavy-entry warning: nothing without a history, and nothing up to one and a half times the best. */
    @Test fun `the far above best warning needs a history and a weight well above the best`() = prop {
        checkAll(config, Arb.list(session, 0..4), Arb.int(1..400)) { sessions, halves ->
            val history = log(sessions).map { Session(it.date, it.blocks.flatMap { b -> b.sets }) }
            val weight = halves * 2.5
            val best = sessions.flatten().maxOfOrNull { it.weightKg!! }
            assertEquals(best != null && weight > best * FAR_ABOVE_BEST, farAboveBest(weight, history))
            if (best == null) assertFalse(farAboveBest(weight, history))
        }
    }

    // --- One-rep max --------------------------------------------------------------------------------------------------------

    /** Every formula: a single is the weight itself, and within the rep limit more reps or more weight never lowers the estimate. */
    @Test fun `the 1RM estimate rises with reps and weight within the rep limit`() = prop {
        checkAll(config, Arb.enum<OneRmFormula>(), Arb.int(1..1200), Arb.int(1..19), Arb.boolean()) { formula, quarters, reps, rpe ->
            val rule = OneRm(formula, 20, factorRpe = rpe)
            val w = quarters / 4.0
            assertEquals(w, estimate1Rm(w, 1, rule))
            val here = estimate1Rm(w, reps, rule)!!
            assertTrue(estimate1Rm(w, reps + 1, rule)!! >= here, "$formula $w x $reps")
            assertTrue(estimate1Rm(w + 0.25, reps, rule)!! >= here, "$formula $w x $reps")
            assertEquals(null, estimate1Rm(w, 21, rule))
            // The weight for a number of reps is the estimate the other way round.
            assertTrue(abs(weightForReps(estimate1Rm(w, reps, rule.copy(factorRpe = false))!!, reps, rule) - w) < 1e-9)
        }
    }

    /**
     * Counterexample found here (2026-12-04), fixed 2026-12-05 (the user's pick): the figure beside a set has no rep limit ([OneRm.shown]), and
     * there Brzycki, Lander and Average climbed steeply towards 30 reps, then handed over to Epley, so one more rep lowered the figure a lot
     * (Brzycki: 35 kg x 30 showed 180 kg, x 31 showed 71 kg). Now every formula's figure rises with every rep, and records (at most 25 reps
     * with the rep limit and RPE) come out as before.
     */
    @Test fun `the figure beside a set never falls with one more rep, for any formula`() = prop {
        checkAll(config, Arb.enum<OneRmFormula>(), Arb.int(1..99), Arb.int(1..1200)) { formula, reps, quarters ->
            val shown = OneRm(formula, MAX_REPS_FOR_1RM).shown()
            val w = quarters / 4.0
            assertTrue(estimate1Rm(w, reps + 1, shown)!! >= estimate1Rm(w, reps, shown)!!, "$formula at $reps")
        }
        // Up to 25 reps (the most a record uses), the figure is the formula's own: Brzycki at 25 is 36 / 12 = 3 times the weight.
        assertEquals(105.0, estimate1Rm(35.0, 25, OneRm(OneRmFormula.BRZYCKI, MAX_REPS_FOR_1RM).shown())!!, 1e-9)
        assertEquals(35.0 * 36.0 / 17.0, estimate1Rm(35.0, 20, OneRm(OneRmFormula.BRZYCKI, 20))!!, 1e-9)
    }

    // --- Plates, smoothing --------------------------------------------------------------------------------------------------

    private val kit = Arb.bind(Arb.int(0..100), Arb.list(Arb.bind(Arb.int(1..120), Arb.int(0..12).orNull(0.4)) { q, n -> q / 4.0 to n }, 0..7)) { bar, plates ->
        PlateKit(bar.toDouble(), plates.toMap().entries.sortedByDescending { it.key }.associate { it.key to it.value })
    }

    /** The plate calculator: the bar, both sides and what is left over add up to the total, and no size is used more than is owned. */
    @Test fun `plates add up to the total and never exceed what is owned`() = prop {
        checkAll(config, kit, Arb.int(0..1600)) { kit, quarters ->
            val total = quarters / 4.0
            val load = loadPlates(total, kit)
            if (total < kit.bar) { assertEquals(null, load); return@checkAll }
            load!!
            val made = kit.bar + 2 * load.perSide.sumOf { (size, n) -> size * n }
            assertTrue(abs(made + load.leftOver - total) < 0.011, "$kit $total gave $load")
            for ((size, n) in load.perSide) kit.plates.getValue(size)?.let { assertTrue(n * 2 <= it) }
        }
    }

    /** The plates kept in Settings read back as they were set. */
    @Test fun `a plate kit is stored and read back unchanged`() = prop {
        checkAll(config, kit, Arb.element("kg", "lb")) { kit, unit ->
            assertEquals(kit, parsePlateKit(encodePlateKit(kit, unit), unit))
        }
    }

    /** Body weight's trend line never leaves the range of the weigh-ins it has seen. */
    @Test fun `the smoothed weight stays within the readings so far`() = prop {
        checkAll(config, Arb.list(Arb.bind(Arb.int(0..5), Arb.int(400..1500)) { gap, tenths -> gap to tenths / 10.0 }, 1..30)) { readings ->
            val days = readings.runningFold(0.0) { d, (gap, _) -> d + gap }.drop(1).toDoubleArray()
            val values = readings.map { it.second }.toDoubleArray()
            val out = smoothedSeries(days, values)
            for (i in values.indices) {
                val seen = values.take(i + 1)
                assertTrue(out[i] >= seen.min() - 1e-9 && out[i] <= seen.max() + 1e-9, "$readings at $i")
            }
        }
    }

    // --- Dates --------------------------------------------------------------------------------------------------------------

    /** Date-shaped text, real dates and near misses (31 April, 29 February in a common year, hour 24, a letter for a digit). */
    private val dateText = Arb.bind(Arb.int(0..2100), Arb.int(0..13), Arb.int(0..32), Arb.int(0..25), Arb.int(0..60), Arb.int(0..60), Arb.int(0..30)) { y, mo, d, h, mi, s, odd ->
        val text = "${zeroPad(y.toLong(), 4)}-${zeroPad(mo.toLong(), 2)}-${zeroPad(d.toLong(), 2)} ${zeroPad(h.toLong(), 2)}:${zeroPad(mi.toLong(), 2)}:${zeroPad(s.toLong(), 2)}"
        if (odd == 0) text.replaceRange(3, 4, "x") else text
    }

    /** The quick digit-by-digit reading of a stored date (a speed pass) gives what the full pattern reader gives, for real dates and near misses alike. */
    @Test fun `the quick date reader agrees with the full one`() = prop {
        checkAll(PropTestConfig(iterations = 5000), dateText) { text ->
            assertEquals(runCatching { STRONG_DATE_FORMAT.parse(text) }.getOrNull(), parseStrongDate(text), text)
        }
    }

    /**
     * A real date written the way the file stores it reads back as the same moment. Counterexample found here (2026-12-04): a day past the
     * end of its month (29 February in a common year, 31 April) is not refused but read as the month's last day, as java.time's reader did
     * before the move to common Kotlin. The stored text is never changed, so the round trip holds; only where such a workout sorts moves.
     */
    @Test fun `a stored date reads back as itself, and an impossible day as its month's last`() = prop {
        checkAll(config, dateText) { text ->
            val at = parseStrongDate(text) ?: return@checkAll
            val day = text.substring(8, 10).toInt()
            val last = monthLength(at.year, at.month.number)
            if (day <= last) assertEquals(text, STRONG_DATE_FORMAT.format(at))
            else assertEquals(last, at.day, text)
            assertEquals(at, parseStrongDate(STRONG_DATE_FORMAT.format(at)))
        }
    }

    /** The import preview names exactly the dates that read back as another day (Round 54): a day past its month's end, nothing else. */
    @Test fun `an impossible day is named exactly when it reads back as another day`() = prop {
        checkAll(config, dateText) { text ->
            val at = parseStrongDate(text) ?: return@checkAll
            assertEquals(text.substring(8, 10).toInt() != at.day, isImpossibleDay(text), text)
        }
    }

    @Test fun `impossible dates are listed once each, in file order`() {
        val dates = listOf("2025-04-31 10:00:00", "2024-02-29 09:00:00", "2023-02-29 08:00:00", "2025-04-31 10:00:00", "2025-04-30 10:00:00", "2100-02-29 07:00:00", "2000-02-29 07:00:00")
        assertEquals(listOf("2025-04-31 10:00:00", "2023-02-29 08:00:00", "2100-02-29 07:00:00"), impossibleDates(dates))
        assertEquals(false, isImpossibleDay("not a date"))
        assertEquals(false, isImpossibleDay("2025-13-31 10:00:00"))
    }

    // --- Measurements and the zip -------------------------------------------------------------------------------------------

    /** A field the measurements file can hold: no quote, separator or line break (the strict reader refuses those, by design). */
    private val plain = Arb.list(Arb.element("a", "7", ".", "-", " ", ":", "é", "😀", "Weight (kg)", "73.30000305175781"), 0..5).map { it.joinToString("") }
    private val measurementFile = Arb.bind(Arb.element("weight.csv", "bodyfat.csv", "neck.csv"), plain, Arb.list(Arb.bind(plain, plain) { d, v -> MeasurementEntry(d, v) }, 0..8)) { name, header, entries ->
        MeasurementFile(name, header, entries)
    }

    /** The round trip rule for the measurements export: any file written and read back is the same, byte for byte. */
    @Test fun `a measurements file survives a write and a read unchanged`() = prop {
        checkAll(config, measurementFile) { file ->
            val bytes = Measurements.serialiseFile(file)
            val back = Measurements.parseFile(file.name, bytes)
            assertEquals(file, back)
            assertTrue(bytes.contentEquals(Measurements.serialiseFile(back)))
        }
    }

    /** The measurements zip: what is written is read back, file for file. */
    @Test fun `a measurements zip reads back the files written into it`() = prop {
        checkAll(PropTestConfig(iterations = 100), Arb.list(measurementFile, 0..3), Arb.int(0..Int.MAX_VALUE)) { files, seconds ->
            val distinct = files.distinctBy { it.name }
            assertEquals(distinct, Measurements.readZip(Measurements.writeZip(distinct, 1_000_000_000_000L + seconds * 1000L)))
        }
    }

    /** A weight typed in Clean is stored as Strong stores it (a 32-bit float), and reads back as the same float. */
    @Test fun `a measurement typed in Clean reads back as the float it was`() = prop {
        checkAll(config, Arb.int(0..3_000_000)) { thousandths ->
            val x = thousandths / 1000.0
            assertEquals(x.toFloat(), Measurements.newText(x).toDouble().toFloat())
        }
    }

    // --- The shape of the records -------------------------------------------------------------------------------------------

    /** Every set gets exactly one entry of PR kinds, in order, and a warm-up never earns one. */
    @Test fun `PRs are one entry per set and warm-ups earn none`() = prop {
        val anySet = Arb.bind(setType, Arb.int(1..80), Arb.int(1..15)) { type, halves, reps -> NewSet(type, halves * 2.5, reps) }
        checkAll(config, Arb.list(Arb.list(anySet, 1..5), 1..6)) { sessions ->
            val workouts = log(sessions)
            val prs = prsOf(workouts, OneRm.DEFAULT)
            for (w in workouts) {
                val kinds = prs.getValue(w.date)
                val sets = w.blocks.flatMap { it.sets }
                assertEquals(sets.size, kinds.size)
                for ((set, k) in sets.zip(kinds)) if (set.type == SetType.WARMUP) assertTrue(k.isEmpty(), "$sessions")
            }
        }
    }
    // --- Drawing (round 58) --------------------------------------------------------------------------------------------------

    /** Home's pull past either end: no pull draws nothing, the two ways mirror, a longer pull is never drawn shorter, and none goes past 1.5 x the limit. */
    @Test fun `the rubber band mirrors, grows and never goes past its reach`() = prop {
        checkAll(config, Arb.int(-4000..4000), Arb.int(-4000..4000), Arb.int(20..400)) { a, b, limit ->
            val l = limit.toFloat()
            assertEquals(0f, rubberBand(0f, l), 0f)
            assertEquals(-rubberBand(a.toFloat(), l), rubberBand(-a.toFloat(), l), 0f)
            assertTrue(abs(rubberBand(a.toFloat(), l)) <= 1.5f * l)
            if (abs(a) <= abs(b)) assertTrue(abs(rubberBand(a.toFloat(), l)) <= abs(rubberBand(b.toFloat(), l)), "$a $b $limit")
        }
    }

    /** The box radius for a blur: three passes of it come within one box step of the Gaussian asked for, and it is never 0. */
    @Test fun `three box passes blur about as much as the Gaussian asked for`() = prop {
        checkAll(config, Arb.int(1..400)) { tenths ->
            val sigma = tenths / 10f
            val r = boxRadiusFor(sigma)
            assertTrue(r >= 1)
            fun spread(radius: Int) = kotlin.math.sqrt(3f * ((2f * radius + 1f).let { it * it } - 1f) / 12f)
            if (sigma >= 1f) assertTrue(spread(r - 1) <= sigma + 0.01f && spread(r + 1) >= sigma - 0.01f, "sigma $sigma radius $r")
        }
    }
}
