# FitPath: Backend Requirements

**Audience:** backend developer (Firebase: Firestore, Cloud Functions, Security Rules, Auth).
**App:** Android, package `com.grittech.goalfit`. Functions region: `asia-south1`.
**How to use this file:** it is the single source of truth for everything the mobile app needs from the backend. Items are grouped by priority. Each item says exactly what the app sends or expects, so it can be implemented and tested without reading the app code.

> **Important:** the new app version writes to collections that the current Firestore rules do not allow (`exerciseLogs`, `sleepLogs`). Until the rules in section 2 are deployed, those writes are rejected by the server. **Deploy section 2 before releasing the app build.**

---

## 0. Priorities and order of work

| # | Item | Priority | Blocks release? |
|---|------|----------|-----------------|
| 1 | Security rules for `exerciseLogs` and `sleepLogs` (section 2) | **P0** | Yes |
| 2 | `userDeleteAccount` must also delete the new collections (section 8) | **P0** | Yes (Google Play account-deletion policy) |
| 3 | `userRecipes` new fields accepted by rules (section 3) | **P0** | Yes (recipe save fails otherwise) |
| 4 | Global countries in `profile/main` and meal suggestions (section 4) | **P0** for a global launch | Yes |
| 5 | 7-day trial + Google Play subscription: entitlement, `billingVerifyPurchase`, RTDN (section 7) | **P0** | Yes |
| 6 | Dish `servingGrams` in catalogue and callables (section 5) | P1 | No (app has fallback) |
| 7 | Multi-language dish names (section 6) | P1 | No |
| 8 | `userExportData` extension (section 9) | P2 | No (app exports on-device now) |
| 9 | Server push (FCM) (section 10) | P2 | No (reminders are local) |
| 10 | Ingredient cooked-yield data (section 11) | P2 | No |

---

## 1. Conventions the app already follows (do not change)

These apply to every user-owned log collection the app writes (`mealLogs`, `drinkLogs`, and the two new ones):

- Path: `users/{uid}/{collection}/{docId}`.
- **`docId == clientMutationId`**, a client-generated UUID. Writes are idempotent.
- `schemaVersion: 1`, `revision: 1` on create.
- `dayKey`: the user's **local date** as `"yyyy-MM-dd"`, computed on the device from the user's timezone (`timezone` field, IANA id).
- Timestamps (`loggedAt`, `createdAt`, `updatedAt`) are Firestore `Timestamp`s. `createdAt` and `updatedAt` are `FieldValue.serverTimestamp()` on create.
- **Soft delete:** the client updates only `deletedAt` (server timestamp) and `updatedAt`. Rows are never hard-deleted by the client. `deletedAt: null` is present on create (rules already require the key to exist; do not strip required nulls).
- **Offline writes:** the app writes while offline and Firestore replays them later. Rules must be idempotent for a replayed create and must not depend on the request arriving within a time window.
- **Unknown fields are rejected** (existing allowlist style). If you add a field, add it to the allowlist.

---

## 2. P0: Security rules for the new collections

### 2.1 `users/{uid}/exerciseLogs/{id}`

Document written by the app:

```json
{
  "schemaVersion": 1,
  "clientMutationId": "<uuid == docId>",
  "dayKey": "2026-11-30",
  "timezone": "Asia/Karachi",
  "loggedAt": "<Timestamp>",
  "type": "walk",
  "durationMin": 30,
  "kcalBurned": 158,
  "note": "optional text or null",
  "source": "manual",
  "revision": 1,
  "deletedAt": null,
  "createdAt": "<serverTimestamp>",
  "updatedAt": "<serverTimestamp>"
}
```

Validation:

| Field | Rule |
|---|---|
| `type` | one of `walk, run, bike, swim, strength, hiit, yoga, sport, rope, other` |
| `durationMin` | integer, 1 to 600 |
| `kcalBurned` | integer, 0 to 5000 (client estimate, informational) |
| `note` | string up to 200 chars, or null |
| `dayKey` | matches `^\d{4}-\d{2}-\d{2}$` |
| `timezone` | string, 1 to 64 chars |
| `source` | `"manual"` |

