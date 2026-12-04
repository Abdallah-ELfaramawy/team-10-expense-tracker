import 'package:flutter/material.dart' show Scrollable, TextField;
import 'package:flutter_test/flutter_test.dart';
import 'package:expense_tracker_companion/main.dart';

void main() {
  testWidgets('shows the draft form and Android handoff action', (tester) async {
    await tester.pumpWidget(const ExpenseCompanionApp());

    expect(find.text('Expense Companion'), findsOneWidget);
    expect(find.text('Draft an expense'), findsOneWidget);
    expect(find.text('Expense title'), findsOneWidget);
    expect(find.text('Review in Expense Tracker'), findsOneWidget);
  });

  testWidgets('button opens the validated draft URI with entered fields', (tester) async {
    Uri? launchedUri;
    await tester.pumpWidget(ExpenseCompanionApp(
      onLaunch: (uri) async {
        launchedUri = uri;
        return true;
      },
    ));

    await tester.enterText(find.byType(TextField).at(0), 'Lunch & tea');
    await tester.enterText(find.byType(TextField).at(1), '120.5');
    await tester.enterText(find.byType(TextField).at(2), 'Team meal');
    final handoffButton = find.text('Review in Expense Tracker');
    await tester.scrollUntilVisible(
      handoffButton,
      300,
      scrollable: find.byType(Scrollable).first,
    );
    await tester.tap(handoffButton);
    await tester.pumpAndSettle();

    expect(launchedUri, isNotNull);
    expect(launchedUri!.scheme, 'expensetracker');
    expect(launchedUri!.host, 'expense');
    expect(launchedUri!.path, '/new');
    expect(launchedUri!.queryParameters, {
      'title': 'Lunch & tea',
      'amount': '120.5',
      'category': 'Food',
      'note': 'Team meal',
    });
  });
}
