# Breathe Premium — design (2026-12-24)

## Why
The owner wants to see whether people will pay for Breathe before spending $99/yr on an Apple developer account for iOS. Goal: earn the first ~$100 (≈20 sales after Google's 15%). It is a test of demand, not a full monetisation strategy.

## What (decided with the owner)
- **One purchase, forever:** "Премиум навсегда", **$5.99**, pitched as "the price of one cup of coffee. Once, forever, no subscriptions." No subscription, no trial, no time-limited pass.
- **Free:** all breathing exercises, stats, history, diary (writing notes), community, places/globe, music, achievements, challenges, leaderboard.
- **Premium:** AI coach without the daily limit (free: 5 messages/day), sleep stories, AI analysis of diary notes.
- **One premium per account,** in the app and on the website. Bought in the Android app, it works on the site too. The site cannot sell (no web payments); it shows locked features with "get Premium in the Android app".

## Goals / non-goals / anti-goals
- Goals: a user can buy in the app, sees Premium at once, keeps it after reinstalling or on a new phone (same account); the server, not the app, decides what is unlocked; the site respects the same rules.
- Non-goals now: subscriptions, web payments (Stripe), iOS, promo codes, family sharing, Google real-time notifications (Pub/Sub).
- Anti-goals: anything that makes a free user's core practice worse (breathing, stats, diary writing stay fully free); fake "limited time" pressure; a purchase that can be faked by editing the app; breaking the website.

## Constraints
- Music comes from Jamendo; many tracks are licensed non-commercial → music can never be behind the paywall.
- Google Play Billing is required for digital goods in a Play app. Google Play payments do not work in Russia; Russian buyers in Russia can't pay.
- Play Console only lets you create an in-app product after a build that contains the Billing Library has been uploaded to some track. So: code first → owner uploads to internal testing → owner creates the product → end-to-end test with a license tester.
- Each AI message costs us (Gemini). Premium gets a safety cap of **100 coach messages/day** so "unlimited forever for $6" can't be abused.
- Secrets never in git; the Google service-account key goes to Fly via stdin like the other secrets.

## Approaches considered
1. **Google Play Billing in the app + the server verifies each purchase with the Google Play Developer API** — chosen. No extra service, purchase data stays with us and Google, premium lives on the account.
2. RevenueCat — less code and an easier iOS later, but another account for the owner, a third party sees purchases, privacy policy changes. Not now.
3. Check only inside the app — rejected: the coach limit lives on the server, and an app-only check is easy to crack.

## Design

### Server (Documents/GitHub/Breathe/api, branch `new`)
- `User.premium` = `{ active: Boolean, since: Date, source: 'google_play', productId, purchaseToken, orderId }`. `purchaseToken` indexed, unique when set.
- `POST /api/billing/google-play/verify` (signed in) body `{ productId, purchaseToken }`:
  - productId must be `premium_lifetime`;
  - calls `androidpublisher.purchases.products.get(packageName='com.breatheonline.breathe', productId, token)` with the service account (`GOOGLE_PLAY_SA_JSON` secret);
  - `purchaseState 0` (purchased) → acknowledge if not yet acknowledged, set `premium.active = true`, answer `{ premium: true }`;
  - `purchaseState 1` (cancelled/refunded) → set `premium.active = false` if this token was the user's, answer `{ premium: false }`;
  - `2` (pending) → `{ premium: false, pending: true }`;
  - token already tied to another account → `409 { error: 'purchase_owned_by_other_account' }`;
  - Google unreachable / not configured → `503 { error: 'billing_unavailable' }` (the app retries later; the purchase is not lost because the app re-sends unacknowledged purchases on start).
- `GET /api/auth/me` (and login/register/google responses' user) add `premium: true|false`.
- Coach (`middleware/coachRateLimit.js`): limits become `{ anonymous: 5, free: 5, premium: 100 }` per day. The 429 body gains `premium: false|true`. `GET /api/coach/status` reports the same numbers and `premium`.
- `POST /api/coach/sleep-story` → `403 { error: 'premium_required' }` unless premium.
- `POST /api/nlp/analyze/:sessionId` → `403 { error: 'premium_required' }` unless premium. `GET /api/nlp/insights` unchanged (notes analysed before stay visible).
- Tests with the Google API mocked: verify paths (purchased, refunded, pending, other account, not configured), the limits, the 403s, `premium` in `/me`.

### Android app
- Google Play Billing Library (current major, `billing-ktx`); `BillingRepository` (connect, product details for `premium_lifetime`, launch purchase, on start query owned INAPP purchases and send any to the server).
- Premium screen: what you get, the price from Google Play (localised), "Купить за …", "Восстановить покупку", a line "Один раз, навсегда, без подписок". After a purchase: verify on the server → "Премиум активен" → back.
- Entry points: coach limit reached → "Безлимит в Премиум"; sleep stories → Premium screen for free users; diary analysis → locked card; profile → a "Премиум" row (status or "Получить").
- The app reads `premium` from `/auth/me`; the server's 403/429 answers are handled even if the app's idea is stale.
- ru/es translations; privacy policy text: Google Play processes payment, we store the premium status and purchase token.

### Website (separate chat, task in `docs/SITE_PREMIUM_TASK.md`)
Reads `premium`, shows locked states and the Android link on the 403/429 answers, a Premium badge in the account. Server contract above.

## What waits on the owner (with links when we get there)
1. Upload the billing build to internal testing (no public release).
2. Play Console → Monetise → create in-app product `premium_lifetime`, $5.99, active; payments profile if not set.
3. Google Cloud service account with Android Publisher API, invited in Play Console with "View financial data" + "Manage orders"; its JSON key line into `api/.env` as `GOOGLE_PLAY_SA_JSON=…`.
4. Add a license tester (own Gmail) for a free test purchase.
5. Update Play "Data safety" (purchase history).

## Left to the builder
Exact screen layout and copy, Billing Library version, how the coach limit counter resets (keep today's midnight reset), retry/backoff for verify.
