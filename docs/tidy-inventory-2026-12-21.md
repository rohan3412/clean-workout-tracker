# Tidy inventory (app-wide, shared/src/commonMain/kotlin/clean/app/*.kt)

Code comments are skipped; only code lines count. A line with two dots is one row. Dots are `·`; arrows are `› → ← » ↑ ↓ ‹`; bold is `FontWeight.Bold/SemiBold` (uppercase tracked captions are listed as bold). Classified by reading the line, not by running every screen.

## Counts

| Kind | KEEP | CHANGE | Total |
|---|---|---|---|
| Dots · | 57 | 72 | 129 |
| Arrows | 29 | 5 | 34 |
| Bold | 135 | 73 | 208 |

## Per file (KEEP / CHANGE)

| File | Dots | Arrows | Bold |
|---|---|---|---|
| Active.kt | 3 / 2 | 1 / 0 | 21 / 5 |
| App.kt | 2 / 0 | - | 4 / 0 |
| AppModel.kt | 0 / 2 | - | - |
| BackgroundSettings.kt | - | - | 1 / 0 |
| Bmi.kt | - | - | 1 / 0 |
| Body.kt | 8 / 0 | 1 / 1 | 4 / 2 |
| BodyDetailed.kt | 6 / 0 | - | - |
| Breadcrumb.kt | - | 1 / 0 | 1 / 0 |
| Common.kt | 1 / 0 | - | 2 / 1 |
| CompareLast.kt | - | - | 0 / 3 |
| Delights.kt | 0 / 1 | - | - |
| Deload.kt | - | 1 / 0 | - |
| Exercises.kt | 1 / 7 | 4 / 2 | 7 / 7 |
| Explore.kt | - | - | 0 / 1 |
| Goals.kt | 0 / 3 | 2 / 0 | - |
| Gyms.kt | 1 / 2 | - | 1 / 0 |
| Home.kt | 2 / 1 | - | 1 / 1 |
| ImportCheck.kt | 0 / 4 | - | 2 / 6 |
| ImportFromUi.kt | - | - | 2 / 0 |
| ImportSheets.kt | 0 / 1 | - | 3 / 1 |
| MuscleDetail.kt | 3 / 5 | 1 / 0 | - |
| Nooks.kt | 1 / 4 | 2 / 0 | 7 / 3 |
| Pages.kt | 1 / 6 | 1 / 0 | 0 / 11 |
| PersonalBests.kt | 0 / 2 | - | 1 / 0 |
| Photos.kt | 1 / 3 | 1 / 0 | 1 / 1 |
| PickerSheet.kt | - | - | 1 / 0 |
| Profile.kt | 0 / 6 | 2 / 0 | 4 / 1 |
| ProfileEdit.kt | 0 / 1 | - | 0 / 1 |
| Program.kt | 0 / 2 | - | 5 / 0 |
| ProgramEras.kt | 0 / 1 | - | 0 / 1 |
| ProgramPages.kt | 0 / 2 | - | 0 / 3 |
| ProgramStats.kt | 0 / 1 | 1 / 0 | 1 / 2 |
| Progress.kt | 0 / 1 | 1 / 0 | 1 / 0 |
| ProgressTiles.kt | - | - | 1 / 0 |
| RecentlyDeleted.kt | 0 / 1 | - | 0 / 1 |
| RenameExercise.kt | 0 / 1 | 1 / 0 | 1 / 0 |
| RestPanel.kt | 0 / 1 | - | 1 / 0 |
| RestoreCheck.kt | - | - | 1 / 0 |
| Settings.kt | 1 / 2 | 2 / 0 | 4 / 3 |
| SettingsChips.kt | - | - | 1 / 0 |
| SettingsMap.kt | 18 / 1 | - | - |
| Share.kt | 1 / 0 | - | 3 / 0 |
| Stats.kt | 4 / 2 | 0 / 1 | 9 / 1 |
| Tags.kt | 0 / 1 | - | - |
| TemplateStats.kt | 0 / 1 | 6 / 0 | 0 / 2 |
| Templates.kt | 0 / 2 | - | 1 / 5 |
| Tour.kt | - | - | 2 / 0 |
| TrainingSplit.kt | - | - | 0 / 2 |
| Trends.kt | 0 / 1 | - | 1 / 0 |
| Trophies.kt | 0 / 2 | - | 1 / 0 |
| TypePad.kt | - | - | 1 / 0 |
| Ui.kt | - | - | 11 / 6 |
| WeighInDate.kt | - | - | 4 / 0 |
| WeightRuler.kt | 1 / 0 | 0 / 1 | 2 / 0 |
| Welcome.kt | - | - | 5 / 0 |
| WhatsNew.kt | 1 / 0 | - | 3 / 0 |
| Workouts.kt | 1 / 0 | - | 10 / 3 |
| YearReview.kt | - | 1 / 0 | 2 / 0 |

## Rules applied

- Dot stays: two short values that must stay on one line (L · R, unit · date), one-line strips that already flow (R-6), search-index/parsing strings, notification text.
- Dot goes: three or more facts in a subtitle, a count or fact inside a title or chip, two unrelated facts (second goes on a quieter second line), padded `  ·  ` used as spacing.
- Bold: one level per view. The page title, the one number that matters, the selected item, set-type letters, button labels. Names, values and tags beside them drop to regular, with colour doing the ranking.
- › stays on a row, or a text link, that opens something. It goes where the whole row is already the button ("Open ›"), on an expand toggle, and as a trailing word on a band that is already a button. Arrows that carry meaning (trend ↑ ↓, a → b changes, paths) stay.
- Uppercase tracked captions: keep the style; where the caption repeats the page title it goes (individual repeats are counted under bold CHANGE as the style definition, a per-screen pass is needed to find them all).

## Layout notes

- Moving the second fact to its own line makes a strip one line taller (about 16 dp at normal text). Affects: library rows, Goals rows, RecentlyDeleted rows, Templates cards, toasts after finishing a workout (toast is already two lines at large text).
- Dropping bold makes figures narrower; no strip grows. Rows where title and value shared one line may gain a little room.
- Removing "Open ›" frees ~48 dp on chart cards; no shift of other rows.
- The tidied strips need `heightIn(min=…)` rows to avoid list jumping when one row has a second fact and its neighbour has none: give every row of a list the same two-line height, or keep single-fact rows one line.

