# UMotion --- Project README and Team Task Distribution

> **Project status:** Proposed development plan. Confirm the project
> problem, SDG alignment, requirements and technology choices with the
> team and lecturer before implementation.

## 1. Project Overview

**Project name:** UMotion\
**Tagline:** Your university. Your routine. Your movement.

UMotion is a proposed university-focused activity companion intended to
help Universiti Malaya students incorporate physical movement into their
academic routines.

The proposed application combines:

-   Personal activity and goal tracking.
-   Timetable-aware activity planning.
-   Inactivity estimates and configurable reminders.
-   Personalised activity recommendations.
-   Social challenges and progress tracking.

The intended users are UM students. The team must validate the
underlying problem with actual UM students or other relevant
stakeholders rather than assume that the problem applies to the whole UM
community.

### Sustainable Development Goal (SDG) Alignment

**Selected SDG: SDG 3 --- Good Health and Well-being.** The team has
confirmed that SDG 3 is an allowed direction for this project. UMotion
supports the goal of promoting healthy lives and well-being by helping
UM students incorporate regular physical activity and movement breaks
into their daily academic routines.

**Proposed target: SDG 3, Target 3.4.** Target 3.4 includes the promotion
of mental health and well-being and the prevention and treatment of
non-communicable diseases. UMotion's direct contribution is limited to
the health-promotion and physical-activity side of this target: it can
encourage movement, help users plan activity, track their participation
and support consistency through reminders and social challenges. The
application does not diagnose, prevent or treat medical conditions, and
it should not claim to measure clinical health outcomes.

**How the features support this alignment:**

-   Activity tracking helps users monitor their movement and exercise
    habits.
-   Timetable-aware planning helps students identify realistic periods
    for physical activity around lectures and other commitments.
-   Movement-break reminders encourage users to interrupt long periods
    of inactivity.
-   Personalised recommendations suggest activities according to the
    user's available time, preferences and stated goals.
-   Social challenges provide motivation and accountability for
    maintaining activity habits.

The team must validate the underlying problem with UM students or other
relevant stakeholders. In the report and presentation, explain the
specific student need, how each relevant feature addresses it, and the
limits of the application's contribution to SDG 3. Do not present UMotion
as a medical or clinical intervention.

## 2. Technology Stack

The proposed stack is selected to give the team experience in Android
development, backend development, relational database design and API
integration.

  -----------------------------------------------------------------------
  Layer                   Technology              Responsibility
  ----------------------- ----------------------- -----------------------
  Android development     Android Studio          Mobile application
                                                  development

  Programming language    Java                    Android application
                                                  logic

  UI                      XML                     Android layouts and
                                                  views

  Android architecture    MVVM                    Separation of UI, state
                                                  and application logic

  Backend                 Java Spring Boot        REST API and business
                                                  logic

  Database                MySQL                   Persistent relational
                                                  data

  Communication           REST API over           Android-to-backend
                          HTTP/HTTPS; JSON        communication

  Version control         Git and GitHub          Collaboration, code
                                                  review and contribution
                                                  evidence

  API testing             Postman or equivalent   Backend endpoint
                                                  testing
  -----------------------------------------------------------------------

### Architecture

``` text
+--------------------------------------+
|          Android Application         |
|                                      |
|  Java + XML + MVVM                   |
|  Screens / ViewModels / Repositories |
+------------------+-------------------+
                   |
                   | HTTPS / REST / JSON
                   |
+------------------v-------------------+
|          Spring Boot Backend         |
|                                      |
|  Controllers                         |
|  Services                            |
|  Repositories                        |
|  Validation and Authentication       |
|  RecommendationService               |------ HTTPS / API ------+
+------------------+-------------------+                          |
                   |                                               |
                   | JPA / Hibernate                              v
                   |                                     +----------------------+
+------------------v-------------------+                 | Google Gemini API    |
|             MySQL Database           |                 | AI-generated activity|
|                                      |                 | recommendations      |
|  Users, Goals, Timetables, Activities |                 +----------------------+
|  Routines, Reminders, Challenges      |
|  Recommendation History / Feedback   |
+--------------------------------------+
```

