# Changelog

All notable changes to IDSheet Studio are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/). The release workflow publishes the section that
matches a pushed tag as that release's notes.

## [Unreleased]

## [1.0.2] - 2026-12-09

### Added
- Material 3 Expressive theme and motion through the latest stable Compose Material 3 release.
- Export PDF action in the project toolbar on every tab, with clear guidance when no copies are set.
- Keyboard and landscape support, TalkBack crop-move actions and clearer control semantics.
- Full photo-size preset picker for the default size in Settings.
- Fill the page: one tap sets a photo's copies to the most that fit without adding pages.
- Print-quality check: effective DPI in the editor, a low-resolution chip on photos and a warning
  on the export screen.
- Save as image: export a photo as a JPEG at an exact pixel width, optionally under a file-size limit.
- Optional calibration ruler in the bottom margin for checking print scale.

### Changed
- Updated Compose, Lifecycle, DataStore, WorkManager, Kotlin Serialization and KSP.
- Timed, dismissible messages and rotation-safe dialogs.
- CI now builds the minified release APK as well as the downloadable debug APK and retains
  instrumentation reports for 30 days.

### Fixed
- Clean release notes in the update popup and one database write when adding another photo size.
- Existing cut-outs no longer offer an accidental repeat API charge; redo and batch removal ask
  for confirmation, and duplicate queued requests are ignored.
- Photo editor controls remain reachable in landscape and above the keyboard.
- Switching units during editing no longer resets after a database update.
- Enabling equal margins immediately applies the top margin to every side.
- Sheet previews fit short screens, and invalid custom dimensions cannot be saved.
- Update downloads require a checksum, are limited to GitHub HTTPS hosts and 200 MB, and signature
  verification now supports Android 9 archives. remove.bg API keys are never forwarded on redirects.
- Release uploads keep an existing APK and its checksum consistent during repair runs, and new
  tag-created releases stay draft until their verified APK is attached.

## [1.0.1] - 2026-10-29

### Added
- Cutting lines: dashed lines along every photo edge for straight cuts with a ruler, scissors
  or a trimmer (the new default for new sheets), plus a colour choice for all cutting guides.

## [1.0.0] - 2026-10-29

### Added
- Photo import from the system photo picker (multiple photos at once; JPEG, PNG, WebP, HEIC).
- Background removal through the user's own remove.bg API key, with a pure white (or custom
  colour) background. The key is encrypted with the Android Keystore.
- Crop editor with pinch-to-zoom, drag to reposition, twist or 90° rotation, straighten slider
  and a passport face guide.
- 28 photo-size presets (passport, visa, ID, stamp and country specific) plus custom sizes in
  millimetres, centimetres or inches.
- Individual size and quantity for every photo, and "Add another size" to print one portrait in
  several sizes on the same page.
- Auto-align face (on-device face detection) and a custom background colour picker.
- Page alignment options (left/centre/right, top/middle/bottom, spread evenly).
- Paper presets A4, A5, Letter, Legal, 4 × 6 in and 5 × 7 in, custom paper, portrait and
  landscape, exact margins and photo spacing.
- Optional page border and photo borders with thickness, colour, style (solid, dashed, dotted)
  and inset.
- Smart multi-page layout (neat rows or maximum fit, chosen automatically), optional rotation,
  manual drag-to-reposition and crop marks or cut lines.
- Print-ready multi-page PDF with exact fractional page sizes, 300–600 DPI images, a read-back
  verification of every page and photo size, preview, share, save and Android printing.
- Offline projects: save, reopen, edit, rename, duplicate, delete and export.
- Automatic update popup when a new GitHub release is published (checked on every app start,
  hourly at most, and every 6 hours in the background with a tap-to-update notification), with
  changelog, Update, Later and Skip version, and a verified in-app install (SHA-256 checksum,
  package name, version and signing certificate).
- Material 3 design with dynamic colour, light and dark themes and expressive motion.

[Unreleased]: https://github.com/riyadmondol2006/IDSheet-Studio/compare/v1.0.2...HEAD
[1.0.2]: https://github.com/riyadmondol2006/IDSheet-Studio/compare/v1.0.1...v1.0.2
[1.0.1]: https://github.com/riyadmondol2006/IDSheet-Studio/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/riyadmondol2006/IDSheet-Studio/releases/tag/v1.0.0
