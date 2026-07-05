-- =============================================================================
-- ⚙️  EKIP DATABASE — PART 2: TRIGGERS & BUSINESS LOGIC
-- =============================================================================
-- اجرا شود بعد از Part 1
-- ترتیب اجرا: ۲ از ۵
-- =============================================================================


-- ---------------------------------------------------------------------------
-- T1: ساخت خودکار پروفایل بعد از ثبت‌نام (مستقل از روش Auth)
-- ---------------------------------------------------------------------------
create or replace function public.fn_handle_new_user()
returns trigger
language plpgsql
security definer                     -- با دسترسی owner اجرا شود (دسترسی به auth.users)
set search_path = public
as $$
declare
    v_username     text;
    v_display_name text;
    v_base         text;
    v_counter      int := 0;
begin
    -- استخراج display_name از metadata یا fallback به 'Ekip Member'
    v_display_name := coalesce(
        nullif(trim(new.raw_user_meta_data->>'display_name'), ''),
        nullif(trim(new.raw_user_meta_data->>'full_name'),    ''),
        'Ekip Member'
    );

    -- ساخت username پایه: از metadata یا بر اساس ایمیل/تلفن
    v_base := coalesce(
        nullif(trim(new.raw_user_meta_data->>'username'), ''),
        lower(split_part(coalesce(new.email, ''), '@', 1)),
        'user'
    );
    -- پاک‌سازی کاراکترهای غیر مجاز
    v_base := regexp_replace(v_base, '[^a-z0-9_]', '', 'g');
    if length(v_base) < 3 then
        v_base := 'user_' || substr(replace(new.id::text, '-', ''), 1, 6);
    end if;

    -- یافتن username یکتا با اضافه کردن عدد در صورت تکراری بودن
    v_username := v_base;
    loop
        exit when not exists (select 1 from public.profiles where username = v_username);
        v_counter  := v_counter + 1;
        v_username := v_base || v_counter::text;
    end loop;

    insert into public.profiles (id, username, display_name, language_pref)
    values (
        new.id,
        v_username,
        v_display_name,
        coalesce(new.raw_user_meta_data->>'language_pref', 'FA')
    );

    return new;
end;
$$;

create trigger trg_t1_new_user_profile
    after insert on auth.users
    for each row execute function public.fn_handle_new_user();


-- ---------------------------------------------------------------------------
-- T2: محدودیت ساخت حداکثر ۱۰ گروه per Creator
-- ---------------------------------------------------------------------------
create or replace function public.fn_check_group_creation_limit()
returns trigger
language plpgsql
set search_path = public
as $$
declare
    v_count int;
begin
    select count(*) into v_count
    from public.groups
    where creator_id = new.creator_id;

    if v_count >= 10 then
        raise exception
            using
                message  = 'GROUP_LIMIT_EXCEEDED',
                detail   = 'Each user can create at most 10 groups.',
                hint     = 'Delete an existing group before creating a new one.',
                errcode  = 'P0001';
    end if;

    return new;
end;
$$;

create trigger trg_t2_group_creation_limit
    before insert on public.groups
    for each row execute function public.fn_check_group_creation_limit();


-- ---------------------------------------------------------------------------
-- T3: ورود خودکار Creator به group_members با نقش 'creator'
-- ---------------------------------------------------------------------------
create or replace function public.fn_add_creator_as_member()
returns trigger
language plpgsql
security definer                     -- برای دور زدن RLS جدول group_members در لحظه insert
set search_path = public
as $$
begin
    insert into public.group_members (
        group_id,
        user_id,
        role,
        status,
        can_invite,
        can_create_albums,
        can_delete_others
    ) values (
        new.id,
        new.creator_id,
        'creator',
        'active',
        true,
        true,
        true
    );
    return new;
end;
$$;

create trigger trg_t3_creator_auto_member
    after insert on public.groups
    for each row execute function public.fn_add_creator_as_member();


-- ---------------------------------------------------------------------------
-- T4: ساخت خودکار آلبوم پیش‌فرض «General» برای هر گروه جدید
-- ---------------------------------------------------------------------------
create or replace function public.fn_create_default_album()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.albums (group_id, name, created_by, is_default)
    values (new.id, 'General', new.creator_id, true);
    return new;
end;
$$;

create trigger trg_t4_default_album
    after insert on public.groups
    for each row execute function public.fn_create_default_album();


