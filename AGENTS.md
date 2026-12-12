# ASORA Android — Codex safety rules (PRE-LAUNCH AUDIT)

Scope: This branch covers the **Android test wrapper only**, not the full ASORA web application. The repository is PUBLIC. Do not place private application code, Supabase credentials, database contents, user records, photos, or proprietary project information in this repository.

## Immutable working baseline
- Git branch: `asora-android-beta03`, baseline SHA `584824328a5fa0042c8c24fbadca85ef3e4fc20e`
- Safe audit branch: `asora-prelaunch-audit-20261212`
- Web app STAGING: `https://asora-beta-03-staging.vercel.app`
- Vercel STAGING last known-good deployment: `dpl_DFbwcXbdvHqHnkZRoiHEAZB7b4kU` (READY)
- STAGING Supabase project ref: `quatuzywphfufzjahmqh`
- Original/production app and original Supabase MUST NOT be changed.

## Required boundaries for Codex
1. Initial assignment is **read-only** security and reliability review. Identify risks with evidence; propose patches but do not apply them.
2. Do not edit `main`, `asora-android-beta03`, production deployments, production data, credentials, or the working Android APK. Never force-push or delete branches.
3. If code changes are later approved, create a new feature branch and submit a pull request. No auto-merge or auto-deploy.
4. Android should continue to load STAGING only. Keep package IDs for test versions distinct. Existing owner/editor, camera, photo uploads, PowerPoint export progress, Downloads and share chooser must remain functional.
5. Before any approved change: record baseline commit, design rollback steps, and run a clean Android debug build. Provide a concise test list. User approval is required before merging or promoting.
6. Never store service-role keys, session tokens, private Supabase migrations, photos, names/emails, or any user data in public GitHub.
7. Verify Supabase RLS and backups only through authorized read-only access. **Do not assume** a web frontend scan is a database security audit.
8. Any data migrations, deletion commands, releases, project setting changes, or permission changes require a separate explicit user authorization.

## Initial review checklist
- Review WebView external-origin navigation policy and `addJavascriptInterface` exposure.
- Review sharing of MediaStore Downloads URIs and Android intent permissions.
- Assess camera chooser lifecycle, upload security, deep-link behavior, and error handling.
- Note that live web app source is stored in Vercel, not in this public Android repository. Do not claim the full application has been scanned.

Deliverables: risk-ranked findings, affected file/line, exploit prerequisites, recommended mitigation, and a test plan. Do not write implementation patches in the first task.