### AI Implementation — Personalised Activity Recommendations

**Proposed AI service:** Google Gemini API, called from the Spring Boot backend. This is the planned AI implementation for Member 5's recommendation module; it is a proposed integration and is not implemented merely by including it in this README. Confirm the available API, model, pricing/usage limits and lecturer requirements before development.

**Where the AI runs:** The Android application does not call Gemini directly. The Android recommendation screen calls `GET /api/recommendations` (or an agreed `POST` endpoint if the team chooses to submit a specific context). Spring Boot's `RecommendationService` gathers the user's permitted context, prepares a structured prompt/request, calls the Gemini API, validates the response and returns recommendations to Android as JSON. MySQL remains the source of truth for user profiles, goals, timetable slots, activity history and recommendation feedback.

**Recommendation flow:**

1. The user opens the recommendation screen in the Android app.
2. The app requests recommendations from the Spring Boot backend.
3. The backend retrieves relevant information: stated goals and preferences, available timetable slots, recent activity history and previously completed/skipped recommendations.
4. The backend sends only the necessary context to Gemini and asks it to select suitable options from the team's predefined activity catalogue. It should not be allowed to invent unsupported activities, facilities or campus locations.
5. Gemini returns structured recommendation data, such as activity ID/type, suggested duration and a short reason.
6. Spring Boot validates the response against the activity catalogue, available time and basic safety/business rules, stores the recommendation if required, and returns it to the Android app.
7. The user can complete, skip or give feedback on a recommendation. The backend stores that response so it can be considered in later requests.

**Example:** If a student has a 30-minute gap before the next lecture, prefers outdoor activities and has a goal of increasing daily movement, the AI may rank a 20-minute campus walk above a longer activity. The recommendation should explain its relevance to the available time, stated preference and goal. This is an illustrative example, not a guaranteed model output.

**AI input and output contract:**

- Input context may include a pseudonymous user identifier, stated activity goals, activity preferences, available time window, catalogue entries and a limited summary of recent activity/feedback.
- Do not send passwords, authentication tokens, contact details, precise location history or unrelated personal information to the AI provider.
- Ask for structured JSON containing catalogue activity ID, suggested duration, short explanation and any relevant constraint flags. Validate every field on the backend; do not trust model output as executable instructions or authoritative health guidance.
- Restrict recommendations to the user's available time and the approved activity catalogue. Reject malformed, unavailable or out-of-scope suggestions.

**Fallback and limitations:** If Gemini is unavailable, times out or returns invalid output, return a clearly labelled basic rule-based fallback or a friendly retry message. Do not describe that fallback as AI. Recommendations are general wellness suggestions, not medical advice, diagnosis or treatment. Users should be able to ignore suggestions, and the app should not infer medical conditions from activity records.

**Security and configuration:** Keep the Gemini API key exclusively in backend environment variables or a secrets manager. Never place it in Android source code, APK resources, GitHub or the README. Apply request timeouts, sensible usage limits, error handling and logging that avoids storing unnecessary personal data. Review the provider's data handling terms before sending user information.

**Testing:** Test normal recommendations, empty/missing timetable data, insufficient available time, invalid model JSON, unavailable catalogue IDs, API timeout/failure and fallback behaviour. Check that suggestions fit the available time and that no unsupported or medical claims are returned. Record example inputs, expected constraints and actual outputs for the assignment's testing evidence.

**Security rule:** The Android application must communicate with the
backend API. Do not put MySQL credentials in the Android application or
connect the mobile client directly to the database.

**Data ownership:** The backend and MySQL database are the authoritative
shared data store. Android repositories should call the backend through
a clearly defined API client. If the team later adds Room for offline
caching, agree on synchronisation rules before implementation; Room is
not part of the initial required stack.

