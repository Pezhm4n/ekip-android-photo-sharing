-- ============================================================================
-- Ekip — Supabase SQL Schema (Master Consolidated Version)
-- Run this entire script in the Supabase SQL Editor to set up/reset the database.
-- ============================================================================

-- ── 1. EXTENSIONS ─────────────────────────────────────────────────────────

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";

-- ── 2. TABLES ─────────────────────────────────────────────────────────────

-- 2.1 profiles
CREATE TABLE profiles (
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

-- 2.2 groups
CREATE TABLE groups (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    cover_url TEXT,
    is_public BOOLEAN NOT NULL DEFAULT FALSE,
    group_code TEXT UNIQUE,
    member_count INT NOT NULL DEFAULT 0,
    photo_count INT NOT NULL DEFAULT 0,
    creator_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2.3 group_members
CREATE TABLE group_members (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    group_id UUID NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    role TEXT NOT NULL DEFAULT 'member' CHECK (role IN ('member', 'admin', 'creator')),
    status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'pending_approval')),
    can_invite BOOLEAN NOT NULL DEFAULT FALSE,
    can_create_albums BOOLEAN NOT NULL DEFAULT FALSE,
    can_delete_others BOOLEAN NOT NULL DEFAULT FALSE,
    joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(group_id, user_id)
);

