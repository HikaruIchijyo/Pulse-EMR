# Changelog

## v0.1.18
- Fixed card colors: restored app's original theme colors (other screens unchanged) and made settings cards use the same `surfaceContainer` card style.
- Separated Google Drive/folder sync into its own settings screen; Backup & restore now shows only backup/restore settings.
- Moved Delete all data to Privacy & security (with backup-before-delete safety).
- Updated README and roadmap to reflect shipped backup/sync/security features.

## v0.1.17
- Separated Google Drive/folder sync into its own settings screen; Backup & restore now shows only backup/restore settings.
- Moved Delete all data to Privacy & security (with backup-before-delete safety).
- Fixed dark/AMOLED card colors to match the app's card styling (better contrast, no weird/dark cards).

## v0.1.16

- Settings screen redesigned (profile card, grouped sections, appearance-first, Drive/folder sync status).

## v0.1.15

- SAF folder sync (no Google Cloud/sign-in): pick a Google Drive folder (or any folder) and use two-way Sync now (merge from folder, then back up). No OAuth/console setup needed.
- Google account sign-in kept as optional/advanced.

## v0.1.14

- Fixed Google sign-in error reporting (copyable, actionable message; error 10/DEVELOPER_ERROR explains OAuth console setup).
- Settings redesign: profile avatar + name at top, Google Drive status in profile card, cardified settings (Appearance first), no section headers.
- Removed last-backup card from home screen.
- Added Delete all data (with warning, backup-before-delete option, confirmation). Backups are not deleted.

## v0.1.13

- Google Drive sync: real Google Sign-In (OAuth) — pick a device Google account, allow Drive access, connected (no manual token/password). Two-way encrypted sync (download & merge, then upload).
- Qualifications: allow selecting multiple qualifications (e.g. MBBS, MCPS) in onboarding and doctor profile.
- Visit/PDF: clinical scores moved to the Examination section (not Investigation); Investigations remain a separate section. PDF order matches.
- Prescription PDF: QR placed neatly with Ref. No. below the QR (no overlap, saves space).
- Onboarding: keyboard no longer hides clinic/hospital fields; missing profile fields stay hidden on prescriptions.

## v0.1.12

- Google Drive sync now uses **Sign in with Google** (no manual OAuth token paste).
- Drive token is refreshed automatically for sync when possible.

## v0.1.11

- Onboarding: qualification and specialization now open a picker (MBBS, FCPS, common options) with option to type custom value; keyboard no longer hides lower fields.
- Prescription/PDF: missing doctor/clinic fields (specialization, PHC Reg, PHC RL, etc.) are hidden instead of showing placeholders.
- Modern Card prescription template color updated to teal.
- Settings: added Google Drive sync section (save token, two-way Sync now, Upload, Download & merge) under Backup & Google Drive sync.
- Home: backup card shows Google Drive sync status and links to backup/sync settings.

All notable changes to **Pulse EMR** are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project follows [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.1.10] - 2026-12-07

### Added

- **Onboarding** — one-time welcome flow: name & designation (Owner / Doctor / Reception, with optional doctor details when Doctor), clinic & hospital details, then Start. Runs once per install and is skippable.
- **Home screen content** — added a Google Drive card showing sync status and a Sync now action.

### Changed

- **Google Drive sync** — added proper two-way sync: push the local encrypted backup to Google Drive, or pull the latest encrypted backup from Drive and merge it into local data.
- **Home screen redesign** — new card-based home layout: greeting header, gradient hero card with today's visits and next visit, stat tiles, quick actions, due follow-ups, recent patients and backup status. Driven by a new `HomeUiState`.

## [0.1.9] - 2026-12-07

### Added

- **Probable diagnosis suggestions** — typing in Provisional diagnosis now shows matching suggestions from a bundled diagnosis library; selecting a suggestion replaces the current typed token, auto-closes, and moves the cursor to the end (same behavior as symptom suggestions).
- **Diagnosis library** — added a large starter diagnosis list (common outpatient/inpatient conditions across systems) that auto-seeds and backfills on update without overwriting user entries.
- **Diagnosis data screen** — added a Diagnoses screen to search, add, and remove diagnosis entries.

### Changed

- **Tools screen organization** — Settings > Tools now opens a dedicated Tools screen containing Medicines, Diagnoses, Symptoms, and Clinical scores (instead of cluttering the main Settings list).
- **Backup merge includes diagnoses** — merge restores diagnosis templates from backup files when present.

