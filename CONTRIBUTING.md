# Contributing to Campus Alert

Thanks for considering a contribution. This project is an emergency alert system for Philippine schools — the trigger path (the code that actually sends a lockdown/all-clear alert) has real safety stakes if it breaks or gets subtly compromised, so review requirements are stricter for that part of the codebase than for everything else.

## Welcome to the team! Here are our vision and goals:
**Vision**
- To learn as much as possible.
- Help students be more prepared.

**GOALS:**
- Be tested in an actual public school.
- Potentially propose it to the government.

Thats pretty much it, no more words needed. One of the reasons I made this project was because I was anxious both socially and academically for my future. Problems like school shootings didn't even occur to me that it would actually happen in the Philippines until it actually did. So we're here to do something about it. I am new to creating an open source project, so please take care of me and lets learn together while helping others.

## License

This project is licensed under **AGPL-3.0** (see `LICENSE`). By submitting a contribution, you agree your changes are licensed under the same terms. AGPL was chosen specifically so that anyone running a modified version of this system as a hosted service is required to share their modifications back — this prevents closed forks being resold to schools without contributing improvements back to the project.

## Two tiers of contribution

### 1. Open contributions (no special review requirements beyond normal code review)

- UI/UX work (Compose screens, layouts, styling)
- Student/teacher-facing feature screens
- Documentation
- Tests
- Non-trigger-path bug fixes

Feel free to open a PR directly for these. Normal review applies — clear commits, a description of what changed and why, and a reasonable chance someone else can understand it without you standing over their shoulder.

### 2. Sensitive trigger-path contributions (require maintainer approval — branch-protected)

This tier covers anything touching:
- Cloudflare Worker code (`/worker`) — JWT verification, allowlist/role checks, FCM/Semaphore dispatch logic
- Firebase Auth integration on the Android side
- Anything that determines **who can trigger an alert** or **how an alert gets verified and sent**

These paths are branch-protected — PRs touching these files require explicit maintainer (@Glass) approval before merge, regardless of how small the change looks. This isn't about distrust of contributors; it's that a subtle mistake in auth/verification logic is the one category of bug in this project where "looks correct" and "is correct" can diverge in ways that are easy to miss without deliberately checking against the threat model (forgery, replay, authorization bypass — see `ARCHITECTURE.md` section 3).

If you want to contribute here, opening an issue or discussion first is strongly encouraged before writing code — it's easier to align on the approach before investing time in an implementation that might need to change.

## Before you open a PR

1. **Read `ARCHITECTURE.md` first.** It explains the *why* behind major design decisions (why Cloudflare Workers instead of Firebase Cloud Functions, why SMS is co-primary not fallback, why JWTs instead of a shared secret, etc.) — this will save you from re-proposing something that was already considered and deliberately rejected.
2. **Check `DEVELOPMENT.md`** for environment setup and known tooling quirks.
3. **Run a secret scanner locally** before pushing if you've touched anything in `/worker` or added new config:
   ```bash
   gitleaks detect --source . -v
   ```
4. **Never commit real API keys or service account private keys.** Worker secrets go through `wrangler secret put`, never hardcoded in source. (Note: `google-services.json` is *not* a secret and is safe to commit — see `DEVELOPMENT.md`.)

## AI agent usage
 
Using AI tools (Claude, Copilot, ChatGPT, etc.) to help write your contribution is fine — that's not a concern in itself. What matters is the **size and reviewability of the PR you actually submit**.
 
A PR packed with large, sweeping AI-generated changes across many files is genuinely hard to review properly, regardless of whether the code is correct. Please:
 
- Keep PRs scoped to one logical change, the same as you would writing it by hand.
- Don't submit a large, unreviewed dump of agent output in one PR — break it into smaller pieces, or at minimum, read through and understand every line yourself before opening the PR.
- If an agent touched the trigger path (see below), review it with the same scrutiny you would your own code — an agent producing something that looks correct is not the same as it being correct.
This isn't about the tool — it's about not passing the reviewing burden downstream onto the maintainer.

*I made this with the help of ai, and I kinda agree.*

## Scope discipline

This project deliberately defers features to later phases rather than building everything at once (see `ARCHITECTURE.md` section 1 and the phase breakdown). If your PR adds something that isn't in the current phase's scope, expect a maintainer to ask whether it should be deferred — this isn't a rejection of the idea, just keeping the current vertical slice finishable before expanding.


## Questions

Open an issue, or reach out to the maintainer directly for anything touching the trigger path before you start writing code.
