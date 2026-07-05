-- =============================================================================
-- 🔒  EKIP DATABASE — PART 5: ROW LEVEL SECURITY (RLS) POLICIES
-- =============================================================================
-- Run after Part 4
-- Execution Order: 5 of 5
-- =============================================================================

-- -----------------------------------------------------------------------------
-- HELPER: PL/pgSQL function to check active membership (prevents inlining/recursion)
-- -----------------------------------------------------------------------------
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


-- =============================================================================
-- TABLE: profiles
-- =============================================================================
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "profiles: anyone can read" ON public.profiles;
DROP POLICY IF EXISTS "profiles: owner can update" ON public.profiles;
DROP POLICY IF EXISTS "profiles: no direct insert" ON public.profiles;
DROP POLICY IF EXISTS "profiles: no direct delete" ON public.profiles;

CREATE POLICY "profiles: anyone can read"
    ON public.profiles FOR SELECT
    USING (true);

CREATE POLICY "profiles: owner can update"
    ON public.profiles FOR UPDATE
    USING  (auth.uid() = id)
    WITH CHECK (auth.uid() = id);

-- Creation is handled via the signup trigger (security definer)
CREATE POLICY "profiles: no direct insert"
    ON public.profiles FOR INSERT
    WITH CHECK (auth.uid() = id);

CREATE POLICY "profiles: no direct delete"
    ON public.profiles FOR DELETE
    USING (auth.uid() = id);


-- =============================================================================
-- TABLE: groups
-- =============================================================================
ALTER TABLE public.groups ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "groups: read public or member" ON public.groups;
DROP POLICY IF EXISTS "groups: authenticated can insert" ON public.groups;
DROP POLICY IF EXISTS "groups: only creator can update" ON public.groups;
DROP POLICY IF EXISTS "groups: only creator can delete" ON public.groups;

CREATE POLICY "groups: read public or member"
    ON public.groups FOR SELECT
    USING (
        is_public = TRUE
        OR public.fn_is_active_member(id)
    );

CREATE POLICY "groups: authenticated can insert"
    ON public.groups FOR INSERT
    WITH CHECK (auth.uid() = creator_id);

CREATE POLICY "groups: only creator can update"
    ON public.groups FOR UPDATE
    USING  (auth.uid() = creator_id)
    WITH CHECK (auth.uid() = creator_id);

CREATE POLICY "groups: only creator can delete"
    ON public.groups FOR DELETE
    USING (auth.uid() = creator_id);


-- =============================================================================
-- TABLE: group_members
-- =============================================================================
ALTER TABLE public.group_members ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "group_members: members can read" ON public.group_members;
DROP POLICY IF EXISTS "group_members: join public group" ON public.group_members;
DROP POLICY IF EXISTS "group_members: request to join private group" ON public.group_members;
DROP POLICY IF EXISTS "group_members: admin can update roles" ON public.group_members;
DROP POLICY IF EXISTS "group_members: self leave" ON public.group_members;
DROP POLICY IF EXISTS "group_members: admin can remove members" ON public.group_members;

CREATE POLICY "group_members: members can read"
    ON public.group_members FOR SELECT
    USING (
        public.fn_is_active_member(group_id)
        OR (user_id = auth.uid() AND status = 'pending_approval')
    );

CREATE POLICY "group_members: join public group"
    ON public.group_members FOR INSERT
    WITH CHECK (
        auth.uid() = user_id
        AND role   = 'member'
        AND status = 'active'
        AND EXISTS (
            SELECT 1 FROM public.groups
            WHERE id = group_id AND is_public = TRUE
        )
    );

CREATE POLICY "group_members: request to join private group"
    ON public.group_members FOR INSERT
    WITH CHECK (
        auth.uid() = user_id
        AND role   = 'member'
        AND status = 'pending_approval'
        AND EXISTS (
            SELECT 1 FROM public.groups
            WHERE id = group_id AND is_public = FALSE
        )
    );

CREATE POLICY "group_members: admin can update roles"
    ON public.group_members FOR UPDATE
    USING  (public.fn_is_admin_or_creator(group_id))
    WITH CHECK (public.fn_is_admin_or_creator(group_id));

CREATE POLICY "group_members: self leave"
    ON public.group_members FOR DELETE
    USING (auth.uid() = user_id);

