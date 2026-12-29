# VerdentEye 🌿
 
An Android app for recording and sharing biodiversity sightings, built for **UN Sustainable Development Goal 15: Life on Land**.
 
Users can search species online, record a sighting with GPS coordinates and a photo, keep it on the device, and share it with the community.
 
## Features
 
- **Live species search** using public observations from the [iNaturalist API](https://api.inaturalist.org/v1/docs/)
- **GPS capture** with the Fused Location Provider
- **Photo capture** with CameraX
- **Local storage** of sightings with Room
- **Community sharing** through Cloud Firestore, including a compressed copy of the photo
- **Species catalogue** with search and category filters
 
## Screens
 
| Screen | Purpose |
| --- | --- |
| Home | Catalogue and shortcuts |
| Add Sighting | Form for a new record |
| Sighting Profile | View, share or delete a record |
| Sightings Summary | List of locally saved records |
| Biodiversity Explorer | iNaturalist search |
| Camera Capture | Take a species photo |
| GPS Location | Get current coordinates |
| Community Cloud | Latest 20 shared sightings |
| Cloud Sighting Details | Read-only shared record |
 
## Tech stack
 
Kotlin, Jetpack Compose (Material 3), Navigation Compose, ViewModel with StateFlow, Coroutines, Room, Retrofit with Gson, CameraX, Google Play services Location, Firebase Firestore and Coil.
 
## Project structure
 
```
app/src/main/java/com/example/a211067_soxsai_drnorizal_project1/
├── MainActivity.kt          # Compose screens and navigation
├── VerdentEyeViewModel.kt   # UI state and actions
├── DataLayer.kt             # Room, Retrofit, Firestore and repository
└── ui/theme/                # Colours, typography and theme
```
 
## Getting started
 
### Requirements
 
- A recent version of Android Studio that supports Android Gradle Plugin 8.9
- JDK 17 or later
- Android SDK 36
- A device or emulator running Android 8.0 (API 26) or later, with Google Play services
 
### Setup
 
1. Clone the repository and open the project folder in Android Studio.
2. Create a project in the [Firebase Console](https://console.firebase.google.com/).
3. Add an Android app with the package name `com.example.a211067_soxsai_drnorizal_project1`.
4. Download `google-services.json` and place it in `app/`.
5. Enable Cloud Firestore and set security rules that suit your use.
6. Sync Gradle and run the app.
7. Allow camera and location access when asked.
 
## Limitations
 
- Sharing to the cloud is manual, one record at a time. Sharing the same record twice creates a duplicate.
- The app has no user sign-in.
- Species search does not identify species from photos.
- The information in the app is for education and is not an official conservation assessment.
 
## Author
 
Soxsai (A211067)
 
