# ROOT//TO//REAL — Database Design (Room)

**Version:** 0.1 (Phase 0 draft) · Related: [03 Architecture](03-architecture.md) · [COMPATIBILITY.md](../spec/COMPATIBILITY.md)

---

## 1. Design rules

1. **Two worlds.** *Definition* tables hold imported roadmap versions. They're written once per import and deleted only with their version. *Progress* tables hold everything the learner does. They reference definitions by **stable author keys** (`task_key`, `question_key`) plus `enrollment_id`, never by definition row ids. That's what lets a roadmap update leave progress intact.
2. **Append-only ledgers.** `xp_transaction`, `answer_attempt`, `answer_override`, `task_event` and `block_event` are never updated or deleted, except when the user deletes the whole enrollment. Corrections are new rows.
3. **Database-enforced idempotency.** Anything that must happen once (XP award, notification post, achievement unlock, milestone) has a UNIQUE constraint. Code never relies on "check, then insert" alone.
4. **No nullable column in a UNIQUE constraint.** SQLite treats NULLs as distinct, which would silently allow duplicates. Scoped uniqueness uses a non-null `scope_key` instead.
5. **Deliberate JSON columns.** Type-specific payloads that are always read whole and never queried (question `answer_json`, `completion_json`, `condition_json`, `settings_json`) are stored as JSON text decoded by `:engine:rtr` types. Everything that is filtered, joined or aggregated is a real column.
6. **Times.** Instants are stored as UTC epoch milliseconds (`*_at`). Logical dates are ISO `YYYY-MM-DD` text (`*_date`), which sorts correctly and stays readable in exports.
7. **Big content lives in files.** Original roadmap files and attachments are stored in app-private files, with hash and path in the database. This avoids Android's ~2 MB CursorWindow limit and keeps the database small.
8. **Every foreign key column is indexed.** Room warns otherwise, and it matters for cascades.

## 2. Entity-relationship diagrams

### 2.1 Definitions (per imported version)

```mermaid
erDiagram
    ROADMAP ||--o{ ROADMAP_VERSION : has
    ROADMAP_VERSION ||--o{ VERSION_SOURCE_FILE : "stored as"
    ROADMAP_VERSION ||--o{ TRACK : defines
    ROADMAP_VERSION ||--o{ PHASE : defines
    ROADMAP_VERSION ||--o{ ROADMAP_DAY : defines
    ROADMAP_VERSION ||--o{ TASK_DEF : defines
    ROADMAP_VERSION ||--o{ RESOURCE : defines
    ROADMAP_VERSION ||--o{ QUESTION : defines
    ROADMAP_VERSION ||--o{ QUIZ_DEF : defines
    ROADMAP_VERSION ||--o{ PROJECT_DEF : defines
    ROADMAP_VERSION ||--o{ MILESTONE_DEF : defines
    ROADMAP_VERSION ||--o{ DEADLINE_DEF : defines
    ROADMAP_VERSION ||--o{ JOURNAL_TEMPLATE_DEF : defines
    ROADMAP_VERSION ||--o{ ACHIEVEMENT_DEF : defines
    ROADMAP_VERSION ||--o{ NOTIFICATION_SUGGESTION : suggests
    TASK_DEF ||--o{ TASK_DEPENDENCY : "depends via"
    TASK_DEF ||--o{ TASK_RESOURCE : uses
    RESOURCE ||--o{ TASK_RESOURCE : "used by"
    QUESTION ||--o{ QUESTION_TAG : tagged

    ROADMAP {
        long id PK
        string external_id "roadmap.id from file"
        string title
        bool archived
    }
    ROADMAP_VERSION {
        long id PK
        long roadmap_id FK
        string version
        string spec_version
        string content_hash UK
        int duration_days
        string settings_json
    }
    TASK_DEF {
        long id PK
        long version_id FK
        string task_key UK
        string kind "task, routine, maintenance"
        int day_number "null for routines"
        string type
        string priority
        int duration_min
        string completion_json
        string schedule_json
        string content_hash
    }
    QUESTION {
        long id PK
        long version_id FK
        string question_key UK
        string type
        string prompt
        string answer_json
        int unlock_day
        string unlock_task_key
        string content_hash
    }
```

