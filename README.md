# Ekip — Group Photo Sharing for Close Circles

<div align="center">
  <img src="https://img.shields.io/badge/Android-Jetpack%20Compose-3DDC84?style=flat-square&logo=android" alt="Android" />
  <img src="https://img.shields.io/badge/Kotlin-1.9.x-7F52FF?style=flat-square&logo=kotlin" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Supabase-2.6.1-3ECF8E?style=flat-square&logo=supabase" alt="Supabase" />
  <img src="https://img.shields.io/badge/Min%20SDK-26-FF6D00?style=flat-square" alt="Min SDK" />
  <img src="https://img.shields.io/badge/API-Android%2014%2B-512BD4?style=flat-square" alt="Target" />
  <img src="https://img.shields.io/badge/License-MIT-yellow?style=flat-square" alt="License" />
</div>

---

## 📖 What is Ekip?

**Ekip** (pronounced *e-keep*) is an intimate, close-knit **group photo-sharing application** designed for Android. The name comes from "Ekip" (a phonetic take on "équipe" — French for "team/crew"), reflecting its core purpose: sharing photos within trusted circles of friends, family, or teammates.

Unlike mainstream social media platforms where photos are broadcast to a wide audience, Ekip is built around **private groups** — small, curated spaces where members can upload, view, and interact with photos collectively. Think of it as a **digital photo album for your closest people**.

## 🎯 Why Was Ekip Built?

| Problem | Ekip's Solution |
|---------|----------------|
| ❌ Social media oversharing | ✅ **Private groups** — photos stay within the circle |
| ❌ Cluttered group chats lose photos | ✅ **Organized albums** — photos have structure |
| ❌ No control over who sees what | ✅ **Visibility tiers** — all_members / select_members / only_me |
| ❌ Public clouds compromise privacy | ✅ **Supabase RLS** — row-level security on every query |
| ❌ Large original files are unoptimized | ✅ **Auto-compression** — 1920px max, <500KB |
| ❌ No offline access to recent data | ✅ **Room cache** — zero-latency cached reads |

Ekip was created for scenarios like: weekend trips with friends, family gatherings, sports team photos, club events, and any other situation where **privacy > reach**.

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
- **Deep link routing** — tap a notification → navigate directly to photo / group / album
- **Notification types** — like, comment, photo_tag, group_join, join_request, photo_upload, version_created
- **Foreground handling** — in-app snackbar instead of system banner

### 🎨 Design & UX
- **Dark theme** — full dark mode with semantic color system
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

---

## 🏗️ Architecture

Ekip follows a **layered architecture** pattern with manual dependency injection (no Hilt/Dagger):

```
┌─────────────────────────────────────────┐
│              UI Layer                    │
│  Composable Screens  ←→  ViewModels     │
├─────────────────────────────────────────┤
│           Data Layer                     │
│  Repositories  ←→  Supabase (PostgREST  │
│  ├ AuthRepository    │ Auth, Storage,    │
│  ├ GroupRepository   │ Realtime)         │
│  ├ AlbumRepository   └──────────────────│
│  ├ PhotoRepository                       │
│  ├ ProfileRepository                     │
│  └ NotificationRepository                │
├─────────────────────────────────────────┤
│           Local Layer                    │
│  Room Database  ←  SessionDataStore      │
│  ├ GroupDao         ←  PreferencesRepo   │
│  ├ AlbumDao                              │
│  └ ExploreGroupDao                       │
├─────────────────────────────────────────┤
│         Remote Layer                     │
│  Supabase Client (PostgREST + Auth +     │
│  Storage + Realtime + Edge Functions)   │
└─────────────────────────────────────────┘
```

### Key Architectural Decisions

| Decision | Rationale |
|----------|-----------|
| **No Hilt/Dagger** | Manual ViewModel instantiation keeps the project simple and debuggable for a mid-size app |
| **Result<T> return types** | All repository methods return `Result<T>` for consistent error handling |
| **UiState<T> sealed class** | `Loading / Empty / Success / Error` — unifies UI state across all screens |
| **Cache-first strategy** | Room cache serves data instantly, network refreshes in background |
| **Supabase-kt** | Kotlin-first Supabase client with coroutines, not JavaScript interop |
| **CompositionLocal** | Theme values flow through `CompositionLocal` for composable-wide access |

---

## 🛠️ Tech Stack