## [0.1.8] - 2026-12-07

### Fixed

- **Suggestion cursor position** — after selecting an auto-suggestion (e.g. `fev` -> `Fever`), the text cursor/typing indicator now moves to the end of the replaced text.
- **Bottom nav touch ripple removed** — removed the dark background touch/ripple animation from bottom navigation tabs and the center action button.

## [0.1.7] - 2026-12-07

### Fixed

- **Suggestion dropdown size** — suggestion menus are compact (capped width, tighter padding) instead of full-width.
- **No duplicate suggestions** — suggestions are deduped by name (case-insensitive) in both medicine and symptom suggestion lists.

## [0.1.6] - 2026-12-07

### Changed

- **Settings is full-screen** — bottom navigation bar no longer shows on the Settings screen.
- **Settings reorganized with Tools** — added a Tools category containing Medicines, Symptoms, and Clinical scores.
- **Custom score flow** — Clinical scores screen now has an “Add custom score” button that opens the paste screen; the paste screen includes copyable AI prompt and example JSON structure.

### Fixed

- **Universal suggestion replacement** — typing a token (e.g. `fev`) shows matching suggestions; tapping a suggestion replaces that typed token with the selected value (instead of appending a new word) and closes the suggestion automatically. Applied to symptom and medicine name suggestions.

## [0.1.5] - 2026-12-07

### Added

- **Major Pakistan drug library expansion** — medicines list expanded to 300+
  common Pakistani brands (Panadol, Azomax, Augmentin, Flagyl, Cefspan, Risek,
  Glucophage, Norvasc, etc.) with generic/formula names, covering analgesics,
  antibiotics (penicillins, cephalosporins, macrolides, quinolones, anti-TB,
  antiprotozoals, antifungals, antivirals), GI, cardiac, diabetes, respiratory,
  steroids, allergy, neuro/psych, vitamins, endocrine/urology, topical and
  emergency/IV fluids.
- **Major symptoms expansion** — symptoms library expanded (120+) across
  general, respiratory/ENT, cardiovascular, GI, genitourinary, neurological,
  musculoskeletal, skin, endocrine, eyes, psychological and haematological
  categories.

### Changed

- **Starter library backfill** — on app update, missing bundled medicines and
  symptoms are added automatically without overwriting or duplicating entries
  you already edited or deleted.

## [0.1.4] - 2026-12-07

### Added

- **Tools library** — new *Medicines*, *Symptoms* and *Custom scores* screens in
  Settings. Medicines ship with ~150 common Pakistani brand names (Panadol,
  Azomax, …) paired with generic/formula names; symptoms ship categorised and
  both lists save whatever you use and suggest it while typing.
- **Custom scores from AI JSON** — paste any AI-generated score JSON, Pulse
  validates it and adds it to the visit “Add score” list.
- **Investigation picker** — pick tests from category chips or search, tick as
  many as needed and add them to the visit; typed notes stay as they are.

### Changed

- **Note fields** — complaint, history, diagnosis, investigations and advice are
  one line by default and grow as you type.
- **Backup** — choose the default restore action (Merge or Replace); both stay
  available on the backup screen.
- **Score output** — prescriptions, PDF and QR now print only the criteria
  lines (`Label = +ve/-ve`), with no score name, total or interpretation.

## [0.1.3] - 2026-12-07

### Added

- **Clinical scores in Settings** — a new *Clinical scores* screen with a switch
  per score. Disabled scores are hidden from the visit “Add score” list; all are
  enabled by default.
- **Privacy & security** — its own settings screen for app lock and a short
  “your data stays on this device” summary.

### Changed

- **Settings home** — grouped into four cards: profile & prescription, backup &
  security & appearance, tools, and about. The old *Extra / Scoring* entry is gone.
- **Add score sheet** — the score name and live result sit on top, criteria are
  ticked below, and a “Save this score” button adds the result to the visit.
- **Scores verified** — Alvarado, Ranson, Centor/McIsaac, CURB-65, Wells DVT,
  GCS and NEWS2 criteria and thresholds checked against standard references.
- **Prescription output** — every clinical-score criterion prints on its own
  line (like examination systems) in the PDF, QR and saved record.

## [0.1.2] - 2026-12-07