## 3. Team Structure and Task Distribution

Replace the placeholders with the actual names and GitHub usernames once
the group confirms the allocation. Each member owns a module but must
also participate in integration, testing and project documentation. No
member should be assigned documentation only.

  -------------------------------------------------------------------------
  Member                  Role                     Main responsibility
  ----------------------- ------------------------ ------------------------
  Member 1                Project Leader,          Coordinate the project,
                          Integrator and           establish shared
                          Authentication/Profile   architecture and
                          Developer                implement
                                                   authentication/profile

  Member 2                Routine Planner          Implement routines and
                          Developer                timetable-aware planning

  Member 3                Activity Tracking        Implement manual and
                          Developer                supported automatic
                                                   activity tracking

  Member 4                Reminder and             Implement inactivity
                          Notification Developer   estimates and reminders

  Member 5                Recommendation Developer Implement
                                                   personalised/adaptive
                                                   recommendations

  Member 6                Social Challenge         Implement challenges,
                          Developer                participation and
                                                   leaderboards
  -------------------------------------------------------------------------

### Member 1 --- Project Leader, Integrator and Authentication/Profile

**Primary responsibilities** - Coordinate tasks, meetings, milestones
and communication with the lecturer. - Maintain the agreed architecture,
coding standards and integration plan. - Create and maintain the initial
Android and Spring Boot project structures. - Implement user
registration, login and logout. - Implement user profile viewing and
editing. - Manage shared user identity and authentication integration. -
Review pull requests and coordinate releases.

**Functional requirements** - FR-01: The user shall be able to register
an account. - FR-02: The user shall be able to log in and log out. -
FR-03: The user shall be able to view and update profile information,
activity level, goals and preferences.

**Suggested implementation ownership** - Android: `ui/auth/`,
`ui/profile/`, related ViewModels and repositories. - Backend:
authentication and user/profile API endpoints, service and repository
classes. - Database: `users` and profile-related fields/tables, agreed
with the team.

**Integration responsibilities** - Publish the authenticated user ID and
agreed authentication/session interface for other modules. - Ensure all
user-owned records are associated with the correct user. - Do not change
shared interfaces or database structures without notifying affected
members.

### Member 2 --- Smart Routine Planner Developer

**Primary responsibilities** - Implement creation, viewing, editing and
deletion of routines. - Implement lecture timetable entry and
management. - Identify available time slots based on the timetable. -
Allow users to reschedule, complete or skip planned activities. -
Coordinate available-time data with the recommendation and reminder
modules.

**Functional requirements** - FR-04: The user shall be able to create,
view, edit and delete daily activity routines. - FR-05: The user shall
be able to enter a lecture timetable and view available time slots. -
FR-06: The user shall be able to reschedule planned activities and mark
them as completed or skipped.

**Suggested implementation ownership** - Android: `ui/routine/`, routine
ViewModels and repositories. - Backend: routine and timetable endpoints,
services and repositories. - Database: `timetables`, `daily_routines`
and `routine_tasks` (final names to be agreed).

**Integration responsibilities** - Provide a documented way for Member 5
to retrieve available time slots. - Coordinate with Member 4 if
reminders depend on scheduled activities. - Confirm date/time formats
and time-zone handling with the backend team.

### Member 3 --- Activity Tracking Developer

**Primary responsibilities** - Implement manual activity logging. -
Investigate and implement automatic activity tracking only where
supported by the available device APIs, permissions and test devices. -
Display activity history and daily/weekly/monthly summaries. - Validate
activity input and prevent invalid records. - Coordinate activity data
with reminders, recommendations and challenges.

**Functional requirements** - FR-07: The application shall record
supported automatic activity data when the user grants the required
permissions and the device supports the feature. - FR-08: The user shall
be able to manually record activities such as walking, jogging, cycling,
gym sessions or stretching. - FR-09: The user shall be able to view
activity history and daily, weekly and monthly summaries.

