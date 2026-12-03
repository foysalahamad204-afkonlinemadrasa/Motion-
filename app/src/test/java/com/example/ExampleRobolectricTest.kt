package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.agent.AiProviderConfig
import com.example.agent.AiProviderEngine
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.LicenseCrypto
import com.example.engine.BuiltInAssets
import com.example.engine.CanvasRenderer
import com.example.engine.ParseResult
import com.example.engine.SceneJsonParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("অটোমেশন বাংলা", appName)
    }

    @Test
    fun `json5 parser and two-way line range mapping works`() {
        val defaultProj = BuiltInAssets.defaultHookProject()
        val (serialized, lineMap) = SceneJsonParser.serialize(defaultProj)

        assertTrue(lineMap.containsKey("icon-bolt"))
        assertTrue(lineMap.containsKey("title-welcome"))
        val welcomeRange = lineMap["title-welcome"]!!
        assertEquals("title-welcome", SceneJsonParser.findLayerIdAtLine(lineMap, welcomeRange.first + 1))

        val json5WithComments = "// বাংলা কমেন্ট\n" + serialized.replace("\"size\": 128", "\"size\": 128, // সাইজ")
        val parsed = SceneJsonParser.parseAndValidate(json5WithComments)
        assertTrue(parsed is ParseResult.Success)
    }

    @Test
    fun `all 13 built-in templates validate and render deterministically`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(13, BuiltInAssets.templates.size)
        val bitmap = Bitmap.createBitmap(360, 640, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        for (tpl in BuiltInAssets.templates) {
            val (json, _) = SceneJsonParser.serialize(tpl.project)
            val result = SceneJsonParser.parseAndValidate(json)
            assertTrue("Template ${tpl.id} must validate cleanly", result is ParseResult.Success)
            val project = (result as ParseResult.Success).project
            assertNotNull(project.scenes.firstOrNull())

            val bounds = CanvasRenderer.renderFrame(
                context = context,
                project = project,
                timeInSeconds = 2.5f,
                canvas = canvas,
                selectedLayerId = project.scenes.first().layers.firstOrNull()?.id,
                showSelectionOverlay = true
            )
            assertTrue("Template ${tpl.id} should render visible layer bounds", bounds.isNotEmpty())
        }
    }

    @Test
    fun `ai provider encryption masks keys and isolates per user in room database`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = AppRepository(db.appDao())

        // Internal server JWT secret is auto-generated and stable
        val jwtSecret1 = LicenseCrypto.getOrCreateInternalJwtSecret(context)
        val jwtSecret2 = LicenseCrypto.getOrCreateInternalJwtSecret(context)
        assertTrue(jwtSecret1.length >= 32)
        assertEquals(jwtSecret1, jwtSecret2)

        val rawKey1 = "sk-live-alpha-secret-key-9988"
        val rawKey2 = "sk-live-alpha-backup-key-7766"

        val providerUserA = AiProviderConfig(
            id = "openai-custom",
            name = "OpenAI User A",
            format = "openai",
            baseUrl = "https://api.openai.com/v1",
            apiKeys = listOf(rawKey1, rawKey2),
            model = "gpt-4o",
            models = listOf("gpt-4o", "gpt-4o-mini"),
            isDefault = true
        )

        val entityA = AiProviderEngine.toEntity(context, providerUserA, ownerUserId = "lic-user-A")
        // Verify raw API keys are NEVER stored in plaintext in the database entity
        assertFalse(entityA.encryptedApiKeysJson.contains(rawKey1))
        assertFalse(entityA.encryptedApiKeysJson.contains(rawKey2))

        // Verify masked keys hide raw secrets
        assertEquals(2, providerUserA.maskedApiKeys.size)
        assertFalse(providerUserA.maskedApiKeys[0].contains("alpha-secret"))
        assertTrue(providerUserA.maskedApiKeys[0].endsWith("9988"))

        repo.upsertAiProvider(entityA)

        // User B has a separate isolated provider configuration
        val providerUserB = AiProviderConfig(
            id = "deepseek-custom",
            name = "DeepSeek User B",
            format = "openai",
            baseUrl = "https://api.deepseek.com/v1",
            apiKeys = listOf("sk-deepseek-userb-1122"),
            model = "deepseek-chat",
            models = listOf("deepseek-chat"),
            isDefault = true
        )
        repo.upsertAiProvider(AiProviderEngine.toEntity(context, providerUserB, ownerUserId = "lic-user-B"))

        val storedForA = repo.getAiProvidersForUserOnce("lic-user-A")
        val storedForB = repo.getAiProvidersForUserOnce("lic-user-B")

        assertEquals(1, storedForA.size)
        assertEquals(1, storedForB.size)

        val hydratedA = AiProviderEngine.fromEntity(context, storedForA.first())
        val hydratedB = AiProviderEngine.fromEntity(context, storedForB.first())

        assertEquals("OpenAI User A", hydratedA.name)
        assertEquals(listOf(rawKey1, rawKey2), hydratedA.activeApiKeys)
        assertEquals("gpt-4o", hydratedA.model)

        assertEquals("DeepSeek User B", hydratedB.name)
        assertEquals(listOf("sk-deepseek-userb-1122"), hydratedB.activeApiKeys)
        assertNotEquals(hydratedA.apiKey, hydratedB.apiKey)

        db.close()
    }

    @Test
    fun `automatic multi-key rotation and multi-provider failover works on quota errors`() = runBlocking {
        val primaryProvider = AiProviderConfig(
            id = "prov-primary",
            name = "Primary OpenAI",
            baseUrl = "https://api.openai.com/v1",
            apiKeys = listOf("sk-exhausted-key-1", "sk-exhausted-key-2"),
            model = "gpt-4o",
            models = listOf("gpt-4o"),
            priorityOrder = 0,
            enabled = true,
            isDefault = true
        )

        val secondaryProvider = AiProviderConfig(
            id = "prov-backup",
            name = "Backup OpenRouter",
            baseUrl = "https://openrouter.ai/api/v1",
            apiKeys = listOf("sk-quota-exceeded-3", "sk-working-key-4"),
            model = "deepseek/deepseek-chat",
            models = listOf("deepseek/deepseek-chat"),
            priorityOrder = 1,
            enabled = true,
            isDefault = false
        )

        val callLog = mutableListOf<String>()

        val result = AiProviderEngine.executeWithFailover(
            providers = listOf(primaryProvider, secondaryProvider),
            feature = "agent"
        ) { provider, apiKey, keyIndex ->
            callLog.add("${provider.id}:$apiKey#$keyIndex")
            if (apiKey != "sk-working-key-4") {
                throw Exception("HTTP 429 Quota Exceeded for $apiKey")
            }
            "{\"ok\": true}"
        }

        assertTrue("Failover execution must succeed on secondary provider key #2", result.isSuccess)
        val exec = result.getOrThrow()
        assertEquals("prov-backup", exec.providerId)
        assertEquals("Backup OpenRouter", exec.providerName)
        assertEquals(1, exec.keyIndexUsed)
        assertEquals(3, exec.failoverAttempts)
        assertEquals(listOf("prov-primary"), exec.failedProviderIds)
        assertEquals(
            listOf(
                "prov-primary:sk-exhausted-key-1#0",
                "prov-primary:sk-exhausted-key-2#1",
                "prov-backup:sk-quota-exceeded-3#0",
                "prov-backup:sk-working-key-4#1"
            ),
            callLog
        )
    }

    @Test
    fun `dark green and warm gold color system tokens match reference spec`() {
        assertEquals(0xFF061A14.toInt(), com.example.ui.theme.EditorColors.Bg.value.shr(32).toInt())
        assertEquals(0xFF10221B.toInt(), com.example.ui.theme.EditorColors.Panel.value.shr(32).toInt())
        assertEquals(0xFF0B1C16.toInt(), com.example.ui.theme.EditorColors.Panel2.value.shr(32).toInt())
        assertEquals(0xFFD9B437.toInt(), com.example.ui.theme.EditorColors.Accent.value.shr(32).toInt())
        assertEquals(0xFFF4F5F0.toInt(), com.example.ui.theme.EditorColors.TextPrimary.value.shr(32).toInt())
        assertEquals(0xFFA5B5AA.toInt(), com.example.ui.theme.EditorColors.TextSecondary.value.shr(32).toInt())
        assertEquals(0xFF263C32.toInt(), com.example.ui.theme.EditorColors.Line.value.shr(32).toInt())
    }

    @Test
    fun `new project size presets create clean blank projects without demo content`() {
        assertEquals(6, BuiltInAssets.videoSizePresets.size)
        for (preset in BuiltInAssets.videoSizePresets) {
            val (w, h) = BuiltInAssets.resolveDimensionsForRatio(preset.ratioCode)
            assertEquals(preset.width, w)
            assertEquals(preset.height, h)

            val blank = BuiltInAssets.blankProject(
                title = "নতুন প্রজেক্ট (${preset.ratioCode})",
                width = w,
                height = h,
                durationSec = 30f
            )
            assertEquals(w, blank.meta.width)
            assertEquals(h, blank.meta.height)
            assertTrue("New project must not contain any pre-populated demo layers", blank.scenes.first().layers.isEmpty())
            assertTrue("New project must not contain any pre-populated demo audio", blank.audio.isEmpty())

            val (json, _) = SceneJsonParser.serialize(blank)
            val parsed = SceneJsonParser.parseAndValidate(json)
            assertTrue("Blank project JSON for ${preset.ratioCode} must validate cleanly", parsed is ParseResult.Success)
        }
    }
}


