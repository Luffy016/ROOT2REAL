# ADR-0006: Licenses: GPL app, CC0 spec, CC-BY examples

**Status:** Accepted · **Date:** 2026-11-28 · **Decision:** D6 in [00-architecture-review.md](../00-architecture-review.md)

## Decision

| Part | License |
|---|---|
| Android app and tools (all code) | GPL-3.0-or-later |
| RTR specification, validation rules, compatibility doc, JSON Schema, generation prompts | CC0-1.0 |
| Example roadmaps in `spec/examples/` | CC-BY-4.0 |
| Community roadmaps in `roadmaps/` | Chosen by each author from open licenses (CC-BY-SA-4.0 recommended), declared in `roadmap.license` |

## Rationale

- GPL keeps derivatives of the app open source.
- CC0 lets anyone, including other apps and tools, implement RTR without conditions. A shared format grows only if it's free to adopt.
- CC-BY keeps attribution for example content.

## Consequences

- `LICENSE` (GPL-3.0) at the repository root and `spec/LICENSE` (CC0-1.0) are added with the first Phase 1 commit.
- Contributions are accepted under the same terms (DCO sign-off, see CONTRIBUTING.md in Phase 1).
- Every dependency must be GPL-compatible. AndroidX, Kotlin and Hilt (Apache-2.0) are.
