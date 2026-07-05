-- =============================================================================
-- 🔒  EKIP DATABASE — PART 5: ROW LEVEL SECURITY (RLS) POLICIES
-- =============================================================================
-- اجرا شود بعد از Part 4
-- ترتیب اجرا: ۵ از ۵
-- =============================================================================
-- اصول طراحی RLS در این فایل:
--   ۱. هر جدول ابتدا RLS فعال می‌شود (deny-all by default)
--   ۲. سیاست‌ها با نام‌های توصیفی و ساختار USING / WITH CHECK جداگانه‌اند
--   ۳. برای جداول حساس، SELECT / INSERT / UPDATE / DELETE جداگانه تعریف شده
--   ۴. از subqueryهای تودرتو اجتناب شده — از CTE یا join flat استفاده شده
-- =============================================================================


-- ─────────────────────────────────────────────────────────────────────────────
-- HELPER: تابع inline برای بررسی عضویت active در گروه
-- (به جای تکرار subquery در هر policy)
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function public.fn_is_active_member(p_group_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.group_members
        where group_id = p_group_id
          and user_id  = auth.uid()
          and status   = 'active'
    );
$$;

create or replace function public.fn_is_admin_or_creator(p_group_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.group_members
        where group_id = p_group_id
          and user_id  = auth.uid()
          and status   = 'active'
          and role in ('admin', 'creator')
    );
$$;


-- =============================================================================
-- TABLE: profiles
-- =============================================================================
alter table public.profiles enable row level security;

-- همه می‌توانند پروفایل‌ها را بخوانند (برای نمایش نام در کامنت‌ها و Explore)
create policy "profiles: anyone can read"
    on public.profiles for select
    using (true);

-- هر کاربر فقط پروفایل خودش را آپدیت می‌کند
create policy "profiles: owner can update"
    on public.profiles for update
    using  (auth.uid() = id)
    with check (auth.uid() = id);

-- ساخت پروفایل فقط از طریق trigger (security definer) انجام می‌شود
-- این policy برای جلوگیری از insert مستقیم از کلاینت
create policy "profiles: no direct insert"
    on public.profiles for insert
    with check (false);

-- حذف پروفایل فقط از طریق cascade (auth.users) انجام می‌شود
create policy "profiles: no direct delete"
    on public.profiles for delete
    using (false);


-- =============================================================================
-- TABLE: groups
-- =============================================================================
alter table public.groups enable row level security;

-- خواندن: گروه‌های عمومی برای همه | گروه‌های خصوصی فقط برای اعضا
create policy "groups: read public or member"
    on public.groups for select
    using (
        is_public = true
        or public.fn_is_active_member(id)
    );

-- ساخت: هر کاربر احراز هویت‌شده می‌تواند گروه بسازد (تریگر T2 سقف را کنترل می‌کند)
create policy "groups: authenticated can insert"
    on public.groups for insert
    with check (auth.uid() = creator_id);

-- ویرایش: فقط creator
create policy "groups: only creator can update"
    on public.groups for update
    using  (auth.uid() = creator_id)
    with check (auth.uid() = creator_id);

-- حذف: فقط creator
create policy "groups: only creator can delete"
    on public.groups for delete
    using (auth.uid() = creator_id);


-- =============================================================================
-- TABLE: group_members
-- =============================================================================
alter table public.group_members enable row level security;

-- خواندن: فقط اعضای همان گروه (یا درخواست‌دهندگان که pending هستند)
create policy "group_members: members can read"
    on public.group_members for select
    using (
        public.fn_is_active_member(group_id)
        -- pending_approval کاربر خودش رکوردش را ببیند
        or (user_id = auth.uid() and status = 'pending_approval')
    );

-- ورود مستقیم به گروه عمومی (بدون invite link)
create policy "group_members: join public group"
    on public.group_members for insert
    with check (
        auth.uid() = user_id
        and role   = 'member'
        and status = 'active'
        and exists (
            select 1 from public.groups
            where id = group_id and is_public = true
        )
    );

-- درخواست عضویت به گروه خصوصی (pending_approval)
create policy "group_members: request to join private group"
    on public.group_members for insert
    with check (
        auth.uid() = user_id
        and role   = 'member'
        and status = 'pending_approval'
        and exists (
            select 1 from public.groups
            where id = group_id and is_public = false
        )
    );

-- آپدیت نقش / دسترسی: فقط creator یا admin
create policy "group_members: admin can update roles"
    on public.group_members for update
    using  (public.fn_is_admin_or_creator(group_id))
    with check (public.fn_is_admin_or_creator(group_id));

-- خروج از گروه: هر کاربر می‌تواند خودش را حذف کند
create policy "group_members: self leave"
    on public.group_members for delete
    using (auth.uid() = user_id);

