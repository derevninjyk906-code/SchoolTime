package org.roto.ai

import android.net.Uri

/**
 * Boundary for the optional on-device language model.
 *
 * The timetable app must remain usable when no model is installed. A real
 * implementation is supplied by the llama.cpp JNI module; this interface
 * deliberately contains no network or cloud fallback.
 */
interface OfflineAiRuntime {
    suspend fun loadModel(modelUri: Uri): Result<Unit>

    suspend fun generate(prompt: String): Result<String>

    fun isModelLoaded(): Boolean

    fun close()
}

/**
 * Result of converting free-form text into a schedule candidate.
 * The caller must validate [json] with the app's existing validator and ask
 * the user to confirm before importing it.
 */
data class AiScheduleDraft(
    val json: String,
    val explanation: String
)
