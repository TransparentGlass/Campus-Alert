# ARCHITECTURE.md


# Campus Alert — Architecture

This document explains **what the system is made of, why it's structured this way, and how a request actually moves through it.** It's written for a new developer joining the project, so it front-loads *why* over *what* wherever the reasoning isn't obvious from the code alone.

---

## 1. What this is

Campus Alert is a native Android emergency alert system for Philippine schools, built in direct response to the June 2026 Tacloban school shooting.

**Core design principle:** the value isn't "notify people a shooting started" — gunfire is its own alert. The actual value is **certainty management**: getting a fast, verified lockdown signal out, and eventually a verified all-clear. This is why speed and reliability of the trigger path are prioritized over feature richness, and it's the lens to use when evaluating any new feature request against current scope.

**Information** is the key of the game. The more information we have from the people, the more we can manage. Think of the responders that will be using this application, the parents that will be contacted when an emergency comes, the teachers that are able to inform the students when it's safe and not safe.

---

## 2. System-level architecture

Three independently-deployable pieces, each with its own failure mode:

```mermaid
graph LR
    A[Android App<br/>Kotlin / Jetpack Compose] -- HTTPS POST<br/>JWT in header --> B[Cloudflare Worker<br/>JS, edge runtime]
    B -- HTTP API call --> C[Firebase Cloud Messaging]
    B -- HTTP API call --> D[Semaphore SMS<br/>Phase 1]
    C -- push notification --> A
    D -- SMS<br/>no app/internet needed --> E[Any phone]
```

**Why three separate pieces, not one backend service:**

* The **app** and the **Worker** fail independently. The app can be fully functional while the Worker is down, and vice versa.
* **FCM** and **Semaphore** are both external services the Worker depends on but doesn't control. Either can degrade independently — which is exactly why SMS is co-primary rather than a fallback: waiting to detect FCM failure before trying SMS costs seconds you don't have in a panic scenario. Both fire together, unconditionally.

**Known single point of failure:** the Cloudflare Worker itself. If it's down, nothing fires — no auth check, no FCM call, no SMS call. This is an accepted risk at current scale, not a solved problem. Worth revisiting if/when the project scales beyond a single pilot school.

### Why Cloudflare Workers instead of Firebase Cloud Functions

Cloud Functions requires Firebase's Blaze (pay-as-you-go) billing plan. Attempting to activate it hit an unresolved Google billing error, followed by a mandatory upfront fraud-prevention payment — not worth the cost for a student project. FCM and Firestore both work fine on the free Spark plan; only Cloud Functions (server-side compute) needs Blaze. Cloudflare Workers fill that compute gap for free, calling FCM/Semaphore via their HTTP APIs directly instead of via Firebase Admin SDK (which needs Node APIs Workers don't have).

### Why SMS is co-primary, not a fallback

Push (FCM) requires wifi or mobile data to be *on*. It's common for students in this context to have mobile data switched off. SMS rides the baseband/SIM connection regardless of wifi/data state, so it's dispatched at the same time as the push, not after a timeout.

### Why Semaphore (not native `SmsManager`, not a phone-relay mesh)

Semaphore is a Philippines SMS gateway API. Routing through it instead of a phone's own SIM avoids carrier anti-spam throttling on a single number sending hundreds of texts, and avoids Play Store's lockdown on `RECEIVE_SMS`/`READ_SMS` permissions. A phone-to-phone mesh relay was explicitly considered and rejected: it hits the same permission wall unless the app is the default SMS handler, plus introduces spoofing/trust-chain problems and worse reliability than centralized dispatch.

* Uses the `/priority` endpoint (bypasses queue) — not `/otp` (OTP-only) or the standard `/messages` endpoint (rate-limited, queued under load — unacceptable for an emergency path).
* The Semaphore API key lives server-side only (in the Worker), never in the client APK, since a decompiled APK would expose it.

---

## 3. Auth model: why JWTs, not a shared secret

A single shared API key gives no per-person accountability and no way to revoke one compromised teacher's access without breaking everyone else's. Instead:

1. Teacher logs in via Firebase Auth (email/password).
2. Firebase issues a JWT (ID token) — a signed payload containing identity claims (who, expiry).
3. The app attaches that JWT as the `Authorization` header on every trigger request.
4. The Worker verifies the JWT's signature **locally**, against Firebase's public key — no per-request callback to Firebase needed.

```mermaid
sequenceDiagram
    participant T as Teacher App
    participant FB as Firebase Auth
    participant W as Cloudflare Worker
    T->>FB: login (email/password)
    FB-->>T: JWT (ID token)
    T->>W: POST /trigger (Authorization: JWT)
    W->>W: verify signature vs Firebase public key
    alt invalid signature
        W-->>T: 401 Unauthorized
    else valid signature
        W->>W: check UID against allowlist
        alt not on allowlist
            W-->>T: 403 Forbidden
        else on allowlist
            W->>W: process trigger
            W-->>T: 200 OK
        end
    end
```

