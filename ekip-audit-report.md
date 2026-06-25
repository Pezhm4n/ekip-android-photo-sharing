# 🔍 گزارش ممیزی فنی جامع — پروژه Ekip
**تاریخ:** ۲۵ خرداد ۱۴۰۵  |  **نسخه کد:** v1.0  |  **ممیز:** Senior Android System Architect

---

## 1️⃣ جدول سلامت نهایی (Project Health Dashboard)

| لایه | امتیاز | وضعیت | اصلی‌ترین مشکل |
|------|--------|--------|----------------|
| **UI / Compose** | 6.5 / 10 | ⚠️ متوسط | TODO های رها شده در NavGraph، مصرف storagePath خام در Coil |
| **ViewModel** | 5.0 / 10 | 🔴 ضعیف | PhotoViewModel متدهای ناموجود، GroupViewModel N+1 Query |
| **Repository** | 5.5 / 10 | 🔴 ضعیف | مغایرت فیلد schema، دو متد تکراری، Race Condition در like |
| **دیتابیس / Supabase** | 5.0 / 10 | 🔴 ضعیف | ۵ جدول Schema mismatch، ۲ RPC ناموجود، ۱ View ناموجود |
| **امنیت** | 4.5 / 10 | 🔴 بحرانی | isMinifyEnabled=false، photos bucket عمومی، CoroutineScope leak |
| **آفلاین / Room** | 6.0 / 10 | ⚠️ متوسط | fallbackToDestructiveMigration فعال، Cache بدون TTL |
| **FCM / DeepLink** | 6.0 / 10 | ⚠️ متوسط | CoroutineScope بدون Job، deepLinkError یک‌بار خوانده نمی‌شه |
| **معماری کلی** | 5.5 / 10 | 🔴 ضعیف | دو پکیج model موازی، DI نداریم، Repository مستقیم در Activity |

**امتیاز کلی: ۵.۵ / ۱۰ — آماده پروداکشن نیست**

---

## 2️⃣ بلوک‌های خطای بحرانی (Critical Flaws)

### 🔴 CRITICAL-01: مغایرت نام فیلد در Schema — کرش در آپلود و درج گروه

**فایل‌ها:**
- `data/model/Models.kt:86` — مدل Photo دارد: `@SerialName("uploader_id")`
- `data/remote/PhotoRepository.kt:51` — insert می‌فرستد: `put("uploader_id", ...)`
- `data/remote/PhotoRepository.kt:298` — فورک می‌فرستد: `put("uploaded_by", ...)`
- دیتابیس ما (Part 1 SQL): ستون `uploaded_by` تعریف کردیم

**مشکل:** دو نام مختلف (`uploader_id` و `uploaded_by`) برای یک ستون استفاده می‌شود.
Insert اصلی با `uploader_id` انجام می‌شود → با schema ما (`uploaded_by`) ناسازگار است → **کرش ۱۰۰٪**.

**رفع:** یکی از این دو راه را انتخاب کن:
```kotlin
// راه ۱: در SQL تغییر نام ستون به uploader_id
// راه ۲: در تمام کدها `uploader_id` را به `uploaded_by` تغییر بده
// Models.kt: @SerialName("uploaded_by") val uploadedBy: String = ""
// PhotoRepository.kt:51: put("uploaded_by", uploadedBy)
// PhotoRepository.kt:298: ✅ درسته — همین بماند
```

---

### 🔴 CRITICAL-02: `owner_id` vs `creator_id` — گروه هرگز ساخته نمی‌شود

**فایل:** `data/remote/GroupRepository.kt:32`
```kotlin
// کلاینت می‌فرستد:
put("owner_id", userId)

// دیتابیس انتظار دارد: (Part 1 SQL - جدول groups)
creator_id uuid NOT NULL references profiles(id)
```

**مشکل:** ستون `owner_id` در جدول `groups` وجود ندارد. INSERT همیشه شکست می‌خورد.

