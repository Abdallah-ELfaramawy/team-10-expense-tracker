# Expense Tracker - Phase 2 Mobile Design Document

**Status:** Android, Flutter, backend, and AOSP emulator checks pass in GitHub Actions run [#24](https://github.com/Abdallah-ELfaramawy/team-10-expense-tracker/actions/runs/47373497965). The workflow publishes both APKs. CI verifies Android draft parsing, Flutter URI construction and button behavior, and that Android opens the confirmation form from the deep link. Live Gemini remains unverified; its API requires an 18+ API user and disallows API clients likely to be accessed by under-18s. A human still needs to review and save the received draft on a physical phone. Individual contribution evidence and reflections must be supplied by the students themselves.
**Document purpose:** Plan work against the Phase 2 grading rubric and provide an implementation and review checklist.
**MDD interpretation:** This document uses MDD to mean *Mobile Design Document*.

The six-speaker outline and per-student reflection template are in [the Phase 2 presentation guide](PHASE_2_PRESENTATION_GUIDE.md).

## 1. Phase 2 goals

Phase 2 extends the existing Android expense tracker with three group deliverables: an agentic AI feature (5%), a Flutter project that integrates with the Android app (5%), and automated tests (5%). Individual grading also includes contribution evidence (1%) and each student's reflection/presentation (4%).

The existing Kotlin and Jetpack Compose application remains the primary product. Phase 2 should add the new capabilities without replacing the working offline expense workflow.

## 2. Current baseline

The current repository contains a native Android app with:

- Kotlin, Jetpack Compose, and two Android activities.
- Room expense storage with observable DAO queries and `@Upsert`/delete operations.
- Preferences DataStore for display currency and monthly budget.
- Expense summaries, categories, monthly budget UI, and a small XML budget meter embedded in Compose.
- Android Intents for opening expense details, sharing text, and launching an ATM map search.

Phase 2 additions include a standalone Flutter draft companion, an Android deep-link receiver with validation and a confirmation form, an AI assistant UI/client, a Gemini function-calling backend implemented with Python's standard library, Android JUnit/Mockito unit tests, backend unit tests, three Flutter deep-link contract tests, and two Flutter widget tests. GitHub Actions run [#24](https://github.com/Abdallah-ELfaramawy/team-10-expense-tracker/actions/runs/47373497965) passes Android, Flutter, backend, and AOSP emulator jobs and publishes both debug APKs. The emulator smoke verifies that the deep link opens Android's confirmation form; it does not confirm a save to Room. There are no instrumented Espresso tests. No live Gemini call or physical-device save has been verified. This workstation has no local Flutter SDK, Android emulator, or connected device.

## 3. Rubric-to-deliverable mapping

| Rubric item | Planned deliverable | Evidence for review |
|---|---|---|
| Agentic Support - 5% | An in-app expense assistant that interprets a natural-language request, proposes a structured expense action, and performs the write only after user confirmation. | Demonstration, architecture diagram, prompt/tool definitions, failure and privacy handling. |
| Flutter - 5% | A separate Flutter companion project that interoperates with the Android app through a small documented integration contract. | Flutter source, setup steps, demo flow, and Android/Flutter integration evidence. |
| Stretch tests - 5% | JUnit unit tests plus Mockito-based tests; add Espresso UI smoke tests if time and environment permit. | Test source under `app/src/test` and `app/src/androidTest`, plus passing test output. |
| Contribution Evidence - 1% | Each student owns and commits a reviewable part of the work using their GitHub account. | GitHub commits, pull requests or clearly scoped commits, and meeting notes if requested. |
| Individual Reflection / Presentation - 4% | Each student explains their implementation and answers questions about the whole system. | Short individual explanation, demo responsibility, and understanding of data flow and trade-offs. |

### Current implementation status

| Area | Status | Remaining work |
|---|---|---|
| Flutter-to-Android draft | Flutter analysis, three URI contract tests, two widget tests, Android parser tests, and companion APK build pass in CI; AOSP emulator opens Android confirmation form | On a physical phone, verify the values, tap Save, and confirm the item appears in the Room-backed list. |
| Android draft validation/confirmation | Implemented and Android build passes | Manually exercise accepted and rejected URIs on a device/emulator. |
| AI assistant flow | Compose UI, Android client, allow-listed function schema, and standard-library Python backend implemented | Adult course supervisor must approve terms/audience and operate live Gemini for adult users; no under-18 developer should create/use API credentials or trigger live requests. |
| JUnit/Mockito | Nine tests pass locally and in CI across URI parsing, shared draft validation, and DAO save/rejection behavior | Add further coverage for new domain behavior if the team expands scope. |
| Automated CI | Android, Flutter (analysis, URI/widget tests, APK), backend, and AOSP emulator handoff smoke all pass in [run #24](https://github.com/Abdallah-ELfaramawy/team-10-expense-tracker/actions/runs/47373497965) | Keep the workflow green as changes are submitted. |
| Espresso | Not implemented | Optional/remaining, depending on time and emulator availability. |
| Six-person contribution/presentation evidence | Not a code feature | Team must create individual commits and prepare each presentation. |

## 4. Proposed system design

### 4.1 Agentic Expense Assistant

**User story:** As a user, I can say or type a request such as “Add 120 EGP for lunch today,” review the parsed fields, edit them, and explicitly approve saving the expense.

**Interaction flow:**

1. The user opens an **AI Assistant** entry from the home screen and submits text.
2. The app sends only that request to the configured model service. It does not send the full expense database by default.
3. The assistant returns a structured proposal: title, numeric amount, currency label, category, date, and optional note. It may ask a follow-up question if a required field is missing or ambiguous.
4. The app validates the proposal using the same rules as the expense form and displays a confirmation/edit screen.
5. Only after the user taps **Save expense** does the existing ViewModel/Room path persist it.
6. The UI reports success or a recoverable error. The ordinary manual add/edit flow remains available if the service is offline.

**Agent boundary:** The model may propose a single, allow-listed action (`propose_expense`) with typed fields. It may not directly access Room, delete or edit existing records, change settings, launch arbitrary intents, or save without confirmation. Treat model output as untrusted input and validate it locally.

**Service boundary:** If a hosted model is used, call it through a small backend/proxy that stores the API secret outside the Android and Flutter repositories. Never ship a private API key in the APK or commit one to GitHub. The Android app calls a narrow endpoint and maps its response to a local proposal model. If the team chooses an on-device model instead, document model size, supported devices, and offline behavior before implementation.

**Fallback and privacy:** AI is optional. Manual expense entry and all current local features must continue to work without a network connection. Show when a request will be sent to an external service; send only the user-submitted text needed for parsing. Do not log raw prompts or financial records in production logs.

### 4.2 Flutter companion and Android interoperability

**Working interpretation:** “Support of Flutter as an outside project” is ambiguous. Until the instructor clarifies it, the proposed minimum is a separate Flutter companion app that launches a documented Android feature through a narrow Android entry point. It will not duplicate the entire native app.

**Proposed demo:** The Flutter app presents a small companion screen and can open the Android app to its expense summary or a prefilled expense draft. Use a documented URI/deep-link contract, for example `expensetracker://expense/new?title=Lunch&amount=120&category=Food`. The native app validates all incoming values and asks the user to confirm before saving. Do not trust values merely because they came from the companion app.

**Android changes expected:** Add a dedicated deep-link handler/activity or route in the existing application, declare only the required intent filter, validate incoming URI parameters, and route the validated draft into the existing Compose form. Keep the app's current launcher behavior and internal explicit-intent navigation intact.

**Flutter project expected:** Add a separate directory such as `flutter_companion/` with a README explaining prerequisites, launch steps, supported URI contract, and the demo scenario. Keep Flutter SDK/plugin versions recorded and avoid adding unrelated features.

**Alternative if the instructor expects shared data:** If “outside project” means both clients must read/write the same expenses directly, a deep link is not sufficient because a Flutter app cannot safely share the Android app's private Room database. Ask whether a small REST backend is required before designing that larger scope; do not silently introduce cloud storage or user accounts.

### 4.3 Test design

#### JUnit unit tests

Extract deterministic calculations and validation into small testable functions if needed. Cover:

- Empty/whitespace titles, valid amounts, zero, negative, and non-numeric amounts.
- Monthly filtering at the first day/month boundary and totals by category.
- Budget progress, remaining amount, and over-budget state.
- Any structured assistant-response parsing and rejection of invalid or incomplete output.

#### Mockito tests

Use JUnit with Mockito (and coroutine test utilities if coroutine-based ViewModel behavior is tested) to verify that:

- Saving a new expense invokes the DAO upsert once with the expected fields.
- Editing preserves the existing ID and updates the expected fields.
- Deleting calls the DAO delete path.
- Assistant cancellation or invalid model output never calls the save path; confirmation does.

Prefer testing a small use-case/repository boundary or a ViewModel with injected dependencies. The current `ExpenseViewModel` constructs Room and DataStore directly, so Phase 2 may introduce constructor-injected interfaces to make behavior mockable. Keep this refactor narrow and preserve app behavior.

#### Optional Espresso smoke tests

If the team has a stable emulator, automate one high-value UI path: add an expense, verify it appears in the list, open details, and delete it. Add a budget-screen smoke test if time permits. Espresso is a stretch item; the rubric's minimum is JUnit plus Mockito or Espresso.

### 4.4 Architecture after Phase 2

```text
Compose Android UI             Flutter companion
       |                              |
       | manual entry                 | validated deep link
       v                              v
ExpenseViewModel <--- AI proposal screen / link router
       |
       +--> Expense DAO --> Room
       +--> SettingsStore --> DataStore
       +--> Assistant client --> model service (optional network)
```

The proposed assistant returns a draft to the Android UI; it does not write directly to Room. The Flutter integration is a separate client and reaches the Android app only through the agreed contract unless the instructor specifies a shared backend.

## 5. Non-functional requirements

- Preserve offline manual expense entry, local Room persistence, and all current features.
- AI failure, no network, malformed output, and unavailable services must not block manual use.
- No model-generated action writes data without an explicit user confirmation.
- Validate all assistant responses and all incoming Flutter/deep-link parameters on-device.
- Keep API secrets out of source control and client binaries.
- Show clear loading, success, empty, and error states.
- Keep the Android Compose app as the primary app and make Flutter interoperability demonstrable and documented.

## 6. Proposed six-person work split

Assign one owner per workstream and pair-review the integration points. Replace “Member” labels with actual names after the team agrees on ownership.

| Owner | Workstream | Primary outputs |
|---|---|---|
| Member 1 | AI assistant UI and confirmation flow | Compose assistant entry, proposal/edit/confirm UI, cancellation states. |
| Member 2 | AI service and safety boundary | Request/response models, service client or backend integration, validation, error handling, secret configuration notes. |
| Member 3 | Flutter companion | Separate Flutter project, companion screen, deep-link launch, setup README, working demo. |
| Member 4 | Android interoperability | Deep-link/URI handling, validation, safe route to prefilled expense form, regression of existing intents/navigation. |
| Member 5 | JUnit and Mockito test suite | Testable domain logic, unit and mock-based tests, reproducible test commands and results. |
| Member 6 | Integration, UX review, and release evidence | Cross-feature review, Espresso smoke test if feasible, docs/demo checklist, GitHub integration and final build verification. |

All members should make commits for their own work and be able to explain the end-to-end flow. Integration work must not become the only visible contribution for Member 6; they should also own a reviewable implementation or test artifact.

## 7. Milestones and exit criteria

1. **Scope lock:** Confirm with the instructor what “Flutter as an outside project” means and whether a hosted LLM is allowed. The current prototype uses a separate Flutter companion with a deep link and a local Gemini backend; keep it as a prototype until the course interpretation is confirmed.
2. **Contracts first:** The current draft contracts are `POST /v1/expense-assistant` for an AI proposal and `expensetracker://expense/new?...` for Flutter-to-Android handoff. Review the example payloads and invalid-input behavior with the team and instructor.
3. **Parallel implementation:** Build the assistant flow, Flutter spike, and testable domain boundary in separate branches. Keep existing Android manual flows usable.
4. **Integration:** Merge changes in small pull requests; test deep-link validation, user confirmation, offline fallback, and Room persistence.
5. **Release candidate:** Android JUnit/Mockito tests and APK build, Flutter analysis/widget test, and backend unit tests pass in CI. Manually demonstrate Flutter handoff and live AI on a device/emulator, and update README/documentation with that evidence.
6. **Submission:** Push the agreed final commit to the same GitHub repository and `main` branch before the deadline specified by the instructor. Verify the commit visible on GitHub is the intended submission head.

**Definition of done:** All three 5% group deliverables have runnable evidence; the native app's existing features still work; tests pass with documented commands; no secrets are committed; six members have visible contribution evidence; and each member can explain their part and the overall architecture.

## 8. Risks and decisions to resolve

| Question or risk | Proposed response |
|---|---|
| What does “Flutter as an outside project” require? | Confirm with the instructor before choosing deep-link interoperability versus a shared REST backend. |
| Which LLM and hosting are allowed? | Confirm cost, network, privacy, and account constraints. Keep provider access behind an interface. |
| API key leakage in a mobile client | Do not embed a private key in Android/Flutter; use a backend or an instructor-approved safe alternative. |
| LLM gives wrong expense fields | Display a review/edit confirmation screen; validate locally; never save autonomously. |
| Flutter or Android SDK downloads exceed available bandwidth | Confirm required tooling early, pin versions, and avoid duplicate SDK installations. |
| Emulator/device unavailable for Espresso | Keep JUnit/Mockito as the required automated evidence and document any UI test environment limitation. |
| Scope overload | Prioritize a small, demonstrable agent workflow, a narrow Flutter integration, and reliable tests over broad AI chat or a full second app. |

## 9. Suggested presentation path

Demonstrate one connected scenario: launch the Flutter companion and open an Android expense draft; enter another expense manually; ask the AI assistant to prepare a draft; correct and confirm it; show the resulting Room-backed list and monthly budget; then run or show test results proving validation and persistence behavior.

Clearly label planned features as planned until they are implemented and demonstrated. Do not claim cloud sharing, currency conversion, autonomous writes, or completed test coverage unless the final build actually provides them.
