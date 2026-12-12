package com.yenaly.han1meviewer.logic.network

import coil3.annotation.ExperimentalCoilApi
import coil3.network.CacheStrategy
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.request.Options

@OptIn(ExperimentalCoilApi::class)
object NoFailureCacheStrategy : CacheStrategy {

    private const val HTTP_NOT_MODIFIED = 304

    override suspend fun read(
        cacheResponse: NetworkResponse,
        networkRequest: NetworkRequest,
        options: Options,
    ): CacheStrategy.ReadResult = if (isCachedHit(cacheResponse.code)) {
        CacheStrategy.ReadResult(cacheResponse)
    } else {
        CacheStrategy.ReadResult(networkRequest)
    }

    override suspend fun write(
        cacheResponse: NetworkResponse?,
        networkRequest: NetworkRequest,
        networkResponse: NetworkResponse,
        options: Options,
    ): CacheStrategy.WriteResult = when {
        networkResponse.code == HTTP_NOT_MODIFIED && cacheResponse != null ->
            CacheStrategy.WriteResult(mergeNotModified(cacheResponse, networkResponse))

        shouldPersist(networkResponse.code) -> CacheStrategy.WriteResult(networkResponse)

        else -> CacheStrategy.WriteResult.DISABLED
    }

    internal fun isCachedHit(code: Int): Boolean = code in 200 until 300

    internal fun shouldPersist(code: Int): Boolean = code in 200 until 300

    internal fun mergeNotModified(
        cacheResponse: NetworkResponse,
        networkResponse: NetworkResponse,
    ): NetworkResponse = networkResponse.copy(
        headers = cacheResponse.headers.newBuilder().apply {
            networkResponse.headers.asMap().forEach { (key, values) -> set(key, values) }
        }.build(),
        body = null,
    )
}
