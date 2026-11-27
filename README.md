# ROOT//TO//REAL

*From zero to genuinely skilled.*

An open-source, offline Android app that **executes learning roadmaps**. You bring a roadmap, written by hand, generated with any AI tool, or shared by the community, in the open **RTR** format. ROOT//TO//REAL turns it into a daily mission, spaced-repetition recall, focus sessions that block distracting apps, a work journal and honest progress statistics.

It works for any subject: cybersecurity, programming, languages, exams, fitness. The first real roadmap it will run is a 186-day cybersecurity journey, but the engine knows nothing about cybersecurity.

## Status

**Phase 0: specification and architecture, under review.** No app code exists yet.

| Start here | |
|---|---|
| Review packet (analysis, risks, decisions) | [docs/00-architecture-review.md](docs/00-architecture-review.md) |
| Product requirements | [docs/01-prd.md](docs/01-prd.md) |
| RTR roadmap specification | [spec/RTR-SPEC.md](spec/RTR-SPEC.md) |
| JSON Schema | [spec/schema/rtr-1.0.schema.json](spec/schema/rtr-1.0.schema.json) |
| Create a roadmap with an AI tool | [spec/prompts/generate-roadmap.md](spec/prompts/generate-roadmap.md) |

## Principles

- **No AI inside the app.** AI tools may help you *write* a roadmap. The app itself is deterministic.
- **Offline and yours.** Everything stays on your device and can be exported. No accounts, no analytics.
- **Honest numbers.** XP, progress, performance and mastery are four separate measures. Nothing untested is shown as mastered.
- **Forgiving by design.** Missed days follow the roadmap's declared policy. Workload is capped, never doubled.
- **Truthful about Android.** BLOCK//IT does what Android allows, and says plainly what it can't do.

## License

Decided ([ADR-0006](docs/adr/0006-licenses.md)): the app is GPL-3.0-or-later, the RTR specification and JSON Schema are CC0-1.0, and the example roadmaps are CC-BY-4.0. The license files are added with the first code commit in Phase 1.
