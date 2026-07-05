-- =============================================================================
-- 🗂️  EKIP DATABASE — PART 1: SCHEMA, ENUMS, TABLES & INDEXES
-- =============================================================================
-- Run in: Supabase SQL Editor
-- Execution Order: 1 of 5
-- =============================================================================

-- ---------------------------------------------------------------------------
-- 0. EXTENSIONS
-- ---------------------------------------------------------------------------
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";

-- ---------------------------------------------------------------------------
-- 1. TABLES
-- ---------------------------------------------------------------------------

-- 1.1 profiles (links to auth.users)
CREATE TABLE public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    display_name TEXT NOT NULL DEFAULT '',
    username TEXT UNIQUE NOT NULL,
    email TEXT NOT NULL DEFAULT '',
    bio TEXT NOT NULL DEFAULT '',
    avatar_url TEXT,
    avatar_color INT,
    avatar_letter TEXT NOT NULL DEFAULT '',
    language_pref TEXT NOT NULL DEFAULT 'en',
    fcm_token TEXT,
    username_changed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 1.2 groups
CREATE TABLE public.groups (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    cover_url TEXT,
    is_public BOOLEAN NOT NULL DEFAULT FALSE,
    group_code TEXT UNIQUE,
    member_count INT NOT NULL DEFAULT 0,
    photo_count INT NOT NULL DEFAULT 0,
    creator_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 1.3 group_members
CREATE TABLE public.group_members (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    group_id UUID NOT NULL REFERENCES public.groups(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    role TEXT NOT NULL DEFAULT 'member' CHECK (role IN ('member', 'admin', 'creator')),
    status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'pending_approval')),
    can_invite BOOLEAN NOT NULL DEFAULT FALSE,
    can_create_albums BOOLEAN NOT NULL DEFAULT FALSE,
    can_delete_others BOOLEAN NOT NULL DEFAULT FALSE,
    joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(group_id, user_id)
);