| Category | Technology | Version |
|----------|-----------|---------|
| 🎯 Language | **Kotlin** | 1.9.x |
| 🧩 UI | **Jetpack Compose** (BOM 2024.02) | latest |
| 🧠 State | **ViewModel** + `mutableStateOf` + `StateFlow` | — |
| 🚀 Navigation | **Navigation Compose** | 2.7.x |
| 🌐 Backend | **Supabase** (supabase-kt) | 2.6.1 |
| 🗄️ Database | **PostgreSQL** (via Supabase PostgREST) | — |
| 📦 Local DB | **Room** | 2.6.x |
| 💾 Local Storage | **DataStore Preferences** | 1.0.x |
| 🔄 Real-time | **Supabase Realtime** (WebSocket) | — |
| 📸 Camera | **CameraX** | 1.3.x |
| 🔲 QR Scanner | **ML Kit Barcode Scanning** | 17.x |
| ☁️ Push | **Firebase Cloud Messaging** | (via BOM) |
| 🖼️ Image Loading | **Coil** | 2.5.x |
| 🔌 HTTP Client | **Ktor** | 2.3.12 |
| 🧪 Serialization | **kotlinx.serialization** | 1.6.x |
| 🔐 Auth | **Supabase Auth** (GoTrue) | — |
| 🗺️ RTL | **Dynamic language switch** (en/fa) | — |
| 🏗️ Build | **Gradle** with Version Catalog | 8.x |

---

## 📁 Project Structure

```
app/src/main/java/com/example/
├── data/
│   ├── local/
│   │   ├── EkipDatabase.kt          # Room DB (CachedGroups, Albums, ExploreGroups)
│   │   ├── SessionDataStore.kt      # Session token persistence
│   │   └── PreferencesRepository.kt # User preferences (language, theme)
│   ├── model/
│   │   └── Models.kt                # All DTOs & domain models
│   └── remote/
│       ├── SupabaseClient.kt        # Singleton Supabase client + Storage
│       ├── AuthRepository.kt        # Login, register, logout
│       ├── GroupRepository.kt       # Groups, members, invites, covers
│       ├── AlbumRepository.kt       # Albums, covers
│       ├── PhotoRepository.kt       # Photos, likes, comments, versions, tags, location
│       ├── ProfileRepository.kt     # Profiles, avatars, FCM token, username
│       ├── NotificationRepository.kt # In-app notifications + realtime
│       └── EkipMessagingService.kt  # FCM push notification handler
├── navigation/
│   ├── Screen.kt                    # Route definitions
│   └── EkipNavGraph.kt              # NavHost + transitions
├── ui/
│   ├── components/
│   │   ├── SkeletonLoading.kt       # Shimmer card skeletons
│   │   ├── AnimatedLikeButton.kt    # Heart bounce animation
│   │   ├── EkipEmptyState.kt        # Contextual empty states
│   │   ├── EkipBottomSheet.kt       # Reusable bottom sheet
│   │   ├── StackedAvatars.kt        # Overlapping avatar circles
│   │   ├── SnackbarSystem.kt        # In-app toast/snackbar
│   │   ├── BottomNavItem.kt         # Animated bottom nav
│   │   ├── HapticUtil.kt            # Haptic feedback helper
│   │   ├── CommonComponents.kt      # Shared UI (ColoredAvatar, etc.)
│   │   ├── CreateAlbumDialog.kt     # Album creation sheet
│   │   ├── InviteFriendDialog.kt    # Invite link + QR sheet
│   │   ├── QRScannerOverlay.kt      # CameraX + ML Kit scanner
│   │   ├── SelectMembersSheet.kt    # Multi-member picker
│   │   ├── TagUserSheet.kt          # Photo tag member picker
│   │   └── AdminPermissionsSheet.kt # Permission toggle sheet
│   ├── screens/
│   │   ├── OnboardingScreen.kt      # First-launch intro
│   │   ├── LoginScreen.kt           # Email + password login
│   │   ├── RegisterScreen.kt        # Multi-step registration
│   │   ├── HomeScreen.kt            # Dashboard with groups
│   │   ├── GroupInteriorScreen.kt   # Album list + members tab
│   │   ├── AlbumGridScreen.kt       # Photo grid with pagination
│   │   ├── PhotoDetailScreen.kt     # Photo + comments + likes
│   │   ├── UploadScreen.kt          # Photo picker + upload
│   │   ├── ExploreScreen.kt         # Discover public groups
│   │   ├── SearchScreen.kt          # Trigram search
│   │   ├── NotificationsScreen.kt   # Notification feed
│   │   ├── ProfileScreen.kt         # User profile
│   │   ├── EditProfileScreen.kt     # Edit avatar, username, bio
│   │   ├── MembersScreen.kt         # Member list + permissions
│   │   ├── GroupSettingsScreen.kt   # Group config
│   │   └── PhotoVersionsScreen.kt   # Version history
│   ├── theme/
│   │   ├── Color.kt                 # Semantic color palette
│   │   ├── Theme.kt                 # Light + Dark themes
│   │   ├── Type.kt                  # Typography system
│   │   └── Shape.kt                 # Shape definitions
│   └── viewmodels/
│       ├── AuthViewModel.kt         # Auth state management
│       ├── HomeViewModel.kt         # Dashboard data
│       ├── GroupViewModel.kt        # Group + album data
│       ├── AlbumViewModel.kt        # Photo grid + pagination
│       ├── PhotoViewModel.kt        # Photo detail + interactions
│       ├── UploadViewModel.kt       # Upload pipeline + progress
│       ├── ExploreViewModel.kt      # Public groups + search
│       ├── SearchViewModel.kt       # Trigram debounced search
│       ├── ProfileViewModel.kt      # Profile + avatar + username
│       ├── NotificationsViewModel.kt# Notification feed + realtime
│       ├── MembersViewModel.kt      # Members + permissions
│       └── PhotoVersionsViewModel.kt# Version management
├── util/
│   ├── UiState.kt                   # Loading/Empty/Success/Error
│   ├── UiEvent.kt                   # Snackbar + navigation events
│   ├── Extensions.kt                # Utility extensions
│   └── EkipNotificationManager.kt   # FCM notification channel + display
├── localization/
│   └── Locales.kt                   # en/fa string resources
├── MainActivity.kt                  # Entry point + deep link handling
├── EkipApplication.kt               # Application class
└── DeepLinkHandlerActivity.kt       # ekip:// scheme handler
```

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
- **A Firebase project** (for FCM)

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
4. Enable **Cloud Messaging** API in your Firebase project