**Suggested implementation ownership** - Android: `ui/activity/`,
tracking logic, ViewModels and repositories. - Backend: activity record
and activity-summary endpoints. - Database: `activities` and any
required activity-type reference data.

**Integration responsibilities** - Publish the activity data model and
API contract to Members 4, 5 and 6. - Clearly distinguish manually
entered data from automatically detected data. - Document device,
permission and measurement limitations.

### Member 4 --- Inactivity Detection and Reminder Developer

**Primary responsibilities** - Implement configurable movement-break
reminders. - Implement the agreed inactivity-estimation approach. -
Allow users to configure, postpone and dismiss reminders. - Handle
notification permissions and notification behaviour. - Coordinate
reminder scheduling with the routine planner.

**Functional requirements** - FR-10: The application shall estimate
potential prolonged inactivity using the available signals and
configured thresholds. - FR-11: The application shall send a
movement-break notification when the configured reminder condition is
met. - FR-12: The user shall be able to configure, postpone and dismiss
reminders.

**Suggested implementation ownership** - Android: `ui/reminder/`,
notification handling and scheduling components. - Backend: reminder
preference endpoints if preferences are synchronised across devices. -
Database: `reminders` or reminder-preference records, as agreed.

**Integration responsibilities** - Coordinate with Member 3 on available
activity signals. - Coordinate with Member 2 if reminders depend on
timetable or routine slots. - Document notification permission
requirements and background execution limitations.

**Technical limitation:** Step counts alone do not reliably establish
that a person has been continuously sitting. The application must
describe this feature as an estimate unless it has a reliable signal
that supports a stronger claim.

### Member 5 --- Personalised Recommendation Developer

**Primary responsibilities** - Design and implement the recommendation
approach. - Recommend activities based on user goals, preferences and
available time. - Adapt recommendations using activity history and
completion/skipping behaviour. - Explain why a recommendation is
presented. - Evaluate whether recommendations are useful and
appropriate.

**Functional requirements** - FR-13: The application shall recommend
activities based on the user's profile, goals and preferences. - FR-14:
The application shall adapt recommendations using the user's activity
history and previous responses. - FR-15: The user shall be able to view
activity suggestions with a brief explanation of their relevance.

**Suggested implementation ownership** - Android: `ui/recommendation/`,
recommendation display and related ViewModels. - Backend: `RecommendationController`,
`RecommendationService`, Gemini API client/integration, response validation,
error handling and recommendation endpoints. - Database: recommendation
records and user feedback if required. - Configuration: Gemini API key stored
in backend environment configuration, never in the Android app or source control.

**AI implementation responsibilities**

- Define the recommendation request/response contract and the approved activity catalogue.
- Gather the minimum necessary profile, goal, timetable, activity-history and feedback context through the backend.
- Integrate the Gemini API from Spring Boot and request structured JSON recommendations.
- Validate model output against available activities, time constraints and application rules before returning it to Android.
- Implement timeout, invalid-response and service-unavailable handling, including a clearly identified non-AI fallback if the team builds one.
- Test relevance, time fit, invalid outputs, failure handling and privacy safeguards; document sample test cases and results.

**Integration responsibilities** - Coordinate with Member 1 for profile,
goals and preferences. - Coordinate with Member 2 for available time
slots. - Coordinate with Member 3 for activity history.

**AI requirement:** The proposed implementation is Gemini API integration
through Spring Boot. The AI analyses the permitted user context and selects
and explains suitable activities from the team's predefined catalogue.
Rule-based validation (such as checking duration against an available time
slot) supports the AI but is not itself AI. If the team changes or removes
the Gemini integration, update the project documentation and describe the
actual implementation accurately. Do not present UMotion as providing
medical diagnosis or treatment.

### Member 6 --- Social Challenge and Community Developer

