-- =============================================================================
-- 🖥️  EKIP DATABASE — PART 4: VIEWS
-- =============================================================================
-- اجرا شود بعد از Part 3
-- ترتیب اجرا: ۴ از ۵
-- =============================================================================


-- ---------------------------------------------------------------------------
-- VIEW 1: آلبوم با کاور پویا
-- ---------------------------------------------------------------------------
-- منطق: اگر cover_url ست شده → نمایش. وگرنه → storage_path آخرین عکس Original
-- ---------------------------------------------------------------------------
create or replace view public.v_album_with_cover as
select
    a.id                as album_id,
    a.group_id,
    a.name              as album_name,
    a.description,
    a.is_default,
    a.created_by,
    a.created_at,
    a.updated_at,
    -- ورژن active هر عکس برای کاور استفاده می‌شود
    coalesce(
        a.cover_url,
        (
            select
                coalesce(
                    pv.storage_path,    -- ورژن active اگر وجود داشته باشد
                    p.storage_path      -- خود original
                )
            from public.photos p
            left join public.photos pv
                on pv.id = p.active_version_id
            where p.album_id  = a.id
              and p.parent_id is null   -- فقط originals
            order by p.created_at desc
            limit 1
        )
    )                   as effective_cover_path,
    -- تعداد عکس‌های اصلی (بدون ورژن‌های فورک)
    (
        select count(*) from public.photos
        where  album_id  = a.id
          and  parent_id is null
    )                   as photo_count
from public.albums a;


-- ---------------------------------------------------------------------------
-- VIEW 2: Explore — گروه‌های عمومی با امتیاز محبوبیت
-- ---------------------------------------------------------------------------
create or replace view public.v_explore_groups as
select
    g.id                    as group_id,
    g.name,
    g.description,
    g.cover_url,
    g.cover_gradient,
    g.created_at,

    -- آمار
    count(distinct gm.user_id)      as member_count,
    count(distinct a.id)            as album_count,
    count(distinct ph.id) filter (
        where ph.created_at >= now() - interval '7 days'
    )                               as photos_last_7d,

    -- امتیاز محبوبیت برای Explore
    -- فرمول: اعضا + (عکس‌های هفت‌روز اخیر × ۲)
    (
        count(distinct gm.user_id) +
        count(distinct ph.id) filter (
            where ph.created_at >= now() - interval '7 days'
        ) * 2
    )                               as popularity_score

from public.groups g
left join public.group_members gm
    on  gm.group_id = g.id
    and gm.status   = 'active'
left join public.albums a
    on  a.group_id = g.id
left join public.photos ph
    on  ph.album_id  = a.id
    and ph.parent_id is null        -- فقط عکس‌های original شمرده می‌شوند
where g.is_public = true
group by g.id, g.name, g.description, g.cover_url, g.cover_gradient, g.created_at
order by popularity_score desc;


-- ---------------------------------------------------------------------------
-- VIEW 3: فید عکس‌های یک آلبوم با آمار و ورژن active
-- ---------------------------------------------------------------------------
-- این View همیشه عکس‌های Original را برمی‌گرداند
-- و storage_path همیشه به ورژن Active اشاره می‌کند
-- ---------------------------------------------------------------------------
create or replace view public.v_photo_feed as
select
    p.id                        as photo_id,
    p.album_id,
    p.caption,
    p.visibility,
    p.uploaded_by,
    p.created_at,
    p.edit_metadata,

    -- مسیر واقعی برای نمایش (ورژن active یا خود original)
    coalesce(
        pv.storage_path,
        p.storage_path
    )                           as display_path,

    -- شناسه ورژن active (برای نمایش badge در گرید)
    p.active_version_id,

    -- تعداد ورژن‌ها (فقط اگه > 1 باشه badge نشان داده می‌شود)
    (
        select count(*) from public.photos
        where parent_id = p.id
    )                           as version_count,

    -- تعداد لایک‌ها
    (
        select count(*) from public.likes
        where photo_id = p.id
    )                           as like_count,

    -- تعداد کامنت‌ها
    (
        select count(*) from public.comments
        where photo_id = p.id
    )                           as comment_count,

    -- آیا کاربر فعلی لایک زده؟ (در کلاینت با auth.uid() فیلتر می‌شود)
    -- این فیلد در RLS بررسی می‌شود
    p.uploaded_by               as owner_id

from public.photos p
left join public.photos pv
    on  pv.id = p.active_version_id
where p.parent_id is null;          -- فقط original photos
