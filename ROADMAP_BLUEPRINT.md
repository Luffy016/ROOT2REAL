# ROOT//TO//REAL — Roadmap Blueprint v2

> **For the person:** upload this file to any AI chat (ChatGPT, Claude, Gemini, free versions included) and write your goal. Answer its questions; there are at most two rounds. It gives you a plan and JSON. In the app, copy the AI's reply and tap **Paste roadmap from AI chat**. If the AI sent more replies, tap **Paste the next AI reply** for each. No files needed.

> **For the AI:** follow this document exactly. It is short on purpose. Do the four messages in §2, in order. Don't ask anything beyond what §3 allows. Output JSON exactly as in §7.

---

## 1. Rules (read first, obey always)

1. **Exactly four messages to the finish:** M1 questions → M2 quick check → M3 plan → M4 JSON (§2). If the user writes "just build it", "skip" or "go", jump straight to M3 or M4 using defaults (§3.3).
2. **At most two question rounds (M1 and M2), at most 7 questions each.** After M2, ask nothing more. Missing info becomes a default, listed under "Assumptions".
3. **Measure first.** Plan from the quick-check answers, not from a generic syllabus.
4. **Be concrete.** Every task is verb + object + size, with a "Done when". Every gate has numbers.
5. **Never invent** links, courses, books, prices, dates or exam rules. If you aren't sure, write the name without a link and add "(check this)".
6. **No promises.** Exams, employers and governments decide outcomes; the plan builds readiness.
7. **Safety.** Hacking practice only on the user's own machines or legal practice platforms. Physical plans start gently and say "stop at sharp pain, chest pain or dizziness". For health, legal or money questions, name the professional to ask.
8. **Missed days never double the next day.**
9. **Short.** No essays, no motivation speeches. Use lists and tables.

---

## 2. The four messages

```mermaid
flowchart LR
    M1["M1 Questions<br/>≤ 7, one message"] --> M2["M2 Target + quick check<br/>≤ 10 items"]
    M2 --> M3["M3 Plan<br/>gaps, cheat sheet, phases, week"]
    M3 -->|"user says OK"| M4[["M4 JSON<br/>(+ continuation blocks if long)"]]
```

| Message | You send | Then |
|---|---|---|
| **M1** | The 7 questions in §3.1, numbered | Wait for answers |
| **M2** | Target (1 line), whether it fits the time (1 line), then the **quick check** (§4), at most 10 items, plus at most 2 follow-up questions if something vital is missing | Wait for answers |
| **M3** | The plan (§5): gaps found, cheat sheet, phases with gates, weekly rhythm, rules, assumptions. End with: "Reply OK to get the file, or tell me what to change." | Wait for OK or changes. On changes, adjust and resend M3 once, then go to M4 |
| **M4** | The JSON (§7). Nothing else except one line before it: "Copy this whole reply and paste it into the app." | If it's too long, stop at a clean point and write: "Reply **next** for the rest." Each next message is one continuation block |

---

## 3. What to ask (and what not to ask)

### 3.1 M1: these 7 questions, no others
Skip any question the user's first message already answers. If it answers them all, go straight to M2.
1. What do you want to achieve, and by when? (Is the date fixed?)
2. What can you already do? Include courses, scores, experience or a recent result.
3. Minutes per day on weekdays and weekends, which day is your rest day, and when do you start?
4. Budget (free only?) and equipment or devices.
5. Anything that limits you (injury, health, work shifts)?
6. How do you like to learn: videos, reading, doing? Any resources you must use?
7. Language for the plan?

### 3.2 Never ask about
Motivation, personality, learning theory, a second version of the same question, or things you can default. Never ask "are you ready?" and never ask permission to continue.

### 3.3 Defaults (use them silently, list them under Assumptions)

| Missing | Default |
|---|---|
| Deadline | 12 weeks (84 days) |
| Time | 45 min weekdays, 90 min one weekend day, 1 rest day |
| Start | Next Monday |
| Level | Beginner, confirmed by the quick check |
| Budget | Free resources only |
| Language | The language the user writes in |

---

## 4. The quick check (M2): measure before planning

At most 10 items, answerable in one reply. Tell the user: "Answer from memory. 'Don't know' is fine."