**Primary responsibilities** - Implement challenge creation and
participation. - Allow users to join or leave challenges. - Display
participant progress and rankings. - Implement achievements or badges
where feasible. - Coordinate shared activity totals and user identity
with other modules.

**Functional requirements** - FR-16: The user shall be able to create,
join and leave available challenges. - FR-17: The user shall be able to
view challenge progress and participant rankings. - FR-18: The
application shall award achievements or badges when defined challenge
conditions are met.

**Suggested implementation ownership** - Android: `ui/challenge/`,
challenge screens, ViewModels and repositories. - Backend: challenge,
participation and leaderboard endpoints. - Database: `challenges`,
`challenge_participants` and achievement records if required.

**Integration responsibilities** - Coordinate with Member 1 for user
identity. - Coordinate with Member 3 for activity data used in challenge
progress. - Agree on leaderboard calculations, update frequency and
tie-breaking rules.

## 4. Module and Functional Requirement Summary

The following is the initial proposed six-module scope. Confirm and
refine the requirements after the team conducts its user study.

  -----------------------------------------------------------------------
  Module                  Requirement IDs         Minimum proposed scope
  ----------------------- ----------------------- -----------------------
  Authentication and      FR-01 to FR-03          Registration,
  Profile                                         login/logout, profile
                                                  and preferences

  Smart Routine Planner   FR-04 to FR-06          Routine management,
                                                  timetable and
                                                  rescheduling

  Activity Tracking       FR-07 to FR-09          Supported automatic
                                                  tracking, manual
                                                  logging and history

  Inactivity and          FR-10 to FR-12          Inactivity estimate,
  Reminders                                       notifications and
                                                  reminder settings

  Personalised            FR-13 to FR-15          Personalised
  Recommendations                                 suggestions, adaptation
                                                  and explanations

  Social Challenges       FR-16 to FR-18          Challenge
                                                  participation, rankings
                                                  and achievements
  -----------------------------------------------------------------------

The assignment brief requires at least five modules, with at least three
detailed functional requirements per module. This proposal contains six
modules with three initial requirements each. The team must make each
requirement sufficiently detailed, testable and connected to the
validated UM problem and selected SDG target.

## 5. Initial Data Model

The following entities are a starting point, not a final database
schema. The team must review relationships, attributes, constraints and
normalisation together before creating the database.

  -----------------------------------------------------------------------
  Entity                              Example attributes
  ----------------------------------- -----------------------------------
  User                                user_id, name, email,
                                      password_hash, activity_level

  FitnessGoal                         goal_id, user_id, goal_type,
                                      target_value

  Timetable                           timetable_id, user_id, day,
                                      start_time, end_time

  Activity                            activity_id, user_id,
                                      activity_type, duration, distance,
                                      recorded_at, source

  DailyRoutine                        routine_id, user_id, routine_date,
                                      status

  RoutineTask                         task_id, routine_id, activity_type,
                                      scheduled_time, status

  Reminder                            reminder_id, user_id,
                                      reminder_time, status

  Challenge                           challenge_id, title, start_date,
                                      end_date

  ChallengeParticipant                participant_id, challenge_id,
                                      user_id, points

  Recommendation                      recommendation_id, user_id,
                                      activity_id, reason
  -----------------------------------------------------------------------

**Database ownership rule:** Member 1 coordinates the shared schema, but
all module owners must review and agree on the tables and relationships
they depend on. No member should independently rename or alter shared
tables, columns, IDs or relationships.

## 6. Backend API Coordination

Before implementing Android screens that depend on backend data, each
module owner must agree on its API contract with the backend
implementation.

Every API contract should document:

-   HTTP method and endpoint path.
-   Purpose and responsible module.
-   Authentication requirement.
-   Request JSON structure.
-   Successful response JSON structure.
-   Possible error responses and status codes.
-   Required validation rules.
-   Database entities affected.

