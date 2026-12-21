package clean.app

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import clean.core.Block
import clean.core.SetItem
import clean.core.SetType
import clean.core.Workout
import clean.core.WorkoutRow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** B8: the Last workout widget shows weights in the unit the History page does: the profile's, or with "Keep the unit it was logged in" each exercise's. Stored kilograms are only converted for display. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B8LastWorkoutUnitTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun workout(vararg sets: Triple<String, Double, Int>): Workout {
        val date = "2026-12-08 10:00:00"
        return Workout("1", date, "Pull", 3240, sets.map { (e, kg, reps) -> Block(e, listOf(SetItem(WorkoutRow("1", date, "Pull", "3240", e, "1", kg.toString(), reps.toString(), "", "0.0", "0.0", "", ""), SetType.NORMAL))) })
    }

    private val pull = workout(Triple("Deadlift", 140.0, 5), Triple("Barbell row", 80.0, 8))

    private fun lines(data: WidgetData): List<String> {
        val view = LastWidget().buildFor(context, data, 150, 150).apply(context, FrameLayout(context))
        return listOf(R.id.last_line1, R.id.last_line2).map { view.findViewById<TextView>(it).text.toString() }
    }

    @Test fun `a pound profile with keep off shows every set in pounds`() {
        val data = WidgetData(listOf(pull), emptyList(), false, unit = "lb", keepUnits = false, units = mapOf("Deadlift" to "kg"))
        assertEquals(listOf("Deadlift 308.5 lb x 5", "Barbell row 176.5 lb x 8"), lines(data))
    }

    @Test fun `with keep on each set is in the unit its exercise is logged in`() {
        val data = WidgetData(listOf(pull), emptyList(), false, unit = "lb", keepUnits = true, units = mapOf("Deadlift" to "kg"))
        assertEquals(listOf("Deadlift 140 kg x 5", "Barbell row 176.5 lb x 8"), lines(data))
    }

    @Test fun `a kilogram profile is unchanged`() {
        assertEquals(listOf("Deadlift 140 kg x 5", "Barbell row 80 kg x 8"), lines(WidgetData(listOf(pull), emptyList(), false)))
    }
}
