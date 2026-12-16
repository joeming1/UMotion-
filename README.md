# UMotion: Project README and Team Task Distribution

- **Tagline:** Your university. Your routine. Your movement.
- **Course:** WIA2007 Mobile Application Development, Group Project (S1 2026/2027)
- **Deadlines:** Video **12:00, Sun 3 Jan 2027** · Report **12:00, Sun 10 Jan 2027**

---

## 1. Problem and SDG

### 1.1 UM problem (to be validated by our user study)
UM students sit through long back-to-back lecture blocks, then study for long hours in libraries and colleges. The campus is hilly and spread out, and many students take the shuttle bus or a Grab even for short trips between faculties and residential colleges. Students say they "have no time" to exercise, yet their timetables contain gaps they don't use. UMotion helps them turn those gaps and campus trips into movement.

Evidence to collect: survey results (n ≥ 30), 3–5 short interviews, photos of the campus routes, and input from at least one UM unit.

### 1.2 SDG alignment
**SDG 3 (Good Health and Well-being), Target 3.4:** reduce premature mortality from non-communicable diseases through prevention, and promote mental health and well-being.

UMotion contributes to the prevention side: it builds regular physical activity into students' academic routines. It is general wellness only, not a medical intervention.

### 1.3 Limits
- UMotion does not diagnose or treat anything.
- Step-based estimates are approximate.
- Recommendations are general wellness suggestions, which the user can ignore.

---

## 2. Technology Stack

| Layer | Technology |
|---|---|
| Android | Android Studio, **Java**, XML layouts, MVVM (ViewModel + LiveData), Navigation component, WorkManager, SensorManager |
| Authentication | **Firebase Authentication** (email + password, email verification) |
| Database | **Cloud Firestore** (NoSQL documents, real-time listeners, offline cache) |
| Security | **Firestore Security Rules** + **Firebase App Check** |
| AI | **Gemini** through **Firebase AI Logic** (Android SDK, Java `GenerativeModelFutures`) |
| Monitoring | **Firebase Performance Monitoring** (load times for NFR-01), Crashlytics (optional) |
| Tools | Git/GitHub (Issues + Projects board), Firebase Console, Firebase Emulator Suite (optional, for rules testing) |

**Why Firebase:**
- There is no separate backend to write, host or keep online.
- Login, database and security come ready-made, so the team's time goes into the Android app itself.

**Plan:** stay on the free **Spark** plan. We do **not** use Cloud Functions, which need the paid Blaze plan, so all logic runs in the app and Security Rules protect the data. Before starting, check the current Spark limits for Firestore and AI Logic in the Firebase Console.

### 2.1 Architecture

```text
Android app (Java / XML / MVVM)
  Fragments → ViewModels → Repositories ──► Firebase SDKs
  WorkManager (reminders, step sync)        ├─ Firebase Auth      (login, uid)
  SensorManager (TYPE_STEP_COUNTER)         ├─ Cloud Firestore    (all app data)
                                            ├─ Firebase AI Logic ──► Gemini model
                                            └─ Performance Monitoring
                                  ▲
           Firestore Security Rules + App Check guard every request
```

Rules:
- Only **Repository** classes talk to Firebase. Fragments and ViewModels never call Firestore directly.
- There is **no Gemini API key in the app**. Firebase AI Logic proxies the call, and App Check blocks requests that don't come from our app.
- `google-services.json` only identifies the Firebase project and is not a secret. Data safety comes from the Security Rules.

### 2.2 Firebase project setup (owner: Member 1)
- Create **one** Firebase project and add all 6 members (Project settings → Users and permissions).
- Register the Android app (package `com.umotion.app`) and share `google-services.json` with the team.
- Enable Email/Password auth, Firestore, AI Logic (Gemini Developer API), App Check and Performance Monitoring.
- Keep `firestore.rules` and `firestore.indexes.json` in the repo (`firebase/`) and deploy them with the Firebase CLI. Don't edit rules only in the console.
- **Seed data** (Member 3): UM activity catalogue, badge definitions, demo accounts, and one active inter-college challenge. Use a JSON file + a small import script, or enter it in the console.

### 2.3 AI feature: personalised recommendations (owner: Member 5)

**Why AI is needed.** A fixed rule like "if the gap is 30 min, suggest a walk" gives every student the same suggestion. Gemini combines:
- the user's goals and preferences;
- the available gap;
- location context (e.g. the faculty of the next class);
- what the user recently completed or skipped.