-- اخراج عضو: فقط admin/creator (نه اخراج creator)
create policy "group_members: admin can remove members"
    on public.group_members for delete
    using (
        public.fn_is_admin_or_creator(group_id)
        and role <> 'creator'           -- creator قابل اخراج نیست
        and user_id <> auth.uid()       -- خودت را اخراج نمی‌کنی (از policy بالا)
    );


-- =============================================================================
-- TABLE: group_invites
-- =============================================================================
alter table public.group_invites enable row level security;

-- خواندن: فقط admin/creator گروه
create policy "group_invites: admin can read"
    on public.group_invites for select
    using (public.fn_is_admin_or_creator(group_id));

-- ساخت: از طریق RPC generate_invite_link (security definer) انجام می‌شود
-- اینجا فقط admin/creator را مجاز می‌کنیم
create policy "group_invites: admin can insert"
    on public.group_invites for insert
    with check (
        auth.uid() = created_by
        and public.fn_is_admin_or_creator(group_id)
    );

-- آپدیت (غیرفعال کردن): فقط سازنده لینک یا admin/creator
create policy "group_invites: admin can update"
    on public.group_invites for update
    using (
        auth.uid() = created_by
        or public.fn_is_admin_or_creator(group_id)
    );


-- =============================================================================
-- TABLE: albums
-- =============================================================================
alter table public.albums enable row level security;

-- خواندن: اعضای active گروه
create policy "albums: members can read"
    on public.albums for select
    using (
        exists (
            select 1 from public.groups g
            where g.id = group_id
              and (g.is_public = true or public.fn_is_active_member(g.id))
        )
    );

-- ساخت: trigger T6 مجوز را بررسی می‌کند
create policy "albums: trigger enforced insert"
    on public.albums for insert
    with check (auth.uid() = created_by);

-- ویرایش: creator/admin
create policy "albums: admin can update"
    on public.albums for update
    using  (public.fn_is_admin_or_creator(group_id))
    with check (public.fn_is_admin_or_creator(group_id));

-- حذف: creator/admin
create policy "albums: admin can delete"
    on public.albums for delete
    using (public.fn_is_admin_or_creator(group_id));


-- =============================================================================
-- TABLE: photos
-- =============================================================================
alter table public.photos enable row level security;

-- ─── تابع کمکی بررسی دسترسی به عکس ───────────────────────────────────────
create or replace function public.fn_can_view_photo(p_photo_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1
        from public.photos ph
        join public.albums al on al.id = ph.album_id
        join public.groups g  on g.id  = al.group_id
        -- عضویت active (برای گروه خصوصی)
        left join public.group_members gm
            on gm.group_id = g.id
            and gm.user_id = auth.uid()
            and gm.status  = 'active'
        where ph.id = p_photo_id
          -- شرط دسترسی به گروه
          and (g.is_public = true or gm.user_id is not null)
          -- شرط visibility عکس
          and (
              ph.visibility = 'all_members'
              or (
                  ph.visibility = 'select_members'
                  and exists (
                      select 1 from public.photo_visibility pv
                      where pv.photo_id = ph.id and pv.user_id = auth.uid()
                  )
              )
              or (
                  ph.visibility = 'only_me'
                  and ph.uploaded_by = auth.uid()
              )
          )
    );
$$;

-- خواندن عکس: از تابع کمکی استفاده می‌شود
create policy "photos: visibility-aware read"
    on public.photos for select
    using (public.fn_can_view_photo(id));

-- آپلود: عضو active گروه که can_upload_photos داشته باشد
-- (در گروه خصوصی همه اعضا می‌توانند؛ در public همه اعضای active)
create policy "photos: active members can upload"
    on public.photos for insert
    with check (
        auth.uid() = uploaded_by
        and exists (
            select 1
            from public.albums al
            join public.group_members gm
                on gm.group_id = al.group_id
                and gm.user_id = auth.uid()
                and gm.status  = 'active'
            where al.id = album_id
        )
    );

-- آپدیت: فقط صاحب عکس (برای caption/visibility) یا admin/creator (برای active_version_id)
create policy "photos: owner or admin can update"
    on public.photos for update
    using (
        auth.uid() = uploaded_by
        or exists (
            select 1
            from public.albums al
            where al.id = album_id
              and public.fn_is_admin_or_creator(al.group_id)
        )
    );

-- حذف: صاحب عکس یا admin/creator گروه
create policy "photos: owner or admin can delete"
    on public.photos for delete
    using (
        auth.uid() = uploaded_by
        or exists (
            select 1
            from public.albums al
            where al.id = album_id
              and public.fn_is_admin_or_creator(al.group_id)
        )
    );


-- =============================================================================
-- TABLE: photo_visibility
-- =============================================================================
alter table public.photo_visibility enable row level security;

create policy "photo_visibility: photo owner can manage"
    on public.photo_visibility for all
    using (
        exists (
            select 1 from public.photos
            where id = photo_id and uploaded_by = auth.uid()
        )
    );

-- خواندن: هر کسی که به عکس دسترسی دارد می‌تواند لیست visibility را بخواند
create policy "photo_visibility: authorized can read"
    on public.photo_visibility for select
    using (public.fn_can_view_photo(photo_id));


