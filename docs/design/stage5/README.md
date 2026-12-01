# GoGether UI refresh — stage 5

Date: 2026-12-01. Local branch: `design/local-ui-refresh`.

This stage checks the refreshed app across navigation, forms, registration, coordination, check-in, reviews, persistence and responsive presentation. The accepted double-column discovery cards, 15 sp Medium card titles and 40.48 dp category artwork remain the visual reference.

## Local refinements

- The Explore greeting now shares the header width explicitly with the brand. A long display name can wrap to two lines and then truncate, while the complete name remains available in Profile.
- Personal and Registration privacy choices wrap on small screens and use the shared selected-state styling.
- Legacy journey tests follow the visible Back navigation from event details, scroll lazy activity rows into view and locate the revised notification/count wording. Their original business assertions are retained.

## Verification approach

The full existing device suite is run against the stage-4 APK as a baseline. Failed cases are diagnosed, and affected cases plus the new responsive checks are rerun against the stage-5 build. The new checks cover 400 dp phone, 320 dp with 1.6 font scale, 740 dp landscape and 840 dp tablet layouts; long names; privacy semantics; form retention during viewport changes; the fixed detail action; and unavailable-cover fallback. Forced viewport changes test responsive layout and do not by themselves prove Activity recreation behavior. A separate two-process test checks review-draft and photo restoration after force-stop.

All device tests use an isolated read-only clone of `Gogether_Design` on `emulator-5558`. The user's interactive preview on `emulator-5556` is reopened after testing and updated with the verified APK. Its stored snapshot is backed up and compared before/after installation.

The demo backend and isolated connected-backend stubs are used. Live Firebase end-to-end behavior, camera hardware and real GPS are outside this UI verification. The manual fixture/setup classes and Firebase-specific suite are excluded from the general baseline; `FeedbackDraftRestartTest` is run separately in two processes.

Evidence is under Git-ignored `verification/design-stage5/`: source/data backups, Gradle logs, raw instrumentation results, screenshots and a final result manifest. Source changes remain local pending user review and separate publication approval.

## Results and review

- 258 JVM tests passed. Lint: 0 errors, 57 warnings.
- All 284 distinct device checks passed across the baseline and targeted follow-up runs. This comprises 277 existing general-suite checks, five new responsive checks and two separately executed draft-restart checks. `latest-device-results.json` maps every check to its successful evidence run.
- The baseline passed 254/277; its 23 failures used old navigation, scroll or wording locators. The 65-check follow-up passed 63; the remaining two needed native picker-dismissal synchronization and scrolling to the newly created personal-list card. Both then passed. The new responsive harness also needed an unmerged text locator and measurement corrections for centered text and simulated viewport coordinates; its final five-check run passed completely.
- Actual captures were inspected for long names, ordinary phone layout, small/large-text layout, landscape, tablet, privacy choices, form retention, detail actions and cover fallback. No navigation-bar visual change was needed: the initial text diagnostic confused paragraph alignment offsets with overflow.
- The accepted category assets, artwork size and card typography are unchanged in this stage. Application source changes are limited to the Explore greeting/brand allocation and wrapping privacy choices.

Open `http://127.0.0.1:8769/docs/design/stage5/review.html` for 11 actual screenshots and links to the earlier main/deep-page galleries. Open GoGether in the visible `Gogether_Design` emulator to interact with the local demo. The gallery uses isolated fixture states; the first capture shows the installed preview itself.

`result.json` records per-run totals, APK hashes and the installed preview's data comparison. `before-stage5.tar.gz` and `before-stage5.json` preserve the starting source; `preview-app-data-before.tar` and `preview-data-before.json` preserve the starting preview data. Installation uses `adb install -r` and does not replace it with test fixtures.

The next step is user review of the local result, followed by release/commit preparation and separately authorized GitHub publication.
