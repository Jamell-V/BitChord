package com.music.bitchord.ui.player

import java.util.concurrent.atomic.AtomicInteger
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * Asks YouTube's video server for a picture the way Prism Music does (github.com/Yigder/Prism,
 * GPL-3.0-or-later, YouTubeStreamInterceptor): a small POST with the wanted bytes in the address,
 * not a GET with a Range header. The answer is given back to the player as an ordinary ranged one.
 */
internal object VideoServerCalls : Interceptor {
    private val number = AtomicInteger(0)
    private val range = Regex("bytes=(\\d+)-(\\d*)")

    override fun intercept(chain: Interceptor.Chain): Response {
        val asked = chain.request()
        val url = asked.url
        if (!url.host.endsWith("googlevideo.com") || !url.encodedPath.startsWith("/videoplayback")) return chain.proceed(asked)

        val match = asked.header("Range")?.let { range.find(it) }
        val start = match?.groupValues?.get(1)?.toLong() ?: 0L
        val end = match?.groupValues?.get(2)?.toLongOrNull()
        val whole = url.queryParameter("clen")?.toLongOrNull()
        // Past the end the server answers 400; the player understands 416.
        if (match != null && whole != null && start >= whole) {
            return Response.Builder().request(asked).protocol(okhttp3.Protocol.HTTP_1_1).code(416).message("Range Not Satisfiable")
                .header("Content-Range", "bytes */$whole").body(ByteArray(0).toResponseBody(null)).build()
        }
        val part = match != null && !(start == 0L && end == null)
        val address = url.newBuilder().setQueryParameter("rn", number.incrementAndGet().toString())
        if (part) address.setQueryParameter("range", "$start-${end ?: ""}")
        val post = asked.newBuilder()
            .url(address.build())
            .removeHeader("Range")
            .header("Accept-Encoding", "identity")
            .post(byteArrayOf(0x78, 0).toRequestBody("application/octet-stream".toMediaTypeOrNull()))
        if (url.queryParameter("c").orEmpty().startsWith("WEB")) {
            post.header("Origin", "https://www.youtube.com").header("Referer", "https://www.youtube.com/")
        }
        val answer = chain.proceed(post.build())
        if (!part || answer.code != 200) return answer
        // A part that came as "all of it" would be skipped into by the player: call it the part it is.
        val length = answer.body?.contentLength()?.takeIf { it >= 0 }
        return answer.newBuilder().code(206).message("Partial Content").apply {
            if (length != null) header("Content-Range", "bytes $start-${start + length - 1}/${whole ?: "*"}")
        }.build()
    }
}
