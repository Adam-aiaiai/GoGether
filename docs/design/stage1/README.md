# GoGether UI refresh — stage 1

Date: 2026-11-30. Working branch: `design/local-ui-refresh`.

## Completed foundation

- Five independent RGBA category images are stored in `app/src/main/res/drawable-nodpi/illustration_*_v1.png`.
- `RefreshDesign.kt` defines the approved visual direction as reusable Compose tokens.
- `PreparedCategoryArtwork.kt` provides the new artwork renderer; existing screens still use their current renderer. It sizes the visible artwork using measured alpha bounds rather than the entire padded image canvas.
- `review.html` displays the actual source assets, size comparison, design parameters and the additional-category proposal. Open the HTML locally, or serve the repository root and visit `/docs/design/stage1/review.html`.
- `approved-five-icons.png` and `approved-two-column-concept.png` preserve the accepted references. `additional-categories-proposal.png` is a proposal for Photography, Board Games, Reading and Others, awaiting user review before extraction/integration.

## Implementation specification

The generated mockup does not define exact device measurements. The numbers below are explicit implementation starting points for stage 2, to verify in the Android emulator.

| Element | Specification |
| --- | --- |
| Category visible artwork | 44 dp reference × 0.92 = 40.48 dp |
| Artwork slot / category cell | 52 dp / 64 dp, with at least a 48 dp touch target |
| Category label | 11 sp / Medium 500 / 16 sp line height |
| Grid | 16 dp side margins, 12 dp gutter; readable single-column fallback for narrow/large-type layouts |
| Card title | 15 sp / Medium 500 / 20 sp line height, reserve up to two lines |
| Date and location | 12 sp / Normal 400 / 17 sp line height; location one line with ellipsis |
| Availability / personal status | 12 sp / Medium 500; always textual, not color-only |
| Photo category badge | 11 sp / Normal 400 |
| Card | White, 18 dp corners, 12 dp content inset |
| Vertical rhythm | Photo → title 10 dp; title → metadata 8 dp; metadata rows 5 dp; metadata → status 8 dp |
| Cover | 4:3 for discovery grid; handle crop and illustrated fallback separately |
| Section heading | 20 sp / Semibold 600 / 26 sp line height |
| Primary action | Minimum 48 dp height; use existing interaction behavior |

Primary orange remains `#F45B2B`. Body/title text uses `#26272B`; secondary text `#646870`; canvas `#F7F7FA`; border `#ECE9E6`. Availability text uses `#267047` and waitlist text `#AF4522`. Orange brand color should not automatically replace small body text. Use light peach/lilac/gold backgrounds for selected presentation surfaces, and restrained white form/list surfaces.

## Artwork provenance and production notes

All new images were created using the built-in `image_gen` tool from the user-approved generated reference, not copied from Klook or another app. Exact prompts are preserved in `image-prompts.json`. `asset-manifest.json` records source outputs, SHA-256 values, image dimensions, alpha bounds and corner alpha checks. The earlier IconPark vectors and license remain in place for the current screens and unapproved-category fallbacks.

The five original transparent outputs are retained at 1254 × 1254 pixels, about 4.0 MiB combined. This is the source artwork set. Before wiring many category images into scrolling screens in stage 2, assess packaged asset size and image decode memory, create delivery-size exports or use sampled decoding as appropriate, and inspect the resulting small artwork. Preserve these source files when producing optimized versions.

The generated extra-category board is a style proposal, not an Android resource sheet. Confirm it before preparing four separate assets. The closed coral book distinguishes Reading from the open blue Study book. Board Games uses a die and pawn; Others uses a group of four shapes.

## Scope and local recovery

Stage 1 adds resources, a renderer, tokens and review documentation. It does not connect the new components to screens or change the existing UI, repositories, navigation or activity data. No APK is installed as part of this stage. Stage 2 will implement the approved homepage and details using this foundation.

The complete pre-stage working-tree snapshot is `verification/design-stage1/before-stage1.tar.gz`, with hashes and branch/head recorded in `before-stage1.json`. It includes the prior uncommitted preview work. The `verification/` directory is ignored by Git. Recovery should extract this archive into a separate directory for comparison; do not overwrite an actively edited checkout blindly.

Publishing remains a separate step after local acceptance and explicit GitHub push authorization.

## Verification

- Checked all five files for real RGBA transparency, transparent corners (alpha at most 2/255), image dimensions and visible bounds. Inspected their actual HTML rendering on white and gradient backgrounds at large and mobile-style sizes.
- Compared the pre-stage SHA-256 manifest with the working tree: every pre-existing tracked/untracked source file remained byte-identical at completion; all stage-1 changes are additions.
- The first build encountered an unreadable old dex intermediate in the existing build directory. Rebuilt with an isolated temporary build directory: `:app:assembleDebug` succeeded in 16 seconds (38 tasks), using the demo backend and cached dependencies.
- New Kotlin components and all five resources compiled and packaged successfully. Existing unrelated deprecation warnings remain. Functional/device regression tests were not rerun because the new renderer/tokens are not connected to any existing screen yet.
- Local build logs, build-path information and recovery snapshot are in `verification/design-stage1/`. The review page is `docs/design/stage1/review.html`. No APK installation or GitHub publication was performed.
