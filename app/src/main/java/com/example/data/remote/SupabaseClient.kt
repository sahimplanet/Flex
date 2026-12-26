package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.AudiencePrivacy
import com.example.data.model.PostItem
import com.example.data.model.PostKind
import com.example.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

data class SupabaseSession(
  val accessToken: String,
  val userId: String,
  val email: String,
  val displayName: String,
)

class SupabaseClient {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
  private val http = OkHttpClient.Builder()
    .connectTimeout(12, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build()

  val baseUrl: String
    get() = runCatching { BuildConfig.SUPABASE_URL.trim().trimEnd('/') }.getOrDefault("")

  val anonKey: String
    get() = runCatching { BuildConfig.SUPABASE_ANON_KEY.trim() }.getOrDefault("")

  val isConfigured: Boolean
    get() {
      if (baseUrl.isBlank() || anonKey.isBlank()) return false
      if (baseUrl.contains("YOUR_SUPABASE_URL", ignoreCase = true)) return false
      if (anonKey.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true)) return false
      return runCatching {
        val uri = URI(baseUrl)
        uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
      }.getOrDefault(false)
    }

  suspend fun signUpWithEmail(
    email: String,
    password: String,
    displayName: String,
    username: String,
  ): Result<SupabaseSession> = withContext(Dispatchers.IO) {
    if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
    runCatching {
      val payload = JSONObject().apply {
        put("email", email)
        put("password", password)
        put("data", JSONObject().apply {
          put("display_name", displayName)
          put("username", username)
        })
      }
      val request = Request.Builder()
        .url("$baseUrl/auth/v1/signup")
        .addHeader("apikey", anonKey)
        .addHeader("Content-Type", "application/json")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .build()

      http.newCall(request).execute().use { response ->
        val bodyText = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
          throw IllegalStateException(parseError(bodyText, "Sign up failed (${response.code})"))
        }
        val json = JSONObject(bodyText)
        val userObj = json.optJSONObject("user") ?: json
        val userId = userObj.optString("id")
        val token = json.optString("access_token")
        if (userId.isBlank()) throw IllegalStateException("Please check your email to verify your account.")
        SupabaseSession(
          accessToken = token,
          userId = userId,
          email = email,
          displayName = displayName,
        )
      }
    }
  }

  suspend fun signInWithEmail(email: String, password: String): Result<SupabaseSession> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
      runCatching {
        val payload = JSONObject().apply {
          put("email", email)
          put("password", password)
        }
        val request = Request.Builder()
          .url("$baseUrl/auth/v1/token?grant_type=password")
          .addHeader("apikey", anonKey)
          .addHeader("Content-Type", "application/json")
          .post(payload.toString().toRequestBody(jsonMediaType))
          .build()

        http.newCall(request).execute().use { response ->
          val bodyText = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            throw IllegalStateException(parseError(bodyText, "Invalid email or password"))
          }
          val json = JSONObject(bodyText)
          val userObj = json.getJSONObject("user")
          val meta = userObj.optJSONObject("user_metadata")
          SupabaseSession(
            accessToken = json.optString("access_token"),
            userId = userObj.optString("id"),
            email = userObj.optString("email", email),
            displayName = meta?.optString("display_name")?.takeIf { it.isNotBlank() }
              ?: email.substringBefore("@"),
          )
        }
      }
    }

  suspend fun signInWithGoogleIdToken(idToken: String): Result<SupabaseSession> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
      runCatching {
        val payload = JSONObject().apply {
          put("provider", "google")
          put("id_token", idToken)
        }
        val request = Request.Builder()
          .url("$baseUrl/auth/v1/token?grant_type=id_token")
          .addHeader("apikey", anonKey)
          .addHeader("Content-Type", "application/json")
          .post(payload.toString().toRequestBody(jsonMediaType))
          .build()

        http.newCall(request).execute().use { response ->
          val bodyText = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            throw IllegalStateException(parseError(bodyText, "Google sign-in failed"))
          }
          val json = JSONObject(bodyText)
          val userObj = json.getJSONObject("user")
          val meta = userObj.optJSONObject("user_metadata")
          val email = userObj.optString("email")
          SupabaseSession(
            accessToken = json.optString("access_token"),
            userId = userObj.optString("id"),
            email = email,
            displayName = meta?.optString("full_name")?.takeIf { it.isNotBlank() }
              ?: email.substringBefore("@"),
          )
        }
      }
    }

  suspend fun pushPost(post: PostItem, accessToken: String?): Result<Unit> =
    withContext(Dispatchers.IO) {
      if (!isConfigured || accessToken.isNullOrBlank()) return@withContext Result.success(Unit)
      runCatching {
        val collabArray = JSONArray().apply { post.collabTags.forEach { put(it) } }
        val payload = JSONObject().apply {
          put("author_id", post.authorId)
          put("author_name", post.authorName)
          put("author_username", post.authorUsername)
          put("author_verified", post.authorVerified)
          put("description", post.description)
          put("audio_label", post.audioLabel)
          put("media_url", post.mediaUri ?: JSONObject.NULL)
          put("kind", post.kind.key)
          put("privacy", post.privacy.key)
          put("category", post.category)
          put("collab_tags", collabArray)
        }
        val request = Request.Builder()
          .url("$baseUrl/rest/v1/posts")
          .addHeader("apikey", anonKey)
          .addHeader("Authorization", "Bearer $accessToken")
          .addHeader("Content-Type", "application/json")
          .addHeader("Prefer", "return=minimal")
          .post(payload.toString().toRequestBody(jsonMediaType))
          .build()

        http.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            throw IllegalStateException("Supabase sync failed (${response.code})")
          }
        }
      }
    }

  suspend fun upsertProfile(profile: UserProfile, accessToken: String?): Result<Unit> =
    withContext(Dispatchers.IO) {
      if (!isConfigured || accessToken.isNullOrBlank()) return@withContext Result.success(Unit)
      runCatching {
        val payload = JSONObject().apply {
          put("id", profile.id)
          put("display_name", profile.displayName)
          put("username", profile.username)
          put("email", profile.email)
          put("bio_description", profile.bioDescription)
          put("bio_details", profile.bioDetails)
          put("website", profile.website)
          put("location", profile.location)
          put("status_text", profile.statusText)
          put("balance", profile.balance)
        }
        val request = Request.Builder()
          .url("$baseUrl/rest/v1/profiles")
          .addHeader("apikey", anonKey)
          .addHeader("Authorization", "Bearer $accessToken")
          .addHeader("Content-Type", "application/json")
          .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
          .post(payload.toString().toRequestBody(jsonMediaType))
          .build()

        http.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            throw IllegalStateException("Profile sync failed (${response.code})")
          }
        }
      }
    }

  suspend fun fetchPublicPosts(): Result<List<PostItem>> = withContext(Dispatchers.IO) {
    if (!isConfigured) return@withContext Result.success(emptyList())
    runCatching {
      val request = Request.Builder()
        .url("$baseUrl/rest/v1/posts?select=*&privacy=eq.anyone&order=created_at.desc&limit=40")
        .addHeader("apikey", anonKey)
        .addHeader("Authorization", "Bearer $anonKey")
        .get()
        .build()

      http.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@runCatching emptyList()
        val array = JSONArray(response.body?.string().orEmpty())
        buildList {
          for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val tagsArr = obj.optJSONArray("collab_tags")
            val tags = buildList {
              if (tagsArr != null) {
                for (j in 0 until tagsArr.length()) {
                  val t = tagsArr.optString(j)
                  if (t.isNotBlank()) add(t)
                }
              }
            }
            add(
              PostItem(
                id = obj.optString("id"),
                authorId = obj.optString("author_id"),
                authorName = obj.optString("author_name", "Creator"),
                authorUsername = obj.optString("author_username", "creator"),
                authorVerified = obj.optBoolean("author_verified", false),
                description = obj.optString("description"),
                audioLabel = obj.optString("audio_label", "Original audio"),
                mediaUri = obj.optString("media_url").takeIf { it.isNotBlank() && it != "null" },
                kind = PostKind.fromKey(obj.optString("kind", "post")),
                privacy = AudiencePrivacy.fromKey(obj.optString("privacy", "anyone")),
                category = obj.optString("category", "Category 1"),
                collabTags = tags,
                likesCount = obj.optInt("likes_count", 0),
                commentsCount = obj.optInt("comments_count", 0),
                bookmarksCount = obj.optInt("bookmarks_count", 0),
                sharesCount = obj.optInt("shares_count", 0),
                repostsCount = obj.optInt("reposts_count", 0),
              )
            )
          }
        }
      }
    }
  }

  private fun parseError(body: String, fallback: String): String {
    return runCatching {
      val json = JSONObject(body)
      json.optString("error_description")
        .takeIf { it.isNotBlank() }
        ?: json.optString("msg").takeIf { it.isNotBlank() }
        ?: json.optString("message").takeIf { it.isNotBlank() }
        ?: fallback
    }.getOrDefault(fallback)
  }
}
