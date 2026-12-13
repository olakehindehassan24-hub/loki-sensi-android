# LOKI SENSI V3 — Native Android

A fresh Kotlin + Jetpack Compose Android project. It is not an AppDeploy/WebView app.

## Backend
Connected to the existing Supabase project `new Loki store` using its project URL and **publishable** client key. No service-role key is included in the app.

The project currently has existing Loki Store tables (`profiles`, `orders`, `support_tickets`, etc.). V3 adds separate `sensi_*` tables only; the SQL migration is supplied in `supabase/migrations/001_loki_sensi_v3.sql` and is **not applied automatically**.

## Build APK
1. Open this folder in Android Studio (latest stable) and allow Gradle sync.
2. Build > Build Bundle(s) / APK(s) > Build APK(s).
3. Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

Or push this project to GitHub; the workflow in `.github/workflows/android.yml` builds a debug APK and publishes it as an Actions artifact.

## Important setup still required
- Apply the additive SQL migration after reviewing it in Supabase SQL Editor.
- Enable Google provider in Supabase Auth and configure Google OAuth Web + Android client IDs. Google Android OAuth requires SHA-1 for the signing certificate; get it from `./gradlew signingReport` after Android Studio/Gradle setup. Add the Web client ID in the native Google configuration if switching to Credential Manager.
- Account deletion and remote session revocation must be implemented as authenticated Edge Functions using server-side secrets. Never place a Supabase service-role key in the APK.
- Replace the placeholder legal text with your actual privacy policy and terms before public release.

## Current implementation status
Included: native Compose UI, email/password sign-up and sign-in, Google OAuth redirect entry point, home/generator/player/saved/profile/settings screens, deterministic same-device sensitivity generation, local saved-profile state, dark/light preference control UI, and Supabase schema migration.
Not yet complete: remote profile persistence wiring, durable local persistence, native Google Credential Manager configuration, verified remote session listing/revocation, secure account deletion Edge Function, push notifications, full privacy/terms pages, and release signing. Do not publish as production-ready until these are completed and tested.
