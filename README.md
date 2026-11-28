<div align="center">

# ROOT//TO//REAL

**From zero to genuinely skilled.**

An offline Android app that turns any learning roadmap into a daily dungeon run,
plus a one-file blueprint that lets any AI build that roadmap for you.

`v0.7.0` · Android 8+ · offline · no accounts · no AI inside the app

</div>

---

## How it fits together

ROOT//TO//REAL has two halves. **The blueprint builds the level, and the app runs the game.**

```mermaid
flowchart LR
    U(["You: I want to…"]) --> B["ROADMAP_BLUEPRINT.md<br/>uploaded to any AI chat"]
    B --> AI{{"AI follows the blueprint<br/>interview · test · plan · audit"}}
    AI --> F[".rtr.json files<br/>main + parts"]
    F --> APP["ROOT//TO//REAL app<br/>Settings → Import roadmap"]
    APP --> D(["Daily quests · recall ·<br/>boss gates · progress"])
    D -. "retest at gates,<br/>adapt the plan" .-> AI
```

| | What it is | Who uses it |
|---|---|---|
| **[ROADMAP_BLUEPRINT.md](ROADMAP_BLUEPRINT.md)** | One self-contained instruction manual for an AI. It interviews you, tests where you stand, finds your real gaps and builds a plan that fits your time. It then exports a file the app is guaranteed to accept | You and your AI (ChatGPT, Claude, Gemini, …), free tier included |
| **The app** | A deterministic engine that runs the plan day by day: quests, spaced-repetition recall, focus blocking, castles and boss gates, streaks and honest statistics | You, every day, offline |

---

## Quick start

1. **Get the app:** download the APK from [Releases](../../releases) and install it (allow "install unknown apps" once).
2. **Get the blueprint:** download [ROADMAP_BLUEPRINT.md](ROADMAP_BLUEPRINT.md).
3. **Make your roadmap:** upload the blueprint to your AI chat and say what you want to achieve. Answer its questions and take its short baseline test.
4. **Import:** save the `.rtr.json` files it gives you, then in the app open **Settings → Import roadmap** and select **all** of them at once.
5. **Play:** open Quests every day.

> Chat getting long? Type **"resume card"**, start a new chat, upload the blueprint again and paste the card. Nothing has to be repeated.

---

## The blueprint pipeline

The blueprint is a method, not a prompt: **measure first, then plan.** It came from a real 309-day cybersecurity, German and relocation roadmap, and was generalized to any measurable goal.

```mermaid
flowchart TD
    A["A · Interview<br/>goal, time, limits"] --> B["B · Define success<br/>observable finish line + feasibility check"]
    B --> C["C · Baseline test<br/>matched to the goal type"]
    C -->|"waits for real results"| D["D · Gap analysis<br/>from evidence, tiered T1–T3"]
    D --> E["E · Memory artifact<br/>cheat sheet → recall cards"]
    E --> F["F · Curriculum<br/>prerequisites first, phases = castles"]
    F --> G["G · Resources<br/>verified or marked UNVERIFIED"]
    G --> H["H · Schedule<br/>rules, not filler; review, buffer, rest"]
    H --> I["I · Tasks + proof<br/>every task has 'done when'"]
    I --> J["J · Resilience<br/>bad days, missed days, failed gates"]
    J --> K{"K · Audit"}
    K -->|"✗ fix"| H
    K -->|"✓"| X[["Export .rtr.json"]]
```

**It adapts to the goal type:**

| Goal type | Baseline | Memory artifact | Proof of work |
|---|---|---|---|
| Knowledge (exams, theory) | 20–30 item diagnostic | Cheat sheet + recall cards | Timed sets, mock exams |
| Practical skill (code, labs, music) | Timed task + rubric | Reference sheet + drills | Repos, recordings, write-ups |
| Language | Vocab · grammar · reading · writing · speaking | Vocabulary + phrase bank | Recordings, texts |
| Physical | Readiness screen + field test | Form checklist + progression | Logged, retested numbers |
| Career / outcome | Audit against real requirements | Requirement + document checklists | Applications, portfolio |

**Built for free-tier AI:** about 18 pages, one stage per message, and a running state summary that becomes a resume card. Long plans are split into small part files.

**Checked against the real importer:** every example in the blueprint, and three roadmaps a small model produced by following it (cybersecurity, German, fitness), run through the app's own import code in [BlueprintTest](engine/src/test/kotlin/io/github/luffy016/rtr/BlueprintTest.kt). The test outputs are in [spec/examples/blueprint/](spec/examples/blueprint/).

---

## The app: one day in the dungeon

