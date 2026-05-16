# Firebase Setup

This project uses Firebase Authentication and Cloud Firestore.

`app/google-services.json` is intentionally not committed to Git so Firebase project keys do not live in the repository history.

## For each teammate

1. Open the Firebase project in Firebase Console.
2. Go to **Project settings**.
3. Under **Your apps**, select the Android app for package `com.example.calorietracker`.
4. Download the latest `google-services.json`.
5. Place that file at:

   `app/google-services.json`

6. Sync Gradle in Android Studio.

## Notes

- `local.properties` is also ignored and should stay local because it contains API configuration values.
- The app will not build Firebase features correctly without a valid local `google-services.json`.