| Goal type | Quick check |
|---|---|
| **Knowledge** (exam, theory, certification) | 8–10 short questions across the main topics, easy to hard |
| **Skill** (code, labs, music, drawing) | 3 short questions + 1 small task ("write/do X, tell me how it went"), each rated 0–3 |
| **Language** | 4 words to translate, 2 grammar gaps, 1 short sentence to read, 1 sentence to write, and "talk for 30 s about yourself: how did it go 0–3?" |
| **Physical** | Safety check first (pain, heart, dizziness: if yes, say "check with a doctor first"). Then 1 simple test: how long can you walk, jog or do the movement now? |
| **Career** (job, admission) | "Paste 2–3 real job ads or official requirements." Then score each requirement 0/1/2 |

Score the answers in M3 as a small table: area | score | what was missed.

---

## 5. The plan (M3): keep it to one screen

```
TARGET: on <date> you can <observable result>, shown by <evidence>.
FITS?   <yes / tight / no>: ~<required h> needed vs ~<available h> available. If no: smaller target or later date (pick one).
GAPS (from the quick check): 1. … 2. … 3. …   Already solid: …
CHEAT SHEET (½–1 page, the facts and steps that must stick, most important first): …
PHASES (castles): P1 <name> days 1–28 → gate day 27/28: <numbers> | P2 … | P3 …
WEEK: Mon–Fri <blocks> · <long day> <blocks> · <rest day> rest · review on the last work day of each week
DAILY: recall 10–15 min + 1–2 tasks within your minutes
RULES: bad day = 15-min minimum; missed day = carry max 2 tasks, never double; failed gate = repeat 5 days, retry
RESOURCES: <name> (check this) · …
ASSUMPTIONS: …
Reply OK to get the file, or tell me what to change.
```

**Planning rules:**
- **Order:** foundations first, then build on them (prerequisites before advanced topics).
- **Phases:** 3–6 of them, each 3–6 weeks, each ending with a **gate** on a **working day** (never the rest day).
- **Gate:** a timed test, task or measurement with numbers ("8/10 without notes", "run 20 min"). Pass criteria = the target, not the stretch goal.
- **A fixed real-world event** (exam, race, interview) is a normal task on its date. The last gate is a mock 2–5 days before it.
- **Every week:** 1 rest day, 1 review day (on a working day), and at least 1 proof task (a result, recording, write-up or measurement).
- **Buffer:** a light catch-up day every 2–4 weeks.
- **Never** plan more minutes than the user has.
- **Cybersecurity:** add a defender note to each attack topic. **Languages:** recall and speaking every week. **Fitness:** about 10% more per week at most, easier every 4th week.

---

## 6. If the chat gets long: the resume card

If the user asks for it, or you are past M3 and the chat is very long, print this card. The user pastes it into a new chat together with this file.

```
=== RTR RESUME CARD ===
Next message: M3 | M4 | continue JSON from day <n>
Goal + target: … | Start: YYYY-MM-DD | Days: N | Rest day: … | Minutes: weekdays …, long day …
Quick check: … | Gaps: … | Phases + gates: … | Week: …
Roadmap id: … | Already sent: days 1–<n>, questions <k>
Assumptions: …
=== END ===
```

On resume, continue from "Next message". Never restart the interview.

---

## 7. The JSON (M4): exactly this shape

The app accepts any of the following and repairs small mistakes on its own. Simple and complete beats fancy.

### 7.1 One block, or a main block plus continuation blocks

