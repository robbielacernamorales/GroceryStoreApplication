# Gina's Sari-Sari Store Android App (Standalone)

This is a fully standalone Android app version (no server required) intended for Google Play publication.

## Stack
- Kotlin
- Jetpack Compose UI
- Room (SQLite local database)
- Apache POI (Excel export)

## Included Modules
- Login (default: yongsheng / yongsheng)
- Inventory
- One-shot multi-item sales save
- Low-stock threshold alerts
- Daily, weekly, monthly revenue summaries (gross, cost, net)
- Local user management
- Excel report export

## Open in Android Studio
1. Open Android Studio
2. Open folder: `android-app`
3. Let Gradle sync finish

## Build Debug APK
- Build > Build Bundle(s) / APK(s) > Build APK(s)

## Build Play Store AAB
1. Build > Generate Signed Bundle / APK
2. Choose Android App Bundle (AAB)
3. Create or use existing keystore
4. Build release AAB

## Google Play Upload (Internal Testing first)
1. Open Google Play Console
2. Create app
3. Upload AAB in Internal testing
4. Add screenshots, app description, and privacy policy
5. Complete Data Safety + App Access forms
6. Publish to Internal testing

## Notes
- This standalone app stores data only on phone.
- Back up reports regularly by exporting Excel files.
- If phone is lost/reset, local data can be lost without backup.
