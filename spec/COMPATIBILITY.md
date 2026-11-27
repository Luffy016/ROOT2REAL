# RTR — Version Compatibility

**Status:** Proposed (Phase 0).

RTR has **two independent version numbers**:

| | Field | Example | Who changes it | What it protects |
|---|---|---|---|---|
| Spec version | `rtr` | `"1.0"` | The RTR project | The *format*: which members exist and what they mean. |
| Content version | `roadmap.version` | `"1.4.2"` | The roadmap author | The *journey*: which days, tasks and questions exist. |

---

## 1. Spec versions (`rtr`)

### 1.1 Rules

- **Minor versions** (1.0 → 1.1) only **add**: optional members, enum values (with a documented fallback, VALIDATION.md §7), question types, condition metrics, feature identifiers. A valid 1.0 file is always a valid 1.1 file with identical meaning.
- **Major versions** (1.x → 2.0) may remove or change meaning. They come with a published migration guide and, where possible, an automatic converter in `rtr-cli`.
- Meaning is never changed in a minor version. A default value is never changed in a minor version.

### 1.2 What an app does with a file

| File's `rtr` vs. app support | Result |
|---|---|
| Same major, same or lower minor | Strict validation. Full support. |
| Same major, higher minor | Lenient validation (VALIDATION.md §7). Import allowed with warnings that name what is unsupported. |
| Different major | Refused (E202) with a message naming the app version that supports it. |

### 1.3 Export

Apps export a roadmap with the same `rtr` version it was imported with, merging fragments into a single file. Unknown members from newer minors and `x-` members are preserved. Apps never silently upgrade a file's `rtr` version.

### 1.4 Deprecation

A member may be marked *deprecated* in a minor version. It keeps working until the next major version. Validators report deprecated members as warnings.

---

## 2. Roadmap identity

- `roadmap.id` is the roadmap's permanent identity. Authors MUST NOT reuse an id for a different journey.
- An imported file whose `roadmap.id` matches an existing local roadmap starts the **update** flow ([docs/05-engine-flows.md](../docs/05-engine-flows.md) §4).
- Ids are chosen by authors, so two unrelated authors could pick the same one. The update preview always shows title, author and a diff summary. The user can choose **"Import as a separate roadmap"**, which gives the copy a new local identity without changing the file.

## 3. Content versions (`roadmap.version`)

Authors use Semantic Versioning to signal the scale of change to learners:

| Change | Example | Bump |
|---|---|---|
| Typos, clarified instructions, added resources, new questions | 1.2.0 → 1.2.1 or 1.3.0 | patch / minor |
| New days, new tasks, re-ordered tasks, changed durations | 1.2.0 → 1.3.0 | minor |
| Restructured schedule, removed tracks, changed policies | 1.2.0 → 2.0.0 | major |

The app treats the version as a **label**. It never decides behaviour from the number. Every update is diffed item by item (§5), so a mislabelled version can't destroy progress.

| Situation | App behaviour |
|---|---|
| Higher version | Normal update flow. |
| Lower version | Allowed after an explicit "older version" warning. |
| Same version, identical content | "Already imported". Nothing to do. |
| Same version, different content | Warning: *"content changed without a version bump"*. Then the normal update flow. |

Content identity uses a canonical hash. The merged roadmap is serialized with sorted member names, no insignificant whitespace, and `x-` members excluded, then hashed with SHA-256.

## 4. Stable ids and renames

Progress is attached to ids, not positions. An author who moves a task from day 12 to day 14, keeping its id, moves the learner's progress with it.

To rename an id, the author lists the old id in `renamedFrom`:

```json
{ "id": "d014-linux-find-grep", "renamedFrom": ["d012-linux-grep"], "title": "grep and find", … }
```

The app transfers progress from `d012-linux-grep` to `d014-linux-find-grep`, then applies the rules in §5 to decide whether the transferred completion still stands. `renamedFrom` is supported for tasks in 1.0. Questions, milestones and projects get it in a later minor version.

## 5. Classifying changes between versions

For each item present in both versions (same id, or linked by `renamedFrom`), the app compares fields:

### 5.1 Tasks

| Significant change | Minor change |
|---|---|
| `type`, `completion` (mode or requirements), `instructions` (normalized text differs by more than whitespace/punctuation), `title` (normalized text differs) | `durationMinutes`, `priority`, `resources`, `tags`, `track`, `focus`, `deadline`, moving to another day, `xp` |

### 5.2 Questions

| Significant change | Minor change |
|---|---|
| `type`, or `answer` changes such that **a previously correct answer is no longer accepted** (accepted list shrank, correct option changed, pairs/order changed) | `prompt` wording, `explanation`, `tags`, `difficulty`, `unlock`, adding accepted answers |

### 5.3 Other items

Milestones (`when` changed = significant), projects (`deliverables` changed = significant), routines (schedule changes are minor; `completion` changes are significant for *future* occurrences only).

## 6. Progress preservation rules

These rules are normative for RTR apps:

1. **Nothing is deleted on update.** Progress for removed items is archived and still appears in history and statistics, marked *"from an earlier version"*.
2. **Unchanged or minor-changed items** keep their state (completed stays completed, carried stays carried).
3. **Significantly changed completed tasks** are **not** silently kept as completed. The migration preview lists them, and the user chooses per task (or for all): *keep as completed* or *reopen*. Neither option removes XP already earned, and re-completing a reopened task earns no new XP (XP is once per task id).
4. **Significantly changed questions** keep their history. Their card is scheduled for review on the next Daily Recite, and mastery drops to at most *Learning* until it's re-demonstrated.
5. **Past days are history.** In calendar mode, days before today keep their recorded results even if the new version changed their tasks. New tasks added to past days don't appear as missed. The preview offers to put them in the backlog.
6. **User overrides survive.** Settings the user overrode at activation (start date, daily minutes, policies, notification choices) stay unless the user resets them in the preview.
7. **Every update is reversible.** The previous version stays stored, and applying an update records a migration entry. The user can roll back to the previous version, which re-applies §6 in reverse.
8. **Preview before commit.** The update runs as a dry run first. The preview shows counts and a list of added, removed, changed-significant and changed-minor items, plus the effect on today's mission. Nothing changes until the user confirms.