### 2.2 Progress (per enrollment)

```mermaid
erDiagram
    ENROLLMENT ||--o{ PAUSE_PERIOD : has
    ENROLLMENT ||--o{ TASK_PROGRESS : tracks
    TASK_PROGRESS ||--o{ TASK_EVENT : logs
    TASK_PROGRESS ||--o{ CHECKLIST_CHECK : has
    ENROLLMENT ||--o{ DAY_RECORD : closes
    ENROLLMENT ||--o{ STREAK_RECORD : derives
    ENROLLMENT ||--o{ STUDY_SESSION : records
    TASK_PROGRESS |o--o{ STUDY_SESSION : "timed by"
    ENROLLMENT ||--o{ QUIZ_SESSION : runs
    QUIZ_SESSION ||--o{ ANSWER_ATTEMPT : contains
    ANSWER_ATTEMPT ||--o| ANSWER_OVERRIDE : "overridden by"
    ENROLLMENT ||--o{ CARD_STATE : schedules
    ENROLLMENT ||--o{ MILESTONE_PROGRESS : achieves
    ENROLLMENT ||--o{ MIGRATION_RECORD : "updated by"

    ENROLLMENT {
        long id PK
        long roadmap_id FK
        long active_version_id FK
        string status
        string start_date
        int join_day
        string zone_id
        int day_starts_at_min
        string schedule_mode
        string policies_json
        int current_day "sequential mode"
        string last_closed_date
    }
    TASK_PROGRESS {
        long id PK
        long enrollment_id FK
        string instance_key UK "task id or routine@day"
        string task_key
        int origin_day
        string assigned_date
        string state
        long completed_at
        string completed_content_hash
        bool needs_review
    }
    DAY_RECORD {
        long id PK
        long enrollment_id FK
        string logical_date UK
        int roadmap_day
        string status
        int required_done
        int required_total
        int score
    }
    ANSWER_ATTEMPT {
        long id PK
        long quiz_session_id FK
        string question_key
        string card_dir
        string response_text
        string result
        int response_ms
        bool was_due
    }
    ANSWER_OVERRIDE {
        long attempt_id PK
        long at
    }
    CARD_STATE {
        long enrollment_id PK
        string question_key PK
        string card_dir PK
        string sr_state
        int interval_days
        int ease_milli
        string due_date
        int lapses
        string mastery
    }
```

### 2.3 Engagement, focus, notifications and journal

```mermaid
erDiagram
    ENROLLMENT ||--o{ XP_TRANSACTION : earns
    XP_TRANSACTION |o--o| XP_TRANSACTION : reverses
    ENROLLMENT |o--o{ ACHIEVEMENT_UNLOCK : unlocks
    ENROLLMENT ||--o{ NOTIFICATION_SCHEDULE : configures
    NOTIFICATION_SCHEDULE ||--o{ NOTIFICATION_LOG : posts
    BLOCKING_POLICY ||--o{ BLOCKED_APPLICATION : lists
    BLOCKING_POLICY |o--o{ FOCUS_SESSION : "preset for"
    ENROLLMENT |o--o{ FOCUS_SESSION : "counts toward"
    FOCUS_SESSION ||--o{ FOCUS_SESSION_APP : "blocked at start"
    FOCUS_SESSION ||--o{ BLOCK_EVENT : logs
    ENROLLMENT |o--o{ PROJECT : "has"
    PROJECT |o--o{ JOURNAL_ENTRY : documents
    ENROLLMENT |o--o{ JOURNAL_ENTRY : "linked to"
    JOURNAL_ENTRY ||--o{ JOURNAL_FIELD_VALUE : has
    JOURNAL_ENTRY ||--o{ ATTACHMENT : has

    XP_TRANSACTION {
        long id PK
        long enrollment_id FK
        string source_type
        string source_key UK
        int amount
        long reverses_id FK
        string logical_date
    }
    ACHIEVEMENT_UNLOCK {
        long id PK
        string scope_key UK "global or e:ENROLLMENT_ID"
        string achievement_key UK
        long unlocked_at
    }
    FOCUS_SESSION {
        long id PK
        string mode
        string provider
        long started_at
        long planned_end_at
        long ended_at
        string end_reason
    }
    NOTIFICATION_LOG {
        long id PK
        long schedule_id FK
        string logical_date UK
        string ref_key UK
        string outcome
    }
    JOURNAL_ENTRY {
        long id PK
        long enrollment_id FK
        long project_id FK
        string template_key
        string title
        string status
        string writeup_status
    }
    ATTACHMENT {
        long id PK
        long entry_id FK
        string stored_name UK
        string mime
        long size
        string sha256
    }
```

