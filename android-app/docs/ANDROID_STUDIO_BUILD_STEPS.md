# Android Studio Build Steps (AAB for Google Play)

## 1. Open Project
1. Open Android Studio.
2. Select Open and choose the folder: android-app
3. Wait for Gradle sync to complete.

## 2. Test Run on Device
1. Enable Developer options on your Android phone.
2. Enable USB debugging.
3. Connect phone to PC and trust computer.
4. In Android Studio, select your device and click Run.
5. Confirm login works: yongsheng / yongsheng.

## 3. Build Release AAB
1. Build menu > Generate Signed Bundle / APK.
2. Select Android App Bundle.
3. Create new keystore (or use existing keystore).
4. Choose release build variant.
5. Finish to generate .aab file.

## 4. Upload to Google Play Internal Testing
1. Open Google Play Console.
2. Create app entry.
3. Go to Internal testing.
4. Upload the .aab file.
5. Complete required forms (App Access, Data Safety, etc.).
6. Roll out to internal testing.

## 5. Install from Play Internal Test
1. Add your Google account as tester.
2. Open the opt-in testing link.
3. Install from Play Store.
4. Validate inventory, one-shot sales, threshold alerts, and reports.

## 6. Notes
- This app runs standalone with local data on the phone.
- Data is not synced to server in this version.
- Use report export regularly for backups.
