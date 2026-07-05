package com.ekip.app.data.remote

import com.ekip.app.EkipApplication
import com.ekip.app.data.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

class AutoSavingList<T>(
    private val delegate: MutableList<T>,
    private val onModified: () -> Unit
) : MutableList<T> by delegate {
    override fun add(element: T): Boolean {
        val result = delegate.add(element)
        if (result) onModified()
        return result
    }
    override fun add(index: Int, element: T) {
        delegate.add(index, element)
        onModified()
    }
    override fun addAll(elements: Collection<T>): Boolean {
        val result = delegate.addAll(elements)
        if (result) onModified()
        return result
    }
    override fun addAll(index: Int, elements: Collection<T>): Boolean {
        val result = delegate.addAll(index, elements)
        if (result) onModified()
        return result
    }
    override fun clear() {
        delegate.clear()
        onModified()
    }
    override fun remove(element: T): Boolean {
        val result = delegate.remove(element)
        if (result) onModified()
        return result
    }
    override fun removeAt(index: Int): T {
        val result = delegate.removeAt(index)
        onModified()
        return result
    }
    override fun removeAll(elements: Collection<T>): Boolean {
        val result = delegate.removeAll(elements)
        if (result) onModified()
        return result
    }
    override fun retainAll(elements: Collection<T>): Boolean {
        val result = delegate.retainAll(elements)
        if (result) onModified()
        return result
    }
    override fun set(index: Int, element: T): T {
        val result = delegate.set(index, element)
        onModified()
        return result
    }
}

object DemoData {
    var forceDemoMode: Boolean = false
        get() {
            return try {
                val context = com.ekip.app.EkipApplication.instance
                val prefs = context.getSharedPreferences("ekip_prefs", android.content.Context.MODE_PRIVATE)
                prefs.getBoolean("force_demo_mode", false)
            } catch (_: Exception) {
                field
            }
        }
        set(value) {
            field = value
            try {
                val context = com.ekip.app.EkipApplication.instance
                val prefs = context.getSharedPreferences("ekip_prefs", android.content.Context.MODE_PRIVATE)
                prefs.edit().putBoolean("force_demo_mode", value).apply()
            } catch (_: Exception) {}
        }

    val isDemoMode: Boolean
        get() {
            if (forceDemoMode) return true
            val buildUrl = com.ekip.app.BuildConfig.SUPABASE_URL
            val buildKey = com.ekip.app.BuildConfig.SUPABASE_ANON_KEY
            return try {
                val context = com.ekip.app.EkipApplication.instance
                val prefs = context.getSharedPreferences("ekip_prefs", android.content.Context.MODE_PRIVATE)
                val savedUrl = prefs.getString("supabase_url", "") ?: ""
                val savedKey = prefs.getString("supabase_anon_key", "") ?: ""

                val url = if (savedUrl.isNotBlank()) savedUrl else buildUrl
                val key = if (savedKey.isNotBlank()) savedKey else buildKey

                url.contains("placeholder") || url.isEmpty() || key.isEmpty() || key == "placeholder"
            } catch (_: Exception) {
                buildUrl.contains("placeholder") || buildUrl.isEmpty() || buildKey.isEmpty() || buildKey == "placeholder"
            }
        }

    private var isSavingEnabled = true

    // Active User
    var currentUser: UserProfile = UserProfile(
        id = "demo-user-123",
        displayName = "کاربر دمو | Demo User",
        username = "demo_user",
        email = "demo@ekip.com",
        bio = "این یک حساب نمایشی برای بررسی و تست پروژه است. | This is a demo account for testing the project.",
        avatarLetter = "D",
        avatarUrl = null,
        languagePref = "fa"
    )
        set(value) {
            field = value
            saveChanges()
        }

