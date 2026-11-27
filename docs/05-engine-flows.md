# ROOT//TO//REAL — Engine Flows

**Version:** 0.1 (Phase 0 draft) · Related: [RTR spec §16](../spec/RTR-SPEC.md) · [03 Architecture](03-architecture.md) · [04 Database](04-database.md)

---

## 1. Roadmap import

```mermaid
flowchart TD
    A["User picks one or more files (system picker)"] --> B["Stage 1 per file: size check before reading, UTF-8, JSON syntax, depth, string length, duplicate members"]
    B -->|errors| ERR["Findings screen: plain-language list, Copy report"]
    B --> C["Stage 2 per file: rtr version, kind, structure. Strict or lenient mode"]
    C -->|errors| ERR
    C --> D["Stage 3: assemble package, main file + fragments, completeness, merge"]
    D -->|errors| ERR
    D --> E["Stage 4: ids, references, schedule, dependency cycles, questions, conditions, text, features"]
    E -->|errors| ERR
    E --> F["Decode to RoadmapDefinition, compute hashes"]
    F --> G{"roadmap.id already stored?"}
    G -->|yes| UPD["Update flow, section 4"]
    G -->|no| H["Preview: summary, tracks, phases, calendar projection, minutes per day, warnings, unsupported features"]
    H -->|cancel| X["Nothing stored"]
    H -->|confirm| I["Copy source files to private storage, then one transaction: insert version and definition rows"]
    I --> J["Roadmap stored, inactive"]
    J --> K{"Activate now?"}
    K -->|yes| ACT["Activation flow, section 6"]
    K -->|later| L["Listed under Roadmap"]
```

- The heavy stages run on a background dispatcher with progress (stage and percent) and cancellation.
- If the transaction fails, the copied source files are deleted. There is never a half-imported roadmap.

## 2. Task lifecycle

```mermaid
stateDiagram-v2
    state "In progress" as InProgress
    state "Needs review" as NeedsReview
    state "Before enrollment" as BeforeEnrollment

    [*] --> Scheduled
    [*] --> BeforeEnrollment : joined after this day
    Scheduled --> Locked : day current, dependencies open
    Scheduled --> Available : day current
    Locked --> Available : dependencies completed
    Available --> InProgress : start or timer
    Available --> Completed : complete
    InProgress --> Completed : criteria met
    Available --> Skipped : skip
    InProgress --> Skipped : skip
    Available --> Carried : day closes, within caps
    InProgress --> Carried : day closes, within caps
    Locked --> Carried : day closes, within caps
    Carried --> Completed : complete on a later day
    Carried --> Skipped : skip
    Carried --> Backlog : expired
    Available --> Backlog : day closes, over caps
    Available --> Missed : day closes, no carry, no backlog
    Backlog --> Completed : done from backlog
    Backlog --> Skipped : skip
    Completed --> Available : reopened same day
    Completed --> NeedsReview : roadmap update changed it
    NeedsReview --> Completed : keep
    NeedsReview --> Available : reopen
    BeforeEnrollment --> Completed : marked done earlier, no XP
    Completed --> [*]
    Skipped --> [*]
    Missed --> [*]
```

| State | Stored? | Meaning |
|---|---|---|
| Scheduled | derived (no row) | Future day. Visible in Roadmap, not in Today. |
| Locked | derived | Day is current but a dependency isn't completed. The UI shows what unlocks it. |
| Available | row created on first touch or at closing | Can be started or completed. |
| In progress | row | Timer running or checklist partially checked. |
| Completed | row | Completion criteria met. XP awarded once (source key `task:<enrollment>:<instance>`). |
| Skipped | row | Explicit decision with an optional reason. Not carried, no XP. Counts as not completed for the day rule. |
| Carried | row (`carry_count` > 0, `assigned_date` moved) | Behaves like Available on its new date, marked "from day N". |
| Backlog | row | Out of the daily mission. Pulled on buffer days or by the learner. |
| Missed | row | Terminal. Only when the policy allows neither carry nor backlog. |
| Needs review | row (`needs_review` = 1) | A completed task whose definition changed significantly in an update. Waiting for the learner's decision. |
| Before enrollment | row created at activation, or derived | Days before the join day. Never counted as missed. |

Every transition appends a `task_event` row with its cause (user / closing / migration / system).

## 3. Day closing and catch-up

Closing runs whenever the app has a chance to run: app start or resume, the day-start alarm, a widget update, a notification action, or the daily `MaintenanceWorker`. Because closing is idempotent, running it more often than needed is harmless.

```mermaid
flowchart TD
    S["Trigger: app start, resume, day-start alarm, widget update, MaintenanceWorker"] --> T["Compute logical today (zone, day start)"]
    T --> Q{"Any unclosed logical date before today?"}
    Q -->|no| M["Build today's mission"]
    Q -->|yes| D["Take the oldest unclosed date d"]
    D --> P{"Paused on d?"}
    P -->|yes| RP["Day record: paused. Streak frozen"]
    P -->|no| RD["Resolve roadmap day for d"]
    RD --> U["Collect unfinished instances assigned to d"]
    U --> CF["Carry-forward algorithm: carry within caps, else backlog, else missed"]
    CF --> DR["Day record: status, required done and total, studied minutes, score"]
    DR --> SX["Scoring: day-complete bonus if complete, streak and freeze update"]
    SX --> SEQ{"Sequential mode and day closed?"}
    SEQ -->|yes| ADV["Advance current day"]
    SEQ -->|no| N
    ADV --> N["Commit transaction, set last_closed_date = d"]
    RP --> N
    N --> MT{"Last roadmap day just closed?"}
    MT -->|yes| MM["Enter maintenance, completion summary"]
    MT -->|no| Q
    MM --> Q
```

Each date is closed in **its own transaction**, so an interruption leaves a consistent state and the next run continues from the next date.

### 3.1 Carry-forward algorithm (deterministic)

```text
input:  unfinished instances U of date d, policy P, the mission already planned for d+1
1. candidates := U filtered by P.carryForward
                 ("none" → ∅, "required" → priority = required, "all" → U)
2. expired    := candidates with (carry_count + 1) > P.carryExpiresAfterDays
3. ordered    := (candidates − expired) sorted by
                 priority (required, recommended, optional), origin_day ascending, file order
4. for t in ordered:
       if carriedCount < P.maxCarriedTasks and carriedMinutes + t.duration ≤ P.maxCarriedMinutes:
           carry t to d+1 (assigned_date = d+1, carry_count += 1)
       else overflow += t
5. rest := (U − candidates) ∪ expired ∪ overflow
6. for t in rest: if P.backlog then state = backlog else state = missed
   (optional tasks that aren't carried are dropped silently: state = missed, not shown as failure)
```

In sequential mode, step 1 runs when the learner closes the day. The next roadmap day starts on the next logical date, or immediately if `maxDaysPerCalendarDay` allows it.

## 4. Roadmap update (versioning)

```mermaid
flowchart TD
    A["Import a file whose roadmap.id already exists"] --> B["Full validation of the new version"]
    B -->|errors| X["Findings screen"]
    B --> C{"Same content hash as a stored version?"}
    C -->|yes| Y["Already imported"]
    C -->|no| D["Diff old vs new per item: added, removed, changed significant, changed minor, renamed"]
    D --> E["Dry-run migration in memory against current progress"]
    E --> F["Preview: counts, item lists, effect on today, past-day additions, decisions needed"]
    F -->|cancel| Z["Nothing changed"]
    F --> G{"Completed tasks changed significantly?"}
    G -->|yes| H["Learner decides per task or for all: keep completed or reopen"]
    G -->|no| I["Confirm update"]
    H --> I
    I --> J["Back up database"]
    J --> K["One transaction: store version, switch enrollment, apply plan, archive removed-item progress, write migration record"]
    K --> L["Re-run day closing, mission, notifications, widget"]
    L --> R["Rollback available from the roadmap's version history"]
```

