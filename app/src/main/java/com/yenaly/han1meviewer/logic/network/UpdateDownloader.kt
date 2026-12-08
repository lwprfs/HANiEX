package com.yenaly.han1meviewer.logic.network

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.HanimeNetwork
import com.yenaly.han1meviewer.logic.exception.HUpdaterException
import com.yenaly.han1meviewer.util.copyTo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Downloads update packages (release APKs, CI artifact zips, delta zips) as fast as the network
 * allows.
 *
 * GitHub answers these URLs with a redirect to a pre-signed CDN URL. We follow that redirect once,
 * then fetch the file as several 2 MiB `Range` segments over [CONNECTIONS] parallel HTTP/1.1
 * connections (a single connection is what made updates crawl on throttled networks). Anything
 * unexpected - no Range support, a small file, a non-redirected URL, a failure that survives the
 * per-segment retries - silently falls back to the plain single-stream download.
 */
object UpdateDownloader {

    private const val TAG = "UpdateDownloader"

    private const val CONNECTIONS = 4
    private const val SEGMENT_BYTES = 2L * 1024 * 1024
    private const val MIN_PARALLEL_BYTES = 4L * 1024 * 1024
    private const val MAX_ATTEMPTS = 3
    private const val READ_BUFFER = 128 * 1024
    private const val PROGRESS_INTERVAL_MS = 250L

    private class Plan(val url: String, val total: Long)

    private class HttpStatusException(val code: Int) : IOException("HTTP $code")

