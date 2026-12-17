# ContentFlow — Content Creator Studio (KMP + Android + Desktop + iOS)

**ContentFlow** is a Kotlin Multiplatform (KMP) + Compose Multiplatform content-creation & planning studio app, with runnable **Android (`:androidApp`)** and **Desktop (`desktopMain`)** apps sharing UI, MVVM, Room KMP, and Koin in `:composeApp`.

## Tech Stack
- **Kotlin Multiplatform + Compose Multiplatform** (Material 3 Soft Pastel Studio UI in `composeApp/src/commonMain`)
- **MVVM + Clean Architecture** (`StateFlow`, Coroutines, Lifecycle ViewModel Compose, Navigation Compose)
- **Koin** (Multiplatform DI across Android, Desktop JVM & iOS)
- **Room KMP + Bundled SQLite** (Offline-first persistence + 800ms debounced Auto-Save)
- **WorkManager** (Custom Date & Time publishing reminder notifications on Android)
- **Firebase Auth + Cloud Firestore** (Email/Password + Google Sign-In + per-user two-way `users/{uid}/...` sync)
- **Android `PdfDocument` + `FileProvider`** (Multi-page A4 Script PDF export & share)
- **Custom Gradient Launcher Icons** (Android Adaptive Icon + Desktop Window/Deb Icon)

## Running in Android Studio
1. Open `/home/sunbeam/Documents/ContentFlow` in **Android Studio** (JDK 17+, Android SDK 37.1).
2. **Android:** Select `androidApp` and click **Run (▶)**.
3. **Desktop:** Open `composeApp/src/desktopMain/kotlin/com/contentflow/app/Main.kt` and click **Run**, or run `:composeApp:run` / `:composeApp:hotRunDesktop`.

## Enabling Firebase Login & Cloud Firestore Sync
1. In [Firebase Console](https://console.firebase.google.com/), create/open a project and add an Android App with package name **`com.contentflow.app`**.
2. Go to **Authentication → Sign-in method** and enable **Email/Password** and **Google**.
3. For Google Sign-In on Android, add your **SHA-1** debug/release fingerprint under Project Settings → Your Android App.
4. Enable **Cloud Firestore** database (recommended rules: `allow read, write: if request.auth != null && request.auth.uid == userId;` under `/users/{userId}/{document=**}`).
5. Download **`google-services.json`** and place it at `/home/sunbeam/Documents/ContentFlow/androidApp/google-services.json`.
6. Sync Gradle and rebuild `:androidApp` — tap the **Account icon** on the Home screen top bar to Sign In and Sync!