**What this does and doesn't protect against:**

* **Forgery/tampering** — blocked by signature verification.
* **Replay** (an attacker captures a valid, unexpired token and resends it later) — **not** blocked by signature checking, since a byte-for-byte valid copy passes signature verification fine. This is mitigated by short token expiry and HTTPS transport reducing interception risk in the first place — not solved outright.
* JWT header/payload are base64-encoded, **not encrypted** — no secrets are ever put in the payload, only identity claims (UID, expiry).

**Library:** `firebase-auth-cloudflare-workers` (Code-Hex) — a Workers-native JWT verifier with no Node dependency, chosen over hand-rolling verification with `jose` directly, to reduce the risk of subtle mistakes.

---

## 4. Inside the Android app: MVVM

MVVM (Model–View–ViewModel) separates *what the data is*, from *how it's shown*, from *how the screen reacts to changes* — so none of the three needs to know the internal details of the others.

```mermaid
graph TD
    View["View (Composable Screen)<br/>collectAsState()"] --> VM["ViewModel<br/>exposes StateFlow + trigger functions"]
    VM --> Repo["Repository interface<br/>LockdownRepository"]
    Repo -.implemented by.-> Impl["Repository impl<br/>real OkHttp + DataStore calls"]
    Impl --> DS[(DataStore)]
    Impl --> Net["OkHttp → Cloudflare Worker"]
```

* **Model** — the data and business logic: `LockdownRepository`, data classes, the OkHttp trigger logic. Has no knowledge that Compose exists.
* **ViewModel** — sits between Model and View. Asks the Model for data, holds it as observable state (`StateFlow`), exposes simple functions (e.g. `triggerLockdown()`) for the View to call. Doesn't know what a `Composable` looks like.
* **View** — the Compose screens. Observes ViewModel state via `.collectAsState()` and renders it. Contains no business logic — "given this state, draw this."

**Why the interface/impl split on the repository specifically:** the `LockdownRepository` interface declares *what* a repository can do (trigger a lockdown, expose current state) without saying *how*. The real implementation does it with OkHttp and DataStore. A test implementation can return canned data instantly with no network or Android `Context` involved. The ViewModel only ever depends on the interface — so swapping DataStore for Firestore later, or writing tests, never touches ViewModel or View code.

**The** `Factory` **pattern** exists because ViewModels need dependencies (like the repository) injected at creation time, and Android's default ViewModel instantiation has no way to do that automatically — the Factory is the recipe for "how to build this ViewModel with its dependencies attached."

### Data flow: an incoming FCM message, end to end

```mermaid
sequenceDiagram
    participant FCM
    participant Service as MyFirebaseMessagingService
    participant DS as DataStore
    participant Repo as LockdownRepository
    participant VM as ViewModel
    participant UI as Compose Screen

    FCM->>Service: onMessageReceived(data)
    Service->>Service: branch on `type` (LOCKDOWN / ALL_CLEAR)
    Service->>DS: persist lockdown state
    DS-->>Repo: state exposed as Flow
    Repo-->>VM: collected, exposed as StateFlow
    VM-->>UI: collectAsState()
    UI->>UI: recompose with new state
```

---

## 5. Inside the Worker: request lifecycle

```mermaid
flowchart TD
    A[POST request arrives] --> B[Extract Authorization header]
    B --> C{Verify JWT signature}
    C -- invalid --> D[Return 401]
    C -- valid --> E[Extract verified UID]
    E --> F{UID on allowlist?}
    F -- no --> G[Return 403]
    F -- yes --> H{type field}
    H -- LOCKDOWN --> I[Build lockdown payload]
    H -- ALL_CLEAR --> J[Build all-clear payload]
    I --> K["Promise.allSettled(FCM send, SMS send)"]
    J --> K
    K --> L[Return 200 + per-recipient results]
```

Multi-recipient sends use `Promise.allSettled` rather than a sequential loop, so one failed delivery (e.g. a stale FCM token) doesn't block or abort delivery to the rest of the recipient list.

---

## 6. Firestore Collection Shema

