-- =============================================================================
-- 🗂️  EKIP DATABASE — PART 1: SCHEMA, ENUMS & TABLES
-- =============================================================================
-- اجرا شود در: Supabase SQL Editor
-- ترتیب اجرا: ۱ از ۵
-- =============================================================================


-- ---------------------------------------------------------------------------
-- 0. EXTENSIONS
-- ---------------------------------------------------------------------------
create extension if not exists "uuid-ossp";
create extension if not exists "pg_trgm";   -- برای جستجوی ILIKE سریع‌تر روی نام گروه‌ها


-- ---------------------------------------------------------------------------
-- 1. ENUMS
-- ---------------------------------------------------------------------------

create type public.member_role   as enum ('creator', 'admin', 'member');
create type public.member_status as enum ('active', 'pending_approval');
create type public.notif_type    as enum (
    'like',
    'comment',
    'photo_tag',
    'group_join',       -- عضو جدید به گروه اضافه شد
    'join_request',     -- درخواست عضویت رسید (برای admin/creator)
    'photo_upload',     -- آپلود عکس جدید در گروه
    'version_created'   -- کسی از عکس تو Fork زد
);
create type public.visibility_mode as enum (
    'all_members',      -- همه اعضای گروه
    'select_members',   -- فقط افراد خاص (جدول photo_visibility)
    'only_me'           -- فقط خود آپلودر
);


-- ---------------------------------------------------------------------------
-- 2. PROFILES  (لینک مستقیم به auth.users)
-- ---------------------------------------------------------------------------
create table public.profiles (
    id               uuid        primary key references auth.users(id) on delete cascade,
    username         text        not null unique,
    display_name     text        not null,
    bio              text,
    avatar_url       text,                               -- nullable → فرانت حرف اول رو رندر می‌کنه
    language_pref    text        not null default 'FA'
                                 check (language_pref in ('EN', 'FA')),
    fcm_token        text,                               -- برای Push Notification (فاز بعد)
    username_changed_at timestamptz,                     -- کنترل محدودیت ۳۰ روز تغییر نام
    created_at       timestamptz not null default now(),
    updated_at       timestamptz not null default now()
);

-- ایندکس برای جستجوی username در Explore
create index idx_profiles_username_trgm
    on public.profiles using gin (username gin_trgm_ops);


-- ---------------------------------------------------------------------------
-- 3. GROUPS
-- ---------------------------------------------------------------------------
create table public.groups (
    id                  uuid        primary key default gen_random_uuid(),
    name                text        not null,
    description         text,
    is_public           boolean     not null default false,
    creator_id          uuid        not null references public.profiles(id) on delete restrict,
    -- cover: یا فایل آپلود شده یا گرادینت پیش‌فرض فرانت
    cover_url           text,
    cover_gradient      text,                            -- مثل 'cv1', 'cv2' (برای فرانت)
    created_at          timestamptz not null default now(),
    updated_at          timestamptz not null default now()
);

-- ایندکس جستجو در Explore
create index idx_groups_name_trgm
    on public.groups using gin (name gin_trgm_ops);
create index idx_groups_is_public
    on public.groups(is_public) where is_public = true;


-- ---------------------------------------------------------------------------
-- 4. GROUP MEMBERS  (عضویت + نقش + وضعیت)
-- ---------------------------------------------------------------------------
create table public.group_members (
    id          uuid            primary key default gen_random_uuid(),
    group_id    uuid            not null references public.groups(id)   on delete cascade,
    user_id     uuid            not null references public.profiles(id) on delete cascade,
    role        public.member_role   not null default 'member',
    status      public.member_status not null default 'active',

    -- دسترسی‌های دانه‌ریز (fine-grained permissions)
    -- creator همیشه همه دسترسی‌ها رو داره، اینا برای admin/member قابل سفارشی‌سازی‌ان
    can_invite          boolean not null default false,
    can_create_albums   boolean not null default false,
    can_delete_others   boolean not null default false,

    joined_at   timestamptz not null default now(),
    unique (group_id, user_id)
);

create index idx_gm_group  on public.group_members(group_id);
create index idx_gm_user   on public.group_members(user_id);
create index idx_gm_status on public.group_members(group_id, status) where status = 'pending_approval';


-- ---------------------------------------------------------------------------
-- 5. GROUP INVITES  (لینک‌های دعوت)
-- ---------------------------------------------------------------------------
create table public.group_invites (
    id          uuid        primary key default gen_random_uuid(),
    group_id    uuid        not null references public.groups(id) on delete cascade,
    created_by  uuid        not null references public.profiles(id) on delete cascade,
    token       text        not null unique default encode(gen_random_bytes(6), 'base64url'),
    max_uses    int,                                     -- NULL = نامحدود
    uses_count  int         not null default 0,
    expires_at  timestamptz,                             -- NULL = بدون انقضا
    is_active   boolean     not null default true,
    created_at  timestamptz not null default now()
);

create index idx_invites_token   on public.group_invites(token) where is_active = true;
create index idx_invites_group   on public.group_invites(group_id);


-- ---------------------------------------------------------------------------
-- 6. ALBUMS
-- ---------------------------------------------------------------------------
create table public.albums (
    id          uuid        primary key default gen_random_uuid(),
    group_id    uuid        not null references public.groups(id)   on delete cascade,
    name        text        not null,
    description text,
    cover_url   text,                                    -- NULL → فرانت آخرین عکس رو نشون می‌ده
    created_by  uuid        references public.profiles(id) on delete set null,
    is_default  boolean     not null default false,      -- آلبوم General پیش‌فرض
    created_at  timestamptz not null default now(),
    updated_at  timestamptz not null default now(),
    -- هر گروه فقط یک آلبوم is_default=true داشته باشه
    constraint  uq_one_default_per_group unique nulls not distinct (group_id, is_default)
                -- این constraint رو با partial index جایگزین می‌کنیم (زیر)
);
-- جلوگیری از بیش از یک آلبوم default در هر گروه
create unique index idx_albums_one_default_per_group
    on public.albums(group_id)
    where is_default = true;