### 2.2 `users/{uid}/sleepLogs/{id}`

```json
{
  "schemaVersion": 1,
  "clientMutationId": "<uuid == docId>",
  "dayKey": "2026-11-30",
  "timezone": "Asia/Karachi",
  "loggedAt": "<Timestamp>",
  "bedtimeAt": "<Timestamp>",
  "wakeAt": "<Timestamp>",
  "durationMin": 450,
  "quality": 4,
  "source": "manual",
  "revision": 1,
  "deletedAt": null,
  "createdAt": "<serverTimestamp>",
  "updatedAt": "<serverTimestamp>"
}
```

`dayKey` is the **wake-up day** (the date the sleep ended).

Validation:

| Field | Rule |
|---|---|
| `bedtimeAt`, `wakeAt` | Timestamps, `bedtimeAt < wakeAt` |
| `durationMin` | integer 30 to 1200 and equal to `(wakeAt - bedtimeAt)` in minutes (allow +-1) |
| `quality` | integer 1 to 5, or null |

### 2.3 Rules template (adapt helper names to your existing rules file)

```
match /users/{uid}/exerciseLogs/{id} {
  allow read: if isOwner(uid);
  allow create: if isOwner(uid) && id == request.resource.data.clientMutationId
    && request.resource.data.keys().hasOnly([
      'schemaVersion','clientMutationId','dayKey','timezone','loggedAt','type',
      'durationMin','kcalBurned','note','source','revision','deletedAt','createdAt','updatedAt'])
    && request.resource.data.type in ['walk','run','bike','swim','strength','hiit','yoga','sport','rope','other']
    && request.resource.data.durationMin is int
    && request.resource.data.durationMin >= 1 && request.resource.data.durationMin <= 600
    && request.resource.data.kcalBurned is int
    && request.resource.data.kcalBurned >= 0 && request.resource.data.kcalBurned <= 5000
    && request.resource.data.dayKey.matches('^[0-9]{4}-[0-9]{2}-[0-9]{2}$')
    && request.resource.data.deletedAt == null;
  // Soft delete only: the client changes deletedAt and updatedAt and nothing else.
  allow update: if isOwner(uid)
    && request.resource.data.diff(resource.data).affectedKeys().hasOnly(['deletedAt','updatedAt']);
  allow delete: if false;
}

match /users/{uid}/sleepLogs/{id} {
  allow read: if isOwner(uid);
  allow create: if isOwner(uid) && id == request.resource.data.clientMutationId
    && request.resource.data.keys().hasOnly([
      'schemaVersion','clientMutationId','dayKey','timezone','loggedAt','bedtimeAt','wakeAt',
      'durationMin','quality','source','revision','deletedAt','createdAt','updatedAt'])
    && request.resource.data.bedtimeAt < request.resource.data.wakeAt
    && request.resource.data.durationMin is int
    && request.resource.data.durationMin >= 30 && request.resource.data.durationMin <= 1200
    && (request.resource.data.quality == null
        || (request.resource.data.quality is int && request.resource.data.quality >= 1 && request.resource.data.quality <= 5))
    && request.resource.data.dayKey.matches('^[0-9]{4}-[0-9]{2}-[0-9]{2}$')
    && request.resource.data.deletedAt == null;
  allow update: if isOwner(uid)
    && request.resource.data.diff(resource.data).affectedKeys().hasOnly(['deletedAt','updatedAt']);
  allow delete: if false;
}
```

### 2.4 Soft delete on `mealLogs`

The app already soft-deletes meal logs (undo) by updating `deletedAt`, `status: "skipped"` and `updatedAt`. Confirm the existing rule allows exactly those keys. The new history screen only reads.

### 2.5 Indexes

The app queries `where dayKey >= start AND dayKey <= end` (a range on **one** field, no `orderBy`) on `mealLogs`, `drinkLogs`, `exerciseLogs`, `sleepLogs`. Single-field indexes are automatic; no composite index is needed. If you later add `orderBy('loggedAt')`, create composite indexes `(dayKey ASC, loggedAt ASC)` for each collection.