-- 1.4 albums
CREATE TABLE public.albums (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    group_id UUID NOT NULL REFERENCES public.groups(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    cover_url TEXT,
    photo_count INT NOT NULL DEFAULT 0,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 1.5 photos
CREATE TABLE public.photos (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    album_id UUID NOT NULL REFERENCES public.albums(id) ON DELETE CASCADE,
    group_id UUID NOT NULL REFERENCES public.groups(id) ON DELETE CASCADE,
    storage_path TEXT NOT NULL,
    uploaded_by UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    caption TEXT NOT NULL DEFAULT '',
    width INT,
    height INT,
    visibility_mode TEXT NOT NULL DEFAULT 'all_members' CHECK (visibility_mode IN ('all_members', 'select_members', 'only_me')),
    active_version_id UUID,
    edit_metadata JSONB,
    parent_id UUID REFERENCES public.photos(id) ON DELETE SET NULL,
    like_count INT NOT NULL DEFAULT 0,
    comment_count INT NOT NULL DEFAULT 0,
    version_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 1.6 photo_tags
CREATE TABLE public.photo_tags (
    photo_id UUID NOT NULL REFERENCES public.photos(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    tagged_by UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (photo_id, user_id)
);

-- 1.7 photo_versions
CREATE TABLE public.photo_versions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    photo_id UUID NOT NULL REFERENCES public.photos(id) ON DELETE CASCADE,
    storage_path TEXT NOT NULL,
    width INT,
    height INT,
    edit_metadata JSONB,
    created_by UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    is_active BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 1.8 comments
CREATE TABLE public.comments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    photo_id UUID NOT NULL REFERENCES public.photos(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    parent_id UUID REFERENCES public.comments(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 1.9 likes
CREATE TABLE public.likes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    photo_id UUID NOT NULL REFERENCES public.photos(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(photo_id, user_id)
);

-- 1.10 photo_visibility
CREATE TABLE public.photo_visibility (
    photo_id UUID NOT NULL REFERENCES public.photos(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    PRIMARY KEY (photo_id, user_id)
);

-- 1.11 notifications
CREATE TABLE public.notifications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    actor_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    actor_name TEXT,
    actor_avatar TEXT,
    type TEXT NOT NULL CHECK (type IN ('like', 'comment', 'photo_tag', 'group_join', 'join_request', 'photo_upload', 'version_created')),
    entity_type TEXT NOT NULL CHECK (entity_type IN ('photo', 'group', 'comment', 'notification')),
    entity_id TEXT NOT NULL DEFAULT '',
    body TEXT NOT NULL DEFAULT '',
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 1.12 group_invites
CREATE TABLE public.group_invites (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    group_id UUID NOT NULL REFERENCES public.groups(id) ON DELETE CASCADE,
    token TEXT UNIQUE NOT NULL DEFAULT encode(gen_random_bytes(16), 'hex'),
    created_by UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    max_uses INT,
    uses_count INT NOT NULL DEFAULT 0,
    expires_at TIMESTAMPTZ,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ---------------------------------------------------------------------------
-- 2. INDEXES
-- ---------------------------------------------------------------------------

-- profiles
CREATE INDEX idx_profiles_username ON public.profiles(username);
CREATE INDEX idx_profiles_fcm_token ON public.profiles(fcm_token);
CREATE INDEX idx_profiles_created_at ON public.profiles(created_at DESC);

-- groups
CREATE INDEX idx_groups_creator_id ON public.groups(creator_id);
CREATE INDEX idx_groups_is_public ON public.groups(is_public);
CREATE INDEX idx_groups_created_at ON public.groups(created_at DESC);
CREATE INDEX idx_groups_name_trgm ON public.groups USING GIN (name gin_trgm_ops);

-- group_members
CREATE INDEX idx_group_members_group_id ON public.group_members(group_id);
CREATE INDEX idx_group_members_user_id ON public.group_members(user_id);
CREATE INDEX idx_group_members_status ON public.group_members(status);

-- albums
CREATE INDEX idx_albums_group_id ON public.albums(group_id);
CREATE INDEX idx_albums_is_default ON public.albums(is_default);

-- photos
CREATE INDEX idx_photos_album_id ON public.photos(album_id);
CREATE INDEX idx_photos_group_id ON public.photos(group_id);
CREATE INDEX idx_photos_uploaded_by ON public.photos(uploaded_by);
CREATE INDEX idx_photos_parent_id ON public.photos(parent_id);
CREATE INDEX idx_photos_visibility_mode ON public.photos(visibility_mode);
CREATE INDEX idx_photos_created_at ON public.photos(created_at DESC);

-- photo_tags
CREATE INDEX idx_photo_tags_user_id ON public.photo_tags(user_id);

-- photo_versions
CREATE INDEX idx_photo_versions_photo_id ON public.photo_versions(photo_id);

-- comments
CREATE INDEX idx_comments_photo_id ON public.comments(photo_id);
CREATE INDEX idx_comments_user_id ON public.comments(user_id);
CREATE INDEX idx_comments_parent_id ON public.comments(parent_id);
CREATE INDEX idx_comments_created_at ON public.comments(created_at DESC);

-- likes
CREATE INDEX idx_likes_photo_id ON public.likes(photo_id);
CREATE INDEX idx_likes_user_id ON public.likes(user_id);

-- notifications
CREATE INDEX idx_notifications_user_id ON public.notifications(user_id);
CREATE INDEX idx_notifications_read_at ON public.notifications(read_at);
CREATE INDEX idx_notifications_created_at ON public.notifications(created_at DESC);

-- group_invites
CREATE INDEX idx_group_invites_token ON public.group_invites(token);
CREATE INDEX idx_group_invites_group_id ON public.group_invites(group_id);

-- photo_visibility
CREATE INDEX idx_photo_visibility_photo_id ON public.photo_visibility(photo_id);
