package com.example.agent

import android.content.Context
import android.util.Base64
import com.example.data.AiProviderEntity
import com.example.data.LicenseCrypto
import com.example.engine.AnimConfig
import com.example.engine.BuiltInAssets
import com.example.engine.ParseResult
import com.example.engine.Project
import com.example.engine.SceneJsonParser
import com.example.i18n.BnStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class ProviderAllowPermissions(
    val agent: Boolean = true,
    val autoFix: Boolean = true,
    val rewrite: Boolean = true,
    val planner: Boolean = true
)

/**
 * In-App AI Provider Configuration supporting multiple API keys per provider,
 * preferred model selection, priority order, and automatic failover tracking.
 */
data class AiProviderConfig(
    val id: String,
    val name: String,
    val format: String = "openai", // "openai" | "anthropic"
    val baseUrl: String,
    val apiKeys: List<String> = emptyList(),
    val model: String,
    val models: List<String>,
    val headers: Map<String, String> = emptyMap(),
    val priorityOrder: Int = 0,
    val enabled: Boolean = true,
    val isDefault: Boolean = false,
    val isManagedByAdmin: Boolean = false,
    val lastStatus: String = "প্রস্তুত",
    val failoverCount: Int = 0,
    val allow: ProviderAllowPermissions = ProviderAllowPermissions()
) {
    /**
     * Convenience constructor for single-key initialization.
     */
    constructor(
        id: String,
        name: String,
        format: String = "openai",
        baseUrl: String,
        apiKey: String,
        model: String,
        models: List<String>,
        headers: Map<String, String> = emptyMap(),
        priorityOrder: Int = 0,
        enabled: Boolean = true,
        isDefault: Boolean = false,
        isManagedByAdmin: Boolean = false,
        lastStatus: String = "প্রস্তুত",
        failoverCount: Int = 0,
        allow: ProviderAllowPermissions = ProviderAllowPermissions()
    ) : this(
        id = id,
        name = name,
        format = format,
        baseUrl = baseUrl,
        apiKeys = if (apiKey.isBlank()) emptyList() else listOf(apiKey.trim()),
        model = model,
        models = models,
        headers = headers,
        priorityOrder = priorityOrder,
        enabled = enabled,
        isDefault = isDefault,
        isManagedByAdmin = isManagedByAdmin,
        lastStatus = lastStatus,
        failoverCount = failoverCount,
        allow = allow
    )

    /**
     * Primary active API key (first non-blank key).
     */
    val apiKey: String
        get() = apiKeys.firstOrNull { it.isNotBlank() }?.trim().orEmpty()

    /**
     * All non-blank trimmed API keys configured for this provider.
     */
    val activeApiKeys: List<String>
        get() = apiKeys.map { it.trim() }.filter { it.isNotBlank() }.distinct()

    /**
     * Masked representations of stored keys so raw API keys are never exposed in public responses or UI cards.
     */
    val maskedApiKeys: List<String>
        get() = activeApiKeys.map { AiProviderEngine.maskApiKey(it) }
}

data class FailoverExecutionResult(
    val output: String,
    val providerId: String,
    val providerName: String,
    val modelUsed: String,
    val keyIndexUsed: Int,
    val failoverAttempts: Int,
    val failedProviderIds: List<String>
)

data class AgentMessage(
    val id: String,
    val isUser: Boolean,
    val mode: String, // "plan" | "code"
    val content: String,
    val isCodeValid: Boolean = true,
    val providerUsed: String = "FreeModel",
    val timestamp: Long = System.currentTimeMillis()
)

object AiProviderEngine {

    val DEFAULT_FREEMODEL_MODELS = listOf(
        "GPT-6.2 Astra",
        "GPT-6 Luna",
        "Grok 4.7",
        "Claude Haiku 5.5",
        "GLM-5.3 Flash",
        "DeepSeek V4.1 Flash"
    )

