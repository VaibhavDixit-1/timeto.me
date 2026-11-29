# Changelog

## 2026-11-05 — `feature/remove-extras` — d0c1e2bc5
Removed guides, diagnostics, store links, donation prompts, Ktor, INTERNET permission,
demo data, Apple targets. Build passes both flavors. See `removed.md` for full list.

## 2026-11-06 — `main`
- Changed `applicationId` to `com.momentomori.app`
- Changed `android:label` in AndroidManifest to "Momento Mori"
- Replaced launcher icon with hourglass via Image Asset tool
- Removed old `ic_launcher_foreground.png` files from `mipmap-*` folders
  (new vector at `drawable/ic_launcher_foreground.xml` is used by adaptive icon XML)
- SF Symbol icon replacement in progress (see icon mapping in conversation)

## 2026-11-06 — `main`
- Polished home, timer, and activity list spacing and text color tokens

## 2026-11-07 — `main`
- Added in-place timer duration controls and start-time editing to the home timer
- Enlarged timer control hit targets and added thin Phosphor-style home timer icons
- Moved the purple toggle to the home status bar, standardized hitbox rounding, and updated date display
- Made purple timer values reflect countdown, overdue, and stopwatch modes

## 2026-11-07 — `tags`
- Added note-encoded tags to TextFeatures, with editable tag chips on the home timer

## 2026-11-13 — `main` (planning, no code)
- Claude: fixed `.codex/` → `.agents/` path bug in AGENTS.md (Codex was likely never reading architecture.md/ui.md/removed.md)
- Claude: documented planned schema changes in architecture.md — new ProjectDb, TaskFolderDb removal (Task gets scheduled_date), Task.project_id, Interval.task_id (stop deleting Task on start, allow multiple Intervals per Task), Repeating→Task link
- Claude: flagged shipped token-based tags (2026-11-07) as needing migration once real tag storage lands
- Claude: documented build-flavor unification (base/fdroid has zero real differentiation, safe to remove) and a "prefer shared/commonMain" rule ahead of a planned Linux desktop target
- Full reasoning and open questions: see the planning doc linked from this repo's `.agents/AGENTS.md` discussion with Claude

## 2026-11-13 — `main`
- Unified Android builds by removing the unused `base`/`fdroid` flavors and custom APK naming; flavor metadata is now nullable.
- Added nullable `Task.scheduled_date` through SQLDelight migration 27, exposed it in `TaskDb`, retained compatibility with older task backups, and ignored local build/editor/IDE artifacts.
- Verified with `:android:assembleDebug`.

## 2026-11-13 — `main`
- Added day, three day, and week calendar modes with quick date navigation, and surfaced date-scheduled tasks in day details.
- Kept the existing month grid and event/repeating views; verified Android debug build.

## 2026-11-13 — `work`
- Polished calendar mode/date controls and daily cards; calendar days now list scheduled tasks and editable time entries alongside events and repeating items.
- Expanded time entry editing to include stopwatch/countdown mode and countdown duration. Verified with `:android:assembleDebug`.

## 2026-11-15 — `work` — Item 1
- Removed unused Android build flavors and output naming in checkpoint `8789d22`; `./gradlew assembleDebug` could not be confirmed here because `local.properties` points to a missing Android SDK (and the configured JAVA_HOME is stale).
## 2026-11-15 — `work` — Item 2
- Added UUID-backed Project storage and backup/restore support in migration 28. SQLDelight interface generation passed; migration verification is blocked by existing syntax in `1.sqm`, and Android assembly is blocked by the missing SDK configured in `local.properties`.
## 2026-11-15 — `work` — Item 3
- Replaced `Task.folder_id` and stored task folders with nullable `scheduled_date` and `project_id`, migrated old Today/Tomorrow dates and custom-folder activity links, and switched task/home/widget forms to computed date buckets. Kept legacy backup restore compatible. SQLDelight interface generation passed; Android assembly remains blocked by the missing SDK configured in `local.properties`.
## 2026-11-15 — `work` — Item 4
- Added nullable Task links to Intervals and Repeatings, preserved Tasks when starting Intervals, snapshotted interval projects, and added a task-to-repeating creation path. Backup restore now inserts projects/tasks before linked rows. SQLDelight generation passed; Android assembly remains blocked by the missing SDK configured in `local.properties`.
## 2026-11-15 — `work` — Item 5
- Confirmed `ProjectDb` uses UUID String IDs and left all existing Int-ID tables unchanged. The new `TaskTagDb` in item 6 will also use UUID String IDs.
## 2026-11-15 — `work` — Item 6
- Added UUID-backed task/interval tag storage, legacy `#tag_…` migration and backup support, and database-backed tag editing in task and timer UIs; new `TextFeatures` writes no longer serialize tags. SQLDelight interface generation and `git diff --check` passed. Android assembly remains blocked because the configured Android SDK directory is missing.
## 2026-11-15 — `work` — Item 7
- Audited the touched calendar, history, home, task, and repeating screens against `.agents/ui.md`; replaced direct layout primitives with shared wrappers and a hardcoded navigation scrim color with `c.black`. Updated `.agents/architecture.md` to describe the landed schema and tag migration instead of a stale plan. `git diff --check` passed; Android assembly remains blocked by the missing SDK configured in `local.properties`.

