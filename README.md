# Ekip (اکیپ)

> A private, group-based photo-sharing Android app for small circles of friends and family.

<div align="center">
  <img src="https://img.shields.io/badge/Android-Jetpack%20Compose-3DDC84?style=flat-square&logo=android" alt="Android" />
  <img src="https://img.shields.io/badge/Kotlin-2.2.x-7F52FF?style=flat-square&logo=kotlin" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Supabase-2.6.1-3ECF8E?style=flat-square&logo=supabase" alt="Supabase" />
  <img src="https://img.shields.io/badge/Min%20SDK-24-FF6D00?style=flat-square" alt="Min SDK" />
  <img src="https://img.shields.io/badge/License-MIT-brightgreen?style=flat-square" alt="License" />
</div>

---

## Screenshots

<p align="center">
  <img src="photo_1.jpg" width="30%" alt="Ekip Screenshot 1" />
  <img src="photo_2.jpg" width="30%" alt="Ekip Screenshot 2" />
  <img src="photo_3.jpg" width="30%" alt="Ekip Screenshot 3" />
</p>

---


## Features

- 🔐 **Private Groups** — Role-based access (Creator / Admin / Member) with granular permissions
- 📸 **Photo Upload** — Multi-select from gallery, auto-compress (1920px max, JPEG <500KB)
- 🔒 **Per-Photo Visibility** — All members / Select members / Only me (enforced at DB level)
- ⚡ **Real-Time Comments** — Powered by Supabase Realtime WebSocket
- 🖼️ **Photo Versioning** — Fork system: edit without destroying the original
- 🔗 **Invite Links** — Deep link sharing (`ekip://join/{token}`) with expiration & max uses
- 🔍 **Explore & Search** — Discover public groups, trigram-powered search
- 🌙 **Dark Theme** — Full semantic color system with light/dark toggle
- 🌐 **Bilingual** — English & Persian (RTL) with dynamic switching
- 📱 **Offline-First** — Room Database cache for groups, albums, and explore data

## Tech Stack

| Layer | Technology |
|---|---|
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Clean Architecture |
| Remote | Supabase (Auth, PostgreSQL, Realtime, Storage) |
| Local Cache | Room Database |
| Async | Kotlin Coroutines + Flow |
| DI | Hilt (Dagger) |
| Push | Firebase Cloud Messaging |
| Camera | CameraX + ML Kit (QR scanning) |
| Image Loading | Coil |
| Serialization | kotlinx.serialization |

## Architecture

```
┌──────────────────────────────────────────┐
│              UI Layer                     │
│  Composable Screens  ←→  ViewModels      │
├──────────────────────────────────────────┤
│           Data Layer                      │
│  Repository ←→ Supabase (PostgREST)      │
│  ├ AuthRepository     │ Auth, Storage    │
│  ├ GroupRepository    │ Realtime         │
│  ├ AlbumRepository    └───────────────── │
│  ├ PhotoRepository                       │
│  ├ ProfileRepository                     │
│  └ NotificationRepository                │
├──────────────────────────────────────────┤
│           Local Layer                     │
│  Room Database (cache)                   │
│  EncryptedSharedPreferences (session)    │
├──────────────────────────────────────────┤
│           DI Layer (Hilt)                 │
│  NetworkModule → SupabaseClient          │
│  RepositoryModule → All 6 Repositories   │
└──────────────────────────────────────────┘
```

## Database Schema

**12 tables · 15 triggers · 7 RPCs · 30+ RLS policies**

| Table | Description |
|---|---|
| `profiles` | Extended user profiles (avatar, bio, lang, FCM token) |
| `groups` | Group metadata (name, description, visibility) |
| `group_members` | Members with roles, permissions, and approval status |
| `group_invites` | Invite links with token, max uses, expiry |
| `albums` | Photo albums (default album auto-created per group) |
| `photos` | Core photo records (visibility, GPS metadata, versioning) |
| `photo_visibility` | Per-user visibility settings for select_members mode |
| `photo_tags` | Tagged user records |
| `likes` | Photo likes |
| `comments` | Photo comments (1-level depth enforced by trigger) |
| `notifications` | In-app + push notification records |

