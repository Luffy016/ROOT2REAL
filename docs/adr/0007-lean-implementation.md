# ADR-0007: Lean first implementation

**Status:** Accepted · **Date:** 2026-11-28

## Context

The architecture docs (03, 04) describe the full target design. The first implementation aims for an app the owner can use daily as soon as possible, with less code to maintain.

## Decisions (deviations from 03-architecture and 04-database)

| Design doc | Implemented | Why | Revisit when |
|---|---|---|---|
| ~20 Gradle modules | `:app` + `:engine` (pure Kotlin/JVM) | The key property, rules testable on the JVM without Android, needs only one pure module. | Build times or ownership make a split worthwhile. |
| Hilt | One `Repo` created in `AppViewModel` | One screen graph doesn't need a DI framework. | Several ViewModels or background workers need shared singletons. |
| Normalized definition tables | Original RTR files stored in app-private storage, parsed on load. Progress lives in Room tables keyed by stable author ids. | Smaller schema. Progress safety is the same, because it never referenced definition rows. | SQL analytics over definitions are needed. |
| `card_state` cache table | Card state is replayed from `answer_attempt` | Replay is deterministic and cheap at this scale. It's also the single source of truth. | Recite start becomes slow (tens of thousands of attempts). |
| DataStore | Not used yet | No settings screen yet. | A settings screen lands. |

## Not implemented yet (shown honestly in the UI or listed here)

- Sequential schedule mode (calendar mode only). Pause UI. Roadmap **update** flow: re-importing a roadmap starts a new enrollment, so **progress doesn't carry over yet**.
- Export/restore, notifications, widget, BLOCK//IT, journal, milestones/achievements evaluation, timer/quiz/journal completion checks (confirmed manually, labelled as such), the Markdown renderer for RTR Text, quiz modes other than Daily Recite.
- "Missed gate: repeat that stage for a week" (RTR has no construct for it yet).