    // In-memory Lists (wrapped for persistence)
    val groups = AutoSavingList(mutableListOf<Group>()) { saveChanges() }
    val groupMembers = AutoSavingList(mutableListOf<GroupMember>()) { saveChanges() }
    val albums = AutoSavingList(mutableListOf<Album>()) { saveChanges() }
    val photos = AutoSavingList(mutableListOf<Photo>()) { saveChanges() }
    val comments = AutoSavingList(mutableListOf<Comment>()) { saveChanges() }
    val notifications = AutoSavingList(mutableListOf<EkipNotification>()) { saveChanges() }
    val likes = AutoSavingList(mutableListOf<Pair<String, String>>()) { saveChanges() }

    init {
        loadSavedData()
    }

    private fun loadSavedData() {
        try {
            isSavingEnabled = false
            val context = EkipApplication.instance
            val prefs = context.getSharedPreferences("ekip_demo_prefs", android.content.Context.MODE_PRIVATE)
            val hasSavedData = prefs.getBoolean("has_saved_data", false)
            if (hasSavedData) {
                val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

                // Load currentUser
                val uStr = prefs.getString("currentUser", null)
                if (uStr != null) {
                    currentUser = json.decodeFromString<UserProfile>(uStr)
                }

                // Load lists
                val gStr = prefs.getString("groups", null)
                if (gStr != null) {
                    groups.clear()
                    groups.addAll(json.decodeFromString<List<Group>>(gStr))
                }

                val mStr = prefs.getString("groupMembers", null)
                if (mStr != null) {
                    groupMembers.clear()
                    groupMembers.addAll(json.decodeFromString<List<GroupMember>>(mStr))
                }

                val aStr = prefs.getString("albums", null)
                if (aStr != null) {
                    albums.clear()
                    albums.addAll(json.decodeFromString<List<Album>>(aStr))
                }

                val pStr = prefs.getString("photos", null)
                if (pStr != null) {
                    photos.clear()
                    photos.addAll(json.decodeFromString<List<Photo>>(pStr))
                }

                val cStr = prefs.getString("comments", null)
                if (cStr != null) {
                    comments.clear()
                    comments.addAll(json.decodeFromString<List<Comment>>(cStr))
                }

                val nStr = prefs.getString("notifications", null)
                if (nStr != null) {
                    notifications.clear()
                    notifications.addAll(json.decodeFromString<List<EkipNotification>>(nStr))
                }

                val lStr = prefs.getString("likes_list", null)
                if (lStr != null) {
                    likes.clear()
                    val likesList = json.decodeFromString<List<String>>(lStr)
                    likes.addAll(likesList.mapNotNull {
                        val parts = it.split(":", limit = 2)
                        if (parts.size == 2) Pair(parts[0], parts[1]) else null
                    })
                }
            } else {
                setupMockData()
            }
        } catch (e: Exception) {
            setupMockData()
        } finally {
            isSavingEnabled = true
        }
    }