Plan rules (COMPATIBILITY.md §6), as applied by `MigrationPlanner`, a pure function in `:engine:schedule`:

| Item change | Effect on progress |
|---|---|
| Added task, future day | Appears when its day comes. |
| Added task, past day (calendar mode) | Not marked missed. The preview offers "add to backlog" (default off). |
| Removed task | Progress archived (still in history and statistics, marked "earlier version"). Leaves today's mission. |
| Minor change | State kept. |
| Significant change, not completed | State kept (available stays available, carried stays carried). |
| Significant change, completed | Learner decision: keep (state completed, `needs_review` cleared) or reopen (state available). XP untouched either way. |
| Renamed via `renamedFrom` | Progress row re-keyed in the same transaction, then the rules above. |
| Question answer changed significantly | Card due on next recite. Mastery capped at Learning until re-demonstrated. |
| Routine schedule changed | Past occurrences untouched. Future occurrences follow the new schedule. |
| Settings changed | Applied unless the learner overrode that setting at activation. |

## 5. Quiz lifecycle

### 5.1 Session

```mermaid
stateDiagram-v2
    state "Building" as Building
    state "Presenting card" as Presenting
    state "Showing feedback" as Feedback
    state "Summary" as Summary
    [*] --> Building : start mode or quiz
    Building --> Presenting : cards selected with stored seed
    Building --> Summary : nothing due or unlocked
    Presenting --> Feedback : answer submitted or time up
    Feedback --> Presenting : next card
    Feedback --> Summary : target reached or time limit reached
    Presenting --> Summary : learner ends session
    Summary --> [*]
```

A session is persisted from the start (`quiz_session` row with seed). After process death, the app restores the remaining queue from the seed and the attempts already stored.

### 5.2 Answering a card

```mermaid
flowchart TD
    A["Card shown, response timer starts"] --> B["Learner responds"]
    B --> C{"Self-graded flashcard?"}
    C -->|yes| SG["Learner picks Again, Hard, Good or Easy after seeing the model answer"]
    C -->|no| EV["Evaluator: normalize and compare exactly"]
    EV --> FB["Feedback: result, canonical answer, explanation"]
    SG --> TX
    FB --> TX["Transaction: insert attempt, update card state, XP award if eligible"]
    TX --> OV{"Wrong, and learner taps I was right?"}
    OV -->|yes| OVR["Insert answer_override, recompute this card state"]
    OV -->|no| RQ
    OVR --> RQ{"Still wrong, in Daily Recite?"}
    RQ -->|yes| RL["Re-queue card later in this session (relearning step)"]
    RQ -->|no| NX["Next card"]
    RL --> NX
```

- The attempt is stored **immediately** on answering, so a crash never loses an answer.
- The override is a separate append-only row (`answer_override`), so attempts stay immutable. Card state is recomputed for that card from its attempts and overrides. Overridden answers earn no XP (07 §2).
- A `recite`-mode task completes when the day's Daily Recite answers reach its `count`, or when no further cards are available (RTR §8.3).

## 6. Activation

```mermaid
flowchart TD
    A["Stored roadmap, Activate"] --> B["Where are you? Start on day 1 or I'm already on day k"]
    B --> C["Start date (default: today, or today minus k-1)"]
    C --> D["Time zone: follow device or fixed. Day starts at (default 04:00)"]
    D --> E["Daily minutes, schedule mode, missed-day policy: prefilled from the roadmap, editable"]
    E --> F["Notification suggestions: each one approve, edit or decline"]
    F --> G["Summary and confirm"]
    G --> H["Transaction: create enrollment, mark days before k as before-enrollment, store schedules"]
    H --> I["Run day closing, open Today"]
```

v1.0 allows one active enrollment (decision D4). Activating another roadmap first asks to pause or finish the current one.
