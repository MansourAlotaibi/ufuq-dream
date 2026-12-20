# 0.13.0-rc1 — Quick setup and optional night profile

- Try the saved setup full screen, or open Quick setup to preview, choose a prayer city and reach the TV's screensaver picker. Choosing a city only stages the change; Ufuq never selects a screensaver for you.
- Optional night profile follows the TV clock from 22:00 to 06:30. It uses still artwork, a clock and the next prayer when available, then restores the daytime display. Existing settings keep their previous behavior unless enabled.
- Prayer settings show valid saved coverage by city, including an explicit offline calculation, missing-cache or expired state. An unavailable next prayer never shows a stale countdown.

# 0.12.2-rc1 - Unified ambient information and automatic text library

- Compact weather capsule in the outside corner; muted source attribution retained. Hide weather readings older than three hours instead of a technical stale-reading banner; offline/unavailable states remain honest.
- One content-sized fixture/religious card with a thin separator only when both are present. Empty sections collapse. Larger team headline; smaller rotating kickoff/countdown/competition detail; known Arabic team/league aliases. No extra fixture requests, club badges or unverified stadium text.
- Original vector dawn/sun/sunset/moon glyphs beside prayer names, aligned with existing current-prayer color. No changes to prayer calculations, providers, calendar or text collection.
- Remove the technical Library updates setting. Automatically check only while reading is saved/enabled, visible and online; retain 15-day cadence, signed-only validation, backoff, cancellation and offline fallback. Legacy stored update flag is retained but no longer gates requests. Save/Cancel still isolates unsaved reading choices.
- Preserve all features, media, settings and production signing identity; public code42. Owner accepted dev3 visual layout; dev4/code41 installed successfully, then ADB went offline. No post-install dev4 runtime claim. RC release gates remain documented.

# 0.12.1-rc1 — Quotation/citation overlap hotfix

- Fix the long-verse/citation overlap reported on Android9: remove manual placement inside the text area; measure the actual TextView metrics and keep text/citation in separate centered vertical flow with a4dp gap.
- Bound and cache font fitting; retain complete verbatim text, source links and signed pack version2. No library content, preferences, design mode, media or network policy changes.
- Add native post-draw/replacement regression coverage for every21 text at narrow/wide sizes and normal/enlarged font scales on API28/34. Earlier tests inspected pre-draw text height only; the new check fails on the previous layout.
- Package/signing identity unchanged; public versionCode37. Matching private dev1 uses code36. Remains RC pending physical visual confirmation and existing production/endurance/signing-key recovery gates.

# 0.12.0-rc1 — Reviewed offline text library

- 21 sourced Arabic entries: 9 complete Quran verses, 7 hadith matn, 5 remembrance formulas. The previous nine entries are unchanged. User approved the twelve additions before integration.
- Optional explicitly saved library updates, OFF by default, with validated-internet checks while Studio/Dream is visible, a 15-day successful-check cadence and bounded failure backoff.
- Signed versioned text-only payloads, pinned public certificate, atomic cache, rollback/tamper rejection and bundled offline fallback. No account, new permission, hidden polling or raw API corpus import.
- Preserve all existing design, media, prayer/weather/football/occasion settings, fonts and Save/Cancel. Production package/signing identity unchanged; versionCode35, API28+.
- Corresponding dev2 installed on Mi Box with byte-identical saved settings and successful Settings launch/Dream registration. Expanded-text owner visual review, independent signing-key restore, production-TV/endurance and wider-device gates remain open; this is RC, not Stable.

# 0.11.0-rc1 — Unified reading and occasion countdowns

- Publish the owner-accepted 0.11.0-dev2 behavior with the established production certificate, versionCode32, Android API28+.
- Unified Quran/hadith/remembrance combinations with read-only migration of the previous two controls; explicit Save/Cancel retained. Two small authenticated devotional selections retain traditional references.
- Automatic nearest occasion, Founding Day (22 February), fixed occasions and a staged custom name/Gregorian date editor with Arabic-digit/leap-date validation. Hijri dates remain marked estimates.
- Independent occasion line under the dates; never replaces a favorite-team card.
- Football competition metadata and a local kickoff countdown, bounded parsing/cache compatibility and no extra network requests. Free endpoint home-only/coverage limitations are explicit.
- Correct bilingual place captions from actual photo provenance; isolate imported-video captions from fallback photo location.
- Preserve all existing cinematic media, fonts, prayer/weather behavior and preferences. No personal video, badge, live-score subscription, new permission or account is bundled.
- Accepted by the owner on Mi Box; host framework tests cover API28/34. Remains RC pending independent signing-key recovery and isolated production/wider-hardware/endurance gates.

# 0.10.0-rc1 — Saudi Smart Ambient community release