    fun saveChanges() {
        if (!isSavingEnabled) return
        try {
            val context = EkipApplication.instance
            val prefs = context.getSharedPreferences("ekip_demo_prefs", android.content.Context.MODE_PRIVATE)
            val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            prefs.edit().apply {
                putBoolean("has_saved_data", true)
                putString("currentUser", json.encodeToString(currentUser))
                putString("groups", json.encodeToString(groups.toList()))
                putString("groupMembers", json.encodeToString(groupMembers.toList()))
                putString("albums", json.encodeToString(albums.toList()))
                putString("photos", json.encodeToString(photos.toList()))
                putString("comments", json.encodeToString(comments.toList()))
                putString("notifications", json.encodeToString(notifications.toList()))

                val likesList = likes.map { "${it.first}:${it.second}" }
                putString("likes_list", json.encodeToString(likesList))
                apply()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupMockData() {
        val groupId1 = "group-1"
        val groupId2 = "group-2"
        val groupId3 = "group-3"

        // 1. Groups
        groups.add(
            Group(
                id = groupId1,
                name = "طبیعت‌گردان ایران | Iran Nature Explorers",
                description = "گروهی برای هماهنگی و اشتراک‌گذاری تصاویر سفرهای طبیعت‌گردی، کوهنوردی و کمپینگ در سراسر ایران. | Group for coordinating and sharing images of nature trips, hiking, and camping across Iran.",
                coverUrl = "https://images.unsplash.com/photo-1501555088652-021faa106b9b?q=80&w=600",
                isPublic = true,
                creatorId = "demo-user-123",
                createdAt = "2026-01-10T12:00:00Z",
                updatedAt = "2026-06-25T14:30:00Z"
            )
        )
        groups.add(
            Group(
                id = groupId2,
                name = "باشگاه عکاسی شهری | Urban Photo Club",
                description = "مکانی برای اشتراک‌گذاری عکس‌های خیابانی، معماری مدرن و کلاسیک و زندگی روزمره در شهرها. | A place to share street photography, modern/classic architecture, and daily city life.",
                coverUrl = "https://images.unsplash.com/photo-1486406146926-c627a92ad1ab?q=80&w=600",
                isPublic = true,
                creatorId = "user-alice",
                createdAt = "2026-02-15T10:00:00Z",
                updatedAt = "2026-06-20T09:15:00Z"
            )
        )
        groups.add(
            Group(
                id = groupId3,
                name = "باشگاه هنر و طراحی | Art & Design Collective",
                description = "گروهی اختصاصی برای اشتراک‌گذاری اسکچ‌ها، ایده های طراحی و پروژه‌های هنری خلاقانه. | Dedicated group to share sketches, design ideas, and creative art projects.",
                coverUrl = "https://images.unsplash.com/photo-1513364776144-60967b0f800f?q=80&w=600",
                isPublic = false,
                creatorId = "user-bob",
                createdAt = "2026-03-01T08:00:00Z",
                updatedAt = "2026-06-18T11:45:00Z"
            )
        )

        // 2. Members
        // Group 1 members
        groupMembers.add(GroupMember("m1", groupId1, "demo-user-123", currentUser.displayName, currentUser.username, null, "D", 1, "creator", "active", true, true, true, "2026-01-10T12:00:00Z"))
        groupMembers.add(GroupMember("m2", groupId1, "user-alice", "الیس | Alice", "alice_pic", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?q=80&w=150", "A", 2, "admin", "active", true, true, false, "2026-01-11T09:00:00Z"))
        groupMembers.add(GroupMember("m3", groupId1, "user-bob", "باب | Bob", "bob_art", null, "B", 3, "member", "active", false, false, false, "2026-01-12T15:30:00Z"))

        // Group 2 members
        groupMembers.add(GroupMember("m4", groupId2, "demo-user-123", currentUser.displayName, currentUser.username, null, "D", 1, "member", "active", false, true, false, "2026-02-16T11:00:00Z"))
        groupMembers.add(GroupMember("m5", groupId2, "user-alice", "الیس | Alice", "alice_pic", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?q=80&w=150", "A", 2, "creator", "active", true, true, true, "2026-02-15T10:00:00Z"))

        // Group 3 members
        groupMembers.add(GroupMember("m6", groupId3, "demo-user-123", currentUser.displayName, currentUser.username, null, "D", 1, "member", "active", false, false, false, "2026-03-02T14:00:00Z"))
        groupMembers.add(GroupMember("m7", groupId3, "user-bob", "باب | Bob", "bob_art", null, "B", 3, "creator", "active", true, true, true, "2026-03-01T08:00:00Z"))

        // 3. Albums
        val albumId1 = "album-1"
        val albumId2 = "album-2"
        val albumId3 = "album-3"

        albums.add(Album(albumId1, groupId1, "سفر به دماوند | Damavand Trip", "تصاویر صعود خاطره‌انگیز به قله دماوند در بهار. | Photos from the memorable climb to Damavand peak in spring.", "https://images.unsplash.com/photo-1544816155-12df9643f363?q=80&w=400", 3, false, "2026-05-12T08:00:00Z", "2026-05-15T18:00:00Z"))
        albums.add(Album(albumId2, groupId1, "کویر مرنجاب | Maranjab Desert", "سکوت و زیبایی شب‌های کویر مرنجاب. | The silence and beauty of Maranjab desert nights.", "https://images.unsplash.com/photo-1509316975850-ff9c5deb0cd9?q=80&w=400", 2, false, "2026-06-01T10:00:00Z", "2026-06-03T20:00:00Z"))
        albums.add(Album(albumId3, groupId2, "معماری تهران | Tehran Architecture", "نگاهی نزدیک به سازه‌ها و برج‌های معروف پایتخت. | A close look at famous structures and towers of the capital.", "https://images.unsplash.com/photo-1508962914676-134849a727f0?q=80&w=400", 2, true, "2026-02-15T11:00:00Z", "2026-02-15T11:00:00Z"))

        // 4. Photos
        // Album 1 (Damavand) Photos
        photos.add(
            Photo(
                id = "photo-1",
                albumId = albumId1,
                groupId = groupId1,
                uploadedBy = "demo-user-123",
                storagePath = "photos/p1.jpg",
                url = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?q=80&w=600",
                caption = "غروب شگفت‌انگیز در کمپ اول دماوند. | Amazing sunset at Damavand first camp.",
                likeCount = 8,
                createdAt = "2026-05-12T19:30:00Z",
                editMetadata = buildJsonObject {
                    put("latitude", 35.95)
                    put("longitude", 52.11)
                }
            )
        )
        photos.add(
            Photo(
                id = "photo-2",
                albumId = albumId1,
                groupId = groupId1,
                uploadedBy = "user-alice",
                storagePath = "photos/p2.jpg",
                url = "https://images.unsplash.com/photo-1519681393784-d120267933ba?q=80&w=600",
                caption = "صبح سرد و قله پوشیده از برف. | Cold morning and the snow-capped peak.",
                likeCount = 12,
                createdAt = "2026-05-13T07:15:00Z"
            )
        )
        photos.add(
            Photo(
                id = "photo-3",
                albumId = albumId1,
                groupId = groupId1,
                uploadedBy = "user-bob",
                storagePath = "photos/p3.jpg",
                url = "https://images.unsplash.com/photo-1482862549707-f63cb32c5fd9?q=80&w=600",
                caption = "مسیر صعود و دشت شقایق‌ها در دامنه‌ها. | The climbing path and anemone plains on slopes.",
                likeCount = 5,
                createdAt = "2026-05-13T11:45:00Z"
            )
        )

        // Album 2 (Desert) Photos
        photos.add(
            Photo(
                id = "photo-4",
                albumId = albumId2,
                groupId = groupId1,
                uploadedBy = "user-alice",
                storagePath = "photos/p4.jpg",
                url = "https://images.unsplash.com/photo-1473580044384-7ba9967e16a0?q=80&w=600",
                caption = "تپه‌های شنی بیکران کویر مرنجاب در غروب. | Endless sand dunes of Maranjab desert at sunset.",
                likeCount = 15,
                createdAt = "2026-06-01T18:40:00Z"
            )
        )
        photos.add(
            Photo(
                id = "photo-5",
                albumId = albumId2,
                groupId = groupId1,
                uploadedBy = "demo-user-123",
                storagePath = "photos/p5.jpg",
                url = "https://images.unsplash.com/photo-1506318137071-a8e063b4bec0?q=80&w=600",
                caption = "کهکشان راه شیری در آسمان صاف کویر مرنجاب. | Milky Way galaxy in the clear sky of Maranjab desert.",
                likeCount = 23,
                createdAt = "2026-06-02T01:10:00Z",
                editMetadata = buildJsonObject {
                    put("latitude", 34.29)
                    put("longitude", 51.85)
                }
            )
        )

        // Album 3 (Tehran) Photos
        photos.add(
            Photo(
                id = "photo-6",
                albumId = albumId3,
                groupId = groupId2,
                uploadedBy = "user-alice",
                storagePath = "photos/p6.jpg",
                url = "https://images.unsplash.com/photo-1542838132-92c53300491e?q=80&w=600",
                caption = "برج آزادی تهران در زیر باران بهاری. | Azadi Tower of Tehran under spring rain.",
                likeCount = 19,
                createdAt = "2026-02-15T15:20:00Z"
            )
        )
        photos.add(
            Photo(
                id = "photo-7",
                albumId = albumId3,
                groupId = groupId2,
                uploadedBy = "demo-user-123",
                storagePath = "photos/p7.jpg",
                url = "https://images.unsplash.com/photo-1477959858617-67f85cf4f1df?q=80&w=600",
                caption = "برج میلاد تهران در نمای شب. | Milad Tower of Tehran in night view.",
                likeCount = 14,
                createdAt = "2026-02-16T20:15:00Z"
            )
        )

        // 5. Comments
        comments.add(Comment("c1", "photo-1", "user-alice", "الیس | Alice", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?q=80&w=150", "چه عکس شگفت‌انگیزی! رنگ‌ها فوق‌العاده هستند. | What an amazing photo! The colors are outstanding.", "2026-05-12T20:00:00Z"))
        comments.add(Comment("c2", "photo-1", "user-bob", "باب | Bob", null, "سفر عالی بود، خوشحالم که عکاس خوبی مثل تو همراهمون بود! | Great trip, glad we had a good photographer like you!", "2026-05-12T20:30:00Z"))
        comments.add(Comment("c3", "photo-5", "user-alice", "الیس | Alice", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?q=80&w=150", "فوق‌العاده زیباست! از چه لنزی استفاده کردی؟ | Absolutely beautiful! What lens did you use?", "2026-06-02T09:00:00Z"))

        // 6. Notifications
        notifications.add(
            EkipNotification(
                id = "n1",
                userId = "demo-user-123",
                type = "like",
                entityType = "photo",
                entityId = "photo-1",
                body = "الیس عکس شما را در آلبوم 'سفر به دماوند' پسندید. | Alice liked your photo in 'Damavand Trip' album.",
                createdAt = "2026-05-12T20:05:00Z",
                actorId = "user-alice",
                actorName = "الیس | Alice",
                actorAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?q=80&w=150"
            )
        )
        notifications.add(
            EkipNotification(
                id = "n2",
                userId = "demo-user-123",
                type = "comment",
                entityType = "photo",
                entityId = "photo-1",
                body = "باب روی عکس شما در آلبوم 'سفر به دماوند' دیدگاه گذاشت. | Bob commented on your photo in 'Damavand Trip' album.",
                createdAt = "2026-05-12T20:30:00Z",
                actorId = "user-bob",
                actorName = "باب | Bob"
            )
        )
    }

    fun resetToDefaults() {
        try {
            isSavingEnabled = false
            val context = EkipApplication.instance
            val prefs = context.getSharedPreferences("ekip_demo_prefs", android.content.Context.MODE_PRIVATE)
            prefs.edit().clear().apply()

            // Reset current user profile back to default
            currentUser = UserProfile(
                id = "demo-user-123",
                displayName = "کاربر دمو | Demo User",
                username = "demo_user",
                email = "demo@ekip.com",
                bio = "این یک حساب نمایشی برای بررسی و تست پروژه است. | This is a demo account for testing the project.",
                avatarLetter = "D",
                avatarUrl = null,
                languagePref = "fa"
            )

            // Clear lists
            groups.clear()
            groupMembers.clear()
            albums.clear()
            photos.clear()
            comments.clear()
            notifications.clear()
            likes.clear()

            // Setup mock data again
            setupMockData()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            isSavingEnabled = true
        }
    }
}
