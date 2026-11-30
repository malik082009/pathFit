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
| 5 | Subscription and trial entitlement (section 7) | **P0** | Yes |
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

## 7. P0: Subscription and free trial

Product decision: **subscription based, free trial of 3 days or 7 days, then the user must subscribe.** The trial length is **still to be confirmed by the product owner**; implement it as a server-side config (Remote Config or a `config/billing` document), not hard-coded.

`userBootstrap` (and `onboardingComplete`, which currently sets trialing) must return a complete entitlement object:

```json
"entitlement": {
  "subscriptionStatus": "none | trialing | active | grace | expired | canceled",
  "trialStartedAt": "<ISO-8601>",
  "trialEndsAt": "<ISO-8601>",
  "currentPeriodEnd": "<ISO-8601 or null>",
  "productId": "fitpath_premium_monthly",
  "platform": "google_play",
  "autoRenewing": true
}
```

Needed:

1. **Trial start** when onboarding completes (idempotent; a user can never get a second trial, even after reinstall; key it on `uid`, and ideally also on the Play purchase history).
2. **Purchase verification callable** `billingVerifyPurchase({ purchaseToken, productId })`: verifies with the Google Play Developer API (`purchases.subscriptionsv2.get`), acknowledges the purchase, and writes the entitlement. Returns the new entitlement.
3. **Real-time Developer Notifications (RTDN):** a Pub/Sub-triggered function that keeps entitlement in sync on renewal, cancellation, grace period, account hold and expiry.
4. **Entitlement is server-owned:** client rules must be read-only for the entitlement document/fields.
5. **Enforcement:** decide what happens when `subscriptionStatus` is `expired/none`. Recommended: keep reading and exporting existing data always allowed (user data is theirs), and block **new** logging and target refresh. Make the callables return a clear error `failed-precondition` with `reason: "SUBSCRIPTION_REQUIRED"` so the app can show the paywall.
6. Expose the trial end date so the app can show "Trial ends in N days".

The app does **not** have a paywall or Play Billing integration yet; this backend work and the app work should be planned together.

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
