# PollVoteApp – Project Progress

Tracks the development phases for completing PollVoteApp. Each phase is committed and pushed separately.

## Starting point (before this plan)
- [x] Compose + Material 3 project, Firebase Auth/Firestore dependencies, `google-services.json`
- [x] Initial models (`User`, `Poll`, `Vote`, `PollWithResults`) and repositories
- [x] Login screen UI; ViewModels for login, register, home, create poll, poll detail (no UI)

## Phase 1 – Project setup and architecture
- [x] Upgrade dependencies (Compose BOM, lifecycle, navigation, coroutines, compileSdk/targetSdk 36)
- [x] Replace deprecated `firebase-*-ktx` artifacts with the main Firebase modules
- [x] Remove dead config (`composeOptions`), unused Coil dependency, deprecated status-bar colouring
- [x] Manual dependency injection (`AppContainer`) with constructor-injected repositories and ViewModels
- [x] Navigation host with auth-aware start destination; edge-to-edge activity
- [x] Debug build passes

## Phase 2 – User authentication
- [x] Registration screen (display name, email, password + confirmation); creates `users/{uid}` profile
- [x] Login with field-level validation and friendly Firebase error messages (`ErrorMapper`)
- [x] Forgot password screen (Firebase reset email)
- [x] Persistent session (auth-aware start destination) and logout; auth-state observer returns to login when the session ends
- [x] Reusable form components (`AppTextField`, `PasswordField`, `LoadingButton`, `AuthLayout`)
- [x] Unit tests: `AuthValidatorTest`, `AuthViewModelsTest` (15 tests passing)

## Phase 3 – Database and data models
- [x] `User`, `Poll`, `PollOption`, `Vote`, `Participation` models with `PollStatus` / `PollCategory` / `PollVisibility`
- [x] Firestore repositories behind interfaces (`PollRepository`, `VoteRepository`, `UserRepository`) with real-time `Flow`s that remove their listeners on cancellation
- [x] Atomic vote transaction (vote doc keyed by user ID + counter increments + participation record)
- [x] Private polls: creator-only access code in `polls/{id}/secrets/access`, membership checked by rules
- [x] `firestore.rules`, `firestore.indexes.json`, `firebase.json`
- [x] Server timestamps and user-facing error mapping (including errors raised inside transactions)
- [x] Security rules tests on the Firestore emulator (`firestore-tests/`, 38 passing)
- [x] Unit tests: `PollModelTest`, `AccessCodeTest`

## Phase 4 – Home screen and poll discovery
- [x] Real-time public poll feed (`HomeViewModel` combines the Firestore stream, filters and a clock)
- [x] Active / Closed / All tabs, category chips, multi-term search (title, description, creator, options)
- [x] Expiry labels refresh automatically; expired polls move to "Closed" without reloading
- [x] Loading, empty ("no polls yet" vs. "no matches"), and error-with-retry states
- [x] Reusable `PollCard`, status/category pills, `LoadingState` / `MessageState` / `ErrorState`
- [x] Unit tests: `PollFilterTest`, `TimeFormatTest`, `HomeViewModelTest`

## Phase 5 – Poll creation
- [x] Create poll screen: question, optional description, category chips, 2–10 dynamic options, end date/time picker, public/private visibility
- [x] `PollValidator` (lengths, duplicates, minimum options, expiry ≥ 5 min ahead) mirrored by the security rules
- [x] Private polls are saved with a creator-only access code; rules deny reads to non-members (enforced server-side, not just hidden)
- [x] Reusable `ExpiryPicker` (Material date + time pickers) and `CategoryPicker`
- [x] Unit tests: `PollValidatorTest`, `DateTimeMathTest`, `CreatePollViewModelTest`

## Phase 6 – Voting
- [x] Poll detail screen: header, status banners, selectable option cards, submit button with loading state
- [x] One vote per user per poll: vote document keyed by user ID inside a Firestore transaction; rules forbid update/delete
- [x] Concurrent duplicate submissions: only one commit can succeed (verified on the emulator)
- [x] Closed/expired polls rejected by the UI, the transaction, and the security rules
- [x] Private polls: access-code prompt on permission denial; invite-link codes are applied automatically
- [x] Success / error feedback via snackbars; deleted polls show "not found"
- [x] Unit tests: `PollDetailViewModelTest` (voting, duplicates, expiry, private access, retries)

