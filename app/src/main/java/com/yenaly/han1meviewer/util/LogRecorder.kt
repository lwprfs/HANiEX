package com.yenaly.han1meviewer.util

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import android.os.Process
import android.util.Log
import androidx.core.content.edit
import com.yenaly.han1meviewer.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

@Singleton
class LogRecorder @Inject constructor() {

    private val SECRET_HEADER =
        Regex("""(?i)\b(set-cookie|cookie|authorization|x-app-token)(["']?\s*[:=]\s*).+""")
    private val SECRET_PARAM =
        Regex("""(?i)([?&](?:token|auth|signature|sig|secure|key|password|hash)=)[^&\s"']+""")

    private val lock = Any()

    @Volatile
    private var process: java.lang.Process? = null

    @Volatile
    private var generation = 0

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    fun init(context: Context) {
        val app = context.applicationContext
        installCrashHandler(app)
        _enabled.value = Preferences.preferenceSp.getBoolean(KEY_ENABLED, false)
        if (_enabled.value) start(app, since = null)
    }

    fun setEnabled(context: Context, on: Boolean) {
        Preferences.preferenceSp.edit { putBoolean(KEY_ENABLED, on) }
        _enabled.value = on
        if (on) start(context.applicationContext, since = timestamp()) else stop()
    }

    private fun directory(context: Context) = File(context.filesDir, "logs").apply { mkdirs() }

    private fun timestamp() = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(Date())

    private fun start(context: Context, since: String?) {
        stop()
        val mine = ++generation
        thread(name = "log-recorder", isDaemon = true) {
            try {
                val command = mutableListOf(
                    "logcat", "-v", "threadtime", "--pid=${Process.myPid()}",
                )
                if (since != null) command += listOf("-T", since)
                val started = ProcessBuilder(command).redirectErrorStream(true).start()
                if (mine != generation) {
                    started.destroy()
                    return@thread
                }
                process = started
                started.inputStream.bufferedReader().use { reader ->
                    val batch = StringBuilder()
                    while (mine == generation) {
                        val line = reader.readLine() ?: break
                        batch.append(redact(line)).append('\n')
                        if (batch.length > 16_000 || !reader.ready()) {
                            append(context, batch.toString())
                            batch.setLength(0)
                        }
                    }
                }
            } catch (e: Exception) {
                if (mine == generation) Log.w(TAG, "recording stopped", e)
            }
        }
    }

    private fun stop() {
        generation++
        process?.destroy()
        process = null
    }

    private fun redact(line: String): String =
        SECRET_PARAM.replace(SECRET_HEADER.replace(line, "$1$2<redacted>"), "$1<redacted>")

    private fun append(context: Context, text: String) {
        synchronized(lock) {
            ignoreErrors {
                val dir = directory(context)
                val current = File(dir, CURRENT)
                if (current.length() > MAX_FILE_BYTES) {
                    val previous = File(dir, PREVIOUS)
                    previous.delete()
                    current.renameTo(previous)
                }
                File(dir, CURRENT).appendText(text)
            }
        }
    }

    fun readLines(context: Context): List<String> = synchronized(lock) {
        listOf(PREVIOUS, CURRENT).flatMap { name ->
            val file = File(directory(context), name)
            if (file.exists()) runCatching { file.readLines() }.getOrDefault(emptyList())
            else emptyList()
        }
    }

    fun clear(context: Context) {
        synchronized(lock) {
            File(directory(context), PREVIOUS).delete()
            File(directory(context), CURRENT).delete()
        }
    }

    private fun installCrashHandler(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { crashed, error ->
            if (_enabled.value) {
                ignoreErrors {
                    val prefix = "${timestamp()}  ${Process.myPid()}  ${Process.myTid()} E CRASH: "
                    val text = "FATAL EXCEPTION: ${crashed.name}\n" + Log.getStackTraceString(error)
                    append(
                        context,
                        text.trimEnd().lines().joinToString("") { prefix + redact(it) + "\n" },
                    )
                }
            }
            previous?.uncaughtException(crashed, error)
        }
    }

    companion object {
        private const val TAG = "LogRecorder"
        private const val KEY_ENABLED = "log_recorder_enabled"
        private const val MAX_FILE_BYTES = 2L * 1024 * 1024
        private const val CURRENT = "app.log"
        private const val PREVIOUS = "app.1.log"
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): LogRecorder = SiteObjectsEntryPoint.get(applicationContext).logRecorder()
    }
}