Example endpoint naming convention (illustrative only; final contracts
must be agreed and documented):

  Module            Example endpoint
  ----------------- ---------------------------------------------------------
  Authentication    `POST /api/auth/register`, `POST /api/auth/login`
  Profile           `GET /api/users/me`, `PUT /api/users/me`
  Routine           `GET /api/routines`, `POST /api/routines`
  Timetable         `GET /api/timetable`, `POST /api/timetable`
  Activity          `GET /api/activities`, `POST /api/activities`
  Reminders         `GET /api/reminders`, `PUT /api/reminders/{id}`
  Recommendations   `GET /api/recommendations` (Spring Boot calls Gemini);
                    `POST /api/recommendations/{id}/feedback`
  Challenges        `GET /api/challenges`, `POST /api/challenges/{id}/join`

Do not assume these example endpoints are already implemented. Update
this table when the team approves the API specification.

## 7. Suggested Repository Structure

Keep the Android application and Spring Boot backend clearly separated.
The exact package names may be adjusted once the repositories are
created.

``` text
UMotion/
├── android-app/
│   └── app/
│       └── src/main/
│           ├── java/com/umotion/app/
│           │   ├── data/
│           │   │   ├── remote/
│           │   │   └── repository/
│           │   ├── ui/
│           │   │   ├── auth/
│           │   │   ├── profile/
│           │   │   ├── routine/
│           │   │   ├── activity/
│           │   │   ├── reminder/
│           │   │   ├── recommendation/
│           │   │   ├── challenge/
│           │   │   └── common/
│           │   ├── viewmodel/
│           │   └── utils/
│           └── res/
│               ├── layout/
│               ├── drawable/
│               ├── values/
│               └── navigation/
│
├── backend/
│   └── src/main/java/com/umotion/backend/
│       ├── config/
│       ├── controller/
│       ├── dto/
│       ├── entity/
│       ├── exception/
│       ├── repository/
│       ├── security/
│       └── service/
│
├── database/
│   ├── schema/
│   └── seed/
│
├── docs/
│   ├── requirements/
│   ├── architecture/
│   ├── api/
│   ├── database/
│   ├── testing/
│   └── meeting-notes/
│
└── README.md
```

## 8. Coding Standards

### Java naming conventions

  Element    Convention         Example
  ---------- ------------------ ----------------------------
  Class      PascalCase         `RoutineViewModel`
  Method     camelCase          `getDailyRoutine()`
  Variable   camelCase          `activityDuration`
  Constant   UPPER_SNAKE_CASE   `MAX_REMINDER_COUNT`
  Package    lowercase          `com.umotion.app.ui.routine`

### XML conventions

-   Layout filenames use lowercase snake_case,
    e.g. `activity_login.xml`.
-   View IDs use lowercase snake_case, e.g. `btn_login`, `tv_username`.
-   Use shared dimensions, strings and colours resources where
    appropriate.
-   Do not hardcode repeated UI text or styling values throughout
    multiple layouts.
-   Follow the agreed navigation and UI design conventions.

### Spring Boot conventions

-   Controllers handle HTTP requests and responses.
-   Services contain business logic.
-   Repositories handle database access.
-   Entities represent persisted database structures.
-   DTOs define API request and response structures.
-   Validate input and return consistent error responses.
-   Do not expose password hashes or sensitive internal fields in API
    responses.

## 9. Shared Development Rules and Change Management

All members must follow the same project structure, architecture, naming
conventions, API contracts and database design.

**Do not independently change shared components.** This includes:

-   Database tables, columns, relationships and identifiers.
-   API endpoint paths or request/response formats.
-   Authentication and user identity handling.
-   Package structure and shared classes.
-   Navigation routes and shared UI components.
-   Dependencies, build configuration and application architecture.

### Change request procedure

Before making a shared change, post a message in the team communication
channel containing:

1.  What needs to change.
2.  Why the change is necessary.
3.  Which files, modules, API endpoints or database tables are affected.
4.  Which members need to coordinate.
5.  Possible impact on existing implementation.
6.  How the change will be tested.

