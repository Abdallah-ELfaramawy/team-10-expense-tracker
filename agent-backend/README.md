# Expense Tracker AI Backend

A small local development service that uses Gemini function calling to prepare one expense draft. It uses Python's standard library only: no `pip install` or extra Python packages are needed. The backend never connects to Room and never saves an expense. Android validates the response and asks the user to review and confirm it before the local save.

## Run locally

1. Install/use Python 3.11 or later.
2. Copy `.env.example` to `.env` in this directory and add your Gemini API key. Keep `.env` private; Git ignores it.
3. In PowerShell, from this `agent-backend` directory, start the service:

   ```powershell
   python .\app\main.py
   ```

4. Check `http://localhost:8000/health`. It should return `{"status":"ok","service":"expense-tracker-agent"}`.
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
- The app sends only the text the user enters and the selected currency. It does not upload the expense database.
- Gemini requests use `store=false`; this controls interaction storage, but it does not override the provider's API data-use terms. The current Gemini API free tier may use submitted content to improve Google products, so use synthetic demo entries unless your team has reviewed and accepted those terms.
- This local backend has no user authentication or production rate limiting. Do not expose it to the public internet as-is.
