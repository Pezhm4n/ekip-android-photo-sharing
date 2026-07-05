-- =============================================================================
-- ⚙️  EKIP DATABASE — PART 2: TRIGGERS & BUSINESS LOGIC
-- =============================================================================
-- Run after Part 1
-- Execution Order: 2 of 5
-- =============================================================================

-- ---------------------------------------------------------------------------
-- T1: Create profile automatically after Auth signup
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_username     TEXT;
    v_display_name TEXT;
    v_base         TEXT;
    v_counter      INT := 0;
    v_avatar_letter TEXT;
    v_avatar_color  INT;
BEGIN
    -- Extract display name or fallback
    v_display_name := COALESCE(
        NULLIF(TRIM(new.raw_user_meta_data->>'display_name'), ''),
        NULLIF(TRIM(new.raw_user_meta_data->>'full_name'),    ''),
        'Ekip Member'
    );

    -- Base username
    v_base := COALESCE(
        NULLIF(TRIM(new.raw_user_meta_data->>'username'), ''),
        LOWER(SPLIT_PART(COALESCE(new.email, ''), '@', 1)),
        'user'
    );
    v_base := REGEXP_REPLACE(v_base, '[^a-z0-9_]', '', 'g');
    IF LENGTH(v_base) < 3 THEN
        v_base := 'user_' || SUBSTR(REPLACE(new.id::text, '-', ''), 1, 6);
    END IF;

    -- Ensure unique username
    v_username := v_base;
    LOOP
        EXIT WHEN NOT EXISTS (SELECT 1 FROM public.profiles WHERE username = v_username);
        v_counter  := v_counter + 1;
        v_username := v_base || v_counter::TEXT;
    END LOOP;

    -- Generate avatar letter and random color index (e.g. 0 to 9)
    v_avatar_letter := UPPER(SUBSTRING(v_display_name FROM 1 FOR 1));
    v_avatar_color := FLOOR(RANDOM() * 10)::INT;

    INSERT INTO public.profiles (
        id, 
        username, 
        display_name, 
        email, 
        avatar_letter, 
        avatar_color, 
        language_pref
    )
    VALUES (
        new.id,
        v_username,
        v_display_name,
        COALESCE(new.email, ''),
        v_avatar_letter,
        v_avatar_color,
        LOWER(COALESCE(new.raw_user_meta_data->>'language_pref', 'fa'))
    );

    RETURN new;
END;
$$;

DROP TRIGGER IF EXISTS trg_t1_new_user_profile ON auth.users;
CREATE TRIGGER trg_t1_new_user_profile
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.fn_handle_new_user();


-- ---------------------------------------------------------------------------
-- T2: Limit groups per creator (Max 10)
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_check_group_creation_limit()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = public
AS $$
DECLARE
    v_count INT;
END;
$$;

-- Actually let's write a complete real body
CREATE OR REPLACE FUNCTION public.fn_check_group_creation_limit()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = public
AS $$
DECLARE
    v_count INT;
BEGIN
    SELECT COUNT(*) INTO v_count
    FROM public.groups
    WHERE creator_id = NEW.creator_id;

    IF v_count >= 10 THEN
        RAISE EXCEPTION
            USING
                MESSAGE  = 'GROUP_LIMIT_EXCEEDED',
                DETAIL   = 'Each user can create at most 10 groups.',
                HINT     = 'Delete an existing group before creating a new one.',
                ERRCODE  = 'P0001';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_t2_group_creation_limit ON public.groups;
CREATE TRIGGER trg_t2_group_creation_limit
    BEFORE INSERT ON public.groups
    FOR EACH ROW EXECUTE FUNCTION public.fn_check_group_creation_limit();


