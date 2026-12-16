# PollVote

[![CI](https://github.com/rachana1707-S/PollVoteApp/actions/workflows/ci.yml/badge.svg)](https://github.com/rachana1707-S/PollVoteApp/actions/workflows/ci.yml)

PollVote is an Android app for creating polls, voting on them and watching the results update live. It is written in Kotlin with Jetpack Compose and Material 3. Firebase Authentication handles accounts and Cloud Firestore stores the data. The voting rules are enforced by Firestore security rules, not only by the UI: one vote per user, no voting on closed polls, and private polls that are actually private.

<p>
  <img src="docs/screenshots/discover.png" width="200" alt="Discover screen">
  <img src="docs/screenshots/vote.png" width="200" alt="Voting on a poll">
  <img src="docs/screenshots/results.png" width="200" alt="Live results">
  <img src="docs/screenshots/results-dark.png" width="200" alt="Live results in dark mode">
</p>

## Features

- **Accounts:** register, sign in, reset a forgotten password and sign out. Sessions persist across app restarts, and forms are validated inline.
- **Discover:** browse public polls with a search box, filters for active, closed or all polls, and category chips. Expiry is re-evaluated while the screen is open.
- **Create polls:** add a question, an optional description, a category, 2–10 options (added and removed dynamically), an optional expiry date and time, and public or private visibility.
- **Private polls:** each private poll gets a server-side access code. Only the creator, and people who have unlocked the poll with the code, can read it. The rules enforce this, so the poll isn't just hidden from the list.
- **Voting:** one vote per user per poll. The vote, the tally and the voter's history are written in a single Firestore transaction, and the security rules reject duplicates, tampered counts and votes on closed or expired polls.
- **Live results:** animated result bars, accurate percentages, a highlighted leader, tie handling and a zero-vote state. Results are driven by Firestore snapshot listeners that stop when the screen is no longer visible.
- **My polls:** Active, Expired and Closed tabs. You can edit the title, description or category without touching votes, close a poll early, delete it after confirming, and share it as a `pollvote://` link (including the access code for private polls).
- **Profile:** edit your display name and bio, see how many polls you've created, votes you've cast and votes you've received, view your voting history, choose a light, dark or system theme, and sign out.
- **Reliability:** an offline banner, a clear error when you try to write while offline, and readable error messages for Firebase failures.

## Screenshots

| Sign in | Create poll | Private poll | My polls | Profile |
|---|---|---|---|---|
| ![](docs/screenshots/login.png) | ![](docs/screenshots/create-poll.png) | ![](docs/screenshots/private-poll.png) | ![](docs/screenshots/my-polls.png) | ![](docs/screenshots/profile.png) |

| Discover (dark) | Profile (dark) |
|---|---|
| ![](docs/screenshots/discover-dark.png) | ![](docs/screenshots/profile-dark.png) |

These screenshots come from the app running on an Android 14 emulator against the local Firebase emulators, with seeded demo data.

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.0, coroutines and Flow |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | MVVM with repositories and manual dependency injection (`AppContainer`) |
| Backend | Firebase Authentication (email/password), Cloud Firestore |
| Build | Gradle 8.13 (Kotlin DSL, version catalog), AGP 8.13, R8 for release |
| Tests | JUnit 4, kotlinx-coroutines-test, Compose UI tests, `@firebase/rules-unit-testing` |
| CI | GitHub Actions |

minSdk 24, targetSdk 36.

## Architecture

```
Compose screen ──observes──▶ ViewModel (StateFlow UI state)
                                  │
                                  ▼
                       Repository interfaces  ◀── fakes in unit tests
                                  │
                                  ▼
               Firebase Auth / Firestore implementations
```

- **UI (`ui/`):** stateless composables plus one screen composable per route. Shared building blocks such as `PollCard`, `PollResultsView`, form fields, state views and dialogs live in `ui/components`.
- **ViewModels:** combine repository flows into a single UI state with `combine` and `stateIn(WhileSubscribed(5_000))`, so Firestore listeners stop shortly after a screen leaves the foreground.
- **Domain (`domain/`):** pure Kotlin rules that are easy to unit test: input validation, the results calculator, poll filtering, access codes and link parsing.
- **Data (`data/`):** models, repository interfaces and their Firebase implementations. Firestore exceptions are mapped to user-facing `AppException`s in a single place (`ErrorMapper`).

## Project structure

```
app/src/main/java/com/rachana/pollvoteapp/
├── data/
│   ├── model/          Poll, PollOption, User, Vote, Participation, enums
│   └── repository/     Auth/Poll/Vote/User repositories, Firestore mappers, NetworkMonitor
├── di/                 AppContainer and ViewModel factory
├── domain/             Validators, ResultsCalculator, PollFilter, AccessCode, PollLinks
├── navigation/         Routes and NavGraph (bottom navigation, deep links)
├── ui/
│   ├── components/     Reusable composables
│   ├── screens/        auth, home, createpoll, polldetail, editpoll, mypolls, profile
│   └── theme/          Colours, typography, shapes (light and dark)
└── utils/              LoadState, time formatting, sharing
app/src/test/           JVM unit tests (ViewModels, domain logic) with fake repositories
app/src/androidTest/    Compose UI tests
firestore.rules         Security rules
firestore-tests/        Security rules tests (Node, Firestore emulator)
```

## Database design

```
users/{uid}                          displayName, email, bio, createdAt
  participations/{pollId}            pollTitle, optionId, optionText, votedAt   (voting history)

polls/{pollId}                       title, description, category, visibility, closed,
                                     options[{id, text}], voteCounts{optionId: n}, totalVotes,
                                     creatorId, creatorName, createdAt, updatedAt, expiresAt
  votes/{uid}                        optionId, votedAt          (document ID = voter, so one per user)
  members/{uid}                      code, joinedAt             (private-poll access)
  secrets/access                     code                       (private poll access code, creator only)
```

The vote counts are denormalised onto the poll document, so a list of polls can show totals without reading every vote.

### What the security rules enforce

- Users can only read and write their own profile and history.
- A poll can only be created by its creator, with zero votes and valid fields. A private poll must be created together with its secret access code.
- A poll can be read if it is public, if the reader created it, or if the reader is a member of a private poll. List queries must filter by public visibility or by the reader's own `creatorId`.
- To join a private poll, the reader must present the matching code. The rules compare the code against the secret, which the client can't read.
- Voting:
  - A vote can only be created for the reader's own user ID, and only while the poll is open.
  - Votes can never be updated or deleted.
  - Counts can only change in the same write that creates a new vote document, and only by +1 on the chosen option.
- Only the creator can edit descriptive fields or close a poll. A closed poll can't be reopened or edited, and only the creator can delete it.

## How authentication and voting work

1. **Authentication.** `FirebaseAuthRepository` wraps email/password sign-up, sign-in and password reset. On sign-up the display name is saved and a `users/{uid}` profile is created. The app observes the auth state: a signed-in user starts on Discover, and if the session ends, every screen returns to the sign-in screen.
2. **Opening a poll.** The detail screen listens to `polls/{id}` and `polls/{id}/votes/{uid}`. If a private poll returns `PERMISSION_DENIED`, the screen asks for the access code. A link with `?code=` unlocks the poll automatically.
3. **Voting.** `FirestoreVoteRepository.castVote` runs a transaction that:
   - reads the poll and the user's vote document;
   - rejects the vote if the user has already voted or the poll is closed or expired;
   - creates the vote, increments `voteCounts.<option>` and `totalVotes`, and writes the participation record.

   If the same user submits two votes at once, Firestore retries the transaction, so the second attempt sees the existing vote. The security rules reject it even if a modified client skips that check.
4. **Results.** Every open detail screen receives the updated counts through its snapshot listener, and `ResultsCalculator` recomputes percentages, the leader and ties.

## Getting started

### Prerequisites

- Android Studio (Ladybug or newer) with JDK 17. The bundled JBR works.
- Android SDK 36.
- Node.js 20+ and JDK 21, only for the security-rules tests and the local emulators.
- [Firebase CLI](https://firebase.google.com/docs/cli) (`npm install -g firebase-tools`), only for deploying rules or running the emulators.

### Firebase setup

The repository includes `app/google-services.json` for the original Firebase project, so the app builds right away. To run against your own project:

1. Create a project in the [Firebase console](https://console.firebase.google.com/).
2. Add an Android app with the package name `com.rachana.pollvoteapp`, download `google-services.json` and put it in `app/` (replacing the existing file). `app/google-services.json.example` shows the expected shape.
3. Under **Authentication → Sign-in method**, enable **Email/Password**.
4. Under **Firestore Database**, create a database in production mode.
5. Deploy the security rules and indexes:
   ```bash
   firebase login
   firebase use --add          # select your project
   firebase deploy --only firestore:rules,firestore:indexes
   ```
6. Optionally, in Google Cloud Console → **APIs & Services → Credentials**, restrict the Android API key to your app's package name and SHA-1.

### Build and run

```bash
./gradlew :app:assembleDebug        # build the debug APK
./gradlew :app:installDebug         # install it on a connected device or emulator
./gradlew :app:assembleRelease      # minified release build (configure your own signing)
```

Or open the project in Android Studio and run the `app` configuration.

### Run against the local Firebase emulators

You can develop without touching a real project:

```bash
firebase emulators:start --only auth,firestore      # Auth on :9099, Firestore on :8181
./gradlew :app:installDebug -Ppollvote.useEmulators=true
```

The Android emulator reaches your machine at `10.0.2.2`. For a physical device, pass `-Ppollvote.emulatorHost=<your LAN IP>`. Release builds always use the real project.

## Testing

| Suite | Command | What it covers |
|---|---|---|
| Unit tests (114) | `./gradlew :app:testDebugUnitTest` | ViewModels for every screen, auth flows, input validation, poll creation, voting and duplicate-vote handling, expiry, percentage and tie calculations, filtering, links, offline guard |
| Security rules (38) | `cd firestore-tests && npm install && npm test` | Duplicate and tampered votes, voting on closed or expired polls, private-poll access with right and wrong codes, owner-only edits, close and delete |
| UI tests (6) | `./gradlew :app:connectedDebugAndroidTest` (needs a device or emulator) | Poll card, results (leader, tie, zero votes), join dialog, create-poll validation flow |

CI runs the unit tests, the debug build and the rules tests on every push and pull request.

## Known limitations and future improvements

- **Vote cleanup:** deleting a poll leaves its `votes` subcollection behind. A Cloud Function could delete it recursively.
- **Creator names:** `creatorName` is copied onto each poll, so renaming yourself doesn't update older polls.
- **Deep links while signed out:** a link opened while signed out is not resumed after sign-in.
- **Joined private polls:** private polls you have joined but not voted on aren't listed anywhere yet.
- **Ideas:** push notifications when a poll closes, multiple-choice and ranked polls, comments, Google sign-in, App Check, and Android App Links (https) in place of the custom URI scheme.

## License

This is a portfolio project. No license is granted for reuse unless one is added.
