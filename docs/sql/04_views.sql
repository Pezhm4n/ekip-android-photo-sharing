-- =============================================================================
-- 👁️  EKIP DATABASE — PART 4: VIEWS
-- =============================================================================
-- Run after Part 3
-- Execution Order: 4 of 5
-- =============================================================================

-- Clean up any previous views to prevent name/type mismatch errors
DROP VIEW IF EXISTS public.v_group_members_with_profiles CASCADE;
DROP VIEW IF EXISTS public.v_comments CASCADE;
DROP VIEW IF EXISTS public.v_photo_feed CASCADE;
DROP VIEW IF EXISTS public.v_explore_groups CASCADE;
DROP VIEW IF EXISTS public.v_album_with_cover CASCADE;

-- ---------------------------------------------------------------------------
-- VIEW 1: Albums with their cover or most recently uploaded photo
-- ---------------------------------------------------------------------------
CREATE OR REPLACE VIEW public.v_album_with_cover AS
SELECT
    a.*,
    COALESCE(
        a.cover_url,
        (SELECT p.storage_path FROM public.photos p WHERE p.album_id = a.id ORDER BY p.created_at DESC LIMIT 1),
        NULL
    ) AS effective_cover_path
FROM public.albums a;


-- ---------------------------------------------------------------------------
-- VIEW 2: Explore Groups (Public groups with popularity score)
-- ---------------------------------------------------------------------------
CREATE OR REPLACE VIEW public.v_explore_groups AS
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
FROM public.groups g
LEFT JOIN public.profiles p ON p.id = g.creator_id
WHERE g.is_public = TRUE;


-- ---------------------------------------------------------------------------
-- VIEW 3: Photo Feed (Returns original photos with active display paths)
-- ---------------------------------------------------------------------------
CREATE OR REPLACE VIEW public.v_photo_feed AS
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
        (SELECT pv.storage_path FROM public.photo_versions pv WHERE pv.id = p.active_version_id),
        p.storage_path
    ) AS display_path
FROM public.photos p;


-- ---------------------------------------------------------------------------
-- VIEW 4: Group members with profiles
-- ---------------------------------------------------------------------------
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


-- ---------------------------------------------------------------------------
-- VIEW 5: Comments with user profiles
-- ---------------------------------------------------------------------------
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