**رفع:**
```kotlin
// GroupRepository.kt:32
put("creator_id", userId)  // تغییر از owner_id به creator_id
```
همچنین مدل `Group` در Models.kt: `@SerialName("owner_id")` را به `@SerialName("creator_id")` تغییر بده.

---

### 🔴 CRITICAL-03: `uploadedBy = ""` — آپلود عکس با uploader خالی

**فایل:** `ui/viewmodels/UploadViewModel.kt:107-112`
```kotlin
photoRepo.insertPhoto(
    albumId = albumId,
    groupId = "",        // ← همیشه empty string
    storagePath = storagePath,
    caption = caption,
    uploadedBy = "",     // ← همیشه empty string! کاربر واقعی ارسال نمی‌شه
    ...
)
```

**مشکل:** `uploaded_by` که یه FK به `profiles.id` است، با رشته خالی ارسال می‌شود.
دیتابیس این FK را reject می‌کند → **همه آپلودها شکست می‌خورند**.

**رفع:**
```kotlin
// UploadViewModel.kt - اضافه کردن userId
val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: ""
photoRepo.insertPhoto(
    albumId = albumId,
    groupId = savedStateHandle["groupId"] ?: "", // groupId هم باید از NavArgs بیاد
    uploadedBy = userId,
    ...
)
```

---

### 🔴 CRITICAL-04: متدهای ناموجود در PhotoRepository — کامپایل شکست می‌خورد

**فایل:** `ui/viewmodels/PhotoViewModel.kt`
```kotlin
// خط ۳۵: متدی که وجود ندارد
val result = photoRepo.getPhotos(albumId = "")   // albumId نمی‌تواند null باشد

// خط ۴۱: متد ناموجود
isLiked = photoRepo.isLiked(photoId)

// خط ۴۷ و ۵۱: متدهای ناموجود
photoRepo.unlikePhoto(photoId)
photoRepo.likePhoto(photoId)

// مدل Photo: خط ۶۷
likesCount = photo.likesCount  // فیلد در مدل "likeCount" است نه "likesCount"
```

**مشکل:** پروژه با این کدها **compile نمی‌شود**.

**رفع:** این متدها باید در `PhotoRepository` اضافه شوند:
```kotlin
suspend fun isLiked(photoId: String): Boolean { ... }
suspend fun likePhoto(photoId: String): Result<Unit> { ... }
suspend fun unlikePhoto(photoId: String): Result<Unit> { ... }
// و Photo.likeCount را به likesCount تغییر بده یا برعکس — یکپارچه کن
```

---

### 🔴 CRITICAL-05: RPC ناموجود — `get_unread_notification_count`

**فایل:** `data/remote/NotificationRepository.kt:36`
```kotlin
SupabaseClientProvider.client.postgrest.rpc(
    "get_unread_notification_count",  // ← این RPC در SQL ما نوشته نشد!
    ...
)
```

**مشکل:** این RPC در هیچ‌کدام از ۵ فایل SQL ما وجود ندارد → runtime exception.

**رفع:** یا این RPC را در دیتابیس اضافه کن:
```sql
create or replace function public.get_unread_notification_count(p_user_id uuid)
returns int language sql security definer as $$
    select count(*)::int from public.notifications
    where recipient_id = p_user_id and read_at is null;
$$;
```
یا آن را از کلاینت حذف کن (چون `unreadCount` از روی لیست موجود محاسبه می‌شه).

---

### 🔴 CRITICAL-06: پارامتر اشتباه RPC — `handle_join_request`

**فایل:** `data/remote/GroupRepository.kt:196`
```kotlin
// کلاینت می‌فرستد:
put("p_user_id", userId)

// SQL ما انتظار دارد (Part 3 SQL):
p_applicant_id uuid
```

**مشکل:** نام پارامتر `p_user_id` در کلاینت با `p_applicant_id` در RPC مغایرت دارد → همه تاییدیه‌های عضویت شکست می‌خورند.