**Views:** `v_album_with_cover`, `v_explore_groups`, `v_photo_feed`, `v_group_members_with_profiles`

**RPC Functions:** `transfer_group_ownership`, `join_via_invite`, `handle_join_request`, `set_active_version`, `mark_notifications_read`, `change_username`, `generate_invite_link`

See `docs/sql/` for the complete schema.

## Setup

### Prerequisites

- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17+
- A free [Supabase](https://supabase.com) account

### 1. Clone

```bash
git clone https://github.com/YOUR_USERNAME/ekip-app.git
cd ekip-app
```

### 2. Generate Gradle Wrapper (first time only)

If `gradlew` is not present, generate it:

```bash
gradle wrapper --gradle-version 8.12
```

Or open the project in Android Studio — it will generate the wrapper automatically.

### 3. Set Up Supabase

1. Create a **free** project at [supabase.com](https://supabase.com)
2. In the SQL Editor, run the migration files in `docs/sql/` **in order** (01 → 05):
   - `01_schema_tables.sql` — Tables, enums, indexes
   - `02_triggers.sql` — Business logic triggers
   - `03_rpc_functions.sql` — Callable RPC functions
   - `04_views.sql` — Helper views
   - `05_rls_policies.sql` — Row-Level Security policies
3. Then run this additional SQL:

```sql
CREATE OR REPLACE VIEW public.v_group_members_with_profiles AS
SELECT
    gm.group_id, gm.user_id, gm.role, gm.status,
    gm.can_invite, gm.can_create_albums, gm.can_delete_others,
    gm.joined_at, p.display_name, p.username, p.avatar_url,
    LEFT(p.display_name, 1) AS avatar_letter
FROM public.group_members gm
JOIN public.profiles p ON p.id = gm.user_id;

CREATE OR REPLACE FUNCTION public.get_unread_notification_count(p_user_id uuid)
RETURNS int LANGUAGE sql STABLE SECURITY DEFINER SET search_path = public
AS $$
    SELECT COUNT(*)::int FROM public.notifications
    WHERE recipient_id = p_user_id AND read_at IS NULL;
$$;
```

4. Create three Storage buckets:
   - `photos` — **Private**
   - `avatars` — **Public**
   - `covers` — **Public**
5. Enable **Realtime** on `notifications` and `comments` tables
6. Enable **Email Auth** in Authentication → Providers

### 4. Configure Keys

Copy the example file and fill in your Supabase project values:

```bash
cp local.properties.example local.properties
```

Then edit `local.properties`:

```properties
SUPABASE_URL=https://your-project-id.supabase.co
SUPABASE_ANON_KEY=your-anon-key
```

> ⚠️ `local.properties` is `.gitignore`d — your keys are never committed.
> See `local.properties.example` for the required variables.

### 5. Run

Open in Android Studio → sync Gradle → Run on device (API 24+).

```bash
./gradlew assembleDebug
```

## Core User Flow

1. **Sign up** with email + password
2. **Create a group** — a "General" album is auto-created
3. **Upload photos** — select from gallery, set visibility
4. **Like & comment** — real-time updates via Supabase Realtime
5. **Invite friends** — share the invite link so they can join

## Project Status

| Category | Status |
|---|---|
| Database schema + RLS policies | ✅ Complete |
| Authentication (Email/Password) | ✅ Complete |
| Groups + Albums + Photo upload | ✅ Complete |
| Likes + Comments + Realtime | ✅ Complete |
| Photo versioning (Fork system) | ✅ Complete |
| Invite link deep linking | ✅ Complete |
| FCM Push Notifications | ✅ Configured (graceful degradation) |
| Dark theme & Bilingual (EN/FA) | ✅ Complete |
| Map view for geo-tagged photos | 🔄 Planned |
| CI/CD pipeline | 🔄 Planned |

## Why Ekip?

**Ekip** (pronounced *e-keep*, from French *équipe* — team/crew) is built for **intimate sharing** — small circles of friends, family, or teammates who want a private space for their photos without social media noise.

Unlike mainstream platforms where photos are broadcast to a wide audience, Ekip keeps your memories **within your trusted circle**.

## License

MIT
