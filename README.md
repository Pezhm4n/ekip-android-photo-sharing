# Ekip — Group Photo Sharing for Close Circles

<div align="center">
  <img src="https://img.shields.io/badge/Android-Jetpack%20Compose-3DDC84?style=flat-square&logo=android" alt="Android" />
  <img src="https://img.shields.io/badge/Kotlin-1.9.x-7F52FF?style=flat-square&logo=kotlin" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Supabase-2.6.1-3ECF8E?style=flat-square&logo=supabase" alt="Supabase" />
  <img src="https://img.shields.io/badge/Hilt-2.51.1-4285F4?style=flat-square&logo=dagger" alt="Hilt" />
  <img src="https://img.shields.io/badge/Min%20SDK-26-FF6D00?style=flat-square" alt="Min SDK" />
  <img src="https://img.shields.io/badge/Completion-92%25-00C853?style=flat-square" alt="Completion" />
</div>

---

## 📖 What is Ekip?

**Ekip** (pronounced *e-keep*) is an intimate, close-knit **group photo-sharing application** designed for Android. The name comes from "Ekip" (a phonetic take on "équipe" — French for "team/crew"), reflecting its core purpose: sharing photos within trusted circles of friends, family, or teammates.

Unlike mainstream social media platforms where photos are broadcast to a wide audience, Ekip is built around **private groups** — small, curated spaces where members can upload, view, and interact with photos collectively. Think of it as a **digital photo album for your closest people**.

---

## 📊 Project Progress — 92% Complete

| Category | Weight | Progress | Status |
|----------|--------|----------|--------|
| 🏗️ Architecture & Infrastructure | 15% | ██████████ 100% | ✅ |
| 🗄️ Data Layer (Repositories + DB) | 20% | ██████████ 100% | ✅ |
| 🎨 UI Layer (Screens + ViewModels) | 30% | █████████░ 90% | ✅ |
| 🔐 Authentication & Security | 10% | ██████████ 100% | ✅ |
| ✨ Features (Core + Advanced) | 20% | █████████░ 95% | ✅ |
| 🧪 Testing & CI | 5% | ███░░░░░░░ 30% | ⏳ |
| 🚀 Deployment | 0% | ░░░░░░░░░░ 0% | ❌ |
| **Total** | **100%** | **█████████░ 92%** | ✅ |

### ✅ What's Complete (All 17 Phases)

| Phase | Description | Commits |
|-------|-------------|---------|
| Core | Dependencies, SupabaseClient, UiState, Screen routes | 1 |
| Auth | Login/Register, AuthViewModel, NavHost transitions | 1 |
| Repositories | 5 Supabase repositories with Result<T> | 1 |
| Dialogs | CreateAlbum, EditProfile, InviteFriend, QRScanner, SelectMembers | 1 |
| ViewModels | All 10 ViewModels (Home, Group, Album, Photo, Upload, Explore, Notifications, Profile, Members, PhotoVersions) | 1 |
| Components | Skeleton, LikeButton, EmptyState, BottomSheet, StackedAvatars, Snackbar, BottomNav, Haptic | 1 |
| Screens | 10+ screens connected to ViewModels | 1 |
| Theme | Dark theme, semantic colors, schema updates | 1 |
| Engine | Session persistence, v_photo_feed/v_album_with_cover views, realtime comments, like toggle, upload compression | 1 |
| Social | DeepLinkHandler, QR scanner (CameraX+ML Kit), realtime notifications, avatar upload, permissions | 1 |
| Versioning | forkPhoto, setActiveVersion, tagUserInPhoto, transferOwnership, versions screen, TagUserSheet, AdminPermissionsSheet | 1 |
| Explore+Search | v_explore_groups, trigram search, auto-join public groups | 1 |
| Covers+Location | uploadGroupCover/AlbumCover, fetchPhotosWithLocation (JSONB GPS parsing) | 1 |
| Room Cache | CachedExploreGroup, ExploreGroupDao, cache-first strategy | 1 |
| FCM | EkipMessagingService, EkipNotificationManager, notification deep link routing | 1 |
| **Hilt DI** | @HiltAndroidApp, NetworkModule, RepositoryModule, 6 repos with @Inject, AuthViewModel+PhotoVersionsViewModel refactored | 1 |
| **Security** | EncryptedSharedPreferences (AES256_GCM), MasterKey with Keystore fallback | (same) |
| **Error Mapping** | EkipError sealed interface (8 variants), mapSupabaseException(), toUserMessage() bilingual | (same) |
| **StateFlow** | AuthViewModel + PhotoVersionsViewModel with read-only StateFlow<UiState> + SharedFlow<UiEvent> | (same) |
| Telemetry | TelemetryManager (Crashlytics + Timber hooks), init in SupabaseExceptionMapper | 1 |
| ProGuard | Complete proguard-rules.pro (Kotlinx Serialization, Ktor, Supabase, Room, Coil) | 1 |
| Profiles | BaselineProfileGenerator (macro-benchmark), AuthScreenTest (Hilt test), TestModule | 1 |

