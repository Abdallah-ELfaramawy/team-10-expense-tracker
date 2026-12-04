const expenseCategories = <String>[
  'Food',
  'Transport',
  'Bills',
  'Shopping',
  'Health',
  'Other',
];

Uri buildExpenseDraftUri({
  required String title,
  required double amount,
  required String category,
  String note = '',
}) {
  final cleanTitle = title.trim();
  final cleanNote = note.trim();

  if (cleanTitle.isEmpty || cleanTitle.length > 100) {
    throw ArgumentError.value(title, 'title', 'Must contain 1 to 100 characters.');
  }
  if (!amount.isFinite || amount <= 0) {
    throw ArgumentError.value(amount, 'amount', 'Must be a finite positive number.');
  }
  if (!expenseCategories.contains(category)) {
    throw ArgumentError.value(category, 'category', 'Choose a supported expense category.');
  }
  if (cleanNote.length > 500) {
    throw ArgumentError.value(note, 'note', 'Must not exceed 500 characters.');
  }

  return Uri(
    scheme: 'expensetracker',
    host: 'expense',
    path: '/new',
    queryParameters: {
      'title': cleanTitle,
      'amount': amount.toString(),
      'category': category,
      if (cleanNote.isNotEmpty) 'note': cleanNote,
    },
  );
}
