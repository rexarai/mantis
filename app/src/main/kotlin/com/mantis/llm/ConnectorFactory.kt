package com.mantis.llm

import com.mantis.storage.SecureConfig

/**
 * Creates the correct [LLMConnector] for the user's chosen provider.
 *
 * The provider is stored in [SecureConfig.llmChoice] as a lowercase string:
 *  - `"claude"` → [ClaudeConnector]
 *  - `"openai"` → [OpenAIConnector]
 *  - `"gemini"` → [GeminiConnector]
 *  - anything else (including `"local"` or blank) → [ClaudeConnector] as fallback
 *
 * Call this once per task and pass the result to [AgentLoop.run] and [SkillSelector].
 * Do not cache the connector across tasks — the user may change the provider in Settings.
 */
object ConnectorFactory {

    fun create(secureConfig: SecureConfig): LLMConnector = when (secureConfig.llmChoice) {
        "claude" -> ClaudeConnector(secureConfig)
        "openai" -> OpenAIConnector(secureConfig)
        "gemini" -> GeminiConnector(secureConfig)
        else     -> ClaudeConnector(secureConfig) // local model and unknown values fall back to Claude
    }
}