```yaml
schools/{schoolId}
  - "id": "School123",
  - "displayName": "School Name",
  - "emergencyContacts": [
      { "label": "School Security", "number": "+63-xxx-xxx-xxxx" },
      { "label": "National Emergency", "number": "911" },
      { "label": "Local Police", "number": "+63-xxx-xxx-xxxx" }
    ]



users/{uid}               /* School mapping */
  - schoolId
  - role
  - createdAt

schools/{schoolId}/teachers/{uid}
  - uid              (matches Firebase Auth UID)
  - name
  - fcmToken
  - phoneNumber
  - lastStatus: "safe" | "hidden" | "stuck" | null    ← Phase 1 status feature
  - lastStatusLocation: string | null
  - lastStatusAt: timestamp | null
  - canTrigger: boolean    ← this is your admin "add/remove authority" toggle
  - createdAt


schools/{schoolId}/students/{studentId}
  - fcmToken
  - phoneNumber
  - name (optional)
  - lastStatus: "safe" | "hidden" | "stuck" | null    ← Phase 1 status feature
  - lastStatusLocation: string | null
  - lastStatusAt: timestamp | null

schools/{schoolId}/students/{studentId}/statusHistory/{id}
  - "status": "safe",
  - "timestamp": Timestamp,
  - "location": "lat,lng" (optional, future)
```

## 6.1. Not yet implemented schemas

```
------- /* NOT YET IMPLEMENTED */ -------

schools/{schoolId}/lockdownEvents/{eventId}
  - triggeredBy: uid
  - triggeredAt: timestamp
  - deactivatedBy: [uid, uid, ...]     ← quorum tracking for deactivation
  - status: "active" | "cleared"


adminActions/{actionId}                 ← audit log, per your "must be logged" requirement
  - schoolId
  - actorUid
  - action: "add_teacher" | "revoke_teacher" | "edit_student" | ...
  - timestamp
  - details
```

## 7. Known architectural debt (honest, not aspirational)

These are real, current limitations — not hidden, not yet solved:

* **No admin dashboard** This is quite important for school registration and setting authorization for users to trigger the lockdown. This results to defaulting authorization to allow all teachers to be able to trigger lockdown. Also no complete CRUD operation in database, missing delete.
* **No all-clear quorum.** Any single teacher can currently trigger all-clear alone; a "majority of teachers must agree" rule is a planned Phase 1 requirement, not yet designed.
* **Worker is a single point of failure**, as noted in Section 2.
* **The Worker currently handles one request shape** (teacher-authenticated trigger). Phase 1's student status-update feature will require the Worker to become a real router with multiple endpoints and a second, lighter-weight auth strategy for students — the first real architectural expansion beyond "one endpoint, one job."
    * Student status report flow now directly accesses firestore

* **Users with valid uid can write in any schoolId** The attempt to fix this problem was to do it manually, setting custom claims of students in a script by accessing admin priviledge in firebase so that the rules can read which the school the user is from. I couldn't automate it because the script had to be outside the project because of the risk of exposing the firebase auth private key. Currently an issue.
    * Potential solution is to create another worker to handle authentication and authorization, completely avoiding firestore rules but potentially slowing down the proceess.

* **Notifications are unreliable** Sometimes it works, sometimes it doesnt. Even when running it in background and triggering the lockdown, it still sometimes slow or just doesn't notify at all. No full-intent disruption added yet either.

* **Silent errors in trigger and deactivation of lockdown** Currently, there's no ui yet for error handling when triggering the lockdown or deactivating it.
* **No in flight guard on trigger and deactivate** Not architectural but its a problem.


## 8. Status Report Flow

## Status Report Flow

```mermaid
flowchart TD
    Start([Start]) --> Init[Lockdown Initiated]
    Init --> Press[User presses a status report]
    Press --> Pending{Already pending?<br/><small>in-flight guard</small>}
    Pending -- yes --> Ignore[Ignore tap]
    Ignore --> Press
    Pending -- no --> SetLocal[Set local state<br/><small>optimistic, mark pending</small>]
    SetLocal --> UpdateFS[Update Firestore<br/><small>updateCurrentStatus</small>]
    UpdateFS --> Succeeded{Update succeeded?}
    Succeeded -- No --> LogError[Log error]
    LogError --> Revert[Revert local state<br/><small>show retry option</small>]
    Revert --> Press
    Succeeded -- Yes --> Confirm[Confirm local state]
    Confirm --> End([End])
```

**In-flight guard:** if a status report is already pending (a previous tap hasn't resolved yet), a second tap is ignored rather than queued or stacked — prevents duplicate/racing writes to Firestore from rapid re-taps.

**Optimistic local state:** the UI updates immediately on tap (before Firestore confirms), rather than waiting on the network round-trip — this keeps the interaction feeling instant. If the write fails, the local state is explicitly reverted and the user is shown a retry path, rather than silently leaving the UI in a state that doesn't match what's actually stored.

**Retry loop:** both the "ignore tap" (already-pending) path and the "revert on failure" path route back to the same `User presses a status report` entry point — there's one single re-entry path into the flow, not separate retry logic duplicated per failure case.

---

## 7. Where to look next

* For environment setup, local dev quirks, and known pitfalls (PowerShell curl aliasing, Firebase BoM/KTX deprecation, `wrangler secret` vs `vars`), see `DEVELOPMENT.md` (Not yet made).