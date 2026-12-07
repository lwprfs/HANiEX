package com.yenaly.han1meviewer.SitesHub.FapFolder.common

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.yenaly.han1meviewer.util.applicationContext

@Singleton
class FapFolderSecurePrefs @Inject constructor() {

    @Volatile
    private var encrypted: Boolean = false

    val instance: SharedPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        val enc = createEncryptedWithRetry()
        encrypted = enc != null
        enc ?: applicationContext.getSharedPreferences(
            FALLBACK_FILE_NAME,
            Context.MODE_PRIVATE,
        )
    }

    val isEncrypted: Boolean
        get() {
            instance
            return encrypted
        }

    private fun createEncryptedWithRetry(): SharedPreferences? {
        repeat(3) { attempt ->
            val created = runCatching {
                EncryptedSharedPreferences.create(
                    applicationContext,
                    FILE_NAME,
                    MasterKey.Builder(applicationContext)
                        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                        .build(),
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                )
            }.getOrNull()
            if (created != null) return created
            if (attempt < 2) {
                try {
                    Thread.sleep(150L * (attempt + 1))
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return null
                }
            }
        }
        return null
    }

    fun readFallback(key: String): String? = runCatching {
        applicationContext
            .getSharedPreferences(FALLBACK_FILE_NAME, Context.MODE_PRIVATE)
            .getString(key, null)
    }.getOrNull()

    companion object {
        private const val FILE_NAME = "fapfolder_secure"
        private const val FALLBACK_FILE_NAME = "fapfolder_secure_fallback"
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): FapFolderSecurePrefs = SiteObjectsEntryPoint.get(applicationContext).fapFolderSecurePrefs()
    }
}
