# UMotion

**Your university. Your routine. Your movement.**

UMotion is an Android app that helps Universiti Malaya students build physical activity into their academic routines. It finds the free gaps in a student's lecture timetable, suggests activities at real UM locations, reminds them to move after long lecture blocks, and motivates them through inter-college challenges.

WIA2007 Mobile Application Development, Group Project (S1 2026/2027).

## SDG

**SDG 3: Good Health and Well-being, Target 3.4.** Reduce premature mortality from non-communicable diseases through prevention, and promote mental health and well-being.

UMotion supports the prevention side by encouraging regular physical activity among UM students. It is a general wellness app, not a medical tool.

## Key Features

- **Timetable-aware planning:** enter your weekly lectures, see free slots, and plan activities into them.
- **Activity tracking:** automatic step counting plus manual logging, with daily, weekly and monthly summaries.
- **Movement reminders:** a nudge after 2+ hours of back-to-back lectures, or after a long inactive period.
- **AI recommendations:** Gemini suggests activities that fit your free slot, goals and preferences, and explains why.
- **Social challenges:** individual, faculty and **inter-residential-college** challenges, with live leaderboards and badges.

**UM-specific:** UM email sign-up, an activity catalogue of real UM places (e.g. Tasik Varsiti, Rimba Ilmu, the Sports Centre), and challenges between residential colleges.

## Tech Stack

| Layer | Technology |
|---|---|
| App | Android (Java, XML, MVVM) |
| Login | Firebase Authentication |
| Database | Cloud Firestore |
| AI | Gemini via Firebase AI Logic |
| Security | Firestore Security Rules, Firebase App Check |
| Collaboration | Git & GitHub |

```text
Android app (Java / XML / MVVM)
  Fragment → ViewModel → Repository ──► Firebase Auth
                                     ├─► Cloud Firestore
                                     └─► Firebase AI Logic ──► Gemini
```

## Team & Modules

| # | Member | Role | Module | Also responsible for |
|---|---|---|---|---|
| 1 | _TBD_ | Project Leader | Authentication & Profile | Firebase setup, integration, code review |
| 2 | _TBD_ | Developer | Routine Planner & Timetable | UI/UX design, theme, navigation |
| 3 | _TBD_ | Database Developer | Activity Tracking | Firestore structure, Security Rules, UM activity data |
| 4 | _TBD_ | Developer | Reminders & Home Dashboard | User survey and stakeholder contact |
| 5 | _TBD_ | AI Developer | AI Recommendations | AI evaluation |
| 6 | _TBD_ | Developer | Challenges & Badges | Testing lead |

## Functional Requirements

| Module | Requirements |
|---|---|
| **Authentication & Profile** | FR-01 Register with a UM email · FR-02 Log in / log out with a saved session · FR-03 Edit profile, goals and preferences |
| **Routine Planner & Timetable** | FR-04 Manage weekly lecture slots · FR-05 View free slots and plan activities into them · FR-06 Reschedule, complete or skip planned activities |
| **Activity Tracking** | FR-07 Automatic step counting · FR-08 Manual activity logging · FR-09 History and daily/weekly/monthly summaries |
| **Reminders & Home** | FR-10 Movement-break reminders after long lecture blocks or inactivity · FR-11 Configure, snooze and dismiss reminders · FR-12 Home dashboard (steps vs goal, next free slot, challenge rank) |
| **AI Recommendations** | FR-13 AI-suggested activities for a free slot · FR-14 Done / skip / 👍 👎 feedback that improves later suggestions · FR-15 A short reason for each suggestion, with a basic fallback if AI is unavailable |
| **Challenges & Badges** | FR-16 Create, join and leave challenges (open, faculty or college) · FR-17 Live individual and college leaderboards · FR-18 Automatic badges |

## Non-Functional Requirements

- **NFR-01 Performance:** with 50 concurrent users, main screens load within 3 seconds and AI suggestions within 8 seconds.
- **NFR-02 Security & privacy:** users can only access their own data, enforced by Firestore Security Rules. No API keys are stored in the app, and no personal data is sent to the AI.

## Data Model (Firestore)

```text
users/{uid}                      profile, goals, preferences, reminder settings
  ├─ timetable/{slotId}          weekly lecture slots
  ├─ activityLogs/{logId}        logged activities
  ├─ dailySteps/{date}           daily step totals
  ├─ plannedActivities/{id}      activities planned into free slots
  ├─ recommendations/{id}        AI suggestions + feedback
  └─ badges/{badgeId}            earned badges
catalogue/{id}                   UM activity catalogue (read-only)
badges/{badgeId}                 badge definitions (read-only)
challenges/{challengeId}         challenge details
  └─ participants/{uid}          progress for the leaderboard
```

## Project Structure

```text
UMotion/
├── android-app/   Android Studio project (open this folder)
├── firebase/      Security Rules, rule tests, seed data
├── docs/          Setup guide and project documents
└── README.md
```

## Getting Started

See **[docs/SETUP.md](docs/SETUP.md)** for Firebase setup and how to run the app.

## Git Workflow

- `main` holds the stable version and `develop` the integrated work. Each member works on `feature/<module>` branches.
- Open a pull request into `develop` and get one review before merging.
- Commit from your own GitHub account.