---

## 3. P0: `userRecipes` (recipe editor changes)

The recipe editor now saves and **re-saves** (edit in place) personal recipes. Path: `users/{uid}/userRecipes/{recipeId}`.

New fields written on every save:

| Field | Type | Meaning |
|---|---|---|
| `basis` | `"serving"` or `"batch"` | whether ingredient amounts are for one serving or the whole pot |
| `servings` | integer 1 to 50 | number of servings when `basis == "batch"`, otherwise 1 |
| `batchWeightG` | number > 0 or null | optional cooked weight of the whole batch |

Existing fields stay the same: `schemaVersion, entryMode:"recipe", name, mealSlots[], ingredients[], nutritionPerServing{kcal,proteinG,carbsG,fatG}, createdAt, updatedAt`. `nutritionPerServing` is now **already divided by servings** when `basis == "batch"`.

Rules changes needed:

- Add `basis`, `servings`, `batchWeightG` to the create **and update** allowlists.
- **Update is now allowed** for the owner (edit in place). The client uses `set(..., merge)` and never rewrites `createdAt` on edit (it is only sent on create). Allow updates that keep `createdAt` unchanged.
- `ingredients[].ingredientId` may be a **dish id** when the user copied a catalogue dish ("Edit recipe"); do not require it to exist in `ingredients`.
- `ingredients[].grams` may be `0` for such a copied dish (a single line representing "1 serving"). Allow `>= 0`.

---

## 4. P0: Global countries (profile and catalogue)

Previously the app only offered four countries (PK, IN, BD, GB). Now any ISO-3166-1 alpha-2 country can be selected. `profile/main` fields written by `onboardingComplete` flow:

```
countryCode: "US"          // any ISO alpha-2 code, uppercase
regionKey:   null | "pk-punjab" | ...   // null for countries without a seeded regional catalogue
units: { mass: "kg", height: "cm" | "ft" }
```

Requests:

1. **Accept any valid `countryCode`** and a null `regionKey` in rules and in `onboardingComplete` validation.
2. **`commonMealsSuggestAll` / `commonMealsSuggest` must not fail for unseeded countries.** Return an international/generic set of cards (`source: "international"`) instead of an empty list or an error. The app falls back to a small Pakistani offline list when the response is empty, which is wrong for users elsewhere.
3. `dishSearch` should work without a region (search the whole catalogue).
4. **Optional, recommended:** add a `locale` string (BCP-47, e.g. `"ur"`, `"ar"`, `"es"`) to `profile/main` so the server can localize coach text, and so catalogue responses can prefer that language. The app does not send it yet; tell us the field name and we will start sending it.

Also, for the **gender "Other"** option: the app keeps `sexAtBirth` as `"male"` or `"female"` (the calorie-formula baseline the user picked) and does **not** send gender identity. If you want gender stored, add an optional `gender` field (`male | female | other`) and tell us; calorie maths must keep using `sexAtBirth`.

`onboardingComplete` must keep returning `targets`, and must keep blocking under-18 profiles (`blockReasons: ["under_18"]`). The app now enforces a minimum age of 13 in the date picker.

---

## 5. P1: Gram weights for dishes

The portion editor lets users type grams. It needs the weight of one serving.

- Add `servingGrams` (number > 0) to each document in `dishes/{dishId}`.
- Return it in:
  - `dishSearch` results (next to `unit`, `nutritionPerServing`);
  - every item in `commonMealsSuggest` and `commonMealsSuggestAll` cards (alongside `defaultPortion`, `estimateKcal`, `unit`). Accepted key names on the client: `servingGrams`, `gramsPerServing`, and for dishes also `servingWeightG`.
- Meaning: grams in **one unit** of `unit` (for example `unit: "piece"` → grams per piece).
- If unknown, omit the field. The app then shows "Gram measurement unavailable for this dish" and offers serving chips only.

