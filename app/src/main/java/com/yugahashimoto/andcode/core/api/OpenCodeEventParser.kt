package com.yugahashimoto.andcode.core.api

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class OpenCodeEventParser(
    private val json: Json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        },
) {
    fun parse(raw: String): OpenCodeEvent {
        val envelope =
            runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
                ?: return OpenCodeEvent.Unknown("invalid", raw)
        // `/global/event` wraps each instance event as {directory, project, workspace, payload};
        // the per-instance `/event` stream emits the event object directly.
        val root = envelope["payload"] as? JsonObject ?: envelope
        val type = (root["type"] as? JsonPrimitive)?.content ?: return OpenCodeEvent.Unknown("missing-type", raw)
        val properties = root["properties"] as? JsonObject ?: JsonObject(emptyMap())

        return runCatching {
            dispatchEvent(type, envelope, properties, raw) ?: OpenCodeEvent.Unknown(type, raw)
        }.getOrElse { OpenCodeEvent.Unknown(type, raw) }
    }

    private fun dispatchEvent(
        type: String,
        envelope: JsonObject,
        properties: JsonObject,
        raw: String,
    ): OpenCodeEvent? =
        when (type) {
            "server.connected" -> OpenCodeEvent.ServerConnected
            "message.updated" -> parseMessageUpdated(properties)
            "message.part.updated" -> parseMessagePartUpdated(properties)
            "message.part.delta" -> parseMessagePartDelta(properties)
            "permission.asked" -> parsePermissionAsked(properties)
            "question.asked" -> parseQuestionAsked(envelope, properties)
            "permission.replied" -> parsePermissionReplied(properties)
            "question.replied", "question.rejected" -> parseQuestionReplied(properties)
            "session.idle" -> properties.requiredString("sessionID")?.let(OpenCodeEvent::SessionIdle)
            "session.created" -> parseSessionEvent(properties, OpenCodeEvent::SessionCreated)
            "session.updated" -> parseSessionEvent(properties, OpenCodeEvent::SessionUpdated)
            "session.status" -> parseSessionStatus(properties)
            "session.error" -> parseSessionError(properties)
            else -> OpenCodeEvent.Unknown(type, raw)
        }

    private fun parseMessageUpdated(properties: JsonObject): OpenCodeEvent.MessageUpdated? {
        val infoObject = properties.requiredObject("info") ?: return null
        val info = json.decodeFromJsonElement(OpenCodeMessageInfo.serializer(), infoObject)
        return OpenCodeEvent.MessageUpdated(info)
    }

    private fun parseMessagePartUpdated(properties: JsonObject): OpenCodeEvent.MessagePartUpdated? {
        val partObject = properties.requiredObject("part") ?: return null
        val part = json.decodeFromJsonElement(OpenCodePart.serializer(), partObject)
        return OpenCodeEvent.MessagePartUpdated(part)
    }

    private fun parseMessagePartDelta(properties: JsonObject): OpenCodeEvent.MessagePartDelta? {
        val values =
            listOf("sessionID", "messageID", "partID", "field", "delta")
                .mapNotNull { key -> properties.requiredString(key) }
        return values
            .takeIf { it.size == 5 }
            ?.let { fields ->
                OpenCodeEvent.MessagePartDelta(
                    sessionId = fields[0],
                    messageId = fields[1],
                    partId = fields[2],
                    field = fields[3],
                    delta = fields[4],
                )
            }
    }

    private fun parsePermissionReplied(properties: JsonObject): OpenCodeEvent.PermissionReplied? {
        val sessionId = properties.requiredString("sessionID") ?: return null
        val requestId = properties.requiredString("requestID") ?: return null
        return OpenCodeEvent.PermissionReplied(sessionId, requestId)
    }

    private fun parseSessionEvent(
        properties: JsonObject,
        factory: (OpenCodeSession) -> OpenCodeEvent,
    ): OpenCodeEvent? {
        val infoObject = properties.requiredObject("info") ?: return null
        return factory(json.decodeFromJsonElement(OpenCodeSession.serializer(), infoObject))
    }

    private fun parseSessionStatus(properties: JsonObject): OpenCodeEvent.SessionStatusChanged? {
        val status = properties.requiredObject("status") ?: return null
        val statusType = status.requiredString("type") ?: return null
        val sessionId = properties.requiredString("sessionID") ?: return null
        return OpenCodeEvent.SessionStatusChanged(
            sessionId = sessionId,
            status = statusType,
            retry = if (statusType == "retry") parseRetry(status) else null,
        )
    }

    private fun parseSessionError(properties: JsonObject): OpenCodeEvent.SessionError {
        val errorObject = properties["error"] as? JsonObject
        return OpenCodeEvent.SessionError(
            sessionId = (properties["sessionID"] as? JsonPrimitive)?.content,
            message = describeError(properties["error"]),
            name = (errorObject?.get("name") as? JsonPrimitive)?.content,
        )
    }

    /**
     * `{"type":"retry","attempt":3,"message":"...","next":<epoch millis>}`. A retry status missing
     * its details is still a retry, so the fields fall back rather than the whole event being lost
     * to [OpenCodeEvent.Unknown]. `next` is not kept: a countdown rendered from it would sit stale
     * between events.
     */
    private fun parseRetry(status: JsonObject): RunRetry =
        RunRetry(
            attempt = (status["attempt"] as? JsonPrimitive)?.intOrNull?.coerceAtLeast(1) ?: 1,
            message = (status["message"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() },
        )

    /**
     * OpenCode reports session failures as a named error object, e.g.
     * `{"name":"ProviderAuthError","data":{"message":"..."}}`. Prefer the human-readable message
     * over dumping the raw JSON into the chat.
     */
    private fun describeError(element: kotlinx.serialization.json.JsonElement?): String? {
        if (element == null) return null
        (element as? JsonPrimitive)?.let { return it.content }
        val error = element as? JsonObject ?: return element.toString()
        val message =
            ((error["data"] as? JsonObject)?.get("message") as? JsonPrimitive)
                ?.content
                ?.takeIf { it.isNotBlank() }
        val name = (error["name"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
        return when {
            message != null && name != null -> "$name: $message"
            message != null -> message
            name != null -> name
            else -> error.toString()
        }
    }

    private fun parseQuestionPrompt(element: kotlinx.serialization.json.JsonElement): QuestionPrompt? =
        when {
            element is JsonPrimitive && element.isString -> QuestionPrompt(question = element.content)
            element is JsonObject -> {
                val prompt = element
                val question = (prompt["question"] as? JsonPrimitive)?.content
                question?.let {
                    QuestionPrompt(
                        question = it,
                        header = (prompt["header"] as? JsonPrimitive)?.content,
                        options =
                            (prompt["options"] as? JsonArray)
                                ?.mapNotNull { option -> parseQuestionOption(option) }
                                .orEmpty(),
                        placeholder = (prompt["placeholder"] as? JsonPrimitive)?.content,
                        // Both flags belong to the individual prompt, not to the request.
                        multiple = (prompt["multiple"] as? JsonPrimitive)?.booleanOrNull ?: false,
                        custom = (prompt["custom"] as? JsonPrimitive)?.booleanOrNull ?: true,
                    )
                }
            }
            else -> null
        }

    private fun parsePermissionAsked(properties: JsonObject): OpenCodeEvent.PermissionAsked? {
        val id = properties.requiredString("id") ?: return null
        val sessionId = properties.requiredString("sessionID") ?: return null
        val permission = properties.requiredString("permission") ?: return null
        return OpenCodeEvent.PermissionAsked(
            PermissionRequest(
                id = id,
                sessionId = sessionId,
                permission = permission,
                patterns =
                    (properties["patterns"] as? JsonArray)
                        ?.mapNotNull { element -> (element as? JsonPrimitive)?.content }
                        .orEmpty(),
                metadata =
                    (properties["metadata"] as? JsonObject)
                        ?.entries
                        ?.associate { (key, value) -> key to value }
                        .orEmpty(),
            ),
        )
    }

    private fun parseQuestionAsked(
        envelope: JsonObject,
        properties: JsonObject,
    ): OpenCodeEvent.QuestionAsked? {
        val questions =
            (properties["questions"] as? JsonArray)
                ?.mapNotNull { element -> parseQuestionPrompt(element) }
                .orEmpty()
        if (questions.isEmpty()) return null
        val id = properties.requiredString("id") ?: return null
        val sessionId = properties.requiredString("sessionID") ?: return null
        return OpenCodeEvent.QuestionAsked(
            QuestionRequest(
                id = id,
                sessionId = sessionId,
                questions = questions,
                // Only `/global/event` carries the workspace, and answering needs it.
                directory = (envelope["directory"] as? JsonPrimitive)?.content,
            ),
        )
    }

    private fun parseQuestionReplied(properties: JsonObject): OpenCodeEvent.QuestionReplied? {
        val sessionId = properties.requiredString("sessionID") ?: return null
        val requestId = properties.requiredString("requestID") ?: properties.requiredString("id") ?: return null
        return OpenCodeEvent.QuestionReplied(
            sessionId = sessionId,
            requestId = requestId,
        )
    }

    private fun JsonObject.requiredObject(key: String): JsonObject? = this[key] as? JsonObject

    private fun JsonObject.requiredString(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    private fun parseQuestionOption(element: kotlinx.serialization.json.JsonElement): QuestionOption? =
        when {
            element is JsonPrimitive && element.isString -> QuestionOption(label = element.content)
            element is JsonObject -> {
                val option = element
                val label = (option["label"] as? JsonPrimitive)?.content
                label?.let {
                    QuestionOption(
                        label = it,
                        description = (option["description"] as? JsonPrimitive)?.content,
                    )
                }
            }
            else -> null
        }
}
