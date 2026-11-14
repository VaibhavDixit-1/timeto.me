# Architecture

## Runtime
Kotlin Multiplatform. Shared logic in `shared/`, Android UI in `android/`.
Compose-only — no XML layouts. ViewModels in `shared/src/commonMain/kotlin/me/timeto/shared/vm/`.

## Task and project schema
These decisions are implemented in SQLDelight migrations 28–31. Read the current `.sq` definitions and `__db.kt` migration pattern before changing them.

- **`ProjectDb`** has UUID `String` IDs and the first-cut fields `name`, `status` (active/completed/archived), nullable `due_date`, nullable `estimate`, and `sort`. It has no parent/sub-project relationship. A Project is a lifecycle container for Tasks; an Activity is a time-tracking category.
- **Tasks are scheduled by date, not stored folders.** `TaskDb.scheduled_date` is nullable; Today/Tomorrow/Someday are computed views. `TaskFolderDb`, `TaskFolderSq`, and `Task.folder_id` have been removed. `TaskDb.project_id` is a nullable FK to Project.
- **Tags use `TaskTagDb`**, a UUID-backed join table. Each row belongs to either a Task or an Interval through nullable `task_id`/`interval_id`, and stores one tag. Task tags are copied to a new Interval when the Task starts it, making the interval's tags a point-in-time snapshot that can then be overridden independently.
- **Only new tables use UUID IDs here.** `ProjectDb` and `TaskTagDb` use UUID `String` primary keys. Existing Int-ID tables (`Activity`, `Task`, `Interval`, `Repeating`, etc.) keep their current ID scheme; changing them is a separate effort.
- **Intervals and Tasks are linked.** `IntervalDb.task_id` is nullable. Starting an Interval from a Task preserves the Task, links the new Interval, and snapshots the Task's project and tags. A Task can start multiple Intervals.
- **Repeatings and Tasks are linked.** `RepeatingDb.task_id` is nullable and supports repeatings created from a Task.

## Database models (`shared/src/commonMain/kotlin/me/timeto/shared/db/`)

| File | What it stores |
|---|---|
| `IntervalDb.kt` | Time entries — **point-in-time markers**, not ranges: `id`, `time` (unix start), `activityId`, `note` string, nullable `task_id` and `project_id`. There is no end/duration column. |
| `ActivityDb.kt` | Activities (things you track time against) |
| `TaskDb.kt` | Tasks with nullable `scheduled_date` and `project_id`; scheduled buckets are computed from the date. |
| `ChecklistDb.kt` | Checklists |
| `ChecklistItemDb.kt` | Checklist items |
| `ShortcutDb.kt` | Shortcuts |
| `RepeatingDb.kt` | Repeating tasks with an optional `task_id` link |
| `NoteDb.kt` | Notes |
| `NoteFolderDb.kt` | Note folders |
| `EventDb.kt` | Calendar events — also point-in-time (`utc_time`), no duration |
| `EventTemplateDb.kt` | Event templates |
| `KvDb.kt` | Key-value store for settings/state |
| `ProjectDb.kt` | Projects, UUID id |
| `TaskTagDb.kt` | Task/Interval tags, UUID id, nullable owner links |

### Important: how a time entry's duration is derived
An `IntervalSq` row is a **log point**: "activity X started at time T". There is no
start/end pair on one row. A segment's duration is implicitly
`next_interval.time - this_interval.time` (the next row, ordered by `time`,
marks when this one ends — the "Other" activity is inserted when nothing is
running). `IntervalDb.selectAsc/selectDesc/selectBetweenTime*` return rows in
this raw point form; nothing in the codebase currently materializes
`(start, end, duration)` tuples — that conversion has to happen at the call site.
**This matters for any TickTick/Toggl-style export**: those formats expect
explicit start+end per entry, so the export step must walk the ascending list
and pair each row with the next row's `time` (and handle the last/open row,
which has no "next" yet — it's the currently running entry).

## Key shared files
- `Palette.kt` — all named colors (light/dark variants)
- `ColorEnum.kt` — enum of color names
- `Symbol.kt` — icons for activities/folders
- `TextFeatures.kt` — parses embedded metadata in note strings (see below)
- `Cache.kt` — in-memory state shared across the app
- `TimerStateUi.kt` — builds the timer display state from an IntervalUi

## TextFeatures — the note string encoding
Every note field (on IntervalDb, TaskDb, etc.) is a plain string that embeds
structured metadata as tokens. `TextFeatures.kt` parses these out.

Current token format (all appended after the human-readable text):
- `#c{id}` — linked checklist
- `#s{id}` — linked shortcut
- `#r{id}_{day}_{time}` — from repeating task
- `#e{unixtime}` — from event
- `{{goal_{id}}}` — linked activity
- `#t{int}` — timer (positive = seconds, 0 = stopwatch, negative = elapsed, >100_000_000 = overdue)
- `##pause_{taskId}` — pause marker
- `#paused{intervalId}_{timer}` — paused state
- `#important` — importance flag

The legacy `#tag_{name}` token is read only during the one-time migration into
`TaskTagDb`; `TextFeatures.textWithFeatures()` no longer writes tag tokens.

## Home screen architecture
- `HomeScreen.kt` — root layout
- `HomeTimerView.kt` — timer area: note, countdown, +/- buttons, pencil, isPurple panel
- `HomeVm.kt` — state: intervalUi, isPurple, tasks, etc.
- isPurple panel shows `[start] [duration] [until]` — implemented, toggled by
  invisible hitbox below the timer text

## Notes for new features
- Before adding a column to any db table, read `__db.kt` for the migration pattern.
- `IntervalDb.updateTimer(seconds)` updates duration in-place without new interval.
- `IntervalDb.updateEx(newTime, activity, note)` updates start time in-place.
- Do not call `startFromTimer()` or `activityDb.startInterval()` to change an ongoing entry.