- Correct ICU clock/Gregorian/Hijri timezone propagation discovered by UTC CI; add midnight/device-zone regression coverage.
- Publish the owner-accepted dev5 feature baseline with the established production identity, package com.ufuq.dream, versionCode28.
- Complete offline Arabic daily Quran/Hadith selections with source/license notices; optional favorite-team next fixture with bounded foreground networking/cache.
- Opposite editorial/clock columns, automatic/left/right placement and compatible legacy-position migration; content-sized translucent backdrops disappear when empty.
- Shared 12/24-hour formatting for clock/prayers/fixture, separate saved Arabic/English fonts with only the active language selector shown.
- Contextual prayer/weather/greeting/media controls, preserved hidden preferences and explicit Save/Cancel. Unified fixed-background library replaces duplicate picker paths.
- 13 licensed photos, no bundled private footage; hardware video playback/local import/static fallback retained.
- Updated Arabic/English guides, screenshots, credits, privacy, provider terms, rollback and readiness documentation.
- Remains RC pending independent signing-key recovery and broader isolated production-device/endurance acceptance.

# Unreleased — build and test maintenance

- Review checksum-verified Gradle9.8.2, test-only Robolectric4.17 and SHA-pinned checkout7/setup-java6/upload-artifact7 together.
- Keep AGP8.7.3/KGP2.0.21 after reproducing the AGP9.5 external-Kotlin conflict; coordinate that migration separately.
- Production sources, accepted public APK and published tags are unchanged. See docs/maintenance/DEPENDENCY-REVIEW-2026-11.md.

# 0.9.0-rc1 — Smart Ambient (public prerelease)

- Arabic / English Studio and screensaver presentation; numerals follow language, with explicit Save/Cancel.
- Validated rolling 30-day prayer calendar, offline coverage, proactive refresh, bounded retries and city/method isolation.
- Resilient weather: cancellation admission fix, validated cache, typed failures, active-only refresh and connectivity awareness.
- Sources and technical metadata moved to settings; restrained adjacent weather attribution retained.
- Video picker stub detection, fixed-mode personal Video Library and two-way horizontal navigation back to tabs.
- Current prayer uses theme accent; next prayer name/time stay neutral, only the countdown uses the secondary date tint.
- Existing public photos, themes, media playback, placement and migration preserved; no bundled personal videos.
- Not Stable: production-signed isolated-device acceptance, sleep/wake, broader hardware coverage and independent signing-key restore verification remain open.

# 0.9.0-rc1-local (not published)
- Generation-safe weather cancellation, typed errors, connectivity awareness and bounded retry/backoff; no invented sample temperatures.
- Atomic validated30-day prayer ranges across Gregorian boundaries with offline cache and proactive refresh.
- Technical copy moves to settings; a minimal required weather attribution link remains beside actual data.
- API28/34 framework and targeted regression coverage; physical/endurance evidence recorded separately.

# 0.9.0-dev2 (local review only; not published)
- Optional AlAdhan prayer source with exact city/date/timezone/method/school validation, ISO8601 offsets, bounded validated cache and explicit source labels.
- No automatic substitution of local calculations when online data is absent. Local calculations remain a separate choice; earlier development preferences retain their offline source.
- Real service fixtures cover Saudi cities, Ramadan and London DST; online prayer requests require saved consent and an active Dream/Studio.
- Debug update for owner review uses the accepted debug certificate, not the incompatible public production certificate. No GitHub publication authorized for these changes.

# 0.9.0-dev1 (unreleased)
- Optional offline prayer panel with next prayer,Saudi-first cities,Umm al-Qura/MWL and Asr parameters; calculated/not official labels.
- Optional Open-Meteo weather,temperature units,age/cache,failure fallback and saved-opt-in network lifecycle.
- Registry-driven information safe band,shared live preview,staged smart preferences and4th Arabic section.
- INTERNET permission for weather only; no location/tracking SDK. Native icon graphics.
-0.8.3 remains RC: owner reports no independent signing backup/recovery and no isolated second TV; no current Mi Box changes.

# 0.8.3-rc1

- First production-signed, installable public release candidate; package unchanged, versionCode15.
- Scoped local video import without ADB; existing hardware playback, fallback and Save/Cancel retained. No video redistributed without rights.
- All 13 photo licenses rechecked; rights evidence retained.
- Release/debug builds in CI, read-only unsigned artifacts, issue/PR templates, Dependabot and tracked-file disclosure checks.
- Pending physical-TV import acceptance, independent signing backup and broader TV testing; not a stable certification.

# Changelog

## 0.8.2
- Approved on the personal Mi Box S/API28 setup.
- Restrained motion contrast, longer bounded local video support and natural-end playlist scheduling.
- General Saudi scenery appears in All only, without false city labels.
- Shared Studio/Dream rendering, existing Save/Cancel and preference compatibility retained.
- Public preparation: MIT code license, separate photo notices, privacy/contribution/architecture/release documentation, reproducible host media fixtures and source/media validation gates.

The private approved video is not part of public distribution. Repository-preparation changes do not replace the accepted installed APK.