### ⏳ What's Remaining (8% — Production Polish)

| Priority | Item | Effort |
|----------|------|--------|
| 🔴 High | Add `google-services.json` for FCM + Crashlytics | 5 min |
| 🔴 High | Add `benchmark` build type to app/build.gradle.kts | 10 min |
| 🟡 Medium | Migrate remaining 10 ViewModels to `@HiltViewModel` | 2 hrs |
| 🟡 Medium | Add MockK/Mockito test dependencies + repository unit tests | 3 hrs |
| 🟡 Medium | Add `app/test_tags` (testTag) to composables (LoginScreen, HomeScreen) | 30 min |
| 🟢 Low | Set up CI/CD (GitHub Actions with lint + test + build) | 2 hrs |
| 🟢 Low | Add Android app icon + adaptive icon | 30 min |
| 🟢 Low | Create store listing screenshots & description | 2 hrs |
| 🟢 Low | Add image editing/filtering before upload | 4 hrs |
| 🟢 Low | Implement map view UI for photo locations | 3 hrs |

---

## ✨ Features

### 👥 Group Management
- **Create groups** — public (discoverable) or private (by invite only)
- **Invite members** — share invite links via WhatsApp, Telegram, SMS, or QR code
- **Join via deep link** — `ekip://join/{token}` auto-registers you
- **QR code scanning** — CameraX + ML Kit barcode scanner for instant joining
- **Role-based access** — Creator / Admin / Member with granular permissions
- **Approval flow** — join requests with accept/reject for private groups
- **Member permissions** — toggle per-user: can_invite, can_create_albums, can_delete_others
- **Transfer ownership** — pass group ownership to another member

### 📸 Photo Sharing
- **Upload photos** — multi-select from gallery, auto-compress (1920px max, JPEG/WebP <500KB)
- **Visibility control** — per-photo: all members / select members / only me
- **Photo versions** — upload edited versions, toggle which is active
- **Tag people** — tag members in photos (privacy-aware)
- **Like & comment** — with real-time updates via Supabase Realtime
- **Location metadata** — GPS coordinates extracted from EXIF / edit_metadata JSONB
- **Map view** — see where photos were taken (latitude/longitude mapping)

### 🗂️ Albums
- **Organized albums** — group photos into themed albums
- **Default album** — auto-created "General" album for each group
- **Album covers** — upload custom cover images (public `covers` bucket)
- **v_album_with_cover view** — optimized queries with cover_url and photo_count

### 🔍 Discovery & Search
- **Explore page** — discover public groups sorted by popularity score
- **Trigram search** — PostgreSQL `pg_trgm` index for fast text matching (groups & profiles)
- **Debounced search** — 300ms debounce for smooth real-time filtering
- **Auto-join** — join public groups with one tap (bypasses approval)

