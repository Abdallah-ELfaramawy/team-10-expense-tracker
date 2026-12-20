# Expense Tracker AI Backend

A small local development service that uses Gemini function calling to prepare one expense draft. It uses Python's standard library only: no `pip install` or extra Python packages are needed. The backend never connects to Room and never saves an expense. Android validates the response and asks the user to review and confirm it before the local save.

## Age and account restriction

The Gemini API requires its users to be 18 or older and does not allow use as part of an API client directed to or likely to be accessed by people under 18. This project is being prepared for an adult-only audience. A developer under 18 must not create/use Gemini credentials or send live requests. Live demonstrations require an adult course supervisor to operate an institution-authorized backend for adult users, subject to the institution's approval. Never share that operator's key with students or put it in either mobile app. See [Gemini API Additional Terms](https://ai.google.dev/gemini-api/terms).

## Run locally

1. Install/use Python 3.11 or later.
2. For non-AI endpoint checks, no key is needed. Live Gemini use is unavailable to under-18 developers; only an adult course supervisor may configure the backend after approving the terms and adult-only audience. If you are under 18, do not create, use, or request their credentials, and do not trigger live Gemini requests.
3. In PowerShell, from this `agent-backend` directory, start the service:

   ```powershell
   python .\app\main.py
   ```

4. Check `http://localhost:8000/health`. It should return `{"status":"ok","service":"expense-tracker-agent"}`. Without an approved adult-operated provider configuration, the AI route returns `503` by design.
5. Build/run Android on the same computer's emulator. The default Android endpoint `http://10.0.2.2:8000` reaches the host computer from the Android emulator.

Run the backend's dependency-free unit tests from this directory with `python -m unittest discover -s tests -v`.

The default server listens only on `127.0.0.1` for local development. For a physical Android phone, set `HOST=0.0.0.0` in the local `.env`, set the Gradle property `agentApiBaseUrl` to the computer's LAN address (for example `-PagentApiBaseUrl=http://192.168.1.20:8000`), and allow the local server through the Windows firewall for the private network. Both devices must use the same Wi-Fi network.

## API

`POST /v1/expense-assistant`

```json
{"message":"Lunch for 120 EGP today","currency":"EGP"}
```

Successful proposal:

```json
{"draft":{"title":"Lunch","amount":120.0,"category":"Food","note":""},"message":"Review the proposed expense before saving it."}
```

If the model needs more information, `draft` is `null` and `message` asks for clarification. The backend validates arguments against the fixed category list and field limits. It does not execute the proposed action.

## Security and provider notes

- The Gemini API key stays in the backend `.env`; never put it in Android, Flutter, an APK, or GitHub.
- `APP_TOKEN` is currently compiled into Android as `BuildConfig.AGENT_API_TOKEN`. Anyone with the APK can extract it, so it is not a secret and does not secure a public backend. Do not rely on it for a public deployment; a real deployment needs an instructor-approved authentication and abuse-control design that does not embed shared credentials in the app.
- The app sends only the text the user enters and the selected currency. It does not upload the expense database.
- Gemini requests use `store=false`; this controls interaction storage, but it does not override the provider's API data-use terms. The current Gemini API free tier may use submitted content to improve Google products, so use synthetic demo entries unless your team has reviewed and accepted those terms.
- The backend's simple per-client and daily limits are not production abuse protection, and it has no user authentication. Do not expose it to the public internet as-is.
