package com.example.data.remote

import com.example.data.model.Group
import com.example.data.model.GroupInvite
import com.example.data.model.GroupMember
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class GroupRepository {

    suspend fun createGroup(
        name: String,
        description: String,
        isPublic: Boolean,
        maxMembers: Int,
        avatarLetter: String
    ): Result<Group> = runCatching {
        val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id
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

        val group = SupabaseClientProvider.client.postgrest["groups"].insert(json) {
            select()
        }.decodeSingle<Group>()

        // Add creator as admin member
        val memberJson = buildJsonObject {
            put("group_id", group.id)
            put("user_id", userId)
            put("role", "admin")
        }
        SupabaseClientProvider.client.postgrest["group_members"].insert(memberJson)

        group
    }

    suspend fun getMyGroups(userId: String): Result<List<Group>> = runCatching {
        // Get groups where user is a member via group_members join
        val memberGroupIds = SupabaseClientProvider.client.postgrest["group_members"]
            .select {
                filter { eq("user_id" to userId) }
            }
            .decodeList<JsonMember>()

        if (memberGroupIds.isEmpty()) return@runCatching emptyList()

        val ids = memberGroupIds.map { it.groupId }
        SupabaseClientProvider.client.postgrest["groups"]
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
        SupabaseClientProvider.client.postgrest["groups"]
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
        SupabaseClientProvider.client.postgrest["group_members"]
            .select {
                filter { eq("group_id" to groupId) }
            }
            .decodeList<GroupMember>()
    }

    suspend fun joinGroup(inviteCode: String): Result<Group> = runCatching {
        val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id
            ?: throw Exception("User not authenticated")

        // For now, invite codes are group IDs. In production, implement proper invite codes.
        val groupId = inviteCode

        // Check if already a member
        val existingMembers = SupabaseClientProvider.client.postgrest["group_members"]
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
        SupabaseClientProvider.client.postgrest["group_members"].insert(memberJson)

        // Increment member count
        val group = SupabaseClientProvider.client.postgrest["groups"]
            .select {
                filter { eq("id" to groupId) }
            }
            .decodeSingle<Group>()

        SupabaseClientProvider.client.postgrest["groups"].update({
            buildJsonObject { put("member_count", group.memberCount + 1) }
        }) {
            filter { eq("id" to groupId) }
        }

        group.copy(memberCount = group.memberCount + 1)
    }

    suspend fun leaveGroup(groupId: String): Result<Unit> = runCatching {
        val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id
            ?: throw Exception("User not authenticated")

        SupabaseClientProvider.client.postgrest["group_members"]
            .delete {
                filter {
                    and {
                        eq("group_id" to groupId)
                        eq("user_id" to userId)
                    }
                }
            }

        // Decrement member count
        val group = SupabaseClientProvider.client.postgrest["groups"]
            .select {
                filter { eq("id" to groupId) }
            }
            .decodeSingle<Group>()

        SupabaseClientProvider.client.postgrest["groups"].update({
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
        SupabaseClientProvider.client.postgrest["groups"].update(json) {
            filter { eq("id" to groupId) }
        }
    }

    suspend fun handleJoinRequest(groupId: String, userId: String, action: String): Result<Unit> = runCatching {
        SupabaseClientProvider.client.postgrest.rpc(
            "handle_join_request",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_user_id", userId)
                put("p_action", action)
            }
        )
    }

    suspend fun generateInviteLink(groupId: String): Result<GroupInvite> = runCatching {
        SupabaseClientProvider.client.postgrest.rpc(
            "generate_invite_link",
            buildJsonObject {
                put("p_group_id", groupId)
            }
        ).decodeSingle<GroupInvite>()
    }

    suspend fun getGroupInvites(groupId: String): Result<List<GroupInvite>> = runCatching {
        SupabaseClientProvider.client.postgrest["group_invites"]
            .select {
                filter { eq("group_id" to groupId) }
            }
            .decodeList<GroupInvite>()
    }

    @kotlinx.serialization.Serializable
    private data class JsonMember(
        @kotlinx.serialization.SerialName("group_id") val groupId: String
    )
}
