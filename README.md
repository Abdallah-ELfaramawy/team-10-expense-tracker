# Expense Tracker

A native Android expense tracking app built with Kotlin and Jetpack Compose. It supports expense management, monthly budgeting, category summaries, local persistence, and Android intents.

## Features

- Add, view, edit, and delete expenses.
- Assign expenses to categories and filter the list by category.
- Review total spending and a visual category breakdown for the current month.
- Set a monthly budget and see the amount used, remaining balance, or overspend.
- Change the display currency (EGP, USD, EUR, or SAR).
- Share an expense or spending summary with another app.
- Open a map app to search for a nearby ATM.
- Store expenses locally with Room and preferences with DataStore.

## Build and run

### Requirements

- JDK 17 recommended.
- Android SDK Platform 34 and Android Build Tools 34.0.0.
- An Android phone or emulator running Android 8.0 (API 26) or later.

Open the repository root in Android Studio and let Gradle sync. To build a debug APK from PowerShell at the repository root:

```powershell
.\gradlew.bat assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/ExpenseTracker-debug.apk`. To install it on a connected device with USB debugging enabled:

```powershell
.\gradlew.bat installDebug
```

On first build, Gradle may download the Gradle distribution and Android dependencies. Set the local Android SDK location in `local.properties` as `sdk.dir=...`; this machine-specific file is intentionally ignored by Git.

## Architecture

- **UI:** Compose owns the app screens, state presentation, dialogs, category filters, and navigation actions.
- **ViewModel:** `ExpenseViewModel` exposes Room and DataStore data as `StateFlow` and performs database and preference updates.
- **Expenses:** Room stores expense records. `ExpenseDao` provides observable queries and upsert/delete operations.
- **Preferences:** Preferences DataStore stores the selected currency and monthly budget.
- **XML interoperability:** `res/layout/view_budget_meter.xml` defines the budget progress meter. Compose embeds and updates it with `AndroidView`; the surrounding screen remains Compose.
- **Intents:** An explicit intent opens the details screen. Implicit intents share text and open a map search for ATMs.

See [the detailed project documentation](docs/PROJECT_DOCUMENTATION.md) for the package map, data flow, and implementation notes. The PDF edition is [available under `docs/`](docs/expense-tracker-documentation-v2.pdf).
The two-page abstract is available as [PDF](docs/abstract.pdf) and [LaTeX source](docs/abstract.tex); its ACM class file is included at `docs/acmart.cls`.
The [Phase 2 Mobile Design Document](docs/PHASE_2_MDD.md) maps the new rubric to the design, task split, current evidence, and remaining manual demonstrations.
The [Phase 2 presentation and contribution guide](docs/PHASE_2_PRESENTATION_GUIDE.md) gives each of six speakers an outline and an honest reflection template.
Phase 2 includes an Android draft receiver, the separate [Flutter companion](flutter_companion/README.md), and a development-only [AI backend](agent-backend/README.md). Gemini remains unverified live and is restricted to API users aged 18+ and API clients not directed to or likely accessed by under-18s. The Gemini API key stays on the backend; the separate `APP_TOKEN` currently compiled into Android is extractable from the APK and must not be treated as a secret.
The [latest successful GitHub Actions validation run](https://github.com/Abdallah-ELfaramawy/team-10-expense-tracker/actions/runs/47373497965) passed Android tests/build, Flutter analysis and five tests, backend tests, both APK builds, and an AOSP emulator smoke test that opened Android's expense confirmation form from a deep link. It publishes both APKs as downloadable artifacts. Saving the draft on a physical phone still needs a manual demonstration.

## Course rubric references

| Area | Implementation |
|---|---|
| Android UI concepts | Compose screens and dialogs; an XML progress meter embedded in Compose |
| Intents | Explicit details navigation; implicit share and geo search intents |
| Persistence | Room CRUD for expenses; DataStore for currency and budget |
| ACM abstract | Two-page abstract source and PDF are in `docs/`, with the ACM class file needed to rebuild it. |

## Main source layout

```text
app/src/main/java/com/example/expensetracker/
├── data/        Room entities/DAO/database and DataStore settings
├── ui/          Compose theme, expense dialog, formatting and intents
├── DetailsActivity.kt
├── ExpenseViewModel.kt
└── MainActivity.kt

app/src/main/res/
├── layout/view_budget_meter.xml
├── drawable/                 launcher icon vectors
└── mipmap*/                  launcher icon resources
```
