# ROOT//TO//REAL — Championship and Scoring Design

**Version:** 0.1 (Phase 0 draft) · Related: [RTR spec §13.4](../spec/RTR-SPEC.md) · [VALIDATION.md §6](../spec/VALIDATION.md) · [06 Spaced repetition](06-spaced-repetition.md)

---

## 1. Four measures that are never mixed

| Measure | Question it answers | Source | Shown as | Never used for |
|---|---|---|---|---|
| **XP** | "How much effort have I put in?" | XP ledger | XP total, level, XP today | Completion, competence |
| **Progress** | "How far through the roadmap am I?" | Task progress vs. required tasks | % complete, day N / total, tasks done | Rewards, competence |
| **Performance** | "How well did I execute and answer?" | Day records, attempts, assessments, focus sessions | Daily/weekly/monthly score, accuracy, on-time rate | Mastery claims |
| **Mastery** | "What do I reliably remember?" | Card states ([06 §5](06-spaced-repetition.md)) | Mastery distribution with coverage | Anything else |

The UI uses distinct vocabulary and visual treatment for each. No screen adds, averages or converts them into one another (PRG-03). Level comes from XP only. Roadmap completion comes from progress only.

## 2. XP rules

All values below are defaults. Roadmaps adjust them via `settings.scoring`, clamped to [VALIDATION.md §6](../spec/VALIDATION.md).

| Source | Amount | Source key (UNIQUE) | Eligibility |
|---|---|---|---|
| Task completed | `clamp(round(duration × perMinute), min, max) × typeMult × priorityMult`, or the task's `xp` override; ≤ 1 000 | `task:<enr>:<instance>:<n>` | Only if the task's current net XP is 0 (§2.1). Not for before-enrollment tasks. |
| Correct answer, Daily Recite (due or new card) | `answerXp.correctReview` (2) | `ans:<attemptId>` | Not overridden. Counts toward the daily cap. |
| Correct answer, other modes | `answerXp.correctPractice` (1) | `ans:<attemptId>` | First correct attempt on that card that logical day. Not overridden. Daily cap. |
| Perfect quiz | `perfectQuizBonus` (25) | `perfect:<enr>:<mode>:<date>` | ≥ 10 questions, 100 % correct, no overrides. Once per mode per day. |
| Assessment passed | `perfectQuizBonus` × 2 | `assess:<enr>:<quiz>` | First pass only. |
| Day completed | `dayCompleteBonus` (20) | `day:<enr>:<date>` | Day status *complete* (not rest, not freeze). |
| Focus session completed | `floor(minutes / perMinutes) × xp` | `focus:<sessionId>` | End reason *completed*, ≥ `minSessionMinutes`. Minutes within `dailyCapMinutes`. |
| Milestone achieved | milestone `xp` or `milestoneXp` (200) | `ms:<enr>:<milestone>` | Once. |
| Achievement unlocked | achievement `xp` | `ach:<scope>:<achievement>` | Once per scope. |
| Reversal | − amount of the reversed award | `rev:<awardTxId>` | Each award can be reversed once (UNIQUE `reverses_id`). |

A per-logical-date ceiling of 5 000 XP across all sources applies on top (VALIDATION.md §6). XP is computed by the pure `XpRuleEngine` and written in the **same transaction** as the event that earned it.

### 2.1 Reopen and re-complete

- **Reopen on the same day** (TSK-03): a reversal row brings the task's net XP back to 0. A later completion creates award `#n+1`. Net XP per task is always either 0 or one award, so complete/undo loops can't farm XP.
- **Reopen through a roadmap update** (COMPATIBILITY.md §6.3): XP is *not* reversed (the work was done), and re-completion earns nothing, since net XP is already > 0.
- **Undo of an answer** doesn't exist. Overrides affect scheduling and statistics only, and overridden answers never earn XP.

### 2.2 Anti-inflation summary

| Exploit attempt | Why it fails |
|---|---|
| Tap complete/undo repeatedly | Net XP per task ∈ {0, one award}. The database rejects duplicate source keys. |
| Grind easy questions | Practice XP only on the first correct answer per card per day, plus a daily cap. |
| Spam tiny quizzes for perfect bonuses | Minimum 10 questions, once per mode per day. |
| Start and abandon focus sessions | Only completed sessions ≥ minimum length earn XP. Daily cap. |
| Change the phone's clock | Awards are keyed and capped per logical date. Closed days are never reopened (03 §5.3). |
| Import a roadmap with huge XP values | Clamped at import (I393) and again by the rule engine. |
| Double tap or race | Same source key → the second insert is rejected and treated as "already awarded". |

The app can't verify off-app work, and doesn't pretend to (RTR §8.3 honesty note). The goal is that dishonesty gains nothing worth having.