**رفع:**
```kotlin
// GroupRepository.kt:196
put("p_applicant_id", userId)  // تغییر از p_user_id
```

---

### 🔴 CRITICAL-07: View ناموجود — `v_group_members_with_profiles`

**فایل:** `data/remote/GroupRepository.kt:304`
```kotlin
SupabaseClientProvider.client.postgrest["v_group_members_with_profiles"].select { ... }
```

**مشکل:** این View در هیچ‌کدام از فایل‌های SQL ما تعریف نشده است → runtime exception.

**رفع:** View را اضافه کن:
```sql
create or replace view public.v_group_members_with_profiles as
select gm.group_id, gm.user_id, gm.role, gm.status,
       p.display_name, p.username, p.avatar_url
from public.group_members gm
join public.profiles p on p.id = gm.user_id;
```

---

### 🔴 CRITICAL-08: `publicUrl()` روی bucket خصوصی (`photos`)

**فایل:** `data/remote/PhotoRepository.kt:180-181`
```kotlin
fun getPhotoUrl(storagePath: String): String {
    return SupabaseClientProvider.client.storage["photos"].publicUrl(storagePath)
}
```

**مشکل:** بر اساس معماری توافق‌شده، bucket `photos` باید **Private** باشد (فایل‌های عکس حساس).
`publicUrl()` یک URL بدون امضا تولید می‌کند که روی Private bucket **کار نمی‌کند** و 401 برمی‌گرداند.

**رفع:** از `createSignedUrl()` استفاده کن:
```kotlin
suspend fun getPhotoUrl(storagePath: String): String {
    return SupabaseClientProvider.client.storage["photos"]
        .createSignedUrl(storagePath, expiresIn = 3600)
}
// توجه: این متد async است، پس getPhotoUrl باید suspend شود
```

---

### 🔴 CRITICAL-09: `isMinifyEnabled = false` در Release Build

**فایل:** `app/build.gradle.kts:46`
```kotlin
buildTypes {
    release {
        isMinifyEnabled = false  // ← بحرانی از نظر امنیتی
        ...
    }
}
```

**مشکل:** در پروداکشن، کد obfuscate نمی‌شود. هر کاربر با APK decompiler می‌تواند:
- نام تمام کلاس‌ها و متدها را بخواند
- منطق بیزینس را ببیند
- کلیدهای BuildConfig را استخراج کند (اگر در کد inline شده باشند)

**رفع:**
```kotlin
isMinifyEnabled = true
isShrinkResources = true
```

---

### 🟠 CRITICAL-10: CoroutineScope بدون Job در `DeepLinkHandlerActivity` و `EkipMessagingService`

**فایل‌ها:**
- `DeepLinkHandlerActivity.kt:32`: `CoroutineScope(Dispatchers.IO).launch { ... }`
- `EkipMessagingService.kt:16`: `CoroutineScope(Dispatchers.IO).launch { ... }`

**مشکل:** اگر Activity قبل از پایان coroutine destroy شود، coroutine ادامه می‌یابد و
به Activity که دیگر وجود ندارد دسترسی می‌زند → **Memory Leak + کرش احتمالی**.

**رفع:**
```kotlin
// DeepLinkHandlerActivity
class DeepLinkHandlerActivity : ComponentActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()  // همیشه cancel کن
    }
    // استفاده: scope.launch { ... }
}

// EkipMessagingService: از lifecycleScope یا Job صریح استفاده کن
```

---

## 3️⃣ لیست بدهی‌های فنی (Technical Debt Registry)

### 🟡 DEBT-01: دو پکیج Model موازی و ناسازگار

```
data/model/Models.kt  — مدل‌های واقعی با @Serializable
model/Models.kt       — مدل‌های قدیمی با mock data (GroupItem, AlbumItem, CommentItem)
```

