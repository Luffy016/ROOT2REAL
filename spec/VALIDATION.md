# RTR 1.0 — Validation Rules

**Status:** Proposed (Phase 0). Error codes are stable once RTR 1.0 is frozen: codes are never reused for a different meaning.

Validation turns an untrusted file into either a **valid roadmap** or a list of **findings** a person can act on. The JSON Schema ([schema/rtr-1.0.schema.json](schema/rtr-1.0.schema.json)) covers structure only. This document defines the complete rule set, including the rules the schema can't express.

---

## 1. Pipeline

Each stage runs only if the previous stage produced no errors. Findings within a stage are collected, not stopped at the first one, so an author sees everything at once.

| Stage | What it checks | Codes |
|---|---|---|
| 1. Input | size, encoding, JSON syntax, depth, string length, duplicate members | `RTR-E1xx` |
| 2. Structure | `rtr` version, `kind`, required members, types, enums, ranges, patterns, unknown members | `RTR-E2xx`, `RTR-W2xx` |
| 3. Package | fragments belong together and are complete | `RTR-E30x` |
| 4. Semantics | ids, references, schedule, dependencies, questions, conditions, text, features | `RTR-E31x`–`E39x`, `RTR-W3xx`, `RTR-I3xx` |

Stages 1–2 run on **each file** separately. Stages 3–4 run on the **merged** roadmap.

## 2. Findings

```text
Finding {
  code      "RTR-E323"
  severity  error | warning | info
  file      "cyber-186.part2.rtr-part.json"   (which file of a package)
  path      "/days/41/tasks/0/dependsOn/0"     (RFC 6901 JSON Pointer into that file)
  line, column                                 (when known)
  message   plain-language explanation that names the item by title, not just its path
  hint      what to change, if there is an obvious fix
}
```

- **error**: import is refused.
- **warning**: import is allowed. The preview lists warnings and the user confirms.
- **info**: shown in the preview's details, no confirmation needed.

Messages MUST name the human-visible item. For example: *"Day 42, task 'TCP flags' depends on 'UDP basics', which is scheduled on day 45. A task can only depend on tasks from the same or an earlier day."* A message that only says *"invalid value at /days/41/tasks/0/dependsOn/0"* isn't acceptable.

## 3. Rule catalogue

### 3.1 Input (stage 1)

| Code | Rule |
|---|---|
| E101 | File larger than 20 MiB. Checked **before** reading the content. |
| E102 | Not valid UTF-8. |
| E103 | Not valid JSON. Report line and column. |
| E104 | Nesting deeper than 32 levels. |
| E105 | A string longer than 20 000 characters. |
| E106 | The same member name appears twice in one object. JSON parsers disagree on which value wins, so it's refused. |
| E107 | The top level isn't an object. |

### 3.2 Structure (stage 2)

| Code | Rule |
|---|---|
| E201 | `rtr` missing or not `MAJOR.MINOR`. |
| E202 | Unsupported major version: the message tells the user which app version supports it. |
| W203 | Newer minor version than the app supports. Validation continues in **lenient mode** (§7). |
| E204 | Unknown member (strict mode). Suggest the closest known name, e.g. *"`durationMinute` — did you mean `durationMinutes`?"*. Members starting with `x-` are always allowed. |
| E205 | Required member missing. |
| E206 | Wrong type. |
| E207 | Value not in the allowed set. |
| E208 | Number out of range, or string too long/short. |
| E209 | Format mismatch (id, roadmap id, version, date, time, URL, color, language tag, time zone). |
| E210 | Too many or too few items in an array. |
| E211 | `kind`-specific structure violated (e.g. a fragment containing `settings`). |

### 3.3 Package (stage 3)

| Code | Rule |
|---|---|
| E301 | Fragment's `fragmentOf` doesn't match the main file's `roadmap.id`/`version`. |
| E302 | `package.parts` is N but a different number of fragments was provided. The message lists the missing indexes. |
| E303 | Two fragments share a `part.index`, or an index is outside `1…N`. |
| E304 | Fragments given without a main file, or more than one main file. |

### 3.4 Identity and references (stage 4)

