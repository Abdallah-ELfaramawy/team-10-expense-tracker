# Expense Tracker Flutter Companion

A small Flutter companion project for the native Expense Tracker Android app. It collects an expense draft and opens the Android app using the `expensetracker://expense/new` URI contract. The Android app validates the incoming draft and requires the user to review and save it.

## Requirements

- Flutter SDK with Dart 3.3 or later.
- Expense Tracker installed on an Android device or emulator.

## Run

From this directory:

```sh
flutter create --platforms=android --project-name expense_tracker_companion .
flutter pub get
flutter run
```

The Phase 2 GitHub Actions workflow generates the Android platform files, builds a debug APK, and uploads it as the `expense-tracker-flutter-companion-apk` artifact. If you do not want to install Flutter locally, download that artifact from the latest successful Phase 2 validation run, then install it beside the Expense Tracker APK on your Android device.

Enter a title, amount, category, and optional note, then tap **Review in Expense Tracker**. The companion does not write directly to Room and does not share the Android app's private database.

## Interoperability contract

```text
expensetracker://expense/new?title=Lunch&amount=120&category=Food&note=Team%20meal
```

Required query parameters are `title`, `amount`, and `category`. Supported categories are `Food`, `Transport`, `Bills`, `Shopping`, `Health`, and `Other`. `note` is optional. The Android receiver enforces input length limits and positive finite amounts. Receiving the URI opens a prefilled form; saving still requires explicit user confirmation.

## Scope

This is an interoperability demonstration, not a second expense database or a complete Flutter rewrite of the Android application. If course staff require shared records instead of cross-app handoff, the design needs a separately approved API/backend contract.
