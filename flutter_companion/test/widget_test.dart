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
}
