package com.music.bitchord.data

import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageResult

/** Audiomix: asks for the official cover first, and keeps the video's picture if that fails. */
class OfficialCoverInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val url = request.data as? String ?: return chain.proceed()
        val official = OfficialArt.forFrame(url) ?: return chain.proceed()
        val result = chain.withRequest(request.newBuilder().data(official).build()).proceed()
        return if (result is ErrorResult) chain.proceed() else result
    }
}
