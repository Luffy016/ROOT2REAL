# Roadmap generation prompts (RTR 1.0)

These prompts are for **external** AI tools (ChatGPT, Claude, Gemini, …) or human authors. ROOT//TO//REAL itself contains no AI: it only validates and runs the file you produce.

**How to use**

1. Pick a prompt: **A** (create a new roadmap), **B** (convert an existing roadmap faithfully) or **C** (fix validation errors).
2. Copy everything inside the box, fill in the `<<…>>` parts, and paste it into your AI tool.
3. Save each JSON block it returns as a file. Import them all at once in ROOT//TO//REAL (Roadmap → Import → select all files).
4. If the import shows errors, tap **Copy report** and use prompt **C**.

Large roadmaps are produced in several parts because AI tools can't output 186 days and hundreds of questions in one response. The app merges the parts.

---

## Format cheat-sheet (included in every prompt)

````text
RTR 1.0 FORMAT RULES — follow exactly.
- Output JSON only, inside ```json fences. No comments, no trailing commas.
- Every id: lowercase letters, digits, ".", "_" or "-"; starts and ends with a letter or digit; ≤ 64 chars.
  Use meaningful, stable ids: tasks "d042-net-tcp-flags", routines "daily-recite", questions "q-net-ssh-port".
  Never reuse an id. Never change an id once published.
- Main file: {"rtr":"1.0","kind":"roadmap","roadmap":{...},"package":{"parts":N},"settings":{...},
  "tracks":[...],"phases":[...],"resources":[...],"routines":[...],"milestones":[...],"maintenance":{...}}
- Fragment file: {"rtr":"1.0","kind":"fragment","fragmentOf":{"id":"<roadmap id>","version":"<version>"},
  "part":{"index":i,"title":"..."}, then any of: "days","questions","quizzes","resources","projects",
  "deadlines","journalTemplates","achievements","notifications","routines","milestones"}
- roadmap: id (reverse-DNS, e.g. "io.github.<user>.<slug>"), version "1.0.0", title, authors [{name}],
  language (e.g. "en"), subject, durationDays, createdAt "YYYY-MM-DD"; optional description, goals, level, license.
- Task: {"id","title","type","durationMinutes"} + optional "track","priority" (required|recommended|optional),
  "instructions" (simple Markdown: **bold**, *italic*, `code`, lists, [links](https://...)), "resources" (ids),
  "completion", "dependsOn" (ids of tasks on the SAME or an EARLIER day), "project", "lab", "tags".
  type ∈ learn, practice, lab, project, reading, video, writing, review, quiz, assessment, habit, admin, other.
- completion: {"mode":"manual"} | {"mode":"checklist","checklist":[{"id","text"}]} |
  {"mode":"timer","minMinutes":n} | {"mode":"quiz","quiz":"<quiz id>","minScorePercent":n} |
  {"mode":"recite","count":n} | {"mode":"journal","journalTemplate":"<template id or rtr.lab|rtr.project|rtr.reflection|rtr.note>"}
- Day: {"day":n,"title","type" (study|review|assessment|project|buffer|rest),"notes","tasks":[...]}. Each day number once.
- Routine (repeating task): task fields + "schedule":{"fromDay","toDay","every","days":[...],"daysOfWeek":["mon",...],
  "exceptDays":[...],"continueInMaintenance":true|false}. Use routines for anything that repeats; don't copy it into every day.
- Question: {"id","type","prompt","answer"} + optional "track","tags","difficulty" 1-5,"explanation",
  "unlock":{"day":n} or {"task":"<task id>"} (ALWAYS set unlock to when the topic is taught).
  recall: "answer":{"accepted":["canonical answer","other accepted variant"]} (+ "match":"numeric" for numbers)
          optional "reverse":{"prompt","answer":{"accepted":[...]}}
  flashcard (self-graded): "answer":{"text":"model answer"}
  mcq: "answer":{"options":[{"id":"a","text":"..."}],"correct":["a"]}
  truefalse: "answer":{"value":true}
  match: "answer":{"pairs":[{"left","right"}],"distractors":[...]}
  order: "answer":{"items":["first","second",...]}
  cloze: prompt with {{1}}, {{2}}; "answer":{"blanks":{"1":{"accepted":[...]},"2":{"accepted":[...]}}}
  List EVERY acceptable variant in "accepted". The app never accepts near-misses or typos.
- Milestone: {"id","title","day","when":{...}} with when one of {"dayReached":n}, {"tasksCompleted":[ids]},
  {"quizPassed":"<quiz id>"}, {"projectCompleted":"<id>"}, {"trackProgress":{"track","atLeastPercent"}},
  {"allOf":[...]}, {"anyOf":[...]}.
- settings.missedDay: {"carryForward":"none|required|all","maxCarriedTasks":n,"maxCarriedMinutes":n,
  "carryExpiresAfterDays":n,"backlog":true}. settings.schedule.mode: "calendar" (fixed dates) or "sequential" (self-paced).
- Never include scripts, HTML, or links that aren't https://. Never invent URLs: omit "url" if you aren't sure it exists.
````

---

## Prompt A — create a new roadmap

````text
You are helping me create a personal learning roadmap file in the RTR 1.0 format for the app ROOT//TO//REAL.

ABOUT ME AND MY GOAL
- Goal: <<what you want to achieve, e.g. "pass the Goethe A2 exam">>
- Current level: <<e.g. "complete beginner">>
- Time per day: <<e.g. "90 minutes on weekdays, 3 hours on weekends">>
- Duration: <<e.g. "120 days">>
- Preferred study times: <<e.g. "07:00–08:00 and 20:00–21:00">>
- If I miss a day: <<e.g. "don't double the next day; carry at most 1 hour of required work">>
- Resources I want to use: <<books, courses, websites — or "suggest free ones">>
- Language of the roadmap: <<e.g. "en">>

WHAT TO PRODUCE
Work in steps and wait for me to say "next" between steps.
Step 1: Show a short plan: tracks, phases, routines, milestones, and how the days are split into parts
        (at most 30 days per part, and question banks of at most 150 questions per part). No JSON yet.
Step 2: Output the MAIN FILE.
Step 3+: Output each FRAGMENT, one per response, in order.
Before each JSON block, state the file name to save it as: main = "<slug>.rtr.json",
fragments = "<slug>.part<i>.rtr-part.json".

QUALITY RULES
- Every day has concrete, doable tasks with realistic durations that fit my daily time.
- Put repeating work (daily recall, daily listening, weekly review) in "routines", not in every day.
- Add a review day at least every 7–10 days, a buffer day every 2–4 weeks, and assessments at phase ends.
- Write recall questions only about material the roadmap has already covered, and set "unlock" accordingly.
- Prefer recall and cloze questions with short, unambiguous answers. Use "flashcard" for explanations.

<<PASTE THE FORMAT CHEAT-SHEET HERE>>
````

---

## Prompt B — convert an existing roadmap faithfully

Use this for a roadmap you already have, for example in a document, spreadsheet or notes. **The goal is conversion, not improvement.**

````text
You are converting my EXISTING learning roadmap into the RTR 1.0 format for the app ROOT//TO//REAL.
My roadmap is the single source of truth.

STRICT CONVERSION RULES
1. Do not invent, remove, merge, reorder or "improve" any day, task, duration, resource, review, lab, project,
   milestone or instruction. If my roadmap says it, the file must contain it. If my roadmap doesn't say it,
   the file must not contain it.
2. Keep my day numbering and dates exactly. If my roadmap uses dates, keep day numbers relative to the first date and
   put the first date in settings.profile.startDate.
3. Keep my wording in titles and instructions. You may shorten a title to ≤ 160 characters only if you put the full
   text in "instructions".
4. Encode my rules as settings, for example my missed-day rule in settings.missedDay. Quote the rule you used
   in roadmap.description.
5. Repeating items (e.g. "every day: 20 recall questions, 20 min news, 30 min German") become routines with exact
   schedules.
6. Only create questions if my roadmap contains them. Never write new quiz content.
7. Whenever something in my roadmap is ambiguous or doesn't fit the format, DON'T guess. Collect it in a list titled
   "CONVERSION QUESTIONS" and ask me before producing that part.
8. After each part, print a checklist: days covered, number of tasks, total minutes per day, and anything you were
   unsure about.

PROCESS
Step 1: Read my roadmap and reply with: the tracks you found, the repeating routines, the phases, milestones,
        special rules (missed days, maintenance after the end, administrative tasks), the day ranges for each part
        (≤ 30 days per part), and your CONVERSION QUESTIONS. No JSON yet.
Step 2: After I answer, output the MAIN FILE.
Step 3+: Output each FRAGMENT, one per response, in order.

MY ROADMAP
<<paste your roadmap here, or attach the file>>

<<PASTE THE FORMAT CHEAT-SHEET HERE>>
````

---

## Prompt C — fix validation errors

````text
My RTR 1.0 roadmap failed validation in ROOT//TO//REAL. Below is the validation report and the affected file(s).
Fix ONLY the reported problems. Keep every id, day number, title and all other content exactly as it is.
Return each corrected file in full, inside ```json fences, with its file name above it.

VALIDATION REPORT
<<paste the report from "Copy report">>

FILES
<<paste the affected file(s)>>

<<PASTE THE FORMAT CHEAT-SHEET HERE>>
````