```mermaid
flowchart LR
    M["Morning<br/>SWIGO notification"] --> Q["Quests<br/>today's floor"]
    Q --> R["Training<br/>Daily Recite (spaced repetition)"]
    R --> T["Tick quests<br/>XP, streak, floor progress"]
    T --> FC{"All required<br/>quests done?"}
    FC -->|yes| FL(["Floor cleared ✦"])
    FC -->|"no, day closes"| CF["Carry-forward<br/>(capped, never doubled)"]
    FL --> G{"Gate day?"}
    G -->|"pass"| CA(["Castle conquered"])
    G -->|"fail"| RP["Replay the last days,<br/>then a gate rematch"]
```

| Feature | What you get |
|---|---|
| **Quests** | Today's floor as a bento board: next encounter, checklists, dependencies that unlock in order, carry-forward and backlog, buffer and rest days |
| **Training** | Daily Recite with all 7 question types, exact answer checking, spaced repetition, weak-card and 60-second speed drills, SWIGO feedback |
| **World map** | Phases become castles, from uncharted and discovered to current, conquered and mastered; boss gates, reveals and environmental memory |
| **Hero and Log** | Levels, ranks, 23 achievements, an expedition log with a weekly story, personal records and milestones |
| **Journal and Camp** | A one-line end-of-day journal; Camp pauses the plan without breaking the streak or causing guilt |
| **SWIGO** | A companion on the home-screen widget and in notifications that reacts to real events (floors, castles, training, camp) |
| **BLOCK//IT** | Focus sessions that block distracting apps (Normal, Strict and Iron modes) |
| **Looks** | Six themes (Graphite default), text size, reduced motion respected |
| **Your data** | Offline. Automatic weekly backup to Downloads, export and restore, roadmap updates that keep progress |

---

## The RTR format

Roadmaps are plain JSON in the open **RTR 1.0** format. The app's importer is strict: unknown fields are refused with a plain-language error and a copyable repair report.

```mermaid
flowchart LR
    MAIN["main.rtr.json<br/>roadmap · settings · tracks<br/>phases · routines · days 1–7"] --> L{"Importer<br/>parse → merge → validate"}
    P1["part1.rtr-part.json<br/>days · questions"] --> L
    P2["part2…N"] --> L
    L -->|"0 errors"| OK(["Preview → choose start date → run"])
    L -->|"errors"| ER(["Error codes + Copy report<br/>→ paste back to your AI"])
```

| Reference | |
|---|---|
| Specification | [spec/RTR-SPEC.md](spec/RTR-SPEC.md) |
| JSON Schema | [spec/schema/rtr-1.0.schema.json](spec/schema/rtr-1.0.schema.json) |
| Validation rules and error codes | [spec/VALIDATION.md](spec/VALIDATION.md) |
| Updating a roadmap without losing progress | [spec/COMPATIBILITY.md](spec/COMPATIBILITY.md) |
| Convert or fix an existing roadmap with AI | [spec/prompts/generate-roadmap.md](spec/prompts/generate-roadmap.md) |
| Examples | [spec/examples/](spec/examples/) |

---

## Build from source

Requirements: JDK 21 and the Android SDK (compileSdk 37.2).

```sh
./gradlew :engine:test :app:testDebugUnitTest   # 43 unit tests, including the blueprint import test
./gradlew :app:assembleDebug                     # debug APK
./gradlew :app:assembleRelease                   # signed release (key settings in local.properties)
```

```mermaid
flowchart LR
    subgraph engine [":engine (pure Kotlin)"]
      LD["Loader + Validator"] --> SC["Schedule<br/>days, carry-forward, gates"]
      SC --> SR["Spaced repetition<br/>+ answer checking"]
    end
    subgraph app [":app (Android, Compose)"]
      DB[("Room DB<br/>progress, XP, attempts")] --> UI["Screens<br/>Quests · Training · Hero · Map · Log"]
      UI --> WG["Widget + notifications"]
    end
    engine --> app
```

Design documents are in [docs/](docs/): the product requirements, architecture, database, engine flows, spaced repetition, scoring, BLOCK//IT, notifications and widget, threat model and testing.

---

## Principles

- **No AI inside the app.** AI helps you *write* a roadmap; the app itself is deterministic and runs offline.
- **Measure first, then plan.** Plans come from evidence, not generic syllabi.
- **Honest numbers.** XP, progress, performance and mastery are separate; nothing untested shows as mastered.
- **Forgiving by design.** Missed work is capped and carried, never doubled. Bad days are planned for.
- **Proof beats claims.** Gates are measurable; tasks say when they're done.
- **Yours.** No accounts, no analytics, everything exportable.

## License

The app is GPL-3.0-or-later; the RTR specification and JSON Schema are CC0-1.0; the example roadmaps are CC-BY-4.0 ([ADR-0006](docs/adr/0006-licenses.md)).
