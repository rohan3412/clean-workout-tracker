package clean.core

/** A workout name with no template yet: [latest] gives the exercises and their order, [times] is how often the name was trained. */
data class TemplateProposal(val latest: Workout, val times: Int)

/** One proposal per workout name not in [have], the name trained most recently first. [workouts] are oldest first. Strong's export carries no templates, so the history is what there is. */
fun templateProposals(workouts: List<Workout>, have: Set<String>): List<TemplateProposal> =
    workouts.asReversed().filter { w -> w.name !in have && w.blocks.any { it.sets.isNotEmpty() } }
        .groupBy { it.name }.values.map { TemplateProposal(it.first(), it.size) }
