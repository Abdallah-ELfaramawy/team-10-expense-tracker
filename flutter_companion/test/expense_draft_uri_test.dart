import 'package:expense_tracker_companion/expense_draft_uri.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('buildExpenseDraftUri', () {
    test('creates the Android handoff contract and safely encodes fields', () {
      final uri = buildExpenseDraftUri(
        title: '  Lunch & tea  ',
        amount: 120.5,
        category: 'Food',
        note: 'Paid by cash & card',
      );

      expect(uri.scheme, 'expensetracker');
      expect(uri.host, 'expense');
      expect(uri.path, '/new');
      expect(uri.queryParameters, {
        'title': 'Lunch & tea',
        'amount': '120.5',
        'category': 'Food',
        'note': 'Paid by cash & card',
      });
    });

    test('omits an empty optional note', () {
      final uri = buildExpenseDraftUri(
        title: 'Taxi',
        amount: 80,
        category: 'Transport',
      );

      expect(uri.queryParameters.containsKey('note'), isFalse);
    });

    test('rejects invalid values before creating a URI', () {
      expect(
        () => buildExpenseDraftUri(title: ' ', amount: 10, category: 'Food'),
        throwsArgumentError,
      );
      expect(
        () => buildExpenseDraftUri(title: 'Taxi', amount: double.infinity, category: 'Transport'),
        throwsArgumentError,
      );
      expect(
        () => buildExpenseDraftUri(title: 'Taxi', amount: 10, category: 'Unknown'),
        throwsArgumentError,
      );
      expect(
        () => buildExpenseDraftUri(
          title: 'Taxi',
          amount: 10,
          category: 'Transport',
          note: 'x' * 501,
        ),
        throwsArgumentError,
      );
    });
  });
}
