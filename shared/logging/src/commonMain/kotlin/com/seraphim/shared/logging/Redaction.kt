package com.seraphim.shared.logging

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

const val MASK = "██"

private val sensitiveKeys = setOf(
    "pwd",
    "passcode",
    "otp",
    "verificationcode",
    "signature",
    "sessionid",
    "setcookie2",
)

fun isSensitiveField(name: String): Boolean {
    val key = name.lowercase().replace("-", "").replace("_", "")
    return key.endsWith("token") ||
            key.endsWith("password") ||
            key.endsWith("secret") ||
            key.endsWith("apikey") ||
            key.endsWith("authorization") ||
            key.endsWith("cookie") ||
            key in sensitiveKeys
}

private val credentials = Regex(
    """\b(authorization|proxy-authorization|cookie|set-cookie|x-api-key)\s*:\s*[^\r\n]*""",
    RegexOption.IGNORE_CASE,
)
private val pair = Regex(
    """\b([\w-]*(?:token|password|secret|api[_-]?key|cookie|authorization)|pwd|passcode|otp|verification[_-]?code|signature|session[_-]?id)["']?\s*[:=]\s*("[^"\\]*(?:\\.[^"\\]*)*"|'[^']*'|[^\s,;&}]+)""",
    RegexOption.IGNORE_CASE,
)

private val xmlValue = Regex("""<([\w:-]+)(?:\s[^>]*)?>([^<]*)</\1>""", RegexOption.IGNORE_CASE)

fun redactLogText(text: String): String {
    val safe = credentials.replace(text) { "${it.groupValues[1]}: $MASK" }
    val masked = if ('<' in safe) {
        xmlValue.replace(safe) {
            val tag = it.groupValues[1]
            if (isSensitiveField(tag.substringAfter(':'))) "<$tag>$MASK</$tag>" else it.value
        }
    } else {
        safe
    }
    return pair.replace(masked) { it.value.dropLast(it.groupValues[2].length) + MASK }
}

private fun JsonElement.masked(): JsonElement = when (this) {
    is JsonArray -> JsonArray(map { it.masked() })
    is JsonObject -> JsonObject(
        mapValues { (key, value) ->
            if (isSensitiveField(key)) JsonPrimitive(MASK) else value.masked()
        },
    )

    is JsonPrimitive -> this
}

fun redactJson(text: String): String = try {
    val original = Json.parseToJsonElement(text)
    val safe = original.masked()
    if (safe == original) text else safe.toString()
} catch (_: IllegalArgumentException) {
    redactLogText(text)
}
