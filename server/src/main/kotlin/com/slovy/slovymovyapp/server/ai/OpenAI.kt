package com.slovy.slovymovyapp.server.ai

import com.knuddels.jtokkit.Encodings
import com.knuddels.jtokkit.api.EncodingType
import com.openai.client.OpenAIClient
import com.openai.client.okhttp.OpenAIOkHttpClient
import com.openai.core.JsonValue
import com.openai.models.ChatModel
import com.openai.models.Reasoning
import com.openai.models.ReasoningEffort
import com.openai.models.ResponseFormatJsonSchema
import com.openai.models.ResponseFormatJsonSchema.JsonSchema
import com.openai.models.chat.completions.ChatCompletionCreateParams
import com.openai.models.chat.completions.ChatCompletionCreateParams.ServiceTier
import com.openai.models.chat.completions.ChatCompletionCreateParams.Verbosity
import com.openai.models.chat.completions.ChatCompletionMessageParam
import com.openai.models.chat.completions.ChatCompletionSystemMessageParam
import com.openai.models.chat.completions.ChatCompletionUserMessageParam
import com.openai.models.responses.EasyInputMessage
import com.openai.models.responses.ResponseCreateParams
import com.openai.models.responses.ResponseFormatTextJsonSchemaConfig
import com.openai.models.responses.ResponseInputItem
import com.openai.models.responses.ResponseTextConfig
import com.slovy.slovymovyapp.server.ServerJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import java.io.File

@Serializable
data class OpenAIParameters(
    val parts: List<String>,
    val temperature: Float?,
    val seed: Int,
    val reasoningEffort: ReasoningEffort.Known?,
    val verbosity: Verbosity.Known?,
    val model: String,
    val schema: JsonObject,
    val systemPrompt: String,
    val maxOutputTokens: Int,
    val topP: Float?
)

object OpenAI {

    fun clientProvider(): () -> OpenAIClient = {
        val apiKey = System.getenv("OPENAI_API_KEY")?.takeIf { it.isNotBlank() } ?: run {
            val apiKeyFile = File(".openai_api_key")
            require(apiKeyFile.exists()) { "Missing .openai_api_key file and OPENAI_API_KEY environment variable" }
            apiKeyFile.readText().trim()
        }

        OpenAIOkHttpClient.builder()
            .apiKey(apiKey)
            .build()
    }


    @Suppress("UNCHECKED_CAST")
    internal fun buildJsonSchema(jsonObject: JsonObject): JsonSchema.Schema {
        // Convert JsonObject to a map structure
        val schemaMap = SchemaConverter.toPlainMap(jsonObject) as Map<String, Any>

        return JsonSchema.Schema.builder()
            .apply {
                schemaMap.forEach { (key, value) ->
                    putAdditionalProperty(key, JsonValue.from(value))
                }
            }
            .build()
    }

    /**
     * One structured-output completion at the [fast] serving the caller already capped to the model.
     *
     * Chat Completions takes `service_tier: fast` but not `ultrafast`, so an ultrafast request goes
     * through the Responses API instead.
     *
     * `seed` is deprecated by OpenAI but still accepted here, so it keeps being sent.
     */
    @Suppress("DEPRECATION")
    fun openAICompletion(
        client: OpenAIClient,
        parameters: OpenAIParameters,
        fast: FastMode
    ): String {
        if (fast == FastMode.ULTRAFAST) {
            return openAIResponsesCompletion(client, parameters)
        }

        val messages = mutableListOf<ChatCompletionMessageParam>()

        // Add system message
        messages.add(
            ChatCompletionMessageParam.ofSystem(
                ChatCompletionSystemMessageParam.builder()
                    .content(parameters.systemPrompt)
                    .build()
            )
        )

        // Add user messages from parts
        parameters.parts.forEach { part ->
            messages.add(
                ChatCompletionMessageParam.ofUser(
                    ChatCompletionUserMessageParam.builder()
                        .content(ChatCompletionUserMessageParam.Content.ofText(part))
                        .build()
                )
            )
        }

        val jsonSchema = buildJsonSchema(parameters.schema)


        val requestBuilder = ChatCompletionCreateParams.builder()
            .model(parameters.model)
            .messages(messages)
            .seed(parameters.seed.toLong())
            .maxCompletionTokens(parameters.maxOutputTokens.toLong())
            .responseFormat(
                ResponseFormatJsonSchema.builder()
                    .jsonSchema(
                        JsonSchema.builder()
                            .name("output-format")
                            .schema(jsonSchema)
                            .strict(true)
                            .build()
                    )
                    .build()
            )


        if (parameters.reasoningEffort != null) {
            requestBuilder.reasoningEffort(ReasoningEffort.of(parameters.reasoningEffort.name.lowercase()))
        }
        if (parameters.temperature != null) {
            requestBuilder.temperature(parameters.temperature.toDouble())
        }
        if (parameters.topP != null) {
            requestBuilder.topP(parameters.topP.toDouble())
        }
        if (parameters.verbosity != null) {
            requestBuilder.verbosity(Verbosity.of(parameters.verbosity.name.lowercase()))
        }

        if (fast == FastMode.FAST) {
            requestBuilder.serviceTier(ServiceTier.FAST)
        }

        val response = client.chat().completions().create(requestBuilder.build())

        val content = response.choices().firstOrNull()?.message()?.content()
        require(content != null) { "No response content received from OpenAI" }

        return content.get()
    }