---

## 6. P1: Multi-language catalogue

The app is now available in English, Urdu, Arabic, Hindi, Bengali, Spanish and French. The client picks `name.<appLanguage>`, then `name.en`, then `name.ur`.

- Store dish, ingredient and common-meal names as maps: `name: { en: "...", ur: "...", ar: "...", hi: "...", bn: "...", es: "...", fr: "..." }`. Fill `en` for everything; other languages as available (missing ones fall back to English automatically).
- Same for `preps[]` labels if you can; today they are plain strings.

---

## 7. P0: Subscription and free trial (Google Play Billing)

**Decision:** subscription based. **7-day free trial, no card required, tracked by the backend.** After 7 days the user must subscribe through Google Play to keep logging.

The app is already built for this (paywall, trial banner, locking of new logs). It needs the backend pieces below.

### 7.1 Play Console setup (product owner / whoever owns the Play account)

Create two **subscriptions** with these exact product ids (they are constants in the app):

| Product id | Base plan | Price |
|---|---|---|
| `fitpath_premium_monthly` | 1 month, auto-renewing | your price |
| `fitpath_premium_yearly` | 1 year, auto-renewing | your price (yearly should be cheaper than 12 x monthly; the app shows the saving automatically) |

**Do not add a Google Play free-trial offer.** The 7-day trial is owned by the backend, so users never need a payment method up front. (If you prefer a Play-managed trial instead, tell us; the app only needs the `entitlement` shape below to stay the same.)

### 7.2 Entitlement object (returned by `userBootstrap`, and by `billingVerifyPurchase`)

```json
"entitlement": {
  "subscriptionStatus": "none | trialing | active | grace | canceled | expired",
  "trialStartedAt": "2026-12-01T09:30:00.000Z",
  "trialEndsAt":    "2026-12-08T09:30:00.000Z",
  "currentPeriodEnd": "2027-01-01T09:30:00.000Z",
  "productId": "fitpath_premium_monthly",
  "autoRenewing": true
}
```

- Times may be ISO-8601 strings (preferred), epoch seconds/milliseconds, or Firestore `{seconds}` maps. The app accepts all of them.
- `trialStartedAt` / `trialEndsAt` must be present while `subscriptionStatus` is `trialing`. The app shows "N days left" from `trialEndsAt` and locks new logging when it passes.
- `canceled` means "cancelled but paid until `currentPeriodEnd`": the app keeps access until that date.
- `grace` means payment failed but Google Play is retrying: full access continues.
- `expired` or (`none` and trial over): the app shows the paywall and blocks **new** logs. Reading and exporting existing data always stay allowed.

### 7.3 Trial rules (server side)

1. Start the trial **once**, when `onboardingComplete` succeeds the first time: `trialStartedAt = now`, `trialEndsAt = now + 7 days`, status `trialing`. Make this idempotent and keyed on `uid`. Store it in a server-owned document (for example `users/{uid}/entitlement/current`).
2. Reinstalling or signing in again must **not** restart the trial.
3. Make the length configurable (Remote Config or a `config/billing` document, default 7).
4. When `trialEndsAt` passes without a purchase, `userBootstrap` must return `expired` (compute on read, or run a scheduled function that flips the status).
5. Client rules must treat the entitlement document as **read-only**.

### 7.4 New callable: `billingVerifyPurchase`

Request from the app:

```json
{ "purchaseToken": "<Play purchase token>", "productId": "fitpath_premium_monthly", "packageName": "com.grittech.goalfit" }
```

Server steps:

1. Call the Google Play Developer API `purchases.subscriptionsv2.get` with the token (service account with the "View financial data" and "Manage orders" permissions in Play Console).
2. Check `packageName`, that `productId` is one of the two ids above, and that `subscriptionState` is active (or in grace period).
3. Make sure the purchase belongs to this user: store `purchaseToken -> uid` (or use `obfuscatedExternalAccountId`) and reject a token already linked to a different uid.
4. **Acknowledge** the purchase via `purchases.subscriptions.acknowledge` if `acknowledgementState` is not acknowledged. (The app also acknowledges as a safety net; doing it twice is harmless. Unacknowledged purchases are refunded by Google after 3 days.)
5. Write the entitlement (`active`, `currentPeriodEnd` from `lineItems[].expiryTime`, `autoRenewing`, `productId`) and return the full `entitlement` object in the response, either as `{ "entitlement": {...} }` or as the object itself.
6. On failure return a callable error with code `failed-precondition` (token invalid or not purchased) or `internal`; no stack traces in the message.

### 7.5 Real-time Developer Notifications (RTDN)

Create a Pub/Sub topic, connect it in Play Console (Monetization setup), and a function subscribed to it that keeps the entitlement in sync when the app is closed:

| Notification | Action |
|---|---|
| `SUBSCRIPTION_PURCHASED`, `SUBSCRIPTION_RENEWED`, `SUBSCRIPTION_RECOVERED`, `SUBSCRIPTION_RESTARTED` | status `active`, update `currentPeriodEnd` |
| `SUBSCRIPTION_IN_GRACE_PERIOD` | status `grace` |
| `SUBSCRIPTION_CANCELED` | status `canceled` (access until `currentPeriodEnd`) |
| `SUBSCRIPTION_ON_HOLD`, `SUBSCRIPTION_EXPIRED`, `SUBSCRIPTION_REVOKED` | status `expired` |

Re-query `subscriptionsv2.get` for the authoritative state on every notification; do not trust the payload alone.

### 7.6 Enforcement on the server

The app locks new logging on the device, but the server must enforce too. When status is `expired` (or `none` with the trial over):

- reject **creates** in `mealLogs`, `drinkLogs`, `exerciseLogs`, `sleepLogs`, `usualMeals`, `userRecipes` (a rules function that reads the entitlement document works well), and `targetsRefresh`;
- keep **reads**, soft-deletes, `userExportData` and `userDeleteAccount` allowed;
- return/raise a clear marker the app can map to the paywall (`reason: "SUBSCRIPTION_REQUIRED"` for callables).

Offline note: the app lets a trial user log while offline and syncs later. A log created during the trial but synced after expiry should still be accepted. Compare the log's `loggedAt` with `trialEndsAt`/`currentPeriodEnd`, not the sync time.

### 7.7 Account deletion

`userDeleteAccount` must also remove the entitlement and purchase-link documents. Deleting the account does **not** cancel the Google Play subscription; the app tells users to cancel in Google Play.

### 7.8 Test checklist

- [ ] New user: onboarding completes, status `trialing`, `trialEndsAt = start + 7 days`.
- [ ] Reinstall / re-login: trial dates unchanged.
- [ ] After 7 days: `userBootstrap` returns `expired`; app shows the paywall; creates are rejected by the rules.
- [ ] Buy monthly with a licence-tester account: `billingVerifyPurchase` returns `active`, purchase acknowledged.
- [ ] Renewal, cancellation, grace period, hold and refund notifications move the status correctly.
- [ ] A purchase token reused by a second uid is rejected.
- [ ] "Restore purchases" on a reinstall returns the same entitlement.

---

## 8. P0: Account deletion

Google Play requires in-app account deletion with data removal. `userDeleteAccount` already exists; confirm it recursively deletes **all** of:

`users/{uid}` and subcollections: `profile`, `mealLogs`, `drinkLogs`, `usualMeals`, `userRecipes`, **`exerciseLogs`, `sleepLogs`**, plus any `devices` (section 10) and entitlement data, then the Auth user. Use a recursive delete (for example `firestore.recursiveDelete`) so future collections are covered automatically.

---

## 9. P2: `userExportData`

The app now exports the user's history **on the device** (CSV and JSON for 7, 30 or 90 days) by reading Firestore directly, so no backend change is required for it to work. If you want a server-side export for full history, extend `userExportData` to accept `{ startDayKey, endDayKey }` and include `mealLogs, drinkLogs, exerciseLogs, sleepLogs, profile, usualMeals, userRecipes`. The app shows a CSV/JSON via the system file picker, so return plain JSON.