## Dots ·

| file:line | string | class | reason |
|---|---|---|---|
| Active.kt:836 | ` · $left` | KEEP | live strip: time left sits after the clock on one line |
| Active.kt:907 | `Set ${info.number} of ${info.total}${info.side?.let { ` | KEEP | Set n of m · side: short, one line, must stay one line |
| Active.kt:1162 | ` · ` | KEEP | variation words, parsed from "(a) (b)" names |
| Active.kt:1461 | ` · ${clean.core.percentText(roundHalfUp(it * 100))}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Active.kt:1977 | `Default · ${restLabel(model.restDefault.value)}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| App.kt:545 | `Resume \` | KEEP | sheet row: draft name and clock, one line |
| App.kt:1218 | `${clock((currentMillis() - d.startMillis) / 1000)} · ${sets.` | KEEP | notification line, one line only |
| AppModel.kt:1436 | ` · $leftOut planned ${if (leftOut == 1) ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| AppModel.kt:1443 | `$name saved · ${shortNumber(count)} PR${if (count == 1.0) ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Body.kt:520 | `L $l · R $r` | KEEP | L · R pair |
| Body.kt:558 | `L ${clean.core.percentText(l)} · R ${clean.core.percentText(` | KEEP | L · R pair |
| Body.kt:578 | `left ${oneDecimal(it.left)} · right ${oneDecimal(it.right)}` | KEEP | L · R pair (spoken text) |
| Body.kt:591 | `left ${oneDecimal(it.left)} · right ${oneDecimal(it.right)}` | KEEP | L · R pair (spoken text) |
| Body.kt:610 | `L ${oneDecimal(c.left)} · R ${oneDecimal(c.right)}` | KEEP | L · R pair |
| Body.kt:772 | `L ${oneDecimal(it.credit.left)} · R ${oneDecimal(it.credit.r` | KEEP | L · R pair |
| Body.kt:1338 | `$unit · ${dayMonth(low.first)}` | KEEP | tile line: unit · date, two short values |
| Body.kt:1339 | `$unit · ${dayMonth(high.first)}` | KEEP | tile line: unit · date, two short values |
| BodyDetailed.kt:181 | `L $l · R $r` | KEEP | L · R pair |
| BodyDetailed.kt:188 | `L $l · R $r` | KEEP | L · R pair |
| BodyDetailed.kt:221 | `L ${percentText(l)} · R ${percentText(r)}` | KEEP | L · R pair |
| BodyDetailed.kt:229 | `L ${percentText(l)} · R ${percentText(r)}` | KEEP | L · R pair |
| BodyDetailed.kt:253 | `L ${oneDecimal(c.left)} · R ${oneDecimal(c.right)}` | KEEP | L · R pair |
| BodyDetailed.kt:264 | `L ${oneDecimal(c.left)} · R ${oneDecimal(c.right)}` | KEEP | L · R pair |
| Common.kt:188 | ` · ` | KEEP | set value line "60 kg × 9 · RPE 8": figures of one set |
| Delights.kt:81 | `)} · ${plural(template.blocks.sumOf { it.sets.size }, ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Exercises.kt:544 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Exercises.kt:545 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Exercises.kt:547 | `$line · ${row.variations} ${if (row.variations == 1) ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Exercises.kt:748 | ` is running · ${clock(seconds)}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Exercises.kt:1270 | `$name · Imbalance by ${gaps.measure}` | CHANGE | count or fact inside a title/chip: make it quiet trailing text or its own line |
| Exercises.kt:1283 | `$name · ${charts[chart.coerceIn(charts.indices)].first}` | CHANGE | count or fact inside a title/chip: make it quiet trailing text or its own line |
| Exercises.kt:1374 | `${shortNumber(r.value)} s · ${prettyDay(r.date)}` | CHANGE | row already has label and value columns: second fact goes on a quiet second line |
| Exercises.kt:1509 | ` · ` | KEEP | variation words joined from "(a) (b)" |
| Goals.kt:84 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Goals.kt:91 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Goals.kt:100 | ` · ${plural(streak, ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Gyms.kt:88 | `·  left out of stats` | KEEP | inline note after the gym name |
| Gyms.kt:122 | `$gym · main` | CHANGE | count or fact inside a title/chip: make it quiet trailing text or its own line |
| Gyms.kt:234 | `  ·  ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Home.kt:156 | ` · ` | KEEP | greeting strip, one line by design |
| Home.kt:388 | ` · ` | KEEP | two values (date · length), already in a flowing strip |
| Home.kt:482 | `weekly target · ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| ImportCheck.kt:177 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| ImportCheck.kt:201 | ` · ${dayText(f)} to ${dayText(t)}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| ImportCheck.kt:288 | `Month first: ${dayText(ambiguity.monthFirst)} · Day first: $` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| ImportCheck.kt:303 | `)} · ${plural(setCount(chosen.rows), ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| ImportSheets.kt:125 | ` · ${thousands(r.alreadyHere.toLong())} already here` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| MuscleDetail.kt:80 | `Left ${sets(credit.left)} · Right ${sets(credit.right)}` | KEEP | L · R pair |
| MuscleDetail.kt:255 | `${prettyDay(it.toLocalDate())} · ${Duration.between(it, now)` | CHANGE | row already has label and value columns: second fact goes on a quiet second line |
| MuscleDetail.kt:260 | `L $l · R $r` | KEEP | L · R pair |
| MuscleDetail.kt:280 | `L ${clean.core.percentText(l)} · R ${clean.core.percentText(` | KEEP | L · R pair |
| MuscleDetail.kt:347 | `$counted × ½ · supporting` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| MuscleDetail.kt:348 | `$counted × ¼ · minor` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| MuscleDetail.kt:349 | `$counted · main` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| MuscleDetail.kt:357 | `$level · last ${prettyDay(e.lastDate)}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Nooks.kt:223 | `${prettyDay(row.date)} · ${row.sidePrefix}$set` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Nooks.kt:467 | `W warm-up · F failure · D drop · a dot is a normal set` | KEEP | one-line legend of the set letters |
| Nooks.kt:496 | `Health Connect on · last sync $text` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Nooks.kt:505 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Nooks.kt:508 | `Your $year · ${plural(workouts, ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Pages.kt:131 | ` · ` | KEEP | splits the subtitle at the dot (parsing, not shown) |
| Pages.kt:183 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Pages.kt:196 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Pages.kt:199 | `${prettyDay(row.date)} · ${row.sidePrefix}$shown` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Pages.kt:406 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Pages.kt:693 | `${thousands(sessions.size.toLong())} sessions · last ${prett` | CHANGE | row already has label and value columns: second fact goes on a quiet second line |
| Pages.kt:785 | `${isolated(g.exercise)} · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| PersonalBests.kt:174 | `${lift.sign}${showWeight(w, unit)} ${unit} × ${r.reps} · ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| PersonalBests.kt:239 | `${prettyDay(row.date)} · ${row.sidePrefix}${setValues(row.se` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Photos.kt:462 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Photos.kt:542 | `${prettyDay(photo.day)} · ${photo.label}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Photos.kt:546 | ` · ` | KEEP | separator inside the photo caption bar, one line |
| Photos.kt:625 | ` · ${if (abs(it) < 0.05) ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Profile.kt:199 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Profile.kt:319 | `Height · BMI` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Profile.kt:351 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Profile.kt:393 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Profile.kt:466 | `Last 4 weeks · ` | CHANGE | count or fact inside a title/chip: make it quiet trailing text or its own line |
| Profile.kt:558 | `${shortNumber(heightCm)} cm · BMI ${shortNumber(bmi)}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| ProfileEdit.kt:103 | ` · last ${lastDoneWords(it)}` | CHANGE | row already has label and value columns: second fact goes on a quiet second line |
| Program.kt:101 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Program.kt:153 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| ProgramEras.kt:83 | ` · ${plural(off, ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| ProgramPages.kt:159 | `Next: ${next.first.name} · ${next.second + 1} of ${order.siz` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| ProgramPages.kt:202 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| ProgramStats.kt:156 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Progress.kt:327 | `)} · ${plural(totals.sets.toInt(), ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| RecentlyDeleted.kt:53 | `${prettyDay(d.date)} · ${plural(d.rows.map { it.exerciseName` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| RenameExercise.kt:86 | `)} · ${prettyDay(entry.at)}` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| RestPanel.kt:79 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Settings.kt:364 | ` · $it` | KEEP | search result path "page › group": a path, one line |
| Settings.kt:892 | `Same · ${restLabel(restDefault)}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Settings.kt:1384 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| SettingsMap.kt:108 | ` · ` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:129 | `$goal a week · 1RM by $formula, up to ${oneRm.maxReps} reps` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:130 | `${look.themeName} · $background · $mode` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:132 | `$blurred · $locked` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:174 | `Default rest · ${restLabel(o[` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:175 | `Alert outside the app · ${word(` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:177 | `When a rest ends · ${restEndWord()}` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:178 | `Rest sound · $tone` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:179 | `Warm-up sets · $warm` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:181 | `Suggest what to try · ${word(` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:182 | `RPE on the number pad · ${word(` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:183 | `Workout on the lock screen · ${word(` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:185 | `Weekly target · $goal a week` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:186 | `Formula · $formula` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:187 | `Background · $background` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:188 | `Blur photos · ${word(` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:189 | `Last backup · ${last ?: ` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:190 | `${SETTINGS_INDEX.firstOrNull { it.key == key }?.group ?: key` | KEEP | search-index string, shown only as a match line |
| SettingsMap.kt:230 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Share.kt:88 | `  ·  ` | KEEP | share picture: date and time on one line |
| Stats.kt:344 | ` · ${duration(w.durationSeconds)}` | KEEP | row strip already flows (R-6): dot travels with its piece |
| Stats.kt:1098 | `L ${shortNumber(lastPoint.left!!)} · R ${shortNumber(lastPoi` | KEEP | L · R pair |
| Stats.kt:1099 | `${withUnit(now, unit)} · ${prettyDay(lastPoint.date)}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Stats.kt:1170 | `One $noun in this period · ${prettyDay(day)}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Stats.kt:1247 | ` · Volume` | KEEP | code comparison, not shown |
| Stats.kt:1391 | `L ${shortNumber(p.left!!)} · R ${shortNumber(p.right!!)}` | KEEP | L · R pair |
| Tags.kt:52 | `$tag  ·  left out of stats` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| TemplateStats.kt:121 | ` · ` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| Templates.kt:227 | `All templates · ${shown.size}` | CHANGE | count or fact inside a title/chip: make it quiet trailing text or its own line |
| Templates.kt:513 | `${prettyDay(p.latest.date)} · done ${p.times}×` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Trends.kt:104 | `Last 4 weeks · average ${withUnit(average, unit)}` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Trophies.kt:79 | ` · about ${plural(approxMonths(lead.length), ` | CHANGE | two unrelated facts: second goes on its own quiet line (or a comma) |
| Trophies.kt:93 | ` · now` | CHANGE | 3+ facts in one subtitle: wraps or truncates; a quieter second line reads better |
| WeightRuler.kt:150 | ` · ` | KEEP | day · time on one line |
| WhatsNew.kt:154 | `  ·  $it` | KEEP | version · date in one heading line |
| Workouts.kt:424 | `  ·  ` | KEEP | row strip already flows (R-6) |

## Arrows

| file:line | string | class | reason |
|---|---|---|---|
| Active.kt:1802 | `  → $hintWeight × $hintReps` | KEEP | → before a suggested weight: shows "what to try next" |
| Body.kt:620 | `All muscles ›` | KEEP | text link: › says it opens the list |
| Body.kt:1180 | `Open ›` | CHANGE | "Open ›": the whole row opens; the word repeats it |
| Breadcrumb.kt:120 | `›` | KEEP | path separator |
| Deload.kt:28 | `A lighter week might help ›` | KEEP | text link in a card |
| Exercises.kt:752 | `Back to workout ›` | CHANGE | "Back to workout ›" in a band that is already a button; › adds nothing |
| Exercises.kt:1118 | `history and charts ›` | KEEP | row opens a page |
| Exercises.kt:1134 | `${rest.size} more not done yet ›` | CHANGE | › on an expand toggle: it suggests navigation but only expands |
| Exercises.kt:1167 | ` ›` | KEEP | row opens the history |
| Exercises.kt:1186 | ` ›` | KEEP | row opens a workout |
| Exercises.kt:1345 | `Every record broken ›` | KEEP | row opens the records |
| Goals.kt:203 | `Set a goal ›` | KEEP | text button that opens a picker |
| Goals.kt:212 | `Goal $target ›` | KEEP | text button that opens a picker |
| MuscleDetail.kt:400 | ` › ${head.label}` | KEEP | path in a heading |
| Nooks.kt:88 | `‹ $before` | KEEP | previous-period button |
| Nooks.kt:89 | `$after ›` | KEEP | next-period button |
| Pages.kt:970 | `} no volume or 1RM. Log your weight ›` | KEEP | inline link in a sentence |
| Photos.kt:625 | `${model.weightText(before)} → ${model.weightText(after)}` | KEEP | before → after weights |
| Profile.kt:223 | `›` | KEEP | row chevron |
| Profile.kt:528 | `${earned.size} ›` | KEEP | row opens trophies |
| ProgramStats.kt:88 | `↑` | KEEP | trend arrow: carries meaning, colour-coded |
| Progress.kt:98 | `›` | KEEP | row opens a page |
| RenameExercise.kt:85 | `${entry.from} → ${entry.to}` | KEEP | from → to |
| Settings.kt:364 | `${pageTitle(place.page, platform.hasHealth)} › ${place.group` | KEEP | search result path |
| Settings.kt:693 | `} × 8 → ${shortNumber(roundHalfUp(estimate1Rm(100.0, 8, oneR` | KEEP | worked example 100 × 8 → 125 |
| Stats.kt:1234 | `Open ›` | CHANGE | "Open ›": the whole row opens; the word repeats it |
| TemplateStats.kt:101 | `↑` | KEEP | trend arrow |
| TemplateStats.kt:147 | `↑` | KEEP | trend arrow tone |
| TemplateStats.kt:162 | `↑` | KEEP | legend of trend arrows |
| TemplateStats.kt:232 | `${sets(a)} → ${sets(b)}` | KEEP | a → b comparison |
| TemplateStats.kt:233 | `${shortNumber(recordCount(a, allPrs[a.date].orEmpty()))} → $` | KEEP | a → b comparison |
| TemplateStats.kt:278 | `↑` | KEEP | trend arrow words |
| WeightRuler.kt:157 | ` ‹` | CHANGE | ‹ › flips an expand toggle: use the app's chevron rotation or just the word |
| YearReview.kt:67 | `›` | KEEP | row chevron |

## Bold

| file:line | string | class | reason |
|---|---|---|---|
| Active.kt:773 | `textAlign = TextAlign.Center, style = MaterialTheme.typograp` | KEEP | the one bold line of its view |
| Active.kt:805 | `val nameStyle = MaterialTheme.typography.headlineSmall.copy(` | KEEP | page title or the one big number |
| Active.kt:901 | `style = MaterialTheme.typography.headlineMedium, fontWeight ` | KEEP | page title or the one big number |
| Active.kt:914 | `text.ifEmpty { NONE }, Modifier.weight(1f, fill = false), st` | KEEP | page title or the one big number |
| Active.kt:1356 | `style = MaterialTheme.typography.titleMedium, fontWeight = F` | CHANGE | exercise name, set figures and tag all bold in one block |
| Active.kt:1437 | `Text(if (set.type == SetType.NORMAL) n.toString() else set.t` | KEEP | set-type letter |
| Active.kt:1497 | `sticky, fontWeight = FontWeight.Bold, color = band.readableO` | KEEP | the one bold line of its view |
| Active.kt:1686 | `Text(shortVariation(name, overall), Modifier.padding(start =` | KEEP | selected state or current item |
| Active.kt:1800 | ` [${tag.letter}]` | CHANGE | exercise name, set figures and tag all bold in one block |
| Active.kt:1929 | `${shortNumber(set.weight)} $unit × ${set.reps}` | CHANGE | exercise name, set figures and tag all bold in one block |
| Active.kt:1994 | `Modifier.fillMaxWidth().padding(vertical = Space.l), textAli` | KEEP | page title or the one big number |
| Active.kt:2257 | `Text(label, color = if (current && !set.done && set.type == ` | KEEP | set-type letter |
| Active.kt:2271 | `color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines` | KEEP | the one bold line of its view |
| Active.kt:2724 | `Text(label, color = type?.let { typeColor(it) } ?: Color.Uns` | KEEP | set-type letter |
| Active.kt:2839 | `Text(h.side.take(1), style = MaterialTheme.typography.labelS` | KEEP | badge text |
| Active.kt:2840 | `N` | KEEP | set-type letter |
| Active.kt:2883 | `Text(block.exercise, Modifier.weight(1f), style = MaterialTh` | CHANGE | exercise name, set figures and tag all bold in one block |
| Active.kt:2998 | `value.ifEmpty { placeholder }, maxLines = 1, softWrap = fals` | KEEP | selected state or current item |
| Active.kt:3033 | `Text(label, style = MaterialTheme.typography.titleMedium, fo` | KEEP | selected state or current item |
| Active.kt:3038 | `else Text(label, style = if (side // main) MaterialTheme.typ` | KEEP | page title or the one big number |
| Active.kt:3053 | `if (rir) shortNumber(10.0 - value.toDouble()) else value, te` | KEEP | selected state or current item |
| Active.kt:3158 | `Do next` | CHANGE | exercise name, set figures and tag all bold in one block |
| Active.kt:3309 | `textStyle = MaterialTheme.typography.headlineSmall.copy(colo` | KEEP | page title or the one big number |
| Active.kt:3374 | `style = MaterialTheme.typography.bodyLarge, fontWeight = Fon` | KEEP | the one bold line of its view |
| Active.kt:3386 | `Practice workout` | KEEP | page title or the one big number |
| Active.kt:3390 | `Bench Press (Barbell)` | KEEP | selected state or current item |
| App.kt:992 | `style = MaterialTheme.typography.labelSmall.copy(fontSize = ` | KEEP | badge text |
| App.kt:1113 | `fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = f` | KEEP | the one bold line of its view |
| App.kt:1117 | `style = MaterialTheme.typography.labelLarge, color = ink, fo` | KEEP | the one bold line of its view |
| App.kt:1208 | `style = MaterialTheme.typography.labelLarge, fontWeight = Fo` | KEEP | the one bold line of its view |
| BackgroundSettings.kt:84 | `label, style = MaterialTheme.typography.bodySmall, fontWeigh` | KEEP | selected state or current item |
| Bmi.kt:126 | `bmi` | KEEP | page title or the one big number |
| Body.kt:227 | `Text(if (value != null) shortNumber(roundHalfUp(value * 10) ` | KEEP | page title or the one big number |
| Body.kt:257 | `${shown(last, unit)} $shownUnit` | KEEP | the one bold line of its view |
| Body.kt:721 | ` \u2713` | KEEP | the one bold line of its view |
| Body.kt:1170 | ` ` | CHANGE | bold limb name above a bold figure |
| Body.kt:1194 | ` ` | CHANGE | bold limb name above a bold figure |
| Body.kt:1291 | `style = MaterialTheme.typography.headlineLarge, fontWeight =` | KEEP | page title or the one big number |
| Breadcrumb.kt:123 | `crumb:here` | KEEP | set-type letter |
| Common.kt:258 | `Text(text, Modifier.weight(1f).semantics { heading() }, styl` | KEEP | page title or the one big number |
| Common.kt:274 | `style = MaterialTheme.typography.labelSmall.copy(fontWeight ` | CHANGE | uppercase tracked SemiBold caption repeating the page title |
| Common.kt:318 | `MorphText(androidx.compose.ui.text.AnnotatedString(text), ro` | KEEP | selected state or current item |
| CompareLast.kt:46 | `fontWeight = FontWeight.Bold,` | CHANGE | three bold pieces in one comparison row |
| CompareLast.kt:61 | `Text(row.exercise, color = MaterialTheme.colorScheme.primary` | CHANGE | three bold pieces in one comparison row |
| CompareLast.kt:65 | `Text(words, fontWeight = FontWeight.SemiBold, color = colour` | CHANGE | three bold pieces in one comparison row |
| Exercises.kt:512 | `Did you mean $near?` | CHANGE | list rows with their own bold on top of the row title |
| Exercises.kt:518 | `Create “$name”` | CHANGE | list rows with their own bold on top of the row title |
| Exercises.kt:529 | `Text(row.link, Modifier.fillMaxWidth().clickable { recentExp` | CHANGE | list rows with their own bold on top of the row title |
| Exercises.kt:580 | `) { Text(letter.toString(), style = MaterialTheme.typography` | KEEP | set-type letter |
| Exercises.kt:630 | `fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,` | KEEP | selected state or current item |
| Exercises.kt:747 | `pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = Fo` | KEEP | the one bold line of its view |
| Exercises.kt:767 | `Added` | CHANGE | list rows with their own bold on top of the row title |
| Exercises.kt:781 | `In ${draft.name}` | CHANGE | list rows with their own bold on top of the row title |
| Exercises.kt:1107 | `${i + 1}` | CHANGE | list rows with their own bold on top of the row title |
| Exercises.kt:1306 | `e1rm` | KEEP | page title or the one big number |
| Exercises.kt:1396 | `≈ ` | CHANGE | list rows with their own bold on top of the row title |
| Exercises.kt:1457 | `` | KEEP | the one bold line of its view |
| Exercises.kt:1471 | `Text(labels[i], Modifier.width(36.dp), style = small, color ` | KEEP | set-type letter |
| Exercises.kt:1552 | `) { if (on) Text(order.toString(), style = MaterialTheme.typ` | KEEP | selected state or current item |
| Explore.kt:127 | `Text(value, fontWeight = FontWeight.Bold)` | CHANGE | value bold in a row whose title is bold |
| Gyms.kt:85 | `fontWeight = if (shown.isEmpty()) androidx.compose.ui.text.f` | KEEP | the one bold line of its view |
| Home.kt:162 | `title, Modifier.semantics { heading() }, maxLines = 1, softW` | KEEP | the one bold line of its view |
| Home.kt:390 | `Text(shownName(workout.name), style = MaterialTheme.typograp` | CHANGE | workout name SemiBold on Home but Bold in Stats |
| ImportCheck.kt:185 | `?` | KEEP | the one bold line of its view |
| ImportCheck.kt:187 | `` | CHANGE | several SemiBold lines in one card (name, Change, count, new): one bold |
| ImportCheck.kt:188 | `Change` | CHANGE | several SemiBold lines in one card (name, Change, count, new): one bold |
| ImportCheck.kt:200 | `workout` | CHANGE | several SemiBold lines in one card (name, Change, count, new): one bold |
| ImportCheck.kt:203 | `${thousands(base.workouts.toLong())} ${if (base.workouts == ` | CHANGE | several SemiBold lines in one card (name, Change, count, new): one bold |
| ImportCheck.kt:216 | `Everything in this file is already here` | CHANGE | several SemiBold lines in one card (name, Change, count, new): one bold |
| ImportCheck.kt:303 | `${plural(chosen.workouts, ` | CHANGE | several SemiBold lines in one card (name, Change, count, new): one bold |
| ImportCheck.kt:375 | `Any day` | KEEP | the one bold line of its view |
| ImportFromUi.kt:69 | `Text(shown, style = MaterialTheme.typography.bodyMedium, fon` | KEEP | selected state or current item |
| ImportFromUi.kt:76 | `text = { Text(label, fontWeight = if (option == choice) Font` | KEEP | set-type letter |
| ImportSheets.kt:102 | `Text(run.title, style = MaterialTheme.typography.titleLarge,` | KEEP | the one bold line of its view |
| ImportSheets.kt:121 | `Added ${plural(r.workouts, ` | KEEP | the one bold line of its view |
| ImportSheets.kt:146 | `import error title` | KEEP | the one bold line of its view |
| ImportSheets.kt:148 | `What you can do` | CHANGE | second bold heading under a bold title |
| Nooks.kt:101 | `color = color, style = MaterialTheme.typography.labelMedium,` | KEEP | selected state or current item |
| Nooks.kt:130 | `Text(volume, style = MaterialTheme.typography.displaySmall, ` | KEEP | page title or the one big number |
| Nooks.kt:138 | `Text(s.value, style = MaterialTheme.typography.headlineSmall` | KEEP | page title or the one big number |
| Nooks.kt:198 | `) { Text(day.dayOfMonth.toString(), style = MaterialTheme.ty` | KEEP | badge text |
| Nooks.kt:222 | `Text(row.exercise, fontWeight = FontWeight.SemiBold)` | CHANGE | name and value both bold in one row |
| Nooks.kt:241 | `Text(value, fontWeight = FontWeight.SemiBold)` | CHANGE | name and value both bold in one row |
| Nooks.kt:297 | `$reps` | KEEP | the one bold line of its view |
| Nooks.kt:378 | `Text(set, Modifier.weight(1f), fontWeight = FontWeight.SemiB` | CHANGE | name and value both bold in one row |
| Nooks.kt:421 | `Text(rank.toString(), Modifier.width(20.dp), style = Materia` | KEEP | selected state or current item |
| Nooks.kt:423 | `Text(name, fontWeight = if (rank == 1) FontWeight.SemiBold e` | KEEP | selected state or current item |
| Pages.kt:562 | `) { Text(day.dayOfMonth.toString(), fontWeight = FontWeight.` | CHANGE | bold day number, count and date on one calendar tile |
| Pages.kt:581 | `${done.size}×` | CHANGE | bold day number, count and date on one calendar tile |
| Pages.kt:599 | `Text(prettyDay(day), Modifier.padding(horizontal = Space.m, ` | CHANGE | bold day number, count and date on one calendar tile |
| Pages.kt:926 | `Goal reached: $line` | CHANGE | stack of bold lines in one summary: only the headline may be bold |
| Pages.kt:933 | `${o.label}, on program` | CHANGE | stack of bold lines in one summary: only the headline may be bold |
| Pages.kt:934 | `Week on program` | CHANGE | stack of bold lines in one summary: only the headline may be bold |
| Pages.kt:935 | `New badge: ${award.title}` | CHANGE | stack of bold lines in one summary: only the headline may be bold |
| Pages.kt:991 | `Text(block.exercise, Modifier.fillMaxWidth().clickable(onCli` | CHANGE | stack of bold lines in one summary: only the headline may be bold |
| Pages.kt:1077 | `Target hit: ${earned.count} of ${earned.target} this week` | CHANGE | stack of bold lines in one summary: only the headline may be bold |
| Pages.kt:1078 | `New badge: ${award.title}` | CHANGE | stack of bold lines in one summary: only the headline may be bold |
| Pages.kt:1079 | `Shield earned` | CHANGE | stack of bold lines in one summary: only the headline may be bold |
| PersonalBests.kt:204 | `markUnit(bestFigure(showWeight(roundHalfUp(lift.record.value` | KEEP | the one bold line of its view |
| Photos.kt:542 | `${prettyDay(photo.day)} · ${photo.label}` | KEEP | selected state or current item |
| Photos.kt:622 | `Text(apart, style = MaterialTheme.typography.titleMedium, fo` | CHANGE | bold gap text next to bold date caption |
| PickerSheet.kt:93 | `Text(title, Modifier.weight(1f).semantics { heading() }, sty` | KEEP | the one bold line of its view |
| Profile.kt:183 | `?` | KEEP | page title or the one big number |
| Profile.kt:191 | `name, Modifier.weight(1f).semantics { heading() }, maxLines ` | KEEP | the one bold line of its view |
| Profile.kt:234 | `Text(value, fontWeight = FontWeight.SemiBold, maxLines = 1)` | CHANGE | value bold next to a bold row title |
| Profile.kt:257 | `Text(number, style = MaterialTheme.typography.titleLarge, fo` | KEEP | the one bold line of its view |
| Profile.kt:453 | `${countUpOnce(seen, ` | KEEP | the one bold line of its view |
| ProfileEdit.kt:99 | `Text(p.name, fontWeight = FontWeight.SemiBold)` | CHANGE | row title bold above a count line |
| Program.kt:95 | `name` | KEEP | page title or the one big number |
| Program.kt:144 | `style = MaterialTheme.typography.headlineSmall, fontWeight =` | KEEP | page title or the one big number |
| Program.kt:213 | `Text(old, Modifier.fillMaxWidth().graphicsLayer { val p = pr` | KEEP | the one bold line of its view |
| Program.kt:214 | `Text(new, Modifier.fillMaxWidth().graphicsLayer { val p = pr` | KEEP | the one bold line of its view |
| Program.kt:244 | `Text(head, style = MaterialTheme.typography.headlineSmall, f` | KEEP | page title or the one big number |
| ProgramEras.kt:91 | `$template, best set of each exercise` | CHANGE | template name bold above bold figures |
| ProgramPages.kt:154 | `Text(p.name, Modifier.weight(1f, fill = false), style = Mate` | CHANGE | row title bold, tile figures bold too |
| ProgramPages.kt:198 | `Text(t.name, Modifier.weight(1f, fill = false), style = Mate` | CHANGE | row title bold, tile figures bold too |
| ProgramPages.kt:275 | `Text(t.name, style = MaterialTheme.typography.titleMedium, f` | CHANGE | row title bold, tile figures bold too |
| ProgramStats.kt:118 | `Text(scoreText(score), style = MaterialTheme.typography.head` | KEEP | page title or the one big number |
| ProgramStats.kt:167 | `Text(trendArrow(lift.trend), Modifier.padding(start = Space.` | CHANGE | trend arrow bold next to bold figure |
| ProgramStats.kt:216 | `${due.program.name}, ${plural(due.number * 4, ` | CHANGE | trend arrow bold next to bold figure |
| Progress.kt:364 | `stats:$label` | KEEP | the one bold line of its view |
| ProgressTiles.kt:101 | `tile:$title` | KEEP | the one bold line of its view |
| RecentlyDeleted.kt:51 | `Text(shownName(d.name), fontWeight = FontWeight.SemiBold)` | CHANGE | row title bold above a three-fact line |
| RenameExercise.kt:60 | `fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,` | KEEP | the one bold line of its view |
| RestPanel.kt:251 | `style = MaterialTheme.typography.headlineSmall, fontWeight =` | KEEP | page title or the one big number |
| RestoreCheck.kt:100 | `Finish setting up` | KEEP | page title or the one big number |
| Settings.kt:376 | `page $id` | KEEP | selected state or current item |
| Settings.kt:638 | `titleWeight = if (tone == chosen) FontWeight.SemiBold else n` | KEEP | selected state or current item |
| Settings.kt:650 | `titleWeight = if (tone == finish) FontWeight.SemiBold else n` | KEEP | selected state or current item |
| Settings.kt:1144 | `Add as a new profile` | CHANGE | bold option title beside a bold action |
| Settings.kt:1151 | `Replace ${target.name}` | CHANGE | bold option title beside a bold action |
| Settings.kt:1257 | `Text(name, style = MaterialTheme.typography.bodySmall, fontW` | KEEP | selected state or current item |
| Settings.kt:1385 | `Remove` | CHANGE | bold option title beside a bold action |
| SettingsChips.kt:137 | `LocalTextStyle provides MaterialTheme.typography.labelLarge.` | KEEP | the one bold line of its view |
| Share.kt:84 | `Text(workout.name, Modifier.weight(1f), style = MaterialThem` | KEEP | the one bold line of its view |
| Share.kt:93 | `Text(value, style = MaterialTheme.typography.titleMedium, fo` | KEEP | selected state or current item |
| Share.kt:118 | `Clean` | KEEP | selected state or current item |
| Stats.kt:241 | `Activity` | KEEP | the one bold line of its view |
| Stats.kt:340 | `Text(shownName(w.name), fontWeight = FontWeight.Bold, maxLin` | CHANGE | workout name bold above a figures line; Home uses SemiBold: pick one level |
| Stats.kt:417 | `Text(text, style = MaterialTheme.typography.bodySmall, color` | KEEP | the one bold line of its view |
| Stats.kt:516 | `words, role, Modifier.drawWithContent { if (fits && !rolling` | KEEP | the one bold line of its view |
| Stats.kt:519 | `words, Modifier.drawWithContent { if (fits && !rolling) draw` | KEEP | the one bold line of its view |
| Stats.kt:522 | `roll.from?.let { RollOverlay(it, words, roll.progress, shown` | KEEP | the one bold line of its view |
| Stats.kt:1167 | `Text(value, style = MaterialTheme.typography.headlineMedium,` | KEEP | page title or the one big number |
| Stats.kt:1230 | `fontWeight = FontWeight.Bold,` | KEEP | the one bold line of its view |
| Stats.kt:1453 | `Text(withUnit(if (line.volume) line.say(p.value) else latest` | KEEP | the one bold line of its view |
| Stats.kt:1528 | `now ` | KEEP | the one bold line of its view |
| TemplateStats.kt:157 | `Text(line.trend, Modifier.padding(start = Space.s), style = ` | CHANGE | bold arrow beside a bold number |
| TemplateStats.kt:164 | `withStyle(SpanStyle(color = tone(arrow) ?: MaterialTheme.col` | CHANGE | bold arrow beside a bold number |
| Templates.kt:179 | `Start a workout` | KEEP | the one bold line of its view |
| Templates.kt:263 | `Text(template.name, Modifier.weight(1f, fill = false), style` | CHANGE | template name bold with "Up next" bold beside it |
| Templates.kt:268 | `Up next` | CHANGE | template name bold with "Up next" bold beside it |
| Templates.kt:396 | `Text(name, fontWeight = FontWeight.Bold)` | CHANGE | template name bold with "Up next" bold beside it |
| Templates.kt:487 | `Text(title, style = MaterialTheme.typography.titleMedium, fo` | CHANGE | template name bold with "Up next" bold beside it |
| Templates.kt:512 | `Text(name, fontWeight = FontWeight.Bold)` | CHANGE | template name bold with "Up next" bold beside it |
| Tour.kt:260 | `Want a quick tour?` | KEEP | page title or the one big number |
| Tour.kt:271 | `Text(current.title, Modifier.semantics { heading() }, style ` | KEEP | page title or the one big number |
| TrainingSplit.kt:76 | `Text(g.label, Modifier.weight(1f), fontWeight = FontWeight.S` | CHANGE | label bold and percent bold on the same row |
| TrainingSplit.kt:78 | `Text(percentText(shares.of(g)), Modifier.padding(start = Spa` | CHANGE | label bold and percent bold on the same row |
| Trends.kt:101 | `Text(recent, style = MaterialTheme.typography.headlineMedium` | KEEP | page title or the one big number |
| Trophies.kt:80 | `number` | KEEP | page title or the one big number |
| TypePad.kt:60 | `Text(label, style = if (main // side) MaterialTheme.typograp` | KEEP | page title or the one big number |
| Ui.kt:272 | `if (summary == null) Text(text, fontWeight = FontWeight.Semi` | CHANGE | row title weight the same as the value weight beside it |
| Ui.kt:274 | `Text(text, fontWeight = FontWeight.SemiBold)` | CHANGE | row title weight the same as the value weight beside it |
| Ui.kt:308 | `Text(text, style = MaterialTheme.typography.labelLarge, font` | KEEP | button or action label |
| Ui.kt:321 | `Text(text, fontWeight = FontWeight.SemiBold)` | CHANGE | row title weight the same as the value weight beside it |
| Ui.kt:382 | `Text(text, style = MaterialTheme.typography.labelMedium, fon` | KEEP | selected state or current item |
| Ui.kt:401 | `color = LocalLook.current.prInk, fontWeight = FontWeight.Bol` | KEEP | badge text |
| Ui.kt:405 | `color = color, fontWeight = FontWeight.Bold, style = style,` | KEEP | the one bold line of its view |
| Ui.kt:421 | `Text(text, style = MaterialTheme.typography.labelSmall.copy(` | KEEP | badge text |
| Ui.kt:435 | `style = MaterialTheme.typography.labelSmall.copy(fontWeight ` | CHANGE | uppercase tracked SemiBold card title; repeats the screen title on many pages |
| Ui.kt:441 | `style = MaterialTheme.typography.labelSmall.copy(fontWeight ` | CHANGE | uppercase tracked SemiBold card title; repeats the screen title on many pages |
| Ui.kt:773 | `if (title != null) Text(title, Modifier.padding(start = Spac` | KEEP | the one bold line of its view |
| Ui.kt:898 | `if (title != null) ProvideTextStyle(MaterialTheme.typography` | KEEP | selected state or current item |
| Ui.kt:1025 | `Undo` | KEEP | button or action label |
| Ui.kt:1228 | `Text(title, Modifier.weight(1f).semantics { heading() }, sty` | KEEP | the one bold line of its view |
| Ui.kt:1362 | `title, modifier, summary = summary, onClick = onClick, enabl` | CHANGE | row title weight the same as the value weight beside it |
| Ui.kt:1528 | `val weight = if (on) FontWeight.SemiBold else FontWeight.Nor` | KEEP | selected state or current item |
| Ui.kt:1624 | `shown.value?.let { n -> if (n.action != null) TextButton(onC` | KEEP | button or action label |
| WeighInDate.kt:86 | `:` | KEEP | the one bold line of its view |
| WeighInDate.kt:101 | `textAlign = TextAlign.Center, style = MaterialTheme.typograp` | KEEP | selected state or current item |
| WeighInDate.kt:123 | `d.dayOfMonth.toString(), style = MaterialTheme.typography.bo` | KEEP | selected state or current item |
| WeighInDate.kt:171 | `fontWeight = if (offset == 0) FontWeight.Bold else FontWeigh` | KEEP | selected state or current item |
| WeightRuler.kt:127 | `0` | KEEP | page title or the one big number |
| WeightRuler.kt:141 | `style = MaterialTheme.typography.displayMedium, fontWeight =` | KEEP | page title or the one big number |
| Welcome.kt:250 | `welcome heading` | KEEP | page title or the one big number |
| Welcome.kt:252 | `welcome note` | KEEP | the one bold line of its view |
| Welcome.kt:261 | `text, Modifier.align(Alignment.CenterHorizontally), style = ` | KEEP | page title or the one big number |
| Welcome.kt:278 | `Text(text, style = MaterialTheme.typography.titleLarge, font` | KEEP | selected state or current item |
| Welcome.kt:300 | `Text(choice.replaceFirstChar { it.uppercase() }, style = Mat` | KEEP | selected state or current item |
| WhatsNew.kt:97 | `Clean ${release.version}` | KEEP | the one bold line of its view |
| WhatsNew.kt:127 | `Text(change.title, Modifier.fillMaxWidth(), style = Material` | KEEP | page title or the one big number |
| WhatsNew.kt:154 | `  ·  $it` | KEEP | the one bold line of its view |
| Workouts.kt:275 | `${showWeight(w, unit)} $unit = ${showWeight(w, other)} $othe` | KEEP | the one bold line of its view |
| Workouts.kt:304 | `val headStyle = MaterialTheme.typography.labelSmall.copy(fon` | CHANGE | uppercase tracked SemiBold column headings |
| Workouts.kt:408 | `row:name` | KEEP | selected state or current item |
| Workouts.kt:409 | `title` | KEEP | selected state or current item |
| Workouts.kt:541 | `By exercise` | CHANGE | two bold headings stacked ("By exercise", "By muscle") |
| Workouts.kt:543 | `By muscle` | CHANGE | two bold headings stacked ("By exercise", "By muscle") |
| Workouts.kt:617 | `Text(letter, Modifier.padding(end = Space.xs), style = Mater` | KEEP | set-type letter |
| Workouts.kt:620 | `Text(label, Modifier.width(36.dp), style = MaterialTheme.typ` | KEEP | selected state or current item |
| Workouts.kt:683 | `val style = MaterialTheme.typography.labelSmall.copy(fontSiz` | KEEP | badge text |
| Workouts.kt:713 | `androidx.compose.ui.text.AnnotatedString(value), role, onPag` | KEEP | the one bold line of its view |
| Workouts.kt:752 | `style = MaterialTheme.typography.bodyLarge, fontWeight = Fon` | KEEP | the one bold line of its view |
| Workouts.kt:758 | `1RM` | KEEP | selected state or current item |
| Workouts.kt:801 | `Text(setNames.getOrElse(setIndex - 1 - firstSet[blockIndex])` | KEEP | selected state or current item |
| YearReview.kt:113 | `Text(r.year.toString(), Modifier.semantics { heading() }, st` | KEEP | the one bold line of its view |
| YearReview.kt:183 | `Text(value, style = MaterialTheme.typography.headlineMedium,` | KEEP | page title or the one big number |


## What round 62 applied, and what it left (2026-12-21)

Line numbers above are from the other folder's copy; they are a few lines off here. Applied: all dot CHANGEs as commas (a count in a title as "(12)"), except below; arrows: "Back to workout ›", "N more not done yet ›" lose the glyph, the weigh-in time toggle uses the app's chevrons; bold: row names go to Medium, secondary values, tags, arrows and stacked bold lines go to regular, one bold per view kept.

Left as they were, on a second look (each is a KEEP now):
- Dots: chart titles "name · measure" (`Exercises.kt` 1270/1283: `isVolumeSeries` in `Stats.kt` matches " · Volume"), `SettingsMap.kt` 230 (parses the index string).
- Arrows: "Open ›" in `Body.kt` and `Stats.kt`: it is the tip that appears after a first tap, and Round18Test checks it; it is the only hint that a second tap opens.
- Bold: button and row-action labels (`Ui.kt` 272/274/321/1362, `Active.kt` "Do next", Settings "Remove"), the uppercase caption styles (`Ui.kt` 435/441, `Common.kt` 274, `Workouts.kt` 304), the card name `Active.kt` 1356, the headline of a comparison, summary and calendar tile (`CompareLast.kt` 46, `Pages.kt` 562/933/1077), the count in `ImportCheck.kt` 200, the percent in `TrainingSplit.kt` 78.
- Rows that gain a second line: none were built; the dots became commas, so no row changed height.
