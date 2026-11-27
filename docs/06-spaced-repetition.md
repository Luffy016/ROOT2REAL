# ROOT//TO//REAL — Spaced Repetition and Mastery Design

**Version:** 0.1 (Phase 0 draft) · Algorithm id: `rtr-sr-1` · Related: [RTR spec §11–12](../spec/RTR-SPEC.md) · [05 §5](05-engine-flows.md)

---

## 1. Goals

1. **Deterministic.** A card's state is a pure function of its attempt history and the preset. Replaying the history reproduces the stored state exactly (SR-01).
2. **Explainable.** Every card can say *why* it's due: "Missed 2 days ago → back to 1 day".
3. **Honest mastery.** Mastery needs evidence spread over time, not one lucky answer (SR-05).
4. **Configurable** through three presets plus a few roadmap and user overrides.
5. **Replaceable.** `SrScheduler` is an interface. A future FSRS implementation can be added as `rtr-sr-2` without touching the rest of the app (§9).

## 2. Cards and states

Each question yields one card, or two when `reverse` is present (`q-id` and `q-id~r`). Each card has its own state:

```mermaid
stateDiagram-v2
    [*] --> New
    New --> Learning : Again
    New --> Review : Good or Easy, graduates
    Learning --> Learning : Again, re-asked this session
    Learning --> Review : Good or Easy
    Review --> Review : Hard, Good or Easy, interval grows
    Review --> Relearning : Again, lapse
    Relearning --> Relearning : Again
    Relearning --> Review : Good or Easy, lapse interval
```

| Field | Meaning |
|---|---|
| `sr_state` | new / learning / review / relearning |
| `interval_days` | Days until the next review after the last scheduling attempt |
| `ease_milli` | Growth factor × 1000 (2500 = 2.5) |
| `due_date` | Logical date the card is next due |
| `reps`, `lapses` | Successful scheduling reviews, and Again on a Review card |
| `correct`, `incorrect` | All attempts in any mode (statistics) |
| `last_attempt_at`, `last_response_ms` | Timing evidence |

## 3. Grades