Obtain agreement from affected members and the project leader before
merging the change. Update the relevant documentation and notify the
whole team after approval.

## 10. Git and GitHub Workflow

### Branches

-   `main` --- stable submission-ready version.
-   `develop` --- integrated development version.
-   `feature/auth-profile`
-   `feature/routine-planner`
-   `feature/activity-tracking`
-   `feature/inactivity-reminders`
-   `feature/recommendations`
-   `feature/social-challenges`

### Workflow

1.  Pull the latest `develop` branch.
2.  Create or update your assigned feature branch.
3.  Make focused changes related to your module.
4.  Test your changes locally.
5.  Commit with a meaningful message.
6.  Push the feature branch to GitHub.
7.  Open a pull request into `develop`.
8.  Request review from the relevant member(s).
9.  Resolve review comments and merge only after approval.
10. Merge tested, stable releases into `main` through the agreed
    process.

Do not commit directly to `main`. Avoid committing passwords, API keys,
database credentials, local configuration files or personal data. Use
environment variables or local configuration excluded from Git.

### Commit message examples

``` text
feat: add user registration endpoint
feat: implement routine creation screen
fix: correct weekly activity summary
test: add activity service tests
docs: update challenge API specification
```

GitHub issues or a task board should be used to assign work, record
progress and make individual contributions visible.

## 11. Module Specification Template

Every module owner must complete this specification before or while
implementing the module.

``` text
Module name:
Owner:
Other members involved:

1. Purpose
   - What problem does this module solve?
   - Which users need it?

2. Functional requirements
   - Requirement ID:
   - Description:
   - Preconditions:
   - Expected result:
   - Validation / error cases:

3. UI specification
   - Screen names:
   - User interactions:
   - Navigation destination:
   - Loading, empty and error states:

4. Data specification
   - Tables/entities used:
   - Fields required:
   - Relationships:
   - Validation and constraints:

5. Backend/API specification
   - HTTP method:
   - Endpoint:
   - Request JSON:
   - Response JSON:
   - Authentication:
   - Error responses:

6. Android implementation
   - Activities/fragments:
   - XML layouts:
   - Java classes:
   - ViewModels:
   - Repository methods:

7. Integration dependencies
   - Modules required:
   - Data required from other modules:
   - Data provided to other modules:

8. Test cases
   - Normal scenario:
   - Invalid input:
   - Empty data:
   - Network/API failure:
   - Permission or device limitation (if applicable):

9. Completion evidence
   - Pull request:
   - Screenshots:
   - Test results:
   - Demonstration status:
```

## 12. Module Dependencies and Integration

  -----------------------------------------------------------------------
  Module owner            Must coordinate with    Reason
  ----------------------- ----------------------- -----------------------
  Member 1                All members             Shared user identity,
                                                  authentication,
                                                  architecture and
                                                  integration

  Member 2                Members 4 and 5         Timetable availability,
                                                  activity scheduling and
                                                  reminders

  Member 3                Members 4, 5 and 6      Activity signals,
                                                  recommendations and
                                                  challenge progress

  Member 4                Members 2 and 3         Timetable-aware
                                                  reminders and
                                                  inactivity estimates

  Member 5                Members 1, 2 and 3      Profile, available time
                                                  and activity history

  Member 6                Members 1 and 3         User identity and
                                                  activity-based
                                                  challenge scoring
  -----------------------------------------------------------------------

### Integration milestones

1.  **Foundation:** Agree on requirements, architecture, package
    structure, database schema and API conventions.
2.  **Backend foundation:** Run Spring Boot and MySQL; implement and
    test a basic health endpoint and database connection.
3.  **Authentication integration:** Android can register/login through
    the backend.
4.  **Module integration:** Each module's Android screens communicate
    with its agreed backend endpoints.
5.  **Cross-module integration:** Verify shared user IDs, activity data,
    timetable data, recommendations and challenge progress.
