# Taka Planner

Android app (Kotlin, Jetpack Compose, Room) based on the web "Taka planner".

- Today left / over, main balance, today limit, per day from tomorrow, days left
- Entry types: spent, from parents (+days), extra income, deduct, add adjustment
- 3D amount wheel, date picker, edit, delete with undo
- Vault: add, move savings or all surplus, release, mark spent
- Daily list grouped by month and day, with "Change date" for a whole day
- PDF export (one month or everything) to Downloads
- JSON backup export/import, compatible with the web planner

## Build
Needs JDK 17, Gradle 8.7, Android SDK 34: `gradle assembleDebug`
APK: `app/build/outputs/apk/debug/app-debug.apk`

`app/debug.keystore` is a fixed debug signing key so updates install over each other.
Keep the repository private.

## Screens
Bottom menu with five tabs: Today (what is left, add entry with a date dropdown, the day's entries),
Deep dive (every number behind the plan), Vault, History (months and PDFs), Settings (limit, backup, delete).

## Look
Pure black (AMOLED) with teal and bronze, Gloock for headings and amounts, Instrument Sans for text.
Fonts are bundled in `res/font` (SIL OFL, licences in `licenses/`). Headings, amounts and buttons have a
fixed size; reading text follows the phone's font setting up to 115%. Amounts shrink to fit instead of
being cut. Launcher icon: crops of the 100 taka note.
