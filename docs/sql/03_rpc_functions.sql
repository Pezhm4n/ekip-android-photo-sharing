-- =============================================================================
-- 🔧  EKIP DATABASE — PART 3: RPC FUNCTIONS (Call from client)
-- =============================================================================
-- Run after Part 2
-- Execution Order: 3 of 5
-- =============================================================================


-- ---------------------------------------------------------------------------
-- RPC 1: Transfer group ownership
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.transfer_group_ownership(
    p_group_id      uuid,
    p_new_owner_id  uuid
)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_current_creator UUID;
BEGIN
    -- 1. Identify current creator and lock row
    SELECT creator_id INTO v_current_creator
    FROM   public.groups
    WHERE  id = p_group_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION using MESSAGE = 'GROUP_NOT_FOUND', ERRCODE = 'P0002';
    END IF;

    -- 2. Only current creator can transfer ownership
    IF v_current_creator <> auth.uid() THEN
        RAISE EXCEPTION using MESSAGE = 'PERMISSION_DENIED',
                              DETAIL  = 'Only the current creator can transfer ownership.',
                              ERRCODE = 'P0001';
    END IF;

    -- 3. New owner must be an active member of the group
    IF NOT EXISTS (
        SELECT 1 FROM public.group_members
        WHERE  group_id = p_group_id
          AND  user_id  = p_new_owner_id
          AND  status   = 'active'
    ) THEN
        RAISE EXCEPTION using MESSAGE = 'NEW_OWNER_NOT_MEMBER', ERRCODE = 'P0001';
    END IF;

    -- 4. Cannot transfer to yourself
    IF p_new_owner_id = v_current_creator THEN
        RAISE EXCEPTION using MESSAGE = 'SAME_OWNER', ERRCODE = 'P0001';
    END IF;

    -- 5. Old Creator -> admin
    UPDATE public.group_members
    SET    role = 'admin',
           can_invite        = TRUE,
           can_create_albums = TRUE,
           can_delete_others = TRUE
    WHERE  group_id = p_group_id
      AND  user_id  = v_current_creator;

    -- 6. New Creator -> creator
    UPDATE public.group_members
    SET    role = 'creator',
           can_invite        = TRUE,
           can_create_albums = TRUE,
           can_delete_others = TRUE
    WHERE  group_id = p_group_id
      AND  user_id  = p_new_owner_id;

    -- 7. Update creator_id in groups table
    UPDATE public.groups
    SET    creator_id = p_new_owner_id,
           updated_at = NOW()
    WHERE  id = p_group_id;

END;
$$;


-- ---------------------------------------------------------------------------
-- RPC 2: Join group via invite link token
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.join_via_invite(p_token text)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_invite    RECORD;
    v_group     RECORD;
    v_user_id   UUID := auth.uid();
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION using MESSAGE = 'UNAUTHENTICATED', ERRCODE = 'P0001';
    END IF;

    -- 1. Look up active invite
    SELECT * INTO v_invite
    FROM   public.group_invites
    WHERE  token     = p_token
      AND  is_active = TRUE
      AND  (expires_at IS NULL OR expires_at > NOW())
      AND  (max_uses  IS NULL OR uses_count < max_uses)
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION using MESSAGE = 'INVITE_INVALID_OR_EXPIRED', ERRCODE = 'P0001';
    END IF;

    -- 2. Group info
    SELECT * INTO v_group
    FROM   public.groups
    WHERE  id = v_invite.group_id;

    -- 3. Already a member?
    IF EXISTS (
        SELECT 1 FROM public.group_members
        WHERE group_id = v_invite.group_id AND user_id = v_user_id
    ) THEN
        RETURN jsonb_build_object('status', 'already_member', 'group_id', v_invite.group_id);
    END IF;

    -- 4. Add member (default active)
    INSERT INTO public.group_members (group_id, user_id, role, status, can_invite)
    VALUES (v_invite.group_id, v_user_id, 'member', 'active', TRUE);

    -- 5. Increment usage count
    UPDATE public.group_invites
    SET    uses_count = uses_count + 1
    WHERE  id = v_invite.id;

    -- 6. Add notification to group owner/creator
    INSERT INTO public.notifications (user_id, actor_id, type, entity_type, entity_id)
    VALUES (v_group.creator_id, v_user_id, 'group_join', 'group', v_invite.group_id::TEXT);

    RETURN jsonb_build_object('status', 'joined', 'group_id', v_invite.group_id);