این دو فایل همزمان در پروژه وجود دارند. مدل `Screen` enum هم در `model/Models.kt` تعریف شده
اما `navigation/Screen.kt` هم وجود دارد. **باید `model/Models.kt` کاملاً حذف شود.**

---

### 🟡 DEBT-02: `GroupViewModel.fetchGroupDetail` — N+1 Query فاجعه‌بار

**فایل:** `ui/viewmodels/GroupViewModel.kt:38-42`
```kotlin
val result = groupRepo.getMyGroups("")  // همه گروه‌های کاربر را fetch می‌کند!
result.fold(
    onSuccess = { groups ->
        val group = groups.find { it.id == groupId }  // بعد filter می‌کند
    }
)
```

**مشکل:** به جای fetch یک گروه با ID، تمام گروه‌های کاربر را می‌آورد و در حافظه فیلتر می‌کند.

**رفع:** یک متد `getGroupById(id)` به Repository اضافه کن:
```kotlin
suspend fun getGroupById(groupId: String): Result<Group> = runCatching {
    SupabaseClientProvider.client.postgrest["groups"]
        .select { filter { eq("id" to groupId) } }
        .decodeSingle<Group>()
}
```

---

### 🟡 DEBT-03: مغایرت فیلد `visibility` vs `is_public`

**مشکل:** مدل `Group` دارد `visibility: String = "private"/"public"` ولی Schema ما `is_public: Boolean`.
تمام query‌ها روی `eq("visibility" to "public")` کار می‌کنند ولی جدول ما ستون `visibility` ندارد.

**رفع دو گزینه:**
```sql
-- گزینه ۱: در SQL اضافه کردن generated column
alter table public.groups
    add column visibility text generated always as
    (case when is_public then 'public' else 'private' end) stored;

-- گزینه ۲: (بهتر) در کد تغییر بده
-- Group.kt: @SerialName("is_public") val isPublic: Boolean = false
-- تمام filter‌ها: eq("is_public" to true)
```

---

### 🟡 DEBT-04: Race Condition در `toggleLike` — شمارنده نامعتبر

**فایل:** `data/remote/PhotoRepository.kt:116-148`
```kotlin
// ۱. fetch like_count
// ۲. update like_count = old + 1
// اگه دو کاربر همزمان این کار را بکنند → داده نادرست
```

**رفع:** با یک RPC آتمیک:
```sql
create or replace function public.toggle_like(p_photo_id uuid)
returns boolean language plpgsql security definer as $$
declare v_liked boolean;
begin
    if exists (select 1 from public.likes where photo_id=p_photo_id and user_id=auth.uid()) then
        delete from public.likes where photo_id=p_photo_id and user_id=auth.uid();
        v_liked := false;
    else
        insert into public.likes(photo_id, user_id) values(p_photo_id, auth.uid());
        v_liked := true;
    end if;
    return v_liked;
end;$$;
-- like_count باید از جدول likes با count() محاسبه شود، نه ستون جداگانه
```

---

### 🟡 DEBT-05: مسیر Storage ناقص — `groupId` از دست رفته

**فایل:** `ui/viewmodels/UploadViewModel.kt:95`
```kotlin
val storagePath = "${albumId}/originals/$photoId.jpg"
// باید طبق توافق باشد:
// {group_id}/{album_id}/originals/{photo_id}.jpg
```

**مغایرت:** مسیر توافق‌شده در README دیتابیس `{group_id}/{album_id}/originals/` است اما کد فقط `{album_id}/originals/` می‌سازد. این موضوع مدیریت Storage و policy‌های RLS را خراب می‌کند.

---

### 🟡 DEBT-06: Realtime Channel اشتباه در `NotificationRepository`