-- 2.4 albums
CREATE TABLE albums (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    group_id UUID NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    cover_url TEXT,
    photo_count INT NOT NULL DEFAULT 0,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2.5 photos
CREATE TABLE photos (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    album_id UUID NOT NULL REFERENCES albums(id) ON DELETE CASCADE,
    group_id UUID NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    storage_path TEXT NOT NULL,
    uploaded_by UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    caption TEXT NOT NULL DEFAULT '',
    width INT,
    height INT,
    visibility_mode TEXT NOT NULL DEFAULT 'all_members' CHECK (visibility_mode IN ('all_members', 'select_members', 'only_me')),
    active_version_id UUID,
    edit_metadata JSONB,
    parent_id UUID REFERENCES photos(id) ON DELETE SET NULL,
    like_count INT NOT NULL DEFAULT 0,
    comment_count INT NOT NULL DEFAULT 0,
    version_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2.6 photo_tags
CREATE TABLE photo_tags (
    photo_id UUID NOT NULL REFERENCES photos(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    tagged_by UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (photo_id, user_id)
);

-- 2.7 photo_versions
CREATE TABLE photo_versions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    photo_id UUID NOT NULL REFERENCES photos(id) ON DELETE CASCADE,
    storage_path TEXT NOT NULL,
    width INT,
    height INT,
    edit_metadata JSONB,
    created_by UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    is_active BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2.8 comments
CREATE TABLE comments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    photo_id UUID NOT NULL REFERENCES photos(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    parent_id UUID REFERENCES comments(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2.9 likes
CREATE TABLE likes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    photo_id UUID NOT NULL REFERENCES photos(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(photo_id, user_id)
);

-- 2.10 photo_visibility (for select_members mode)
CREATE TABLE photo_visibility (
    photo_id UUID NOT NULL REFERENCES photos(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    PRIMARY KEY (photo_id, user_id)
);

-- 2.11 notifications
CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    actor_id UUID REFERENCES profiles(id) ON DELETE SET NULL,
    actor_name TEXT,
    actor_avatar TEXT,
    type TEXT NOT NULL CHECK (type IN ('like', 'comment', 'photo_tag', 'group_join', 'join_request', 'photo_upload', 'version_created')),
    entity_type TEXT NOT NULL CHECK (entity_type IN ('photo', 'group', 'comment', 'notification')),
    entity_id TEXT NOT NULL DEFAULT '',
    body TEXT NOT NULL DEFAULT '',
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2.12 group_invites
CREATE TABLE group_invites (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    group_id UUID NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    token TEXT UNIQUE NOT NULL DEFAULT encode(gen_random_bytes(16), 'hex'),
    created_by UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    max_uses INT,
    uses_count INT NOT NULL DEFAULT 0,
    expires_at TIMESTAMPTZ,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ── 3. INDEXES ────────────────────────────────────────────────────────────

-- profiles
CREATE INDEX idx_profiles_username ON profiles(username);
CREATE INDEX idx_profiles_fcm_token ON profiles(fcm_token);
CREATE INDEX idx_profiles_created_at ON profiles(created_at DESC);

-- groups
CREATE INDEX idx_groups_creator_id ON groups(creator_id);
CREATE INDEX idx_groups_is_public ON groups(is_public);
CREATE INDEX idx_groups_created_at ON groups(created_at DESC);
CREATE INDEX idx_groups_name_trgm ON groups USING GIN (name gin_trgm_ops);

-- group_members
CREATE INDEX idx_group_members_group_id ON group_members(group_id);
CREATE INDEX idx_group_members_user_id ON group_members(user_id);
CREATE INDEX idx_group_members_status ON group_members(status);

-- albums
CREATE INDEX idx_albums_group_id ON albums(group_id);
CREATE INDEX idx_albums_is_default ON albums(is_default);

-- photos
CREATE INDEX idx_photos_album_id ON photos(album_id);
CREATE INDEX idx_photos_group_id ON photos(group_id);
CREATE INDEX idx_photos_uploaded_by ON photos(uploaded_by);
CREATE INDEX idx_photos_parent_id ON photos(parent_id);
CREATE INDEX idx_photos_visibility_mode ON photos(visibility_mode);
CREATE INDEX idx_photos_created_at ON photos(created_at DESC);

-- photo_tags
CREATE INDEX idx_photo_tags_user_id ON photo_tags(user_id);

-- photo_versions
CREATE INDEX idx_photo_versions_photo_id ON photo_versions(photo_id);

-- comments
CREATE INDEX idx_comments_photo_id ON comments(photo_id);
CREATE INDEX idx_comments_user_id ON comments(user_id);
CREATE INDEX idx_comments_parent_id ON comments(parent_id);
CREATE INDEX idx_comments_created_at ON comments(created_at DESC);

-- likes
CREATE INDEX idx_likes_photo_id ON likes(photo_id);
CREATE INDEX idx_likes_user_id ON likes(user_id);

-- notifications
CREATE INDEX idx_notifications_user_id ON notifications(user_id);
CREATE INDEX idx_notifications_read_at ON notifications(read_at);
CREATE INDEX idx_notifications_created_at ON notifications(created_at DESC);

-- group_invites
CREATE INDEX idx_group_invites_token ON group_invites(token);
CREATE INDEX idx_group_invites_group_id ON group_invites(group_id);

-- photo_visibility
CREATE INDEX idx_photo_visibility_photo_id ON photo_visibility(photo_id);

-- ── 4. VIEWS ──────────────────────────────────────────────────────────────

-- Ensure we clean up any previous view definitions to prevent name/type mismatch errors
DROP VIEW IF EXISTS public.v_group_members_with_profiles CASCADE;
DROP VIEW IF EXISTS public.v_comments CASCADE;
DROP VIEW IF EXISTS public.v_photo_feed CASCADE;
DROP VIEW IF EXISTS public.v_explore_groups CASCADE;
DROP VIEW IF EXISTS public.v_album_with_cover CASCADE;

DROP VIEW IF EXISTS v_group_members_with_profiles CASCADE;
DROP VIEW IF EXISTS v_comments CASCADE;
DROP VIEW IF EXISTS v_photo_feed CASCADE;
DROP VIEW IF EXISTS v_explore_groups CASCADE;
DROP VIEW IF EXISTS v_album_with_cover CASCADE;

-- 4.1 v_album_with_cover
CREATE OR REPLACE VIEW v_album_with_cover AS
SELECT
    a.*,
    COALESCE(
        a.cover_url,
        (SELECT p.storage_path FROM photos p WHERE p.album_id = a.id ORDER BY p.created_at DESC LIMIT 1),
        NULL
    ) AS effective_cover_path
FROM albums a;

-- 4.2 v_explore_groups
CREATE OR REPLACE VIEW v_explore_groups AS
SELECT
    g.id AS group_id,
    g.name,
    g.description,
    g.cover_url,
    g.is_public,
    g.creator_id,
    p.display_name AS owner_display_name,
    p.avatar_url AS owner_avatar_url,
    'General' AS category,
    (SELECT COUNT(DISTINCT gm.user_id) FROM public.group_members gm WHERE gm.group_id = g.id AND gm.status = 'active') AS member_count,
    (
        (SELECT COUNT(DISTINCT gm.user_id) FROM public.group_members gm WHERE gm.group_id = g.id AND gm.status = 'active') +
        (SELECT COUNT(ph.id) FROM public.photos ph WHERE ph.group_id = g.id AND ph.created_at >= NOW() - INTERVAL '7 days') * 2
    )::DOUBLE PRECISION AS popularity_score,
    g.created_at,
    g.updated_at
FROM groups g
LEFT JOIN profiles p ON p.id = g.creator_id
WHERE g.is_public = TRUE;

-- 4.3 v_photo_feed
CREATE OR REPLACE VIEW v_photo_feed AS
SELECT
    p.id,
    p.album_id,
    p.group_id,
    p.storage_path,
    p.uploaded_by,
    p.caption,
    p.width,
    p.height,
    p.visibility_mode,
    p.active_version_id,
    p.edit_metadata,
    p.parent_id,
    p.like_count,
    p.comment_count,
    p.version_count,
    p.created_at,
    COALESCE(
        (SELECT pv.storage_path FROM photo_versions pv WHERE pv.id = p.active_version_id),
        p.storage_path
    ) AS display_path
FROM photos p;

-- 4.4 v_group_members_with_profiles
CREATE OR REPLACE VIEW public.v_group_members_with_profiles AS
SELECT 
    gm.id,
    gm.group_id,
    gm.user_id,
    gm.role,
    gm.status,
    gm.can_invite,
    gm.can_create_albums,
    gm.can_delete_others,
    gm.joined_at,
    p.display_name,
    p.username,
    p.avatar_url,
    p.avatar_color,
    p.avatar_letter
FROM public.group_members gm
LEFT JOIN public.profiles p ON gm.user_id = p.id;

-- 4.5 v_comments
CREATE OR REPLACE VIEW public.v_comments AS
SELECT
    c.id,
    c.photo_id,
    c.user_id,
    p.display_name,
    p.avatar_url,
    p.avatar_letter,
    p.avatar_color,
    c.content,
    c.created_at
FROM public.comments c
LEFT JOIN public.profiles p ON c.user_id = p.id;

-- ── 5. FUNCTIONS (RPC) ────────────────────────────────────────────────────

-- 5.1 handle_join_request
CREATE OR REPLACE FUNCTION handle_join_request(
    p_group_id UUID,
    p_user_id UUID,
    p_action TEXT -- 'approve' or 'reject'
) RETURNS void AS $$
BEGIN
    IF p_action = 'approve' THEN
        UPDATE group_members
        SET status = 'active', joined_at = NOW()
        WHERE group_id = p_group_id AND user_id = p_user_id AND status = 'pending_approval';

        IF NOT FOUND THEN
            RAISE EXCEPTION 'Pending membership not found for user in this group' USING ERRCODE = 'P0002';
        END IF;

        UPDATE groups SET member_count = member_count + 1 WHERE id = p_group_id;
    ELSIF p_action = 'reject' THEN
        DELETE FROM group_members
        WHERE group_id = p_group_id AND user_id = p_user_id AND status = 'pending_approval';

        IF NOT FOUND THEN
            RAISE EXCEPTION 'Pending membership not found for user in this group' USING ERRCODE = 'P0002';
        END IF;
    ELSE
        RAISE EXCEPTION 'Invalid action: must be approve or reject' USING ERRCODE = 'P0001';
    END IF;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.2 set_active_version
CREATE OR REPLACE FUNCTION set_active_version(
    p_photo_id UUID,
    p_version_id UUID DEFAULT NULL
) RETURNS void AS $$
DECLARE
    v_old_active UUID;
BEGIN
    -- Get current active version
    SELECT active_version_id INTO v_old_active FROM photos WHERE id = p_photo_id;

    -- Deactivate old version
    IF v_old_active IS NOT NULL THEN
        UPDATE photo_versions SET is_active = FALSE WHERE id = v_old_active;
    END IF;

    -- Set new active version
    IF p_version_id IS NOT NULL THEN
        UPDATE photo_versions SET is_active = TRUE WHERE id = p_version_id;
        UPDATE photos SET active_version_id = p_version_id WHERE id = p_photo_id;
    ELSE
        -- Restore original — clear active_version_id
        UPDATE photos SET active_version_id = NULL WHERE id = p_photo_id;
    END IF;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.3 transfer_group_ownership
CREATE OR REPLACE FUNCTION transfer_group_ownership(
    p_group_id UUID,
    p_new_owner_id UUID
) RETURNS void AS $$
DECLARE
    v_old_owner_id UUID;
    v_is_member BOOLEAN;
BEGIN
    -- Get current owner
    SELECT creator_id INTO v_old_owner_id FROM groups WHERE id = p_group_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Group not found' USING ERRCODE = 'P0002';
    END IF;

    -- Only current owner can transfer
    IF v_old_owner_id <> auth.uid() THEN
        RAISE EXCEPTION 'Only the current owner can transfer ownership' USING ERRCODE = 'P0001';
    END IF;

    -- Check that new owner is a member
    SELECT EXISTS(
        SELECT 1 FROM group_members
        WHERE group_id = p_group_id AND user_id = p_new_owner_id AND status = 'active'
    ) INTO v_is_member;

    IF NOT v_is_member THEN
        RAISE EXCEPTION 'New owner must be an active member of the group' USING ERRCODE = 'P0001';
    END IF;

    -- Transfer ownership
    UPDATE groups SET creator_id = p_new_owner_id WHERE id = p_group_id;

    -- Update roles
    UPDATE group_members SET role = 'member' WHERE group_id = p_group_id AND user_id = v_old_owner_id;
    UPDATE group_members SET role = 'creator' WHERE group_id = p_group_id AND user_id = p_new_owner_id;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.4 change_username
CREATE OR REPLACE FUNCTION change_username(
    p_new_username TEXT
) RETURNS void AS $$
DECLARE
    v_user_id UUID;
    v_last_changed TIMESTAMPTZ;
    v_days_remaining INT;
BEGIN
    v_user_id := auth.uid();

    -- Check cooldown (30 days)
    SELECT username_changed_at INTO v_last_changed FROM profiles WHERE id = v_user_id;

    IF v_last_changed IS NOT NULL THEN
        v_days_remaining := 30 - EXTRACT(DAY FROM NOW() - v_last_changed);
        IF v_days_remaining > 0 THEN
            RAISE EXCEPTION 'Username can only be changed once every 30 days. % days remaining.', v_days_remaining
            USING ERRCODE = 'P0001';
        END IF;
    END IF;

    -- Check uniqueness
    IF EXISTS(SELECT 1 FROM profiles WHERE username = p_new_username AND id <> v_user_id) THEN
        RAISE EXCEPTION 'Username already taken' USING ERRCODE = '23505';
    END IF;

    -- Update
    UPDATE profiles
    SET username = p_new_username, username_changed_at = NOW(), updated_at = NOW()
    WHERE id = v_user_id;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.5 join_via_invite
CREATE OR REPLACE FUNCTION join_via_invite(
    p_token TEXT
) RETURNS UUID AS $$
DECLARE
    v_invite RECORD;
    v_group_id UUID;
    v_user_id UUID;
    v_is_member BOOLEAN;
BEGIN
    v_user_id := auth.uid();

    -- Look up invite
    SELECT * INTO v_invite FROM group_invites WHERE token = p_token;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Invalid invite link' USING ERRCODE = 'P0002';
    END IF;

    IF v_invite.is_active = FALSE THEN
        RAISE EXCEPTION 'This invite link has been deactivated' USING ERRCODE = 'P0001';
    END IF;

    IF v_invite.expires_at IS NOT NULL AND v_invite.expires_at < NOW() THEN
        RAISE EXCEPTION 'This invite link has expired' USING ERRCODE = 'P0001';
    END IF;

    IF v_invite.max_uses IS NOT NULL AND v_invite.uses_count >= v_invite.max_uses THEN
        RAISE EXCEPTION 'This invite link has reached its maximum uses' USING ERRCODE = 'P0001';
    END IF;

    -- Check if already a member
    SELECT EXISTS(
        SELECT 1 FROM group_members WHERE group_id = v_invite.group_id AND user_id = v_user_id
    ) INTO v_is_member;

    IF v_is_member THEN
        RAISE EXCEPTION 'You are already a member of this group' USING ERRCODE = 'P0001';
    END IF;

    v_group_id := v_invite.group_id;

    -- Insert member (directly active for invite-based joins)
    INSERT INTO group_members (group_id, user_id, role, status, can_invite)
    VALUES (v_group_id, v_user_id, 'member', 'active', TRUE);

    -- Increment uses
    UPDATE group_invites SET uses_count = uses_count + 1 WHERE id = v_invite.id;

    -- Update member count
    UPDATE groups SET member_count = member_count + 1 WHERE id = v_group_id;

    RETURN v_group_id;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.6 generate_invite_link
CREATE OR REPLACE FUNCTION generate_invite_link(
    p_group_id UUID
) RETURNS group_invites AS $$
DECLARE
    v_invite group_invites;
BEGIN
    INSERT INTO group_invites (group_id, created_by)
    VALUES (p_group_id, auth.uid())
    RETURNING * INTO v_invite;

    RETURN v_invite;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.7 increment_photo_count
CREATE OR REPLACE FUNCTION increment_photo_count()
RETURNS TRIGGER AS $$
BEGIN
    UPDATE albums SET photo_count = photo_count + 1 WHERE id = NEW.album_id;
    UPDATE groups SET photo_count = photo_count + 1 WHERE id = NEW.group_id;
    UPDATE photos p SET version_count = (
        SELECT COUNT(*) FROM photo_versions WHERE photo_id = p.id
    ) WHERE p.id = NEW.parent_id;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.8 decrement_photo_count
CREATE OR REPLACE FUNCTION decrement_photo_count()
RETURNS TRIGGER AS $$
BEGIN
    UPDATE albums SET photo_count = GREATEST(photo_count - 1, 0) WHERE id = OLD.album_id;
    UPDATE groups SET photo_count = GREATEST(photo_count - 1, 0) WHERE id = OLD.group_id;
    RETURN OLD;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.9 increment_member_count
CREATE OR REPLACE FUNCTION increment_member_count()
RETURNS TRIGGER AS $$
BEGIN
    UPDATE groups SET member_count = member_count + 1 WHERE id = NEW.group_id;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.10 decrement_member_count
CREATE OR REPLACE FUNCTION decrement_member_count()
RETURNS TRIGGER AS $$
BEGIN
    UPDATE groups SET member_count = GREATEST(member_count - 1, 0) WHERE id = OLD.group_id;
    RETURN OLD;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.11 create_default_album
CREATE OR REPLACE FUNCTION create_default_album()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO albums (group_id, title, description, is_default)
    VALUES (NEW.id, 'عمومی | General', 'آلبوم پیش‌فرض برای همه عکس‌ها | Default album for all photos', TRUE);
    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 5.12 fn_add_creator_as_member
CREATE OR REPLACE FUNCTION fn_add_creator_as_member()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO group_members (
        group_id,
        user_id,
        role,
        status,
        can_invite,
        can_create_albums,
        can_delete_others
    ) VALUES (
        NEW.id,
        NEW.creator_id,
        'creator',
        'active',
        TRUE,
        TRUE,
        TRUE
    );
    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- ── 6. TRIGGERS ───────────────────────────────────────────────────────────

-- Clean up any previous triggers to prevent duplicate trigger errors
DROP TRIGGER IF EXISTS trg_create_default_album ON groups;
DROP TRIGGER IF EXISTS trg_t3_creator_auto_member ON groups;
DROP TRIGGER IF EXISTS trg_t4_default_album ON groups;
DROP TRIGGER IF EXISTS trg_increment_photo_count ON photos;
DROP TRIGGER IF EXISTS trg_decrement_photo_count ON photos;
DROP TRIGGER IF EXISTS trg_increment_member_count ON group_members;
DROP TRIGGER IF EXISTS trg_decrement_member_count ON group_members;
DROP TRIGGER IF EXISTS trg_profiles_updated_at ON profiles;
DROP TRIGGER IF EXISTS trg_groups_updated_at ON groups;
DROP TRIGGER IF EXISTS trg_albums_updated_at ON albums;

-- Auto-add creator as group member (Fires first alphabetically: trg_t3)
CREATE TRIGGER trg_t3_creator_auto_member
    AFTER INSERT ON groups
    FOR EACH ROW
    EXECUTE FUNCTION fn_add_creator_as_member();

-- Auto-create default album when a group is created (Fires second alphabetically: trg_t4)
CREATE TRIGGER trg_t4_default_album
    AFTER INSERT ON groups
    FOR EACH ROW
    EXECUTE FUNCTION create_default_album();

-- Auto-update photo counts
CREATE TRIGGER trg_increment_photo_count
    AFTER INSERT ON photos
    FOR EACH ROW
    EXECUTE FUNCTION increment_photo_count();

CREATE TRIGGER trg_decrement_photo_count
    AFTER DELETE ON photos
    FOR EACH ROW
    EXECUTE FUNCTION decrement_photo_count();

-- Auto-update member counts
CREATE TRIGGER trg_increment_member_count
    AFTER INSERT ON group_members
    FOR EACH ROW
    WHEN (NEW.status = 'active')
    EXECUTE FUNCTION increment_member_count();

CREATE TRIGGER trg_decrement_member_count
    AFTER DELETE ON group_members
    FOR EACH ROW
    EXECUTE FUNCTION decrement_member_count();

-- Auto-update profiles.updated_at
CREATE OR REPLACE FUNCTION update_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_profiles_updated_at
    BEFORE UPDATE ON profiles
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at();

CREATE TRIGGER trg_groups_updated_at
    BEFORE UPDATE ON groups
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at();

CREATE TRIGGER trg_albums_updated_at
    BEFORE UPDATE ON albums
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at();

-- ── 7. ROW LEVEL SECURITY (RLS) ──────────────────────────────────────────

-- 7.0 RLS HELPERS
CREATE OR REPLACE FUNCTION public.fn_is_active_member(p_group_id uuid)
RETURNS boolean
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    RETURN EXISTS (
        SELECT 1 FROM public.group_members
        WHERE group_id = p_group_id
          AND user_id  = auth.uid()
          AND status   = 'active'
    );
END;
$$;

CREATE OR REPLACE FUNCTION public.fn_is_admin_or_creator(p_group_id uuid)
RETURNS boolean
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    RETURN EXISTS (
        SELECT 1 FROM public.group_members
        WHERE group_id = p_group_id
          AND user_id  = auth.uid()
          AND status   = 'active'
          AND role IN ('admin', 'creator')
    );
END;
$$;

CREATE OR REPLACE FUNCTION public.fn_can_view_photo(p_photo_id uuid)
RETURNS boolean
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    RETURN EXISTS (
        SELECT 1
        FROM public.photos ph
        JOIN public.groups g ON g.id = ph.group_id
        LEFT JOIN public.group_members gm
            ON gm.group_id = g.id
            AND gm.user_id = auth.uid()
            AND gm.status  = 'active'
        WHERE ph.id = p_photo_id
          AND (g.is_public = TRUE OR gm.user_id IS NOT NULL)
          AND (
              ph.visibility_mode = 'all_members'
              OR (
                  ph.visibility_mode = 'select_members'
                  AND EXISTS (
                      SELECT 1 FROM public.photo_visibility pv
                      WHERE pv.photo_id = ph.id AND pv.user_id = auth.uid()
                  )
              )
              OR (
                  ph.visibility_mode = 'only_me'
                  AND ph.uploaded_by = auth.uid()
              )
          )
    );
END;
$$;


-- 7.1 profiles
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users can view their own profile" ON profiles;
DROP POLICY IF EXISTS "Users can view other profiles for search" ON profiles;
DROP POLICY IF EXISTS "Users can update their own profile" ON profiles;
DROP POLICY IF EXISTS "Users can insert their own profile" ON profiles;

CREATE POLICY "Users can view their own profile"
    ON profiles FOR SELECT
    USING (auth.uid() = id);

CREATE POLICY "Users can view other profiles for search"
    ON profiles FOR SELECT
    USING (true);

CREATE POLICY "Users can update their own profile"
    ON profiles FOR UPDATE
    USING (auth.uid() = id)
    WITH CHECK (auth.uid() = id);

CREATE POLICY "Users can insert their own profile"
    ON profiles FOR INSERT
    WITH CHECK (auth.uid() = id);

-- 7.2 groups
ALTER TABLE groups ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Members can view their groups" ON groups;
DROP POLICY IF EXISTS "Authenticated users can create groups" ON groups;
DROP POLICY IF EXISTS "Owner can update group" ON groups;
DROP POLICY IF EXISTS "Owner can delete group" ON groups;

CREATE POLICY "Members can view their groups"
    ON groups FOR SELECT
    USING (
        auth.uid() = creator_id OR
        public.fn_is_active_member(id) OR
        is_public = TRUE
    );

CREATE POLICY "Authenticated users can create groups"
    ON groups FOR INSERT
    WITH CHECK (auth.uid() = creator_id);

CREATE POLICY "Owner can update group"
    ON groups FOR UPDATE
    USING (auth.uid() = creator_id)
    WITH CHECK (auth.uid() = creator_id);

CREATE POLICY "Owner can delete group"
    ON groups FOR DELETE
    USING (auth.uid() = creator_id);

-- 7.3 group_members
ALTER TABLE group_members ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Members can view group members" ON group_members;
DROP POLICY IF EXISTS "Users can join public groups" ON group_members;
DROP POLICY IF EXISTS "Admins can manage members" ON group_members;
DROP POLICY IF EXISTS "Users can leave groups" ON group_members;
DROP POLICY IF EXISTS "Admins and creators can add members" ON group_members;

CREATE POLICY "Members can view group members"
    ON group_members FOR SELECT
    USING (
        auth.uid() IS NOT NULL
    );

CREATE POLICY "Users can join public groups"
    ON group_members FOR INSERT
    WITH CHECK (
        EXISTS(SELECT 1 FROM groups WHERE id = group_id AND is_public = TRUE)
        AND user_id = auth.uid()
    );

CREATE POLICY "Admins and creators can add members"
    ON group_members FOR INSERT
    WITH CHECK (
        public.fn_is_admin_or_creator(group_id) OR
        (user_id = auth.uid() AND EXISTS(SELECT 1 FROM groups WHERE id = group_id AND is_public = TRUE))
    );

CREATE POLICY "Admins can manage members"
    ON group_members FOR UPDATE
    USING (
        public.fn_is_admin_or_creator(group_id)
    );

CREATE POLICY "Users can leave groups"
    ON group_members FOR DELETE
    USING (user_id = auth.uid());

-- 7.4 albums
ALTER TABLE albums ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Members can view albums" ON albums;
DROP POLICY IF EXISTS "Members can create albums" ON albums;
DROP POLICY IF EXISTS "Admins can update albums" ON albums;
DROP POLICY IF EXISTS "Admins can delete albums" ON albums;

CREATE POLICY "Members can view albums"
    ON albums FOR SELECT
    USING (
        public.fn_is_active_member(group_id)
    );

CREATE POLICY "Members can create albums"
    ON albums FOR INSERT
    WITH CHECK (
        public.fn_is_active_member(group_id)
    );

CREATE POLICY "Admins can update albums"
    ON albums FOR UPDATE
    USING (
        public.fn_is_admin_or_creator(group_id)
    );

CREATE POLICY "Admins can delete albums"
    ON albums FOR DELETE
    USING (
        public.fn_is_admin_or_creator(group_id)
    );

-- 7.5 photos
ALTER TABLE photos ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Members can view photos" ON photos;
DROP POLICY IF EXISTS "Users can upload photos" ON photos;
DROP POLICY IF EXISTS "Uploader can update photo" ON photos;
DROP POLICY IF EXISTS "Admins can delete photos" ON photos;

CREATE POLICY "Members can view photos"
    ON photos FOR SELECT
    USING (
        uploaded_by = auth.uid() OR
        (
            public.fn_is_active_member(group_id) AND
            (
                visibility_mode = 'all_members' OR
                (
                    visibility_mode = 'select_members' AND
                    EXISTS (
                        SELECT 1 FROM public.photo_visibility pv
                        WHERE pv.photo_id = id AND pv.user_id = auth.uid()
                    )
                )
            )
        ) OR
        (
            EXISTS(SELECT 1 FROM groups WHERE id = group_id AND is_public = TRUE) AND
            visibility_mode = 'all_members'
        )
    );

CREATE POLICY "Users can upload photos"
    ON photos FOR INSERT
    WITH CHECK (
        uploaded_by = auth.uid() AND
        public.fn_is_active_member(group_id)
    );

CREATE POLICY "Uploader can update photo"
    ON photos FOR UPDATE
    USING (
        uploaded_by = auth.uid() OR
        public.fn_is_admin_or_creator(group_id)
    )
    WITH CHECK (
        uploaded_by = auth.uid() OR
        public.fn_is_admin_or_creator(group_id)
    );

CREATE POLICY "Admins can delete photos"
    ON photos FOR DELETE
    USING (
        uploaded_by = auth.uid() OR
        public.fn_is_admin_or_creator(group_id)
    );

-- 7.6 photo_tags
ALTER TABLE photo_tags ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Tagged users can see their tags" ON photo_tags;
DROP POLICY IF EXISTS "Users can tag in their groups" ON photo_tags;

CREATE POLICY "Tagged users can see their tags"
    ON photo_tags FOR SELECT
    USING (public.fn_can_view_photo(photo_id));

CREATE POLICY "Users can tag in their groups"
    ON photo_tags FOR INSERT
    WITH CHECK (
        tagged_by = auth.uid() AND
        public.fn_is_active_member((SELECT group_id FROM photos WHERE id = photo_id))
    );

-- 7.7 photo_versions
ALTER TABLE photo_versions ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Members can view versions" ON photo_versions;
DROP POLICY IF EXISTS "Users can create versions" ON photo_versions;

CREATE POLICY "Members can view versions"
    ON photo_versions FOR SELECT
    USING (
        public.fn_can_view_photo(photo_id)
    );

CREATE POLICY "Users can create versions"
    ON photo_versions FOR INSERT
    WITH CHECK (
        created_by = auth.uid() AND
        public.fn_can_view_photo(photo_id)
    );

-- 7.8 comments
ALTER TABLE comments ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Members can view comments" ON comments;
DROP POLICY IF EXISTS "Users can comment" ON comments;
DROP POLICY IF EXISTS "Users can delete own comments" ON comments;

CREATE POLICY "Members can view comments"
    ON comments FOR SELECT
    USING (
        public.fn_can_view_photo(photo_id)
    );

CREATE POLICY "Users can comment"
    ON comments FOR INSERT
    WITH CHECK (
        user_id = auth.uid() AND
        public.fn_can_view_photo(photo_id)
    );

CREATE POLICY "Users can delete own comments"
    ON comments FOR DELETE
    USING (
        user_id = auth.uid() OR
        public.fn_is_admin_or_creator((SELECT group_id FROM photos WHERE id = photo_id))
    );

-- 7.9 likes
ALTER TABLE likes ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Members can view likes" ON likes;
DROP POLICY IF EXISTS "Users can like" ON likes;
DROP POLICY IF EXISTS "Users can unlike" ON likes;

CREATE POLICY "Members can view likes"
    ON likes FOR SELECT
    USING (
        public.fn_can_view_photo(photo_id)
    );

CREATE POLICY "Users can like"
    ON likes FOR INSERT
    WITH CHECK (
        user_id = auth.uid() AND
        public.fn_can_view_photo(photo_id)
    );

CREATE POLICY "Users can unlike"
    ON likes FOR DELETE
    USING (user_id = auth.uid());

-- 7.10 photo_visibility
ALTER TABLE photo_visibility ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users can see their visibility entries" ON photo_visibility;
DROP POLICY IF EXISTS "Uploader can manage visibility" ON photo_visibility;
DROP POLICY IF EXISTS "Uploader can delete visibility" ON photo_visibility;

CREATE POLICY "Users can see their visibility entries"
    ON photo_visibility FOR SELECT
    USING (public.fn_can_view_photo(photo_id));

CREATE POLICY "Uploader can manage visibility"
    ON photo_visibility FOR INSERT
    WITH CHECK (
        EXISTS(SELECT 1 FROM photos WHERE id = photo_id AND uploaded_by = auth.uid())
    );

CREATE POLICY "Uploader can delete visibility"
    ON photo_visibility FOR DELETE
    USING (
        EXISTS(SELECT 1 FROM photos WHERE id = photo_id AND uploaded_by = auth.uid())
    );

-- 7.11 notifications
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users can view their notifications" ON notifications;
DROP POLICY IF EXISTS "System can insert notifications" ON notifications;
DROP POLICY IF EXISTS "Users can mark notifications as read" ON notifications;

CREATE POLICY "Users can view their notifications"
    ON notifications FOR SELECT
    USING (user_id = auth.uid());

CREATE POLICY "System can insert notifications"
    ON notifications FOR INSERT
    WITH CHECK (true);

CREATE POLICY "Users can mark notifications as read"
    ON notifications FOR UPDATE
    USING (user_id = auth.uid())
    WITH CHECK (user_id = auth.uid());

-- 7.12 group_invites
ALTER TABLE group_invites ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Members can view invites" ON group_invites;
DROP POLICY IF EXISTS "Members can create invites" ON group_invites;
DROP POLICY IF EXISTS "Admins can manage invites" ON group_invites;

CREATE POLICY "Members can view invites"
    ON group_invites FOR SELECT
    USING (
        public.fn_is_active_member(group_id)
    );

CREATE POLICY "Members can create invites"
    ON group_invites FOR INSERT
    WITH CHECK (
        auth.uid() = created_by AND
        public.fn_is_admin_or_creator(group_id)
    );

CREATE POLICY "Admins can manage invites"
    ON group_invites FOR UPDATE
    USING (
        public.fn_is_admin_or_creator(group_id)
    );

-- ── 8. STORAGE BUCKETS ───────────────────────────────────────────────────

INSERT INTO storage.buckets (id, name, public) VALUES ('photos', 'photos', true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO storage.buckets (id, name, public) VALUES ('avatars', 'avatars', true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO storage.buckets (id, name, public) VALUES ('covers', 'covers', true)
ON CONFLICT (id) DO NOTHING;

-- Storage RLS policies

DROP POLICY IF EXISTS "Members can upload photos" ON storage.objects;
DROP POLICY IF EXISTS "Anyone can view photos" ON storage.objects;
DROP POLICY IF EXISTS "Owners can update their uploads" ON storage.objects;
DROP POLICY IF EXISTS "Owners can delete their uploads" ON storage.objects;

CREATE POLICY "Members can upload photos"
    ON storage.objects FOR INSERT
    WITH CHECK (
        bucket_id IN ('photos', 'avatars', 'covers') AND
        auth.role() = 'authenticated'
    );

CREATE POLICY "Anyone can view photos"
    ON storage.objects FOR SELECT
    USING (bucket_id IN ('photos', 'avatars', 'covers'));

CREATE POLICY "Owners can update their uploads"
    ON storage.objects FOR UPDATE
    USING (
        bucket_id IN ('photos', 'avatars', 'covers') AND
        auth.role() = 'authenticated'
    )
    WITH CHECK (
        bucket_id IN ('photos', 'avatars', 'covers') AND
        auth.role() = 'authenticated'
    );

CREATE POLICY "Owners can delete their uploads"
    ON storage.objects FOR DELETE
    USING (
        bucket_id IN ('photos', 'avatars', 'covers') AND
        auth.role() = 'authenticated'
    );

-- ── END OF SCHEMA ─────────────────────────────────────────────────────────
