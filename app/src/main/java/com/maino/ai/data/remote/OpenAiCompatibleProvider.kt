package com.maino.ai.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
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
    @SerialName("finish_reason") val finishReason: String? = null,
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
    val cause: Throwable? = null,
)

sealed interface ProviderResult {
    data class Success(
        val response: ChatCompletionResponse,
    ) : ProviderResult

    data class Failure(
        val error: ProviderFailure,
    ) : ProviderResult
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
    private val maxRetries: Int = DEFAULT_MAX_RETRIES,
    private val retryDelayMillis: Long = DEFAULT_RETRY_DELAY_MS,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    init {
        require(maxRetries >= MIN_RETRIES) { "maxRetries must not be negative" }
        require(retryDelayMillis in MIN_RETRY_DELAY_MS..MAX_RETRY_DELAY_MS) {
            "retryDelayMillis must be between 0 and 2000 ms"
        }
    }

    fun complete(
        messages: List<ChatMessage>,
        idempotencyKey: String? = null,
    ): ProviderResult =
        when (val validation = validateRequest(messages)) {
            null ->
                when (val request = createRequest(messages, idempotencyKey)) {
                    is RequestCreation.Ready -> executeWithRetry(request.value, idempotencyKey)
                    is RequestCreation.Invalid -> ProviderResult.Failure(request.failure)
                }
            else -> ProviderResult.Failure(validation)
        }

    private fun validateRequest(messages: List<ChatMessage>): ProviderFailure? =
        when {
            apiKey.isBlank() || model.isBlank() || messages.isEmpty() ->
                ProviderFailure(
                    kind = ProviderFailureKind.INVALID_CONFIGURATION,
                    message = "Provider credentials, model and messages are required.",
                )
            !endpoint.isSecureForCredentials() ->
                ProviderFailure(
                    kind = ProviderFailureKind.INVALID_CONFIGURATION,
                    message = "HTTPS is required except for loopback test endpoints.",
                )
            else -> null
        }

    private fun createRequest(
        messages: List<ChatMessage>,
        idempotencyKey: String?,
    ): RequestCreation {
        val requestBody =
            try {
                json
                    .encodeToString(ChatCompletionRequest(model, messages))
                    .toRequestBody(JSON_MEDIA_TYPE)
            } catch (serialization: SerializationException) {
                return RequestCreation.Invalid(
                    ProviderFailure(
                        kind = ProviderFailureKind.INVALID_CONFIGURATION,
                        message = "Request could not be serialized.",
                        cause = serialization,
                    ),
                )
            }
        val url =
            endpoint
                .newBuilder()
                .addPathSegments("chat/completions")
                .build()
        val request =
            Request
                .Builder()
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
        return RequestCreation.Ready(request)
    }

    private fun executeWithRetry(
        request: Request,
        idempotencyKey: String?,
    ): ProviderResult {
        var attempt = MIN_RETRIES
        while (true) {
            val result = executeOnce(request)
            val error = (result as? ProviderResult.Failure)?.error
            val canRetry =
                error?.retryable == true &&
                    !idempotencyKey.isNullOrBlank() &&
                    attempt < maxRetries
            if (!canRetry) return result

            attempt += FIRST_RETRY_ATTEMPT
            val exponent = (attempt - FIRST_RETRY_ATTEMPT).coerceAtMost(MAX_BACKOFF_EXPONENT)
            val delay = retryDelayMillis * (BACKOFF_BASE shl exponent)
            val boundedDelay = delay.coerceAtMost(MAX_RETRY_DELAY_MS)
            if (boundedDelay > MIN_RETRY_DELAY_MS) {
                val interruption = waitBeforeRetry(boundedDelay)
                if (interruption != null) {
                    return failure(
                        ProviderFailureKind.NETWORK,
                        message = "Provider retry was interrupted.",
                        cause = interruption,
                    )
                }
            }
        }
    }

    private fun executeOnce(request: Request): ProviderResult =
        try {
            client.newCall(request).execute().use(::parseResponse)
        } catch (timeout: SocketTimeoutException) {
            failure(
                ProviderFailureKind.TIMEOUT,
                retryable = true,
                message = "Provider request timed out.",
                cause = timeout,
            )
        } catch (network: IOException) {
            failure(
                ProviderFailureKind.NETWORK,
                retryable = true,
                message = "Provider network request failed.",
                cause = network,
            )
        }

    private fun parseResponse(response: Response): ProviderResult {
        val body = response.body?.string().orEmpty()
        return if (response.isSuccessful) {
            parseSuccessfulResponse(body)
        } else {
            classifyHttpFailure(response.code)
        }
    }

    private fun parseSuccessfulResponse(body: String): ProviderResult =
        try {
            val parsed = json.decodeFromString<ChatCompletionResponse>(body)
            if (parsed.choices.isEmpty()) {
                failure(
                    ProviderFailureKind.MALFORMED_RESPONSE,
                    message = "Provider response contained no choices.",
                )
            } else {
                ProviderResult.Success(parsed)
            }
        } catch (serialization: SerializationException) {
            failure(
                ProviderFailureKind.MALFORMED_RESPONSE,
                message = "Provider response was not valid chat-completions JSON.",
                cause = serialization,
            )
        }

    private fun classifyHttpFailure(status: Int): ProviderResult {
        val kind =
            when (status) {
                HTTP_UNAUTHORIZED -> ProviderFailureKind.UNAUTHORIZED
                HTTP_FORBIDDEN -> ProviderFailureKind.FORBIDDEN
                HTTP_TOO_MANY_REQUESTS -> ProviderFailureKind.RATE_LIMITED
                in HTTP_SERVER_ERROR_RANGE -> ProviderFailureKind.SERVER
                else -> ProviderFailureKind.CLIENT
            }
        return ProviderResult.Failure(
            ProviderFailure(
                kind = kind,
                httpStatus = status,
                retryable = kind == ProviderFailureKind.RATE_LIMITED || kind == ProviderFailureKind.SERVER,
                message = "Provider returned HTTP $status.",
            ),
        )
    }

    private fun waitBeforeRetry(delayMillis: Long): InterruptedException? =
        try {
            Thread.sleep(delayMillis)
            null
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            interrupted
        }

    private fun HttpUrl.isSecureForCredentials(): Boolean =
        isHttps || host == LOCALHOST || host == IPV4_LOOPBACK || host == IPV6_LOOPBACK

    private fun failure(
        kind: ProviderFailureKind,
        httpStatus: Int? = null,
        retryable: Boolean = false,
        message: String,
        cause: Throwable? = null,
    ) = ProviderResult.Failure(ProviderFailure(kind, httpStatus, retryable, message, cause))

    private sealed interface RequestCreation {
        data class Ready(
            val value: Request,
        ) : RequestCreation

        data class Invalid(
            val failure: ProviderFailure,
        ) : RequestCreation
    }

    companion object {
        private const val DEFAULT_MAX_RETRIES = 0
        private const val MIN_RETRIES = 0
        private const val DEFAULT_RETRY_DELAY_MS = 250L
        private const val MIN_RETRY_DELAY_MS = 0L
        private const val MAX_RETRY_DELAY_MS = 2_000L
        private const val FIRST_RETRY_ATTEMPT = 1
        private const val MAX_BACKOFF_EXPONENT = 10
        private const val BACKOFF_BASE = 1L
        private const val CONNECT_TIMEOUT_SECONDS = 15L
        private const val READ_TIMEOUT_SECONDS = 60L
        private const val WRITE_TIMEOUT_SECONDS = 30L
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_FORBIDDEN = 403
        private const val HTTP_TOO_MANY_REQUESTS = 429
        private const val HTTP_SERVER_ERROR_START = 500
        private const val HTTP_SERVER_ERROR_END = 599
        private const val LOCALHOST = "localhost"
        private const val IPV4_LOOPBACK = "127.0.0.1"
        private const val IPV6_LOOPBACK = "::1"
        private val HTTP_SERVER_ERROR_RANGE = HTTP_SERVER_ERROR_START..HTTP_SERVER_ERROR_END
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient =
            OkHttpClient
                .Builder()
                .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .retryOnConnectionFailure(false)
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
    }
}
