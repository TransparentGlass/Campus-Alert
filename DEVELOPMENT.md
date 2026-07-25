# Development Setup

This doc covers local environment setup, tooling quirks, and known pitfalls for working on Campus Alert. If you hit something confusing that isn't covered here, it's worth adding once you figure it out — that's the whole point of this file.

## Prerequisites

- **Android Studio** (recent stable channel) with Kotlin + Jetpack Compose support
- **Node.js** (for Wrangler / Cloudflare Worker tooling)
- **Wrangler CLI** — `npm install -g wrangler`
- A **Firebase project** with Auth (email/password provider enabled), Firestore, and FCM — Spark (free) plan is sufficient, no Blaze required
- A **Cloudflare account** (free tier, no card required) for Workers

## Project structure

- `/app` — Android app (Kotlin, Jetpack Compose, MVVM)
- `/worker` — Cloudflare Worker (JS, edge runtime) handling JWT verification, allowlist checks, and FCM/Semaphore dispatch

## Android setup

1. Clone the repo and open `/app` in Android Studio.
2. Add your own `google-services.json` to `app/` (see note below — this file is safe to share/commit, but each dev may want to point at their own Firebase project during development).
3. Sync Gradle.

**Firebase BoM / KTX note:** this project is on Firebase BoM 34.15.0+. KTX-suffixed artifacts (`firebase-messaging-ktx`, `firebase-firestore-ktx`, etc.) **no longer exist** as of BoM v34 — KTX functionality was merged into the base modules back in October 2023. If you're following an older tutorial or Stack Overflow answer that references `-ktx` artifacts, use the base module name instead (e.g. `firebase-messaging`, not `firebase-messaging-ktx`).

**`google-services.json` is not a secret.** It contains client-side app identification (package name, project ID, public API key) — Google's own docs confirm this is safe to commit and safe to have inside a decompiled APK. It grants no access on its own. The real access boundary is Firestore Security Rules + API key restrictions (locked to package name + SHA-1 fingerprint in Google Cloud Console), not keeping this file private.

## Worker setup

1. `cd worker`, `npm install`
2. Authenticate Wrangler: `wrangler login`
3. Set secrets (never hardcode these in the Worker source):
   ```bash
   wrangler secret put PRIVATE_API_KEY
   ```
4. Local dev: `wrangler dev`
5. Deploy: `wrangler deploy`
6. Debug: `wrangler tail`

*If the wrangler commands doesn't work, try npx wrangler [command]*


**Secrets vs. vars:** anything sensitive (API keys) goes through `wrangler secret put`, which stores it encrypted server-side and is never visible in `wrangler.toml` or the repo. Non-sensitive config (feature flags, environment names) can go in `wrangler.toml` under `[vars]` — but if you're ever unsure whether something counts as sensitive, default to a secret, not a var.

## Windows / PowerShell quirks

If you're on Windows, PowerShell aliases `curl` to `Invoke-WebRequest`, which uses different flag syntax and chokes on bash-style quoting (`-H "Content-Type: application/json"` style breaks). Two ways around it:
- Use `curl.exe` explicitly to get the real curl binary instead of the PowerShell alias.
- Or use native `Invoke-RestMethod` with single-quoted JSON bodies — avoids PowerShell/bash quoting-dialect mismatches entirely rather than fighting curl's syntax inside PowerShell.

## Testing the trigger path locally
### Set up
- Make sure you point the triggers to test school ids like TestSchool2 or TestSchool3
- You can create as much accounts you can like as long as you're in the test schools

1. Run the Worker locally via `wrangler dev`.
2. Press `t` in the terminal to run a tunnel. It will provide a temporary url to test out.
3. Change the url in the trigger function to the local url provided by the tunnel and run the app.
4. Log in via the app's login screen (real Firebase Auth, not mocked).
5. Trigger the panic button (hold-to-confirm gesture) — this fires a real OkHttp POST with the JWT attached.
6. Watch Worker logs live with `wrangler tail` (for a deployed Worker) or the `wrangler dev` console output (for local).
7. Confirm FCM delivery by checking `MyFirebaseMessagingService.onMessageReceived()` logs via `adb logcat` (see below).

*If you can't use logcat or adb (similar to mine), you can use breakpoints using debug and reading it through the search function*
## Logs

**Terminal `adb logcat` is the primary log viewer for this project**, not the Android Studio Logcat panel — the panel has a recurring `LogcatFilterParser` ANR bug that makes it unreliable for active debugging.
(at least for me)

Useful filters:
```bash
adb logcat | grep "CampusAlert"
adb logcat *:E   # errors only
```

## Reviewing PRs without Claude Desktop/Code

`gh` CLI is used as a free way to review PR diffs:
```bash
gh pr view <number>
gh pr diff <number>
```

## Known environment gotchas

- Firebase Dynamic Links shut down August 25, 2025 — not relevant to this project, since login uses `signInWithEmailAndPassword` directly, not Email Link auth (the only Auth feature that depended on Dynamic Links).
- Cloud Functions requires Blaze billing; this is why the backend lives on Cloudflare Workers instead. Firestore and FCM both work fine on the free Spark plan.
- Semaphore Requires money to send messages out, so that's still on hold until I get sponsorships.

## Secret scanning before you push

Before pushing to `main`, especially anything touching the Worker, run a secret scanner over your changes:
```bash
gitleaks detect --source . -v
```
or
```bash
trufflehog git file://. --only-verified
```
Note `--only-verified` filters to secrets TruffleHog could confirm are live — for a more thorough (higher false-positive) pass, also run without that flag. High-entropy hits that turn out to be hashes/checksums (e.g. a `computedHash` field) are common false positives — check the field name and length before treating a flagged string as a real secret.

## Community
We also have a place we can organize our issues in `linear.app`. You can download it on your desktop, ask questions, manage issues and such. Just let me know your email and i'll add you to the workspace. We can potentially create a discord server in the future if needed.
