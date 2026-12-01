# GoGether UI refresh — stage 3

Date: 2026-11-30. Local branch: `design/local-ui-refresh`.

This stage implements the three remaining main destinations from the agreed six-stage plan: Create, My Events and Profile. The accepted discovery homepage and detail layout remain the visual reference. All work stays in the local preview checkout; no GitHub push is performed.

## Changes

### Create

- A full-width cover entry shows the existing photography illustration and a clear photo action. A selected cover uses a 16:9 preview with separate change/remove actions.
- White surfaces separate the essentials, date/location and participation requirements against the shared light canvas. The category selector uses the approved small artwork.
- The current draft retention, date/time pickers, cover selection, validation, submit callbacks and test tags remain in use. Errors have a polite accessibility announcement.
- Paired time/deadline fields stack below 300 dp of available section width or above a 1.25 font scale.
- Edit and Reuse share the same form implementation but keep their previous visual presentation. Their dedicated redesign remains in stage 4; the existing publish/edit persistence journey is checked for regressions.

### My Events

- The personal list remains single-column. Cards use an 88 dp thumbnail, a 15 sp Medium title, time/location and the existing participation summary. Waitlist position, organizer status, withdrawal, attendance and review text retain their underlying meaning.
- Notifications become a neutral entry card with a count when unread updates exist. The current tab is orange; inactive tabs use secondary text.
- The lazy list renders rows as needed and preserves its position when returning from details. Empty lists retain an Explore or Create entry as appropriate.
- No second copy of the registration/attendance rules is introduced; cards use `personalEvents` and `participationSummary`.

### Profile

- A photo/identity surface groups avatar, name, signature, edit action and existing statistics. The account menu retains privacy/settings, demo account switching and logout actions.
- At large font scales, the name gets a full row below the avatar/account controls.
- Interest chips reuse the approved artwork and wrap naturally. History renders only the actual rows (up to three) or a compact empty message, removing fixed blank placeholders.
- The main page's history thumbnails use the image/fallback artwork system. The separate history screen and profile editor remain for stage 4.

`RefreshComponents.kt` contains the shared page, surface, heading and empty-state primitives. No new image assets or dependencies are added. Existing asset provenance remains in the stage 1–2 documentation.

## Local review and data boundaries

The review page is `http://127.0.0.1:8769/docs/design/stage3/review.html`. It displays real Android screenshots and links to the preceding stage. The `Gogether_Design` emulator (`emulator-5556`) holds the installed demo preview; use its Create, My Events and Profile tabs to interact with the changes.

Screenshots use isolated in-memory fixtures to demonstrate joined, waitlisted, hosted and past activities. They do not insert those records into the installed preview dataset. The pre-stage snapshot is retained for an exact comparison after device checks. The original checkout and original emulator are separate.

## Verification evidence

Final results: 258 JVM tests passed; 15 distinct UI tests passed (12 page/layout checks in the combined run plus all 3 account/event integration tests in the final recheck). Lint reports 0 errors and 57 existing warnings. The preview snapshot is byte-identical before/after testing, and the final APK is installed on `emulator-5556`.

Evidence is stored under Git-ignored `verification/design-stage3/`:

- `before-stage3.tar.gz` and `before-stage3.json`: source backup and hashes before this stage.
- `preview-data-before.json` and `preview-data-after.json`: installed preview data before and after testing.
- `preview-data-after-launch.json` and `installed-preview.png`: data and foreground app after opening the installed preview.
- `build-path.txt` and `isolated-build.init.gradle`: independent build outputs.
- `build-refined.log` and `build-final-tests.log`: final application/test builds and static checks.
- `device-tests-main.log`: the combined UI run; `account-regression-final.log`: the affected account-flow recheck after test synchronization/locator fixes. Earlier failed runs are retained for diagnosis.
- `result.json`: final counts and APK/source verification details.
- `screenshots/`: the captures shown in the local review page.

The initial full build passed. A subsequent incremental Kotlin compilation lost top-level symbol resolution; rebuilding with `-Pkotlin.incremental=false` completed successfully. The local build workaround does not change project dependencies or application behavior.

Existing UI assertions were updated where the intended design contract changed: notification cards use page margins, profile sections reflow with content, off-screen lazy rows require container scrolling, and event details use Back to reach root navigation. The phone/tablet margin assertion accounts for physical-pixel rounding in forced-size test viewports. Account confirmations now target a clickable action inside the dialog instead of relying on global text order, and finish the press animation before polling disk-backed state. The production cancellation/logout paths are unchanged.

Tests exercise the local demo presentation and affected interactions, not a complete connected-backend regression. Source backups can be extracted into a separate comparison directory if a previous layout is needed.

## Next agreed stage

Stage 4 covers the remaining subpages: profile editing, event editing/reuse, notifications, conversations, questions, management, check-in, reviews, history, authentication and settings. Stage 5 is the application-wide verification pass. Stage 6 is cleanup and publishing after explicit approval.