-- =============================================================================
-- TABLE: photo_tags
-- =============================================================================
alter table public.photo_tags enable row level security;

-- خواندن: هر کسی که به عکس دسترسی دارد
create policy "photo_tags: read if can view photo"
    on public.photo_tags for select
    using (public.fn_can_view_photo(photo_id));

-- تگ کردن: فقط کسی که به عکس دسترسی دارد (trigger T7 هم validate می‌کند)
create policy "photo_tags: insert if can view photo"
    on public.photo_tags for insert
    with check (
        auth.uid() = tagged_by
        and public.fn_can_view_photo(photo_id)
    );

-- حذف تگ: تگ‌کننده یا کسی که تگ شده
create policy "photo_tags: tagger or tagged can delete"
    on public.photo_tags for delete
    using (
        auth.uid() = tagged_by
        or auth.uid() = user_id
    );


-- =============================================================================
-- TABLE: likes
-- =============================================================================
alter table public.likes enable row level security;

create policy "likes: read if can view photo"
    on public.likes for select
    using (public.fn_can_view_photo(photo_id));

create policy "likes: insert if can view photo"
    on public.likes for insert
    with check (
        auth.uid() = user_id
        and public.fn_can_view_photo(photo_id)
    );

create policy "likes: delete own like"
    on public.likes for delete
    using (auth.uid() = user_id);


-- =============================================================================
-- TABLE: comments
-- =============================================================================
alter table public.comments enable row level security;

create policy "comments: read if can view photo"
    on public.comments for select
    using (public.fn_can_view_photo(photo_id));

create policy "comments: insert if can view photo"
    on public.comments for insert
    with check (
        auth.uid() = user_id
        and public.fn_can_view_photo(photo_id)
    );

-- ویرایش: فقط نویسنده کامنت
create policy "comments: owner can update"
    on public.comments for update
    using  (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- حذف: نویسنده کامنت یا admin/creator گروه
create policy "comments: owner or admin can delete"
    on public.comments for delete
    using (
        auth.uid() = user_id
        or exists (
            select 1
            from public.photos ph
            join public.albums al on al.id = ph.album_id
            where ph.id = photo_id
              and public.fn_is_admin_or_creator(al.group_id)
        )
    );


-- =============================================================================
-- TABLE: notifications
-- =============================================================================
alter table public.notifications enable row level security;

-- هر کاربر فقط نوتیف‌های خودش را می‌بیند
create policy "notifications: read own"
    on public.notifications for select
    using (auth.uid() = recipient_id);

-- ساخت نوتیف فقط از طریق triggerهای security definer انجام می‌شود
create policy "notifications: no direct insert"
    on public.notifications for insert
    with check (false);

-- خواندن به عنوان read (update read_at): از طریق RPC mark_notifications_read
create policy "notifications: mark read via rpc"
    on public.notifications for update
    using  (auth.uid() = recipient_id)
    with check (auth.uid() = recipient_id);


-- =============================================================================
-- STORAGE BUCKET POLICIES (راهنما — باید در Supabase Dashboard اعمال شود)
-- =============================================================================
-- ─── Bucket: photos ────────────────────────────────────────────────────────
-- ساختار path: {group_id}/{album_id}/originals/{photo_id}.jpg
--               {group_id}/{album_id}/versions/{photo_id}.jpg
-- SELECT: از طریق fn_can_view_photo بررسی می‌شود
-- INSERT: عضو active گروه
-- DELETE: صاحب فایل یا admin/creator

-- ─── Bucket: avatars ────────────────────────────────────────────────────────
-- ساختار path: {user_id}/avatar.jpg
-- SELECT: public (همه می‌توانند avatar بخوانند)
-- INSERT/UPDATE: فقط auth.uid() = user_id

-- ─── Bucket: covers ─────────────────────────────────────────────────────────
-- ساختار path: groups/{group_id}/cover.jpg
--               albums/{album_id}/cover.jpg
-- SELECT: public
-- INSERT/UPDATE: admin/creator گروه


-- =============================================================================
-- ✅ خلاصه وضعیت دیتابیس پس از اجرای همه ۵ بخش
-- =============================================================================
-- جداول:    12  (profiles, groups, group_members, group_invites,
--                albums, photos, photo_visibility, photo_tags,
--                likes, comments, notifications + auth.users از Supabase)
-- Triggers: 15  (T1-T12 + trg_t5b + trg_updated_at × 4)
-- Views:     3  (v_album_with_cover, v_explore_groups, v_photo_feed)
-- RPCs:      7  (transfer_ownership, join_via_invite, handle_join_request,
--                set_active_version, mark_notifications_read,
--                change_username, generate_invite_link)
-- Indexes:  20+ (ایندکس‌های ترکیبی و partial)
-- RLS:      30+ policy (deny-all by default)
-- =============================================================================
