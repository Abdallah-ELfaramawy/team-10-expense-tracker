"""Dependency-free development API for the Gemini expense assistant."""

from __future__ import annotations

import hmac
import json
import math
import os
import sys
import threading
import time
from collections import defaultdict, deque
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen


def load_local_env() -> None:
    """Read simple KEY=VALUE entries without adding a dotenv dependency."""
    env_path = Path(__file__).resolve().parents[1] / ".env"
    try:
        lines = env_path.read_text(encoding="utf-8").splitlines()
    except FileNotFoundError:
        return
    for line in lines:
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        os.environ.setdefault(key.strip(), value.strip().strip("\"'"))


load_local_env()

HOST = os.getenv("HOST", "127.0.0.1")
PORT = int(os.getenv("PORT", "8000"))
MODEL = os.getenv("GEMINI_MODEL", "gemini-3.8-flash")
# Optional second model tried when the primary one stays overloaded (HTTP 503 etc.).
FALLBACK_MODEL = os.getenv("GEMINI_FALLBACK_MODEL", "").strip()
GEMINI_RETRIES = int(os.getenv("GEMINI_RETRIES", "3"))
# Temporary Google-side errors worth retrying: rate limit, internal, overloaded, deadline.
RETRYABLE_STATUS = {429, 500, 503, 504}
GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/interactions"
CATEGORIES = {"Food", "Transport", "Bills", "Shopping", "Health", "Other"}
CURRENCIES = {"EGP", "USD", "EUR", "SAR"}
MAX_BODY_BYTES = 12_000

# Deployment protections. The app sends APP_TOKEN in the X-App-Token header.
APP_TOKEN = os.getenv("APP_TOKEN", "").strip()
RATE_LIMIT_PER_MINUTE = int(os.getenv("RATE_LIMIT_PER_MINUTE", "10"))
DAILY_LIMIT = int(os.getenv("DAILY_LIMIT", "500"))
TRUST_PROXY = os.getenv("TRUST_PROXY", "0") == "1"

_limit_lock = threading.Lock()
_recent: dict[str, deque] = defaultdict(deque)
_daily = {"day": "", "count": 0}


def allow_request(client_id: str, now: float | None = None) -> bool:
    """Per-client sliding-minute limit plus a global daily cap that protects the API quota."""
    now = time.time() if now is None else now
    today = time.strftime("%Y-%m-%d", time.gmtime(now))
    with _limit_lock:
        if _daily["day"] != today:
            _daily["day"], _daily["count"] = today, 0
        if _daily["count"] >= DAILY_LIMIT:
            return False
        window = _recent[client_id]
        while window and now - window[0] > 60:
            window.popleft()
        if len(window) >= RATE_LIMIT_PER_MINUTE:
            return False
        window.append(now)
        _daily["count"] += 1
        return True


def token_ok(supplied: str) -> bool:
    return bool(APP_TOKEN) and hmac.compare_digest(supplied.encode("utf-8"), APP_TOKEN.encode("utf-8"))

SYSTEM_GUIDANCE = """You are an expense-entry assistant. Prepare at most one expense draft from the user's request.
Use only these categories: Food, Transport, Bills, Shopping, Health, Other. The selected display currency is provided; do not convert values.
Do not invent a missing amount or title. If required information is missing or ambiguous, ask one concise clarification and do not call the function.
Never claim an expense was saved. The Android user must review and confirm the draft before local storage changes."""

PROPOSE_EXPENSE_TOOL = {
    "type": "function",
    "name": "propose_expense",
    "description": (
        "Prepare one expense draft from the user's request. Do not claim it was saved. "
        "If required information is missing or ambiguous, ask for clarification instead."
    ),
    "parameters": {
        "type": "object",
        "properties": {
            "title": {"type": "string", "description": "Short expense title, at most 100 characters."},
            "amount": {"type": "number", "description": "Positive amount in the selected display currency. Do not convert currencies."},
            "category": {"type": "string", "enum": sorted(CATEGORIES)},
            "note": {"type": "string", "description": "Optional note, at most 500 characters."},
        },
        "required": ["title", "amount", "category"],
    },
}


def json_bytes(value: object) -> bytes:
    return json.dumps(value, ensure_ascii=False).encode("utf-8")


def validate_request(payload: object) -> tuple[str, str]:
    if not isinstance(payload, dict):
        raise ValueError("The request body must be a JSON object.")
    message = payload.get("message")
    currency = payload.get("currency", "EGP")
    if not isinstance(message, str) or not message.strip() or len(message) > 1_000:
        raise ValueError("Message must contain 1 to 1,000 characters.")
    if not isinstance(currency, str) or currency not in CURRENCIES:
        raise ValueError("Currency must be EGP, USD, EUR, or SAR.")
    return message.strip(), currency


def validate_proposal(arguments: object) -> dict[str, object]:
    if not isinstance(arguments, dict):
        raise ValueError("The model returned invalid tool arguments.")
    title = arguments.get("title")
    amount = arguments.get("amount")
    category = arguments.get("category")
    note = arguments.get("note", "")
    if not isinstance(title, str) or not title.strip() or len(title.strip()) > 100:
        raise ValueError("The model returned an invalid title.")
    if isinstance(amount, bool) or not isinstance(amount, (int, float)):
        raise ValueError("The model returned an invalid amount.")
    try:
        amount = float(amount)
    except (OverflowError, ValueError):
        raise ValueError("The model returned an invalid amount.") from None
    if not math.isfinite(amount) or amount <= 0:
        raise ValueError("The model returned an invalid amount.")
    if not isinstance(category, str) or category not in CATEGORIES:
        raise ValueError("The model returned an invalid category.")
    if not isinstance(note, str) or len(note) > 500:
        raise ValueError("The model returned an invalid note.")
    return {
        "title": title.strip(),
        "amount": float(amount),
        "category": category,
        "note": note.strip(),
    }