## 3. Definition tables

All tables in this section cascade-delete with `roadmap_version`. Unique keys are scoped by `version_id`.

| Table | Columns (beyond `id`) | Unique / indices |
|---|---|---|
| `roadmap` | `external_id`, `title`, `author_summary`, `created_at`, `archived` | idx `external_id` (not unique, COMPATIBILITY.md §2) |
| `roadmap_version` | `roadmap_id` → roadmap (CASCADE), `version`, `spec_version`, `content_hash`, `title`, `subject`, `language`, `duration_days`, `settings_json`, `maintenance_json`, `features_json`, `imported_at` | UQ (`roadmap_id`, `content_hash`) |
| `version_source_file` | `version_id`, `file_name`, `role` (main/fragment), `part_index`, `sha256`, `size`, `stored_path` | UQ (`version_id`, `role`, `part_index`) |
| `track` | `version_id`, `track_key`, `title`, `description`, `color`, `sort_order` | UQ (`version_id`, `track_key`) |
| `phase` | `version_id`, `phase_key`, `title`, `from_day`, `to_day` | UQ (`version_id`, `phase_key`) |
| `roadmap_day` | `version_id`, `day_number`, `title`, `day_type`, `notes` | UQ (`version_id`, `day_number`) |
| `task_def` | `version_id`, `task_key`, `kind` (task / routine / maintenance), `day_number` (null for routines), `sort_order`, `track_key`, `type`, `title`, `priority`, `duration_min`, `instructions`, `completion_json`, `lab_json`, `focus_min`, `project_key`, `deadline_json`, `xp_override`, `schedule_json`, `renamed_from_json`, `content_hash` | UQ (`version_id`, `task_key`); idx (`version_id`, `day_number`); idx (`version_id`, `track_key`) |
| `task_dependency` | `version_id`, `task_key`, `depends_on_key` | PK all three. Composite FKs → `task_def(version_id, task_key)` (CASCADE) |
| `resource` | `version_id`, `resource_key` (inline resources get `<task_key>#<n>`), `title`, `type`, `url`, `author`, `notes`, `free` | UQ (`version_id`, `resource_key`) |
| `task_resource` | `task_def_id` (CASCADE), `resource_id` (CASCADE), `sort_order` | PK (`task_def_id`, `resource_id`) |
| `question` | `version_id`, `question_key`, `type`, `prompt`, `answer_json`, `reverse_json`, `explanation`, `track_key`, `difficulty`, `unlock_day`, `unlock_task_key`, `review_enabled`, `max_interval_days`, `content_hash` | UQ (`version_id`, `question_key`); idx (`version_id`, `track_key`); idx (`version_id`, `unlock_day`) |
| `question_tag` | `question_id` (CASCADE), `tag` | PK (`question_id`, `tag`); idx `tag` |
| `quiz_def` | `version_id`, `quiz_key`, `title`, `kind`, `select_json`, `time_limit_s`, `pass_percent`, `max_attempts`, `unlock_json` | UQ (`version_id`, `quiz_key`) |
| `project_def` | `version_id`, `project_key`, `title`, `track_key`, `description`, `start_day`, `due_day`, `deliverables_json`, `journal_template_key` | UQ (`version_id`, `project_key`) |
| `milestone_def` | `version_id`, `milestone_key`, `title`, `description`, `day`, `condition_json`, `xp` | UQ (`version_id`, `milestone_key`) |
| `deadline_def` | `version_id`, `deadline_key`, `title`, `date`, `day`, `task_key`, `notes`, `remind_json` | UQ (`version_id`, `deadline_key`) |
| `journal_template_def` | `version_id`, `template_key`, `title`, `kind`, `fields_json` | UQ (`version_id`, `template_key`). Built-in `rtr.*` templates are code constants, not rows. |
| `achievement_def` | `version_id`, `achievement_key`, `title`, `description`, `condition_json`, `xp`, `hidden` | UQ (`version_id`, `achievement_key`). Built-in achievements are code constants. |
| `notification_suggestion` | `version_id`, `suggestion_key`, `kind`, `time_min`, `days_mask`, `message`, `routine_key` | UQ (`version_id`, `suggestion_key`) |