| Code | Rule |
|---|---|
| E310 | Duplicate id within a namespace. Namespaces: tasks **and** routines (shared), questions, resources, tracks, phases, projects, milestones, deadlines, quizzes, journal templates, achievements, notifications, maintenance routines (shared with tasks/routines). Within one task: checklist item ids. Within one question: option ids. |
| E311 | Duplicate `day` number. |
| E312 | Reference to an unknown item. Covers track, resource, project, quiz, question, task, routine, journal template, and condition targets. |
| E313 | Reference to an unknown built-in template (`rtr.*` other than `rtr.lab`, `rtr.project`, `rtr.reflection`, `rtr.note`). |
| E314 | A `renamedFrom` id is also used as a current id, or two tasks claim the same former id. |

### 3.5 Schedule (stage 4)

| Code | Rule |
|---|---|
| E320 | A day number, or a day referenced anywhere, is greater than `durationDays`. |
| E321 | `fromDay > toDay` (phases, routines) or `startDay > dueDay` (projects). |
| E322 | Phases overlap. |
| E323 | A task depends on a task scheduled on a **later** day. |
| E324 | Dependency cycle. The message lists the cycle, e.g. *A → B → C → A*. |
| E325 | A task depends on a routine. Routines occur many times, so the dependency would be ambiguous. |
| E326 | A `rest` day contains a `required` or `recommended` task. |
| E327 | The merged roadmap contains no tasks and no routines. |
| E328 | Completion `minMinutes` greater than the task's `durationMinutes` × 4 (probable unit mistake). |
| W330 | A day's required minutes exceed `settings.profile.dailyMinutes` by more than 25 %. Listed per day. |
| W331 | A routine never occurs (e.g. `daysOfWeek` excludes every day, or `exceptDays` covers its whole range). |
| W332 | `daysOfWeek` is used in `sequential` mode. Allowed, but occurrences then depend on the real weekday each day starts on. |
| W333 | A deadline `day` is beyond `durationDays`, or a deadline `date` is before `createdAt`. |
| I334 | Number of days with no tasks and no routine occurrences. |

### 3.6 Questions and quizzes (stage 4)

| Code | Rule |
|---|---|
| E340 | Cloze: a `{{blank}}` in the prompt has no entry in `blanks`, or an entry has no placeholder. |
| E341 | MCQ: a `correct` id isn't among `options`. |
| E342 | `match: "numeric"` but an accepted value isn't a number per §5.2. |
| E343 | An accepted answer becomes empty after normalization. |
| E344 | `match` with duplicate `left` or `right` values, or a distractor equal to a `right` value; `order` with duplicate items. Duplicates make grading ambiguous. |
| W345 | Normalization changes an accepted answer's meaning (§5.1), e.g. `ignorePunctuation` turns `C++` into `C`. |
| W346 | Two accepted answers of the same blank or question are identical after normalization (redundant). |
| W347 | More than half the question bank has no `unlock`, so learners may be asked about material they haven't met yet. |
| W348 | A pool quiz can never be filled: `count` exceeds the number of matching questions. |
| W349 | Two different questions have identical prompts after normalization but different answers. |
| I350 | MCQ where every option is correct. |

### 3.7 Conditions and scoring (stage 4)

| Code | Rule |
|---|---|
| E360 | Condition nesting deeper than 3. |
| E361 | A metric filter that doesn't apply to the metric (§4). |
| E362 | A condition that can never hold, e.g. `dayReached` greater than `durationDays + 1`. |
| E363 | `scoring.taskXp.min` greater than `scoring.taskXp.max`. |

### 3.8 Notifications, text and features (stage 4)

| Code | Rule |
|---|---|
| W370 | More than 8 notification suggestions. Only the first 8 are offered. |
| W371 | A notification message contains an unknown `{placeholder}`, which will be shown literally. |
| W380 | RTR Text contains HTML tags, which will be shown literally. |
| W381 | A link inside RTR Text uses a scheme other than `http`/`https`. The link is disabled. URL *fields* with other schemes are errors (E209). |
| W382 | Unicode bidirectional control characters found in titles or ids. They will be neutralized when displayed. |
| E390 | A `features.required` entry isn't supported. The message names the feature. |
| W391 | A `features.optional` entry isn't supported. |
| I392 | The file contains `x-` extension members. They're listed and preserved, but not used. |

## 4. Metric filters

| Metric | `track` filter | `taskType` filter |
|---|---|---|
| `tasksCompleted` | ✔ | ✔ |
| `labsCompleted` | ✔ | — |
| `projectsCompleted` | ✔ | — |
| `daysCompleted` | — | — |
| `streakDays` | — | — |
| `studyMinutes` | ✔ | ✔ |
| `focusMinutes` | — | — |
| `correctAnswers` | ✔ | — |
| `perfectQuizzes` | — | — |
| `cardsMastered` | ✔ | — |

