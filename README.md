# LOKI SENSI V3 — Native Android

This is a native Kotlin + Jetpack Compose Android project (not a WebView).

## Build APK with GitHub Actions
1. Upload the complete contents of this ZIP to the root of `loki-sensi-android`, replacing the old flattened project files.
2. Commit to `main`.
3. Open **Actions → Build LOKI SENSI V3 APK → Run workflow**.
4. When complete, open the run and download the `loki-sensi-v3-apk` artifact.

The workflow uses Java 17, Android SDK 35, Android Gradle Plugin 8.9.2, Kotlin 2.0.21 and Gradle 8.11.1.

## Included
- Native Compose interface with Home, Generate, Saved and Profile sections.
- Deterministic sensitivity generation for a phone model.
- Supabase email/password sign-up and sign-in via the project's public client key.
- Google OAuth browser launch and app deep-link registration.
- Local sign-in token storage and WhatsApp community link.
- Additive Supabase migration under `supabase/migrations/`.

## Important limitations before public release
- Saved sensitivity profiles are currently held in app memory and are not yet synchronized to Supabase or persisted across app restarts.
- Google OAuth callback/token exchange must be configured and tested with the Supabase redirect allow-list and Android app signing fingerprints. The button starts the OAuth flow; it is not represented as fully verified end-to-end.
- Apply the SQL migration manually in Supabase SQL Editor after review.
- Secure account deletion, remote session revocation, push notifications, full legal pages and release signing still need implementation.
- Never put a Supabase service-role key in the Android app. The included key is the project's public client key.