END;
$$;


-- ---------------------------------------------------------------------------
-- RPC 3: Approve or reject join request
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.handle_join_request(
    p_group_id      uuid,
    p_applicant_id  uuid,
    p_action        text    -- 'approve' | 'reject'
)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_caller_role TEXT;
BEGIN
    -- 1. Verify caller is creator or admin
    SELECT role INTO v_caller_role
    FROM   public.group_members
    WHERE  group_id = p_group_id
      AND  user_id  = auth.uid()
      AND  status   = 'active';

    IF v_caller_role NOT IN ('creator', 'admin') THEN
        RAISE EXCEPTION using MESSAGE = 'PERMISSION_DENIED', ERRCODE = 'P0001';
    END IF;

    IF p_action = 'approve' THEN
        UPDATE public.group_members
        SET    status = 'active', joined_at = NOW()
        WHERE  group_id = p_group_id
          AND  user_id  = p_applicant_id
          AND  status   = 'pending_approval';

        IF NOT FOUND THEN
            RAISE EXCEPTION 'Pending membership not found' USING ERRCODE = 'P0002';
        END IF;

        UPDATE public.groups SET member_count = member_count + 1 WHERE id = p_group_id;

    ELSIF p_action = 'reject' THEN
        DELETE FROM public.group_members
        WHERE  group_id = p_group_id
          AND  user_id  = p_applicant_id
          AND  status   = 'pending_approval';

        IF NOT FOUND THEN
            RAISE EXCEPTION 'Pending membership not found' USING ERRCODE = 'P0002';
        END IF;
    ELSE
        RAISE EXCEPTION using MESSAGE = 'INVALID_ACTION', ERRCODE = 'P0001';
    END IF;
END;
$$;


-- ---------------------------------------------------------------------------
-- RPC 4: Set active photo version
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.set_active_version(
    p_photo_id          uuid,
    p_version_id        uuid DEFAULT NULL
)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_old_active UUID;
BEGIN
    -- Get current active version
    SELECT active_version_id INTO v_old_active FROM public.photos WHERE id = p_photo_id;

    -- Deactivate old version
    IF v_old_active IS NOT NULL THEN
        UPDATE public.photo_versions SET is_active = FALSE WHERE id = v_old_active;
    END IF;

    -- Set new active version
    IF p_version_id IS NOT NULL THEN
        UPDATE public.photo_versions SET is_active = TRUE WHERE id = p_version_id;
        UPDATE public.photos SET active_version_id = p_version_id WHERE id = p_photo_id;
    ELSE
        -- Restore original
        UPDATE public.photos SET active_version_id = NULL WHERE id = p_photo_id;
    END IF;
END;
$$;


-- ---------------------------------------------------------------------------
-- RPC 5: Safe name change (cooldown 30 days)
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.change_username(
    p_new_username TEXT
)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_user_id UUID;
    v_last_changed TIMESTAMPTZ;
    v_days_remaining INT;
BEGIN
    v_user_id := auth.uid();

    SELECT username_changed_at INTO v_last_changed FROM public.profiles WHERE id = v_user_id;

    IF v_last_changed IS NOT NULL THEN
        v_days_remaining := 30 - EXTRACT(DAY FROM NOW() - v_last_changed);
        IF v_days_remaining > 0 THEN
            RAISE EXCEPTION 'Username can only be changed once every 30 days. % days remaining.', v_days_remaining
            USING ERRCODE = 'P0001';
        END IF;
    END IF;

    IF EXISTS(SELECT 1 FROM public.profiles WHERE username = p_new_username AND id <> v_user_id) THEN
        RAISE EXCEPTION 'Username already taken' USING ERRCODE = '23505';
    END IF;

    UPDATE public.profiles
    SET username = p_new_username, username_changed_at = NOW(), updated_at = NOW()
    WHERE id = v_user_id;
END;
$$;
