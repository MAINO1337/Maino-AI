package com.maino.ai.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

@Serializable
data class ChatMessage(
    val role: String,
    val content: String,
)

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val stream: Boolean = false,
)

@Serializable
data class ChatCompletionResponse(
    val id: String? = null,
    val model: String? = null,
    val choices: List<ChatCompletionChoice> = emptyList(),
)

@Serializable
data class ChatCompletionChoice(
    val index: Int? = null,
    val message: ChatMessage? = null,
    val finish_reason: String? = null,
)

enum class ProviderFailureKind {
    INVALID_CONFIGURATION,
    UNAUTHORIZED,
    FORBIDDEN,
    RATE_LIMITED,
    SERVER,
    CLIENT,
    TIMEOUT,
    NETWORK,
    MALFORMED_RESPONSE,
}

data class ProviderFailure(
    val kind: ProviderFailureKind,
    val httpStatus: Int? = null,
    val retryable: Boolean = false,
    val message: String,
)

sealed interface ProviderResult {
    data class Success(val response: ChatCompletionResponse) : ProviderResult

    data class Failure(val error: ProviderFailure) : ProviderResult
}

/**
 * OpenAI-compatible non-streaming chat-completions transport.
 *
 * Call from a background dispatcher/thread. API credentials are request-scoped,
 * never logged or persisted by this adapter. Automatic retries are restricted to
 * requests carrying an idempotency key to avoid duplicate paid generations.
 */
class OpenAiCompatibleProvider(
    private val endpoint: HttpUrl,
    private val apiKey: String,
    private val model: String,
    private val client: OkHttpClient = defaultClient(),
    private val maxRetries: Int = 0,
    private val retryDelayMillis: Long = 250L,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    init {
        require(maxRetries >= 0) { "maxRetries must not be negative" }
        require(retryDelayMillis in 0..2_000) { "retryDelayMillis must be between 0 and 2000 ms" }
    }

    fun complete(
        messages: List<ChatMessage>,
        idempotencyKey: String? = null,
    ): ProviderResult {
        if (apiKey.isBlank() || model.isBlank() || messages.isEmpty()) {
            return failure(
                ProviderFailureKind.INVALID_CONFIGURATION,
                message = "Provider credentials, model and messages are required.",
            )
        }
        if (!endpoint.isSecureForCredentials()) {
            return failure(
                ProviderFailureKind.INVALID_CONFIGURATION,
                message = "HTTPS is required except for loopback test endpoints.",
            )
        }

        val requestBody =
            runCatching {
                json.encodeToString(ChatCompletionRequest(model, messages))
                    .toRequestBody(JSON_MEDIA_TYPE)
            }.getOrElse {
                return failure(
                    ProviderFailureKind.INVALID_CONFIGURATION,
                    message = "Request could not be serialized.",
                )
            }
        val url = endpoint.newBuilder().addPathSegments("chat/completions").build()
        val request =
            Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $apiKey")
                .header("Accept", "application/json")
                .apply {
                    idempotencyKey?.takeIf(String::isNotBlank)?.let {
                        header("Idempotency-Key", it)
                    }
                }
                .post(requestBody)
                .build()

        var attempt = 0
        while (true) {
            val result =
                try {
                    client.newCall(request).execute().use { response ->
                        val body = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            val kind =
                                when (response.code) {
                                    401 -> ProviderFailureKind.UNAUTHORIZED
                                    403 -> ProviderFailureKind.FORBIDDEN
                                    429 -> ProviderFailureKind.RATE_LIMITED
                                    in 500..599 -> ProviderFailureKind.SERVER
                                    else -> ProviderFailureKind.CLIENT
                                }
                            ProviderResult.Failure(
                                ProviderFailure(
                                    kind = kind,
                                    httpStatus = response.code,
                                    retryable = kind == ProviderFailureKind.RATE_LIMITED ||
                                        kind == ProviderFailureKind.SERVER,
                                    message = "Provider returned HTTP ${response.code}.",
                                ),
                            )
                        } else {
                            runCatching {
                                json.decodeFromString<ChatCompletionResponse>(body)
                            }.fold(
                                onSuccess = { parsed ->
                                    if (parsed.choices.isEmpty()) {
                                        failure(
                                            ProviderFailureKind.MALFORMED_RESPONSE,
                                            message = "Provider response contained no choices.",
                                        )
                                    } else {
                                        ProviderResult.Success(parsed)
                                    }
                                },
                                onFailure = {
                                    failure(
                                        ProviderFailureKind.MALFORMED_RESPONSE,
                                        message = "Provider response was not valid chat-completions JSON.",
                                    )
                                },
                            )
                        }
                    }
                } catch (timeout: SocketTimeoutException) {
                    failure(
                        ProviderFailureKind.TIMEOUT,
                        retryable = true,
                        message = "Provider request timed out.",
                    )
                } catch (network: IOException) {
                    failure(
                        ProviderFailureKind.NETWORK,
                        retryable = true,
                        message = "Provider network request failed.",
                    )
                }

            val retryable = (result as? ProviderResult.Failure)?.error?.retryable == true
            if (!retryable || idempotencyKey.isNullOrBlank() || attempt >= maxRetries) {
                return result
            }
            attempt += 1
            val delay = (retryDelayMillis * (1L shl (attempt - 1).coerceAtMost(10))).coerceAtMost(2_000L)
            if (delay > 0) {
                try {
                    Thread.sleep(delay)
                } catch (interrupted: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return failure(
                        ProviderFailureKind.NETWORK,
                        message = "Provider retry was interrupted.",
                    )
                }
            }
        }
    }

    private fun HttpUrl.isSecureForCredentials(): Boolean =
        isHttps || host == "localhost" || host == "127.0.0.1" || host == "::1"

    private fun failure(
        kind: ProviderFailureKind,
        httpStatus: Int? = null,
        retryable: Boolean = false,
        message: String,
    ) = ProviderResult.Failure(ProviderFailure(kind, httpStatus, retryable, message))

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(false)
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
    }
}