    /**
     * The ultrafast completion, through the Responses API. It mirrors [openAICompletion] except for
     * `seed`, which the Responses API does not have.
     */
    @Suppress("UNCHECKED_CAST")
    private fun openAIResponsesCompletion(
        client: OpenAIClient,
        parameters: OpenAIParameters
    ): String {
        val schema = ResponseFormatTextJsonSchemaConfig.Schema.builder()
            .apply {
                (SchemaConverter.toPlainMap(parameters.schema) as Map<String, Any>).forEach { (key, value) ->
                    putAdditionalProperty(key, JsonValue.from(value))
                }
            }
            .build()

        val textBuilder = ResponseTextConfig.builder()
            .format(
                ResponseFormatTextJsonSchemaConfig.builder()
                    .name("output-format")
                    .schema(schema)
                    .strict(true)
                    .build()
            )
        if (parameters.verbosity != null) {
            textBuilder.verbosity(ResponseTextConfig.Verbosity.of(parameters.verbosity.name.lowercase()))
        }

        val requestBuilder = ResponseCreateParams.builder()
            .model(parameters.model)
            .instructions(parameters.systemPrompt)
            .inputOfResponse(
                parameters.parts.map { part ->
                    ResponseInputItem.ofEasyInputMessage(
                        EasyInputMessage.builder()
                            .role(EasyInputMessage.Role.USER)
                            .content(part)
                            .build()
                    )
                }
            )
            .maxOutputTokens(parameters.maxOutputTokens.toLong())
            .text(textBuilder.build())
            .serviceTier(ResponseCreateParams.ServiceTier.ULTRAFAST)

        if (parameters.reasoningEffort != null) {
            requestBuilder.reasoning(
                Reasoning.builder()
                    .effort(ReasoningEffort.of(parameters.reasoningEffort.name.lowercase()))
                    .build()
            )
        }
        if (parameters.temperature != null) {
            requestBuilder.temperature(parameters.temperature.toDouble())
        }
        // 1 is the API default, and some models reject the parameter here even at that value.
        if (parameters.topP != null && parameters.topP != 1f) {
            requestBuilder.topP(parameters.topP.toDouble())
        }

        val response = client.responses().create(requestBuilder.build())

        val content = response.output()
            .flatMap { item -> item.message().map { it.content() }.orElse(emptyList()) }
            .mapNotNull { it.outputText().orElse(null)?.text() }
            .joinToString("")
        require(content.isNotBlank()) {
            "No response content received from OpenAI" +
                    " (status=${response.status().orElse(null)}," +
                    " incomplete=${response.incompleteDetails().flatMap { it.reason() }.orElse(null)})"
        }
        return content
    }
}

/**
 * OpenAI AI provider implementation.
 */
class OpenAIProvider : AIProvider {

    private val encodingRegistry = Encodings.newDefaultEncodingRegistry()