    /** [progress] receives `(percent, totalBytes, downloadedBytes)`, like [copyTo]. */
    suspend fun download(
        url: String,
        dest: File,
        progress: (suspend (Int, Long, Long) -> Unit)? = null,
    ) {
        dest.delete()
        val plan = try {
            resolve(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "resolve failed, using single stream: ${e.message}")
            null
        }
        if (plan != null) {
            val startedAt = System.currentTimeMillis()
            try {
                parallel(url, plan, dest, progress)
                val ms = (System.currentTimeMillis() - startedAt).coerceAtLeast(1)
                Log.i(TAG, "parallel download done: ${plan.total} B in $ms ms (${plan.total * 1000 / ms} B/s)")
                return
            } catch (e: CancellationException) {
                dest.delete()
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "parallel download failed, using single stream: ${e.message}", e)
                dest.delete()
            }
        }
        single(url, dest, progress)
    }

    /**
     * Follows the redirect with a 1-byte ranged request. Returns null when parallel download is not
     * possible (no Range support, small file, or the URL did not redirect to a signed CDN URL).
     */
    private suspend fun resolve(url: String): Plan? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).header("Range", "bytes=0-0").build()
        ServiceCreator.githubClient.newCall(request).execute().use { resp ->
            if (resp.code != 206) return@use null
            val finalUrl = resp.request.url
            // Not redirected: the URL still needs our GitHub token, which only the API client adds.
            if (finalUrl.host == request.url.host) return@use null
            val total = resp.header("Content-Range")
                ?.substringAfter('/', "")
                ?.toLongOrNull()
                ?: return@use null
            if (total < MIN_PARALLEL_BYTES) return@use null
            Plan(finalUrl.toString(), total)
        }
    }

    private suspend fun parallel(
        originalUrl: String,
        plan: Plan,
        dest: File,
        progress: (suspend (Int, Long, Long) -> Unit)?,
    ) = withContext(Dispatchers.IO) {
        val total = plan.total
        val queue = ConcurrentLinkedQueue<LongArray>()
        var start = 0L
        while (start < total) {
            val end = minOf(start + SEGMENT_BYTES, total) - 1
            queue.add(longArrayOf(start, end))
            start = end + 1
        }
        val workerCount = minOf(CONNECTIONS, queue.size)
        val done = AtomicLong(0)
        val urlRef = AtomicReference(plan.url)
        val active: MutableSet<Call> = ConcurrentHashMap.newKeySet()

        RandomAccessFile(dest, "rw").use { raf ->
            raf.setLength(total)
            val channel = raf.channel
            coroutineScope {
                // A worker blocked in a socket read does not notice coroutine cancellation by
                // itself; cancelling its Call makes the read fail immediately.
                val watcher = launch {
                    try {
                        awaitCancellation()
                    } finally {
                        active.forEach { it.cancel() }
                    }
                }
                val ticker = launch {
                    var last = -1L
                    while (true) {
                        delay(PROGRESS_INTERVAL_MS)
                        val d = done.get()
                        if (d != last) {
                            last = d
                            progress?.invoke(percent(d, total), total, d)
                        }
                    }
                }
                val workers = List(workerCount) {
                    async {
                        while (true) {
                            val seg = queue.poll() ?: break
                            fetchSegment(seg[0], seg[1], originalUrl, urlRef, channel, done, active)
                        }
                    }
                }
                workers.awaitAll()
                ticker.cancel()
                watcher.cancel()
            }
        }
        if (dest.length() != total) {
            throw IOException("Downloaded ${dest.length()} B, expected $total B")
        }
        progress?.invoke(100, total, total)
    }

    private suspend fun fetchSegment(
        start: Long,
        end: Long,
        originalUrl: String,
        urlRef: AtomicReference<String>,
        channel: FileChannel,
        done: AtomicLong,
        active: MutableSet<Call>,
    ) {
        var attempt = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            var written = 0L
            val url = urlRef.get()
            val call = ServiceCreator.updateDownloadClient.newCall(
                Request.Builder().url(url).header("Range", "bytes=$start-$end").build()
            )
            active.add(call)
            try {
                call.execute().use { resp ->
                    if (resp.code != 206) throw HttpStatusException(resp.code)
                    val input = resp.body.byteStream()
                    val buffer = ByteArray(READ_BUFFER)
                    var pos = start
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        val len = minOf(n.toLong(), end - pos + 1).toInt()
                        if (len <= 0) break
                        writeFully(channel, ByteBuffer.wrap(buffer, 0, len), pos)
                        pos += len
                        written += len
                        done.addAndGet(len.toLong())
                    }
                    if (pos != end + 1) throw IOException("Segment $start-$end ended early at $pos")
                }
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                // This segment is fetched again from its start, so un-count what it contributed.
                done.addAndGet(-written)
                // A cancelled Call surfaces as an IOException; turn it back into cancellation.
                currentCoroutineContext().ensureActive()
                attempt++
                if (attempt >= MAX_ATTEMPTS) throw e
                Log.w(TAG, "segment $start-$end failed (attempt $attempt): ${e.message}")
                if (e is HttpStatusException && (e.code == 401 || e.code == 403 || e.code == 410)) {
                    // The signed URL probably expired: resolve a fresh one.
                    val fresh = try {
                        resolve(originalUrl)
                    } catch (c: CancellationException) {
                        throw c
                    } catch (ignored: Exception) {
                        null
                    }
                    if (fresh != null) urlRef.compareAndSet(url, fresh.url)
                }
                delay(400L * attempt)
            } finally {
                active.remove(call)
            }
        }
    }

    private fun writeFully(channel: FileChannel, buffer: ByteBuffer, position: Long) {
        var pos = position
        while (buffer.hasRemaining()) {
            pos += channel.write(buffer, pos)
        }
    }

    private fun percent(done: Long, total: Long): Int =
        if (total <= 0) 0 else (done * 100 / total).toInt().coerceIn(0, 100)

    private suspend fun single(
        url: String,
        dest: File,
        progress: (suspend (Int, Long, Long) -> Unit)?,
    ) {
        val response = try {
            HanimeNetwork.githubService.request(url)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            throw HUpdaterException.Download(
                message = "请求下载地址失败：${e.message ?: e::class.java.simpleName}",
                cause = e,
                reason = HUpdaterException.Download.Reason.NETWORK,
            )
        }
        val body = response.orThrowDownload(url)
        dest.outputStream().use { out ->
            body.use {
                it.byteStream().copyTo(out, it.contentLength(), progress = progress)
            }
        }
    }
}