### 5. Run

```bash
./gradlew assembleDebug
```

Or hit the ▶️ Run button in Android Studio.

---

## 📱 Screens

| Screen | Description |
|--------|-------------|
| **Splash / Onboarding** | First-launch intro carousel |
| **Login / Register** | Email-password auth with multi-step registration |
| **Home** | Dashboard — recent groups, quick actions |
| **Group Interior** | Album grid + member list with tabs |
| **Album Grid** | Photo grid with sort, pagination, version badges |
| **Photo Detail** | Full-screen photo, comments, likes, tag list |
| **Upload** | Multi-photo picker, compression, visibility selector |
| **Explore** | Discover public groups by popularity |
| **Search** | Debounced trigram search (groups + profiles) |
| **Notifications** | Real-time notification feed with deep links |
| **Profile** | User profile, stats, settings |
| **Edit Profile** | Avatar upload, username change, bio |
| **Members** | Member list, roles, pending approvals, permissions |
| **Group Settings** | Group name, description, cover, visibility |
| **Photo Versions** | Version history, set active version |

---

## ⚡ Performance & Optimization

- **Image pipeline**: Maximum 1920px dimension, JPEG/WebP quality <500KB, progressive compression with quality reduction
- **Storage paths**: `{groupId}/{albumId}/originals/{photoId}.jpg` (private), covers & avatars (public)
- **Caching**: Room cache-first strategy for groups, albums, and explore listings
- **Search**: PostgreSQL `pg_trgm` extension for fast fuzzy text matching
- **Pagination**: Limit/offset pagination on all list endpoints
- **Real-time**: Supabase Realtime WebSocket for live comments + notifications
- **Pagination**: Skip-based pagination on photo grid (default page size 20)

---

## 🔒 Security

- **Row-Level Security (RLS)**: Every table has RLS enabled
- **Auth policies**: Policies check `auth.uid()` and membership status
- **Storage security**: Photo bucket is PRIVATE; covers/avatars buckets are PUBLIC
- **Invite tokens**: Unique tokens with max_uses and expiry support
- **Username cooldown**: 30-day restriction enforced at DB level via RPC
- **Comment depth**: Database trigger enforces max 1 level of nesting
- **Permission model**: Three-tier (creator, admin, member) with granular toggles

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
- [Coil](https://github.com/coil-kt/coil) — Image loading for Compose
- [CameraX](https://developer.android.com/training/camerax) — Camera API
- [ML Kit](https://developers.google.com/ml-kit) — On-device ML

---

<div align="center">
  <sub>Built with ❤️ for close circles — because not every photo needs to be public.</sub>
</div>