-- ---------------------------------------------------------------------------
-- T3: Creator automatically added as group member with role 'creator'
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_add_creator_as_member()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    INSERT INTO public.group_members (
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
$$;

DROP TRIGGER IF EXISTS trg_t3_creator_auto_member ON public.groups;
CREATE TRIGGER trg_t3_creator_auto_member
    AFTER INSERT ON public.groups
    FOR EACH ROW EXECUTE FUNCTION public.fn_add_creator_as_member();


-- ---------------------------------------------------------------------------
-- T4: Automatically create default album 'General' when group is created
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_create_default_album()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    INSERT INTO public.albums (group_id, title, is_default)
    VALUES (NEW.id, 'General', TRUE);
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_t4_default_album ON public.groups;
CREATE TRIGGER trg_t4_default_album
    AFTER INSERT ON public.groups
    FOR EACH ROW EXECUTE FUNCTION public.fn_create_default_album();


-- ---------------------------------------------------------------------------
-- T5: Limit of 50 members for private groups
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_check_member_limit()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = public
AS $$
DECLARE
    v_is_public  BOOLEAN;
    v_count      INT;
BEGIN
    IF NEW.status <> 'active' THEN
        RETURN NEW;
    END IF;

    SELECT is_public INTO v_is_public
    FROM public.groups
    WHERE id = NEW.group_id;

    IF NOT v_is_public THEN
        SELECT COUNT(*) INTO v_count
        FROM public.group_members
        WHERE group_id = NEW.group_id
          AND status = 'active';

        IF v_count >= 50 THEN
            RAISE EXCEPTION
                USING
                    MESSAGE = 'MEMBER_LIMIT_EXCEEDED',
                    DETAIL  = 'Private groups can have at most 50 active members.',
                    ERRCODE = 'P0001';
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_t5_member_limit ON public.group_members;
CREATE TRIGGER trg_t5_member_limit
    BEFORE INSERT ON public.group_members
    FOR EACH ROW EXECUTE FUNCTION public.fn_check_member_limit();

DROP TRIGGER IF EXISTS trg_t5b_member_limit_on_update ON public.group_members;
CREATE TRIGGER trg_t5b_member_limit_on_update
    BEFORE UPDATE OF status ON public.group_members
    FOR EACH ROW
    WHEN (OLD.status = 'pending_approval' AND NEW.status = 'active')
    EXECUTE FUNCTION public.fn_check_member_limit();


-- ---------------------------------------------------------------------------
-- T6: Validate album creation permission
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_check_album_permission()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = public
AS $$
DECLARE
    v_is_public     BOOLEAN;
    v_role          TEXT;
    v_can_create    BOOLEAN;
BEGIN
    SELECT g.is_public, gm.role, gm.can_create_albums
    INTO   v_is_public, v_role, v_can_create
    FROM   public.groups g
    LEFT   JOIN public.group_members gm
           ON  gm.group_id = g.id
           AND gm.user_id  = auth.uid()
           AND gm.status   = 'active'
    WHERE  g.id = NEW.group_id;

    -- If group is private and user is not a member, reject
    IF NOT v_is_public AND v_role IS NULL THEN
        RAISE EXCEPTION USING MESSAGE = 'NOT_A_MEMBER', ERRCODE = 'P0001';
    END IF;

    -- In public groups, only admin/creator can create albums by default
    IF v_is_public THEN
        IF v_role = 'member' THEN
            RAISE EXCEPTION
                USING MESSAGE = 'INSUFFICIENT_ROLE', ERRCODE = 'P0001',
                      DETAIL  = 'Only creator or admin can create albums in public groups.';
        END IF;
        IF v_role = 'admin' AND NOT v_can_create THEN
            RAISE EXCEPTION
                USING MESSAGE = 'ALBUM_PERMISSION_DENIED', ERRCODE = 'P0001';
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_t6_album_permission ON public.albums;
CREATE TRIGGER trg_t6_album_permission
    BEFORE INSERT ON public.albums
    FOR EACH ROW EXECUTE FUNCTION public.fn_check_album_permission();


-- ---------------------------------------------------------------------------
-- T7: Photo tags access check
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_validate_photo_tag()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = public
AS $$
DECLARE
    v_visibility_mode TEXT;
    v_group_id        UUID;
    v_has_access      BOOLEAN := FALSE;
BEGIN
    SELECT visibility_mode, group_id
    INTO   v_visibility_mode, v_group_id
    FROM   public.photos
    WHERE  id = NEW.photo_id;

    CASE v_visibility_mode
        WHEN 'all_members' THEN
            v_has_access := EXISTS (
                SELECT 1 FROM public.group_members
                WHERE group_id = v_group_id
                  AND user_id  = NEW.user_id
                  AND status   = 'active'
            );

        WHEN 'select_members' THEN
            v_has_access := EXISTS (
                SELECT 1 FROM public.photo_visibility
                WHERE photo_id = NEW.photo_id
                  AND user_id  = NEW.user_id
            );

        WHEN 'only_me' THEN
            v_has_access := (NEW.user_id = auth.uid());
    END CASE;

    IF NOT v_has_access THEN
        RAISE EXCEPTION
            USING MESSAGE = 'USER_HAS_NO_ACCESS_TO_PHOTO',
                  DETAIL  = 'You cannot tag a user who does not have access to view this photo.',
                  ERRCODE = 'P0001';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_t7_validate_photo_tag ON public.photo_tags;
CREATE TRIGGER trg_t7_validate_photo_tag
    BEFORE INSERT ON public.photo_tags
    FOR EACH ROW EXECUTE FUNCTION public.fn_validate_photo_tag();


-- ---------------------------------------------------------------------------
-- T8: Notification creation triggers
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_notify_photo_upload()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_actor_name    TEXT;
    v_actor_avatar  TEXT;
    v_member        RECORD;
BEGIN
    -- Get actor profile details
    SELECT display_name, avatar_url INTO v_actor_name, v_actor_avatar
    FROM public.profiles WHERE id = NEW.uploaded_by;

    -- Send notifications to active group members (except uploader)
    FOR v_member IN 
        SELECT user_id FROM public.group_members 
        WHERE group_id = NEW.group_id AND status = 'active' AND user_id <> NEW.uploaded_by
    LOOP
        INSERT INTO public.notifications (user_id, actor_id, actor_name, actor_avatar, type, entity_type, entity_id, body)
        VALUES (
            v_member.user_id,
            NEW.uploaded_by,
            v_actor_name,
            v_actor_avatar,
            'photo_upload',
            'photo',
            NEW.id::TEXT,
            'A new photo was uploaded to the group.'
        );
    END LOOP;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_t8_notify_photo_upload ON public.photos;
CREATE TRIGGER trg_t8_notify_photo_upload
    AFTER INSERT ON public.photos
    FOR EACH ROW
    WHEN (NEW.parent_id IS NULL) -- Only for original uploads
    EXECUTE FUNCTION public.fn_notify_photo_upload();