create index idx_albums_group on public.albums(group_id);


-- ---------------------------------------------------------------------------
-- 7. PHOTOS  (تصاویر + سیستم ورژن‌بندی)
-- ---------------------------------------------------------------------------
create table public.photos (
    id                  uuid        primary key default gen_random_uuid(),
    album_id            uuid        not null references public.albums(id)   on delete cascade,
    uploaded_by         uuid        references public.profiles(id) on delete set null,

    storage_path        text        not null,            -- مسیر فایل در bucket photos/
    caption             text,
    visibility          public.visibility_mode not null default 'all_members',

    -- ─── سیستم ورژن‌بندی ──────────────────────────────────────────────────
    -- NULL = این عکس، خودش Original هست
    parent_id           uuid        references public.photos(id) on delete cascade,

    -- فقط روی رکورد Original معنا دارد؛ NULL = خود Original فعاله
    -- هر مقدار دیگری = uuid یکی از فرزندان (ورژن‌های Fork)
    active_version_id   uuid        references public.photos(id) on delete set null,

    -- متادیتای ویرایش (برای فیلترهای سبک مثل grayscale که فایل جدید ندارند)
    edit_metadata       jsonb,       -- مثل: {"filter": "grayscale", "brightness": 1.2}

    created_at          timestamptz not null default now(),

    -- ─── Constraints منطقی ────────────────────────────────────────────────
    -- عکس نمی‌تواند پدر خودش باشد
    constraint chk_no_self_parent check (id <> parent_id),
    -- active_version_id فقط روی Original (parent_id IS NULL) معنا دارد
    constraint chk_active_version_only_on_original
        check (active_version_id is null or parent_id is null)
);

create index idx_photos_album       on public.photos(album_id);
create index idx_photos_parent      on public.photos(parent_id);
create index idx_photos_uploaded_by on public.photos(uploaded_by);
-- فقط originalsها در گرید لود می‌شوند → ایندکس سریع
create index idx_photos_originals   on public.photos(album_id) where parent_id is null;


-- ---------------------------------------------------------------------------
-- 8. PHOTO VISIBILITY  (لیست کاربران مجاز — فقط برای حالت select_members)
-- ---------------------------------------------------------------------------
create table public.photo_visibility (
    photo_id    uuid    not null references public.photos(id)   on delete cascade,
    user_id     uuid    not null references public.profiles(id) on delete cascade,
    primary key (photo_id, user_id)
);

create index idx_pv_photo on public.photo_visibility(photo_id);
create index idx_pv_user  on public.photo_visibility(user_id);


-- ---------------------------------------------------------------------------
-- 9. PHOTO TAGS  (تگ افراد — زیرمجموعه‌ی visibility list)
-- ---------------------------------------------------------------------------
create table public.photo_tags (
    photo_id    uuid    not null references public.photos(id)   on delete cascade,
    user_id     uuid    not null references public.profiles(id) on delete cascade,
    tagged_by   uuid    not null references public.profiles(id) on delete cascade,
    created_at  timestamptz not null default now(),
    primary key (photo_id, user_id)
);

create index idx_pt_photo on public.photo_tags(photo_id);
create index idx_pt_user  on public.photo_tags(user_id);


-- ---------------------------------------------------------------------------
-- 10. LIKES
-- ---------------------------------------------------------------------------
create table public.likes (
    photo_id    uuid        not null references public.photos(id)   on delete cascade,
    user_id     uuid        not null references public.profiles(id) on delete cascade,
    created_at  timestamptz not null default now(),
    primary key (photo_id, user_id)
);

create index idx_likes_photo on public.likes(photo_id);


-- ---------------------------------------------------------------------------
-- 11. COMMENTS  (درختی — یک سطح reply)
-- ---------------------------------------------------------------------------
CREATE TABLE public.comments (
    id              uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    photo_id        uuid        NOT NULL REFERENCES public.photos(id) ON DELETE CASCADE,
    user_id         uuid        NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    parent_id       uuid        REFERENCES public.comments(id) ON DELETE CASCADE,
    content         text        NOT NULL,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now()
    
    -- خط کانسترینت قدیمی chk_comment_depth که دارای subquery بود از اینجا کاملاً حذف شد.
);

create index idx_comments_photo     on public.comments(photo_id);
create index idx_comments_parent    on public.comments(parent_id);
create index idx_comments_user      on public.comments(user_id);


-- ---------------------------------------------------------------------------
-- 12. NOTIFICATIONS
-- ---------------------------------------------------------------------------
create table public.notifications (
    id              uuid        primary key default gen_random_uuid(),
    recipient_id    uuid        not null references public.profiles(id) on delete cascade,
    sender_id       uuid        references public.profiles(id) on delete set null,
    type            public.notif_type not null,

    -- شناسه موجودیت مرتبط (عکس، گروه، کامنت و ...)
    entity_type     text,       -- 'photo' | 'group' | 'comment' | 'album'
    entity_id       uuid,

    -- متن پیش‌رندر شده (برای نمایش سریع بدون join اضافی)
    body            text,

    read_at         timestamptz,                         -- NULL = خوانده نشده
    created_at      timestamptz not null default now()
);

create index idx_notif_recipient         on public.notifications(recipient_id, created_at desc);
create index idx_notif_unread            on public.notifications(recipient_id)
    where read_at is null;