    override fun complete(parameters: AIParameters, cache: AICache, retryStrategy: RetryStrategy): String {
        val clientProvider = OpenAI.clientProvider()
        val client = clientProvider()

        val model = getAvailableModels().find { it.value == parameters.model }!!

        val openAIParams = OpenAIParameters(
            parts = parameters.parts,
            temperature = if (model.supportsTemperature) parameters.temperature else null,
            seed = parameters.seed,
            reasoningEffort = if (model.reasoningType != ReasoningType.NO) convertReasoningBudgetToEffort(parameters.reasoningBudget) else null,
            model = parameters.model,
            schema = SchemaConverter.geminiToJsonSchema(parameters.schema),
            systemPrompt = parameters.systemPrompt,
            maxOutputTokens = parameters.maxOutputTokens,
            topP = parameters.topP,
            verbosity = if (model.supportsVerbosity && parameters.verbosity != null) Verbosity.Known.valueOf(
                parameters.verbosity.name
            ) else null
        )

        // Check cache
        val parametersJson = ServerJson.pretty.encodeToString(openAIParams)
        val cachedResponse = cache.get(parametersJson)
        if (cachedResponse != null) {
            return cachedResponse
        }

        val response = retryStrategy.execute {
            OpenAI.openAICompletion(client, openAIParams, fast = model.fastModeFor(parameters.fast))
        }

        // Cache the response
        cache.put(parametersJson, response)

        return response
    }

    override fun getAvailableModels(): List<ModelInfo> {
        return listOf(
            ModelInfo(
                ChatModel.GPT_5_2.asString(),
                "OpenAI gpt-5.2",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                ChatModel.GPT_5_4.asString(),
                "OpenAI gpt-5.4",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                ChatModel.GPT_5_4_MINI.asString(),
                "OpenAI gpt-5.4-mini",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                ChatModel.GPT_5_5.asString(),
                "OpenAI gpt-5.5",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                ChatModel.GPT_5_6_LUNA.asString(),
                "OpenAI gpt-5.6 luna",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                ChatModel.GPT_5_6_SOL.asString(),
                "OpenAI gpt-5.6 sol",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                ChatModel.GPT_5_6_TERRA.asString(),
                "OpenAI gpt-5.6 terra",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.FAST

            ),
            ModelInfo(
                ChatModel.GPT_6_1_SOL.asString(),
                "OpenAI gpt-6.1 sol",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.ULTRAFAST
            ),
            ModelInfo(
                ChatModel.GPT_6_1_TERRA.asString(),
                "OpenAI gpt-6.1 terra",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                ChatModel.GPT_6_2_SOL.asString(),
                "OpenAI gpt-6.2 sol",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.ULTRAFAST
            ),
            ModelInfo(
                ChatModel.GPT_6_2_ASTRA.asString(),
                "OpenAI gpt-6.2 astra",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.ULTRAFAST
            ),
            ModelInfo(
                ChatModel.GPT_6_SOL.asString(),
                "OpenAI gpt-6 sol",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                ChatModel.GPT_6_LUNA.asString(),
                "OpenAI gpt-6 luna",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.FAST
            ),
            ModelInfo(
                ChatModel.GPT_6_ASTRA.asString(),
                "OpenAI gpt-6 astra",
                AIProviderType.OPENAI,
                supportsTemperature = false,
                supportsVerbosity = true,
                reasoningType = ReasoningType.HIGH_MEDIUM_LOW_MINIMAL_NONE,
                maxFastMode = FastMode.ULTRAFAST
            ),
        )
    }

    override fun isAvailable(): Boolean {
        return try {
            System.getenv("OPENAI_API_KEY")?.takeIf { it.isNotBlank() } != null ||
                    File(".openai_api_key").exists()
        } catch (_: Exception) {
            false
        }
    }

    override fun countTokens(text: String, model: String): Int {
        return encodingRegistry.getEncoding(EncodingType.O200K_BASE).countTokens(text)
    }


    /**
     * Converts Gemini thinkingBudget (int) to OpenAI reasoningEffort (string).
     *
     * Mapping:
     * - 0-100: "none"
     * - 0-500: "minimal"
     * - 501-1000: "low"
     * - 1001-3000: "medium"
     * - 3001+: "high"
     */
    private fun convertReasoningBudgetToEffort(budget: Int): ReasoningEffort.Known {
        return when {
            budget <= 100 -> ReasoningEffort.Known.NONE
            budget <= 500 -> ReasoningEffort.Known.MINIMAL
            budget <= 1000 -> ReasoningEffort.Known.LOW
            budget <= 3000 -> ReasoningEffort.Known.MEDIUM
            else -> ReasoningEffort.Known.HIGH
        }
    }
}