-- ---------------------------------------------------------------------------
-- T5: سقف ۵۰ عضو فقط برای گروه‌های Private
-- ---------------------------------------------------------------------------
create or replace function public.fn_check_member_limit()
returns trigger
language plpgsql
set search_path = public
as $$
declare
    v_is_public  boolean;
    v_count      int;
begin
    -- فقط روی ورودی‌های active چک می‌کنیم؛ pending_approval شمرده نمی‌شود
    if new.status <> 'active' then
        return new;
    end if;

    select is_public into v_is_public
    from public.groups
    where id = new.group_id;

    if not v_is_public then
        select count(*) into v_count
        from public.group_members
        where group_id = new.group_id
          and status = 'active';

        if v_count >= 50 then
            raise exception
                using
                    message = 'MEMBER_LIMIT_EXCEEDED',
                    detail  = 'Private groups can have at most 50 active members.',
                    errcode = 'P0001';
        end if;
    end if;

    return new;
end;
$$;

create trigger trg_t5_member_limit
    before insert on public.group_members
    for each row execute function public.fn_check_member_limit();

-- همچنین وقتی status از pending_approval به active تغییر می‌کند
create trigger trg_t5b_member_limit_on_update
    before update of status on public.group_members
    for each row
    when (old.status = 'pending_approval' and new.status = 'active')
    execute function public.fn_check_member_limit();


-- ---------------------------------------------------------------------------
-- T6: کنترل مجوز ساخت آلبوم بر اساس نقش
-- ---------------------------------------------------------------------------
create or replace function public.fn_check_album_permission()
returns trigger
language plpgsql
set search_path = public
as $$
declare
    v_is_public     boolean;
    v_role          public.member_role;
    v_can_create    boolean;
begin
    select g.is_public, gm.role, gm.can_create_albums
    into   v_is_public, v_role, v_can_create
    from   public.groups g
    left   join public.group_members gm
           on  gm.group_id = g.id
           and gm.user_id  = new.created_by
           and gm.status   = 'active'
    where  g.id = new.group_id;

    -- عضو نیست
    if v_role is null then
        raise exception
            using message = 'NOT_A_MEMBER', errcode = 'P0001';
    end if;

    if v_is_public then
        -- در گروه عمومی: فقط creator یا admin با can_create_albums=true
        if v_role = 'member' then
            raise exception
                using message = 'INSUFFICIENT_ROLE', errcode = 'P0001',
                      detail  = 'Only creator or admin can create albums in public groups.';
        end if;
        if v_role = 'admin' and not v_can_create then
            raise exception
                using message = 'ALBUM_PERMISSION_DENIED', errcode = 'P0001';
        end if;
    end if;
    -- در گروه خصوصی: همه اعضای active می‌توانند آلبوم بسازند

    return new;
end;
$$;

create trigger trg_t6_album_permission
    before insert on public.albums
    for each row execute function public.fn_check_album_permission();


-- ---------------------------------------------------------------------------
-- T7: قبل از تگ کردن — تأیید اینکه user تگ‌شده به عکس دسترسی دارد
-- ---------------------------------------------------------------------------
create or replace function public.fn_validate_photo_tag()
returns trigger
language plpgsql
set search_path = public
as $$
declare
    v_visibility  public.visibility_mode;
    v_album_id    uuid;
    v_group_id    uuid;
    v_has_access  boolean := false;
begin
    -- اطلاعات عکس
    select visibility, album_id
    into   v_visibility, v_album_id
    from   public.photos
    where  id = new.photo_id;

    -- گروه آلبوم
    select group_id into v_group_id
    from   public.albums
    where  id = v_album_id;

    case v_visibility
        when 'all_members' then
            -- کافیست عضو active گروه باشد
            v_has_access := exists (
                select 1 from public.group_members
                where group_id = v_group_id
                  and user_id  = new.user_id
                  and status   = 'active'
            );

        when 'select_members' then
            -- باید در photo_visibility باشد
            v_has_access := exists (
                select 1 from public.photo_visibility
                where photo_id = new.photo_id
                  and user_id  = new.user_id
            );

        when 'only_me' then
            -- هیچ‌کس جز آپلودر نمی‌تواند تگ شود
            v_has_access := false;
    end case;

    if not v_has_access then
        raise exception
            using
                message = 'TAG_ACCESS_DENIED',
                detail  = 'Cannot tag a user who does not have visibility access to this photo.',
                errcode = 'P0001';
    end if;

    return new;
end;
$$;

create trigger trg_t7_validate_tag
    before insert on public.photo_tags
    for each row execute function public.fn_validate_photo_tag();