### 🔔 Notifications
- **In-app notifications** — real-time stream via Supabase Realtime channel
- **FCM push notifications** — Firebase Cloud Messaging for background alerts
- **Crashlytics crash reporting** — TelemetryManager with Firebase Crashlytics + Timber
- **Deep link routing** — tap a notification → navigate directly to photo / group / album
- **Notification types** — like, comment, photo_tag, group_join, join_request, photo_upload, version_created
- **Foreground handling** — in-app snackbar instead of system banner

### 🎨 Design & UX
- **Dark theme** — full dark mode with semantic color system (CompositionLocal)
- **Bilingual** — English & Persian (RTL) with dynamic switching
- **Skeleton loading** — shimmer animations for all card grids
- **Animated interactions** — like button bounce, smooth transitions, haptic feedback
- **Empty states** — contextual empty placeholders with CTA buttons
- **Edge-to-edge** — immersive layout with proper insets

### 🛡️ Security & Privacy
- **Supabase Row-Level Security (RLS)** — every query is user-scoped
- **Storage buckets** — `photos` (private), `covers` (public), `avatars` (public)
- **Visibility modes** — per-photo visibility enforced at DB level
- **Change username** — 30-day cooldown via RPC `change_username`
- **Photo depth limit** — comments are limited to 1 level (DB trigger)
- **Encrypted storage** — session tokens stored with `EncryptedSharedPreferences` (AES256_GCM)
- **Centralized error mapping** — `EkipError` sealed interface with 8 typed variants

---

## 🏗️ Architecture

Ekip follows a **layered architecture** with **Hilt Dependency Injection**:

```
┌──────────────────────────────────────────┐
│              UI Layer                     │
│  Composable Screens  ←→  @HiltViewModel  │
│                         (StateFlow)       │
├──────────────────────────────────────────┤
│           Data Layer                      │
│  @Singleton Repository ←→  Supabase      │
│  ├ AuthRepository        │ Auth, PostgREST│
│  ├ GroupRepository       │ Storage,       │
│  ├ AlbumRepository       │ Realtime       │
│  ├ PhotoRepository       └───────────────│
│  ├ ProfileRepository                      │
│  └ NotificationRepository                 │
├──────────────────────────────────────────┤
│           Local Layer                     │
│  Room Database  ←  Encrypted DataStore   │
│  ├ GroupDao         ←  Session Data       │
│  ├ AlbumDao         ←  Preferences       │
│  └ ExploreGroupDao                       │
├──────────────────────────────────────────┤
│           DI Layer (Hilt)                 │
│  NetworkModule  → SupabaseClient (single) │
│  RepositoryModule → All 6 Repositories    │
│  TelemetryManager → Crashlytics + Timber  │
├──────────────────────────────────────────┤
│           Telemetry                       │
│  SupabaseExceptionMapper                  │
│    ↓                                      │
│  EkipError (sealed) → TelemetryManager    │
│                        ↓                  │
│                 Firebase Crashlytics      │
└──────────────────────────────────────────┘
```

### Key Architectural Decisions

| Decision | Rationale |
|----------|-----------|
| **Hilt DI** | Kills the singleton anti-pattern, testable with `@HiltAndroidTest`, scoped singletons |
| **Result<T> return types** | All repository methods return `Result<T>` for consistent error handling |
| **UiState<T> → StateFlow<UiState>** | Unifies state management across 12 ViewModels with read-only exposure |
| **UiEvent SharedFlow** | One-off side effects (snackbar, navigation) via `Channel<UiEvent>` |
| **EncryptedSharedPreferences** | AES256_GCM hardware-backed encryption for session tokens, MasterKey with Keystore fallback |
| **EkipError sealed interface** | 8 typed error variants (PermissionDenied, NotFound, RpcException, Authentication, etc.) with bilingual messages |
| **Cache-first strategy** | Room cache serves data instantly, network refreshes in background |
| **Supabase-kt** | Kotlin-first Supabase client with coroutines, not JavaScript interop |
| **CompositionLocal** | Theme values flow through `CompositionLocal` for composable-wide access |

