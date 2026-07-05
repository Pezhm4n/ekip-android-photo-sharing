-- =============================================================================
-- 🔧  EKIP DATABASE — PART 3: RPC FUNCTIONS (قابل Call از کلاینت)
-- =============================================================================
-- اجرا شود بعد از Part 2
-- ترتیب اجرا: ۳ از ۵
-- =============================================================================


-- ---------------------------------------------------------------------------
-- RPC 1: انتقال مالکیت گروه (Atomic Transaction)
-- ---------------------------------------------------------------------------
-- نحوه فراخوانی از Kotlin:
--   supabase.postgrest.rpc("transfer_group_ownership", mapOf(
--       "p_group_id"    to groupId,
--       "p_new_owner_id" to newOwnerId
--   ))
-- ---------------------------------------------------------------------------
create or replace function public.transfer_group_ownership(
    p_group_id      uuid,
    p_new_owner_id  uuid
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_current_creator uuid;
begin
    -- ۱. شناسایی Creator فعلی و قفل ردیف گروه (جلوگیری از Race Condition)
    select creator_id into v_current_creator
    from   public.groups
    where  id = p_group_id
    for update;

    if not found then
        raise exception using message = 'GROUP_NOT_FOUND', errcode = 'P0002';
    end if;

    -- ۲. فقط Creator فعلی می‌تواند مالکیت را منتقل کند
    if v_current_creator <> auth.uid() then
        raise exception using message = 'PERMISSION_DENIED',
                              detail  = 'Only the current creator can transfer ownership.',
                              errcode = 'P0001';
    end if;

    -- ۳. New owner باید عضو active گروه باشد
    if not exists (
        select 1 from public.group_members
        where  group_id = p_group_id
          and  user_id  = p_new_owner_id
          and  status   = 'active'
    ) then
        raise exception using message = 'NEW_OWNER_NOT_MEMBER', errcode = 'P0001';
    end if;

    -- ۴. نمی‌توان به خودت منتقل کنی
    if p_new_owner_id = v_current_creator then
        raise exception using message = 'SAME_OWNER', errcode = 'P0001';
    end if;

    -- ═══ همه تغییرات زیر در یک Transaction اجرا می‌شوند ═══

    -- ۵. Creator قدیم → admin
    update public.group_members
    set    role = 'admin',
           can_invite        = true,
           can_create_albums = true,
           can_delete_others = true
    where  group_id = p_group_id
      and  user_id  = v_current_creator;

    -- ۶. Owner جدید → creator
    update public.group_members
    set    role = 'creator',
           can_invite        = true,
           can_create_albums = true,
           can_delete_others = true
    where  group_id = p_group_id
      and  user_id  = p_new_owner_id;

    -- ۷. آپدیت creator_id در جدول groups
    update public.groups
    set    creator_id = p_new_owner_id,
           updated_at = now()
    where  id = p_group_id;

end;
$$;


-- ---------------------------------------------------------------------------
-- RPC 2: پیوستن به گروه از طریق Invite Link
-- ---------------------------------------------------------------------------
create or replace function public.join_via_invite(p_token text)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_invite    record;
    v_group     record;
    v_user_id   uuid := auth.uid();
    v_result    jsonb;
begin
    if v_user_id is null then
        raise exception using message = 'UNAUTHENTICATED', errcode = 'P0001';
    end if;

    -- ۱. پیدا کردن invite معتبر (با قفل برای جلوگیری از race condition روی uses_count)
    select * into v_invite
    from   public.group_invites
    where  token     = p_token
      and  is_active = true
      and  (expires_at is null or expires_at > now())
      and  (max_uses  is null or uses_count < max_uses)
    for update;

    if not found then
        raise exception using message = 'INVITE_INVALID_OR_EXPIRED', errcode = 'P0001';
    end if;

    -- ۲. بررسی اطلاعات گروه
    select * into v_group
    from   public.groups
    where  id = v_invite.group_id;

    -- ۳. اگر از قبل عضو است
    if exists (
        select 1 from public.group_members
        where group_id = v_invite.group_id and user_id = v_user_id
    ) then
        return jsonb_build_object('status', 'already_member', 'group_id', v_invite.group_id);
    end if;

    -- ۴. وضعیت عضویت: گروه private → pending اگر نیاز به تایید باشد
    --    از آنجا که invite link مستقیماً داده شده، عضویت را active در نظر می‌گیریم
    --    (مگر اینکه در آینده بخواهید لینک invite هم تایید نیاز داشته باشد)
    insert into public.group_members (group_id, user_id, role, status)
    values (v_invite.group_id, v_user_id, 'member', 'active');

    -- ۵. افزایش شمارنده استفاده
    update public.group_invites
    set    uses_count = uses_count + 1
    where  id = v_invite.id;

    -- ۶. نوتیف به Creator/Admin گروه
    insert into public.notifications (recipient_id, sender_id, type, entity_type, entity_id)
    values (v_group.creator_id, v_user_id, 'group_join', 'group', v_invite.group_id);

    return jsonb_build_object('status', 'joined', 'group_id', v_invite.group_id);
end;
$$;


-- ---------------------------------------------------------------------------
-- RPC 3: پاسخ به درخواست عضویت (تایید یا رد)
-- ---------------------------------------------------------------------------
create or replace function public.handle_join_request(
    p_group_id      uuid,
    p_applicant_id  uuid,
    p_action        text    -- 'approve' | 'reject'
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_caller_role public.member_role;
begin
    -- ۱. بررسی اینکه caller، creator یا admin گروه است
    select role into v_caller_role
    from   public.group_members
    where  group_id = p_group_id
      and  user_id  = auth.uid()
      and  status   = 'active';

    if v_caller_role not in ('creator', 'admin') then
        raise exception using message = 'PERMISSION_DENIED', errcode = 'P0001';
    end if;

    if p_action = 'approve' then
        -- تریگر T5b بررسی سقف ۵۰ نفر را انجام می‌دهد
        update public.group_members
        set    status = 'active'
        where  group_id = p_group_id
          and  user_id  = p_applicant_id
          and  status   = 'pending_approval';

    elsif p_action = 'reject' then
        delete from public.group_members
        where  group_id = p_group_id
          and  user_id  = p_applicant_id
          and  status   = 'pending_approval';

    else
        raise exception using message = 'INVALID_ACTION', errcode = 'P0001';
    end if;
end;
$$;


-- ---------------------------------------------------------------------------
-- RPC 4: تغییر ورژن Active یک عکس
-- ---------------------------------------------------------------------------
create or replace function public.set_active_version(
    p_photo_id          uuid,   -- شناسه عکس اصلی (Original)
    p_version_id        uuid    -- شناسه ورژن فرزند که باید active شود (NULL = برگشت به Original)
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_owner     uuid;
    v_caller    uuid := auth.uid();
    v_group_id  uuid;
    v_role      public.member_role;
begin
    -- ۱. عکس باید Original باشد (parent_id IS NULL)
    select uploaded_by into v_owner
    from   public.photos
    where  id = p_photo_id and parent_id is null;

    if not found then
        raise exception using message = 'NOT_ORIGINAL_PHOTO', errcode = 'P0001';
    end if;

    -- ۲. شناسایی نقش caller در گروه
    select gm.role into v_role
    from   public.photos ph
    join   public.albums al on al.id = ph.album_id
    join   public.group_members gm
           on gm.group_id = al.group_id and gm.user_id = v_caller and gm.status = 'active'
    where  ph.id = p_photo_id;

    -- ۳. فقط مالک عکس یا admin/creator می‌توانند ورژن active را تغییر دهند
    if v_caller <> v_owner and v_role not in ('creator', 'admin') then
        raise exception using message = 'PERMISSION_DENIED', errcode = 'P0001';
    end if;

    -- ۴. اگر version_id داده شده، باید فرزند همین عکس باشد
    if p_version_id is not null then
        if not exists (
            select 1 from public.photos
            where id = p_version_id and parent_id = p_photo_id
        ) then
            raise exception using message = 'INVALID_VERSION', errcode = 'P0001';
        end if;
    end if;

    update public.photos
    set    active_version_id = p_version_id
    where  id = p_photo_id;
end;
$$;


-- ---------------------------------------------------------------------------
-- RPC 5: خواندن تمام نوتیفیکیشن‌ها (mark as read)
-- ---------------------------------------------------------------------------
create or replace function public.mark_notifications_read()
returns int                         -- تعداد نوتیف‌های به‌روزرسانی‌شده
language plpgsql
security definer
set search_path = public
as $$
declare
    v_count int;
begin
    update public.notifications
    set    read_at = now()
    where  recipient_id = auth.uid()
      and  read_at is null;

    get diagnostics v_count = row_count;
    return v_count;
end;
$$;


-- ---------------------------------------------------------------------------
-- RPC 6: تغییر username با بررسی محدودیت ۳۰ روز
-- ---------------------------------------------------------------------------
create or replace function public.change_username(p_new_username text)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_last_change timestamptz;
    v_caller      uuid := auth.uid();
begin
    -- اعتبارسنجی فرمت (فقط a-z, 0-9, _  و طول ۳ تا ۳۰)
    if p_new_username !~ '^[a-z0-9_]{3,30}$' then
        raise exception using message = 'INVALID_USERNAME_FORMAT', errcode = 'P0001',
              detail = 'Username must be 3-30 chars, only lowercase letters, digits, underscore.';
    end if;

    select username_changed_at into v_last_change
    from   public.profiles where id = v_caller;

    if v_last_change is not null and v_last_change > now() - interval '30 days' then
        raise exception using message = 'USERNAME_CHANGE_TOO_SOON', errcode = 'P0001',
              detail = 'You can change username once every 30 days.';
    end if;

    -- unique constraint روی جدول profiles این رو هندل می‌کنه
    update public.profiles
    set    username            = p_new_username,
           username_changed_at = now(),
           updated_at          = now()
    where  id = v_caller;
end;
$$;


-- ---------------------------------------------------------------------------
-- RPC 7: ساخت Invite Link جدید (و غیرفعال کردن لینک قبلی)
-- ---------------------------------------------------------------------------
create or replace function public.generate_invite_link(
    p_group_id   uuid,
    p_max_uses   int     default null,   -- NULL = نامحدود
    p_expires_in interval default null   -- NULL = بدون انقضا  مثال: '7 days'
)
returns text   -- token برگشت داده می‌شود
language plpgsql
security definer
set search_path = public
as $$
declare
    v_role   public.member_role;
    v_token  text;
begin
    -- بررسی مجوز
    select role into v_role
    from   public.group_members
    where  group_id = p_group_id
      and  user_id  = auth.uid()
      and  status   = 'active';

    if v_role not in ('creator', 'admin') or
       (v_role = 'admin' and not (
           select can_invite from public.group_members
           where group_id = p_group_id and user_id = auth.uid()
       )) then
        raise exception using message = 'PERMISSION_DENIED', errcode = 'P0001';
    end if;

    -- لینک قبلی را غیرفعال کن (اگر وجود داشت)
    update public.group_invites
    set    is_active = false
    where  group_id   = p_group_id
      and  is_active  = true
      and  created_by = auth.uid();

    -- ساخت لینک جدید
    insert into public.group_invites (group_id, created_by, max_uses, expires_at)
    values (
        p_group_id,
        auth.uid(),
        p_max_uses,
        case when p_expires_in is not null then now() + p_expires_in else null end
    )
    returning token into v_token;

    return v_token;
end;
$$;
