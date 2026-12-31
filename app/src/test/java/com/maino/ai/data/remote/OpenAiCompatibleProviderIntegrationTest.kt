package com.maino.ai.data.remote

import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class OpenAiCompatibleProviderIntegrationTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun sendsAuthenticatedRequestAndParsesCompletion() {
        val responseBody =
            """
            {
              "id": "chat-1",
              "model": "test-model",
              "choices": [
                {
                  "index": 0,
                  "message": {
                    "role": "assistant",
                    "content": "Hello"
                  },
                  "finish_reason": "stop"
                }
              ]
            }
            """.trimIndent()
        server.enqueue(MockResponse().setBody(responseBody))

        val result = provider().complete(listOf(userMessage()))

        assertTrue(result is ProviderResult.Success)
        val response = (result as ProviderResult.Success).response
        val content =
            response.choices
                .first()
                .message
                ?.content
        assertEquals("Hello", content)
        assertEquals("test-model", response.model)
        val request = server.takeRequest()
        assertEquals("Bearer test-secret", request.getHeader("Authorization"))
        assertEquals("POST", request.method)
        assertEquals("/v1/chat/completions", request.path)
        val requestBody = request.body.readUtf8()
        assertTrue(requestBody.contains("\"model\":\"test-model\""))
    }

    @Test
    fun classifiesUnauthorizedAndForbiddenResponses() {
        listOf(
            401 to ProviderFailureKind.UNAUTHORIZED,
            403 to ProviderFailureKind.FORBIDDEN,
        ).forEach { (status, expected) ->
            server.enqueue(MockResponse().setResponseCode(status).setBody("{}"))
            val result = provider().complete(listOf(userMessage()))
            val error = (result as ProviderResult.Failure).error
            assertEquals(expected, error.kind)
            assertEquals(status, error.httpStatus)
        }
    }

    @Test
    fun classifiesRateLimitWithoutRetryingNonIdempotentGeneration() {
        server.enqueue(MockResponse().setResponseCode(429).setBody("{}"))

        val result =
            provider(maxRetries = 3)
                .complete(listOf(userMessage()))

        val error = (result as ProviderResult.Failure).error
        assertEquals(ProviderFailureKind.RATE_LIMITED, error.kind)
        assertTrue(error.retryable)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun retriesTransientServerFailureOnlyWithIdempotencyKey() {
        server.enqueue(MockResponse().setResponseCode(503).setBody("{}"))
        server.enqueue(
            MockResponse().setBody(
                """{"choices":[{"message":{"role":"assistant","content":"Recovered"}}]}""",
            ),
        )

        val result =
            provider(maxRetries = 1, retryDelayMillis = 0)
                .complete(listOf(userMessage()), idempotencyKey = "request-123")

        assertTrue(result is ProviderResult.Success)
        assertEquals(2, server.requestCount)
        assertEquals("request-123", server.takeRequest().getHeader("Idempotency-Key"))
        assertEquals("request-123", server.takeRequest().getHeader("Idempotency-Key"))
    }

    @Test
    fun classifiesPersistentServerFailure() {
        server.enqueue(MockResponse().setResponseCode(502).setBody("{}"))

        val result = provider().complete(listOf(userMessage()))

        val error = (result as ProviderResult.Failure).error
        assertEquals(ProviderFailureKind.SERVER, error.kind)
        assertEquals(502, error.httpStatus)
        assertTrue(error.retryable)
    }

    @Test
    fun rejectsMalformedSuccessfulResponse() {
        server.enqueue(MockResponse().setBody("{not-json"))

        val result = provider().complete(listOf(userMessage()))

        assertEquals(
            ProviderFailureKind.MALFORMED_RESPONSE,
            (result as ProviderResult.Failure).error.kind,
        )
    }

    @Test
    fun classifiesReadTimeout() {
        server.enqueue(
            MockResponse()
                .setBody("""{"choices":[{"message":{"role":"assistant","content":"Late"}}]}""")
                .setBodyDelay(250, TimeUnit.MILLISECONDS),
        )
        val timeoutClientBuilder = OkHttpClient.Builder()
        timeoutClientBuilder.readTimeout(50, TimeUnit.MILLISECONDS)
        val timeoutClient = timeoutClientBuilder.build()

        val result =
            provider(client = timeoutClient)
                .complete(listOf(userMessage()))

        assertEquals(ProviderFailureKind.TIMEOUT, (result as ProviderResult.Failure).error.kind)
    }

    @Test
    fun rejectsCredentialTransmissionToNonTlsRemoteEndpoint() {
        val remoteHttpEndpointBuilder = server.url("/v1/").newBuilder()
        remoteHttpEndpointBuilder.host("example.com")
        val remoteHttpEndpoint = remoteHttpEndpointBuilder.build()

        val result =
            provider(endpoint = remoteHttpEndpoint)
                .complete(listOf(userMessage()))

        assertEquals(
            ProviderFailureKind.INVALID_CONFIGURATION,
            (result as ProviderResult.Failure).error.kind,
        )
        assertEquals(0, server.requestCount)
    }

    @Test
    fun doesNotExposeApiKeyInFailureMessage() {
        server.enqueue(MockResponse().setResponseCode(401).setBody("secret test-secret"))

        val result = provider().complete(listOf(userMessage()))

        val error = (result as ProviderResult.Failure).error
        assertNotNull(error.message)
        assertFalse(error.message.contains("test-secret"))
    }

    @Test
    fun retriesRateLimitOnlyWhenRequestIsIdempotent() {
        server.enqueue(MockResponse().setResponseCode(429).setBody("{}"))
        server.enqueue(
            MockResponse().setBody(
                """{"choices":[{"message":{"role":"assistant","content":"After rate limit"}}]}""",
            ),
        )

        val result =
            provider(maxRetries = 1, retryDelayMillis = 0)
                .complete(listOf(userMessage()), idempotencyKey = "rate-limit-request")

        assertTrue(result is ProviderResult.Success)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun classifiesConnectionFailure() {
        server.enqueue(
            MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START),
        )

        val result = provider().complete(listOf(userMessage()))

        assertEquals(ProviderFailureKind.NETWORK, (result as ProviderResult.Failure).error.kind)
    }

    @Test
    fun rejectsMissingProviderConfigurationWithoutNetworkAccess() {
        val invalid =
            OpenAiCompatibleProvider(
                endpoint = server.url("/v1/"),
                apiKey = "",
                model = "test-model",
            )

        val result = invalid.complete(listOf(userMessage()))

        assertEquals(
            ProviderFailureKind.INVALID_CONFIGURATION,
            (result as ProviderResult.Failure).error.kind,
        )
        assertEquals(0, server.requestCount)
    }

    @Test
    fun doesNotFollowRedirectsThatCouldLeakCredentials() {
        server.enqueue(
            MockResponse()
                .setResponseCode(302)
                .addHeader("Location", "https://example.com/"),
        )

        val result = provider().complete(listOf(userMessage()))

        assertEquals(
            ProviderFailureKind.CLIENT,
            (result as ProviderResult.Failure).error.kind,
        )
        assertEquals(1, server.requestCount)
    }

    private fun provider(
        endpoint: HttpUrl = server.url("/v1/"),
        client: OkHttpClient = OpenAiCompatibleProvider.defaultClient(),
        maxRetries: Int = 0,
        retryDelayMillis: Long = 0,
    ) = OpenAiCompatibleProvider(
        endpoint = endpoint,
        apiKey = "test-secret",
        model = "test-model",
        client = client,
        maxRetries = maxRetries,
        retryDelayMillis = retryDelayMillis,
    )

    private fun userMessage() = ChatMessage(role = "user", content = "Hello")
}
