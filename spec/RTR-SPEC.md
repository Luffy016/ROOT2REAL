# RTR — Roadmap Specification

**Version:** 1.0-draft.1 (Phase 0, not frozen)
**Status:** Proposed. RTR 1.0 is frozen only after it has been checked against the first real roadmap (see [docs/12-milestones.md](../docs/12-milestones.md)).
**Schema:** [schema/rtr-1.0.schema.json](schema/rtr-1.0.schema.json)
**Related:** [VALIDATION.md](VALIDATION.md) · [COMPATIBILITY.md](COMPATIBILITY.md) · [prompts/generate-roadmap.md](prompts/generate-roadmap.md) · [examples/](examples/)

The key words MUST, MUST NOT, SHOULD, SHOULD NOT and MAY are used as described in RFC 2119.

---

## 1. Purpose and scope

An RTR file describes a learning or personal-development journey as **data**: what to do on each day, what to recall, which milestones matter, and how the journey should behave when life gets in the way.

An RTR-compatible application (the reference implementation is ROOT//TO//REAL for Android) **interprets** the file. It turns it into daily missions, recall sessions, reminders and progress records.

RTR is subject-agnostic. Nothing in this specification knows what "cybersecurity", "German" or "IELTS" is. Tracks, task titles, question content and journal fields are all author-defined.

### 1.1 Design principles

1. **Data, never code.** An RTR file can't contain or reference executable logic. Every rule (conditions, schedules, scoring) comes from a small, closed vocabulary defined here.
2. **Stable identity.** Every addressable item (task, routine, question, milestone, …) has an author-assigned `id` that stays the same across roadmap versions. Progress is attached to these ids, so it survives revisions.
3. **Explicit policy.** Behaviour that varies between learners is declared in the file and can be overridden by the user: how days advance, what happens to unfinished work, and what counts as a completed day. It is never hard-coded in the app.
4. **Generatable.** The format is regular enough for an external AI tool or a human with a text editor to produce. It can be split into several files when one response or one file would be too large.
5. **Forward compatible.** Newer minor versions only add optional things. Older apps can still open newer files with clear warnings.

### 1.2 Non-goals

- RTR doesn't carry learning material itself (videos, books, courses). It *references* resources by title and URL.
- RTR doesn't describe user progress. Progress is exported in a separate format, the RTR Progress Archive. It is defined in [docs/04-database.md](../docs/04-database.md) §9 and will get its own spec in Phase 2.
- RTR doesn't describe app-blocking lists. A roadmap MAY *suggest* focus durations. It MUST NOT select apps to block or start enforcement (see §15.3).

---

## 2. Conventions

| Concept | Rule |
|---|---|
| Encoding | UTF-8 JSON (RFC 8259). A byte-order mark is tolerated and ignored. |
| File extension | `.rtr.json` (single file or main file), `.rtr-part.json` (fragment). Apps MUST NOT rely on the extension; the `kind` field is authoritative. |
| Identifiers (`id`) | Lowercase ASCII. Pattern `^[a-z0-9](?:[a-z0-9._-]{0,62}[a-z0-9])?$` (1–64 chars). |
| Roadmap identifier | Pattern `^[a-z0-9]+(?:[.-][a-z0-9]+)*$`, 3–100 chars. Reverse-DNS is RECOMMENDED: `io.github.<user>.<slug>`. |
| Day numbers | Integers, `1 … durationDays`. Day 1 is the first day of the journey. |
| Dates | ISO 8601 calendar date `YYYY-MM-DD`. Always a *local* date. |
| Times | 24-hour local time `HH:mm`. |
| Durations | Integer minutes. `durationMinutes` is `1 … 1440`. |
| Time zones | IANA names (`Europe/Berlin`, `Asia/Kolkata`). |
| Language tags | BCP 47 (`en`, `de`, `en-GB`). |
| Rich text | "RTR Text" (§2.1). |
| Extension members | Any object MAY contain members whose names start with `x-` (for example `x-myapp-color`). Apps MUST ignore extension members they don't understand. |

### 2.1 RTR Text

Fields documented as *RTR Text* (`description`, `instructions`, `notes`, `explanation`, `criteria`) use a deliberately small Markdown subset:

- paragraphs and line breaks
- `**bold**`, `*italic*`, `` `inline code` ``
- fenced code blocks (```` ``` ````), with an optional language label that is shown but never executed
- bullet (`-`) and numbered (`1.`) lists
- links `[text](https://…)`, `http` and `https` only

Everything else, including raw HTML, images, tables and headings, is shown as literal text. Apps MUST NOT load remote content (images, fonts, scripts) while rendering RTR Text. Apps MUST show the destination domain of a link before opening it.

---

## 3. Packaging

### 3.1 Single file

A roadmap is normally a single JSON document with `"kind": "roadmap"`.

### 3.2 Main file plus fragments

A full roadmap with a large question bank can exceed what an AI tool can produce in one response, or what is comfortable to edit. A roadmap MAY therefore be split into:

- one **main file** (`"kind": "roadmap"`) that declares `"package": { "parts": N }`, and
- `N` **fragments** (`"kind": "fragment"`), each identifying its roadmap and position:

```json
{
  "rtr": "1.0",
  "kind": "fragment",
  "fragmentOf": { "id": "io.github.example.german-a1", "version": "1.2.0" },
  "part": { "index": 1, "title": "Days 31–60" },
  "days": [ … ],
  "questions": [ … ]
}
```

Rules:

1. The main file holds `roadmap`, `settings`, `tracks`, `phases` and `maintenance`. These sections MUST NOT appear in fragments.
2. Fragments MAY hold `days`, `routines`, `resources`, `projects`, `milestones`, `deadlines`, `questions`, `quizzes`, `journalTemplates`, `achievements` and `notifications`.
3. The importer merges arrays by concatenation. Ids MUST stay unique across the merged result, and a day number MUST NOT appear in more than one file.
4. `part.index` values MUST be `1 … N` with no gaps or duplicates. Import MUST be refused until all `N` fragments are present, and the user is told which are missing.
5. `fragmentOf.id` and `fragmentOf.version` MUST equal the main file's `roadmap.id` and `roadmap.version`.
6. Export always produces a **single merged file**, so a roadmap a user shares is one file.

A zip container (`.rtr.zip`) is reserved for a later minor version. It is not part of RTR 1.0.

---

## 4. Document structure

```text
{
  "$schema": "…",               optional  link to the JSON Schema, for editors
  "rtr": "1.0",                 required  spec version, "MAJOR.MINOR"
  "kind": "roadmap",            required  "roadmap" | "fragment"
  "roadmap": { … },             required  metadata (§5)
  "package": { "parts": 3 },    optional  only when fragments exist (§3.2)
  "features": { … },            optional  feature negotiation (§15.1)
  "settings": { … },            optional  defaults and policies (§6)
  "tracks": [ … ],              optional  (§7.1)
  "phases": [ … ],              optional  (§7.2)
  "resources": [ … ],           optional  (§7.3)
  "days": [ … ],                optional* (§8)
  "routines": [ … ],            optional* (§9)
  "projects": [ … ],            optional  (§10.1)
  "milestones": [ … ],          optional  (§10.2)
  "deadlines": [ … ],           optional  (§10.3)
  "questions": [ … ],           optional  (§11)
  "quizzes": [ … ],             optional  (§12)
  "journalTemplates": [ … ],    optional  (§13.1)
  "achievements": [ … ],        optional  (§13.2)
  "notifications": [ … ],       optional  (§13.3)
  "maintenance": { … }          optional  (§14)
}
```

\* After all fragments are merged, a roadmap MUST define at least one task, either in `days` or through `routines`.

---

## 5. Metadata — `roadmap`

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | roadmap id | ✔ | Permanent identity. Two files with the same `id` are versions of the same roadmap. |
| `version` | SemVer string | ✔ | Version of the *content* (e.g. `1.4.0`). See [COMPATIBILITY.md](COMPATIBILITY.md) §3. |
| `title` | string ≤ 120 | ✔ | Display name. |
| `subtitle` | string ≤ 200 | | One-line summary. |
| `description` | RTR Text ≤ 10 000 | | What the journey is and who it's for. |
| `authors` | array of `{ name, url? }` | ✔ | At least one author. `url` must be https. |
| `language` | BCP 47 | ✔ | Language of the content. |
| `subject` | string ≤ 60 | ✔ | Free-text category, e.g. `cybersecurity`, `german`, `fitness`. |
| `tags` | array of strings | | Discovery keywords. |
| `durationDays` | integer 1–3650 | ✔ | Number of days in the main journey (maintenance excluded). |
| `goals` | array of strings | | Outcomes the learner should reach. |
| `level` | `{ from?, to? }` strings | | E.g. `{ "from": "beginner", "to": "junior analyst" }`. |
| `createdAt` | date | ✔ | First creation date. |
| `updatedAt` | date | | Date of this version. |
| `license` | SPDX id | | License of the roadmap *content*, e.g. `CC-BY-SA-4.0`. |
| `homepage` | https URL | | Where the roadmap is maintained. |
| `changelog` | RTR Text | | What changed in this version. Shown in the update preview. |

---

## 6. Settings — `settings`

All settings are **defaults**. The user reviews them when activating the roadmap and MAY override them. Apps MUST keep the user's overrides across roadmap updates.

### 6.1 `settings.profile` — suggested user configuration

| Field | Type | Default | Meaning |
|---|---|---|---|
| `startingLevel` | string | — | Free text shown during activation. |
| `dailyMinutes` | integer 5–1440 | — | Time the roadmap expects per day. Apps warn when a day's required tasks exceed it by more than 25 %. |
| `preferredStudyWindows` | array of `{ start, end }` (`HH:mm`) | — | Used to place reminders. |
| `timezone` | IANA zone | device zone | Suggested zone. By default the app follows the device. |
| `startDate` | date | chosen at activation | Suggested first day. |
| `dayStartsAt` | `HH:mm` | `"04:00"` | When a new *logical day* begins (§16.1). Work done at 01:30 still counts for the previous day. |

### 6.2 `settings.schedule` — how the journey advances

| Field | Type | Default | Meaning |
|---|---|---|---|
| `mode` | `"calendar"` \| `"sequential"` | `"calendar"` | See below. |
| `maxDaysPerCalendarDay` | integer 1–7 | `1` | *Sequential only.* How many roadmap days may be completed on one logical day ("working ahead"). |
| `allowPause` | boolean | `true` | Whether the user may pause the journey (holiday, illness). |
| `maxPauseDays` | integer 0–365 | `30` | Longest single pause. |

- **`calendar`**: Day *N* happens on `startDate + (N − 1) + pausedDaysBefore(N)`. Days never wait for the learner. Unfinished work is handled by `missedDay` (§6.4). This suits deadline-bound journeys such as exams.
- **`sequential`**: Day *N + 1* starts only after day *N* is **closed**. A day closes when it meets the `dayCompletion` rule, or when the learner explicitly closes it. An unclosed day simply continues the next calendar day, so the journey slips and never piles up. This suits self-paced journeys.

### 6.3 `settings.dayCompletion` — what a "completed day" means

Used for streaks, the daily score and (in sequential mode) advancing.

| Field | Type | Default | Meaning |
|---|---|---|---|
| `rule` | `"allRequired"` \| `"percentRequired"` | `"allRequired"` | |
| `percent` | integer 1–100 | `100` | With `percentRequired`, the share of required tasks that must be completed. |

A day with no required tasks counts as complete when at least one task is completed. A day of `type: "rest"` always counts as complete. Skipped tasks never count as completed.

### 6.4 `settings.missedDay` — what happens to unfinished work

This applies whenever a day closes with unfinished tasks: at the logical-day rollover in calendar mode, or when the learner closes a day in sequential mode.

| Field | Type | Default | Meaning |
|---|---|---|---|
| `carryForward` | `"none"` \| `"required"` \| `"all"` | `"required"` | Which unfinished tasks move to the next day. |
| `maxCarriedTasks` | integer 0–50 | `3` | Cap on carried tasks added to one day. |
| `maxCarriedMinutes` | integer 0–1440 | `60` | Cap on carried *minutes* added to one day. |
| `carryExpiresAfterDays` | integer 1–30 | `3` | A task carried longer than this leaves the daily mission. |
| `backlog` | boolean | `true` | Tasks over the caps, or past expiry, go to the **backlog** instead of being marked *missed*. |

Rules:

1. Carried tasks are chosen by priority (`required` before `recommended` before `optional`), then by original day (oldest first), then by their order in the file.
2. If a cap is reached, the remaining unfinished tasks go to the backlog (if `backlog` is true) or are marked **missed**.
3. Backlog tasks appear on `buffer` days (§8.1) and in a backlog list the learner can work through at any time. They never inflate a normal day's mission.
4. With `carryForward: "none"`, nothing moves. A missed day never doubles the next day's workload.

### 6.4.1 `settings.missedGate` — retrying a failed gate (calendar mode)

A **gate** is a journey day with at least one task tagged `"gate"`.

| Field | Type | Default | Meaning |
|---|---|---|---|
| `repeatDays` | integer 0–30 | `0` | When a gate day closes as anything but complete, replay this many days before it, then the gate again. `0` turns the rule off. |
| `maxRepeats` | integer 0–10 | `2` | Retries per gate. After the last retry the journey moves on whatever the result. |

Rules:

1. The repeat starts the day after the failed gate. It replays days `gate − repeatDays` … `gate − 1` in order, then the gate day. If the gate is earlier than `repeatDays + 1`, fewer days are replayed.
2. Every later day moves back by `repeatDays + 1` calendar days, like a pause.
3. Replayed tasks are new instances: their earlier completion does not carry over, and they can earn XP again.
4. Unfinished tasks of the failed gate are marked missed, not carried: the retry replaces them.

### 6.5 `settings.streak`

| Field | Type | Default | Meaning |
|---|---|---|---|
| `freezes` | `{ earnEveryDays, max }` or `null` | `null` | Optional streak freezes. One freeze is earned per `earnEveryDays` consecutive completed days, holding at most `max`. A freeze is used automatically on a non-complete day. |

Paused days never break a streak and never extend it.

### 6.6 `settings.quiz` and `settings.scoring`

These are described with the quiz system (§12.3) and scoring (§13.4).

### 6.7 `settings.focus`

| Field | Type | Default | Meaning |
|---|---|---|---|
| `defaultMinutes` | integer 5–240 | `50` | Suggested focus length. |
| `breakMinutes` | integer 0–60 | `10` | Suggested break. |

---

## 7. Tracks, phases and resources

### 7.1 `tracks`

A track groups related work, such as `networking`, `linux`, `grammar` or `listening`. Tracks are author-defined and have no built-in meaning.

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | |
| `title` | string ≤ 60 | ✔ | |
| `description` | RTR Text | | |
| `color` | `#RRGGBB` | | A hint only. Apps MAY adjust it for contrast and accessibility. |

If any task, routine, question or project names a `track`, that track MUST be defined.

### 7.2 `phases`

Phases are named ranges of days, for example "Foundations: days 1–60".

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | |
| `title` | string ≤ 80 | ✔ | |
| `fromDay` / `toDay` | day numbers | ✔ | Inclusive. Phases MUST NOT overlap and MUST lie within `1 … durationDays`. |
| `description` | RTR Text | | |

### 7.3 `resources`

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | |
| `title` | string ≤ 200 | ✔ | |
| `type` | `"link"` \| `"book"` \| `"video"` \| `"course"` \| `"tool"` \| `"document"` \| `"other"` | ✔ | |
| `url` | http(s) URL | | Opened only when the user taps it. |
| `author` | string | | |
| `notes` | RTR Text | | E.g. "Chapters 3–4 only". |
| `free` | boolean | | Whether the resource is free to access. |

Tasks reference resources by id, or embed a resource object inline (the `id` is then optional).

---

## 8. Days — `days`

### 8.1 Day object

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `day` | day number | ✔ | Unique across the roadmap. |
| `title` | string ≤ 120 | | Theme of the day, e.g. "TCP deep dive". |
| `type` | `"study"` \| `"review"` \| `"assessment"` \| `"project"` \| `"buffer"` \| `"rest"` | | Default `"study"`. A **buffer** day pulls tasks from the backlog. A **rest** day counts as complete and MAY hold optional tasks only. |
| `notes` | RTR Text | | Special instructions for the day. |
| `tasks` | array of Task | | May be empty. Routines still apply. |

Days that aren't listed are empty days. Only routines and carried tasks appear on them.

### 8.2 Task object

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | Unique among all tasks and routines. |
| `title` | string ≤ 160 | ✔ | |
| `type` | task type (below) | ✔ | |
| `track` | track id | | |
| `durationMinutes` | 1–1440 | ✔ | Expected time. |
| `priority` | `"required"` \| `"recommended"` \| `"optional"` | | Default `"required"`. |
| `instructions` | RTR Text ≤ 20 000 | | What to do. |
| `resources` | array of resource id \| inline Resource | | |
| `completion` | Completion | | Default `{ "mode": "manual" }`. |
| `dependsOn` | array of task ids | | Every dependency MUST be scheduled on the **same or an earlier** day. Cycles are invalid. |
| `project` | project id | | |
| `lab` | Lab | | Structured lab details (§8.4). |
| `focus` | `{ "suggestedMinutes": 5–240 }` | | Offers a focus session sized for this task. |
| `deadline` | `{ "day": n }` \| `{ "date": "YYYY-MM-DD" }` | | Shown when approaching. Doesn't change scheduling. |
| `tags` | array of strings | | |
| `xp` | integer 0–1000 | | Overrides computed XP (§13.4), still subject to the app's hard limits. |
| `renamedFrom` | array of ids | | Earlier ids of this task, so progress follows a rename (COMPATIBILITY.md §4). |

**Task types:** `learn`, `practice`, `lab`, `project`, `reading`, `video`, `writing`, `review`, `quiz`, `assessment`, `habit`, `admin`, `other`. The type affects the icon, default XP multiplier and analytics grouping. It never affects scheduling.

### 8.3 Completion object

| `mode` | Additional fields | The task is completed when… |
|---|---|---|
| `manual` | — | the learner marks it done. |
| `checklist` | `checklist: [{ id, text }]` (1–30 items) | every item is checked. |
| `timer` | `minMinutes` (1–1440) | timed study sessions on this task total at least `minMinutes`. |
| `quiz` | `quiz` (quiz id), `minScorePercent` (0–100, default 0) | an attempt at that quiz reaches the score. |
| `recite` | `count` (1–500) | the learner answers `count` Daily Recite cards. If fewer cards are available, all available cards are enough (§12.3). |
| `journal` | `journalTemplate` (template id) | a journal entry using that template is linked to the task and marked complete. |

Every mode MAY also include `criteria` (RTR Text), a human-readable definition of done shown to the learner.

> **Honesty note.** An offline app can't verify work done outside it. `manual` completion is trusted. The app's job is to make inflation pointless (XP is awarded once per task, §13.4), not to police the learner.

### 8.4 Lab object

Tasks of any type MAY include `lab`. It is typical for `type: "lab"`.

| Field | Type | Meaning |
|---|---|---|
| `objective` | RTR Text | What the lab should demonstrate. |
| `environment` | RTR Text | Machines, VMs, accounts and data needed. |
| `tools` | array of strings | |
| `steps` | array of RTR Text | Suggested procedure. |
| `evidence` | RTR Text | What to capture (screenshots, logs, a write-up). |
| `journalTemplate` | template id | Template pre-selected when the learner records the lab. |

---

## 9. Routines — `routines`

A routine is a task that repeats, such as a daily recite, a 20-minute news review or 30 minutes of German. Routines avoid repeating the same task on hundreds of days.

A routine has **every Task field** except `dependsOn`, `deadline` and `renamedFrom`, plus:

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `schedule` | RoutineSchedule | ✔ | When the routine occurs. |

**RoutineSchedule**

| Field | Type | Default | Meaning |
|---|---|---|---|
| `fromDay` | day number | `1` | First possible day. |
| `toDay` | day number | `durationDays` | Last possible day (inclusive). |
| `every` | integer 1–365 | `1` | Occurs on `fromDay`, `fromDay + every`, … |
| `days` | array of day numbers | | Explicit days. If present, `every` is ignored. |
| `daysOfWeek` | array of `"mon"` … `"sun"` | | Further restricts occurrences to these weekdays, using the logical date on which the roadmap day **starts**. |
| `exceptDays` | array of day numbers | | Days to skip. |
| `continueInMaintenance` | boolean | `false` | Keep occurring after the journey ends (§14), every `every` days, or on `daysOfWeek` if given. |

An occurrence's identity is `<routine id>@<day>`, for example `daily-recite@42`. Progress is stored per occurrence. Maintenance occurrences use `<routine id>@m<n>`, where *n* counts maintenance days from 1.

---

## 10. Projects, milestones and deadlines

### 10.1 `projects`

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | |
| `title` | string ≤ 160 | ✔ | |
| `track` | track id | | |
| `description` | RTR Text | | |
| `startDay` / `dueDay` | day numbers | | `startDay ≤ dueDay`. |
| `deliverables` | array of strings | | What the finished project includes. |
| `journalTemplate` | template id | | Default template for project log entries. |

A project is completed when the learner marks it complete. Its tasks (those with `project: <id>`) are tracked as its progress.

### 10.2 `milestones`

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | |
| `title` | string ≤ 120 | ✔ | |
| `description` | RTR Text | | |
| `day` | day number | | Day on which the milestone is shown as "upcoming". |
| `when` | Condition | ✔ | Achieved the first time the condition holds. |
| `xp` | integer 0–2000 | | Default from `settings.scoring.milestoneXp`. |

Milestones are evaluated whenever relevant progress changes. Once achieved, a milestone stays achieved.

### 10.3 `deadlines`

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | |
| `title` | string ≤ 160 | ✔ | |
| `date` \| `day` | date \| day number | ✔ (one) | An absolute `date` never moves when the schedule shifts. A relative `day` follows the schedule. |
| `task` | task id | | Task that fulfils the deadline. |
| `notes` | RTR Text | | |
| `remindDaysBefore` | array of integers 0–60 | | Default `[7, 1]`. |

### 10.4 Conditions

Conditions use a closed vocabulary. A Condition is an object with **exactly one** of these members:

| Member | Value | Holds when… |
|---|---|---|
| `dayReached` | day number | the current roadmap day is ≥ the value. |
| `tasksCompleted` | array of task ids | all listed tasks are completed. |
| `quizPassed` | quiz id | an attempt at the quiz meets its `passPercent`. |
| `projectCompleted` | project id | the project is marked complete. |
| `trackProgress` | `{ track, atLeastPercent }` | at least that % of the track's required tasks are completed. |
| `count` | `{ metric, atLeast, track?, taskType? }` | the metric reaches the threshold (metrics below). |
| `allOf` | array of Conditions (1–10) | all hold. |
| `anyOf` | array of Conditions (1–10) | at least one holds. |

**Metrics:** `tasksCompleted`, `labsCompleted`, `projectsCompleted`, `daysCompleted`, `streakDays`, `studyMinutes`, `focusMinutes`, `correctAnswers`, `perfectQuizzes`, `cardsMastered`. `track` and `taskType` filter metrics where they make sense (VALIDATION.md §4).

Nesting depth MUST NOT exceed 3.

---

## 11. Questions — `questions`

### 11.1 Common fields

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | Unique among questions. |
| `type` | question type (§11.2) | ✔ | |
| `prompt` | string ≤ 2 000 | ✔ | The question. For `cloze`, contains blanks such as `{{1}}`. |
| `answer` | type-specific (§11.2) | ✔ | |
| `explanation` | RTR Text ≤ 5 000 | | Static, author-written explanation shown after answering. |
| `track` | track id | | |
| `tags` | array of strings | | Used for topic practice and weak-topic analytics. |
| `difficulty` | integer 1–5 | | Default 3. |
| `unlock` | `{ "day": n }` \| `{ "task": id }` | | When the question enters the recall pool. Default: available from day 1. Authors SHOULD set it so learners aren't asked about material they haven't met yet. |
| `reverse` | `{ prompt, answer }` | | Only for `recall` and `flashcard`. Adds a second card asking the fact the other way round (reverse recall). |
| `review` | `{ enabled?, maxIntervalDays? }` | | `enabled: false` keeps the question out of spaced repetition (quiz-only). `maxIntervalDays` 1–3650. |

Every question produces one **card**, or two when `reverse` is present. Spaced-repetition state is kept per card: `<question id>` and `<question id>~r`.

### 11.2 Question types and `answer`

| `type` | `answer` shape | Graded by |
|---|---|---|
| `recall` | `{ accepted: [string…] (1–20), match?: "text" \| "numeric", tolerance?: number ≥ 0, normalization?: Normalization }` | app (exact after normalization) |
| `flashcard` | `{ text: string }`, the model answer | learner (self-graded: Again / Hard / Good / Easy) |
| `mcq` | `{ options: [{ id, text }] (2–10), correct: [option id…] (≥1), shuffle?: boolean }` | app. More than one `correct` makes it multi-select; all-or-nothing. |
| `truefalse` | `{ value: boolean }` | app |
| `match` | `{ pairs: [{ left, right }] (2–10), distractors?: [string…] (0–5) }` | app. Correct only when every pair is right; partial score recorded. |
| `order` | `{ items: [string…] (2–10) }` in the correct order | app. Correct only when the whole order is right. |
| `cloze` | `{ blanks: { "<blank id>": { accepted, match?, tolerance?, normalization? } } }` | app. Every `{{blank id}}` in `prompt` MUST have an entry, and vice versa. |

The first entry of `accepted` is the **canonical answer** shown after a wrong attempt.

### 11.3 Answer normalization

Free-text answers (`recall`, `cloze`) are compared **exactly**, after applying these normalization steps in order:

1. Unicode NFC normalization (always on).
2. `trim`: remove leading and trailing whitespace (always on).
3. `collapseWhitespace` (default `true`): runs of whitespace become one space.
4. `caseSensitive` (default `false`): when false, compare case-insensitively using Unicode case folding.
5. `ignoreDiacritics` (default `false`): when true, strip combining marks (é → e).
6. `ignorePunctuation` (default `false`): when true, remove Unicode punctuation characters.
7. `ignoreWords` (default `[]`): whole words removed before comparison, e.g. `["the", "a", "an"]`.

Defaults come from `settings.quiz.normalization` and can be overridden per answer.

**With `match: "numeric"`:** text normalization steps 3–7 don't apply. The input must parse as a number: optional sign, digits, at most one decimal separator (`.`, or also `,` if `settings.quiz.decimalComma` is true), and no thousands separators. It is correct when `|input − accepted| ≤ tolerance` for some accepted value (default tolerance `0`). Text that doesn't parse as a number is wrong, never "close enough".

**Ambiguity rules.** Implementations MUST NOT use fuzzy or similarity matching in RTR 1.0. An answer is correct only if it equals an accepted variant after normalization. Authors list acceptable variants explicitly. Validators warn when two normalization settings make distinct accepted answers of *different* questions identical in a way that suggests a mistake (VALIDATION.md §5).

> Example: for German vocabulary, keep `ignoreDiacritics: false` and *don't* put `der`/`die`/`das` in `ignoreWords`. The article is part of the answer.

### 11.4 Learner override

After an auto-graded wrong answer, apps MAY offer "I was right". An override is recorded as such and is visible in statistics. Its effect on scheduling and XP is defined by the app and documented in [docs/06-spaced-repetition.md](../docs/06-spaced-repetition.md).

---

## 12. Quizzes and recall settings

### 12.1 `quizzes`

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | |
| `title` | string ≤ 120 | ✔ | |
| `kind` | `"practice"` \| `"assessment"` | | Default `"practice"`. An assessment has a pass mark and a limited number of attempts. |
| `select` | Selection | ✔ | Which questions it uses. |
| `timeLimitSeconds` | integer 10–14 400 | | Whole-quiz time limit (timed challenge). |
| `passPercent` | integer 0–100 | | Default 0 for practice and 70 for assessment. |
| `maxAttempts` | integer 1–100 | | Default unlimited for practice and 3 for assessment. |
| `unlock` | `{ day }` \| `{ task }` | | When the quiz becomes available. |

**Selection** has one of two forms:

- Fixed: `{ "questions": [id…] }`, always these questions. Their order is shuffled unless `"order": "fixed"` is given.
- Pool: `{ "tracks"?: [...], "tags"?: [...], "types"?: [...], "count": 1–500, "unlockedOnly"?: true }`, a random draw. The draw is seeded and the seed is stored, so a session can be reproduced.

### 12.2 Modes provided by the app

Daily Recite, Topic Practice, Random Challenge, Speed Round, Weak Questions, Perfect Score Challenge and Championship Challenge are **app modes**. They work on the roadmap's question bank without needing any definitions in the file. A roadmap influences them only through `settings.quiz` and the question metadata.

### 12.3 `settings.quiz`

| Field | Type | Default | Meaning |
|---|---|---|---|
| `dailyRecite.questionsPerDay` | 1–500 | `20` | Size of a Daily Recite session. |
| `dailyRecite.maxNewPerDay` | 0–200 | `10` | New cards introduced per day. |
| `dailyRecite.tracks` | array of track ids | all | Restricts the recite pool. |
| `spacedRepetition.preset` | `"gentle"` \| `"standard"` \| `"intensive"` | `"standard"` | Parameter preset ([docs/06](../docs/06-spaced-repetition.md)). |
| `spacedRepetition.maxIntervalDays` | 1–3650 | `180` | Upper bound on review intervals. |
| `normalization` | Normalization | §11.3 defaults | Default for all free-text answers. |
| `decimalComma` | boolean | `false` | Accept `,` as a decimal separator in numeric answers. |

A Daily Recite session is filled in this order: overdue cards (most overdue first), cards due today, then new cards up to `maxNewPerDay`. A `recite` completion (§8.3) counts answers from Daily Recite sessions on that logical day only.

---

## 13. Journal templates, achievements, notifications and scoring

### 13.1 `journalTemplates`

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | MUST NOT start with `rtr.`. That prefix is reserved for the app's built-in templates (`rtr.lab`, `rtr.project`, `rtr.reflection`, `rtr.note`). |
| `title` | string ≤ 80 | ✔ | |
| `kind` | `"lab"` \| `"project"` \| `"reflection"` \| `"note"` | ✔ | |
| `fields` | array of Field (1–30) | ✔ | |

**Field:** `{ key (id), label (≤ 60), type, required?, help?, options? }`. `type` is one of `text`, `longtext`, `code`, `list`, `choice` (requires `options`, 2–20), `checkbox`, `number`, `date` or `url`.

Every journal entry also has universal fields defined by the app: title, date, notes, attachments, completion status and write-up status. Templates add structured fields such as *objective*, *environment*, *tools*, *commands*, *findings* or *lessons learned*.

### 13.2 `achievements`

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | |
| `title` | string ≤ 80 | ✔ | |
| `description` | string ≤ 300 | ✔ | |
| `when` | Condition (§10.4) | ✔ | |
| `xp` | integer 0–1000 | | |
| `hidden` | boolean | | Hidden until unlocked. |

Apps also provide their own generic achievements. Roadmap achievements are added to those, never replace them.

### 13.3 `notifications` — suggestions only

| Field | Type | Req. | Meaning |
|---|---|---|---|
| `id` | id | ✔ | |
| `kind` | `"dailyMission"` \| `"studyReminder"` \| `"reciteReminder"` \| `"focusPrompt"` \| `"dailySummary"` \| `"deadline"` | ✔ | |
| `time` | `HH:mm` | ✔ (except `deadline`) | Local time. |
| `daysOfWeek` | array | | Default every day. |
| `message` | string ≤ 160 | | Template. Placeholders: `{day}`, `{totalDays}`, `{roadmapTitle}`, `{tasksRemaining}`, `{progressPercent}`, `{streak}`, `{nextTaskTitle}`. Anything else in braces is shown literally. |
| `routine` | routine id | | For `studyReminder`: only on days the routine occurs, and suppressed once it's done. |

Suggestions are shown during activation. **Nothing is scheduled until the user approves it.** Apps MUST apply their own caps: at most 8 suggestions are accepted, and the app's daily notification limit and quiet hours always win.

### 13.4 `settings.scoring`

Scoring makes XP configurable per roadmap. Apps MUST clamp every value to the hard limits in VALIDATION.md §6, so a file can't make XP meaningless.

| Field | Default | Meaning |
|---|---|---|
| `taskXp.perMinute` | `1` | XP per minute of `durationMinutes`. |
| `taskXp.min` / `taskXp.max` | `5` / `120` | Bounds for a single task's computed XP. |
| `typeMultipliers` | `{ "lab": 1.5, "project": 1.5, "assessment": 1.25 }` | Other types default to 1.0. |
| `priorityMultipliers` | `{ "required": 1.0, "recommended": 0.8, "optional": 0.5 }` | |
| `answerXp.correctReview` | `2` | Correct answer to a due or new card in Daily Recite. |
| `answerXp.correctPractice` | `1` | Correct answer in other modes (first attempt per card per day). |
| `answerXp.dailyCap` | `200` | Maximum answer XP per logical day. |
| `perfectQuizBonus` | `25` | 100 % on a quiz session of at least 10 questions, once per mode per day. |
| `dayCompleteBonus` | `20` | Once per completed day. |
| `focusXp.perMinutes` / `focusXp.xp` | `5` / `1` | 1 XP per 5 completed focus minutes. |
| `focusXp.minSessionMinutes` | `15` | Shorter sessions earn no focus XP. |
| `focusXp.dailyCapMinutes` | `240` | |
| `milestoneXp` | `200` | Default milestone XP. |
| `levelTitles` | `[]` | Optional names for levels 1…n, e.g. `["Initiate", "Apprentice", …]`. |

XP is motivation. It is **not** progress, performance or mastery, and apps MUST NOT derive those from XP.

---

## 14. Maintenance — `maintenance`

When the last day of the journey is closed, the enrollment enters **maintenance mode**. The journey is complete, but skills need upkeep.

| Field | Type | Meaning |
|---|---|---|
| `description` | RTR Text | Shown at the transition. |
| `routines` | array of Routine | Extra routines that only occur in maintenance. Their `schedule` uses `every`/`daysOfWeek`; `fromDay`/`toDay`/`days`/`exceptDays` are not allowed. |
| `dailyRecite` | `{ questionsPerDay?, maxNewPerDay? }` | Overrides for maintenance. |
| `durationDays` | integer 1–3650 or `null` | `null` (the default) means maintenance continues indefinitely. |

In maintenance, routines with `continueInMaintenance: true`, the maintenance routines and spaced repetition all keep running. Streaks continue. Roadmap completion stays at its final value.

---

## 15. Feature negotiation, extensions and safety

### 15.1 `features`

```json
"features": { "required": ["rtr.fragments"], "optional": ["x-example.audio-questions"] }
```

- `required`: if the app doesn't support a listed feature, it MUST refuse the import and name the feature. Authors SHOULD use this sparingly.
- `optional`: the app imports the roadmap and lists unsupported optional features in the import preview.

RTR 1.0 defines a single feature identifier, `rtr.fragments`. Third-party identifiers MUST start with `x-`.

### 15.2 Extension members

Any object MAY carry `x-*` members. Apps MUST preserve them on export, MUST ignore them for behaviour unless they explicitly support them, and MUST NOT let them change validation results.

### 15.3 Safety rules (normative)

An RTR file is untrusted input. Apps MUST:

1. Never execute, evaluate or interpret any string as code, a script, a regular expression, a shell command or a template language beyond the placeholders in §13.3.
2. Accept only `http` and `https` URLs. Reject `javascript:`, `intent:`, `file:`, `content:`, `data:` and others. Never open URLs automatically.
3. Never let a roadmap select applications to block, start focus enforcement, change system settings, request permissions or schedule notifications without the user's explicit approval.
4. Enforce the size and count limits in §17 before fully parsing.
5. Render RTR Text with the restricted renderer (§2.1), with no WebView and no remote loading.
6. Neutralize Unicode bidirectional control characters in titles and ids when displaying them.

---

## 16. Execution semantics (normative)

### 16.1 Logical day

The **logical date** of an instant is the local calendar date of `instant − dayStartsAt` in the enrollment's time zone. With `dayStartsAt = 04:00`, 2027-03-01 02:30 belongs to logical date 2027-02-28.

Every recorded action stores its logical date at the time it happened. Later time-zone changes never rewrite history.

### 16.2 Current roadmap day

- **Calendar mode:** `currentDay = (logicalToday − startDate) − pausedDays + 1`, where `pausedDays` counts paused logical dates before today. If the result is greater than `durationDays`, the journey is in maintenance. If it's less than 1, the journey hasn't started yet.
- **Sequential mode:** `currentDay` is stored. It advances by one when the current day closes, up to `maxDaysPerCalendarDay` advances per logical date. While paused, it doesn't change.

### 16.3 Daily mission

The mission for a logical date contains, in this order:

1. tasks carried forward to this date (§6.4);
2. the tasks of the current day, in file order;
3. routine occurrences for the current day, in file order;
4. on `buffer` days only, backlog tasks up to the day's free capacity (`dailyMinutes` minus the minutes already planned).

### 16.4 Task states

`scheduled → locked | available → in_progress → completed`, plus `skipped`, `carried` and `missed`.

- A task is **locked** while any `dependsOn` task isn't completed.
- **Skipped** is an explicit learner decision. Skipped tasks are never carried and earn no XP.
- At closing, every unfinished task becomes **carried**, **backlog** or **missed** according to §6.4.
- A **completed** task MAY be reopened by the learner on the same logical date. The app MUST then reverse any XP the completion awarded (§13.4).

### 16.5 Day closing and catch-up

Closing MUST be deterministic and idempotent. If the app isn't opened for several days, it closes each missed logical date in order when it next runs. The result MUST be exactly what daily processing would have produced. The engine never depends on background work running at midnight.

### 16.6 Activation and joining mid-way

A learner MAY activate a roadmap at day *k > 1*, for example when they already started on paper. Days `1 … k−1` are recorded as **before enrollment**. They are never counted as missed, and their tasks earn no XP. The learner MAY mark them as previously done, which counts toward progress only. Questions unlocked by those days enter the pool as new cards.

---

## 17. Limits

Importers MUST reject files that exceed these limits, with a message naming the limit. Limits apply after merging fragments, except where they refer to a single file.

| Item | Limit |
|---|---|
| Single file size | 20 MiB |
| JSON nesting depth | 32 |
| Any string | 20 000 characters (shorter limits per field above) |
| `durationDays` | 3 650 |
| Tasks per day | 50 |
| Tasks + routines | 20 000 |
| Questions | 50 000 |
| Resources | 10 000 |
| Tracks / phases | 100 / 100 |
| Milestones / achievements / deadlines | 500 each |
| Journal templates | 50 |
| Fragments | 50 |

---

## Appendix A — Minimal valid roadmap

```json
{
  "rtr": "1.0",
  "kind": "roadmap",
  "roadmap": {
    "id": "org.example.hello",
    "version": "1.0.0",
    "title": "Hello RTR",
    "authors": [{ "name": "Example Author" }],
    "language": "en",
    "subject": "demo",
    "durationDays": 2,
    "createdAt": "2026-11-28"
  },
  "days": [
    { "day": 1, "tasks": [{ "id": "d1-read", "title": "Read the intro", "type": "reading", "durationMinutes": 20 }] },
    { "day": 2, "tasks": [{ "id": "d2-practice", "title": "Practice", "type": "practice", "durationMinutes": 30, "dependsOn": ["d1-read"] }] }
  ]
}
```

More complete examples are in [examples/](examples/).