A filter marked "—" is error E361.

## 5. Answer rules and ambiguity checks

### 5.1 Meaning-changing normalization (W345)

For every accepted answer, the validator applies the effective normalization and warns when:

- `ignorePunctuation` removes characters from an answer that is mostly symbols, or that contains `+`, `#`, `-` or `.` between alphanumerics (`C++`, `C#`, `TCP/IP`, `3.5`, `-5`);
- `ignoreDiacritics` maps two different accepted answers *of different questions in the same track* onto each other (e.g. `schon`/`schön`);
- `ignoreWords` removes the whole answer, or removes a word that also appears as a **distinct** accepted answer elsewhere in the same question.

### 5.2 Numeric answers

Numeric parsing is separate from text normalization. Steps 3–7 of RTR-SPEC §11.3 don't apply, so `ignorePunctuation` can never turn `3.5` into `35`.

Grammar: `^[+-]?[0-9]+([.][0-9]+)?$`, plus `,` as the decimal separator when `settings.quiz.decimalComma` is true. Leading zeros are allowed (`022` = 22). Exponents, thousands separators, units and fractions aren't accepted in 1.0. Authors write units in the prompt ("in seconds").

### 5.3 No fuzzy matching

Validators and apps implementing RTR 1.0 MUST NOT accept near-misses (edit distance, phonetic or similarity matching). If an author wants `colour` and `color` to be accepted, they list both.

## 6. Runtime hard limits (applied by apps, not by the validator)

Apps clamp roadmap-provided scoring values to these bounds, even if a future spec version allowed more:

| Item | Bound |
|---|---|
| XP for a single task completion | 0–1 000 |
| XP for a single milestone | 0–2 000 |
| XP for a single achievement | 0–1 000 |
| Any multiplier | 0–3 |
| Answer XP per logical day | ≤ 1 000 |
| Focus XP minutes per logical day | ≤ 1 440 |
| Total XP from all sources per logical day | ≤ 5 000 |

Clamped values are reported as info `I393` in the import preview.

## 7. Unsupported features and lenient mode

When a file's minor version is newer than the app supports (W203):

| Situation | Behaviour |
|---|---|
| Unknown member | Warning (instead of E204). Ignored but preserved on export. |
| Unknown task `type` | Treated as `other`. |
| Unknown day `type` | Treated as `study`. |
| Unknown completion `mode` | Treated as `manual`, with a note on the task. |
| Unknown question `type` | Question excluded from the pool. Listed in the preview. |
| Unknown notification `kind` | Suggestion not offered. |
| Unknown resource `type` | Treated as `other`. |
| Unknown condition member or metric | The milestone or achievement is marked *"requires a newer app"* and never fires. |

Errors from stages 1, 3 and 4 still apply in lenient mode.

## 8. Repair report (for external AI tools and authors)

The import error screen offers **Copy report**. It produces plain text that can be pasted into any AI tool or issue tracker. It contains no personal data, only facts about the file:

```text
RTR validation report
File: cyber-186.rtr.json (+2 fragments) · rtr 1.0 · roadmap io.github.example.cyber-186 1.0.0
Result: 2 errors, 1 warning

ERRORS
1. RTR-E323  cyber-186.part2.rtr-part.json  /days/41/tasks/0/dependsOn/0
   Day 42, task "TCP flags" (d042-net-tcp-flags) depends on "UDP basics" (d045-net-udp), scheduled on day 45.
   A task can only depend on tasks from the same or an earlier day.
2. RTR-E204  cyber-186.rtr.json  /routines/2/durationMinute
   Unknown member "durationMinute". Did you mean "durationMinutes"?

WARNINGS
1. RTR-W345  cyber-186.part3.rtr-part.json  /questions/88/answer/accepted/0
   With ignorePunctuation, the answer "C++" becomes "C".

Fix only the listed items. Keep every id unchanged. Return the corrected objects as RTR 1.0 JSON.
```

## 9. Conformance suite

`spec/conformance/` (created in Phase 2) holds:

- `valid/*.json`: files that MUST pass.
- `invalid/*.json`: files that MUST fail, each listed in `manifest.json` with the expected codes.

CI runs the suite twice: once against the JSON Schema (stages 1–2 only, using a standard validator), and once against the app's Kotlin validator (all stages). The two MUST agree on every stage-2 result. This keeps the published schema and the app from drifting apart.
