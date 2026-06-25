package com.example.data.remote

import com.example.data.model.ExploreGroup
import com.example.data.model.Group
import com.example.data.model.GroupInvite
import com.example.data.model.GroupMember
import com.example.data.model.UserProfile
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GroupRepository @Inject constructor(
    private val supabaseClient: io.github.jan.supabase.SupabaseClient = supabaseClient
) {

    suspend fun createGroup(
        name: String,
        description: String,
        isPublic: Boolean,
        maxMembers: Int,
        avatarLetter: String
    ): Result<Group> = runCatching {
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: throw Exception("User not authenticated")

        val visibility = if (isPublic) "public" else "private"

        val json = buildJsonObject {
            put("name", name)
            put("description", description)
            put("visibility", visibility)
            put("owner_id", userId)
            put("member_count", 1)
            put("photo_count", 0)
        }

        val group = supabaseClient.postgrest["groups"].insert(json) {
            select()
        }.decodeSingle<Group>()

        // Add creator as admin member
        val memberJson = buildJsonObject {
            put("group_id", group.id)
            put("user_id", userId)
            put("role", "admin")
        }
        supabaseClient.postgrest["group_members"].insert(memberJson)

        group
    }

    suspend fun getMyGroups(userId: String): Result<List<Group>> = runCatching {
        // Get groups where user is a member via group_members join
        val memberGroupIds = supabaseClient.postgrest["group_members"]
            .select {
                filter { eq("user_id" to userId) }
            }
            .decodeList<JsonMember>()

        if (memberGroupIds.isEmpty()) return@runCatching emptyList()

        val ids = memberGroupIds.map { it.groupId }
        supabaseClient.postgrest["groups"]
            .select {
                filter { isIn("id" to ids) }
                order("updated_at" to Order.DESCENDING)
            }
            .decodeList<Group>()
    }

    suspend fun getPublicGroups(
        searchQuery: String? = null,
        category: String? = null
    ): Result<List<Group>> = runCatching {
        supabaseClient.postgrest["groups"]
            .select {
                filter {
                    and {
                        eq("visibility" to "public")
                        if (!searchQuery.isNullOrBlank()) {
                            ilike("name" to "%$searchQuery%")
                        }
                    }
                }
                order("created_at" to Order.DESCENDING)
            }
            .decodeList<Group>()
    }

    suspend fun getGroupMembers(groupId: String): Result<List<GroupMember>> = runCatching {
        supabaseClient.postgrest["group_members"]
            .select {
                filter { eq("group_id" to groupId) }
            }
            .decodeList<GroupMember>()
    }

    suspend fun joinGroup(inviteCode: String): Result<Group> = runCatching {
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: throw Exception("User not authenticated")

        // For now, invite codes are group IDs. In production, implement proper invite codes.
        val groupId = inviteCode

        // Check if already a member
        val existingMembers = supabaseClient.postgrest["group_members"]
            .select {
                filter {
                    and {
                        eq("group_id" to groupId)
                        eq("user_id" to userId)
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

        // Increment member count
        val group = supabaseClient.postgrest["groups"]
            .select {
                filter { eq("id" to groupId) }
            }
            .decodeSingle<Group>()

        supabaseClient.postgrest["groups"].update({
            buildJsonObject { put("member_count", group.memberCount + 1) }
        }) {
            filter { eq("id" to groupId) }
        }

        group.copy(memberCount = group.memberCount + 1)
    }

    suspend fun leaveGroup(groupId: String): Result<Unit> = runCatching {
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: throw Exception("User not authenticated")

        supabaseClient.postgrest["group_members"]
            .delete {
                filter {
                    and {
                        eq("group_id" to groupId)
                        eq("user_id" to userId)
                    }
                }
            }

        // Decrement member count
        val group = supabaseClient.postgrest["groups"]
            .select {
                filter { eq("id" to groupId) }
            }
            .decodeSingle<Group>()

        supabaseClient.postgrest["groups"].update({
            buildJsonObject { put("member_count", (group.memberCount - 1).coerceAtLeast(0)) }
        }) {
            filter { eq("id" to groupId) }
        }
    }

    suspend fun updateGroup(groupId: String, updates: Map<String, Any>): Result<Unit> = runCatching {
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
            filter { eq("id" to groupId) }
        }
    }

    suspend fun handleJoinRequest(groupId: String, userId: String, action: String): Result<Unit> = runCatching {
        supabaseClient.postgrest.rpc(
            "handle_join_request",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_user_id", userId)
                put("p_action", action)
            }
        )
    }

    suspend fun generateInviteLink(groupId: String): Result<GroupInvite> = runCatching {
        supabaseClient.postgrest.rpc(
            "generate_invite_link",
            buildJsonObject {
                put("p_group_id", groupId)
            }
        ).decodeSingle<GroupInvite>()
    }

    suspend fun getGroupInvites(groupId: String): Result<List<GroupInvite>> = runCatching {
        supabaseClient.postgrest["group_invites"]
            .select {
                filter { eq("group_id" to groupId) }
            }
            .decodeList<GroupInvite>()
    }

    /**
     * Join a group via an invite token.
     * Calls the RPC join_via_invite which validates the token and adds the user.
     * Handles expired tokens, max uses, and RLS violations.
     */
    suspend fun joinViaInvite(token: String): Result<Group> = runCatching {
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
            eq("id", groupId)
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

    /**
     * Transfer group ownership to another member.
     * Only the current owner can call this. Handles P0002 (group not found) and P0001 (permission denied).
     */
    suspend fun transferOwnership(groupId: String, newOwnerId: String): Result<Unit> = runCatching {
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
        // First get group IDs where user is active member
        val memberships = supabaseClient.postgrest["group_members"].select {
            filter {
                and {
                    eq("user_id" to userId)
                    eq("status" to "active")
                }
            }
        }.decodeList<GroupMember>()

        if (memberships.isEmpty()) return@runCatching emptyList()

        // Fetch full group details
        val groupIds = memberships.map { it.groupId }
        val groups = supabaseClient.postgrest["groups"].select {
            filter { isIn("id" to groupIds) }
        }.decodeList<Group>()

        // For each group, fetch top 4 active members with avatar_url
        groups.map { group ->
            val topMembers = supabaseClient.postgrest["v_group_members_with_profiles"].select {
                filter {
                    and {
                        eq("group_id" to group.id)
                        eq("status" to "active")
                    }
                }
                limit(4)
            }.decodeList<GroupMemberWithProfile>()

            GroupWithMembers(group = group, topMembers = topMembers)
        }
    }

    // ── Search ─────────────────────────────────────────────────────────────────────

    /**
     * Search groups by name (case-insensitive). Returns up to 20 results ordered by name.
     */
    suspend fun searchGroups(query: String): Result<List<Group>> = runCatching {
        supabaseClient.postgrest["groups"]
            .select {
                filter {
                    and {
                        eq("visibility" to "public")
                        ilike("name" to "%$query%")
                    }
                }
                limit(20)
                order("name" to Order.ASCENDING)
            }
            .decodeList<Group>()
    }

    /**
     * Search user profiles by username (case-insensitive). Returns up to 20 results.
     */
    suspend fun searchProfiles(query: String): Result<List<UserProfile>> = runCatching {
        supabaseClient.postgrest["profiles"]
            .select {
                filter {
                    ilike("username" to "%$query%")
                }
                limit(20)
                order("username" to Order.ASCENDING)
            }
            .decodeList<UserProfile>()
    }

    // ── Explore ─────────────────────────────────────────────────────────────────────

    /**
     * Fetch explore groups from the v_explore_groups view, ordered by popularity_score DESC.
     */
    suspend fun fetchExploreGroups(): Result<List<ExploreGroup>> = runCatching {
        supabaseClient.postgrest["v_explore_groups"]
            .select {
                order("popularity_score" to Order.DESCENDING)
                limit(50)
            }
            .decodeList<ExploreGroup>()
    }

    // ── Auto Join ───────────────────────────────────────────────────────────────────

    /**
     * Auto-join a public group. Checks the group is public, inserts a member row,
     * and increments the member_count.
     */
    suspend fun autoJoinPublicGroup(groupId: String): Result<Group> = runCatching {
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: throw Exception("User not authenticated")

        // Verify the group is public
        val group = supabaseClient.postgrest["groups"]
            .select {
                filter { eq("id" to groupId) }
            }
            .decodeSingle<Group>()

        if (group.visibility != "public") {
            throw Exception("This group is not public")
        }

        // Check if already a member
        val existing = supabaseClient.postgrest["group_members"]
            .select {
                filter {
                    and {
                        eq("group_id" to groupId)
                        eq("user_id" to userId)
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

        // Increment member count
        supabaseClient.postgrest["groups"].update({
            buildJsonObject { put("member_count", group.memberCount + 1) }
        }) {
            filter { eq("id" to groupId) }
        }

        group.copy(memberCount = group.memberCount + 1)
    }

    // ── Cover Upload ───────────────────────────────────────────────────────────────

    /**
     * Upload a group cover image to Supabase Storage and update the group's cover_url.
     */
    suspend fun uploadGroupCover(groupId: String, imageBytes: ByteArray): Result<String> = runCatching {
        val path = "groups/$groupId/cover.jpg"
        supabaseClient.storage.from("covers")
            .upload(path, imageBytes) {
                upsert = true
            }

        val publicUrl = supabaseClient.storage.from("covers")
            .publicUrl(path)

        supabaseClient.postgrest["groups"].update(
            buildJsonObject { put("cover_url", publicUrl) }
        ) {
            filter { eq("id" to groupId) }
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
        @kotlinx.serialization.SerialName("avatar_letter") val avatarLetter: String = "?"
    )

    @kotlinx.serialization.Serializable
    private data class JsonMember(
        @kotlinx.serialization.SerialName("group_id") val groupId: String
    )
}
