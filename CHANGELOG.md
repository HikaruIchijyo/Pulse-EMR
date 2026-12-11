# Changelog

## [1.1.0] - 2026-06-10

### Added
- Modern (Osler/Stream-inspired) UI as default, with Classic still available in Appearance.
- Real glass surfaces (translucent tint + edge highlight) for cards, tiles, chips, dock, and home.
- Glass navigation bar in Modern style (matches Osler-style glass treatment).
- Modern is now a single fixed dark glass theme; Light/System/Dark/AMOLED options appear only in Classic.
- “Glass cards” toggle in Appearance (Modern) to switch translucent glass vs solid dark cards.

### Fixed
- Settings category groups and profile card now use glass tint and readable theme-aware text.
- Edit Profile qualification/specialization picker fields and picker sheets now follow glass/solid theme (no dark black fields).
- Patient list/detail/history text readability and bottom-sheet tint/scrim issues.
- Bottom sheets (score/lab tests/pickers/medicines etc.) open partially and are draggable instead of forcing full height.
- Home Backup quick action now opens Backup & restore settings.
- Status-bar spacing so content no longer collides with the clock.


## [1.1.0-beta.6]
- Real glass surfaces: light translucent fill with gradient edge highlight (`Modifier.glass`) on cards, tiles, chips, round buttons, dock and Home; translucent field containers; status bar fade so content no longer collides with the clock.

## [1.1.0-beta.3] - 2026-12-11

### Modern UI (Osler/Stream-inspired) polish
- Imported `DESIGN.md` and `AGENTS.md` (Modern design language / rules).
- Added `Lime` accent and made Modern the default interface style (Classic remains available; saved `UiStyle.Stream` id kept for compatibility).
- Modern home refresh: hero pager, glass chips, tools row, and recent-patient tiles per DESIGN.md.
- Aligned cards, buttons, search/inputs, and visit/prescription controls to the Modern round/pill style.
- Kept the stronger glow/translucent Stream surfaces from beta.2.


## [1.1.0-beta.2] - 2026-12-10

### Stream UI glow fix
- Fixed Stream glow backdrop being hidden (removed solid background overlay on settings and made root background render the glow).
- Made Stream glow stronger and Stream cards/dock slightly translucent so the glow is visible.
- Stream remains optional (Appearance > Interface style); Classic unchanged.

## [1.1.0-beta.1] - 2026-12-10

### Optional Stream UI
- Added an optional Stream UI style (Osler/Stream-inspired) alongside the default Classic Pulse UI.
- New Appearance setting: Interface style (Classic / Stream).
- Stream style includes softer glow backdrop, rounded/pill dock styling, and Figtree/Bricolage typography (OFL-licensed, notices included).
- No change to Classic UI by default; dark/AMOLED card/surface behavior preserved.

## [1.0.1] - 2026-12-08

### Small-screen fix

- Made add-patient and picker bottom sheets scrollable so the primary action
  (Save & continue / Done / Use typed value) stays reachable on small screens and
  with large font scale.

## [1.0] - 2026-12-08

### Initial stable release

Pulse EMR is an offline-first Android EMR for clinics. All data stays on-device unless you explicitly export/sync.

#### Patients & records
- Patient registration with validation (name, age, gender, contact) and auto IDs (`P-0001`).
- Guardian name (S/o · D/o · W/o), address, blood group, allergies, chronic conditions, notes.
- Patient search, recent patients, and full visit timeline.

#### Visits & clinical workflow
- Visit capture with presenting complaints and history templates (SOCRATES, OLDCARTS, ODPARA, free text).
- Examination by system (General, CVS, Chest/Respiratory, Abdomen + optional systems).
- Vitals: BP, pulse, temperature, respiratory rate, weight, SpO₂.
- Diagnosis, investigations, and treatment plan (IV/injectable, oral, other) with medicine details.
- Follow-up scheduling with overdue/today/upcoming/done status and schedule view.

#### Clinical scoring
- Built-in criterion-based scores: Alvarado/MANTRELS, Ranson, Centor/McIsaac, CURB-65, Wells DVT, GCS, NEWS2, BMI.
- Custom clinical scores (supported) with criteria and calculator.
- Scores saved with visits and included in prescription clinical summary.

#### Prescription & PDF
- Prescription builder from visit data (patient, vitals, diagnosis, medicines).
- Unique Ref. No., visit number, date/time.
- PHC-recommended letterhead (default) plus Minimal, Modern Card, Classic Serif, Compact Rx.
- PDF export/share/print via Android print dialog.

#### Backup, sync & security
- Manual encrypted backups (`.pulse.enc`) to a user-selected folder (SAF); legacy `.zip` restore supported.
- Auto backup (daily/weekly/monthly) via WorkManager; keeps latest backups.
- Merge or Replace restore with confirmation.
- Google Drive / folder sync (SAF) — two-way merge + backup, no Google sign-in/Cloud setup required.
- Optional Google account sign-in for direct Drive API sync (advanced).
- Backup/restore/sync history (last manual/auto backup, last restore, last SAF/Drive sync).
- App lock (fingerprint/face/device PIN).
- Delete all data with safety backup option (backup files are not deleted).

#### UI & experience
- Modern Material 3 Compose UI, floating navigation, bottom sheets.
- System/Light/Dark/AMOLED themes and accent colors.
- Onboarding/profile setup; settings redesigned with profile card and grouped sections.
- Fully offline by default; no analytics/tracking/accounts.

