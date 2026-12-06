package com.slovy.slovymovyapp.server.ai

import kotlin.test.Test
import kotlin.test.assertEquals

class FastModeTest {

    @Test
    fun modes_areOrderedSlowestFirst() {
        assertEquals(
            listOf(FastMode.OFF, FastMode.FAST, FastMode.ULTRAFAST),
            FastMode.entries.toList(),
            "fastModeFor caps with minOf, so the declaration order is the speed order"
        )
    }

    @Test
    fun fastModeFor_neverGoesFasterThanTheModel() {
        assertEquals(FastMode.FAST, modelWith(FastMode.FAST).fastModeFor(FastMode.ULTRAFAST))
        assertEquals(FastMode.OFF, modelWith(FastMode.OFF).fastModeFor(FastMode.FAST))
    }

    @Test
    fun fastModeFor_neverGoesFasterThanAsked() {
        assertEquals(FastMode.FAST, modelWith(FastMode.ULTRAFAST).fastModeFor(FastMode.FAST))
        assertEquals(FastMode.OFF, modelWith(FastMode.ULTRAFAST).fastModeFor(FastMode.OFF))
    }

    private fun modelWith(maxFastMode: FastMode) = ModelInfo(
        value = "model",
        displayName = "Model",
        provider = AIProviderType.OPENAI,
        supportsTemperature = false,
        supportsVerbosity = false,
        reasoningType = ReasoningType.NO,
        maxFastMode = maxFastMode
    )
}