### Fixed

- **Clinical scoring** — criteria are tick boxes again (tap the row or the box),
  in the scoring screen and in the visit score sheet.
- **Visit scores** — the editable scores text box is gone; each saved score shows
  as its own card with a delete action, and new scores are added from the sheet.
- **Prescription QR** — the divider now sits below the QR, so the code no longer
  crosses it in the PDF and print view.

## [0.1.1] - 2026-12-07

### Changed

- **Prescription** — removed the duplicated treatment-plan header/card and added a
  template picker (PHC, Minimal, Modern Card, Classic, Compact) that drives the
  PDF, print and QR views.
- **Clinical scoring** — picking a score in a visit opens the real calculator and
  its result is added to the prescription.
- **Settings** — grouped into Clinic, Prescription, Appearance, Data & security,
  Tools and About, with a search field; removed the stale default-refill field.
- **Navigation** — the bottom bar now appears only on the four main tabs;
  patient, visit, prescription, scoring and settings subpages are full-screen.
- **Visit history** — each row reads `Visit N · <complaint> · <diagnosis>`.

## [0.1] - 2026-12-07

First public pre-release of Pulse EMR — a fully offline, local-first electronic
medical record for clinics.

### Added

- **Patients** — register, search and manage patient records with mandatory
  name, age, gender and contact number; optional guardian name (S/o · D/o · W/o),
  address, blood group, allergies and notes.
- **Patient timeline** — every visit, prescription and follow-up in one place.
- **Visits (Hx · Ex · Tx)** — presenting complaints, structured history
  templates (SOCRATES, OLDCARTS, ODPARA or free text), system-wise examination
  (General, CVS, Chest/Resp, Abdomen, CNS, MSK, ENT, Skin) and a treatment plan.
- **Vitals** — BP, pulse, temperature, respiratory rate, weight and SpO₂, with
  sensible defaults when a value is left empty.
- **Treatment plan** — IV/injectable, oral and other medicines added directly on
  the visit screen with dosage form (tab/cap/syrup/inj/…), strength, dose,
  route, frequency and duration.
- **Follow-ups** — next-visit date per visit with overdue / today / upcoming
  status and a "Today" schedule.
- **Prescription generator** — auto ref. number, patient + visit details,
  clinical scores, medicines grouped by form, printable **PHC-recommended
  letterhead** (clinic, doctor, PMDC/PHC/RL numbers, QR, signature and stamp
  areas, clinic timings) plus Minimal, Modern Card, Classic and Compact layouts.
- **PDF, print & share** — generate the prescription as a PDF and print or
  share it from the device.
- **Clinical scoring** — criterion-based tools with interpretation and
  "why positive" reasoning: Alvarado/MANTRELS, Ranson, Centor/McIsaac,
  CURB-65, Wells DVT, plus GCS, NEWS2 and BMI. Scores can be attached to a visit
  and appear on the prescription.
- **Doctor & clinic profile** — name, qualification, specialization, PMDC
  registration, clinic details, PHC registration/RL numbers and timings used
  across every prescription.
- **Backup & restore**
  - Manual backup to a folder of your choice (system folder picker).
  - Automatic background backup with **daily / weekly / monthly** frequency.
  - Versioned `.zip` backups (database + settings); the latest 10 are kept.
  - Restore from a backup file with an explicit confirmation.
  - Everything is stored locally — no account and no network required.
- **Appearance** — System / Light / Dark / **AMOLED black** themes, five accent
  palettes (Clinical Teal, Seafoam, Indigo, Rose, Graphite), optional
  accent-filled selected tab and a floating bottom navigation bar.
- **Dashboard** — today's follow-ups, recent patients and quick actions.

### Technology

- Kotlin 2.0, Jetpack Compose (Material 3), Navigation Compose
- Room (SQLite) for all clinical data, DataStore for preferences
- WorkManager for scheduled backups, Storage Access Framework for storage
- R8 minification and resource shrinking for release builds
- GitHub Actions CI that builds the APK and publishes tagged pre-releases

### Known limitations

- Google Drive sync and app lock are planned for a later release.
- Backups are not encrypted; store them in a folder you control.
- This is pre-release software — verify prescriptions before use and keep your
  own backups.

[0.1]: https://github.com/HikaruIchijyo/Pulse-EMR/releases/tag/v0.1