**فایل:** `data/remote/NotificationRepository.kt:87-109`
```kotlin
val channel = SupabaseClientProvider.client.realtime.createChannel("notifications:$userId")
// channel ساخته شده اما subscribe (join) نشده!
channel.postgresChangeFlow<...>(...).collect { ... }
// postgresChangeFlow قبل از subscribe کردن channel کار نمی‌کند
```

**مشکل:** Channel باید قبل از collect کردن، subscribe شود:
```kotlin
val channel = SupabaseClientProvider.client.realtime.channel("notifications:$userId")
val changeFlow = channel.postgresChangeFlow<RealtimePostgresChangeAction>("public") {
    table = "notifications"
    filter("recipient_id", FilterOperator.EQ, userId)
}
channel.subscribe()  // ← این خط مفقود است
changeFlow.collect { ... }
```

---

### 🟡 DEBT-07: `authViewModel` به عنوان remember — نه Hilt/DI

**فایل:** `MainActivity.kt:35`
```kotlin
val authViewModel = remember { AuthViewModel() }
```

ViewModel باید توسط `viewModel()` یا injection framework ایجاد شود، نه `remember { }`.
این باعث می‌شود که در rotation یا process death، ViewModel از نو ساخته شود.

---

### 🟡 DEBT-08: `delay(500)` در AuthRepository — Anti-Pattern

**فایل:** `data/remote/AuthRepository.kt:61`
```kotlin
kotlinx.coroutines.delay(500)  // Wait briefly then fetch
SupabaseClientProvider.client.postgrest["profiles"].select { ... }
```

Trigger `fn_handle_new_user` روی سرور async اجرا می‌شود. این `delay(500)` ممکن است کافی نباشد.

**رفع:** با retry + exponential backoff یا polling تا موفقیت:
```kotlin
repeat(5) { attempt ->
    delay(200L * (attempt + 1))
    val profile = runCatching { /* fetch */ }.getOrNull()
    if (profile != null) return@runCatching profile
}
throw Exception("Profile creation timeout")
```

---

### 🟡 DEBT-09: `EkipDatabase.fallbackToDestructiveMigration()` روی پروداکشن

**فایل:** `data/local/EkipDatabase.kt` (نسخه فعلی version=2)

بعد از release، هر تغییر در schema باعث می‌شود دیتابیس local تمام داده‌های کش کاربر را **پاک کند**.

**رفع:**
```kotlin
.addMigrations(MIGRATION_1_2)  // به جای fallbackToDestructiveMigration در پروداکشن
```

---

### 🟡 DEBT-10: `handleJoinRequest` پارامتر اشتباه (`p_user_id` vs `p_applicant_id`)

قبلاً در CRITICAL-06 مطرح شد اما از نظر debt هم قابل ذکر است چون نام‌گذاری inconsistent بین SQL و Kotlin وجود دارد.

---

### 🟡 DEBT-11: شش TODO رها شده در NavGraph — Feature ناقص

**فایل:** `navigation/EkipNavGraph.kt:126, 156, 205, 206, 221, 272`
```kotlin
onCreateGroup = { /* TODO: navigate to create group */ },
onCreateAlbum = { /* TODO: show CreateAlbumDialog */ },
onToggleTheme = { /* TODO */ },
onToggleLanguage = { /* TODO */ },
onNavigateToChangeAvatar = { /* TODO */ },
onInvite = { /* TODO */ }
```

این‌ها feature‌های اصلی App هستند و هیچ‌کدام پیاده‌سازی نشده‌اند.

---

### 🟡 DEBT-12: `mapError` روی Result — متد استاندارد نیست

**فایل:** `data/remote/GroupRepository.kt:245`
```kotlin
}.mapError { e -> ... }
```

`Result<T>` در Kotlin استاندارد متد `mapError` ندارد. این یا با extension function تعریف شده یا compile error است.

---

## 4️⃣ پیشنهادهای بهینه‌سازی (Optimization Advice)

### ⚡ OPT-01: Dependency Injection با Hilt

