package clean.app

import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

/**
 * Training histories shaped like real ones, for tests that draw or move charts (Rohan, 2026-12-15: a test on one straight, evenly spaced
 * line let the 1RM card's end jump through; tests use realistic data, and more than one set of it). Each is a list of (day, value), oldest
 * first, ending [today]: clusters of sessions, long breaks, deloads, plateaus, missed days, and values that go up and down.
 */
object RealisticHistories {
    /** Every set below, by name, so a test can run on each and say which one failed. */
    fun all(today: LocalDate = LocalDate.now()): Map<String, List<Pair<LocalDate, Double>>> = linkedMapOf(
        "comeback" to comeback(today),
        "short comeback" to shortComeback(today),
        "steady year" to steadyYear(today),
        "beginner" to beginner(today),
        "irregular" to irregular(today),
        "weigh-ins" to weighIns(today),
        "sporadic weigh-ins" to sporadicWeighIns(today.atTime(21, 0)).map { it.first.toLocalDate() to it.second },
    )

    /** Six busy weeks in spring, four months off, then eight weeks back at it, below the old best at first (Rohan's Preacher Curl). */
    fun comeback(today: LocalDate): List<Pair<LocalDate, Double>> {
        val r = Random(11)
        val out = mutableListOf<Pair<LocalDate, Double>>()
        var day = today.minusDays(210)
        var kg = 40.0
        repeat(12) { out += day to kg + r.nextInt(-2, 3); day = day.plusDays(r.nextLong(2, 6)); kg += r.nextDouble(0.0, 1.5) }
        day = today.minusDays(55)
        kg -= 8
        while (!day.isAfter(today)) { out += day to kg + r.nextInt(-3, 4); day = day.plusDays(r.nextLong(2, 8)); kg += r.nextDouble(0.0, 1.8) }
        return out.fixEnd(today)
    }

    /**
     * Rohan's Preacher Curl (2026-12-15): under 24 sessions in all, a cluster in spring, months off, a few lately. A lift's Home card draws its
     * last 24 sessions evenly spaced, so here the card and the page have the same sessions, the card's evenly and the page's by date.
     */
    fun shortComeback(today: LocalDate): List<Pair<LocalDate, Double>> {
        val r = Random(13)
        val out = mutableListOf<Pair<LocalDate, Double>>()
        var day = today.minusDays(208)
        var kg = 30.0
        repeat(9) { out += day to kg + r.nextInt(-3, 4); day = day.plusDays(r.nextLong(1, 5)); kg += r.nextDouble(0.0, 2.0) }
        day = today.minusDays(40)
        kg -= 6
        repeat(9) { out += day to kg + r.nextInt(-3, 4); day = day.plusDays(r.nextLong(3, 6)); kg += r.nextDouble(0.0, 2.0) }
        return out.filter { !it.first.isAfter(today) }.fixEnd(today)
    }

    /** Twice a week for a year, a day early or late now and then, a deload every eighth week and slow gains with stalls. */
    fun steadyYear(today: LocalDate): List<Pair<LocalDate, Double>> {
        val r = Random(23)
        val out = mutableListOf<Pair<LocalDate, Double>>()
        var kg = 80.0
        for (w in 52 downTo 0) for (d in listOf(1L, 4L)) {
            val day = today.minusWeeks(w.toLong()).minusDays(7 - d + r.nextLong(-1, 2))
            if (day.isAfter(today)) continue
            val deload = w % 8 == 3
            out += day to (if (deload) kg * 0.85 else kg + r.nextInt(-2, 3))
            if (r.nextInt(3) == 0) kg += 2.5
        }
        return out.sortedBy { it.first }.distinctBy { it.first }.fixEnd(today)
    }

    /** Four sessions in three weeks: few points, big jumps. */
    fun beginner(today: LocalDate): List<Pair<LocalDate, Double>> =
        listOf(today.minusDays(20) to 20.0, today.minusDays(13) to 27.5, today.minusDays(6) to 25.0, today to 32.5)

    /** Ten months of gaps from a day to a fortnight, a three-week injury dip, and the odd great day. */
    fun irregular(today: LocalDate): List<Pair<LocalDate, Double>> {
        val r = Random(37)
        val out = mutableListOf<Pair<LocalDate, Double>>()
        var day = today.minusDays(300)
        var kg = 100.0
        while (!day.isAfter(today)) {
            val injured = day.isAfter(today.minusDays(150)) && day.isBefore(today.minusDays(129))
            val great = r.nextInt(9) == 0
            out += day to (if (injured) kg * 0.7 else kg) + (if (great) 12.0 else r.nextDouble(-4.0, 4.0))
            day = day.plusDays(if (r.nextInt(5) == 0) r.nextLong(8, 15) else r.nextLong(1, 5))
            kg += r.nextDouble(-0.5, 1.2)
        }
        return out.fixEnd(today)
    }

    /** A weigh-in most mornings for 200 days, missing weekends often: many points, small day-to-day swings over a slow trend. */
    fun weighIns(today: LocalDate): List<Pair<LocalDate, Double>> {
        val r = Random(41)
        return (200 downTo 0).mapNotNull { back ->
            val day = today.minusDays(back.toLong())
            if (day.dayOfWeek.value >= 6 && r.nextInt(3) != 0 && back != 0) null
            else day to 84.0 - (200 - back) * 0.02 + r.nextDouble(-0.7, 0.7)
        }
    }

    /** The last entry on [today], as a history read today has. */
    private fun List<Pair<LocalDate, Double>>.fixEnd(today: LocalDate) = filter { it.first.isBefore(today) } + (today to last().second)

    /**
     * Rohan's weigh-ins (2026-12-15): weeks with none, then a burst of days, and on many days two or three readings minutes apart that
     * differ by a few hundred grams (on and off the scale). Same-day readings share a day on a chart, so its line has steps straight up
     * and down there. Oldest first, the last at [now].
     */
    fun sporadicWeighIns(now: LocalDateTime): List<Pair<LocalDateTime, Double>> {
        val r = Random(53)
        val out = mutableListOf<Pair<LocalDateTime, Double>>()
        var day = now.toLocalDate().minusDays(330)
        var kg = 72.5
        while (day.isBefore(now.toLocalDate())) {
            // A burst of 4 to 20 days, weighing on most of them, then 1 to 6 weeks without.
            repeat(r.nextInt(4, 21)) {
                if (r.nextInt(4) != 0 && day.isBefore(now.toLocalDate())) {
                    var at = day.atTime(r.nextInt(6, 23), r.nextInt(0, 50))
                    repeat(if (r.nextInt(10) < 4) r.nextInt(2, 4) else 1) {
                        out += at to Math.round((kg + r.nextDouble(-0.6, 0.6)) * 20) / 20.0
                        at = at.plusMinutes(r.nextLong(1, 10))
                    }
                }
                day = day.plusDays(1); kg += r.nextDouble(-0.25, 0.3)
            }
            day = day.plusDays(r.nextLong(7, 43))
            kg += r.nextDouble(-1.5, 1.8)
        }
        out += now.minusMinutes(4) to Math.round(kg * 20) / 20.0
        out += now to Math.round((kg - 0.3) * 20) / 20.0
        return out
    }
}
