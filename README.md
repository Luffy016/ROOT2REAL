# ROOT//TO//REAL

*From zero to genuinely skilled.*

An open-source, offline Android app that **executes learning roadmaps**. You bring a roadmap, written by hand, generated with any AI tool, or shared by the community, in the open **RTR** format. ROOT//TO//REAL turns it into a daily mission, spaced-repetition recall, focus sessions that block distracting apps, a work journal and honest progress statistics.

It works for any subject: cybersecurity, programming, languages, exams, fitness. The first real roadmap it runs is a 309-day cybersecurity, German and relocation journey, but the engine knows nothing about cybersecurity.

## Status

**v0.3: usable for personal daily execution.** It's distributed only as APKs from GitHub, never via Google Play ([ADR-0002](docs/adr/0002-distribution.md)).

| Works now (tested) | Not yet |
|---|---|
| Import RTR files (single or main + parts), with plain-language errors and a copyable repair report | Journal, Iron windows (scheduled sessions) |
| Activation, including joining mid-way | Sequential mode, pause UI, milestones |
| Today: daily mission, checklists, skip, carry-forward, backlog, buffer and rest days | Other quiz modes, Markdown rendering |
| Automatic catch-up of missed days, with no background job needed | |
| Daily Recite: all 7 question types, exact answer checking, spaced repetition, "I was right" override | |
| XP ledger (undo-safe), levels, streaks, day scores, honest mastery statistics | |
| Roadmap updates that keep progress (diff preview, keep/reopen choice, renames) | |
| Backup export and restore (one JSON file) | |
| Daily mission reminder and home-screen widget | |
| BLOCK//IT focus sessions: app picker, Normal/Strict/Iron modes, accessibility block screen, attempt log, focus XP | |

The full list and reasons are in [ADR-0007](docs/adr/0007-lean-implementation.md).

## Build and install

Requirements: JDK 21 and the Android SDK (compileSdk 37.2).

```sh
./gradlew :engine:test assembleDebug        # 15 engine tests + debug APK
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then copy your `.rtr.json` file(s) to the phone and use **Roadmap → Import roadmap**. Select the main file and any part files together.

## Make your own roadmap with an AI

Download **[ROADMAP_BLUEPRINT.md](ROADMAP_BLUEPRINT.md)**, upload it to any AI chat (ChatGPT, Claude, Gemini) and say what you want to achieve. The AI interviews you, tests where you stand, builds the plan and gives you `.rtr.json` files to import. It works for any measurable goal: careers, exams, languages, fitness, creative skills. It's one file, written for free-tier AI limits.

| Start here | |
|---|---|
| Review packet (analysis, risks, decisions) | [docs/00-architecture-review.md](docs/00-architecture-review.md) |
| Product requirements | [docs/01-prd.md](docs/01-prd.md) |
| RTR roadmap specification | [spec/RTR-SPEC.md](spec/RTR-SPEC.md) |
| JSON Schema | [spec/schema/rtr-1.0.schema.json](spec/schema/rtr-1.0.schema.json) |
| Create a roadmap with an AI tool | [ROADMAP_BLUEPRINT.md](ROADMAP_BLUEPRINT.md) (guided, from zero); [spec/prompts/generate-roadmap.md](spec/prompts/generate-roadmap.md) (convert or fix an existing roadmap) |

## Principles

- **No AI inside the app.** AI tools may help you *write* a roadmap. The app itself is deterministic.
- **Offline and yours.** Everything stays on your device and can be exported. No accounts, no analytics.
- **Honest numbers.** XP, progress, performance and mastery are four separate measures. Nothing untested is shown as mastered.
- **Forgiving by design.** Missed days follow the roadmap's declared policy. Workload is capped, never doubled.
- **Truthful about Android.** BLOCK//IT does what Android allows, and says plainly what it can't do.

## License

Decided ([ADR-0006](docs/adr/0006-licenses.md)): the app is GPL-3.0-or-later, the RTR specification and JSON Schema are CC0-1.0, and the example roadmaps are CC-BY-4.0. The license files are added with the first code commit in Phase 1.