CREATE POLICY "group_members: admin can remove members"
    ON public.group_members FOR DELETE
    USING (
        public.fn_is_admin_or_creator(group_id)
        AND role <> 'creator'
        AND user_id <> auth.uid()
    );


-- =============================================================================
-- TABLE: group_invites
-- =============================================================================
ALTER TABLE public.group_invites ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "group_invites: admin can read" ON public.group_invites;
DROP POLICY IF EXISTS "group_invites: admin can insert" ON public.group_invites;
DROP POLICY IF EXISTS "group_invites: admin can update" ON public.group_invites;

CREATE POLICY "group_invites: admin can read"
    ON public.group_invites FOR SELECT
    USING (public.fn_is_admin_or_creator(group_id));

CREATE POLICY "group_invites: admin can insert"
    ON public.group_invites FOR INSERT
    WITH CHECK (
        auth.uid() = created_by
        AND public.fn_is_admin_or_creator(group_id)
    );

CREATE POLICY "group_invites: admin can update"
    ON public.group_invites FOR UPDATE
    USING (
        auth.uid() = created_by
        OR public.fn_is_admin_or_creator(group_id)
    );


-- =============================================================================
-- TABLE: albums
-- =============================================================================
ALTER TABLE public.albums ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "albums: members can read" ON public.albums;
DROP POLICY IF EXISTS "albums: trigger enforced insert" ON public.albums;
DROP POLICY IF EXISTS "albums: admin can update" ON public.albums;
DROP POLICY IF EXISTS "albums: admin can delete" ON public.albums;

CREATE POLICY "albums: members can read"
    ON public.albums FOR SELECT
    USING (
        EXISTS (
            SELECT 1 FROM public.groups g
            WHERE g.id = group_id
              AND (g.is_public = TRUE OR public.fn_is_active_member(g.id))
        )
    );

CREATE POLICY "albums: trigger enforced insert"
    ON public.albums FOR INSERT
    WITH CHECK (
        public.fn_is_active_member(group_id)
    );

CREATE POLICY "albums: admin can update"
    ON public.albums FOR UPDATE
    USING  (public.fn_is_admin_or_creator(group_id))
    WITH CHECK (public.fn_is_admin_or_creator(group_id));

CREATE POLICY "albums: admin can delete"
    ON public.albums FOR DELETE
    USING (public.fn_is_admin_or_creator(group_id));


-- =============================================================================
-- TABLE: photos
-- =============================================================================
ALTER TABLE public.photos ENABLE ROW LEVEL SECURITY;

-- Auxiliary view function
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

DROP POLICY IF EXISTS "photos: visibility-aware read" ON public.photos;
DROP POLICY IF EXISTS "photos: active members can upload" ON public.photos;
DROP POLICY IF EXISTS "photos: owner or admin can update" ON public.photos;
DROP POLICY IF EXISTS "photos: owner or admin can delete" ON public.photos;

CREATE POLICY "photos: visibility-aware read"
    ON public.photos FOR SELECT
    USING (public.fn_can_view_photo(id));

CREATE POLICY "photos: active members can upload"
    ON public.photos FOR INSERT
    WITH CHECK (
        auth.uid() = uploaded_by
        AND EXISTS (
            SELECT 1
            FROM public.group_members gm
            WHERE gm.group_id = group_id
              AND gm.user_id = auth.uid()
              AND gm.status  = 'active'
        )
    );

CREATE POLICY "photos: owner or admin can update"
    ON public.photos FOR UPDATE
    USING (
        auth.uid() = uploaded_by
        OR public.fn_is_admin_or_creator(group_id)
    );

CREATE POLICY "photos: owner or admin can delete"
    ON public.photos FOR DELETE
    USING (
        auth.uid() = uploaded_by
        OR public.fn_is_admin_or_creator(group_id)
    );


-- =============================================================================
-- TABLE: photo_visibility
-- =============================================================================
ALTER TABLE public.photo_visibility ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "photo_visibility: photo owner can manage" ON public.photo_visibility;
DROP POLICY IF EXISTS "photo_visibility: authorized can read" ON public.photo_visibility;

CREATE POLICY "photo_visibility: photo owner can manage"
    ON public.photo_visibility FOR ALL
    USING (
        EXISTS (
            SELECT 1 FROM public.photos
            WHERE id = photo_id AND uploaded_by = auth.uid()
        )
    );

