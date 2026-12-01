# GoGether UI refresh — stage 4

Date: 2026-12-01. Local branch: `design/local-ui-refresh`.

This stage extends the approved visual system into profile editing, event editing/reuse, notifications, questions/conversations, management, check-in, reviews, history, authentication and privacy/report settings. The accepted Explore double-column cards and smaller category artwork remain the reference. Changes are local; publishing remains a separate stage after approval.

## Presentation

- Shared task pages use a light canvas, white 18 dp cards, consistent 16 dp page insets and readable title/body hierarchy. Activity summaries use cover thumbnails with the approved category artwork as fallback.
- Edit Profile separates the cover/avatar, personal fields and wrapping interest choices. Save remains in the page header. Event Edit and Reuse now use the same grouped form and responsive field pairs as Create.
- Notifications use an avatar or event thumbnail, a compact title, message preview and separate time. Interaction/activity tabs, unread status and the original deep links remain available.
- Questions keep replies attached to their question; conversations group each entry and its actions. Management separates attendance, meeting details, activity information, people and announcements.
- Participant check-in, organizer desks, attendance and review screens adopt the same surfaces. QR visibility, expiry, request uncertainty, eligibility and receipt states retain their feature logic. Review stars stack above their label in narrow or large-text layouts; privacy and optional fields remain accessible.
- Profile history uses compact image rows. Authentication and registration reuse the small category artwork. Privacy/report controls are grouped by purpose.
- The cloud attendance filter's “Not checked in” count now excludes the organizer, matching the participant roster it filters.

No dependencies or artwork assets were added. Image provenance remains in stage 1–2 documentation. The existing local and connected backend interfaces, permission checks, draft persistence and validation remain in use.

## Review

Open `http://127.0.0.1:8769/docs/design/stage4/review.html` for actual Android captures. The visible `Gogether_Design` emulator provides the interactive local demo. The gallery includes separate fixture accounts and activities to illustrate populated states; those records are not inserted into the installed preview.

## Verification

Final results: 258 JVM tests passed; all 75 distinct affected UI tests passed across the initial and targeted follow-up runs. Lint reports 0 errors and 57 warnings. The installed APK hash matches the verified build, and the preview snapshot is byte-identical before/after installation and launch. The review page contains 23 actual captures.

Build, tests, screenshot captures and final installation are recorded under Git-ignored `verification/design-stage4/`; `result.json` contains the measured results.

- `before-stage4.tar.gz` and `before-stage4.json`: source backup and hashes before editing.
- `preview-data-before.json`, `preview-app-data-before.tar`: installed preview data backup.
- `isolated-build.init.gradle`, `build-path.txt`: separate build output directory.
- `build-refined.log`: final application/test APK build, JVM tests and lint. `build-capture-final.log` compiles the final screenshot helper.
- `device-tests-first.log`: first affected-flow run, including diagnostic failures.
- `device-tests-recheck.log`: 18 of 19 follow-up checks passed, with one ambiguous screenshot-root failure. `device-tests-capture-final.log`: the remaining management/conversation flow passed after targeting the actual dialog. The initial seven failures were old scroll/visibility locators; their underlying interaction assertions were retained.
- `screenshots/`: real Compose/device captures used in the review page.

UI tests run in a read-only, headless clone on `emulator-5558`, using the custom design AVD directory. After closing the clone, the interactive preview on `emulator-5556` is opened and updated. A simultaneous writable launch was rejected by the emulator lock; closing the test clone resolved it. The original checkout and original AVD remain separate. Screenshot data does not replace the user's stored preview data.

Existing navigation tests now scroll the lazy personal-activity list before accessing an off-screen activity. Profile editor tests scroll to the intentionally separate interest section. These preserve their interaction assertions while accommodating the approved layout.

Connected presentation is checked through isolated test fixtures and stubs, not a live Firebase end-to-end session. The next agreed stage is application-wide verification and visual adjustment; GitHub publication follows explicit approval.