It then picks and **explains** an activity from our UM catalogue. We will compare it with the rule-based fallback during user testing (§9).

**Flow (all inside the app):**
1. The user picks a free slot (from Member 2's `getFreeSlots`).
2. `RecommendationRepository` loads the minimum context from Firestore:
   - goals and preferences;
   - the slot length;
   - a 7-day activity summary;
   - recent feedback;
   - catalogue items that fit the slot.
3. The app calls Gemini through Firebase AI Logic with a **response schema** (structured JSON output): `[{catalogueId, durationMin, reason}]`, at most 3 items.
4. The app **validates** each item:
   - `catalogueId` exists;
   - the duration fits the slot;
   - the reason is ≤ 200 characters;
   - no medical wording.
   Invalid items are dropped.
5. Valid items are shown and saved to `users/{uid}/recommendations` with `source = "AI"`.
6. The user marks a recommendation Done, Skip, or 👍/👎. The feedback is stored and used in the next request.
7. If there is a timeout (5 s), an error, or no valid items, the app uses a rule-based fallback (`source = "RULE"`) that it labels "Basic suggestion", not AI.

**Privacy:** the prompt contains no name, email, uid or location history. It only contains goals, preferences, the slot, and catalogue IDs.

---

## 3. Team, Roles and Ownership

Each member owns one module end to end:
- the Android screens and ViewModels;
- the Repository and Firestore reads and writes;
- the Security Rules for that module's collections;
- the module's tests.

Each member also has one secondary role, so nobody does documentation only.

| # | Name / GitHub | Primary role and module | Secondary role |
|---|---|---|---|
| 1 | _TBD_ | **Project Leader, Integrator**; Auth & Profile | Firebase project setup, PR reviews, lecturer contact, video editing |
| 2 | _TBD_ | **Developer**: Smart Routine Planner & Timetable | **UI/UX lead**: theme, colour scheme, navigation shell, shared components |
| 3 | _TBD_ | **Database Developer**: Activity Tracking | **Firestore structure + Security Rules owner**, indexes, seed data incl. UM catalogue |
| 4 | _TBD_ | **Developer**: Reminders & Home Dashboard | **Stakeholder lead**: survey, interviews, UM unit contact |
| 5 | _TBD_ | **AI Developer**: Personalised Recommendations | AI evaluation and AI usage statement in report |
| 6 | _TBD_ | **Developer**: Social Challenges & Badges | **Test lead**: test plan, NFR measurement, bug tracker, report editor |

### Member 1: Auth & Profile
- **FR-01** The user shall register with a UM email (`@siswa.um.edu.my` / `@um.edu.my`), a password (≥ 8 chars), display name, faculty and residential college. Non-UM or duplicate emails are rejected with a message, and a verification email is sent (Firebase Auth).
- **FR-02** The user shall log in and log out. The session persists across app restarts until logout, and unverified accounts are asked to verify first.
- **FR-03** The user shall view and edit their profile, activity goals (e.g. daily steps, weekly active minutes) and preferences (indoor/outdoor, intensity, leaderboard visibility). Changes are saved to `users/{uid}`.
- **Delivers to the team first:** `AuthRepository.getCurrentUid()`, the `UserProfile` model, the login/register flow, and demo accounts, so that other modules can start immediately.

### Member 2: Smart Routine Planner & Timetable
- **FR-04** The user shall add, edit and delete weekly lecture slots (course code, day, start/end time, location/faculty).
- **FR-05** The app shall show each day's **free slots** ≥ 15 min between classes. The user can plan an activity into a slot from the catalogue or from a recommendation.
- **FR-06** The user shall reschedule a planned activity, or mark it completed or skipped. Completing it creates an activity log (FR-08).
- **Delivers:** `TimetableRepository.getFreeSlots(date)` for Members 4 and 5.

### Member 3: Activity Tracking
- **FR-07** With the `ACTIVITY_RECOGNITION` permission granted, the app shall read the device step counter (`TYPE_STEP_COUNTER`) and save the daily step total. If the sensor or permission is missing, it falls back to manual logging and shows a notice.
- **FR-08** The user shall manually log an activity: a catalogue item or custom type, duration, and optional distance. Values are validated (duration 1–300 min, no future dates).
- **FR-09** The user shall view history and daily/weekly/monthly summaries (steps, active minutes, sessions), with charts.
- **Delivers:** `ActivityRepository` (logging + `getWeeklySummary()`), used by Members 4, 5 and 6.

### Member 4: Reminders & Home Dashboard
- **FR-10** The app shall send a **movement-break reminder** (local notification) in either case:
  - at the end of a lecture block, when the user has been in class ≥ 2 continuous hours (from the timetable);
  - when steps rose by less than the threshold in the last N minutes (WorkManager checks every 15 min).
  The app calls this an *estimate*.
- **FR-11** The user shall configure reminders: on/off, threshold minutes and quiet hours. They can also snooze (15/30 min) or dismiss from the notification.
- **FR-12** The Home dashboard shall show today's steps vs. goal, the next free slot with a suggested activity, and the user's active challenge rank.
- **Note:** Android 13+ requires the `POST_NOTIFICATIONS` runtime permission. Document background-execution limits in the report.

### Member 5: Personalised Recommendations (AI module)
- **FR-13** The app shall recommend up to 3 activities from the UM catalogue for a chosen free slot. Gemini generates them from the user's goals, preferences and slot length (§2.3).
- **FR-14** The user shall mark each recommendation Done, Skip, 👍 or 👎. Later recommendations shall take the last 14 days of feedback into account.
- **FR-15** Each recommendation shall show a one-line reason and a label saying whether it came from AI or a basic rule. If the AI fails, the fallback appears within 6 s.

### Member 6: Social Challenges & Badges
- **FR-16** The user shall create, join or leave challenges. Each challenge has a metric (steps or active minutes), a target, dates, and a scope: open, faculty, or **residential college**.
- **FR-17** The user shall view a challenge leaderboard that **updates in real time** (Firestore listener). It shows individual ranks plus a **college-vs-college** aggregate. Users who opted out appear as "Anonymous".
- **FR-18** The app shall award badges automatically when defined conditions are met (e.g. first 10k-step day, 5-day streak, challenge completed), and show them on the profile.

---

## 4. Module Summary

| Module | FRs | SDG / UM link |
|---|---|---|
| Auth & Profile | 01–03 | UM email + faculty/college fields enable UM-specific challenges and analytics |
| Routine Planner & Timetable | 04–06 | Built around the UM lecture timetable; turns unused gaps into activity |
| Activity Tracking | 07–09 | Measures the behaviour change the SDG target is about |
| Reminders & Home | 10–12 | Interrupts long sitting in lecture blocks and study sessions |
| Recommendations (AI) | 13–15 | Activities at real UM locations, personalised to the user's goals |
| Social Challenges | 16–18 | Inter-college/faculty competition is something only a UM app can offer |

Six modules × 3 FRs meets the brief's minimum of five modules × 3 FRs.

---

## 5. Non-Functional Requirements (brief allows max. 2)

**NFR-01 Performance.** With 50 concurrent users, core screens (Home, Timetable, History, Leaderboard) shall load within **3 s** on campus Wi-Fi or 4G. Recommendations shall appear within **8 s** (Gemini or the fallback).

*Why:* usage spikes in the 10–15 min gaps between lectures. If the app is slow, students won't use it in a short break.

*How we verify:*
- **Firebase Performance Monitoring**: custom traces per screen (`home_load`, `leaderboard_load`, `recommendation_load`). Screenshot the p90 durations in the console.
- **50-user test**: a small script signs in 50 test accounts at the same time and reads/writes their activity data and the leaderboard. It records how long each request takes (median and p95).
- Timing on 2 physical phones (10 runs per screen).
- Screenshots of the results go in the report and video.

**NFR-02 Security & privacy.** Requirements:
- Passwords are handled only by Firebase Auth. The app never stores them.
- **Security Rules** allow a user to read and write only their own `users/{uid}` data.
- Challenge data is readable only by signed-in users.
- App Check blocks requests that don't come from our app.
- No AI key is in the APK.
- Gemini receives no personally identifying data.
- Leaderboard visibility is opt-out.

*Why:* activity and timetable data reveal a student's location and routine on campus.

*How we verify:*
- Test the Security Rules in the Firestore **Rules Playground** (or the Emulator Suite):
  - signed out → denied;
  - user A reading user B's timetable → denied;
  - user A writing their own log → allowed.
  Screenshot each result.
- Inspect the APK with Android Studio's APK Analyzer and confirm no API keys or secrets beyond `google-services.json`.
- Log one Gemini prompt and show that it contains no personal data.

---

## 6. Data Model: Firestore (Member 3 owns the structure; changes go through §8)

User-owned data lives **under the user's document**, so one Security Rule (`request.auth.uid == uid`) protects all of it.

| Path | Key fields |
|---|---|
| `users/{uid}` | email, displayName, faculty, residentialCollege, showOnLeaderboard, goals `{dailySteps, weeklyActiveMin}`, preferences `{indoorOutdoor, intensity, preferredDurationMin}`, reminderSettings `{enabled, thresholdMin, quietStart, quietEnd}`, createdAt |
| `users/{uid}/timetable/{slotId}` | courseCode, dayOfWeek, startTime, endTime, location |
| `users/{uid}/activityLogs/{logId}` | catalogueId (nullable), customType, durationMin, distanceKm, steps, source (MANUAL / SENSOR / PLANNED), loggedAt |
| `users/{uid}/dailySteps/{yyyy-MM-dd}` | steps, updatedAt |
| `users/{uid}/plannedActivities/{id}` | catalogueId, scheduledStart, durationMin, status (PLANNED / DONE / SKIPPED), recommendationId |
| `users/{uid}/recommendations/{id}` | catalogueId, slotStart, durationMin, reason, source (AI / RULE), status (SHOWN / DONE / SKIPPED), feedback (UP / DOWN / null), createdAt |
| `users/{uid}/badges/{badgeId}` | awardedAt |
| `catalogue/{id}` | name, category, locationName, lat, lng, defaultDurationMin, intensity, indoor (**seeded with UM places**; read-only for users) |
| `badges/{badgeId}` | code, name, description, rule (read-only definitions) |
| `challenges/{challengeId}` | creatorUid, title, metric, targetValue, scope (OPEN / FACULTY / COLLEGE), scopeValue, startDate, endDate |
| `challenges/{challengeId}/participants/{uid}` | displayName (or "Anonymous"), faculty, residentialCollege, progress, joinedAt |

Notes:
- **Challenge progress:** there are no Cloud Functions, so when a user logs activity the app updates their own `participants/{uid}.progress` in the same batched write. Rules let a user write **only their own** participant doc, and only increase progress.
- **College leaderboard:** use a Firestore **aggregate query** (`sum("progress")`) per college, or group the participants list in the app.
- Use Firestore `Timestamp` for date-times and display them in Asia/Kuala_Lumpur.
- Add composite indexes as the console asks for them, and commit `firestore.indexes.json`.

In the report's "database design" section, show this as a **collection/document diagram** instead of an ERD.

---

## 7. Data Contracts (instead of REST APIs)

There is no REST API, so modules share data through **Repository classes** and **Firestore paths**. Each owner writes `docs/data/<module>.md` covering:
- the collections and paths they own, with field names and types;
- who reads and writes each path, and the matching Security Rule;
- the public Repository methods other modules call (name, parameters, return type, and the `LiveData` or callback);
- any required indexes.

**Agree contracts before building screens.**

| Module | Owns | Public methods (examples) |
|---|---|---|
| Auth/Profile | `users/{uid}` | `AuthRepository.register/login/logout/getCurrentUid()`, `UserRepository.getProfile()/updateGoals()/updatePreferences()` |
| Timetable/Routine | `timetable`, `plannedActivities` | `TimetableRepository.getSlots()/getFreeSlots(date)`, `PlanRepository.plan()/complete()/skip()` |
| Activity | `activityLogs`, `dailySteps`, `catalogue` (seed) | `ActivityRepository.log()/getHistory(range)/getWeeklySummary()` |
| Reminders | `users/{uid}.reminderSettings` | `ReminderRepository.getSettings()/updateSettings()`, `ReminderScheduler.schedule()` |
| Recommendations | `recommendations` | `RecommendationRepository.getRecommendations(slot)/sendFeedback(id, feedback)` |
| Challenges | `challenges`, `participants`, `badges` | `ChallengeRepository.create()/join()/leave()/listenLeaderboard(id)`, `BadgeRepository.checkAndAward()` |

---

## 8. Shared Rules and Change Management

Nobody changes these shared items alone:
- Firestore paths and field names;
- Security Rules;
- public Repository methods;
- the auth flow;
- the package structure, navigation and theme;
- Gradle dependencies.

To change one, post in the group chat:
1. what is changing and why;
2. what it affects;
3. who must act;
4. how it will be tested.

Wait for an OK from the affected owners and Member 1, then update `docs/`.

---

## 9. Testing and Validation (Member 6 leads; every owner tests their module)

- **Unit tests (JUnit):** pure Java logic, such as free-slot calculation, input validation, badge rules, and AI response validation and fallback.
- **Security Rules:** a Rules Playground or Emulator test case for each collection (allowed and denied), recorded in `docs/testing/`.
- **Android:** a manual test case sheet per FR (ID, steps, expected result, actual result, pass/fail, screenshot).
- **AI evaluation (Member 5):**
  - 20 fixed test profiles × slots.
  - Measure % of outputs that are valid JSON, % that fit the slot, % rated relevant by 3 members, and the fallback rate.
  - Also test a timeout (airplane mode), invalid output, and an unknown catalogue ID.
  - Blind comparison of AI vs. rule-based suggestions during user testing.
- **NFRs:** see §5.
- **User testing:** task script, SUS-style or short Likert form, quotes for testimonials.

---

## 10. Repository Structure

```text
UMotion/
├── android-app/   app/src/main/java/com/umotion/app/
│                     data/{model, repository}   ui/<module>/
│                  app/src/main/res/{layout, navigation, values, drawable}
│                  app/google-services.json
├── firebase/      firebase.json  firestore.rules  firestore.indexes.json
│                  seed/{catalogue.json, badges.json, seed.js}   tests/ (Security Rules tests)
├── docs/          SETUP.md  requirements/  architecture/  data/  testing/  stakeholders/  meeting-notes/
├── .gitignore     (local.properties, /build, .idea, *.keystore, service-account keys)
└── README.md
```

ViewModels live in each module's `ui/<module>/` package, next to their Fragment.

## 11. Coding Standards

- **Java:** classes in PascalCase, methods/variables in camelCase, constants in UPPER_SNAKE_CASE, packages in lowercase.
- **XML:** layout files like `fragment_routine.xml` / `item_activity_log.xml`, view IDs like `btn_save`, `tv_steps`. All text goes in `strings.xml` and all colours in `colors.xml` or the theme. No hardcoded values.
- **Firebase:**
  - Only Repositories touch Firebase.
  - Model classes are POJOs with a public no-arg constructor.
  - Firestore field names use camelCase, and path names are string constants in one `FirestorePaths` class.
  - Remove snapshot listeners in `onStop`, or expose them as `LiveData`.
  - Always handle `addOnFailureListener` and show an error state.
- **Accessibility:** touch targets ≥ 48dp, text contrast ≥ 4.5:1, `contentDescription` on icons, English UI (BM later if time allows).

## 12. Git Workflow

- Branches: `main` (submission), `develop` (integration), `feature/<module>-<task>`.
- Workflow:
  1. Pull `develop`.
  2. Make a feature branch.
  3. Use small commits (`feat:`, `fix:`, `test:`, `docs:`).
  4. Open a PR into `develop` with 1 reviewer.
  5. Merge after approval.
- **Commit from your own GitHub account.** The report uses commit logs as contribution evidence.
- Never commit service-account keys or the signing keystore. Use the GitHub Projects board, with one issue per FR, assigned to its owner.

## 13. Definition of Done

A task is done when:
- the FR is implemented end-to-end against the shared Firebase project;
- it has validation and error/empty/loading states;
- the Security Rules for its data are written and tested;
- its test case is recorded;
- the PR is merged;
- the data contract doc is updated;
- it can be demonstrated;
- the owner can explain the code.

## 14. Team Agreement Checklist

- [ ] Names, GitHub usernames and roles filled in §3
- [ ] Firebase project created; all 6 members added; `google-services.json` shared
- [ ] Firestore structure (§6) and data contracts (§7) agreed
- [ ] Security Rules deployed; UM catalogue seeded

## References
- WIA2007 Group Project Brief, S1 2026/2027, and Appendix 1: Description of Selected SDG Targets.
- United Nations, *Sustainable Development Goals*, https://sdgs.un.org/goals
- Firebase documentation (Authentication, Cloud Firestore, Security Rules, AI Logic, App Check, Performance Monitoring), https://firebase.google.com/docs
