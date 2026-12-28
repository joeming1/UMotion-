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
6. Seed the campus places and routes (Member 3):
   - Places are in `firebase/seed/places.json`. After changing them, run `npm run routes` in `firebase/seed`. It works out the routes between every pair from OpenStreetMap and rewrites `routes.json`, so don't edit that file by hand.
   - Download a service-account key: Project settings → Service accounts → Generate new private key.
   - Save the key **outside the repo**. Never commit it.
   - Then run:
   ```bash
   cd firebase/seed && npm install
   GOOGLE_APPLICATION_CREDENTIALS=/path/to/key.json npm run seed -- <project-id>
   ```
   - If the script says there are old documents, run it again with `--prune` at the end to delete them.

## 2. Every member
1. Install the latest **Android Studio**.
2. Open the **`android-app/`** folder. Don't open the repo root.
3. Wait for Gradle sync, then run on a phone or emulator (Android 8.0+).
4. Create a branch for your module, e.g. `git checkout -b feature/routine-timetable develop`.

## 3. Where your code goes
| Member | Screens (`ui/…`) | Data (`data/repository/…`) |
|---|---|---|
| 1 | `auth/`, `profile/` | `AuthRepository`, `UserRepository` |
| 2 | `timetable/` | `TimetableRepository` |
| 3 | `routes/` | `PlaceRepository`, `RouteRepository`, `RoutePlanner` (+ `firebase/seed`, `firebase/firestore.rules`) |
| 4 | `home/`, `alerts/` | `WeatherRepository`, `AlertRepository`, `WeatherAlertWorker` |
| 5 | `assistant/` | `AssistantRepository` |
| 6 | `reports/`, `impact/` | `ReportRepository`, `TripRepository` |

Rules:
- Firestore models are in `data/model/`.
- `RoutePlanner` is plain Java, so it has unit tests in `app/src/test/` (run with `./gradlew testDebugUnitTest`).
- Collection names are in `data/FirestorePaths.java`.
- `ui/auth/AuthViewModel` + `LoginFragment` are the worked example of the MVVM pattern (Fragment → ViewModel → Repository → Firebase → LiveData). Copy that structure.
- Each repository method is a stub that returns "Not implemented yet". Replace the body and keep the method signature, because other members call it. Changing a signature affects other members, so agree in the group chat first.

## 4. UI rules (all screens)
Owner: Member 2 (UI lead). The app follows the **tweakcn "Nature" theme** ([preview](https://tweakcn.com/editor/theme?theme=nature)): forest green on a warm cream background, brown text, the **Montserrat** font, and a dark green dark mode.

The theme is set once in `AndroidManifest.xml`, so every screen gets the colours and font automatically. The files are in `res/values/` (`themes.xml`, `colors.xml`, `styles.xml`, `dimens.xml`), the font is in `res/font/`, and the dark-mode colours are in `res/values-night/colors.xml`.

**Anything you type directly into a layout overrides the theme.** Follow these rules so every screen looks the same and works in dark mode:

1. **No hard-coded colours.** Don't type `#F5F5F5` or similar in a layout or in Java. Use theme colours instead:

   | For | Use |
   |---|---|
   | Main text | `?attr/colorOnSurface` |
   | Less important text | `?attr/colorOnSurfaceVariant` |
   | Green (links, icons, highlights) | `?attr/colorPrimary` |
   | Highlight background / its text | `?attr/colorPrimaryContainer` / `?attr/colorOnPrimaryContainer` |
   | Card or box background | `?attr/colorSurfaceContainerLow` (or just use a card, see rule 5) |
   | Lines and dividers | `?attr/colorOutlineVariant` |
   | Errors, hazards | `?attr/colorError` |

   In Java, read a theme colour with `MaterialColors.getColor(view, com.google.android.material.R.attr.colorOnSurface)`.
2. **No hard-coded text sizes.** Don't use `android:textSize`. Use a text style:

   | Style | For |
   |---|---|
   | `Widget.UMotion.Text.Title` | Heading for a screen or part of a screen, e.g. "Today", "Active reports" |
   | `Widget.UMotion.Text.Body` | Normal text |
   | `Widget.UMotion.Text.Caption` | Smaller grey text: details, times, status messages, "AI answer" labels |
   | `Widget.UMotion.Text.StatValue` | Big number, e.g. "12" trips, "3.4 km" (Home, My impact) |
   | `Widget.UMotion.Text.StatLabel` | Label for that number, e.g. "Walking trips" |

   Example: `<TextView style="@style/Widget.UMotion.Text.Title" ... />`
3. **Spacing from `dimens.xml`.** Use `@dimen/space_xs` (4dp), `space_s` (8dp), `space_m` (16dp) or `space_l` (24dp) for padding and margins, not typed `dp` values. Anything tappable is at least `@dimen/touch_target` (48dp) tall.
4. **Buttons.** A plain `<Button>` is already the main green button. For a second button use `style="@style/Widget.UMotion.Button.Outlined"` (bordered, e.g. Refresh, Edit). Keep one green button per screen.
   **Text fields:** use `TextInputLayout` + `TextInputEditText` (as in `fragment_login.xml`), not a bare `EditText`. The theme styles them automatically.
5. **Cards.** Use `com.google.android.material.card.MaterialCardView`, not a `LinearLayout` with a background colour. A plain card already has the Nature look: thin border, soft shadow, rounded corners and padding. Use `style="@style/Widget.UMotion.Card.Highlight"` (light green) for the one card that should stand out, e.g. the next class.
6. **All text in `strings.xml`**, not typed in the layout, so it can be translated (BM) later.
7. **Check dark mode** before you open a PR: on the emulator, Settings → Display → Dark theme.

Example, a stat card:
```xml
<com.google.android.material.card.MaterialCardView
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginBottom="@dimen/space_s">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical">

        <TextView
            style="@style/Widget.UMotion.Text.StatLabel"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="@string/impact_walking_trips" />

        <TextView
            android:id="@+id/tvWalkingTrips"
            style="@style/Widget.UMotion.Text.StatValue"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="@dimen/space_xs" />
    </LinearLayout>
</com.google.android.material.card.MaterialCardView>
```

## 5. Testing the Security Rules (NFR-02)
Needs Node.js 20+ and Java 21+.
```bash
cd firebase/tests && npm install && npm test
```
The tests run on a local emulator and never touch the real database. Rerun them after every rules change.
