package org.roto.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
data class RotoData(
    @SerialName("schema_version") val schemaVersion: String,
    @SerialName("school_name") val rotaName: String,
    val notes: List<String> = emptyList(),
    val days: Map<String, DayDefinition>
)

@Serializable
data class DayDefinition(
    val slots: List<SlotItem> = emptyList(),
    val notes: List<String> = emptyList()
)

@Serializable
data class SlotItem(
    val label: String,
    @SerialName("subject") val text: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val room: String? = null,
    val teacher: String? = null
)

object RotoJsonParser {
    private const val SUPPORTED_SCHEMA_VERSION = "1.0"
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(rawJson: String): RotoData {
        val data = json.decodeFromString(RotoData.serializer(), rawJson)
        require(data.schemaVersion == SUPPORTED_SCHEMA_VERSION) {
            "Unsupported schema_version: ${data.schemaVersion}. Expected $SUPPORTED_SCHEMA_VERSION."
        }
        return data
    }

    fun parseOrNull(rawJson: String): RotoData? = runCatching { parse(rawJson) }.getOrNull()
}

object RotoPayloadValidator {
    fun parseAndValidate(rawJson: String): Result<RotoData> = runCatching {
        val data = try {
            RotoJsonParser.parse(rawJson)
        } catch (e: SerializationException) {
            throw IllegalArgumentException(
                "This is not valid SchoolTime timetable JSON. Check the schema example and required lesson fields.",
                e
            )
        }
        val issues = RotoValidator.validate(data)
        require(issues.isEmpty()) {
            "The timetable has some problems:\n• " + issues.joinToString("\n• ")
        }
        data
    }
}