| Situation | Grade |
|---|---|
| Auto-graded, wrong | **Again** |
| Auto-graded, correct | **Good** |
| Auto-graded, correct, learner taps "Too easy" | **Easy** |
| Flashcard (self-graded) | Learner's choice: Again / Hard / Good / Easy |
| Wrong + "I was right" override | **Good** for scheduling, flagged as overridden (no XP, and it doesn't count toward mastery thresholds) |

Response time is stored and shown in statistics and the Speed Round. It doesn't affect scheduling in `rtr-sr-1`, because typing speed differs too much between people and devices to infer recall strength reliably.

**Partial answers** (match, cloze with several blanks) are graded Good only if fully correct. Otherwise they're graded Again, and the partial score is recorded for statistics.

## 4. Scheduling rules (`rtr-sr-1`)

Notation: `I` = current interval, `E` = ease, `t` = days since the last scheduling review, `P` = preset (§4.4).

### 4.1 Transitions

| From | Grade | New state | New interval | Ease |
|---|---|---|---|---|
| New / Learning | Again | Learning | Re-ask in this session after ≥ 3 other cards. If the session ends, due tomorrow. | — |
| New / Learning | Good | Review | `P.graduatingInterval` | `P.startingEase` |
| New / Learning | Easy | Review | `P.easyInterval` | `P.startingEase` + 150 |
| Review | Again | Relearning (lapses + 1) | `max(1, round(I × P.lapseFactor))` | − 200 |
| Review | Hard | Review | `max(I + 1, round(I × 1.2))` | − 150 |
| Review | Good | Review | `max(I + 1, round(max(I, t) × E))` | unchanged |
| Review | Easy | Review | `max(I + 1, round(max(I, t) × E × P.easyBonus))` | + 150 |
| Relearning | Again | Relearning | re-ask this session, else tomorrow | − 0 (one ease penalty per lapse) |
| Relearning | Good / Easy | Review | the lapse interval computed at the lapse | unchanged |

Then, in order:

1. **Bounds.** Ease is clamped to `[1300, 3000]`. Interval is clamped to `[1, min(P.maxInterval, settings maxIntervalDays, question.review.maxIntervalDays)]`.
2. **Deterministic fuzz.** If the interval is ≥ 3, add `round(I × f)`, where `f ∈ [−0.05, +0.05]` is derived from `SHA-256(cardKey + ":" + reps)`. This spreads reviews of cards learned on the same day, and stays reproducible.
3. **Due date.** `due_date = logicalDate(attempt) + interval`.

### 4.2 Attempts outside scheduling

The Topic Practice, Random, Speed, Perfect and Championship modes also produce attempts on cards that aren't due:

- A **correct** answer on a card that isn't due: statistics only. The schedule is unchanged, because early success is weak evidence.
- A **wrong** answer: counts as **Again**. A demonstrated failure is real evidence. At most one lapse per card per logical day.
- Daily Recite and authored quizzes on due cards schedule normally.

### 4.3 Daily Recite queue

1. Overdue cards, most overdue first, using relative overdueness `(today − due) / interval`.
2. Cards due today.
3. New cards up to `maxNewPerDay`, unlocked only (RTR §11.1), in roadmap order: unlock day, then file order.
4. The session stops at `questionsPerDay` answered. Cards re-asked within the session don't count twice toward the target.
5. If the overdue pile is larger than the daily target (for example, after a pause), the queue takes the target only. New cards are suspended until overdue cards drop below 2 × target. The learner is never shown a wall of 300 cards.

### 4.4 Presets

| Parameter | gentle | **standard** | intensive |
|---|---|---|---|
| `graduatingInterval` (days) | 1 | 1 | 1 |
| `easyInterval` (days) | 4 | 4 | 3 |
| `startingEase` | 2600 | 2500 | 2300 |
| `lapseFactor` | 0.5 | 0.0 (→ 1 day) | 0.0 (→ 1 day) |
| `easyBonus` | 1.3 | 1.3 | 1.2 |
| `maxInterval` (days) | 365 | 180 | 90 |

Roadmaps choose a preset and `maxIntervalDays` (RTR §12.3). The learner can change the preset in Settings. A change applies to future scheduling only. No history is rewritten.

## 5. Mastery (per card)

Mastery is derived from history every time the card state changes. Overridden answers never count toward the thresholds below.

| Level | Rule |
|---|---|
| **Not assessed** | No attempts. Never shown as anything else. |
| **Learning** | State learning/relearning, or fewer than 2 successful scheduling reviews. |
| **Familiar** | Review state, `interval ≥ 3`, and ≥ 2 successful reviews on different logical dates. |
| **Proficient** | `interval ≥ 10`, ≥ 3 successful reviews on different dates, and ≥ 80 % correct over the last 5 attempts. |
| **Mastered** | ≥ 4 successful reviews on different dates, the latest one after a gap of `t ≥ 21` days, and no lapse in the last 3 scheduling reviews. |

Overlays:

- **Needs refresh.** If a card is overdue by more than `max(7, interval)` days, its displayed level is capped at *Familiar* until it's reviewed. Retention is uncertain, so the app doesn't claim it.
- **Self-assessed.** For flashcards, levels are shown with a "self-assessed" marker and counted separately in statistics.
- **Changed by update.** If a question changed significantly in a roadmap update (COMPATIBILITY.md §6.4), its level is capped at *Learning* until the next successful review.

## 6. Weak cards and topics

- A card is **weak** if any of these hold: ≥ 3 lapses in its last 8 scheduling reviews; `ease ≤ 1500`; or its last 2 attempts were wrong.
- A card is a **leech** after 6 lapses. Leeches are suggested for review of the source material: the app shows the explanation and the unlocking task.
- A **topic** (track or tag) is **weak** if, among its *attempted* cards, at least 5 attempts exist and ≥ 30 % of cards are weak, or accuracy over the last 20 attempts is < 70 %.
- The **Weak Questions** mode draws only from weak cards, most recently failed first.

**Topic mastery** is reported as a distribution with coverage, never as a single invented number:

```text
Networking · 142 cards unlocked · 120 attempted (85 % coverage)
Mastered 38 · Proficient 41 · Familiar 22 · Learning 19 · Not assessed 22
Topic level: Familiar   (the highest level that at least 80 % of unlocked cards reach)
```

The topic level is *Not assessed* while coverage is under 50 %.

## 7. Determinism and replay

```text
cardState(card) = fold(attempts of card ordered by (attempted_at, id), with overrides applied,
                       starting from New, using the preset in force at each attempt)
```

- Preset changes are stored with their effective instant, so a replay uses the right preset per attempt.
- A test-only and developer-screen function, `verifyReplay()`, recomputes every card and compares the result with `card_state`. CI runs it over the 186-day simulation (11-testing §5).
- No randomness except the seeded session draw (seed stored) and the hash-based fuzz.

## 8. Worked example (standard preset)

| Day | Event | Grade | State after | Interval | Due |
|---|---|---|---|---|---|
| 10 | New card "SSH port", answers `22` | Good | Review, ease 2.50 | 1 | day 11 |
| 11 | Due, correct | Good | Review | 3 | day 14 |
| 14 | Due, answers `21` | Again | Relearning, lapses 1, ease 2.30 | 1 | day 15 |
| 14 | Re-asked later in session, correct | Good | Review | 1 | day 15 |
| 15 | Due, correct | Good | Review | 2 = max(1 + 1, round(1 × 2.3)) | day 17 |
| 17 | Due, correct | Good | Review | 5 | day 22 |
| 22 | Due, correct | Good | Review | 12 (±1 fuzz) | day 34 |

Exact numbers are fixed by unit tests in `:engine:quiz`. The table shows the rules' shape, not test vectors.

## 9. Alternatives considered

| Option | Why not (yet) |
|---|---|
| **Leitner boxes** | Simplest, but no per-card adaptivity. Repeatedly missed cards don't become *more* frequent than other box-1 cards. |
| **FSRS** (the default in modern Anki) | Better efficiency and a natural retention estimate, but harder to explain. Its real gains need per-user parameter optimization, which requires substantial review history. Planned as `rtr-sr-2` behind the same interface, possibly using `rtr-sr-1` history for optimization. |
| **Pure SM-2** | `rtr-sr-1` is SM-2 with fixes: no 0–5 grading, explicit learning steps, overdue credit, deterministic fuzz, lapse handling and a protection against overdue walls. |
