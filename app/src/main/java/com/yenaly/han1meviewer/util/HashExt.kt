package com.yenaly.han1meviewer.util

import java.security.MessageDigest

fun ByteArray.sha256(): String =
    MessageDigest.getInstance("SHA-256").digest(this)
        .joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

fun String.sha256(): String = toByteArray().sha256()

fun String.shortHash(): String = sha256().take(8)