## 4. Progress tables

| Table | Columns (beyond `id`) | Unique / indices | On parent delete |
|---|---|---|---|
| `user_profile` | singleton `id = 1`, `display_name`, `created_at` | — | — |
| `enrollment` | `roadmap_id`, `active_version_id`, `status` (active / paused / completed / maintenance / abandoned), `start_date`, `join_day`, `zone_mode`, `zone_id`, `day_starts_at_min`, `daily_minutes`, `schedule_mode`, `policies_json`, `current_day`, `last_closed_date`, `maintenance_started_date`, `created_at`, `completed_at` | idx `roadmap_id`; idx `status` | roadmap / version: **RESTRICT** (a version in use can't be deleted) |
| `pause_period` | `enrollment_id`, `from_date`, `to_date` (null = open), `reason` | idx `enrollment_id` | CASCADE |
| `task_progress` | `enrollment_id`, `instance_key`, `task_key`, `origin_day`, `assigned_date`, `state`, `started_at`, `completed_at`, `skipped_reason`, `carry_count`, `completed_version_id`, `completed_content_hash`, `needs_review` | UQ (`enrollment_id`, `instance_key`); idx (`enrollment_id`, `assigned_date`); idx (`enrollment_id`, `state`); idx (`enrollment_id`, `task_key`) | CASCADE; `completed_version_id` SET NULL |
| `task_event` | `task_progress_id`, `from_state`, `to_state`, `cause` (user / closing / migration / system), `at`, `logical_date` | idx `task_progress_id` | CASCADE |
| `checklist_check` | `task_progress_id`, `item_key`, `checked_at` | PK (`task_progress_id`, `item_key`) | CASCADE |
| `day_record` | `enrollment_id`, `logical_date`, `roadmap_day`, `status` (complete / partial / missed / rest / paused / before_enrollment / maintenance), `required_total`, `required_done`, `planned_min`, `studied_min`, `score`, `freeze_used`, `closed_at` | UQ (`enrollment_id`, `logical_date`) | CASCADE |
| `streak_record` | `enrollment_id`, `start_date`, `end_date`, `length`, `is_current` | idx (`enrollment_id`, `end_date`) | CASCADE (derived, recomputable) |
| `study_session` | `enrollment_id`, `task_progress_id`, `started_at`, `ended_at`, `duration_s`, `source` (timer / manual), `logical_date` | idx (`enrollment_id`, `logical_date`); idx `task_progress_id` | CASCADE; task SET NULL |
| `quiz_session` | `enrollment_id`, `mode`, `quiz_key`, `seed`, `started_at`, `finished_at`, `status`, `total`, `correct`, `time_limit_s`, `logical_date` | idx (`enrollment_id`, `logical_date`) | CASCADE |
| `answer_attempt` | `enrollment_id`, `quiz_session_id`, `question_key`, `card_dir` (f / r), `response_text`, `result` (correct / incorrect / partial / self_again / self_hard / self_good / self_easy), `score_milli`, `response_ms`, `was_due`, `version_id`, `question_hash`, `attempted_at`, `logical_date` | idx (`enrollment_id`, `question_key`, `card_dir`, `attempted_at`); idx `quiz_session_id`; idx (`enrollment_id`, `logical_date`) | CASCADE |
| `answer_override` | PK `attempt_id` → answer_attempt, `at` | (PK makes an override at most once per attempt) | CASCADE |
| `card_state` (MasteryRecord) | PK (`enrollment_id`, `question_key`, `card_dir`), `sr_state`, `step`, `ease_milli`, `interval_days`, `due_date`, `reps`, `lapses`, `correct`, `incorrect`, `last_attempt_at`, `last_response_ms`, `mastery`, `changed_by_update`, `updated_at` | idx (`enrollment_id`, `due_date`); idx (`enrollment_id`, `mastery`) | CASCADE (derived from attempts, recomputable) |
| `milestone_progress` | PK (`enrollment_id`, `milestone_key`), `achieved_at`, `logical_date` | — | CASCADE |
| `migration_record` | `enrollment_id`, `from_version_id`, `to_version_id`, `applied_at`, `decisions_json`, `rolled_back_at` | idx `enrollment_id` | CASCADE |

## 5. Engagement, focus, notification and journal tables

| Table | Columns (beyond `id`) | Unique / indices | On parent delete |
|---|---|---|---|
| `xp_transaction` | `enrollment_id`, `source_type` (task / answer / quiz_bonus / day_bonus / focus / milestone / achievement / reversal), `source_key`, `amount`, `reason`, `rule_version`, `reverses_id`, `created_at`, `logical_date` | **UQ `source_key`**; **UQ `reverses_id`** (an award can be reversed at most once); idx (`enrollment_id`, `logical_date`) | CASCADE (only when the user deletes the enrollment); `reverses_id` RESTRICT |
| `achievement_unlock` | `scope_key` (`global` or `e:<enrollment id>`), `achievement_key`, `enrollment_id`, `unlocked_at` | **UQ (`scope_key`, `achievement_key`)** | CASCADE |
| `notification_schedule` | `enrollment_id`, `kind`, `time_min`, `days_mask`, `enabled`, `message`, `routine_key`, `source` (roadmap / user), `suggestion_key` | idx `enrollment_id` | CASCADE |
| `notification_log` | `schedule_id`, `logical_date`, `ref_key` (non-null, `''` if none), `posted_at`, `outcome` (posted / suppressed_quiet / suppressed_done / suppressed_cap / recovered / dropped_stale) | **UQ (`schedule_id`, `logical_date`, `ref_key`)** | CASCADE |
| `blocking_policy` | `name`, `mode`, `created_at`, `updated_at` | — | — |
| `blocked_application` | `policy_id`, `package_name`, `label_snapshot` | PK (`policy_id`, `package_name`) | CASCADE |
| `focus_session` | `enrollment_id`, `policy_id`, `task_progress_id`, `mode`, `provider`, `planned_min`, `started_at`, `planned_end_at`, `ended_at`, `end_reason` (completed / ended_early / emergency_exit / enforcement_lost / abandoned), `logical_date` | idx (`enrollment_id`, `logical_date`); idx `ended_at` | enrollment / policy / task: SET NULL |
| `focus_session_app` | `focus_session_id`, `package_name`, `label_snapshot` | PK both | CASCADE |
| `block_event` | `focus_session_id`, `package_name`, `at`, `action` (blocked / bypassed) | idx `focus_session_id` | CASCADE |
| `project` | `enrollment_id`, `def_key` (null for user projects), `title`, `description`, `status`, `started_at`, `completed_at`, `created_at` | idx `enrollment_id`; idx (`enrollment_id`, `def_key`) | enrollment: SET NULL |
| `journal_entry` | `enrollment_id`, `project_id`, `task_progress_id`, `template_key`, `kind`, `title`, `entry_date`, `notes`, `status`, `writeup_status` (none / draft / done / published), `created_at`, `updated_at` | idx `enrollment_id`; idx `project_id`; idx `task_progress_id`; idx `entry_date` | all SET NULL: **journal entries survive deletion of roadmaps** (JRN-04) |
| `journal_field_value` | `entry_id`, `field_key`, `value` | PK (`entry_id`, `field_key`) | CASCADE |
| `attachment` | `entry_id`, `stored_name`, `display_name`, `mime`, `size`, `sha256`, `width`, `height`, `created_at` | UQ `stored_name`; idx `entry_id` | CASCADE (files removed by `MaintenanceWorker` orphan sweep) |

**Not in Room:** user preferences such as theme, quiet hours, daily notification cap, active enrollment id, onboarding flags and developer options. They live in DataStore and are included in exports.

## 6. Key queries (index coverage)

| Query | Served by |
|---|---|
| Today's mission: progress rows for assigned date | `task_progress (enrollment_id, assigned_date)` + `task_def (version_id, day_number)` |
| Due cards for Daily Recite | `card_state (enrollment_id, due_date)` |
| New cards: unlocked questions without a card state | `question (version_id, unlock_day)` anti-join `card_state` PK |
| XP today / this week | `xp_transaction (enrollment_id, logical_date)` |
| Streak history | `day_record (enrollment_id, logical_date)` |
| Track progress | `task_progress (enrollment_id, task_key)` joined to `task_def (version_id, track_key)` |
| Weak topics | `card_state (enrollment_id, mastery)` joined to `question_tag` |

## 7. Migrations and safety

1. `exportSchema = true`. Every schema version's JSON is committed under `core/database/schemas/`.
2. **Every** version bump ships a migration and a `MigrationTestHelper` test from *each* released version to the new one. Tests seed realistic progress and assert it's unchanged afterwards.
3. Additive changes MAY use Room auto-migrations, with a test. Renames and splits use hand-written migrations.
4. `fallbackToDestructiveMigration` is forbidden in release builds. A CI check scans for it.
5. **Pre-migration backup.** Before Room opens the database, the app reads `PRAGMA user_version`. If it differs from the current schema version, the file is copied to `files/backups/pre-migration-v<old>-<timestamp>.db`. The two newest copies are kept.
6. **Pre-update backup.** Applying a roadmap update or restoring an archive also copies the database first (VER-05).
7. Foreign keys are enforced. A test verifies `PRAGMA foreign_keys` is on, and that cascades behave as documented.
8. On `SQLiteDatabaseCorruptException`, the app runs `PRAGMA integrity_check` and offers to restore the latest backup, or export what's readable (REL-06).
9. WAL journal mode is used (Room default), with a checkpoint before backups and exports.

## 8. Size estimate (186-day roadmap)

About 1 200 task definitions, 50 routines, 3 000 questions × 2 directions; 186 day records, ~1 500 task progress rows, ~60 000 answer attempts per year of use. The database stays well under 50 MB without attachments. Attachments are capped separately (SEC-04).

## 9. RTR Progress Archive (outline, specified fully in Phase 2)

A zip file `<roadmap-slug>-<date>.rtrp.zip` created via the system file picker:

```text
manifest.json         format "rtr-progress/1", app version, export instant, schema version, file hashes
roadmaps/<id>/<version>.rtr.json     merged definition of every referenced version
progress.json         enrollments, pauses, task progress + events, day records, sessions, attempts,
                      card states, XP ledger, achievements, milestones, focus sessions, block events,
                      notification schedules, projects, journal entries + fields, migration records
settings.json         DataStore preferences
attachments/<stored_name>            original attachment files
csv/*.csv             convenience tables (attempts, xp, day_records, study_sessions, focus_sessions)
```

Restore validates the manifest and hashes, refuses archives from a newer format major, and rejects zip entries with absolute paths or `..` segments (zip-slip) and oversized entries (zip bombs). It shows a preview before replacing any data.
