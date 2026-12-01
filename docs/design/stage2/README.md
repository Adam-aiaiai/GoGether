# GoGether UI refresh — stage 2

Date: 2026-11-30. Local branch: `design/local-ui-refresh`.

Stage 2 implements the approved discovery homepage and event detail design in Android Compose. The local review page is `review.html`; its images are actual emulator captures. The running preview uses the demo backend on the separate `Gogether_Design` AVD (`emulator-5556`). Publishing to GitHub remains pending local acceptance and explicit authorization.

## Implemented

- Discovery uses two columns with 16 dp side margins and a 12 dp gutter. Card titles use 15 sp, Medium 500 and 20 sp line height, with two reserved lines. Metadata uses 12 sp normal text; status has its own line area. Cards use 18 dp corners, white surfaces and 4:3 covers.
- All nine categories have consistent independent transparent artwork. The five previously approved icons use a 40.48 dp visible extent: 8% smaller than the 44 dp reference. The four supplementary categories follow the approved camera, die/pawn, closed coral book and four-shapes proposal. Controls retain their larger touch area.
- The header combines the soft color background, white search field and artwork row. Search, category selection, date chips and advanced filtering retain their existing data behavior.
- A lazy feed renders visible rows. Widths below 360 dp or font scales above 1.25 use one column. Category cells expand with font scale while artwork stays the same size.
- Photo-backed cards retain the event's image. Missing or unavailable images use a category illustration. No emoji are used in the new category row or cover fallbacks.
- Details group time/location, participants, joining requirements, description, host and registration information into clearer surfaces. The primary action remains fixed at the bottom; feedback appears above it so it cannot block cancellation. Detail navigation restores the discovery scroll position after the shared scaffold changes height.
- Empty discovery results provide the relevant clear-filter or create-activity action.

The other main screens retain their existing layouts for later stages. Shared cover fallbacks use the new artwork wherever the existing cover component is used. This stage does not change repositories, backend rules, registration policy or production seed data.

## Assets and performance

`additional-asset-manifest.json` records the four new image files, source outputs, alpha bounds and hashes. `image-prompts.json` preserves the exact image-generation prompts. These are generated assets based on the approved concept; they are not Klook assets.

Source PNGs remain at 1254 × 1254 with transparency. The renderer decodes off the UI thread at approximately 314 × 314 using a sample factor of four and shares a bounded 6 MiB bitmap cache. Alpha bounds normalize the visible artwork size across differently padded source canvases. Future release packaging can separately optimize source asset size.

## Validation and local data

- Demo APK and instrumentation APK build successfully with cached dependencies.
- 258 JVM unit tests pass, including card status priorities and registration state cases.
- Android lint reports zero errors and 57 warnings, matching the pre-stage warning count.
- Eleven targeted device checks pass: filtering, empty-state creation, confirmed registration and cancellation, waitlisting, two-column geometry and scroll restoration, 320 dp width, 1.6 font scale, three scheduling-conflict cases, and two participant-list cases.
- The final font-scale refinement is rechecked through the six `DesignPreviewTest` cases. Screenshots include the homepage, detail, waitlist, empty state, scrolled feed, narrow screen, large text, registration feedback and supplementary categories.
- These checks cover the local demo presentation and affected interactions. The full legacy device suite and connected-backend regression suite were not run.

The previous preview stored three photos as numeric Android resource URIs. Adding resources changes those IDs, so an explicitly gated preview-only migration replaced exactly those three known fixture URIs with stable resource names. Before/after comparison verifies all other snapshot fields are identical. Registration tests use in-memory fake repositories and do not write registrations into the installed preview dataset.

## Recovery and evidence

`verification/design-stage2/` is Git-ignored and contains:

- `before-stage2.tar.gz` and `before-stage2.json`: local source backup and hashes before this stage.
- `before.apk`, `preview-data-before.json` and `preview-data-after-migration.json`: installed preview recovery data.
- `isolated-build.init.gradle` and `build-path.txt`: temporary build-directory configuration, avoiding the existing checkout's stale build intermediates.
- `build-accepted.log`, `device-tests-interactions.log` and `device-tests-accepted.log`: build and device verification evidence.
- `screenshots/`: real Android captures used by the local review page.

Restore backups into a separate comparison directory first rather than overwriting an actively edited checkout. The original `GoGether` checkout and the original emulator remain separate from this preview.

## Local review

Open `http://127.0.0.1:8769/docs/design/stage2/review.html` while the existing repository-root preview server is running. To interact with the actual app, use the `Gogether_Design` emulator. Start by reviewing icon size, the first two activity cards and the detail information groups, then try filtering and returning from a scrolled card.

After this stage is accepted, continue the agreed redesign of the remaining pages, followed by final application-wide checks and a separately authorized GitHub push.