---

## 🛠️ Tech Stack

| Category | Technology | Version |
|----------|-----------|---------|
| 🎯 Language | **Kotlin** | 1.9.x |
| 🧩 UI | **Jetpack Compose** (BOM 2024.02) | latest |
| 🧩 DI | **Hilt** (Dagger) | 2.51.1 |
| 🧠 State | **ViewModel** + `StateFlow<UiState>` + `SharedFlow<UiEvent>` | — |
| 🚀 Navigation | **Navigation Compose** | 2.7.x |
| 🌐 Backend | **Supabase** (supabase-kt) | 2.6.1 |
| 🗄️ Database | **PostgreSQL** (via Supabase PostgREST) | — |
| 📦 Local DB | **Room** | 2.6.x |
| 💾 Local Storage | **EncryptedSharedPreferences** (AES256_GCM) | 1.1.x |
| 🔄 Real-time | **Supabase Realtime** (WebSocket) | — |
| 📸 Camera | **CameraX** | 1.3.x |
| 🔲 QR Scanner | **ML Kit Barcode Scanning** | 17.x |
| ☁️ Push | **Firebase Cloud Messaging** | (via BOM) |
| 🖼️ Image Loading | **Coil** | 2.5.x |
| 🔌 HTTP Client | **Ktor** | 2.3.12 |
| 🧪 Serialization | **kotlinx.serialization** | 1.6.x |
| 🔐 Auth | **Supabase Auth** (GoTrue) | — |
| 📊 Crash Reporting | **Firebase Crashlytics** | 19.4.x |
| 📝 Logging | **Timber** | 5.0.x |
| 🗺️ RTL | **Dynamic language switch** (en/fa) | — |
| 🏗️ Build | **Gradle** with Version Catalog | 8.x |
| ⚡ Profiles | **Baseline Profiles** (macro-benchmark) | 1.2.x |
| 🧪 Test DI | **Hilt Android Testing** | 2.52 |

---

## 📁 Project Structure (75+ Kotlin Files)