## Phase 7 – Real-time results
- [x] `ResultsCalculator`: totals from per-option counts, nearest-percent rounding (equal votes → equal percentages), leader and tie detection
- [x] Animated result bars that grow on first display and glide on live updates; leading/tied/winner labels; "your vote" marker
- [x] Zero-vote state, "Live" indicator for open polls, "Final results" for ended ones
- [x] Live updates via Firestore snapshot listeners; collected with `collectAsStateWithLifecycle` + `WhileSubscribed(5s)` so listeners stop when the screen is not visible
- [x] Accessible results: each bar is announced as one sentence (option, percent, votes, status)
- [x] Unit tests: `ResultsCalculatorTest`

## Phase 8 – Poll management
- [x] My Polls tab with Active / Expired / Closed / All tabs and counts (public and private polls)
- [x] Bottom navigation shell (Discover, My polls); each tab keeps its state
- [x] Edit poll (question, description, category, end time); options locked so existing votes stay valid
- [x] Close (final, with confirmation) and delete (with confirmation) from the poll screen's creator menu
- [x] Share via Android share sheet: `pollvote://poll/{id}` links, plus access code for private polls (creator only)
- [x] Deep links open polls directly; "Join with link" dialog accepts a pasted link or whole share message
- [x] Ownership enforced in the ViewModels and, authoritatively, by the security rules
- [x] Unit tests: `MyPollsViewModelTest`, `EditPollViewModelTest`, `PollLinksTest`, management cases in `PollDetailViewModelTest`

## Phase 9 – Profile and voting history
- [x] Profile tab: avatar initials, name, email, bio; edit dialog for name and bio (validated, mirrored in rules)
- [x] Statistics: polls created, votes cast, votes received
- [x] Recent created polls (with "See all" → My polls) and full voting history, both live
- [x] Settings: light / dark / system theme stored on the device (`SettingsRepository`)
- [x] Sign out with confirmation (moved here from the Discover toolbar)
- [x] Profiles created for older accounts that are missing a `users/{uid}` document
- [x] Unit tests: `ProfileViewModelTest`

## Phase 10 – UI/UX polish
- [x] Custom Material 3 palette (teal brand + amber accent) with full light and dark schemes, including surface-container tones
- [x] Typography (heavier titles), rounded shape scale, consistent cards, pills and spacing
- [x] Bottom navigation, subtle slide/fade screen transitions, snackbars, confirmation dialogs
- [x] In-app theme switch keeps system-bar icons readable; dark window background avoids a white flash on launch
- [x] App renamed "PollVote"; new adaptive launcher icon (plus legacy bitmaps) and brand mark on auth screens
- [x] Responsive: content capped at readable widths on tablets; accessible touch targets and result-bar descriptions
- [x] Fixed result-bar percentage alignment; clearer access-code error message
- [x] Verified on an Android 14 emulator against the Firebase emulators (register, create, vote, private access, deep links, edit/close/delete, dark mode)

## Phase 11 – Testing, security, optimisation
- [x] ViewModel and business-logic unit tests: 114 JVM tests covering validation, auth flows, poll creation, voting, duplicate votes, expiry, percentages, filters, links, profile, and the offline guard
- [x] Firestore security rules tests: 38 tests run against the emulator (`firestore-tests/`), covering vote tampering, duplicate votes, closed and expired polls, private-poll access, and owner-only management
- [x] Instrumented Compose UI tests: 6 tests on an API 34 emulator (poll card, results leader/tie/zero votes, join dialog, create-poll validation)
- [x] Offline handling: `NetworkMonitor` blocks writes with a clear message while offline; an app-wide offline banner is shown; Firestore keeps cached reads available
- [x] Coroutine/lifecycle review: listeners are tied to `WhileSubscribed`, so there are no leaking collectors in ViewModels
- [x] Lint pass (no errors; Compose state and KTX hints fixed); dead code removed
- [x] Release build uses R8 minification and resource shrinking (2.9 MB APK); smoke-tested on the emulator
- [x] Git history scanned for secrets: no keystores, service accounts or `.env` files (`google-services.json` contains only the public Firebase client config)

## Phase 12 – Documentation and CI
- [x] README with features, architecture, database design, rules summary, setup, emulator workflow, testing and real screenshots (`docs/screenshots/`)
- [x] `.gitignore` covers build output, local properties, Kotlin caches, node_modules and emulator logs
- [x] `app/google-services.json.example` placeholder config for people using their own Firebase project
- [x] GitHub Actions workflow (`.github/workflows/ci.yml`): debug build + unit tests, plus security rules tests on the Firestore emulator
- [x] Final end-to-end review

## Manual steps for the project owner
- Deploy the rules to the real project: `firebase deploy --only firestore:rules,firestore:indexes`
- Make sure Email/Password sign-in is enabled in the Firebase console
- Optionally restrict the Android API key to the app's package name and SHA-1