def parse_interaction(interaction: dict[str, object]) -> dict[str, object]:
    steps = interaction.get("steps", [])
    if isinstance(steps, list):
        for step in steps:
            if not isinstance(step, dict):
                continue
            if step.get("type") == "function_call" and step.get("name") == "propose_expense":
                return {
                    "draft": validate_proposal(step.get("arguments")),
                    "message": "Review the proposed expense before saving it.",
                }

        for step in reversed(steps):
            if not isinstance(step, dict) or step.get("type") != "model_output":
                continue
            content = step.get("content", [])
            if isinstance(content, list):
                for block in content:
                    if isinstance(block, dict) and block.get("type") == "text" and isinstance(block.get("text"), str):
                        return {"draft": None, "message": block["text"][:500]}

    return {"draft": None, "message": "Please clarify the expense title, amount, or category."}


def request_gemini(message: str, currency: str) -> dict[str, object]:
    api_key = os.getenv("GEMINI_API_KEY", "").strip()
    if not api_key:
        raise RuntimeError("The AI service has no GEMINI_API_KEY configured.")

    models = [MODEL] + ([FALLBACK_MODEL] if FALLBACK_MODEL and FALLBACK_MODEL != MODEL else [])
    last_status = None
    interaction = None
    for model in models:
        body = {
            "model": model,
            "input": f"Selected display currency: {currency}. User request: {message}",
            "system_instruction": SYSTEM_GUIDANCE,
            "tools": [PROPOSE_EXPENSE_TOOL],
            "store": False,
        }
        for attempt in range(max(1, GEMINI_RETRIES)):
            request = Request(
                GEMINI_URL,
                data=json_bytes(body),
                headers={"Content-Type": "application/json", "x-goog-api-key": api_key},
                method="POST",
            )
            try:
                with urlopen(request, timeout=45) as response:
                    interaction = json.loads(response.read())
                break
            except HTTPError as error:
                last_status = error.code
                if error.code not in RETRYABLE_STATUS:
                    raise RuntimeError(f"Gemini API returned HTTP {error.code}.") from error
                print(f"Gemini {model} returned HTTP {error.code} (attempt {attempt + 1}); retrying.")
                if attempt + 1 < GEMINI_RETRIES:
                    time.sleep(min(8.0, 1.0 * 2 ** attempt))  # 1s, 2s, 4s...
            except (URLError, TimeoutError, json.JSONDecodeError) as error:
                # Log the real cause (no API key or user text) so Railway logs show what failed.
                print(f"Gemini {model} request failed: {type(error).__name__}: {error}")
                raise RuntimeError("Could not reach Gemini. Check the backend internet connection and API key.") from error
        if interaction is not None:
            break
    if interaction is None:
        raise RuntimeError(
            f"Gemini is busy right now (HTTP {last_status}). Please try again in a minute."
        )
    if not isinstance(interaction, dict):
        raise RuntimeError("Gemini returned an invalid response.")
    return parse_interaction(interaction)


class AgentRequestHandler(BaseHTTPRequestHandler):
    server_version = "ExpenseTrackerAgent/1.0"

    def send_json(self, status: int, payload: object) -> None:
        encoded = json_bytes(payload)
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(encoded)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(encoded)

    def do_GET(self) -> None:
        if self.path == "/health":
            self.send_json(200, {"status": "ok", "service": "expense-tracker-agent"})
        else:
            self.send_json(404, {"detail": "Not found."})

    def do_POST(self) -> None:
        if self.path != "/v1/expense-assistant":
            self.send_json(404, {"detail": "Not found."})
            return
        if APP_TOKEN and not token_ok(self.headers.get("X-App-Token", "")):
            self.send_json(401, {"detail": "Unauthorized."})
            return
        client_id = self.client_address[0]
        if TRUST_PROXY:
            forwarded = self.headers.get("X-Forwarded-For", "")
            client_id = forwarded.split(",")[0].strip() or client_id
        if not allow_request(client_id):
            self.send_json(429, {"detail": "Too many requests. Please try again later."})
            return
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if length <= 0 or length > MAX_BODY_BYTES:
                raise ValueError("Request body is empty or too large.")
            payload = json.loads(self.rfile.read(length))
            message, currency = validate_request(payload)
        except (ValueError, json.JSONDecodeError, UnicodeDecodeError):
            self.send_json(400, {"detail": "Invalid request. Check message, currency, and JSON format."})
            return

        try:
            self.send_json(200, request_gemini(message, currency))
        except RuntimeError as error:
            status = 503 if "GEMINI_API_KEY" in str(error) else 502
            self.send_json(status, {"detail": str(error)})

    def log_message(self, format: str, *args: object) -> None:
        # Avoid writing request text or response bodies to console logs.
        super().log_message(format, *args)


if __name__ == "__main__":
    if HOST not in ("127.0.0.1", "localhost") and not APP_TOKEN:
        sys.exit("Refusing to listen on a public interface without APP_TOKEN set.")
    server = ThreadingHTTPServer((HOST, PORT), AgentRequestHandler)
    print(f"Expense Tracker AI backend listening at http://{HOST}:{PORT}")
    print("Set GEMINI_API_KEY in this terminal before launch; keep it out of source control.")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nStopping backend.")
    finally:
        server.server_close()
