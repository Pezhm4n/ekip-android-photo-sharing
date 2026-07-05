# 👥 Ekip — Private Group-Based Photo Sharing App

> A premium, offline-first, group-based photo-sharing Android application engineered for small, trusted circles of friends, family, and teams. Built using modern Android development practices (Kotlin, Jetpack Compose, MVVM) and powered by Supabase.

---

## Screenshots

<p align="center">
  <img src="photo_1.jpg" width="30%" alt="Ekip Screenshot 1" />
  <img src="photo_2.jpg" width="30%" alt="Ekip Screenshot 2" />
  <img src="photo_3.jpg" width="30%" alt="Ekip Screenshot 3" />
</p>

---

## 🎨 Figma Designs & Wireframes

The visual identity and user flows for **Ekip** were crafted with high attention to detail, adhering strictly to modern Material 3 guidelines and intuitive accessibility standards. You can explore the designs on Figma:

- 📱 **Lo-Fi Wireframe:** [PhotoShare App — Lo-fi Wireframe](https://www.figma.com/design/Qkrrns9bA4Wk8s4oyPZCpa/PhotoShare-App-%E2%80%94-Lo-fi-Wireframe?node-id=60-2&m=dev&t=S4T87yxcfFpE8riX-1)
- ✨ **Hi-Fi Design:** [PhotoShare App — Hi-Fi Mockup](https://www.figma.com/design/Qkrrns9bA4Wk8s4oyPZCpa/PhotoShare-App-%E2%80%94-Lo-fi-Wireframe?node-id=187-65&m=dev&t=S4T87yxcfFpE8riX-1)

---

## 🚀 Key Features

- 👥 **Intimate Group Sharing** – Create or discover groups, structure photo storage into Albums, and control who sees your posts.
- 🔍 **Explore & Public Discovery** – Seek out and search public groups using an efficient PostgreSQL trigram-powered search.
- 📸 **Photo Versioning & Forking** – "Fork" photos to make edits or apply creative versions without destroying the original photo asset.
- ⚡ **Instagram-Style Pinch-to-Zoom** – Interactive and smooth pinch-to-zoom and pan gestures:
  - **Immersive Focus:** Background turns solid white, top app bar, dots indicators, description, and comment sections gracefully fade away to eliminate visual clutter.
  - **Smooth Spring-Back:** Instantly and seamlessly snaps back to original size/offset with transition animations when releasing the pinch gesture.
  - **Scroll Locking:** Automatically locks vertical scroll views when actively zooming.
- 🌐 **Bilingual & RTL Support** – Full native bilingual implementation supporting both English and Persian (Farsi) with perfect right-to-left layout adjustments.
- 🌙 **Dynamic Slate Dark Theme** – Eye-friendly dark mode styled with elegant slate tones, spacious margins, and Material 3 components.
- 🔗 **Invite Links & Deep Linking** – Generate secure, customizable invite links (`ekip://join/{token}`) with adjustable expiration times and usage limits.
- 📥 **Offline-First Caching** – Powered by a robust SQLite-backed Room Database that caches groups, albums, and explore feeds for seamless offline usage.
- 🔔 **Notifications Engine** – Keeps users engaged with real-time comments, likes, and invitation notifications both in-app and via push messaging.

---

## 🔒 Crucial Business Rules & Policies

### 1. Public to Private Group Transition

- **The 50-Member Limit:** Private groups in Ekip are strictly limited to a **maximum of 50 members** to maintain an intimate atmosphere.
- **Auto-Kicking Policy:** If a public group with more than 50 members is converted to private, **only the first 50 members who joined will remain**. All other members are automatically kicked/removed from the group.
- **Explicit Confirmation Requirement:** Due to the destructive nature of this conversion, the group admin must type the **exact group name** into a confirmation dialog before the system performs the transition.

### 2. Enforced Single-Depth Comments

- To avoid nested thread complexity, a database-level trigger strictly enforces a maximum single-level comments depth.

---

## 🏗️ Architecture

Ekip adopts a clean MVVM (Model-View-ViewModel) architecture paired with repository patterns to decouple UI elements from the remote and local data layers.

```
┌──────────────────────────────────────────┐
│              UI Layer                     │
│  Compose Screens  ←→  ViewModels         │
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

---

## 🗄️ Database Schema & Rules (Supabase PostgreSQL)

The backend is backed by **12 tables, 15 database triggers, 7 Remote Procedure Calls (RPCs), and over 30 Row-Level Security (RLS) policies** to maintain absolute isolation and privacy.

### Tables & Enums

| Table              | Description                                                                                                                                                                                                   |
| :----------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `profiles`         | User profiles mapping authentication IDs to usernames, display names, avatar URLs, system language preference, and FCM tokens.                                                                                |
| `groups`           | Metadata about each group, including owner, description, visibility (`public` or `private`), and custom cover asset path.                                                                                     |
| `group_members`    | Joins users and groups with assigned roles (`owner`, `admin`, `member`) and statuses (`approved`, `pending`). Tracks individual member capabilities (`can_invite`, `can_create_albums`, `can_delete_others`). |
| `group_invites`    | Keeps track of generated invitation links containing random tokens, expirations, usage limits, and remaining uses.                                                                                            |
| `albums`           | Albums inside a group (a "General" album is automatically created per group via a database trigger).                                                                                                          |
| `photos`           | Central photo records containing visibility scopes, description, version sequence, dimensions, location metadata, and parent photo links (for version forks).                                                 |
| `photo_visibility` | Granular per-user visibility configuration settings when a photo is shared in `select_members` mode.                                                                                                          |
| `photo_tags`       | References of tagged users inside posted photos.                                                                                                                                                              |
| `likes`            | Handles simple positive reactions on photos.                                                                                                                                                                  |
| `comments`         | Threaded text comments.                                                                                                                                                                                       |
| `notifications`    | Audit trail of in-app and push notification metadata.                                                                                                                                                         |

### Database Views

- `v_album_with_cover`: Joins albums with their cover images.
- `v_explore_groups`: Fast summary for finding public groups.
- `v_photo_feed`: Aggregates active posts with author profile details, likes, and comments for home feed consumption.
- `v_group_members_with_profiles`: Combined metadata of members mapping their group roles directly to profiles.

### Remote Procedure Calls (RPCs)

- `transfer_group_ownership`: Secures safe transfer of group ownership.
- `join_via_invite`: Validates invite tokens, decrements usage counts, and registers the user.
- `handle_join_request`: Direct handler for approving/declining pending member requests.
- `set_active_version`: Activates a specific version/fork of a photo as the primary visible image.
- `mark_notifications_read`: Bulk marks all recipient notifications as read.
- `change_username`: Safely updates usernames under unique-constraint logic.
- `generate_invite_link`: Generates a high-entropy random token for deep-linking.

---

## ⚙️ Detailed Supabase Setup Instructions

Follow these exact steps to instantiate your Supabase backend perfectly aligned with the Ekip app code:

### 1. Create a Supabase Project

1. Head over to [supabase.com](https://supabase.com) and create a free project.
2. Note your **Project URL** and **Anon API Key** from Settings → API.

### 2. Import Database Scripts in Sequence

Open the **SQL Editor** in your Supabase Dashboard and execute the SQL migration scripts located in `/docs/sql/` strictly in the following order:

1.  **`01_schema_tables.sql`** – Initializes enums, schemas, and base tables.
2.  **`02_triggers.sql`** – Installs database-level automation (e.g., auto-creating "General" albums on group creation, trigger-enforced comment depth limits, profile generation on auth signup).
3.  **`03_rpc_functions.sql`** – Defines backend remote functions for high-integrity operations (ownership transfers, invite joins, and notifications).
4.  **`04_views.sql`** – Creates optimized views for feed compilation.
5.  **`05_rls_policies.sql`** – Locks down the database tables under strict Row-Level Security policies.

### 3. Run Dynamic Views & Count SQL

Run the following helper functions and dynamic views in the SQL editor:

```sql
-- Join Group Members with Profiles view
CREATE OR REPLACE VIEW public.v_group_members_with_profiles AS
SELECT
    gm.group_id, gm.user_id, gm.role, gm.status,
    gm.can_invite, gm.can_create_albums, gm.can_delete_others,
    gm.joined_at, p.display_name, p.username, p.avatar_url,
    LEFT(p.display_name, 1) AS avatar_letter
FROM public.group_members gm
JOIN public.profiles p ON p.id = gm.user_id;

-- Get Unread Notifications helper RPC
CREATE OR REPLACE FUNCTION public.get_unread_notification_count(p_user_id uuid)
RETURNS int LANGUAGE sql STABLE SECURITY DEFINER SET search_path = public
AS $$
    SELECT COUNT(*)::int FROM public.notifications
    WHERE recipient_id = p_user_id AND read_at IS NULL;
$$;
```

### 4. Set Up Storage Buckets

In the Supabase Dashboard, navigate to **Storage** and create three separate buckets:

1.  **`photos`** — Set this bucket to **Private** (stores main post files securely).
2.  **`avatars`** — Set this bucket to **Public** (stores user avatars).
3.  **`covers`** — Set this bucket to **Public** (stores group banner covers).

### 5. Enable Realtime Replication

To receive dynamic, real-time feed comments, likes, and notifications, navigate to **Database** → **Replication** in the Supabase Sidebar and enable the **realtime** publication for:

- `comments`
- `likes`
- `notifications`

### 6. Configure Authentication

Go to **Authentication** → **Providers** and ensure **Email** is toggled on. You can customize your signup/login options here.

---

## 💻 Local Setup & Key Configuration

### 1. Clone the Repository

```bash
git clone https://github.com/Pezhm4n/Ekip.git
cd Ekip
```

### 2. Configure Local Keys

Copy the example properties file:

```bash
cp local.properties.example local.properties
```

Edit the newly created `local.properties` file and supply your Supabase credentials:

```properties
SUPABASE_URL=https://your-project-id.supabase.co
SUPABASE_ANON_KEY=your-supabase-anon-key-here
```

> Note: `local.properties` is marked in `.gitignore` to prevent committing sensitive keys to public version control.

### 3. Build & Compile

Open the root directory in Android Studio (Hedgehog or newer is recommended with JDK 17). Sync Gradle and compile:

```bash
./gradlew assembleDebug
```

---

## 🛠️ Technology Stack

| Layer                   | Technologies                                                                |
| :---------------------- | :-------------------------------------------------------------------------- |
| **Framework & UI**      | Jetpack Compose, Material Design 3, RTL Layout Adapters                     |
| **Architecture**        | MVVM, Clean Architecture, Repository Pattern, Dependency Injection (Hilt)   |
| **Database (Remote)**   | Supabase (PostgreSQL, Row-Level Security, Realtime Channels, Storage, Auth) |
| **Database (Local)**    | Room Database (SQLite Engine)                                               |
| **Async & Concurrency** | Kotlin Coroutines, StateFlow, SharedFlow, Lifecycle-aware Collection        |
| **Libraries**           | Coil (Image Loading), CameraX (Photo Capturing), kotlinx.serialization      |

---

## 👨‍💻 Author

Created and maintained by **Pezhman** ([Pezhm4n](https://github.com/Pezhm4n)).

---

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.
