# ADR-0004: One active roadmap at a time in v1.0

**Status:** Accepted · **Date:** 2026-11-28 · **Decision:** D4 in [00-architecture-review.md](../00-architecture-review.md)

## Context

Learners may follow more than one journey. Merging several active roadmaps would complicate Today, the widget, reminders, streaks and daily scores.

## Decision

v1.0 allows exactly one active enrollment. Any number of roadmaps can be stored, and switching requires pausing or finishing the current one (ACT-04).

## Consequences

- The database already models enrollments independently ([04-database.md](../04-database.md)), so several active roadmaps can be added later without a data migration of progress.
- The active enrollment id lives in DataStore.
- A roadmap that combines subjects (such as the cybersecurity roadmap's German track) is handled as one roadmap with several tracks.