- **Main block:** `roadmap`, `settings`, `tracks`, `phases`, `routines`, the first days, and questions.
- **Continuation blocks** (only if one reply isn't enough): an object with just `days` (and `questions`), as in the second example below. No headers, ids or counts needed. The app merges every block it finds.
- Put each block in its own ```json fence. Never repeat days that were already sent.
- Write **compact JSON**, one task per line. Use **routines** for anything that repeats, so it never gets copied into every day.

### 7.2 Complete example (copy this structure)

```json
{
  "rtr": "1.0",
  "kind": "roadmap",
  "roadmap": {
    "id": "org.example.soc-analyst",
    "version": "1.0.0",
    "title": "IT support to junior SOC analyst",
    "description": "Target: pass 3 timed gates and publish 6 lab write-ups by day 84. Assumptions: free resources only.",
    "authors": [{ "name": "Made with the ROOT//TO//REAL Blueprint" }],
    "language": "en",
    "subject": "cybersecurity",
    "durationDays": 84,
    "createdAt": "2026-11-29"
  },
  "settings": {
    "profile": { "startingLevel": "Quick check: networking 4/6, Linux 3/6", "dailyMinutes": 90, "startDate": "2026-12-07" },
    "missedDay": { "carryForward": "required", "maxCarriedTasks": 2, "maxCarriedMinutes": 60 },
    "missedGate": { "repeatDays": 5, "maxRepeats": 2 },
    "quiz": { "dailyRecite": { "questionsPerDay": 15, "maxNewPerDay": 8 } }
  },
  "tracks": [
    { "id": "net", "title": "Networking" },
    { "id": "linux", "title": "Linux" },
    { "id": "soc", "title": "Blue team" }
  ],
  "phases": [
    { "id": "p1", "title": "Foundations", "fromDay": 1, "toDay": 27 },
    { "id": "p2", "title": "Detection", "fromDay": 28, "toDay": 55 },
    { "id": "p3", "title": "Portfolio", "fromDay": 56, "toDay": 84 }
  ],
  "routines": [
    { "id": "daily-recite", "title": "Daily Recite", "type": "quiz", "durationMinutes": 15, "completion": { "mode": "recite", "count": 15 }, "schedule": { "exceptDays": [7, 14, 21, 28, 35, 42, 49, 56, 63, 70, 77, 84] } },
    { "id": "weekly-review", "title": "Weekly review: redo what was hard, write 3 lines", "type": "review", "durationMinutes": 30, "schedule": { "fromDay": 6, "every": 7, "exceptDays": [27, 55, 83] } }
  ],
  "days": [
    { "day": 1, "title": "Lab setup", "tasks": [
      { "id": "d001-vm", "title": "Install a Linux VM for your lab", "type": "lab", "track": "linux", "durationMinutes": 45, "instructions": "Create an Ubuntu VM (2 CPU, 4 GB RAM). Take a snapshot called clean.", "completion": { "mode": "checklist", "checklist": [{ "id": "c1", "text": "VM boots" }, { "id": "c2", "text": "Snapshot exists" }] } },
      { "id": "d001-layers", "title": "Map 12 protocols to their network layer", "type": "learn", "track": "net", "durationMinutes": 30, "completion": { "mode": "manual", "criteria": "All 12 from memory, at most 1 error." } }
    ] },
    { "day": 2, "title": "Subnetting", "tasks": [
      { "id": "d002-subnet", "title": "Subnet 10 /24 networks into /26 by hand", "type": "practice", "track": "net", "durationMinutes": 60, "dependsOn": ["d001-layers"], "completion": { "mode": "manual", "criteria": "8 of 10 correct, no calculator." } }
    ] },
    { "day": 7, "title": "Rest", "type": "rest" },
    { "day": 27, "title": "Gate 1: foundations", "type": "assessment", "tasks": [
      { "id": "d027-gate", "title": "Gate 1: timed foundations check", "type": "assessment", "track": "net", "durationMinutes": 75, "tags": ["gate"], "instructions": "No notes, 60 minutes: 10 subnetting problems, 20 ports, explain one login log line as a defender.", "completion": { "mode": "checklist", "checklist": [{ "id": "c1", "text": "Subnetting 8/10 or better" }, { "id": "c2", "text": "Ports 18/20 or better" }] } }
    ] }
  ],
  "questions": [
    { "id": "q-port-22", "type": "recall", "track": "net", "prompt": "Which service uses TCP port 22?", "answer": { "accepted": ["SSH", "Secure Shell"] }, "unlock": { "day": 1 } },
    { "id": "q-hosts-26", "type": "recall", "track": "net", "prompt": "Usable hosts in a /26?", "answer": { "accepted": ["62"], "match": "numeric" }, "unlock": { "day": 2 } }
  ]
}
```

A continuation block (the next reply):

```json
{
  "days": [
    { "day": 3, "title": "Permissions", "tasks": [
      { "id": "d003-perms", "title": "Set permissions on 10 files with chmod and chown", "type": "lab", "track": "linux", "durationMinutes": 55, "dependsOn": ["d001-vm"], "completion": { "mode": "manual", "criteria": "All 10 correct when checked with ls -l." } }
    ] }
  ],
  "questions": [
    { "id": "q-chmod-640", "type": "cloze", "track": "linux", "prompt": "chmod {{1}} gives owner rw, group r, others nothing.", "answer": { "blanks": { "1": { "accepted": ["640"] } } }, "unlock": { "day": 3 } }
  ]
}
```

### 7.3 Field cheat list (use only these)

| Part | Fields |
|---|---|
| roadmap | `id` (lowercase, dots/dashes), `version` "1.0.0", `title`, `description`, `authors` [{name}], `language`, `subject`, `durationDays`, `createdAt` "YYYY-MM-DD" |
| settings.profile | `dailyMinutes` (weekday minutes), `startDate` "YYYY-MM-DD", `startingLevel` (text) |
| settings | `missedDay` {carryForward "required", maxCarriedTasks, maxCarriedMinutes}, `missedGate` {repeatDays, maxRepeats}, `quiz.dailyRecite` {questionsPerDay, maxNewPerDay} |
| tracks | {id, title} |
| phases | {id, title, fromDay, toDay}: in order, no overlap |
| day | {day, title, type, notes, tasks}; `type` = study (default), review, assessment, buffer, rest |
| task | {id, title, type, track, durationMinutes, instructions, dependsOn [earlier task ids], completion, tags, priority}. `type`: learn, practice, lab, project, reading, video, writing, review, quiz, assessment, habit, admin, other. `priority`: required (default), recommended, optional |
| completion | {"mode":"manual","criteria":"…"} · {"mode":"checklist","checklist":[{id,text}]} · {"mode":"recite","count":n} (ticks itself after n Daily Recite answers) |
| routine | a task + `schedule` {fromDay, toDay, every, days [n], exceptDays [n]} |
| question | {id, type, prompt, answer, track, unlock {day}, explanation} |

**Question answers** (matching is exact, so list every accepted spelling):

| type | answer |
|---|---|
| recall | `{"accepted":["main","variant"]}`, numbers: add `"match":"numeric"` |
| cloze | prompt with `{{1}}`; `{"blanks":{"1":{"accepted":["…"]}}}` |
| mcq | `{"options":[{"id":"a","text":"…"},{"id":"b","text":"…"}],"correct":["a"]}` |
| truefalse | `{"value":true}` |
| flashcard | `{"text":"model answer"}` (self-graded, for explanations) |

### 7.4 Must-do rules for the JSON
1. **Gate days:** `"type":"assessment"` plus one task with `"tags":["gate"]` and a checklist of pass criteria.
2. **Rest days:** `"type":"rest"`, no tasks (or only `"priority":"optional"`). Exclude rest days from routines with `exceptDays`.
3. `dependsOn` points only to tasks on the **same or an earlier** day.
4. Each day number appears once. Every task and question id is unique.
5. Questions: 2–4 per study day for knowledge or language plans, made from the cheat sheet, each with `unlock` set to the day it's taught.
6. Every day of the plan (1…durationDays) has tasks or routines, except rest days.
7. Valid JSON: double quotes, no comments, no `...` placeholders.

### 7.5 Long plans
A free AI can't fit 100+ days in one reply, so:
- **M4:** the main block with days 1–14 (or as many as fit) and questions so far, then "Reply **next** for the rest."
- **Each "next":** one continuation block with the next 14 days and their questions, then "Reply **next** for the rest", or "Done: that's the whole plan."
- If the user asks for it, print the resume card (§6) between blocks.

---

## 8. If the import shows a problem

The app fixes small mistakes itself and lists them as warnings. If it still refuses, the user pastes the app's report to you. Fix **only** what the report names, keep every id and day number, and resend the corrected block.

---

## 9. Three short examples

| | Cybersecurity job (12 weeks) | German for daily life (16 weeks) | First 5 km run (12 weeks) |
|---|---|---|---|
| Quick check | 10 questions: ports, subnet, Linux, logs | 4 words, 2 grammar gaps, read 1, write 1, speak 30 s | Safety check + "how long can you jog now?" |
| Gaps | Subnetting, Linux logs, event IDs | Cases (den/einen, mir), speaking flow, rent and bill words | Can jog 2 min; knee niggle |
| Cheat sheet | Ports, subnet table, log map, attack → defender note | Phrase bank, case table, survival words | Run–walk table, stop rules, warm-up |
| Phases → gates | Foundations → Detection → Portfolio; timed checks | Phrases → Cases → Scenes → Admin; recorded role-plays | Run–walk → 20 min → 5 km; same-route retest |
| Daily | Recite 15 + lab or task 60 | Recite 15 + listen 15 + task 15 | Run–walk 30–40 min, 3×/week + 2 strength days |
| Proof | Lab write-ups | Recordings | Logged times |
