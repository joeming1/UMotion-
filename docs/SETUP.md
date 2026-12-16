# UMotion: Developer Setup

## 1. One-time setup (Member 1)
1. Go to https://console.firebase.google.com and create the project **UMotion**.
2. Add all 6 members: Project settings → Users and permissions.
3. Add an Android app with package name **`com.umotion.app`**.
   Download `google-services.json` and put it in `android-app/app/`. Commit it: it is not a secret, and the Security Rules protect the data.
4. Turn on these services:
   - **Authentication** → Sign-in method → Email/Password.
   - **Firestore Database** → Create database (production mode, region `asia-southeast1`).
   - **AI Logic** → Get started → Gemini Developer API.
5. Deploy the Security Rules from the repo:
   ```bash
   npm install -g firebase-tools
   firebase login
   cd firebase && firebase deploy --only firestore --project <project-id>
   ```
6. Seed the UM activity catalogue (Member 3, after verifying place names and coordinates in `firebase/seed/catalogue.json`):
   - Download a service-account key: Project settings → Service accounts → Generate new private key.
   - Save the key **outside the repo**. Never commit it.
   - Then run:
   ```bash
   cd firebase/seed && npm install
   GOOGLE_APPLICATION_CREDENTIALS=/path/to/key.json npm run seed -- <project-id>
   ```

## 2. Every member
1. Install the latest **Android Studio**.
2. Open the **`android-app/`** folder. Don't open the repo root.
3. Wait for Gradle sync, then run on a phone or emulator (Android 8.0+).
4. Create a branch for your module, e.g. `git checkout -b feature/routine-timetable develop`.

## 3. Where your code goes
| Member | Screens (`ui/…`) | Data (`data/repository/…`) |
|---|---|---|
| 1 | `auth/`, `profile/` | `AuthRepository`, `UserRepository` |
| 2 | `routine/` | `TimetableRepository`, `PlanRepository` |
| 3 | `activity/` | `ActivityRepository` (+ `firebase/seed`, `firebase/firestore.rules`) |
| 4 | `home/`, `reminder/` | `ReminderRepository`, `MovementReminderWorker` |
| 5 | `recommendation/` | `RecommendationRepository` |
| 6 | `challenge/` | `ChallengeRepository`, `BadgeRepository` |

Rules:
- Firestore models are in `data/model/`.
- Collection names are in `data/FirestorePaths.java`.
- `ui/auth/AuthViewModel` + `LoginFragment` are the worked example of the MVVM pattern (Fragment → ViewModel → Repository → Firebase → LiveData). Copy that structure.
- Each repository method is a stub that returns "Not implemented yet". Replace the body and keep the method signature, because other members call it. Changing a signature affects other members, so agree in the group chat first.

## 4. Testing the Security Rules (NFR-02)
Needs Node.js 20+ and Java 21+.
```bash
cd firebase/tests && npm install && npm test
```
The tests run on a local emulator and never touch the real database. Rerun them after every rules change.