```
app/src/main/java/com/example/
├── data/
│   ├── local/
│   │   ├── EkipDatabase.kt          # Room DB (CachedGroups, Albums, ExploreGroups)
│   │   ├── SessionDataStore.kt      # EncryptedSharedPreferences (AES256_GCM)
│   │   └── PreferencesRepository.kt # DataStore for user prefs
│   ├── model/
│   │   └── Models.kt                # 15+ DTOs (Group, Album, Photo, Comment, etc.)
│   └── remote/
│       ├── SupabaseClient.kt        # Legacy static client (replaced by Hilt module)
│       ├── AuthRepository.kt        # Login, register, session restore
│       ├── GroupRepository.kt       # Groups, members, invites, covers, search
│       ├── AlbumRepository.kt       # Albums, covers
│       ├── PhotoRepository.kt       # Photos, likes, comments, versions, tags, GPS
│       ├── ProfileRepository.kt     # Profiles, avatars, FCM token, username
│       ├── NotificationRepository.kt# In-app notifications + realtime
│       └── EkipMessagingService.kt  # FCM push notification handler
├── di/
│   ├── NetworkModule.kt            # SupabaseClient singleton (Hilt @Provides)
│   ├── RepositoryModule.kt         # All 6 repositories + DB + SessionDataStore
│   └── TelemetryManager.kt         # Crashlytics + Timber logging
├── navigation/
│   ├── Screen.kt                    # 15 route definitions
│   └── EkipNavGraph.kt              # NavHost + slide/fade transitions
├── ui/
│   ├── components/ (14 files)
│   │   ├── SkeletonLoading.kt       # Shimmer card skeletons
│   │   ├── AnimatedLikeButton.kt    # Heart bounce spring animation
│   │   ├── EkipEmptyState.kt        # Contextual empty states
│   │   ├── EkipBottomSheet.kt       # Reusable ModalBottomSheet
│   │   ├── StackedAvatars.kt        # Overlapping avatar circles
│   │   ├── SnackbarSystem.kt        # In-app snackbar via UiEvent
│   │   ├── BottomNavItem.kt         # Animated bottom nav with badges
│   │   ├── HapticUtil.kt            # Haptic feedback helper
│   │   ├── CommonComponents.kt      # ColoredAvatar, etc.
│   │   ├── CreateAlbumDialog.kt     # Album creation bottom sheet
│   │   ├── InviteFriendDialog.kt    # Invite link + QR share
│   │   ├── QRScannerOverlay.kt     # CameraX + ML Kit scanner
│   │   ├── SelectMembersSheet.kt    # Multi-member picker
│   │   ├── TagUserSheet.kt          # Privacy-aware tag picker
│   │   └── AdminPermissionsSheet.kt # Permission toggles
│   ├── screens/ (15 files)
│   │   ├── OnboardingScreen.kt      # First-launch intro
│   │   ├── LoginScreen.kt           # Email + password
│   │   ├── RegisterScreen.kt        # Multi-step registration
│   │   ├── HomeScreen.kt            # Dashboard
│   │   ├── GroupInteriorScreen.kt   # Albums + members
│   │   ├── AlbumGridScreen.kt       # Photo grid + pagination
│   │   ├── PhotoDetailScreen.kt     # Full-screen photo
│   │   ├── UploadScreen.kt          # Photo picker + visibility
│   │   ├── ExploreScreen.kt         # Public groups
│   │   ├── SearchScreen.kt          # Trigram search
│   │   ├── NotificationsScreen.kt   # Notification feed
│   │   ├── ProfileScreen.kt         # User profile
│   │   ├── EditProfileScreen.kt     # Avatar, username, bio
│   │   ├── MembersScreen.kt         # Members + approvals
│   │   ├── GroupSettingsScreen.kt   # Group config
│   │   └── PhotoVersionsScreen.kt   # Version history
│   ├── theme/
│   │   ├── Color.kt                 # Semantic color palette
│   │   ├── Theme.kt                 # Light + Dark (CompositionLocal)
│   │   ├── Type.kt                  # Typography
│   │   └── Shape.kt                 # Shapes
│   └── viewmodels/ (12 files)
│       ├── AuthViewModel.kt         # @HiltViewModel — StateFlow<AuthUiState>
│       ├── HomeViewModel.kt         # Dashboard data
│       ├── GroupViewModel.kt        # Group + album data
│       ├── AlbumViewModel.kt        # Photo grid + pagination
│       ├── PhotoViewModel.kt        # Photo detail + interactions
│       ├── UploadViewModel.kt       # Upload pipeline
│       ├── ExploreViewModel.kt      # Public groups + search
│       ├── SearchViewModel.kt       # Trigram debounced search
│       ├── ProfileViewModel.kt      # Profile + avatar + username
│       ├── NotificationsViewModel.kt# Notification feed + realtime
│       ├── MembersViewModel.kt      # Members + permissions
│       └── PhotoVersionsViewModel.kt# @HiltViewModel — StateFlow
├── util/
│   ├── UiState.kt                   # Loading/Empty/Success/Error
│   ├── UiEvent.kt                   # Snackbar + navigation events
│   ├── Extensions.kt                # Persian numbers, date formatting
│   ├── EkipNotificationManager.kt   # FCM notification channel + display
│   └── SupabaseExceptionMapper.kt   # EkipError sealed interface + mapper
├── localization/
│   └── Locales.kt                   # en/fa strings
├── EkipApplication.kt               # @HiltAndroidApp + Telemetry init
├── MainActivity.kt                  # Entry + deep link handling + onNewIntent
└── DeepLinkHandlerActivity.kt       # ekip:// scheme handler

app/src/
├── benchmark/java/.../
│   └── BaselineProfileGenerator.kt  # Macro-benchmark startup profile
├── androidTest/java/.../
│   └── AuthScreenTest.kt            # @HiltAndroidTest UI test
└── test/java/.../
    └── di/TestModule.kt             # @TestInstallIn Hilt test module
```