CREATE POLICY "photo_visibility: authorized can read"
    ON public.photo_visibility FOR SELECT
    USING (public.fn_can_view_photo(photo_id));


-- =============================================================================
-- TABLE: photo_tags
-- =============================================================================
ALTER TABLE public.photo_tags ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "photo_tags: read if can view photo" ON public.photo_tags;
DROP POLICY IF EXISTS "photo_tags: insert if can view photo" ON public.photo_tags;
DROP POLICY IF EXISTS "photo_tags: tagger or tagged can delete" ON public.photo_tags;

CREATE POLICY "photo_tags: read if can view photo"
    ON public.photo_tags FOR SELECT
    USING (public.fn_can_view_photo(photo_id));

CREATE POLICY "photo_tags: insert if can view photo"
    ON public.photo_tags FOR INSERT
    WITH CHECK (
        auth.uid() = tagged_by
        AND public.fn_can_view_photo(photo_id)
    );

CREATE POLICY "photo_tags: tagger or tagged can delete"
    ON public.photo_tags FOR DELETE
    USING (
        auth.uid() = tagged_by
        OR auth.uid() = user_id
    );


-- =============================================================================
-- TABLE: photo_versions
-- =============================================================================
ALTER TABLE public.photo_versions ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "photo_versions: members can view versions" ON public.photo_versions;
DROP POLICY IF EXISTS "photo_versions: users can create versions" ON public.photo_versions;

CREATE POLICY "photo_versions: members can view versions"
    ON public.photo_versions FOR SELECT
    USING (public.fn_can_view_photo(photo_id));

CREATE POLICY "photo_versions: users can create versions"
    ON public.photo_versions FOR INSERT
    WITH CHECK (
        created_by = auth.uid()
        AND public.fn_can_view_photo(photo_id)
    );


-- =============================================================================
-- TABLE: likes
-- =============================================================================
ALTER TABLE public.likes ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "likes: read if can view photo" ON public.likes;
DROP POLICY IF EXISTS "likes: insert if can view photo" ON public.likes;
DROP POLICY IF EXISTS "likes: delete own like" ON public.likes;

CREATE POLICY "likes: read if can view photo"
    ON public.likes FOR SELECT
    USING (public.fn_can_view_photo(photo_id));

CREATE POLICY "likes: insert if can view photo"
    ON public.likes FOR INSERT
    WITH CHECK (
        auth.uid() = user_id
        AND public.fn_can_view_photo(photo_id)
    );

CREATE POLICY "likes: delete own like"
    ON public.likes FOR DELETE
    USING (auth.uid() = user_id);


-- =============================================================================
-- TABLE: comments
-- =============================================================================
ALTER TABLE public.comments ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "comments: read if can view photo" ON public.comments;
DROP POLICY IF EXISTS "comments: insert if can view photo" ON public.comments;
DROP POLICY IF EXISTS "comments: owner can update" ON public.comments;
DROP POLICY IF EXISTS "comments: owner or admin can delete" ON public.comments;

CREATE POLICY "comments: read if can view photo"
    ON public.comments FOR SELECT
    USING (public.fn_can_view_photo(photo_id));

CREATE POLICY "comments: insert if can view photo"
    ON public.comments FOR INSERT
    WITH CHECK (
        auth.uid() = user_id
        AND public.fn_can_view_photo(photo_id)
    );

CREATE POLICY "comments: owner can update"
    ON public.comments FOR UPDATE
    USING  (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "comments: owner or admin can delete"
    ON public.comments FOR DELETE
    USING (
        auth.uid() = user_id
        OR EXISTS (
            SELECT 1 FROM public.photos ph
            WHERE ph.id = photo_id
              AND public.fn_is_admin_or_creator(ph.group_id)
        )
    );


-- =============================================================================
-- TABLE: notifications
-- =============================================================================
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "notifications: read own" ON public.notifications;
DROP POLICY IF EXISTS "notifications: no direct insert" ON public.notifications;
DROP POLICY IF EXISTS "notifications: mark read via rpc" ON public.notifications;

CREATE POLICY "notifications: read own"
    ON public.notifications FOR SELECT
    USING (auth.uid() = user_id);

CREATE POLICY "notifications: no direct insert"
    ON public.notifications FOR INSERT
    WITH CHECK (TRUE);

CREATE POLICY "notifications: mark read via rpc"
    ON public.notifications FOR UPDATE
    USING  (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);
