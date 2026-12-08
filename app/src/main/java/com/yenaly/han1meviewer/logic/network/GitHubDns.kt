package com.yenaly.han1meviewer.logic.network

import okhttp3.Dns
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * Resolves GitHub hosts with the system resolver first. The hard-coded addresses are only a
 * last resort for networks where the system resolver fails: they go *after* the real answers,
 * so a stale/blocked IP can never shadow a working one (and never costs a connect timeout
 * before the good addresses are tried).
 */
object GitHubDns : Dns {

    private val fallbacks: Map<String, List<String>> = mapOf(
        "api.github.com" to listOf("140.82.116.6", "20.205.243.168", "140.82.121.6"),
        "github.com" to listOf("20.205.243.166", "140.82.121.3", "140.82.116.4", "140.82.121.4"),
    )

    override fun lookup(hostname: String): List<InetAddress> {
        val fallback = fallbacks[hostname]?.map { InetAddress.getByName(it) }.orEmpty()
        val system = try {
            Dns.SYSTEM.lookup(hostname)
        } catch (e: UnknownHostException) {
            if (fallback.isEmpty()) throw e
            emptyList()
        }
        return (system + fallback).distinct().ifEmpty { throw UnknownHostException(hostname) }
    }
}