همه Repository‌ها با `PhotoRepository()` ساخته می‌شوند (Manual DI). استفاده از Hilt:
- آزمون‌پذیری (testability) بالا می‌رود
- Singleton lifecycle کنترل‌پذیر می‌شود
- حذف `remember { AuthViewModel() }` از Composable

---

### ⚡ OPT-02: Signed URL Cache با Coil

```kotlin
// به جای این:
AsyncImage(model = photo.storagePath)  // خام

// این:
AsyncImage(
    model = remember(photo.id) { photoRepo.getSignedUrl(photo.storagePath) },
    // یا با ImageLoader که Signed URL را cache کند
)
```

---

### ⚡ OPT-03: Paging 3 برای گرید عکس‌ها

در `PhotoRepository.getPhotos()` pagination با `offset/limit` پیاده شده اما در ViewModel از آن استفاده نمی‌شود. Paging 3 Library این را به شکل یکپارچه با Compose مدیریت می‌کند.

---

### ⚡ OPT-04: StateFlow به جای mutableStateOf در ViewModelها

```kotlin
// فعلی (Compose-dependent):
var groupsState by mutableStateOf<UiState<List<Group>>>(UiState.Empty)

// بهتر (testable، lifecycle-aware):
private val _groupsState = MutableStateFlow<UiState<List<Group>>>(UiState.Empty)
val groupsState = _groupsState.asStateFlow()
```

---

### ⚡ OPT-05: Cache TTL در Room

داده‌های Room هیچ‌وقت expire نمی‌شوند. یک فیلد `cached_at` به موجودیت‌ها اضافه کن و وقتی بیش از X دقیقه گذشت، remote fetch را اجبار کن.

---

### ⚡ OPT-06: `AlbumGridScreen.kt:191` — مستقیم `storagePath` به Coil داده می‌شود

```kotlin
.data(photo.storagePath)  // این یه path داخلی است، نه URL
```

Coil نمی‌تواند مستقیم storage path سوپابیس را باز کند. باید URL کامل یا signed URL باشد:
```kotlin
.data(photo.url ?: getSignedUrl(photo.storagePath))
```

---

## 📋 خلاصه اولویت‌بندی اقدامات

### قبل از هر چیز — Compile Fix (بدون این‌ها پروژه build نمی‌شود):
1. **CRITICAL-04**: اضافه کردن `isLiked()`, `likePhoto()`, `unlikePhoto()` به PhotoRepository
2. **CRITICAL-04**: رفع `likesCount` vs `likeCount` در Photo model

### Sprint 1 — Data Integrity (بدون این‌ها هیچ feature‌ای کار نمی‌کند):
3. **CRITICAL-01**: یکپارچه‌سازی `uploader_id` vs `uploaded_by`
4. **CRITICAL-02**: تغییر `owner_id` به `creator_id` در GroupRepository
5. **CRITICAL-03**: پر کردن `uploadedBy` و `groupId` در UploadViewModel
6. **CRITICAL-06**: تصحیح `p_user_id` به `p_applicant_id`
7. **CRITICAL-07**: اضافه کردن View `v_group_members_with_profiles` به SQL
8. **DEBT-03**: رفع `visibility` vs `is_public` مغایرت

### Sprint 2 — Security:
9. **CRITICAL-08**: تغییر `publicUrl()` به `createSignedUrl()` برای bucket photos
10. **CRITICAL-09**: فعال کردن `isMinifyEnabled = true`
11. **CRITICAL-10**: رفع CoroutineScope leak در Activity و Service

### Sprint 3 — Tech Debt:
12. **CRITICAL-05**: اضافه کردن RPC `get_unread_notification_count`
13. **DEBT-01**: حذف `model/Models.kt` قدیمی
14. **DEBT-02**: رفع N+1 Query در GroupViewModel
15. **DEBT-04**: جایگزینی `toggleLike` با RPC آتمیک
16. **DEBT-06**: رفع Realtime subscribe مفقود
