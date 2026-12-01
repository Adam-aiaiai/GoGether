# Local UI preview — round 1

Base: `fix/backend-privacy-waitlist`, `aef9304cd268005e915c16f71071522e7337567e`.
Local working branch: `design/local-ui-refresh`. No remote publication.

## Scope

- Explore: warm color fields, translucent-looking search surface, colored category artwork,
  compact filter controls, actionable empty states.
- Event cards: consistent 16:9 covers, image-error fallback, clear time/location and capacity.
- Details: shared cover system, one description, illustrated fact rows, secondary Q&A action,
  fixed registration/management action. The detail route uses Back and its action bar;
  the four-tab navigation remains on top-level pages.
- Create/Profile/My Events layouts remain for round 2. They reuse the updated event cards.
- Existing registration, waitlist, check-in and privacy rules are unchanged.

The top treatment uses static radial gradients and a white translucent-looking search surface.
It does not claim to implement Apple's Liquid Glass or live backdrop refraction.

## Dedicated preview

The original `Medium_Phone` is retained. The preview AVD is `Gogether_Design`,
stored under ignored `verification/ui-refresh/avd` and normally connected as `emulator-5556`.
Always check `adb devices -l` before installing or running setup.

`DesignPreviewSetup` is an explicitly enabled instrumentation fixture (`prepareDesignPreview=true`).
It refuses to overwrite edited or signed-in data and becomes a no-op after initial preparation.
An untouched automatically persisted stock seed is accepted only after exact model comparison
and is backed up before adding the preview photos and selecting Finn.
It uses the standard Demo accounts and activity rules, with Finn signed in and fresh activity dates.
Three stock photographs illustrate the sample activities; they are not photographs of the named venues.
Photos live in `src/debug/res`, and setup lives in `src/androidTest`; release seed data is unchanged.

Do not reset the original emulator to refresh preview data. Use a new dedicated AVD if a new
date-relative fixture set is required; preserve any manual preview edits first.

## Asset provenance

### Category vectors

IconPark by ByteDance, Apache-2.0:
https://github.com/bytedance/IconPark

Source catalog: https://github.com/iconify/icon-sets/blob/master/json/icon-park.json

Selected icons: badminton, bookshelf, peoples-two, tent, communication, camera,
game-handle, book-open, sun. Local modifications: coordinated category palettes and
2.8-unit strokes. Conversion is recorded in `import_category_icons.py`.
The full license is bundled in `app/src/main/assets/licenses/IconPark-Apache-2.0.txt`.
The small search filter symbol is drawn locally.

### Debug-only sample photographs

- Badminton court — Palak Pitroda:
  https://unsplash.com/photos/empty-indoor-badminton-courts-with-blue-flooring-AILEpOyczIk
- Board game — Jacques Dillies:
  https://unsplash.com/photos/a-table-with-a-game-board-and-game-pieces-on-it-5ao1SPVofnE
- Forest path — Jason Mendes:
  https://unsplash.com/photos/person-walking-down-a-sunlit-forest-path-Uep67aaDAFY

License: https://unsplash.com/license. Exact downloaded URLs: `photo-sources.json`.
These images are preview assets; this UI change does not assert any association between
the photographed locations and the application's sample venue names.

## Review order

1. First impression: header warmth, category artwork, text size and first-card position.
2. Scroll: card density, cover crop and fallback artwork.
3. Details: facts, fixed action, return to Explore.
4. Filters: selected state and no-result action.
5. Adjust round 1 based on the user's feedback, then extend the approved language to other pages.
6. Publish only after the user explicitly approves the final result and GitHub push.

## Verification — 2026-11-30

- Debug application and Android test APK assembled successfully.
- 255 JVM unit tests passed, zero failures/errors/skips.
- Lint completed with zero errors and 57 warnings (not a warning-free build).
- Three focused device tests passed: filtered empty state and clearing; fixed waitlist
  action and queue position; confirmed registration and Back navigation; empty-library
  action opening Create.
- Explicit preview setup passed on the dedicated AVD after preserving the untouched seed.
- Inspected screenshots of Explore, event details, waitlist state and empty state.
- Full legacy device/backend regression has not been rerun for this local design preview.
- Evidence is under ignored `verification/ui-refresh/`.