---

## 10. P2: Server push notifications (optional)

All reminders (meals, water, exercise, sleep, daily goal check-in) are **local** and need no backend. Only if you want server-initiated messages (campaigns, trial-ending reminders, re-engagement):

- Store FCM tokens at `users/{uid}/devices/{tokenHash}`: `{ token, platform:"android", locale, timezone, appVersion, updatedAt }`. The app will register the token when you confirm the shape.
- Trial-ending reminder: a scheduled function sending a push 24 hours before `trialEndsAt`.
- Keep these messages informational; avoid health claims.

---

## 11. P2: Ingredient cooked/raw data

The recipe editor does **not** yet offer raw/dry/cooked states because the catalogue has no yield data. To enable it, add to each `ingredients/{id}`:

```json
"states": {
  "raw":    { "kcalPer100g": 365, "proteinPer100g": 8.9, "carbsPer100g": 80, "fatPer100g": 0.8 },
  "cooked": { "kcalPer100g": 130, "proteinPer100g": 2.7, "carbsPer100g": 28, "fatPer100g": 0.3, "yieldFactor": 2.8 }
}
```

Keep the existing `nutritionPer100g` as the default (raw) reference.

---

## 12. Cross-cutting requirements

- **App Check:** enforce Play Integrity App Check on Firestore, Functions and Auth.
- **Rate limits** on callables (`dishSearch`, `commonMeals*`, `targets*`).
- **Error messages:** callables should return stable machine codes (`failed-precondition`, `invalid-argument`, ...) plus a short human message with **no** stack traces, project ids or hostnames. The app maps codes to friendly text and never shows server strings that look technical.
- **Time zones:** never compute `dayKey` on the server for client writes; trust the client's `dayKey` + `timezone` but validate the format.
- **Privacy:** health data is personal data. Keep all of it under `users/{uid}`, and never log field contents in Cloud Logging.
- **Medical wording:** the app states "estimates only, not medical advice". Do not return coach/insight text that makes diagnostic or treatment claims (for example about glucose, diabetes or medical conditions).

---

## 13. Collections and callables the app uses today (reference)

**Firestore (per user):** `profile/main`, `profile/targets` (read), `profile/insights` (read), `mealLogs`, `drinkLogs`, `usualMeals`, `userRecipes`, **`exerciseLogs` (new)**, **`sleepLogs` (new)**.
**Firestore (global, read-only for the client):** `dishes`, `ingredients`.
**Callables (asia-south1):** `userBootstrap`, `onboardingComplete`, `targetsRefresh`, `targetsPreview`, `commonMealsSuggestAll`, `commonMealsSuggest`, `dishSearch`, `insightsRefresh`, `userExportData`, `userDeleteAccount`.
**New callables requested:** `billingVerifyPurchase` (section 7).

Field shapes of the existing `mealLogs`, `drinkLogs`, `usualMeals`: unchanged by this release.

---

## 14. Test checklist (Firebase emulator, before release)

- [ ] Create an exercise log with each `type`; reject unknown `type`, `durationMin` 0 or 601, unknown extra field.
- [ ] Create a sleep log; reject `bedtimeAt >= wakeAt`, `quality` 0 or 6, `durationMin` mismatch.
- [ ] Soft-delete both; reject any update that touches other fields; reject hard delete.
- [ ] Replay the same create twice (offline sync): second write is a harmless overwrite, not an error.
- [ ] Save, edit and re-save a `userRecipes` doc with `basis:"batch"`, `servings:4`; `createdAt` unchanged.
- [ ] `onboardingComplete` with `countryCode:"US"`, `regionKey:null` succeeds and returns targets.
- [ ] `commonMealsSuggestAll` for `US` returns cards (not empty, not an error).
- [ ] `userDeleteAccount` removes `exerciseLogs` and `sleepLogs`.
- [ ] Entitlement: trial starts once, expires on time, purchase verification activates, cancellation downgrades.
