# VerdentEye – Project 2 (SDG 15: Life on Land)

## Features
- 9 Compose destinations: Home, Biodiversity Explorer, Add Sighting, Camera Capture, GPS Location, My Sightings, Community Conservation, Risk Assessment, and Sighting Details.
- Room database for offline sightings.
- iNaturalist REST API via Retrofit for live observation/species search.
- CameraX capture; photos are stored in the app's private files directory and their URI is stored in Room.
- Fused Location Provider for current GPS coordinates.
- Firebase Firestore cloud collection `community_sightings`.

## Open in Android Studio
1. Extract the ZIP and open the `VerdentEye_Project2` folder.
2. Let Gradle sync and install on a physical Android device or emulator with Google Play services.
3. Grant Camera and Location permissions when prompted.

## Firebase setup (required for cloud sync)
1. Create a Firebase project in Firebase Console.
2. Add Android app package `com.example.a211067_soxsai_drnorizal_project1`.
3. Download `google-services.json` and place it in `app/`.
4. Enable Cloud Firestore and create database in test/development mode while testing. Before submission, configure restrictive Firestore security rules and authentication as appropriate.
5. Add Google Services plugin to root and app Gradle if your Android Studio setup requires generated Firebase resources: root `id("com.google.gms.google-services") version "4.4.2" apply false`; app `id("com.google.gms.google-services")`.

Firebase is intentionally not bundled with credentials. Cloud sync displays an error until the Firebase project is configured.

## Notes
- iNaturalist search queries public observations; this is not automated image recognition.
- GPS uses the device's last known location; enable location services and grant permission.
- Camera photos are kept in private app storage. This starter project does not upload image bytes to Firebase Storage; Firestore stores the local photo URI only, which is not accessible to other devices. Add Firebase Storage if cross-device photo sharing is required.
- Risk Assessment is a simple educational score, not an official IUCN assessment.
