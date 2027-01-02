package com.capy.android

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class Project(val id: String, val code: String, val name: String)

data class ThreadItem(
    val id: String,
    val title: String,
    val status: String,
    val updatedAt: String?,
    val createdAt: String?,
    val archived: Boolean,
    val projectId: String?
) {
    val displayStatus: String get() = if (archived) "archived" else status
}

data class MessageItem(
    val id: String,
    val source: String,
    val text: String,
    val authorName: String?,
    val tool: String?,
    val createdAt: String?
)

data class ModelItem(val id: String, val name: String)

data class MessagePage(val items: List<MessageItem>, val cursor: String?)

object Api {
    private val JSON = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    const val CAPY = "https://api.capy.ai"
    const val CLERK = "https://clerk.capy.ai"

    private const val CLIENT_ID = "capyandroid0000000000000000000001"

    private var signInId: String? = null
    private var clientToken: String? = null
    private var emailAddressId: String? = null

    private data class Resp(val code: Int, val body: String, val headers: Headers)

    private fun exec(req: Request): Resp {
        client.newCall(req).execute().use { r ->
            val body = r.body?.string() ?: ""
            return Resp(r.code, body, r.headers)
        }
    }

    private fun captureToken(headers: Headers) {
        val raw = headers.values("Authorization").firstOrNull { it.isNotBlank() } ?: return
        val t = raw.removePrefix("Bearer ").trim()
        if (t.isNotEmpty()) clientToken = t
    }

