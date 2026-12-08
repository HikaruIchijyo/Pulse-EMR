<div align="center">

# 🫀 Pulse EMR

**A fast, private, offline-first electronic medical record for your clinic.**

Kotlin · Jetpack Compose · Material 3 · Room · Fully local

[![Latest pre-release](https://img.shields.io/github/v/release/HikaruIchijyo/Pulse-EMR?include_prereleases&label=pre-release&color=0f9d8a)](https://github.com/HikaruIchijyo/Pulse-EMR/releases)
[![Android CI](https://github.com/HikaruIchijyo/Pulse-EMR/actions/workflows/android.yml/badge.svg)](https://github.com/HikaruIchijyo/Pulse-EMR/actions/workflows/android.yml)
[![Changelog](https://img.shields.io/badge/changelog-CHANGELOG.md-blue)](CHANGELOG.md)

[Download APK](https://github.com/HikaruIchijyo/Pulse-EMR/releases) · [Report an issue](https://github.com/HikaruIchijyo/Pulse-EMR/issues) · [Changelog](CHANGELOG.md)

</div>

---

## Why Pulse?

Most EMR apps assume a server, a stable connection and an account. Pulse assumes
none of that. Every patient, visit and prescription is stored **on the phone**,
in a local database, and the app stays fully usable with **no internet at all**.
Your clinic data is not uploaded anywhere unless *you* export it.

- 🏥 **Complete workflow** — register a patient, record history and examination,
  plan treatment, print the prescription and schedule the follow-up.
- 📴 **Offline by design** — no login, no server, no background uploads.
- 💾 **Real backups** — manual and scheduled encrypted backups to a folder you choose (Google Drive folder supported via folder picker).
- 🖨️ **Print-ready prescriptions** — PHC-recommended letterhead plus modern
  templates, exported as PDF and sent to any printer.
- 🎨 **Modern, one-handed UI** — floating navigation, bottom sheets, AMOLED black
  and Material You-style accents.

> **Pre-release software.** Pulse is under active development. Always review
> generated prescriptions and keep independent backups of clinical data.

---

## Features

### 👤 Patients
- Searchable patient list and a single-tap **Create new patient** action.
- Mandatory fields (name, age, gender, contact) are validated before saving.
- Record guardian name (S/o · D/o · W/o), address, blood group, allergies,
  chronic conditions and free-form notes.
- Auto-generated human-readable patient IDs (`P-0001`, `P-0002`, …).
- Timeline of every visit, prescription and follow-up for that patient.

### 🩺 Visits — History, Examination & Treatment
- **Presenting complaints** always visible; add structured history templates:
  - **SOCRATES** — Site, Onset, Character, Radiation, Associated symptoms,
    Timing, Exacerbating/relieving, Severity
  - **OLDCARTS** — Onset, Location, Duration, Character, Aggravating, Relieving,
    Timing, Severity
  - **ODPARA** — Onset, Duration, Progression, Aggravating, Relieving, Associated
  - Free-text option when a template gets in the way.
- **Examination by system** — General, CVS, Chest/Respiratory, Abdomen shown by
  default; add CNS, Musculoskeletal, ENT, Skin and more when needed.
- **Vitals** — BP, pulse, temperature, respiratory rate, weight and SpO₂.
  Blank fields fall back to sensible "normal" values.
- **Diagnosis and investigations** captured per visit.
- **Treatment plan** on the same screen, split into:
  - 💉 IV / injectable medicines
  - 💊 Oral medicines
  - 🧴 Other (topical, inhaled, …)
- Each medicine stores dosage form, strength, dose, route, frequency, duration
  and instructions.

### 🔬 Clinical scoring
Criterion-based scores with an explanation of *why* the result is positive, so a
score on the prescription means something to the next clinician:

| Score | Use |
| --- | --- |
| **Alvarado / MANTRELS** | Acute appendicitis probability |
| **Ranson** | Acute pancreatitis severity (admission + 48 h) |
| **Centor / McIsaac** | Strep pharyngitis probability |
| **CURB-65** | Community-acquired pneumonia severity |
| **Wells DVT** | Deep vein thrombosis probability |
| **GCS** | Level of consciousness |
| **NEWS2** | Early warning score |
| **BMI** | Body mass index |

Scores are saved with the visit and printed in the prescription's clinical
summary.

### 💊 Prescription & printing
- Build the prescription from the visit — patient, vitals, diagnosis and
  medicines are pulled in automatically.
- Unique **Ref. No.** per prescription, visit number, date and time.
- **PHC-recommended letterhead** (compulsory default): clinic header, doctor
  name/qualification/specialization, PMDC + PHC registration and RL numbers,
  patient block, vitals, Rx table, dispensing stamp, signature and timings.
- Additional layouts: **Minimal Clean**, **Modern Card**, **Classic Serif** and
  **Compact Rx**.
- Export to PDF, share it (WhatsApp, email, cloud) or print via the Android
  print dialog (A4/A5 friendly).

### 📅 Follow-ups
- Next visit date on every visit, with **overdue / today / upcoming / done**
  status.
- A "Today" schedule so the front desk knows who is due.

### ⚙️ Doctor & clinic profile
- Doctor name, qualification, specialization and PMDC registration.
- Clinic name, address, contact, PHC Reg. No., PHC RL No. and clinic timings.
- Defaults used on every prescription — set it once, forget it.

### 💾 Backup & restore
- **Manual backup** to any folder through Android's system folder picker.
- **Automatic backup** in the background: **daily**, **weekly** or **monthly**,
  scheduled with WorkManager.
- Backups are encrypted by default (`.pulse.enc`) and also support legacy `.zip` backups.
- **Merge** or **replace** restore, with a confirmation step and app restart.
- **Google Drive / folder sync** — pick a Drive (or any) folder via the system picker for two-way sync (merge then backup). No Google sign-in or Google Cloud setup required.
- Optional **Google account sign-in** (advanced) for direct Drive API sync.
- 100% offline by default — cloud/folder sync only runs when you choose it.

### 🔒 Privacy & security
- **App lock** (fingerprint / face / device PIN).
- **Delete all data** with a safety backup option (backup files are not deleted).

### 🎨 Appearance & usability
- **System / Light / Dark / AMOLED black** themes (true black for OLED screens).
- Accent palettes: **Clinical Teal**, **Seafoam**, **Indigo**, **Rose**,
  **Graphite**.
- Floating pill bottom navigation with a center action, or an accent-filled
  selected-tab style (toggle in Settings → Appearance).
- Card-based lists, bottom sheets and large touch targets for one-handed use.

---

## Install

1. Open the [Releases](https://github.com/HikaruIchijyo/Pulse-EMR/releases) page.
2. Download the latest `Pulse-EMR-v*.apk` from the newest **pre-release**.
3. On your phone, allow installs from your browser/file manager when prompted.
4. Open **Pulse**, complete *Settings → Doctor & clinic profile*, then choose a
   **backup folder** in *Settings → Backup & sync*.

**Requirements:** Android 8.0 (API 26) or newer.

---

## Build from source

```bash
git clone https://github.com/HikaruIchijyo/Pulse-EMR.git
cd Pulse-EMR
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`.

Or run the same build in CI: every version tag (`v*`) triggers
[Android CI](.github/workflows/android.yml), which builds a minified R8 release
APK and publishes it as a pre-release using the matching section of
[CHANGELOG.md](CHANGELOG.md).

**Toolchain:** JDK 17 · Android SDK 35 · Gradle 8.9+ · Kotlin 2.0 · AGP 8.7

---

## How data is stored

```
pulse.db                    SQLite (Room) — patients, visits, prescriptions
pulse_settings.pb           DataStore — theme, profile, backup preferences
<your folder>/pulse-backup-YYYY-MM-DD_HHmm.zip
                            database + settings + backup-info.txt
```

- No network permission is required for core features.
- No analytics, no tracking, no accounts.
- Data leaves the device only when you export/print/share a prescription or
  manually copy a backup.

### Backup safety notes
- Backups are **encrypted by default** (`.pulse.enc`). Legacy unencrypted `.zip` backups can still be restored.
- Restoring replaces current data (Merge keeps both where possible); make a fresh backup first.
- Keep occasional copies outside the phone (SD card, computer, trusted drive).

---

## Project structure

```
app/src/main/java/com/pulse/emr/
├── MainActivity.kt            Navigation host, bottom sheets, floating nav
├── PulseApp.kt                Application wiring + backup schedule
├── data/                      Room entities, DAOs, repository, settings
├── ui/
│   ├── Nav.kt                 Routes and bottom tabs
│   ├── PulseViewModel.kt      UI state and actions
│   ├── components/            Cards, headers, nav bar, shared widgets
│   ├── screens/               Home, Patients, Visits, Rx, Scoring, Settings
│   └── theme/                 Material 3 color schemes and typography
├── util/
│   ├── PdfGenerator.kt        Prescription PDF + letterheads
│   └── BackupManager.kt       Zip backup / restore
└── work/BackupWorker.kt       Scheduled background backups
```

---

## Roadmap

- [x] Google Drive / folder sync (SAF folder picker, two-way merge, no Google Cloud setup)
- [x] Optional Google account sign-in for direct Drive API sync (advanced)
- [x] PIN / biometric app lock
- [x] Encrypted backups (default)
- [x] Delete all data (with safety backup)
- [ ] More clinical scoring systems (custom scores supported)
- [ ] Urdu / RTL interface
- [ ] Attachments (lab reports, scans)
- [ ] Multi-doctor / multi-clinic profiles

---

## Tech stack

| Layer | Choice |
| --- | --- |
| Language | Kotlin 2.0 |
| UI | Jetpack Compose, Material 3 |
| Navigation | Navigation Compose |
| Storage | Room (SQLite), DataStore |
| Background | WorkManager |
| Documents | Storage Access Framework, PDF via Android print |
| Build | Gradle, R8 minification + resource shrinking |
| CI/CD | GitHub Actions → tagged pre-releases |

---

## Disclaimer

Pulse EMR is a record-keeping aid, not a medical device and not a substitute for
clinical judgement. Prescriptions, scores and generated documents must be
reviewed by a qualified clinician. You are responsible for the security of the
device and of any backup copies.

<div align="center">

Made for busy clinics. **Your data, your device.**

</div>
