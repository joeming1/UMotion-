# UMotion

**Walk UM, rain or shine.**

UMotion is an Android app that helps Universiti Malaya students walk between faculties, libraries and residential colleges without getting caught in heavy rain or heat. It recommends covered and shaded walking routes based on the weather and students' timetables, warns them before the rain, and lets them report flooded or blocked paths. This cuts down on short Grab and car trips around campus.

WIA2007 Mobile Application Development, Group Project (S1 2026/2027).

## SDG

**SDG 13: Climate Action, Target 13.1.** Strengthen resilience and adaptive capacity to climate-related hazards and natural disasters.

UM's campus is large and hilly, and heavy afternoon storms, flash floods and heat are common. UMotion helps students adapt their daily movement to these conditions safely. As a co-benefit, it encourages walking instead of short motorised trips.

## Key Features

- **Weather-aware route planner:** pick where you're going and get the best walking route: the fastest in good weather, the most covered or shaded in rain or heat.
- **Timetable-based trips:** enter your lectures once and see how long the walk to your next class takes.
- **Rain and heat alerts:** a reminder before your next class if rain or heat is coming, with the best leave time and route.
- **AI trip assistant:** ask in plain language, e.g. *"15 min from my college to FSKTM, don't want to get wet"*, and get a route with a short explanation.
- **Route problem reports:** report flooded paths, fallen trees or blocked walkways. Routes avoid them automatically, and reports expire after a few hours.
- **My impact:** walking trips, km walked, trips kept dry in the rain, and estimated CO₂ saved.

**UM-specific:** the team measures real UM routes between faculties, libraries and residential colleges, including how much of each one is covered or shaded.

## Tech Stack

| Layer | Technology |
|---|---|
| App | Android (Java, XML, MVVM) |
| Login | Firebase Authentication |
| Database | Cloud Firestore |
| AI | Gemini via Firebase AI Logic |
| Weather | Free weather API (e.g. Open-Meteo) |
| Security | Firestore Security Rules, Firebase App Check |
| Collaboration | Git & GitHub |

```text
Android app (Java / XML / MVVM)
  Fragment → ViewModel → Repository ──► Firebase Auth
                                     ├─► Cloud Firestore
                                     ├─► Weather API
                                     └─► Firebase AI Logic ──► Gemini
```

## Team & Modules

| # | Member | Role | Module | Also responsible for |
|---|---|---|---|---|
| 1 | Lai Joe Ming | Project Leader | Authentication & Profile | Firebase setup, integration, code review |
| 2 | Ang Ying En| Developer | Timetable & Next Trip | UI/UX design, theme, navigation |
| 3 | Ng Yoo Zheng | Database Developer | Campus Places & Route Planner | Firestore structure, Security Rules, route data collection |
| 4 | Khoo Jun Xi | Developer | Weather Alerts & Home | User survey and stakeholder contact |
| 5 | Wong Zi Xin | AI Developer | AI Trip Assistant | AI evaluation |
| 6 | Ho Hann Yi | Developer | Route Reports & My Impact | Testing lead |

## Functional Requirements

| Module | Requirements |
|---|---|
| **Authentication & Profile** | FR-01 Register with a UM email · FR-02 Log in / log out with a saved session · FR-03 Edit profile, home college and walking preferences (avoid rain, heat, stairs) |
| **Timetable & Next Trip** | FR-04 Manage weekly lecture slots, each linked to a campus place · FR-05 View today's schedule with the walking time between classes · FR-06 Plan the trip to the next class in one tap |
| **Campus Places & Route Planner** | FR-07 Browse and search campus places · FR-08 View route options between two places (time, % covered, stairs) · FR-09 Get a recommended route based on weather, reports and preferences, with step-by-step directions |
| **Weather Alerts & Home** | FR-10 Home shows the weather now and the next trip · FR-11 Alert before the next class when rain or heat is expected, with leave time and route · FR-12 Configure alerts (on/off, minutes before class, quiet hours) |
| **AI Trip Assistant** | FR-13 Ask a trip question in plain language (English, BM or Manglish) · FR-14 Get the recommended route with a short AI explanation · FR-15 Fall back to a manual place picker if the AI can't help; AI answers are labelled |
| **Route Reports & My Impact** | FR-16 Report a problem on a route (flood, fallen tree, blocked, slippery) · FR-17 See active reports on routes, confirm or clear them; reports expire after 3 hours · FR-18 View my impact: walking trips, km walked, trips kept dry, estimated CO₂ saved |

## Non-Functional Requirements

- **NFR-01 Performance:** with 50 concurrent users, main screens load within 3 seconds and AI answers within 8 seconds.
- **NFR-02 Security & privacy:** users can only access their own data, enforced by Firestore Security Rules. Reports can't be edited by others. No Gemini API key is stored in the app. The app doesn't add names or emails to AI requests; it sends the student's question and, when needed for the answer, the route, the weather, their next class and its time, and their starting point (such as their residential college).

## Data Model (Firestore)

```text
users/{uid}                      profile, walking preferences, alert settings
  ├─ timetable/{slotId}          weekly lecture slots (linked to a place, or "online")
  ├─ trips/{tripId}              completed walks
  └─ assistantHistory/{id}       AI questions and answers
places/{placeId}                 campus places + aliases (read-only)
routes/{routeId}                 measured routes: minutes, % covered, steps (read-only)
reports/{reportId}               route problem reports (expire after 3 h)
  └─ confirmations/{uid}         "still there" / "cleared"
```

## Project Structure

```text
UMotion/
├── android-app/   Android Studio project (open this folder)
├── firebase/      Security Rules, rule tests, seed data (places, routes)
├── docs/          Setup guide and project documents
└── README.md
```

## Getting Started

See **[docs/SETUP.md](docs/SETUP.md)** for Firebase setup and how to run the app.

## Sources

**CO₂ saved (My impact):** estimated as km walked × **0.236 kg CO₂ per km**, for walks that replaced a Grab or car trip. Bus trips are left out, because the bus runs either way. The factor is the 236.02 ± 14.98 g/km measured for petrol cars in Kuala Lumpur traffic:

> Md Sofwan, N., & Latif, M. T. (2021). Characteristics of the real-driving emissions from gasoline passenger vehicles in the Kuala Lumpur urban environment. *Atmospheric Pollution Research*, 12(1), 306–315. https://doi.org/10.1016/j.apr.2020.09.004

It is only an estimate: the study tested 11 cars, and we assume the car would have driven the same distance as the walk.

## Git Workflow

- `main` holds the stable version and `develop` the integrated work. Each member works on `feature/<module>` branches.
- Open a pull request into `develop` and get one review before merging.
- Commit from your own GitHub account.
