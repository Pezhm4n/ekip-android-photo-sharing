package com.ekip.app.data.remote

import com.ekip.app.data.model.ExploreGroup
import com.ekip.app.data.model.Group
import com.ekip.app.data.model.GroupInvite
import com.ekip.app.data.model.GroupMember
import com.ekip.app.data.model.UserProfile
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import com.ekip.app.util.mapError
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GroupRepository @Inject constructor() {
    private val supabaseClient: io.github.jan.supabase.SupabaseClient
        get() = SupabaseClientProvider.client

    suspend fun createGroup(
        name: String,
        description: String,
        isPublic: Boolean,
        maxMembers: Int,
        avatarLetter: String,
        groupCode: String? = null
    ): Result<Group> = runCatching {
        if (DemoData.isDemoMode) {
            val id = "group-" + System.currentTimeMillis()
            val group = Group(
                id = id,
                name = name,
                description = description,
                coverUrl = "https://images.unsplash.com/photo-1501555088652-021faa106b9b?q=80&w=600",
                isPublic = isPublic,
                groupCode = groupCode,
                creatorId = DemoData.currentUser.id,
                createdAt = "2026-06-28T00:00:00Z",
                updatedAt = "2026-06-28T00:00:00Z"
            )
            DemoData.groups.add(0, group)
            DemoData.groupMembers.add(
                GroupMember(
                    id = "member-" + System.currentTimeMillis(),
                    groupId = id,
                    userId = DemoData.currentUser.id,
                    displayName = DemoData.currentUser.displayName,
                    username = DemoData.currentUser.username,
                    avatarUrl = DemoData.currentUser.avatarUrl,
                    avatarLetter = DemoData.currentUser.avatarLetter ?: "?",
                    role = "creator",
                    status = "active",
                    joinedAt = "2026-06-28T00:00:00Z"
                )
            )
            return@runCatching group
        }
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: SupabaseClientProvider.activeUserIdInMemory
            ?: throw Exception("User not authenticated")

        val json = buildJsonObject {
            put("name", name)
            put("description", description)
            put("is_public", isPublic)
            if (isPublic && !groupCode.isNullOrBlank()) {
                put("group_code", groupCode)
            }
            put("creator_id", userId)
        }

        val group = supabaseClient.postgrest["groups"].insert(json) {
            select()
        }.decodeSingle<Group>()

        // Creator is auto-added as member by DB trigger trg_t3_creator_auto_member
        // As a robust safeguard, we also explicitly insert the creator in case the trigger is missing
        try {
            val memberJson = buildJsonObject {
                put("group_id", group.id)
                put("user_id", userId)
                put("role", "creator")
                put("status", "active")
                put("can_invite", true)
                put("can_create_albums", true)
                put("can_delete_others", true)
            }
            supabaseClient.postgrest["group_members"].insert(memberJson)
        } catch (e: Exception) {
            // Ignore if already inserted by trigger or constraint violation
        }

        group
    }

    suspend fun getMyGroups(userId: String): Result<List<Group>> = runCatching {
        if (DemoData.isDemoMode) {
            val userGroupIds = DemoData.groupMembers
                .filter { it.userId == userId && it.status == "active" }
                .map { it.groupId }
            return@runCatching DemoData.groups.filter { it.id in userGroupIds }
        }
        // Get groups where user is a member via group_members join
        val memberGroupIds = supabaseClient.postgrest["group_members"]
            .select {
                filter { eq("user_id", userId) }
            }
            .decodeList<JsonMember>()

        if (memberGroupIds.isEmpty()) return@runCatching emptyList()

        val ids = memberGroupIds.map { it.groupId }
        val groups = supabaseClient.postgrest["groups"]
            .select {
                filter { isIn("id", ids) }
                order("updated_at", Order.DESCENDING)
            }
            .decodeList<Group>()

        groups.map { group ->
            val count = supabaseClient.postgrest["group_members"]
                .select {
                    filter {
                        and {
                            eq("group_id", group.id)
                            eq("status", "active")
                        }
                    }
                }.decodeList<GroupMember>().size
            group.copy(memberCount = count)
        }
    }

    suspend fun getGroupById(groupId: String): Result<Group> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.groups.firstOrNull { it.id == groupId }
                ?: throw Exception("Group not found")
        }
        val group = supabaseClient.postgrest["groups"]
            .select {
                filter { eq("id", groupId) }
            }
            .decodeSingle<Group>()

        val count = supabaseClient.postgrest["group_members"]
            .select {
                filter {
                    and {
                        eq("group_id", group.id)
                        eq("status", "active")
                    }
                }
            }.decodeList<GroupMember>().size

        group.copy(memberCount = count)
    }

    suspend fun getPublicGroups(
        searchQuery: String? = null,
        category: String? = null
    ): Result<List<Group>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.groups.filter {
                it.isPublic && (searchQuery.isNullOrBlank() || it.name.contains(searchQuery, ignoreCase = true))
            }
        }
        supabaseClient.postgrest["groups"]
            .select {
                filter {
                    and {
                        eq("is_public", true)
                        if (!searchQuery.isNullOrBlank()) {
                            ilike("name", "%$searchQuery%")
                        }
                    }
                }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Group>()
    }

    suspend fun getGroupMembers(groupId: String): Result<List<GroupMember>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.groupMembers.filter { it.groupId == groupId }
        }
        val dtos = supabaseClient.postgrest["group_members"]
            .select(columns = Columns.raw("*,profiles(display_name, username, avatar_url)")) {
                filter { eq("group_id", groupId) }
            }
            .decodeList<GroupMemberWithProfileDto>()

        dtos.map { dto ->
            GroupMember(
                id = dto.id,
                groupId = dto.groupId,
                userId = dto.userId,
                displayName = dto.profiles?.displayName.orEmpty(),
                username = dto.profiles?.username.orEmpty(),
                avatarUrl = dto.profiles?.avatarUrl,
                avatarLetter = dto.profiles?.displayName?.take(1)?.uppercase() ?: "?",
                avatarColor = dto.profiles?.avatarColor,
                role = dto.role,
                status = dto.status,
                canInvite = dto.canInvite,
                canCreateAlbums = dto.canCreateAlbums,
                canDeleteOthers = dto.canDeleteOthers,
                joinedAt = dto.joinedAt
            )
        }
    }

    suspend fun joinGroup(inviteCode: String): Result<Group> = runCatching {
        if (DemoData.isDemoMode) {
            val group = DemoData.groups.firstOrNull { it.groupCode == inviteCode || it.id == inviteCode }
                ?: DemoData.groups.firstOrNull()
                ?: throw Exception("Group not found")
            val isAlreadyMember = DemoData.groupMembers.any { it.groupId == group.id && it.userId == DemoData.currentUser.id }
            if (!isAlreadyMember) {
                DemoData.groupMembers.add(
                    GroupMember(
                        id = "member-" + System.currentTimeMillis(),
                        groupId = group.id,
                        userId = DemoData.currentUser.id,
                        displayName = DemoData.currentUser.displayName,
                        username = DemoData.currentUser.username,
                        avatarUrl = DemoData.currentUser.avatarUrl,
                        avatarLetter = DemoData.currentUser.avatarLetter ?: "?",
                        role = "member",
                        status = "active",
                        joinedAt = "2026-06-28T00:00:00Z"
                    )
                )
            }
            return@runCatching group
        }
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: SupabaseClientProvider.activeUserIdInMemory
            ?: throw Exception("User not authenticated")

        // For now, invite codes can be group codes or group IDs
        val matchedGroup = try {
            // First try matching by group_code
            supabaseClient.postgrest["groups"]
                .select {
                    filter { eq("group_code", inviteCode) }
                }
                .decodeList<Group>().firstOrNull()
        } catch (_: Exception) {
            null
        } ?: try {
            // Fallback to match by id
            supabaseClient.postgrest["groups"]
                .select {
                    filter { eq("id", inviteCode) }
                }
                .decodeList<Group>().firstOrNull()
        } catch (_: Exception) {
            null
        } ?: throw Exception("Group not found with that code or ID")

        val groupId = matchedGroup.id

        // Check if already a member
        val existingMembers = supabaseClient.postgrest["group_members"]
            .select {
                filter {
                    and {
                        eq("group_id", groupId)
                        eq("user_id", userId)
                    }
                }
            }
            .decodeList<GroupMember>()

        if (existingMembers.isNotEmpty()) {
            throw Exception("Already a member of this group")
        }

        // Add member
        val memberJson = buildJsonObject {
            put("group_id", groupId)
            put("user_id", userId)
            put("role", "member")
        }
        supabaseClient.postgrest["group_members"].insert(memberJson)

        // Fetch the group details
        supabaseClient.postgrest["groups"]
            .select {
                filter { eq("id", groupId) }
            }
            .decodeSingle<Group>()
    }

    suspend fun leaveGroup(groupId: String): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            DemoData.groupMembers.removeAll { it.groupId == groupId && it.userId == DemoData.currentUser.id }
            return@runCatching Unit
        }
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: SupabaseClientProvider.activeUserIdInMemory
            ?: throw Exception("User not authenticated")

        supabaseClient.postgrest["group_members"]
            .delete {
                filter {
                    and {
                        eq("group_id", groupId)
                        eq("user_id", userId)
                    }
                }
            }
    }

    suspend fun removeMember(groupId: String, userId: String): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            DemoData.groupMembers.removeAll { it.groupId == groupId && it.userId == userId }
            return@runCatching Unit
        }
        supabaseClient.postgrest["group_members"]
            .delete {
                filter {
                    and {
                        eq("group_id", groupId)
                        eq("user_id", userId)
                    }
                }
            }
    }

    suspend fun updateGroup(groupId: String, updates: Map<String, Any>): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            val index = DemoData.groups.indexOfFirst { it.id == groupId }
            if (index != -1) {
                val g = DemoData.groups[index]
                DemoData.groups[index] = g.copy(
                    name = updates["name"] as? String ?: g.name,
                    description = updates["description"] as? String ?: g.description,
                    isPublic = updates["is_public"] as? Boolean ?: g.isPublic,
                    groupCode = updates["group_code"] as? String ?: g.groupCode,
                    coverUrl = updates["cover_url"] as? String ?: g.coverUrl
                )
            }
            return@runCatching Unit
        }
        val json = buildJsonObject {
            updates.forEach { (key, value) ->
                when (value) {
                    is String -> put(key, value)
                    is Int -> put(key, value)
                    is Boolean -> put(key, value)
                    is Long -> put(key, value)
                    is Float -> put(key, value.toDouble())
                    is Double -> put(key, value)
                }
            }
        }
        supabaseClient.postgrest["groups"].update(json) {
            filter { eq("id", groupId) }
        }
    }

    suspend fun deleteGroup(groupId: String): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            DemoData.groups.removeAll { it.id == groupId }
            DemoData.groupMembers.removeAll { it.groupId == groupId }
            return@runCatching Unit
        }
        supabaseClient.postgrest["groups"].delete {
            filter { eq("id", groupId) }
        }
    }

    suspend fun handleJoinRequest(groupId: String, applicantId: String, action: String): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) return@runCatching Unit
        supabaseClient.postgrest.rpc(
            "handle_join_request",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_user_id", applicantId)
                put("p_action", action)
            }
        )
    }

    suspend fun generateInviteLink(groupId: String): Result<GroupInvite> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching GroupInvite(
                id = "invite-" + System.currentTimeMillis(),
                groupId = groupId,
                token = "token-" + System.currentTimeMillis(),
                createdBy = DemoData.currentUser.id,
                maxUses = 10,
                usesCount = 0,
                expiresAt = "2026-12-31T23:59:59Z",
                isActive = true,
                createdAt = "2026-06-28T00:00:00Z"
            )
        }
        try {
            supabaseClient.postgrest.rpc(
                "generate_invite_link",
                buildJsonObject {
                    put("p_group_id", groupId)
                }
            ).decodeSingle<GroupInvite>()
        } catch (e: Exception) {
            val userId = supabaseClient.auth.currentUserOrNull()?.id ?: throw Exception("Unauthorized")
            supabaseClient.postgrest["group_invites"]
                .insert(
                    buildJsonObject {
                        put("group_id", groupId)
                        put("created_by", userId)
                    }
                ) {
                    select()
                }
                .decodeSingle<GroupInvite>()
        }
    }

    suspend fun getGroupInvites(groupId: String): Result<List<GroupInvite>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching listOf(
                GroupInvite(
                    id = "invite-" + System.currentTimeMillis(),
                    groupId = groupId,
                    token = "token-" + System.currentTimeMillis(),
                    createdBy = DemoData.currentUser.id,
                    maxUses = 10,
                    usesCount = 0,
                    expiresAt = "2026-12-31T23:59:59Z",
                    isActive = true,
                    createdAt = "2026-06-28T00:00:00Z"
                )
            )
        }
        supabaseClient.postgrest["group_invites"]
            .select {
                filter { eq("id", groupId) }
            }
            .decodeList<GroupInvite>()
    }

    suspend fun joinViaInvite(token: String): Result<Group> = runCatching {
        if (DemoData.isDemoMode) {
            val group = DemoData.groups.firstOrNull() ?: throw Exception("No group available")
            val isAlreadyMember = DemoData.groupMembers.any { it.groupId == group.id && it.userId == DemoData.currentUser.id }
            if (!isAlreadyMember) {
                DemoData.groupMembers.add(
                    GroupMember(
                        id = "member-" + System.currentTimeMillis(),
                        groupId = group.id,
                        userId = DemoData.currentUser.id,
                        displayName = DemoData.currentUser.displayName,
                        username = DemoData.currentUser.username,
                        avatarUrl = DemoData.currentUser.avatarUrl,
                        avatarLetter = DemoData.currentUser.avatarLetter ?: "?",
                        role = "member",
                        status = "active",
                        joinedAt = "2026-06-28T00:00:00Z"
                    )
                )
            }
            return@runCatching group
        }
        val response = supabaseClient.postgrest.rpc(
            "join_via_invite",
            buildJsonObject { put("p_token", token) }
        )
        // Response is a JSON object with group_id (or status like "already_member")
        val json = decodeResponse(response.toString())
        val groupId = json["group_id"]
            ?: throw Exception(
                when (json["status"]) {
                    "already_member" -> "You are already a member of this group"
                    "group_full" -> "This group is full"
                    "invite_expired" -> "This invite link has expired"
                    "invite_max_uses" -> "This invite link has reached its maximum uses"
                    else -> "Invalid or expired invite token"
                }
            )

        supabaseClient.postgrest["groups"].select {
            filter {
                eq("id", groupId)
            }
        }.decodeSingle<Group>()
    }.mapError { e ->
        when {
            e.message?.contains("expired") == true -> Exception("This invite link has expired")
            e.message?.contains("max_uses") == true -> Exception("This invite link has reached its maximum uses")
            e.message?.contains("42501") == true -> Exception("You don't have permission to join this group")
            else -> e
        }
    }

    private fun decodeResponse(jsonString: String): Map<String, String> {
        return try {
            kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                .decodeFromString<Map<String, String>>(jsonString)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun transferOwnership(groupId: String, newOwnerId: String): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            val index = DemoData.groups.indexOfFirst { it.id == groupId }
            if (index != -1) {
                DemoData.groups[index] = DemoData.groups[index].copy(creatorId = newOwnerId)
            }
            return@runCatching Unit
        }
        try {
            supabaseClient.postgrest.rpc("transfer_group_ownership", buildJsonObject {
                put("p_group_id", groupId)
                put("p_new_owner_id", newOwnerId)
            })
        } catch (e: Exception) {
            val msg = when {
                e.message?.contains("P0002") == true -> "Group not found"
                e.message?.contains("P0001") == true -> "Only the current owner can transfer ownership"
                else -> e.message ?: "Transfer failed"
            }
            throw Exception(msg)
        }
    }

    suspend fun fetchUserGroups(userId: String): Result<List<GroupWithMembers>> = runCatching {
        if (DemoData.isDemoMode) {
            val userGroupIds = DemoData.groupMembers
                .filter { it.userId == userId && it.status == "active" }
                .map { it.groupId }
            val myGroups = DemoData.groups.filter { it.id in userGroupIds }
            return@runCatching myGroups.map { g ->
                val topMembers = DemoData.groupMembers
                    .filter { it.groupId == g.id && it.status == "active" }
                    .take(4)
                    .map { m ->
                        GroupMemberWithProfile(
                            userId = m.userId,
                            displayName = m.displayName,
                            username = m.username,
                            avatarUrl = m.avatarUrl,
                            avatarLetter = m.avatarLetter ?: "?"
                        )
                    }
                GroupWithMembers(group = g, topMembers = topMembers)
            }
        }
        // First get group IDs where user is active member
        val memberships = supabaseClient.postgrest["group_members"].select {
            filter {
                and {
                    eq("user_id", userId)
                    eq("status", "active")
                }
            }
        }.decodeList<GroupMember>()

        if (memberships.isEmpty()) return@runCatching emptyList()

        // Fetch full group details
        val groupIds = memberships.map { it.groupId }
        val groups = supabaseClient.postgrest["groups"].select {
            filter { isIn("id", groupIds) }
        }.decodeList<Group>()

        // For each group, fetch top 4 active members with avatar_url and compute exact member count
        groups.map { group ->
            val allMembersDto = supabaseClient.postgrest["group_members"]
                .select(columns = Columns.raw("*,profiles(display_name, username, avatar_url)")) {
                    filter {
                        and {
                            eq("group_id", group.id)
                            eq("status", "active")
                        }
                    }
                }.decodeList<GroupMemberWithProfileDto>()

            val topMembers = allMembersDto.take(4).map { dto ->
                GroupMemberWithProfile(
                    userId = dto.userId,
                    displayName = dto.profiles?.displayName.orEmpty(),
                    username = dto.profiles?.username.orEmpty(),
                    avatarUrl = dto.profiles?.avatarUrl,
                    avatarLetter = dto.profiles?.displayName?.take(1)?.uppercase() ?: "?"
                )
            }

            val updatedGroup = group.copy(memberCount = allMembersDto.size)

            GroupWithMembers(group = updatedGroup, topMembers = topMembers)
        }
    }

    // ── Search ─────────────────────────────────────────────────────────────────────

    suspend fun searchGroups(query: String): Result<List<Group>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.groups.filter {
                it.isPublic && (it.name.contains(query, ignoreCase = true) || it.groupCode?.contains(query, ignoreCase = true) == true)
            }
        }
        val byName = supabaseClient.postgrest["groups"]
            .select {
                filter {
                    eq("is_public", true)
                    ilike("name", "%$query%")
                }
                limit(20)
            }
            .decodeList<Group>()

        val byCode = try {
            supabaseClient.postgrest["groups"]
                .select {
                    filter {
                        eq("is_public", true)
                        ilike("group_code", "%$query%")
                    }
                    limit(20)
                }
                .decodeList<Group>()
        } catch (_: Exception) {
            emptyList()
        }

        val byId = try {
            supabaseClient.postgrest["groups"]
                .select {
                    filter {
                        eq("is_public", true)
                        eq("id", query)
                    }
                }
                .decodeList<Group>()
        } catch (_: Exception) {
            emptyList()
        }

        (byName + byCode + byId).distinctBy { it.id }
    }

    suspend fun searchProfiles(query: String): Result<List<UserProfile>> = runCatching {
        if (DemoData.isDemoMode) {
            val list = listOf(
                DemoData.currentUser,
                UserProfile(
                    id = "user-alice",
                    displayName = "الیس | Alice",
                    username = "alice",
                    email = "alice@ekip.com",
                    bio = "علاقه‌مند به عکاسی",
                    avatarLetter = "A",
                    avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?q=80&w=150",
                    languagePref = "fa"
                ),
                UserProfile(
                    id = "user-bob",
                    displayName = "باب | Bob",
                    username = "bob",
                    email = "bob@ekip.com",
                    bio = "هنرمند و عکاس",
                    avatarLetter = "B",
                    avatarUrl = null,
                    languagePref = "fa"
                )
            )
            return@runCatching list.filter {
                it.username.contains(query, ignoreCase = true) || it.displayName.contains(query, ignoreCase = true)
            }
        }
        try {
            supabaseClient.postgrest["profiles"]
                .select {
                    filter {
                        ilike("username", "%$query%")
                    }
                    limit(20)
                    order("username", Order.ASCENDING)
                }
                .decodeList<UserProfile>()
        } catch (e: Exception) {
            val errMsg = e.message ?: ""
            if (errMsg.contains("email", ignoreCase = true) && errMsg.contains("column", ignoreCase = true)) {
                supabaseClient.postgrest["profiles"]
                    .select(columns = Columns.raw("id, username, display_name, bio, avatar_url, avatar_letter, avatar_color, language_pref, fcm_token, username_changed_at, created_at, updated_at")) {
                        filter {
                            ilike("username", "%$query%")
                        }
                        limit(20)
                        order("username", Order.ASCENDING)
                    }
                    .decodeList<UserProfile>()
            } else {
                throw e
            }
        }
    }

    // ── Explore ─────────────────────────────────────────────────────────────────────

    suspend fun fetchExploreGroups(): Result<List<ExploreGroup>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.groups.mapIndexed { idx, g ->
                ExploreGroup(
                    id = g.id,
                    name = g.name,
                    description = g.description.orEmpty(),
                    coverUrl = g.coverUrl,
                    memberCount = DemoData.groupMembers.filter { it.groupId == g.id }.size,
                    popularityScore = (10 - idx).toDouble(),
                    category = when (g.id) {
                        "group-1" -> "Nature"
                        "group-2" -> "Travel"
                        else -> "Family"
                    }
                )
            }
        }
        supabaseClient.postgrest["v_explore_groups"]
            .select {
                order("popularity_score", Order.DESCENDING)
                limit(50)
            }
            .decodeList<ExploreGroup>()
    }

    // ── Auto Join ───────────────────────────────────────────────────────────────────

    suspend fun autoJoinPublicGroup(groupId: String): Result<Group> = runCatching {
        if (DemoData.isDemoMode) {
            val group = DemoData.groups.firstOrNull { it.id == groupId }
                ?: throw Exception("Group not found")
            val isAlreadyMember = DemoData.groupMembers.any { it.groupId == groupId && it.userId == DemoData.currentUser.id }
            if (!isAlreadyMember) {
                DemoData.groupMembers.add(
                    GroupMember(
                        id = "member-" + System.currentTimeMillis(),
                        groupId = groupId,
                        userId = DemoData.currentUser.id,
                        displayName = DemoData.currentUser.displayName,
                        username = DemoData.currentUser.username,
                        avatarUrl = DemoData.currentUser.avatarUrl,
                        avatarLetter = DemoData.currentUser.avatarLetter ?: "?",
                        role = "member",
                        status = "active",
                        joinedAt = "2026-06-28T00:00:00Z"
                    )
                )
            }
            return@runCatching group
        }
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: SupabaseClientProvider.activeUserIdInMemory
            ?: throw Exception("User not authenticated")

        // Verify the group is public
        val group = supabaseClient.postgrest["groups"]
            .select {
                filter { eq("id", groupId) }
            }
            .decodeSingle<Group>()

        if (!group.isPublic) {
            throw Exception("This group is not public")
        }

        // Check if already a member
        val existing = supabaseClient.postgrest["group_members"]
            .select {
                filter {
                    and {
                        eq("group_id", groupId)
                        eq("user_id", userId)
                    }
                }
            }
            .decodeList<GroupMember>()

        if (existing.isNotEmpty()) {
            throw Exception("Already a member of this group")
        }

        // Insert member
        val memberJson = buildJsonObject {
            put("group_id", groupId)
            put("user_id", userId)
            put("role", "member")
            put("status", "active")
        }
        supabaseClient.postgrest["group_members"].insert(memberJson)

        // Fetch the updated group
        supabaseClient.postgrest["groups"]
            .select {
                filter { eq("id", groupId) }
            }
            .decodeSingle<Group>()
    }

    // ── Cover Upload ───────────────────────────────────────────────────────────────

    suspend fun uploadGroupCover(groupId: String, imageBytes: ByteArray): Result<String> = runCatching {
        if (DemoData.isDemoMode) {
            val mockUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?q=80&w=600"
            val index = DemoData.groups.indexOfFirst { it.id == groupId }
            if (index != -1) {
                DemoData.groups[index] = DemoData.groups[index].copy(coverUrl = mockUrl)
            }
            return@runCatching mockUrl
        }
        val path = "groups/$groupId/cover.jpg"
        supabaseClient.storage.from("covers")
            .upload(path, imageBytes, upsert = true)

        val publicUrl = supabaseClient.storage.from("covers")
            .publicUrl(path)

        supabaseClient.postgrest["groups"].update(
            buildJsonObject { put("cover_url", publicUrl) }
        ) {
            filter { eq("id", groupId) }
        }

        publicUrl
    }

    data class GroupWithMembers(
        val group: Group,
        val topMembers: List<GroupMemberWithProfile>
    )

    @kotlinx.serialization.Serializable
    data class GroupMemberWithProfile(
        @kotlinx.serialization.SerialName("user_id") val userId: String,
        @kotlinx.serialization.SerialName("display_name") val displayName: String,
        @kotlinx.serialization.SerialName("username") val username: String,
        @kotlinx.serialization.SerialName("avatar_url") val avatarUrl: String? = null,
        @kotlinx.serialization.SerialName("avatar_letter") val avatarLetter: String? = "?"
    )

    @kotlinx.serialization.Serializable
    private data class JsonMember(
        @kotlinx.serialization.SerialName("group_id") val groupId: String
    )

    @kotlinx.serialization.Serializable
    private data class ProfileDto(
        @kotlinx.serialization.SerialName("display_name") val displayName: String = "",
        val username: String = "",
        @kotlinx.serialization.SerialName("avatar_url") val avatarUrl: String? = null,
        @kotlinx.serialization.SerialName("avatar_color") val avatarColor: Int? = null
    )

    @kotlinx.serialization.Serializable
    private data class GroupMemberWithProfileDto(
        val id: String = "",
        @kotlinx.serialization.SerialName("group_id") val groupId: String = "",
        @kotlinx.serialization.SerialName("user_id") val userId: String = "",
        val role: String = "member",
        val status: String = "active",
        @kotlinx.serialization.SerialName("can_invite") val canInvite: Boolean = false,
        @kotlinx.serialization.SerialName("can_create_albums") val canCreateAlbums: Boolean = false,
        @kotlinx.serialization.SerialName("can_delete_others") val canDeleteOthers: Boolean = false,
        @kotlinx.serialization.SerialName("joined_at") val joinedAt: String = "",
        val profiles: ProfileDto? = null
    )
}