    // 15-minute read timeout as required by Section 10 ("A single streamed answer can run up to 15 minutes")
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.MINUTES)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Default starter providers seeded into the user's isolated Room database profile.
     * Requires zero BuildConfig or AI Studio environment variables.
     */
    fun defaultProviders(): List<AiProviderConfig> {
        return listOf(
            AiProviderConfig(
                id = "freemodel",
                name = "FreeModel",
                format = "openai",
                baseUrl = "https://freemodel.in/v1",
                apiKeys = emptyList(),
                model = "GPT-6.2 Astra",
                models = DEFAULT_FREEMODEL_MODELS,
                priorityOrder = 0,
                enabled = true,
                isDefault = true,
                allow = ProviderAllowPermissions(true, true, true, true)
            ),
            AiProviderConfig(
                id = "admin-managed",
                name = BnStrings.ADMIN_PROVIDED,
                format = "openai",
                baseUrl = "https://freemodel.in/v1",
                apiKeys = emptyList(),
                model = "GPT-6.2 Astra",
                models = DEFAULT_FREEMODEL_MODELS,
                priorityOrder = 1,
                enabled = true,
                isDefault = false,
                isManagedByAdmin = true,
                allow = ProviderAllowPermissions(true, true, true, true)
            )
        )
    }

    val providerPresets: List<AiProviderConfig> = listOf(
        AiProviderConfig(
            id = "preset-freemodel",
            name = "FreeModel",
            format = "openai",
            baseUrl = "https://freemodel.in/v1",
            apiKeys = emptyList(),
            model = "GPT-6.2 Astra",
            models = DEFAULT_FREEMODEL_MODELS
        ),
        AiProviderConfig(
            id = "preset-openai",
            name = "OpenAI",
            format = "openai",
            baseUrl = "https://api.openai.com/v1",
            apiKeys = emptyList(),
            model = "gpt-4o",
            models = listOf("gpt-4o", "gpt-4o-mini", "o3-mini")
        ),
        AiProviderConfig(
            id = "preset-openrouter",
            name = "OpenRouter",
            format = "openai",
            baseUrl = "https://openrouter.ai/api/v1",
            apiKeys = emptyList(),
            model = "anthropic/claude-3.7-sonnet",
            models = listOf("anthropic/claude-3.7-sonnet", "deepseek/deepseek-chat", "google/gemini-2.5-pro")
        ),
        AiProviderConfig(
            id = "preset-deepseek",
            name = "DeepSeek",
            format = "openai",
            baseUrl = "https://api.deepseek.com/v1",
            apiKeys = emptyList(),
            model = "deepseek-chat",
            models = listOf("deepseek-chat", "deepseek-reasoner")
        ),
        AiProviderConfig(
            id = "preset-anthropic",
            name = "Anthropic",
            format = "anthropic",
            baseUrl = "https://api.anthropic.com/v1",
            apiKeys = emptyList(),
            model = "claude-3-7-sonnet-latest",
            models = listOf("claude-3-7-sonnet-latest", "claude-3-5-haiku-latest")
        ),
        AiProviderConfig(
            id = "preset-gemini-openai",
            name = "Google Gemini (OpenAI Endpoint)",
            format = "openai",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            apiKeys = emptyList(),
            model = "gemini-2.5-flash",
            models = listOf("gemini-2.5-flash", "gemini-2.5-pro")
        )
    )

    /**
     * Masks an API key so the raw secret is never displayed in UI lists, logs, or public responses.
     */
    fun maskApiKey(rawKey: String): String {
        val clean = rawKey.trim()
        if (clean.isEmpty()) return ""
        if (clean.length <= 6) return "••••••"
        val prefix = if (clean.startsWith("sk-")) "sk-" else clean.take(2)
        val suffix = clean.takeLast(4)
        return "$prefix••••••••$suffix"
    }

    /**
     * Local AES-GCM encryption for API keys stored in Room SQLite database.
     * Uses internal server vault secret (`LicenseCrypto.getOrCreateInternalJwtSecret`) — never exposed to user or APK BuildConfig.
     */
    fun encryptApiKey(context: Context, plainKey: String): String {
        if (plainKey.isBlank()) return ""
        return try {
            val secret = deriveDeviceSecret(context)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = ByteArray(12)
            java.security.SecureRandom().nextBytes(iv)
            cipher.init(Cipher.ENCRYPT_MODE, secret, GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(plainKey.toByteArray(Charsets.UTF_8))
            val combined = iv + encrypted
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            ""
        }
    }

    fun decryptApiKey(context: Context, cipherText: String): String {
        if (cipherText.isBlank()) return ""
        return try {
            val combined = Base64.decode(cipherText, Base64.NO_WRAP)
            if (combined.size <= 12) return ""
            val iv = combined.copyOfRange(0, 12)
            val payload = combined.copyOfRange(12, combined.size)
            val secret = deriveDeviceSecret(context)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(128, iv))
            String(cipher.doFinal(payload), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    fun encryptApiKeysList(context: Context, keys: List<String>): String {
        val cleanKeys = keys.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val arr = JSONArray()
        cleanKeys.forEach { arr.put(it) }
        return encryptApiKey(context, arr.toString())
    }

    fun decryptApiKeysList(context: Context, encryptedJson: String): List<String> {
        if (encryptedJson.isBlank()) return emptyList()
        val decrypted = decryptApiKey(context, encryptedJson)
        if (decrypted.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(decrypted)
            val result = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val k = arr.optString(i).trim()
                if (k.isNotBlank()) result.add(k)
            }
            result
        } catch (_: Exception) {
            if (decrypted.isNotBlank()) listOf(decrypted.trim()) else emptyList()
        }
    }

    fun toEntity(
        context: Context,
        config: AiProviderConfig,
        ownerUserId: String
    ): AiProviderEntity {
        val modelsArr = JSONArray()
        config.models.ifEmpty { listOf(config.model) }.forEach { modelsArr.put(it) }
        return AiProviderEntity(
            id = "${ownerUserId}::${config.id}",
            ownerUserId = ownerUserId,
            name = config.name.trim().ifBlank { "Custom Provider" },
            format = config.format,
            baseUrl = config.baseUrl.trim(),
            encryptedApiKeysJson = encryptApiKeysList(context, config.activeApiKeys),
            modelId = config.model.trim().ifBlank { "gpt-4o" },
            modelsListJson = modelsArr.toString(),
            priorityOrder = config.priorityOrder,
            enabled = config.enabled,
            isDefault = config.isDefault,
            allowAgent = config.allow.agent,
            allowAutoFix = config.allow.autoFix,
            allowRewrite = config.allow.rewrite,
            allowPlanner = config.allow.planner,
            lastStatus = config.lastStatus,
            failoverCount = config.failoverCount,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun fromEntity(
        context: Context,
        entity: AiProviderEntity
    ): AiProviderConfig {
        val rawId = entity.id.substringAfter("${entity.ownerUserId}::", entity.id)
        val keys = decryptApiKeysList(context, entity.encryptedApiKeysJson)
        val models = mutableListOf<String>()
        try {
            val arr = JSONArray(entity.modelsListJson)
            for (i in 0 until arr.length()) {
                val m = arr.optString(i).trim()
                if (m.isNotBlank()) models.add(m)
            }
        } catch (_: Exception) {
        }
        if (entity.modelId.isNotBlank() && entity.modelId !in models) {
            models.add(0, entity.modelId)
        }
        if (models.isEmpty()) {
            models.addAll(DEFAULT_FREEMODEL_MODELS)
        }
        return AiProviderConfig(
            id = rawId,
            name = entity.name,
            format = entity.format,
            baseUrl = entity.baseUrl,
            apiKeys = keys,
            model = entity.modelId.ifBlank { models.first() },
            models = models,
            priorityOrder = entity.priorityOrder,
            enabled = entity.enabled,
            isDefault = entity.isDefault,
            isManagedByAdmin = rawId == "admin-managed",
            lastStatus = entity.lastStatus,
            failoverCount = entity.failoverCount,
            allow = ProviderAllowPermissions(
                agent = entity.allowAgent,
                autoFix = entity.allowAutoFix,
                rewrite = entity.allowRewrite,
                planner = entity.allowPlanner
            )
        )
    }

    private fun deriveDeviceSecret(context: Context): SecretKeySpec {
        val internalJwtSecret = LicenseCrypto.getOrCreateInternalJwtSecret(context)
        val seed = "${context.packageName}_${internalJwtSecret}_ab_device_vault"
        val hash = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(hash.copyOf(16), "AES")
    }

    /**
     * Multi-Provider & Multi-Key Automatic Failover Executor.
     * Iterates through eligible enabled providers (default first, then priorityOrder)
     * and rotates through all stored API keys per provider if a key hits quota (402/429) or fails.
     */
    suspend fun executeWithFailover(
        providers: List<AiProviderConfig>,
        feature: String = "agent",
        callWithProviderAndKey: suspend (provider: AiProviderConfig, apiKey: String, keyIndex: Int) -> String
    ): Result<FailoverExecutionResult> {
        val eligibleProviders = providers.filter { p ->
            p.enabled && p.activeApiKeys.isNotEmpty() && when (feature) {
                "autoFix" -> p.allow.autoFix
                "rewrite" -> p.allow.rewrite
                "planner" -> p.allow.planner
                else -> p.allow.agent
            }
        }.sortedWith(
            compareByDescending<AiProviderConfig> { it.isDefault }
                .thenBy { it.priorityOrder }
        )

        if (eligibleProviders.isEmpty()) {
            return Result.failure(Exception("কোনো সক্রিয় এআই প্রোভাইডার বা API কী কনফিগার করা নেই।"))
        }

        var failoverAttempts = 0
        val failedProviderIds = mutableListOf<String>()
        var lastError: Throwable? = null

        for (provider in eligibleProviders) {
            val keys = provider.activeApiKeys
            var providerSucceeded = false
            for ((keyIndex, currentKey) in keys.withIndex()) {
                try {
                    val output = callWithProviderAndKey(provider, currentKey, keyIndex)
                    if (output.isNotBlank()) {
                        providerSucceeded = true
                        return Result.success(
                            FailoverExecutionResult(
                                output = output,
                                providerId = provider.id,
                                providerName = provider.name,
                                modelUsed = provider.model,
                                keyIndexUsed = keyIndex,
                                failoverAttempts = failoverAttempts,
                                failedProviderIds = failedProviderIds
                            )
                        )
                    }
                } catch (e: Exception) {
                    lastError = e
                    failoverAttempts++
                    // Rotate to next API key in this provider or next provider
                }
            }
            if (!providerSucceeded) {
                failedProviderIds.add(provider.id)
            }
        }

        return Result.failure(lastError ?: Exception("সব এআই প্রোভাইডার ব্যর্থ হয়েছে।"))
    }

    /**
     * Fetches available models from GET {baseUrl}/models trying all stored API keys for the provider.
     */
    suspend fun fetchModels(provider: AiProviderConfig): Result<List<String>> = withContext(Dispatchers.IO) {
        val keys = provider.activeApiKeys
        if (keys.isEmpty()) {
            return@withContext Result.failure(Exception("API কী দেওয়া হয়নি। প্রথমে API কী ইনপুট করুন।"))
        }
        var lastErr: Exception? = null
        for (currentKey in keys) {
            try {
                val url = provider.baseUrl.trimEnd('/') + "/models"
                val reqBuilder = Request.Builder().url(url).get()
                if (provider.format == "anthropic") {
                    reqBuilder.addHeader("x-api-key", currentKey)
                    reqBuilder.addHeader("anthropic-version", "2023-06-01")
                } else {
                    reqBuilder.addHeader("Authorization", "Bearer $currentKey")
                }
                provider.headers.forEach { (k, v) -> reqBuilder.addHeader(k, v) }

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (resp.code == 402) {
                        lastErr = Exception(BnStrings.ERR_HTTP_402)
                        return@use
                    }
                    if (resp.code == 429) {
                        lastErr = Exception(BnStrings.ERR_HTTP_429)
                        return@use
                    }
                    if (!resp.isSuccessful) {
                        lastErr = Exception("মডেল লোড ব্যর্থ হয়েছে (HTTP ${BnStrings.toBnDigits(resp.code)})। কী ও URL যাচাই করুন।")
                        return@use
                    }
                    val bodyStr = resp.body?.string().orEmpty()
                    val json = JSONObject(bodyStr)
                    val dataArr = json.optJSONArray("data") ?: JSONArray()
                    val models = mutableListOf<String>()
                    for (i in 0 until dataArr.length()) {
                        val item = dataArr.optJSONObject(i)
                        val id = item?.optString("id").orEmpty()
                        if (id.isNotBlank()) models.add(id)
                    }
                    if (models.isEmpty()) {
                        if (provider.model.isNotBlank()) models.add(provider.model)
                        models.addAll(DEFAULT_FREEMODEL_MODELS)
                    }
                    return@withContext Result.success(models.distinct())
                }
            } catch (e: Exception) {
                lastErr = Exception("মডেল লোড করতে সমস্যা হয়েছে: ${e.localizedMessage ?: "নেটওয়ার্ক ত্রুটি"}")
            }
        }
        Result.failure(lastErr ?: Exception("মডেল লোড ব্যর্থ হয়েছে"))
    }

    /**
     * Tests connection to the provider with automatic multi-key check.
     */
    suspend fun testConnection(provider: AiProviderConfig): Result<String> = withContext(Dispatchers.IO) {
        val keys = provider.activeApiKeys
        if (keys.isEmpty()) {
            return@withContext Result.failure(Exception("সংযোগ পরীক্ষার আগে অনুগ্রহ করে API কী ইনপুট করুন।"))
        }
        if (provider.baseUrl.isBlank() || (!provider.baseUrl.startsWith("http://") && !provider.baseUrl.startsWith("https://"))) {
            return@withContext Result.failure(Exception("সঠিক API Base URL দিন (http:// বা https:// সহ)।"))
        }
        val modelsRes = fetchModels(provider)
        if (modelsRes.isSuccess) {
            val count = modelsRes.getOrNull()?.size ?: 0
            val keyCountNote = if (keys.size > 1) " • ${BnStrings.toBnDigits(keys.size)}টি কী সক্রিয়" else ""
            return@withContext Result.success("${BnStrings.CONNECTION_SUCCESS} (${BnStrings.toBnDigits(count)}টি মডেল পাওয়া গেছে$keyCountNote)")
        }
        // Fallback: try a tiny chat completion ping across stored keys
        var lastError: Exception? = null
        for (currentKey in keys) {
            try {
                val reply = callProviderStreaming(
                    provider = provider,
                    apiKeyToUse = currentKey,
                    systemPrompt = "You are a helpful assistant.",
                    userPrompt = "Reply with OK",
                    onProgress = {}
                )
                if (reply.isNotBlank()) {
                    return@withContext Result.success("${BnStrings.CONNECTION_SUCCESS} (${provider.model})")
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        Result.failure(lastError ?: modelsRes.exceptionOrNull() ?: Exception("সার্ভার থেকে কোনো উত্তর পাওয়া যায়নি।"))
    }

    /**
     * Executes an Agent request (mode = "code" | "plan") with automatic multi-key and multi-provider failover,
     * SSE streaming, reasoning_content stripping, and up to 2 validation retries for code mode.
     */
    suspend fun runAgentRequest(
        providers: List<AiProviderConfig>,
        feature: String, // "agent" | "autoFix" | "rewrite" | "planner"
        mode: String,    // "code" | "plan"
        userPrompt: String,
        currentProject: Project,
        selectedLayerId: String?,
        onProgress: (String) -> Unit,
        onFailoverOccurred: (failedProviderIds: List<String>, activeProviderId: String, failoverCount: Int) -> Unit = { _, _, _ -> }
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val currentJson = SceneJsonParser.serialize(currentProject).first
        val contextBlock = buildString {
            appendLine("MODE=$mode")
            if (selectedLayerId != null) {
                appendLine("SELECTED_LAYER_ID=$selectedLayerId")
            }
            appendLine("CURRENT_PROJECT_JSON:")
            appendLine(currentJson)
            appendLine("USER_REQUEST:")
            appendLine(userPrompt)
        }

        val failoverResult = executeWithFailover(
            providers = providers,
            feature = feature
        ) { provider, apiKey, keyIndex ->
            val keyBadge = if (provider.activeApiKeys.size > 1) " [কী #${BnStrings.toBnDigits(keyIndex + 1)}]" else ""
            onProgress("${provider.name}$keyBadge (${provider.model}) দিয়ে তৈরি হচ্ছে...")

            var promptToSend = contextBlock
            var attempts = 0
            var validatedOutput = ""
            while (attempts < 3) {
                attempts++
                val rawReply = callProviderStreaming(
                    provider = provider,
                    apiKeyToUse = apiKey,
                    systemPrompt = SystemPrompt.VERBATIM_SYSTEM_PROMPT,
                    userPrompt = promptToSend,
                    onProgress = onProgress
                )

                if (mode == "plan") {
                    validatedOutput = rawReply.trim()
                    break
                }

                val extractedJson = extractJsonObject(rawReply)
                when (val validation = SceneJsonParser.parseAndValidate(extractedJson)) {
                    is ParseResult.Success -> {
                        validatedOutput = SceneJsonParser.serialize(validation.project).first
                        break
                    }
                    is ParseResult.Error -> {
                        if (attempts >= 3) {
                            throw Exception("মডেলটি বৈধ JSON কোড তৈরি করতে পারেনি: ${validation.messageBn}")
                        }
                        promptToSend = "$contextBlock\n\nPREVIOUS_INVALID_JSON_ERROR: ${validation.messageBn}\nReturn ONLY valid JSON fixing this error."
                    }
                }
            }
            validatedOutput
        }

        if (failoverResult.isSuccess) {
            val res = failoverResult.getOrThrow()
            if (res.failoverAttempts > 0) {
                onFailoverOccurred(res.failedProviderIds, res.providerId, res.failoverAttempts)
            }
            val label = if (res.failoverAttempts > 0) {
                "${res.providerName} (${res.modelUsed} • ফেইলওভার)"
            } else {
                "${res.providerName} (${res.modelUsed})"
            }
            return@withContext res.output to label
        }

        // Intelligent built-in Motion Graphics Director engine when working offline or before external API key is entered
        onProgress("বিল্ট-ইন মোশন ইঞ্জিন দিয়ে তৈরি হচ্ছে...")
        delay(280)
        if (mode == "plan") {
            val planText = generateBuiltInBengaliPlan(userPrompt, currentProject)
            return@withContext planText to "বিল্ট-ইন এজেন্ট"
        } else {
            val updatedProject = generateBuiltInCodeEdit(userPrompt, currentProject, selectedLayerId)
            val serialized = SceneJsonParser.serialize(updatedProject).first
            return@withContext serialized to "বিল্ট-ইন এজেন্ট"
        }
    }

    private suspend fun callProviderStreaming(
        provider: AiProviderConfig,
        apiKeyToUse: String,
        systemPrompt: String,
        userPrompt: String,
        onProgress: (String) -> Unit
    ): String {
        var retryAttempt = 0
        while (true) {
            retryAttempt++
            val isAnthropic = provider.format == "anthropic"
            val endpoint = if (isAnthropic) {
                provider.baseUrl.trimEnd('/') + "/messages"
            } else {
                provider.baseUrl.trimEnd('/') + "/chat/completions"
            }

            val reqJson = JSONObject()
            reqJson.put("model", provider.model)
            reqJson.put("stream", true)

            if (isAnthropic) {
                reqJson.put("max_tokens", 4096)
                reqJson.put("system", systemPrompt)
                val msgs = JSONArray()
                msgs.put(JSONObject().put("role", "user").put("content", userPrompt))
                reqJson.put("messages", msgs)
            } else {
                val msgs = JSONArray()
                msgs.put(JSONObject().put("role", "system").put("content", systemPrompt))
                msgs.put(JSONObject().put("role", "user").put("content", userPrompt))
                reqJson.put("messages", msgs)
            }

            val reqBuilder = Request.Builder()
                .url(endpoint)
                .post(reqJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))

            if (isAnthropic) {
                reqBuilder.addHeader("x-api-key", apiKeyToUse.trim())
                reqBuilder.addHeader("anthropic-version", "2023-06-01")
            } else {
                reqBuilder.addHeader("Authorization", "Bearer ${apiKeyToUse.trim()}")
            }
            provider.headers.forEach { (k, v) -> reqBuilder.addHeader(k, v) }

            val response = httpClient.newCall(reqBuilder.build()).execute()
            response.use { resp ->
                if (resp.code == 402) {
                    throw Exception(BnStrings.ERR_HTTP_402)
                }
                if (resp.code == 429) {
                    // If multiple keys or providers exist, fail fast after 1 quick retry so failover is immediate
                    val maxRetries = if (provider.activeApiKeys.size > 1) 1 else 2
                    if (retryAttempt <= maxRetries) {
                        onProgress(BnStrings.ERR_HTTP_429)
                        delay(1200L * retryAttempt)
                        return@use
                    } else {
                        throw Exception(BnStrings.ERR_HTTP_429)
                    }
                }
                if (!resp.isSuccessful) {
                    throw Exception("এআই সার্ভার ত্রুটি (HTTP ${BnStrings.toBnDigits(resp.code)})")
                }

                val body = resp.body ?: throw Exception("ফাঁকা রেসপন্স")
                val reader = BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8))
                val contentBuilder = StringBuilder()

                var line: String? = reader.readLine()
                while (line != null) {
                    val trimmed = line.trim()
                    if (trimmed.startsWith("data:")) {
                        val dataPayload = trimmed.removePrefix("data:").trim()
                        if (dataPayload == "[DONE]") break
                        if (dataPayload.startsWith("{")) {
                            try {
                                val chunkObj = JSONObject(dataPayload)
                                if (isAnthropic) {
                                    val delta = chunkObj.optJSONObject("delta")
                                    val text = delta?.optString("text").orEmpty()
                                    if (text.isNotEmpty()) contentBuilder.append(text)
                                } else {
                                    val choices = chunkObj.optJSONArray("choices")
                                    val first = choices?.optJSONObject(0)
                                    val delta = first?.optJSONObject("delta") ?: first?.optJSONObject("message")
                                    // Important per Section 10: ignore reasoning_content so it is never shown as code
                                    val contentDelta = delta?.optString("content").orEmpty()
                                    if (contentDelta.isNotEmpty() && contentDelta != "null") {
                                        contentBuilder.append(contentDelta)
                                    }
                                }
                            } catch (_: Exception) {
                            }
                        }
                    } else if (trimmed.startsWith("{") && contentBuilder.isEmpty()) {
                        // Non-SSE JSON response fallback
                        try {
                            val fullObj = JSONObject(trimmed)
                            val choices = fullObj.optJSONArray("choices")
                            val msg = choices?.optJSONObject(0)?.optJSONObject("message")
                            val text = msg?.optString("content").orEmpty()
                            if (text.isNotEmpty()) contentBuilder.append(text)
                        } catch (_: Exception) {
                        }
                    }
                    line = reader.readLine()
                }
                return contentBuilder.toString()
            }
        }
    }

    private fun extractJsonObject(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) {
            raw.substring(start, end + 1)
        } else {
            raw.trim()
        }
    }

    private fun generateBuiltInBengaliPlan(prompt: String, project: Project): String {
        return """
            🎯 লক্ষ্য: ${prompt.ifBlank { "আকর্ষণীয় বাংলা মোশন গ্রাফিক্স ভিডিও" }}
            ⏱️ মোট সময়কাল: ${BnStrings.toBnDigits(project.totalDuration.toInt())} সেকেন্ড (${BnStrings.toBnDigits(project.meta.width)}x${BnStrings.toBnDigits(project.meta.height)})

            🎬 দৃশ্য ১ — হুক ও শিরোনাম (০.০ - ৪.০ সেকেন্ড):
            • ভিজ্যুয়াল: গাঢ় সায়ান-নেভি গ্রেডিয়েন্ট পটভূমি (#071320 থেকে #123D4E) এবং উপরে উজ্জ্বল #25F4EE আইকন টাইল।
            • মোশন: আইকনটি easeOutBack ইজিং সহ popIn করবে (০.৫৫ সেকেন্ড) এবং হালকা float করবে।
            • লেখা: বড় বোল্ড Hind Siliguri ফন্টে মূল শিরোনাম (১২৮px)।
            • সাউন্ড: ২.০ সেকেন্ডে sfx:whoosh সাউন্ড ইফেক্ট (ভলিউম ০.৮)।

            🎬 দৃশ্য ২ — মূল বার্তা ও কল-টু-অ্যাকশন (৪.০ - ১০.০ সেকেন্ড):
            • ভিজ্যুয়াল: সাবটাইটেল ও হাইলাইট ব্যাজ অপটিক্যাল সেন্টারে সারিবদ্ধ।
            • মোশন: ০.১২ সেকেন্ড স্ট্যাগার সহ slideUp এবং easeOutExpo ইজিং।
            • সাউন্ড: গুরুত্বপূর্ণ ট্রানজিশনে sfx:pop এবং শেষে ১.৫ সেকেন্ড হোল্ড ফ্রেম।
        """.trimIndent()
    }

    private fun generateBuiltInCodeEdit(
        prompt: String,
        currentProject: Project,
        selectedLayerId: String?
    ): Project {
        val pLower = prompt.lowercase()

        // Match template quick prompts first
        when {
            prompt.contains("নতুন ইন্ট্রো") || prompt.contains("ইউটিউব") ->
                return BuiltInAssets.templates.first { it.id == "youtube-intro" }.project
            prompt.contains("লোয়ার থার্ড") ->
                return BuiltInAssets.templates.first { it.id == "lower-third" }.project
            prompt.contains("কোট কার্ড") || prompt.contains("উক্তি") ->
                return BuiltInAssets.templates.first { it.id == "quote-card" }.project
            prompt.contains("কাউন্টডাউন") ->
                return BuiltInAssets.templates.first { it.id == "countdown" }.project
            prompt.contains("নিউজ") || prompt.contains("হেডলাইন") ->
                return BuiltInAssets.templates.first { it.id == "news-ticker" }.project
            prompt.contains("লোগো রিভিল") ->
                return BuiltInAssets.templates.first { it.id == "logo-reveal" }.project
            prompt.contains("রিলস হুক") ->
                return BuiltInAssets.defaultHookProject()
            prompt.contains("বাংলা সাবটাইটেল") || prompt.contains("সাবটাইটেল") ->
                return BuiltInAssets.templates.first { it.id == "bangla-subtitle" }.project
        }

        // Targeted edit on selected layer or entire project
        val targetColor = when {
            prompt.contains("লাল") || pLower.contains("red") -> "#FF4D5E"
            prompt.contains("সায়ান") || prompt.contains("নীল") || pLower.contains("cyan") -> "#25F4EE"
            prompt.contains("গোলাপি") || pLower.contains("pink") -> "#FF5C8A"
            prompt.contains("হলুদ") || prompt.contains("সোনালি") || pLower.contains("gold") -> "#FFB020"
            prompt.contains("সবুজ") || pLower.contains("green") -> "#34D399"
            prompt.contains("বেগুনি") || pLower.contains("violet") -> "#6D6DFF"
            prompt.contains("সাদা") || pLower.contains("white") -> "#FFFFFF"
            else -> null
        }

        val updatedScenes = currentProject.scenes.map { scene ->
            val newLayers = scene.layers.map { layer ->
                val isTarget = selectedLayerId == null || layer.id == selectedLayerId
                if (!isTarget) return@map layer

                var modified = layer
                if (targetColor != null) {
                    modified = if (modified.type == "text" || modified.type == "counter") {
                        modified.copy(color = targetColor)
                    } else {
                        modified.copy(fill = targetColor)
                    }
                }
                if (prompt.contains("ছোট করো") || prompt.contains("সংক্ষিপ্ত")) {
                    val shortText = modified.text.split(" ").take(3).joinToString(" ").ifBlank { "স্বাগতম" }
                    modified = modified.copy(text = shortText)
                }
                if (prompt.contains("জোরালো") || prompt.contains("অ্যানিমেশন") || prompt.contains("গতি")) {
                    modified = modified.copy(
                        anim = listOf(
                            AnimConfig(preset = "bounceIn", at = 0f, duration = 0.5f, ease = "easeOutBack"),
                            AnimConfig(preset = "pulse", at = 0.55f, duration = 4f, ease = "easeInOut")
                        )
                    )
                }
                if (prompt.contains("প্যালেট")) {
                    modified = modified.copy(
                        color = "#25F4EE",
                        fill = "#FF5C8A"
                    )
                }
                if (prompt.contains("বড়")) {
                    modified = modified.copy(size = (modified.size * 1.25f).coerceAtMost(220f))
                }
                modified
            }

            // If user asked for a new headline/text not matching above modifiers
            val finalLayers = if (targetColor == null &&
                !prompt.contains("ছোট") &&
                !prompt.contains("জোরালো") &&
                !prompt.contains("প্যালেট") &&
                !prompt.contains("বড়") &&
                !prompt.contains("লেআউট")
            ) {
                newLayers.mapIndexed { idx, l ->
                    if ((selectedLayerId != null && l.id == selectedLayerId) || (selectedLayerId == null && l.type == "text" && idx == 1)) {
                        l.copy(text = prompt.take(42))
                    } else l
                }
            } else {
                newLayers
            }

            scene.copy(layers = finalLayers)
        }

        return currentProject.copy(scenes = updatedScenes)
    }
}
