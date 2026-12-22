# Monthly Attendance — Android project

Bilingual English + Marathi offline attendance app.

## Included fields
- Attendance: Present / Absent / Leave
- Shift: A, B, C (8 hours); A+B and B+C (12 hours); G (12, 8, 4, or 2 hours)
- Post Code dropdown: `-----`, C-1 through C-54, and `Reliever`
- Duty name and optional remarks
- Duty month: 21st through the 20th of the next month
- Monthly summary and saved entries
- Export duty-period records to Excel (`.xlsx`)
- Records stored locally in SQLite on the phone

## Build APK using a phone (GitHub Actions)
1. On your phone, sign in to GitHub in Chrome and create a **private** repository.
2. Extract this ZIP using your phone's Files app or an archive app.
3. Upload the contents of this project to the repository. Keep the `MonthlyAttendance` folder and the `.github` folder at the repository root.
4. Open the repository's **Actions** tab and run **Build Android APK** (or push to the `main` branch).
5. When the workflow finishes successfully, open its run, scroll to **Artifacts**, and download `MonthlyAttendance-debug-apk`.
6. Extract the downloaded artifact ZIP; tap `app-debug.apk` to install it. Android may ask you to allow installs from that browser/files app.

The workflow builds a debug APK. This source ZIP is not itself an APK.
