# ASORA Android Beta 0.3 — STAGING

This is a separate, installable Android *test* package based on the ASORA Beta 0.2 version confirmed working on a real phone. The intent is to create a protected baseline for future Beta 0.3 bug fixes and new requests, not to claim any new feature was tested.

- Package: `com.asora.staging.beta03` (installs alongside Beta 0.1 and 0.2)
- Minimum Android version: Android 10 (API 29)
- Hosted app: https://asora-beta-03-staging.vercel.app/
- Cloud backend: ISOLATED Supabase STAGING; NEVER the original ASORA production database.
- Features inherited: Owner/Editor sign-in, photo uploads and camera, observations, review, PowerPoint export with on-screen progress, saved to Downloads/ASORA, Android share sheet (including WhatsApp).
- Requires an internet connection. Uses a native Android WebView over the STAGING app.
- This debug APK is for testing only. It is not a Google Play release or a security audit.
- GitHub builds with `assembleDebug` and publishes a 7-day artifact.
- No ASORA web-app source code or server secret key is included in the public Android repository.

Please use the Beta 0.3 app to report the next observation; Beta 0.2 can remain installed as a working fallback.