    private fun errorMessage(code: Int, body: String): String {
        try {
            val j = JSONObject(body)
            j.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }?.let { return it }
            j.optJSONArray("errors")?.optJSONObject(0)?.let { e ->
                val m = e.optString("long_message").ifBlank { e.optString("message") }
                if (m.isNotBlank()) return m
            }
            j.optString("message").takeIf { it.isNotBlank() }?.let { return it }
        } catch (_: Exception) {
        }
        val snippet = body.trim().take(200)
        return if (snippet.isEmpty()) "请求失败（HTTP $code）" else "HTTP $code：$snippet"
    }

    private fun appHeaders(b: Request.Builder, jwt: String) {
        b.header("Authorization", "Bearer $jwt")
            .header("Origin", "capy://app")
            .header("x-capy-client-surface", "desktop")
            .header("x-capy-client-features", "message-edit,visual,ads-models")
            .header("x-capy-client-timezone", "Asia/Shanghai")
            .header("x-capy-client-id", CLIENT_ID)
            .header("User-Agent", "CapyAndroid/1.2")
            .header("Accept", "application/json")
    }

    // ---------- Clerk login ----------

    suspend fun sendEmailCode(email: String) = withContext(Dispatchers.IO) {
        signInId = null
        clientToken = null
        emailAddressId = null

        val req = Request.Builder()
            .url("$CLERK/v1/client/sign_ins")
            .post(FormBody.Builder().add("identifier", email.trim()).build())
            .build()
        val resp = exec(req)
        if (resp.code !in 200..299) throw Exception(errorMessage(resp.code, resp.body))
        captureToken(resp.headers)

        val root = JSONObject(resp.body)
        val r = root.optJSONObject("response") ?: throw Exception("登录响应异常，请稍后再试")
        val sid = r.optString("id")
        val factors = r.optJSONArray("supported_first_factors")
        var eid: String? = null
        if (factors != null) {
            for (i in 0 until factors.length()) {
                val f = factors.optJSONObject(i) ?: continue
                if (f.optString("strategy") == "email_code") {
                    eid = f.optString("email_address_id")
                    break
                }
            }
        }
        if (sid.isEmpty() || eid.isNullOrEmpty()) {
            throw Exception("该邮箱未注册或未开启邮箱验证码登录")
        }
        signInId = sid
        emailAddressId = eid

        val prepReq = Request.Builder()
            .url("$CLERK/v1/client/sign_ins/$sid/prepare_first_factor")
            .header("Authorization", "Bearer ${clientToken.orEmpty()}")
            .post(
                FormBody.Builder()
                    .add("strategy", "email_code")
                    .add("email_address_id", eid)
                    .build()
            )
            .build()
        val prep = exec(prepReq)
        captureToken(prep.headers)
        if (prep.code !in 200..299) throw Exception(errorMessage(prep.code, prep.body))
    }

    suspend fun verifyEmailCode(code: String): String = withContext(Dispatchers.IO) {
        val sid = signInId ?: throw Exception("请先发送验证码")
        val attemptReq = Request.Builder()
            .url("$CLERK/v1/client/sign_ins/$sid/attempt_first_factor")
            .header("Authorization", "Bearer ${clientToken.orEmpty()}")
            .post(
                FormBody.Builder()
                    .add("strategy", "email_code")
                    .add("code", code.trim())
                    .build()
            )
            .build()
        val resp = exec(attemptReq)
        if (resp.code !in 200..299) throw Exception(errorMessage(resp.code, resp.body))
        captureToken(resp.headers)

        val root = JSONObject(resp.body)
        val r = root.optJSONObject("response")
        val sessionId = r?.optString("created_session_id")?.takeIf { it.isNotEmpty() }
            ?: root.optJSONObject("client")?.optString("last_active_session_id")
            ?: ""
        if (sessionId.isEmpty()) throw Exception("验证码验证失败，请重试")
        finishLogin(sessionId)
    }

    private fun finishLogin(sessionId: String): String {
        var jwt = sessionJwt(sessionId)
        if (jwt.isEmpty()) throw Exception("获取登录凭证失败")
        val orgId = fetchOrganizations(jwt).firstOrNull() ?: throw Exception("该账号没有加入任何组织")
        touchOrganization(sessionId, orgId)
        val jwt2 = sessionJwt(sessionId)
        if (jwt2.isNotEmpty()) jwt = jwt2
        val token = jwt
        val mintBuilder = Request.Builder()
            .url("$CAPY/app/orgs/$orgId/api-keys")
            .post(JSONObject().put("name", "Capy Android").toString().toRequestBody(JSON))
        appHeaders(mintBuilder, token)
        val mint = exec(mintBuilder.build())
        if (mint.code !in 200..299) throw Exception(errorMessage(mint.code, mint.body))
        val mj = JSONObject(mint.body)
        val plaintext = mj.optString("plaintext").ifEmpty {
            mj.optJSONObject("key")?.optString("plaintext") ?: ""
        }
        if (plaintext.isEmpty()) throw Exception("签发 API Key 失败，请重试")
        return plaintext
    }

    private fun sessionJwt(sessionId: String): String {
        val req = Request.Builder()
            .url("$CLERK/v1/client/sessions/$sessionId/tokens")
            .header("Origin", "capy://app")
            .header("Cookie", "__client=${clientToken.orEmpty()}")
            .header("Authorization", "Bearer ${clientToken.orEmpty()}")
            .post("{}".toRequestBody(JSON))
            .build()
        val resp = exec(req)
        if (resp.code !in 200..299) throw Exception(errorMessage(resp.code, resp.body))
        captureToken(resp.headers)
        return JSONObject(resp.body).optString("jwt")
    }

    private fun fetchOrganizations(jwt: String): List<String> {
        val b = Request.Builder().url("$CAPY/app/organizations").get()
        appHeaders(b, jwt)
        val resp = exec(b.build())
        if (resp.code !in 200..299) throw Exception(errorMessage(resp.code, resp.body))
        val arr: JSONArray = try {
            JSONArray(resp.body)
        } catch (_: Exception) {
            val o = JSONObject(resp.body)
            o.optJSONArray("items") ?: o.optJSONArray("organizations") ?: JSONArray()
        }
        val ids = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifEmpty { o.optString("organizationId") }
            if (id.isNotEmpty()) ids.add(id)
        }
        return ids
    }

    private fun touchOrganization(sessionId: String, orgId: String) {
        val req = Request.Builder()
            .url("$CLERK/v1/client/sessions/$sessionId/touch")
            .header("Origin", "capy://app")
            .header("Cookie", "__client=${clientToken.orEmpty()}")
            .header("Authorization", "Bearer ${clientToken.orEmpty()}")
            .post(FormBody.Builder().add("active_organization_id", orgId).build())
            .build()
        val resp = exec(req)
        captureToken(resp.headers)
    }

    // ---------- Public API ----------

    private fun callApi(apiKey: String, path: String, method: String = "GET", body: JSONObject? = null): String {
        val b = Request.Builder()
            .url("$CAPY/api/v1$path")
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "application/json")
            .header("User-Agent", "CapyAndroid/1.2")
        val payload = (body?.toString() ?: "{}").toRequestBody(JSON)
        when (method) {
            "GET" -> b.get()
            "POST" -> b.post(payload)
            "PATCH" -> b.patch(payload)
            "DELETE" -> b.delete()
            else -> b.method(method, payload)
        }
        val resp = exec(b.build())
        if (resp.code !in 200..299) throw Exception(errorMessage(resp.code, resp.body))
        return resp.body
    }

    private fun arrFrom(body: String, vararg keys: String): JSONArray {
        val trimmed = body.trim()
        if (trimmed.startsWith("[")) return JSONArray(trimmed)
        val o = JSONObject(trimmed)
        for (k in keys) {
            o.optJSONArray(k)?.let { return it }
        }
        return JSONArray()
    }

    suspend fun getProjects(apiKey: String): List<Project> = withContext(Dispatchers.IO) {
        val arr = arrFrom(callApi(apiKey, "/projects"), "items", "projects")
        val list = ArrayList<Project>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifEmpty { o.optString("projectId").ifEmpty { o.optString("code") } }
            if (id.isEmpty()) continue
            list.add(
                Project(
                    id = id,
                    code = o.optString("code"),
                    name = o.optString("name").ifEmpty { o.optString("title").ifEmpty { o.optString("code") } }
                )
            )
        }
        list
    }

    private fun parseThread(o: JSONObject): ThreadItem {
        val archived = o.optBoolean("archived", false) || o.optString("status") == "archived"
        return ThreadItem(
            id = o.optString("id"),
            title = o.optString("title"),
            status = o.optString("status").ifEmpty { o.optString("runStatus") },
            updatedAt = o.optString("updatedAt").ifEmpty { null },
            createdAt = o.optString("createdAt").ifEmpty { o.optString("updatedAt").ifEmpty { null } },
            archived = archived,
            projectId = o.optString("projectId").ifEmpty { null }
        )
    }

    suspend fun getThreads(apiKey: String, projectId: String): List<ThreadItem> = withContext(Dispatchers.IO) {
        val arr = arrFrom(callApi(apiKey, "/threads?projectId=$projectId&limit=100"), "items", "threads")
        val list = ArrayList<ThreadItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("id").isNotEmpty()) list.add(parseThread(o))
        }
        list.sortedByDescending { it.updatedAt ?: it.createdAt ?: "" }
    }

    suspend fun getThread(apiKey: String, threadId: String): ThreadItem = withContext(Dispatchers.IO) {
        val body = callApi(apiKey, "/threads/$threadId")
        parseThread(JSONObject(body))
    }

    suspend fun getMessagePage(apiKey: String, threadId: String, after: String?): MessagePage = withContext(Dispatchers.IO) {
        val afterPart = if (after.isNullOrEmpty()) "" else "&after=" + java.net.URLEncoder.encode(after, "UTF-8")
        val body = callApi(apiKey, "/threads/$threadId/messages?limit=120$afterPart")
        val root = JSONObject(body)
        val arr = root.optJSONArray("items") ?: root.optJSONArray("messages") ?: JSONArray()
        val list = ArrayList<MessageItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val text = o.optString("text")
            if (text.isEmpty()) continue
            list.add(
                MessageItem(
                    id = o.optString("id").ifEmpty { "msg-$i" },
                    source = o.optString("source").ifEmpty { o.optString("role") },
                    text = text,
                    authorName = o.optString("authorName").ifEmpty { null },
                    tool = o.optString("tool").ifEmpty { null },
                    createdAt = o.optString("createdAt").ifEmpty { o.optString("created_at").ifEmpty { null } }
                )
            )
        }
        val cursor = root.optString("cursor").ifEmpty { null }
        MessagePage(list, cursor)
    }

    suspend fun getModels(apiKey: String): List<ModelItem> = withContext(Dispatchers.IO) {
        val arr = arrFrom(callApi(apiKey, "/models"), "items")
        val list = ArrayList<ModelItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifEmpty { o.optString("modelId") }
            if (id.isEmpty()) continue
            list.add(ModelItem(id, o.optString("name").ifEmpty { id }))
        }
        list
    }

    suspend fun sendMessage(apiKey: String, threadId: String, text: String) = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("text", text)
            .put("delivery", "interrupt")
            .put("clientKey", UUID.randomUUID().toString())
        callApi(apiKey, "/threads/$threadId/message", "POST", body)
        Unit
    }

    suspend fun interruptThread(apiKey: String, threadId: String) = withContext(Dispatchers.IO) {
        callApi(apiKey, "/threads/$threadId/interrupt", "POST", JSONObject())
        Unit
    }

    suspend fun renameThread(apiKey: String, threadId: String, title: String) = withContext(Dispatchers.IO) {
        val body = JSONObject().put("title", title)
        callApi(apiKey, "/threads/$threadId", "PATCH", body)
        Unit
    }

    suspend fun createThread(
        apiKey: String,
        projectId: String,
        message: String,
        modelId: String?
    ): ThreadItem = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("requestId", ulid())
            .put("projectId", projectId)
            .put("message", message)
        if (!modelId.isNullOrBlank()) {
            body.put("model", JSONObject().put("modelId", modelId))
        }
        val resp = callApi(apiKey, "/threads", "POST", body)
        parseThread(JSONObject(resp))
    }

    suspend fun validateKey(apiKey: String): List<Project> = withContext(Dispatchers.IO) {
        getProjects(apiKey)
    }

    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private val random = java.security.SecureRandom()

    private fun ulid(): String {
        val time = System.currentTimeMillis()
        val chars = CharArray(26)
        var t = time
        for (i in 9 downTo 0) {
            chars[i] = ALPHABET[(t and 31L).toInt()]
            t = t shr 5
        }
        for (i in 10 until 26) {
            chars[i] = ALPHABET[random.nextInt(32)]
        }
        return String(chars)
    }
}