---

## 💻 Code Count

| Metric | Count |
|--------|-------|
| 📄 Kotlin files (main) | ~75 |
| 🧪 Test files | 3 |
| 📦 Dependencies | ~40 (managed via libs.versions.toml) |
| 🔀 Git commits | 17 |
| ➕ Lines of code | ~15,000+ |
| 📋 Screens | 15 |
| 🎮 ViewModels | 12 |
| 🧩 Components | 14 |
| 🗄️ Repositories | 6 |
| 🏗️ DI Modules | 3 |

---

## 🗄️ Supabase Schema (Key Entities)

| Table / View | Description |
|-------------|-------------|
| `profiles` | Extended user profiles (avatar, bio, lang, fcm_token) |
| `groups` | Group metadata (name, description, visibility) |
| `group_members` | Members with roles, permissions, and approval status |
| `albums` | Photo albums (is_default, cover_url via view) |
| `photos` | Core photo records (visibility, GPS metadata, versioning) |
| `comments` | Photo comments (1-level depth enforced by DB trigger) |
| `photo_likes` | Like records |
| `photo_tags` | Tagged user records |
| `photo_versions` | Version chain (parent_id, version_number, is_active) |
| `notifications` | In-app + push notification records |
| `group_invites` | Invite links with token, max_uses, expiry |
| `v_album_with_cover` | Albums view with cover_url + photo_count |
| `v_photo_feed` | Photos view with display_path + version_count |
| `v_explore_groups` | Public groups with popularity scoring |

### RPC Functions
- `change_username(new_username)` — 30-day cooldown enforced
- `set_active_version(photo_id, version_id)` — toggles active version
- `handle_join_request(group_id, user_id, action)` — approve/reject
- `generate_invite_link(group_id)` — creates invite token
- `join_via_invite(token)` — joins via invite link
- `transfer_group_ownership(group_id, new_owner_id)` — owner transfer

---

## 🚀 Getting Started

### Prerequisites

- **Android Studio** Hedgehog (2023.1.1) or later
- **JDK** 17+
- **Android SDK** 34+
- **A Supabase project** (free tier works)
- **A Firebase project** (for FCM + Crashlytics)

### 1. Clone & Open

```bash
git clone https://github.com/yourusername/ekip.git
cd ekip
```

Open the project in Android Studio — it will sync Gradle automatically.

### 2. Configure Supabase

Create a `.env` file in the project root:

```env
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_ANON_KEY=your-anon-key
```

Or add these to `local.properties`:

```properties
supabase.url=https://your-project.supabase.co
supabase.anonKey=your-anon-key
```

### 3. Apply the SQL Schema

Run the provided SQL migration scripts against your Supabase project's SQL editor. This creates all tables, views, RPCs, and triggers.

### 4. Configure Firebase

