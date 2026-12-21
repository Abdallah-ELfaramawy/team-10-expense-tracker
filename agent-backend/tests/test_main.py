import unittest

from app.main import parse_interaction, validate_proposal, validate_request


class RequestValidationTests(unittest.TestCase):
    def test_accepts_supported_request_and_trims_message(self):
        self.assertEqual(validate_request({"message": "  Lunch  ", "currency": "EGP"}), ("Lunch", "EGP"))

    def test_rejects_invalid_request_and_currency(self):
        for payload in (None, {"message": " "}, {"message": "Lunch", "currency": "XXX"}):
            with self.subTest(payload=payload), self.assertRaises(ValueError):
                validate_request(payload)


class FunctionCallTests(unittest.TestCase):
    def test_validates_and_normalizes_proposal(self):
        result = validate_proposal({"title": "  Lunch ", "amount": 120, "category": "Food", "note": " team "})
        self.assertEqual(result, {"title": "Lunch", "amount": 120.0, "category": "Food", "note": "team"})

    def test_rejects_invalid_model_arguments(self):
        invalid_arguments = (
            {"title": "Lunch", "amount": -1, "category": "Food"},
            {"title": "Lunch", "amount": 10, "category": "Other category"},
            {"title": "Lunch", "amount": True, "category": "Food"},
            {"title": "Lunch", "amount": 10, "category": "Food", "note": "x" * 501},
        )
        for arguments in invalid_arguments:
            with self.subTest(arguments=arguments), self.assertRaises(ValueError):
                validate_proposal(arguments)

    def test_turns_only_allowlisted_function_call_into_draft(self):
        result = parse_interaction({"steps": [
            {"type": "function_call", "name": "propose_expense", "arguments": {
                "title": "Taxi", "amount": 80, "category": "Transport"
            }}
        ]})
        self.assertEqual(result["draft"]["title"], "Taxi")
        self.assertEqual(result["draft"]["amount"], 80.0)

    def test_returns_model_clarification_without_a_draft(self):
        result = parse_interaction({"steps": [
            {"type": "model_output", "content": [{"type": "text", "text": "What was the amount?"}]}
        ]})
        self.assertIsNone(result["draft"])
        self.assertEqual(result["message"], "What was the amount?")


if __name__ == "__main__":
    unittest.main()