-- ---------------------------------------------------------------------------
-- T8: بعد از تگ — ارسال نوتیفیکیشن به کاربر تگ‌شده
-- ---------------------------------------------------------------------------
create or replace function public.fn_notify_on_photo_tag()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    -- نوتیفیکیشن فقط اگر تگ‌کننده با تگ‌شده یکی نباشد
    if new.tagged_by <> new.user_id then
        insert into public.notifications (recipient_id, sender_id, type, entity_type, entity_id)
        values (new.user_id, new.tagged_by, 'photo_tag', 'photo', new.photo_id);
    end if;

    return new;
end;
$$;

create trigger trg_t8_notify_tag
    after insert on public.photo_tags
    for each row execute function public.fn_notify_on_photo_tag();


-- ---------------------------------------------------------------------------
-- T9: نوتیفیکیشن خودکار برای لایک
-- ---------------------------------------------------------------------------
create or replace function public.fn_notify_on_like()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_owner uuid;
begin
    select uploaded_by into v_owner
    from   public.photos
    where  id = new.photo_id;

    -- نوتیف به صاحب عکس (نه به خودش)
    if v_owner is not null and v_owner <> new.user_id then
        insert into public.notifications (recipient_id, sender_id, type, entity_type, entity_id)
        values (v_owner, new.user_id, 'like', 'photo', new.photo_id);
    end if;

    return new;
end;
$$;

create trigger trg_t9_notify_like
    after insert on public.likes
    for each row execute function public.fn_notify_on_like();


-- ---------------------------------------------------------------------------
-- T10: نوتیفیکیشن خودکار برای کامنت
-- ---------------------------------------------------------------------------
create or replace function public.fn_notify_on_comment()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_photo_owner   uuid;
    v_parent_owner  uuid;
begin
    select uploaded_by into v_photo_owner
    from   public.photos where id = new.photo_id;

    -- نوتیف به صاحب عکس
    if v_photo_owner is not null and v_photo_owner <> new.user_id then
        insert into public.notifications (recipient_id, sender_id, type, entity_type, entity_id)
        values (v_photo_owner, new.user_id, 'comment', 'photo', new.photo_id);
    end if;

    -- اگه reply بود، نوتیف به صاحب کامنت اصلی هم برو
    if new.parent_id is not null then
        select user_id into v_parent_owner
        from   public.comments where id = new.parent_id;

        if v_parent_owner is not null
           and v_parent_owner <> new.user_id
           and v_parent_owner <> v_photo_owner  -- جلوگیری از notif دوگانه
        then
            insert into public.notifications (recipient_id, sender_id, type, entity_type, entity_id)
            values (v_parent_owner, new.user_id, 'comment', 'comment', new.parent_id);
        end if;
    end if;

    return new;
end;
$$;

create trigger trg_t10_notify_comment
    after insert on public.comments
    for each row execute function public.fn_notify_on_comment();


-- ---------------------------------------------------------------------------
-- T11: نوتیفیکیشن وقتی ورژن جدید (Fork) از عکس کاربری ساخته می‌شود
-- ---------------------------------------------------------------------------
create or replace function public.fn_notify_on_version_created()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_original_owner uuid;
begin
    -- فقط وقتی این عکس یه ورژن (Fork) است، نه خود Original
    if new.parent_id is null then
        return new;
    end if;

    select uploaded_by into v_original_owner
    from   public.photos
    where  id = new.parent_id;

    if v_original_owner is not null and v_original_owner <> new.uploaded_by then
        insert into public.notifications (recipient_id, sender_id, type, entity_type, entity_id)
        values (v_original_owner, new.uploaded_by, 'version_created', 'photo', new.parent_id);
    end if;

    return new;
end;
$$;

create trigger trg_t11_notify_version
    after insert on public.photos
    for each row execute function public.fn_notify_on_version_created();


-- ---------------------------------------------------------------------------
-- T12: updated_at خودکار برای جداولی که نیاز دارند
-- ---------------------------------------------------------------------------
create or replace function public.fn_set_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

create trigger trg_updated_at_profiles
    before update on public.profiles
    for each row execute function public.fn_set_updated_at();

create trigger trg_updated_at_groups
    before update on public.groups
    for each row execute function public.fn_set_updated_at();

create trigger trg_updated_at_albums
    before update on public.albums
    for each row execute function public.fn_set_updated_at();

create trigger trg_updated_at_comments
    before update on public.comments
    for each row execute function public.fn_set_updated_at();