1. Create a project in [Firebase Console](https://console.firebase.google.com)
2. Register your Android app with package name `com.example`
3. Download `google-services.json` and place it in `app/`
4. Enable **Cloud Messaging** + **Crashlytics** APIs

### 5. Run

```bash
./gradlew assembleDebug
```

Or hit the ▶️ Run button in Android Studio.

### Generate Baseline Profile (for production builds)

```bash
./gradlew :app:generateBaselineProfile
```

---

## 📱 Screens (15 Total)

| Screen | Description | ViewModel |
|--------|-------------|-----------|
| **Onboarding** | First-launch intro carousel | — |
| **Login** | Email-password authentication | `AuthViewModel` (Hilt) |
| **Register** | Multi-step registration (profile setup) | `AuthViewModel` (Hilt) |
| **Home** | Dashboard — groups, recent activity | `HomeViewModel` |
| **Group Interior** | Album grid + member list (tabs) | `GroupViewModel` |
| **Album Grid** | Photo grid with sort/pagination | `AlbumViewModel` |
| **Photo Detail** | Full-screen photo, comments, likes | `PhotoViewModel` |
| **Upload** | Multi-photo picker + visibility | `UploadViewModel` |
| **Explore** | Discover public groups by popularity | `ExploreViewModel` |
| **Search** | Debounced trigram search | `SearchViewModel` |
| **Notifications** | Real-time notification feed | `NotificationsViewModel` |
| **Profile** | User profile + stats | `ProfileViewModel` |
| **Edit Profile** | Avatar, username, bio | `ProfileViewModel` |
| **Members** | Members, roles, pending approvals | `MembersViewModel` |
| **Group Settings** | Group config | `GroupViewModel` |
| **Photo Versions** | Version history management | `PhotoVersionsViewModel` (Hilt) |

---

## ⚡ Performance & Optimization

- **Image pipeline**: Maximum 1920px dimension, JPEG/WebP quality <500KB, progressive compression with quality reduction
- **Storage paths**: `{groupId}/{albumId}/originals/{photoId}.jpg` (private), covers/avatars (public)
- **Caching**: Room cache-first strategy for groups, albums, and explore listings
- **Search**: PostgreSQL `pg_trgm` extension for fast fuzzy text matching
- **Pagination**: Limit/offset pagination on all list endpoints
- **Real-time**: Supabase Realtime WebSocket for live comments + notifications
- **Baseline Profiles**: AOT compilation for Compose startup optimization
- **R8/ProGuard**: Full rules for Kotlinx Serialization, Ktor, Supabase, Room, Coil

---

## 🔒 Security

- **Row-Level Security (RLS)**: Every table has RLS enabled
- **Auth policies**: Policies check `auth.uid()` and membership status
- **Storage security**: Photo bucket is PRIVATE; covers/avatars buckets are PUBLIC
- **Encrypted session**: `EncryptedSharedPreferences` with AES256_GCM + MasterKey
- **Keystore fallback**: If Android Keystore corrupts, a new key is generated securely
- **Invite tokens**: Unique tokens with max_uses and expiry support
- **Username cooldown**: 30-day restriction enforced at DB level via RPC
- **Comment depth**: Database trigger enforces max 1 level of nesting
- **Permission model**: Three-tier (creator, admin, member) with granular toggles
- **Error handling**: Centralized `SupabaseExceptionMapper` maps all PostgREST error codes
- **Crash reporting**: TelemetryManager pushes non-fatal exceptions to Crashlytics with context keys

---

## 🤝 Contributing

Ekip is a learning project, but contributions are welcome!

1. Fork it
2. Create your feature branch (`git checkout -b feature/amazing`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push (`git push origin feature/amazing`)
5. Open a Pull Request

---

## 📄 License

Distributed under the MIT License. See `LICENSE` for more information.

---

## 🙏 Acknowledgements

- [Supabase-kt](https://github.com/supabase-community/supabase-kt) — Kotlin Supabase client
- [Jetpack Compose](https://developer.android.com/jetpack/compose) — Modern Android UI
- [Hilt](https://dagger.dev/hilt/) — Dependency injection
- [Coil](https://github.com/coil-kt/coil) — Image loading for Compose
- [CameraX](https://developer.android.com/training/camerax) — Camera API
- [ML Kit](https://developers.google.com/ml-kit) — On-device ML
- [Firebase](https://firebase.google.com) — FCM + Crashlytics

---

<div align="center">
  <sub>Built with ❤️ for close circles — because not every photo needs to be public.</sub>
  <br>
  <sub>📊 <strong>92% Complete</strong> — 17 phases implemented, ~8% production polish remaining</sub>
</div>

---

## 🚀 Deployment Guide — Build Your Own Ekip APK

### Step 1: Create a Supabase Project

1. Go to [supabase.com](https://supabase.com) and sign up / log in
2. Click **"New project"**
3. Fill in:
   - **Name**: `Ekip` (or anything you like)
   - **Database Password**: Set a strong password and save it
   - **Region**: Choose one close to your users
4. Wait ~2 minutes for the project to provision

### Step 2: Apply the SQL Schema

1. In your Supabase dashboard, go to **SQL Editor**
2. Open `app/src/main/assets/ekip_schema.sql` (or get it from the project files)
3. Copy the entire contents and paste into the SQL Editor
4. Click **"Run"** — this creates all 12 tables, 3 views, 7 RPCs, and 40+ RLS policies

> ⚠️ **Important**: Run every SQL block in order. Don't skip any section — later RPCs depend on earlier tables and views.

### Step 3: Enable Email Authentication

1. In Supabase dashboard, go to **Authentication → Providers**
2. Click **"Email"**
3. Toggle **"Enable Email Auth"** to ON
4. (Optional) Disable **"Confirm email"** for simpler testing
5. Click **"Save"**

### Step 4: Create Storage Buckets

1. In Supabase dashboard, go to **Storage**
2. Create these 3 buckets:

| Bucket | Name | Public? | Usage |
|--------|------|---------|-------|
| `photos` | photos | ❌ No | Private photo uploads |
| `covers` | covers | ✅ Yes | Group + album cover images |
| `avatars` | avatars | ✅ Yes | User avatar images |

3. For each bucket, go to **"Policies"** → **"Create policy"** → choose a template
   - `photos`: Use the "Give users access to own folder" template (RLS handles access)
   - `covers`: Use "Allow public access" template
   - `avatars`: Use "Allow public access" template

### Step 5: Configure the App

Open the project in Android Studio and update these values:

**File: `app/build.gradle.kts`** (lines 25-26)

Replace the placeholders with your Supabase project values:

```kotlin
buildConfigField("String", "SUPABASE_URL", "\"https://abc123xyz.supabase.co\"")
buildConfigField("String", "SUPABASE_ANON_KEY", "\"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...\"")
```

Your values are in **Supabase Dashboard → Settings → API**:
- **Project URL** → `SUPABASE_URL`
- **anon public key** → `SUPABASE_ANON_KEY`

### Step 6: (Optional) Configure Firebase

If you want FCM push notifications and crash reporting:

1. Create a project in [Firebase Console](https://console.firebase.google.com)
2. Register your Android app with package name `com.example`
3. Download `google-services.json` and place it in the project root
4. Enable **Cloud Messaging** and **Crashlytics** APIs

**Without Firebase**, the app works fully — push notifications and crash reporting are gracefully disabled:
- `EkipMessagingService` checks `isFirebaseAvailable` at runtime and skips FCM safely
- `TelemetryManager` degrades to Timber-only logging
- AndroidManifest service can be commented out if desired

### Step 7: Build the APK

```bash
# Clean build (recommended for first build)
./gradlew clean

# Debug APK (with debuggable, no signing required)
./gradlew assembleDebug

# Release APK (requires signing config)
./gradlew assembleRelease
```

The APK will be at:
- **Debug**: `app/build/outputs/apk/debug/app-debug.apk`
- **Release**: `app/build/outputs/apk/release/app-release.apk`

### Troubleshooting

| Symptom | Likely Cause | Fix |
|---------|-------------|-----|
| `BuildConfig.SUPABASE_URL` not found | Missing or incorrect `buildConfigField` | Check `app/build.gradle.kts` lines 25-26 |
| `401 Unauthorized` | Wrong ANON_KEY | Copy the exact key from Supabase Settings → API |
| `Relation "public.profiles" does not exist` | SQL schema not applied | Run the SQL in Supabase SQL Editor |
| `42501: RLS policy violation` | Storage bucket policies not set | Check bucket RLS policies in Supabase Storage |
| `FirebaseMessagingService crash` | Firebase not configured | Comment out service in AndroidManifest or add `google-services.json` |
| Gradle sync fails | Missing SDK or JDK version | Use Android Studio Hedgehog+, JDK 17+, SDK 34+ |
