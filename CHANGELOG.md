# Changelog

All notable changes to **Pulse EMR** are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project follows [Semantic Versioning](https://semver.org/).

## [Unreleased]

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