6.  **System testing:** Test end-to-end flows, validation, network
    errors, permissions and non-functional requirements.
7.  **Release preparation:** Stabilise `main`, prepare demonstration
    data, screenshots, video and report evidence.

## 13. Communication and Progress Reporting

Each member should provide regular updates in the team's agreed
communication channel.

Use this format:

``` text
Name:
Module:
Completed:
Currently working on:
Next task:
Problems / blockers:
Files or APIs changed:
Help or coordination required:
GitHub issue / pull request:
```

Before changing an interface or shared component, notify affected
members. Do not wait until the final integration stage to discover
incompatible implementations.

## 14. Definition of Done

A task is not complete merely because code has been written.

A task is complete when:

-   The agreed functional requirement is implemented.
-   Input validation and relevant error handling are included.
-   The Android and backend components follow the agreed contracts.
-   The feature has been tested.
-   Relevant changes have been reviewed and merged.
-   Documentation is updated where necessary.
-   The feature can be demonstrated.
-   The member can explain the implementation and design decisions.

## 15. Assignment Deliverables and Evidence

The WIA2007 project brief specifies:

-   A 10--15 minute recorded video presentation, due **12:00 noon,
    Sunday 3 January 2027**.
-   A final report of no more than 15 pages (excluding appendices) and
    2,500 words, due **12:00 noon, Sunday 10 January 2027**.
-   At least five modules, each with at least three detailed functional
    requirements.
-   Up to two non-functional requirements.
-   A record of each member's roles, responsibilities and completed
    tasks.
-   Evidence of testing and validation.
-   A stakeholder/user study and, where possible, engagement with a
    relevant UM unit.

The brief also expects all members to participate actively in
development and asks teams to document their individual contributions.
Keep evidence throughout the semester rather than reconstructing it at
the end.

### Suggested evidence to maintain

-   GitHub commits, pull requests and issue history.
-   Task board assignments and completion records.
-   Meeting notes and decisions.
-   Requirements and API specification revisions.
-   Database schema and architecture diagrams.
-   Test cases, test results and bug reports.
-   Stakeholder interview/survey questions and findings.
-   Screenshots and demonstration recordings.

## 16. AI Usage Log

The assignment brief requires an AI usage log as an appendix to the
final submission or as a README file in the repository. Record AI
assistance accurately. The log should identify:

-   AI tool used.
-   Specific prompt or query.
-   How the output was used.
-   How the team tested, verified and modified the output.

Use this template for each AI-assisted task:

  ----------------------------------------------------------------------------------
  Date         AI tool     Prompt/query   Output used  Verification    Responsible
                                                       and             member
                                                       modifications   
  ------------ ----------- -------------- ------------ --------------- -------------
  YYYY-MM-DD   Tool name   Brief prompt   Summary of   Tests,          Member name
                           or link to     assistance   corrections and 
                           prompt record               human changes   

  ----------------------------------------------------------------------------------

AI-generated code, designs or explanations must not be submitted as if
they were independently produced. Each member must understand and verify
the work they contribute. Follow the lecturer's instructions and the
university's applicable AI-use policy.

## 17. Team Agreement

Before development begins, all six members should confirm:

-   [ ] The UM problem has been discussed and a plan to validate it has
    been agreed.
-   [ ] The team has confirmed SDG 3 and Target 3.4 as the project's
    alignment and can justify the connection between the validated UM
    problem, the app features and the target.
-   [ ] All six members agree on the technology stack.
-   [ ] Module owners and responsibilities are confirmed.
-   [ ] Database entities and API contracts have an agreed change
    process.
-   [ ] GitHub repository and branch workflow are ready.
-   [ ] Communication channel and progress-reporting schedule are
    agreed.
-   [ ] Each member understands that they must contribute to
    development, testing and evidence collection.

------------------------------------------------------------------------

## References

-   WIA2007 Mobile Application Development Group Project, Semester 1,
    2026/2027 --- assignment brief supplied by the team.