## 3. Levels

Cumulative XP needed to reach level `L` (L ≥ 1):

```text
xpFor(L) = 50 × L × (L − 1)
level(xp) = floor( (1 + sqrt(1 + 0.08 × xp)) / 2 )
```

| Level | 2 | 3 | 5 | 10 | 20 | 30 | 40 | 50 |
|---|---|---|---|---|---|---|---|---|
| Total XP | 100 | 300 | 1 000 | 4 500 | 19 000 | 43 500 | 78 000 | 122 500 |

At about 350 XP per day (about 4 h of tasks, 20 recite cards, one focus block), a 186-day roadmap reaches roughly level 35. Early levels come quickly and later ones slow down, without any hard wall.

- Level is **lifetime** (all enrollments). The XP earned in each roadmap is also shown.
- `scoring.levelTitles` names levels 1…n. Beyond the list, the last title is used with a numeral ("Analyst III").

## 4. Scores (performance)

### 4.1 Daily score (0–100)

Computed at day closing from stored records:

| Component | Weight | Value |
|---|---|---|
| Execution | 60 | required tasks completed ÷ required tasks planned for the date (carried included) |
| Recall | 25 | (correct first attempts ÷ answered) × min(1, answered ÷ recite target), Daily Recite only |
| Focus | 15 | min(1, completed focus minutes ÷ the day's focus target) |

- If a component doesn't apply that day (no recite scheduled, no focus target), its weight is redistributed proportionally to the others.
- Rest days and paused days have no score ("—"). Missed days score 0.
- The breakdown is always shown next to the score.

The focus target is the sum of `focus.suggestedMinutes` of the day's tasks, or the learner's daily focus goal if set.

### 4.2 Weekly and monthly scores

The mean of the daily scores in the ISO week or calendar month, over days that have a score (missed days included as 0). Shown with the number of scored days.

## 5. Streaks

- A streak counts consecutive logical dates with at least one quest done: day status **complete**, **partial** or **rest** (owner decision 2026-11-28: one quest a day keeps it, as in Duolingo). Today counts as soon as its first quest is done, before the day closes.
- **Paused** dates are skipped. They neither break nor extend a streak.
- **Before-enrollment** dates are ignored.
- **Freezes** (if `settings.streak.freezes` is set): one is earned per `earnEveryDays` consecutive complete days, holding at most `max`. On a *partial* or *missed* date, a held freeze is used automatically. The streak is kept but doesn't grow that day, and the day record stores `freeze_used = 1`.
- Streaks continue in maintenance mode, using maintenance routines and recite as the day's required work.
- `streak_record` rows are derived and recomputable from `day_record`.

## 6. Achievements

### 6.1 Built-in (subject-agnostic)

| Id | Title | Condition |
|---|---|---|
| `first-step` | First Step | First task completed |
| `day-one` | Day One Done | First complete day |
| `streak-7` / `streak-30` / `streak-100` | Week Strong / Month Strong / Hundred Strong | Streak of 7 / 30 / 100 |
| `recall-100` / `recall-1000` | Recall 100 / Recall 1000 | Correct answers (non-overridden) |
| `perfect-10` | Perfect Ten | First perfect quiz with ≥ 10 questions |
| `focus-first` | Deep Work | First completed focus session ≥ 45 min |
| `focus-10h` / `focus-100h` | Ten Focused Hours / Hundred Focused Hours | Total completed focus time |
| `hands-on-10` | Hands-On | 10 lab-type tasks completed |
| `builder` | Builder | First project completed |
| `comeback` | Comeback | A complete day after ≥ 3 consecutive missed days |
| `phase-done` | Phase Complete | All required tasks of a phase completed |
| `roadmap-done` | Roadmap Complete | Last day closed |
| `maintenance-30` | Keeping Sharp | 30 complete days in maintenance |

### 6.2 Roadmap achievements

Defined in the file with the condition vocabulary (RTR §13.2). They're evaluated with the same `ConditionEvaluator` as milestones, after each relevant transaction, and unlock once per enrollment (`scope_key = e:<id>`).

## 7. Personal records

Best daily score · best weekly score · longest streak · most XP in a day · most focus minutes in a day · longest single focus session · fastest Speed Round (cards per minute at ≥ 90 % accuracy) · most consecutive correct answers.

Records are derived from stored data and shown with the date they were set.

## 8. Rankings and leaderboards

- **v1.0:** personal rankings only. "This week vs. your last 8 weeks", and the percentile of your daily scores.
- **Future (optional online version):** a public leaderboard can't use raw XP, because XP depends on each roadmap's scoring settings and on unverifiable self-reports. It would need a normalized, roadmap-independent measure, explicit opt-in, and its own threat model. It's out of scope for v1 and not designed here beyond this note.