## 2026-11-15 — `work` — Step 0
- Finished the pending backup typing, five-flow combine overload, Task timer helper, and SQLDelight import fixes. `git diff --check` passed; `./gradlew build --offline` compiled and packaged Android debug, then stopped because `lint-gradle:32.1.1` is not present in the offline Gradle cache.

## 2026-11-15 — `work` — Item 1
- Added shared 1/5/10/30-minute precision chips to the daytime wheel and slider, with 5-minute default and aligned minute options. Filled the TimerSheet hint pills per the chip styling rule. `:android:assembleDebug --offline` passed.

## 2026-11-15 — `work` — Item 2
- Added a single-select active Project picker to the task form and persisted the selected project ID for new and edited tasks. Reordered the task form group to Project, Tags, Checklists, Shortcuts, Timer. `:android:assembleDebug --offline` passed.

## 2026-11-15 — `work` — Item 3
- Anchored picker/editor controls and primary actions to the lower right across daytime/time sheets, project/checklist/shortcut pickers, and the repeating form. Kept the task form's full-width text entry and existing lower-right Save. `:android:assembleDebug --offline` passed.

## 2026-11-15 — `work` — Item 4
- Audited FormButton, FormButtonView, FormSwitch, FormInput, and FormItemView grouping flags across the UI. Fixed the history form's Timer row, which was incorrectly rounded as a one-item group inside a multi-row group. `:android:assembleDebug --offline` passed.

## 2026-11-15 — `work` — Item 5
- Finished the UI token and control pass: precision, timer hint, and remove chips use filled token surfaces with padded hit targets; History's timestamp wheel now uses the shared 1/5/10/30 precision row; slider precision changes snap and persist immediately; tag Save is bottom-right. `:android:assembleDebug --offline` passed.

## 2026-11-15 — `work` — Stats views
- Added icon-only History, Timeline, Graph, and Donut view controls, compact t/y/w/M/Y/A range controls with double-tap period locking, the duotone pie icon, and translucent history entry bars. Updated date headings and added date-picker navigation into the history list. The initial build attempt was blocked by Gradle cache permissions; a subsequent offline assemble succeeded.

## 2026-11-15 — `work` — Stats layout follow-up
- Centered and aligned history timestamps, reduced row height, reserved space for the bottom controls, expanded tab/filter touch targets, and repaired single tap handling. Recorded the touch-target layout rule in `ui.md`.
- Follow-up: fixed the history row to full width with constant time and duration columns; kept both labels on one line so every translucent bar has the same width and alignment.

## 2026-11-15 — `work` — Home activity vertical sizing
- Ported the tile height data model, rendering, overlap checks, and vertical resize handle from upstream commit `976fdb8`, while preserving this fork's home UI styles and excluding unrelated bundled features.

## 2026-11-27 — `work` — Stats presets and calendar reuse
- Made range selection state update on touch-down, canceled stale range calculations, and grouped interval rows once for linear-time day chart building. Replaced the stats-only range calendar with the task/events month grid, extended to the tracked history and selectable ranges. Build could not complete because the configured SDK path is missing and the available SDK has no Android 37 platform.

## 2026-11-28 — `work` — Continuous duration timeline
- Replaced split-by-day history rows with unique continuous entries scaled to a 12-hour viewport; added monospaced compact time/duration columns, entry-boundary fling snapping, history-preserving refreshes, and one-shot date jumps. Build validation is blocked by the missing Android 37 SDK platform in the available SDK installation.

## 2026-11-29 — `work` — Android SDK build setup
- Installed Android SDK Platform 37.0 and Build Tools 36.0.0 under `/home/ovid/Android/Sdk`, updated the ignored local SDK path, fixed the missing calendar year-span variable surfaced by compilation, and verified `:android:assembleDebug --offline`.
