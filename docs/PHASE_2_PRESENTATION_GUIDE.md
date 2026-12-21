# Phase 2 Presentation and Contribution Guide

Use this as a speaking outline, then personalize it with each student's real name, work, and GitHub evidence. Do not claim another student's work or use a commit they did not author.

## One-minute project overview

Expense Tracker is a native Android app written in Kotlin and Jetpack Compose. Room stores expenses on the device, while DataStore remembers the selected currency and monthly budget. Phase 2 adds an AI assistant that proposes an expense for the user to review, a separate Flutter companion that opens a prefilled Android expense form, and automated tests for draft validation and persistence. The AI service is a small Python standard-library backend. The model cannot access Room or save an expense directly.

## Suggested six-person presentation split

### Speaker 1 — AI assistant screen and review flow

**Files:** `ExpenseAssistantDialog.kt`, `MainActivity.kt`, `ExpenseDialog.kt`.

Explain how the user opens the assistant, gives consent before sending a prompt, receives a proposed draft, edits it in the existing form, and chooses whether to save it. Point out that canceling the review does not write to the database.

**Question to prepare for:** What happens if the AI request fails or the user cancels? Manual entry remains available; canceling the proposed draft never calls the save path.

### Speaker 2 — Gemini function call and backend boundary

**Files:** `agent-backend/app/main.py`, `agent-backend/README.md`, `agent-backend/.env.example`.

Explain the `propose_expense` function schema, the allow-listed categories and field validation, and why the backend returns a proposal instead of storing anything. Gemini use is restricted to 18+ API users and adult-audience clients. Only an adult course supervisor may operate an approved live endpoint for adult users; a student under 18 must not create/use credentials or trigger live requests. Keys never belong in the APK or GitHub.

**Question to prepare for:** Why does the model not write to Room? The backend is separate from the Android database, and requiring the user's confirmation prevents an incorrect model response from becoming a saved record.

### Speaker 3 — Flutter companion

**Files:** `flutter_companion/lib/main.dart`, `flutter_companion/lib/expense_draft_uri.dart`, `flutter_companion/test/expense_draft_uri_test.dart`, `flutter_companion/pubspec.yaml`, `flutter_companion/README.md`.

Show the draft form and explain how `url_launcher` opens `expensetracker://expense/new` with encoded title, amount, category, and note values. `buildExpenseDraftUri` validates and constructs that contract; three Dart tests cover encoding, the optional note, and invalid values. Flutter does not read or write Android's private Room database.

**Question to prepare for:** Why use a deep link instead of sharing the database? Android app storage is private; the deep link is a small handoff contract and Android validates the received fields.

### Speaker 4 — Android handoff and input validation

**Files:** `AndroidManifest.xml`, `MainActivity.kt`, `ExpenseDraft.kt`, `SaveExpenseDraft.kt`.

Explain the exported `VIEW` intent filter, how Android parses the URI, and how the reviewed draft uses the existing Compose form. The same `ExpenseDraftValidator` checks Flutter values and AI proposals; the save use case validates again before calling Room.

**Question to prepare for:** Can a malformed link create an expense? No. Invalid scheme, path, category, title, amount, or note is rejected; valid data still needs an explicit save tap.

### Speaker 5 — Automated tests

**Files:** `app/src/test/java/com/example/expensetracker/data/`, `agent-backend/tests/test_main.py`.

Describe the JUnit tests for URI parsing, shared draft validation, and the DAO boundary. Mockito verifies a valid draft reaches `ExpenseDao.upsert` and invalid data does not. The backend's standard-library `unittest` cases cover request validation, tool-call proposals, and clarification responses.

**Verified commands:** `gradlew testDebugUnitTest` (9 Android tests) and `python -m unittest discover -s tests -v` from `agent-backend` (6 backend tests).

**Question to prepare for:** Why test the use case with Mockito? It proves the persistence boundary without needing a device or a real Room database.

### Speaker 6 — Build, CI, and documentation

**Files:** `.github/workflows/phase2-validation.yml`, `docs/PHASE_2_MDD.md`, this guide.

Explain that CI builds/tests Android, analyzes/tests/builds Flutter, tests the backend, and opens the Android confirmation form in an AOSP emulator. Point to the passing [GitHub Actions run #24](https://github.com/Abdallah-ELfaramawy/team-10-expense-tracker/actions/runs/47373497965) and its Android and Flutter APK artifacts. Mention that `gradlew clean` was run before the code was pushed, so compiled output is not committed.

**Question to prepare for:** Why is `build/` absent from GitHub? Gradle can regenerate it; keeping generated outputs out of source control makes the repository smaller and the build reproducible.

## Shared questions for all speakers

- **What makes the assistant agentic?** The language model can choose the typed `propose_expense` function based on a user's request. The app validates the result and lets the user approve it; it is a human-reviewed agent, not an autonomous writer.
- **What is sent to Gemini?** Only the text the user enters and the selected currency. The local expense database is not uploaded. A request is sent only after the user checks the consent box.
- **Does the whole app need the internet?** No. Existing manual expense tracking and local Room storage work offline. AI generation needs the backend and internet; the Flutter companion needs the Android app installed for handoff.
- **What remains to demonstrate?** On a physical phone, install both APKs, send a draft from Flutter, review it in Android, tap Save, and confirm it appears in the expense list. The emulator smoke already verifies the link opens the confirmation form. Live Gemini remains unverified and must only be operated by an adult supervisor for an approved adult-only audience; do not claim a live call was tested.
- **What did each student contribute?** Each student should identify their own code/docs, name the commit or pull request they authored, explain one decision, and describe one challenge and its resolution. GitHub commit history is the evidence; do not invent meeting attendance or authorship.

## Personal reflection prompt

Each student should fill this out in their own words before the discussion:

1. My name and GitHub account:
2. Files or feature I personally changed:
3. My commit or pull-request link:
4. The technical choice I made and why:
5. A bug or challenge I faced and how I resolved it:
6. One limitation I would address next:
7. How my work connects to the other five parts:
