package io.tl.mynhentai.data.api

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Reacts to CDN / API throttling by honouring `Retry-After` and retrying a couple of times.
 *
 * nhentai asks clients to treat `429` as a backoff signal. Very long bans are not waited out
 * inside the process: the response is returned immediately and the caller surfaces the error.
 */
class RateLimitInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var response = chain.proceed(request)
        var attempt = 0
        while (response.code == 429 && attempt < MAX_RETRIES) {
            val waitMs = retryAfterMillis(response) ?: (BASE_DELAY_MS shl attempt)
            if (waitMs > MAX_WAIT_MS) return response
            response.close()
            try {
                Thread.sleep(waitMs)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return chain.proceed(request)
            }
            attempt++
            response = chain.proceed(request)
        }
        return response
    }

    private fun retryAfterMillis(response: Response): Long? {
        val raw = response.header("Retry-After") ?: return null
        raw.trim().toLongOrNull()?.let { seconds ->
            return (seconds * 1000L).coerceAtLeast(0L)
        }
        return runCatching {
            ZonedDateTime.parse(raw.trim(), DateTimeFormatter.RFC_1123_DATE_TIME)
                .toInstant()
                .toEpochMilli() - System.currentTimeMillis()
        }.getOrNull()?.coerceAtLeast(0L)
    }

    private companion object {
        const val MAX_RETRIES = 2
        const val BASE_DELAY_MS = 1_500L
        const val MAX_WAIT_MS = 6_000L
    }
}
