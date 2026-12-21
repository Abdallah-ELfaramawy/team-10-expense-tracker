import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:url_launcher/url_launcher.dart';

import 'expense_draft_uri.dart';

void main() => runApp(const ExpenseCompanionApp());

typedef ExpenseUriLauncher = Future<bool> Function(Uri uri);

Future<bool> _launchExternally(Uri uri) =>
    launchUrl(uri, mode: LaunchMode.externalApplication);

class ExpenseCompanionApp extends StatelessWidget {
  const ExpenseCompanionApp({super.key, this.onLaunch});

  final ExpenseUriLauncher? onLaunch;

  @override
  Widget build(BuildContext context) {
    const forest = Color(0xFF123B35);
    return MaterialApp(
      title: 'Expense Tracker Companion',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: forest),
        useMaterial3: true,
        scaffoldBackgroundColor: const Color(0xFFF4F8F6),
      ),
      home: CompanionHome(onLaunch: onLaunch),
    );
  }
}

class CompanionHome extends StatefulWidget {
  const CompanionHome({super.key, this.onLaunch});

  final ExpenseUriLauncher? onLaunch;

  @override
  State<CompanionHome> createState() => _CompanionHomeState();
}

class _CompanionHomeState extends State<CompanionHome> {
  final _title = TextEditingController();
  final _amount = TextEditingController();
  final _note = TextEditingController();
  String _category = expenseCategories.first;
  bool _opening = false;

  @override
  void dispose() {
    _title.dispose();
    _amount.dispose();
    _note.dispose();
    super.dispose();
  }

  Future<void> _openAndroidDraft() async {
    final title = _title.text.trim();
    final amount = double.tryParse(_amount.text.trim());
    if (title.isEmpty || title.length > 100 || amount == null || !amount.isFinite || amount <= 0) {
      _showMessage('Enter a title and a valid positive amount.');
      return;
    }

    setState(() => _opening = true);
    final uri = buildExpenseDraftUri(
      title: title,
      amount: amount,
      category: _category,
      note: _note.text,
    );

    try {
      final opened = await (widget.onLaunch ?? _launchExternally)(uri);
      if (!opened && mounted) _showMessage('Expense Tracker could not be opened. Is it installed?');
    } on PlatformException {
      if (mounted) _showMessage('Could not open Expense Tracker on this device.');
    } finally {
      if (mounted) setState(() => _opening = false);
    }
  }

  void _showMessage(String message) {
    ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    return Scaffold(
      appBar: AppBar(
        title: const Text('Expense Companion'),
        backgroundColor: Colors.transparent,
      ),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(20, 12, 20, 28),
        children: [
          Container(
            padding: const EdgeInsets.all(22),
            decoration: BoxDecoration(
              gradient: const LinearGradient(
                colors: [Color(0xFF123B35), Color(0xFF167A6E)],
                begin: Alignment.topLeft,
                end: Alignment.bottomRight,
              ),
              borderRadius: BorderRadius.circular(24),
            ),
            child: const Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Icon(Icons.account_balance_wallet_outlined, color: Colors.white, size: 32),
                SizedBox(height: 18),
                Text('Draft an expense', style: TextStyle(color: Colors.white, fontSize: 23, fontWeight: FontWeight.bold)),
                SizedBox(height: 6),
                Text('Review and save it in the Android app.', style: TextStyle(color: Color(0xFFD9F4EB))),
              ],
            ),
          ),
          const SizedBox(height: 22),
          TextField(
            controller: _title,
            textCapitalization: TextCapitalization.sentences,
            maxLength: 100,
            decoration: const InputDecoration(labelText: 'Expense title', prefixIcon: Icon(Icons.edit_outlined), border: OutlineInputBorder()),
          ),
          const SizedBox(height: 12),
          TextField(
            controller: _amount,
            keyboardType: const TextInputType.numberWithOptions(decimal: true),
            decoration: const InputDecoration(labelText: 'Amount', prefixIcon: Icon(Icons.payments_outlined), suffixText: 'EGP', border: OutlineInputBorder()),
          ),
          const SizedBox(height: 18),
          DropdownButtonFormField<String>(
            value: _category,
            decoration: const InputDecoration(labelText: 'Category', prefixIcon: Icon(Icons.category_outlined), border: OutlineInputBorder()),
            items: expenseCategories.map((category) => DropdownMenuItem(value: category, child: Text(category))).toList(),
            onChanged: (value) => setState(() => _category = value ?? expenseCategories.first),
          ),
          const SizedBox(height: 18),
          TextField(
            controller: _note,
            maxLength: 500,
            maxLines: 2,
            decoration: const InputDecoration(labelText: 'Note (optional)', prefixIcon: Icon(Icons.notes_outlined), border: OutlineInputBorder()),
          ),
          const SizedBox(height: 12),
          FilledButton.icon(
            onPressed: _opening ? null : _openAndroidDraft,
            icon: _opening
                ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
                : const Icon(Icons.open_in_new),
            label: const Text('Review in Expense Tracker'),
            style: FilledButton.styleFrom(padding: const EdgeInsets.symmetric(vertical: 16), backgroundColor: colors.primary),
          ),
          const SizedBox(height: 10),
          Text(
            'The companion only sends a draft. The Android app validates it and asks you to confirm before it is saved.',
            textAlign: TextAlign.center,
            style: Theme.of(context).textTheme.bodySmall?.copyWith(color: colors.onSurfaceVariant),
          ),
        ],
      ),
    );
  }
}
