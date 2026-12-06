package com.slovy.slovymovyapp.server.ai

import com.google.genai.Client
import com.google.genai.types.*
import com.slovy.slovymovyapp.server.ServerJson
import io.ktor.util.logging.*
import kotlinx.serialization.Serializable
import java.io.File

@Serializable
data class GeminiParameters(
    val parts: List<String>,
    val temperature: Float,
    val seed: Int,
    val thinkingBudget: Int?,
    val thinkingLevel: String?,
    val model: String,
    val schema: String,
    val systemPrompt: String,
    val maxOutputTokens: Int,
    val topP: Float
)

object Gemini {

    const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com"
    private val logger = KtorSimpleLogger("Gemini")

    fun clientProvider(baseUrl: String = DEFAULT_BASE_URL): () -> Client = {
        val apiKey = System.getenv("AISTUDIO_KEY")?.takeIf { it.isNotBlank() } ?: run {
            val apiKeyFile = File(".aistudio_key")
            require(apiKeyFile.exists()) { "Missing .aistudio_key file and AISTUDIO_KEY environment variable" }
            apiKeyFile.readText().trim()
        }
        val httpOptions = HttpOptions.builder()
            .baseUrl(baseUrl)
            .apiVersion("v1beta")
            .build()
        Client.builder().apiKey(apiKey).httpOptions(httpOptions).build()
    }


    fun geminiCompletion(
        client: Client,
        parameters: GeminiParameters,
        fast: Boolean
    ): String {
        // Build the API call
        val contents = listOf(
            Content.builder()
                .role("user")
                .parts(
                    parameters.parts.map { Part.fromText(it) }
                )
                .build()
        )

        val thinking = if (parameters.thinkingBudget != null) {
            ThinkingConfig.builder().thinkingBudget(parameters.thinkingBudget)
        } else if (parameters.thinkingLevel != null) {
            ThinkingConfig.builder().thinkingLevel(parameters.thinkingLevel)
        } else {
            throw IllegalArgumentException("Either thinkingBudget or thinkingLevel must be provided")
        }
        val config = GenerateContentConfig.builder()
            .apply { if (fast) serviceTier(ServiceTier.Known.PRIORITY) }
            .temperature(parameters.temperature)
            .seed(parameters.seed)
            .maxOutputTokens(parameters.maxOutputTokens)
            .topP(parameters.topP)
            .thinkingConfig(thinking.build())
            .responseMimeType("application/json")
            .responseSchema(
                Schema.fromJson(
                    parameters.schema
                )
            )
            .systemInstruction(
                Content.fromParts(
                    Part.fromText(
                        parameters.systemPrompt
                    )
                )
            )
            .build()

        val response = client.models.generateContent(parameters.model, contents, config)
        val text = response.text()
        if (text == null) {
            logger.warn("Gemini returned a response without text: $response")
            error("Gemini returned a response without text")
        }
        return text
    }
}

/**
 * Gemini AI provider implementation.
 */
class GeminiProvider : AIProvider {

    override fun complete(parameters: AIParameters, cache: AICache, retryStrategy: RetryStrategy): String {
        val clientProvider = Gemini.clientProvider()
        val client = clientProvider()

        var reasoningBudget: Int? = null
        var thinkingLevel: String? = null

        val model = getAvailableModels().first { it.value == parameters.model }

        if (model.reasoningType == ReasoningType.TOKENS) {
            reasoningBudget = parameters.reasoningBudget
        } else if (model.reasoningType == ReasoningType.HIGH_LOW) {
            thinkingLevel = if (parameters.reasoningBudget <= 100) "LOW" else "HIGH"
        }

        val geminiParams = GeminiParameters(
            parts = parameters.parts,
            temperature = parameters.temperature,
            seed = parameters.seed,
            thinkingBudget = reasoningBudget,
            thinkingLevel = thinkingLevel,
            model = parameters.model,
            schema = parameters.schema,
            systemPrompt = parameters.systemPrompt,
            maxOutputTokens = parameters.maxOutputTokens,
            topP = parameters.topP
        )

        // Check cache
        val parametersJson = ServerJson.pretty.encodeToString(geminiParams)
        val cachedResponse = cache.get(parametersJson)
        if (cachedResponse != null) {
            return cachedResponse
        }

        val response = client.use { cl ->
            retryStrategy.execute {
                Gemini.geminiCompletion(cl, geminiParams, fast = model.fastModeFor(parameters.fast) != FastMode.OFF)
            }
        }

        // Cache the response
        cache.put(parametersJson, response)

        return response
    }

    override fun getAvailableModels(): List<ModelInfo> {
        return listOf(
            ModelInfo(
                GEMINI_3_1_PRO_PREVIEW, "Gemini 3.1 Pro Preview", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                GEMINI_3_1_FLASH_LITE, "Gemini 3.1 Flash Light", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                GEMINI_3_5_FLASH_LITE, "Gemini 3.5 Flash Light", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                GEMINI_3_5_FLASH, "Gemini 3.5 Flash", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                GEMINI_3_6_FLASH, "Gemini 3.6 Flash", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                GEMINI_3_7_FLASH, "Gemini 3.7 Flash", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                GEMINI_3_8_FLASH, "Gemini 3.8 Flash", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                GEMINI_4_ARGON, "Gemini 4 Argon", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                GEMINI_4_CARBON, "Gemini 4 Carbon", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                GEMINI_4_HYDROGEN, "Gemini 4 Hydrogen", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                GEMINI_4_NEON, "Gemini 4 Neon", AIProviderType.GEMINI,
                supportsTemperature = true,
                supportsVerbosity = false,
                reasoningType = ReasoningType.TOKENS,
                maxFastMode = FastMode.FAST
            ),
        )
    }

    override fun isAvailable(): Boolean {
        return try {
            System.getenv("AISTUDIO_KEY")?.takeIf { it.isNotBlank() } != null ||
                    File(".aistudio_key").exists()
        } catch (_: Exception) {
            false
        }
    }

    override fun countTokens(text: String, model: String): Int {
        val clientProvider = Gemini.clientProvider()
        val client = clientProvider()
        val contents = listOf(
            Content.builder()
                .role("user")
                .parts(listOf(Part.fromText(text)))
                .build()
        )
        val response = client.models.countTokens(model, contents, null)
        return response.totalTokens().orElseThrow()
    }
}

const val GEMINI_3_1_PRO_PREVIEW = "gemini-3.1-pro-preview"
const val GEMINI_3_1_FLASH_LITE = "gemini-3.1-flash-lite"
const val GEMINI_3_5_FLASH_LITE = "gemini-3.5-flash-lite"
const val GEMINI_3_5_FLASH = "gemini-3.5-flash"
const val GEMINI_3_6_FLASH = "gemini-3.6-flash"
const val GEMINI_3_7_FLASH = "gemini-3.7-flash"
const val GEMINI_3_8_FLASH = "gemini-3.8-flash"
const val GEMINI_4_ARGON = "gemini-4-argon"
const val GEMINI_4_CARBON = "gemini-4-carbon"
const val GEMINI_4_HYDROGEN = "gemini-4-hydrogen"
const val GEMINI_4_NEON = "gemini-4-neon"
