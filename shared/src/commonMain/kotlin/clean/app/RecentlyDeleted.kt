package clean.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import clean.app.data.DeletedTemplate
import clean.app.data.DeletedWorkout
import clean.app.data.RECENTLY_DELETED_DAYS

/** "Recently deleted" (B10, Rohan's Q16): the workouts deleted from this profile in the last 30 days, each with Restore. */
@Composable
fun RecentlyDeletedScreen(model: AppModel) {
    LaunchedEffect(model.profile.value?.id) { model.loadDeleted() }
    val list = model.deleted
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("Recently deleted", model::back) }) { padding ->
        val templates = model.deletedTemplates
        if (list.isEmpty() && templates.isEmpty()) {
            Column(Modifier.padding(padding).fillMaxSize().padding(Space.l), verticalArrangement = Arrangement.Center) {
                Text(
                    "Nothing deleted. Workouts and templates you delete wait here for $RECENTLY_DELETED_DAYS days.", Modifier.fillMaxWidth().testTag("nothing deleted"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge,
                )
            }
            return@Scaffold
        }
        val now = currentMillis()
        LazyColumn(Modifier.padding(padding).fillMaxSize().padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            if (list.isNotEmpty()) item { Text("WORKOUTS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(list, key = { it.date }) { d -> DeletedRow(model, d, now) }
            if (templates.isNotEmpty()) item { Text("TEMPLATES", Modifier.padding(top = Space.m), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(templates, key = { "template ${it.template.id}" }) { d -> DeletedTemplateRow(model, d, now) }
        }
    }
}

@Composable
private fun DeletedTemplateRow(model: AppModel, d: DeletedTemplate, now: Long) {
    Row(Modifier.fillMaxWidth().testTag("deleted template ${d.template.id}"), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(shownName(d.name), fontWeight = FontWeight.Medium)
            Text("Deleted ${prettyDay(localDateOf(d.at))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${plural(d.daysLeft(now), "day")} left", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
        }
        SmallButton("Restore", { model.restoreDeletedTemplate(d.template.id) }, Modifier.testTag("restore template ${d.template.id}"), description = "Restore the template ${d.name}")
    }
}

@Composable
private fun DeletedRow(model: AppModel, d: DeletedWorkout, now: Long) {
    val left = d.daysLeft(now)
    Row(Modifier.fillMaxWidth().testTag("deleted ${d.date}"), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(shownName(d.name), fontWeight = FontWeight.Medium)
            Text(
                "${prettyDay(d.date)}, ${plural(d.rows.map { it.exerciseName }.distinct().size, "exercise")}, deleted ${prettyDay(localDateOf(d.at))}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("${plural(left, "day")} left", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
        }
        SmallButton("Restore", { model.restoreDeleted(d.date) }, Modifier.testTag("restore ${d.date}"), description = "Restore ${d.name} from ${prettyDay(d.date)}")
    }
}

private fun localDateOf(millis: Long) = localDateTimeOf(millis).date
