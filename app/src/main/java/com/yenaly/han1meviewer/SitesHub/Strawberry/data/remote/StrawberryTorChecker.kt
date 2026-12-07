package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.util.Log
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class StrawberryTorStatus(
    val connected: Boolean,
    val isTorExit: Boolean,
    val ip: String?,
    val message: String,
    val failure: TorFailure? = null,
)

enum class TorFailure {
    NetworkUnreachable,
    Timeout,
    NonTorExit,
    Unknown,
}

@Singleton
class StrawberryTorChecker @Inject constructor(
    @ApplicationContext private val context: Context,
) {


    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .dns(HDns())
        .proxySelector(HProxySelector())
        .build()

    suspend fun check(): StrawberryTorStatus = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(CHECK_URL)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext StrawberryTorStatus(
                        connected = false,
                        isTorExit = false,
                        ip = null,
                        message = context.getString(R.string.strawberry_check_torproject_org_returned_http, response.code),
                        failure = TorFailure.NetworkUnreachable,
                    )
                }
                val body = response.body.string()
                Log.d(TAG, "check.torproject.org response length=${body.length}")
                val ip = Regex(""""IP"\s*:\s*"([^"]+)"""").find(body)?.groupValues?.getOrNull(1)
                val isTor = Regex(""""IsTor"\s*:\s*(true|false)""", RegexOption.IGNORE_CASE)
                    .find(body)?.groupValues?.getOrNull(1)?.equals("true", ignoreCase = true) == true
                if (!isTor) {
                    StrawberryTorStatus(
                        connected = true,
                        isTorExit = false,
                        ip = ip,
                        message = context.getString(R.string.strawberry_not_routed_through_tor, ip ?: "unknown IP"),
                        failure = TorFailure.NonTorExit,
                    )
                } else {
                    StrawberryTorStatus(
                        connected = true,
                        isTorExit = true,
                        ip = ip,
                        message = context.getString(R.string.strawberry_connected_through_tor, ip?.let { " ($it)" } ?: ""),
                    )
                }
            }
        } catch (e: SocketTimeoutException) {
            Log.e(TAG, "Tor check timeout", e)
            StrawberryTorStatus(
                connected = false,
                isTorExit = false,
                ip = null,
                message = context.getString(R.string.strawberry_tor_timeout),
                failure = TorFailure.Timeout,
            )
        } catch (e: UnknownHostException) {
            Log.e(TAG, "Tor check DNS failure", e)
            StrawberryTorStatus(
                connected = false,
                isTorExit = false,
                ip = null,
                message = context.getString(R.string.strawberry_tor_dns_failed),
                failure = TorFailure.NetworkUnreachable,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Tor check failed", e)
            StrawberryTorStatus(
                connected = false,
                isTorExit = false,
                ip = null,
                message = context.getString(R.string.strawberry_tor_check_failed, e.message ?: e.javaClass.simpleName),
                failure = TorFailure.Unknown,
            )
        }
    }

    companion object {
        private const val TAG = "StrawberryTorChecker"
        private const val CHECK_URL = "https://check.torproject.org/api/ip"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryTorChecker = SiteObjectsEntryPoint.get(applicationContext).strawberryTorChecker()
    }
}
