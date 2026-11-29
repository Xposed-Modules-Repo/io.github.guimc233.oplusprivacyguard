package io.github.guimc233.oplusprivacyguard

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Bundle
import io.github.guimc233.oplusprivacyguard.model.ScopeCatalog
import java.lang.reflect.Method
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Non-blocking IPC hit reporter running inside hooked target processes.
 * Batches rapid bursts and flushes increments to [HitCountProvider] on a background daemon thread.
 */
object HitCounterClient {

    private const val FLUSH_INTERVAL_MS = 1500L
    private const val BATCH_THRESHOLD = 20L

    private val providerUri: Uri by lazy {
        Uri.parse("content://${BuildConfig.APPLICATION_ID}.hits")
    }

    private val currentApplicationMethod: Method? by lazy {
        runCatching {
            Class.forName("android.app.ActivityThread").getDeclaredMethod("currentApplication").apply {
                isAccessible = true
            }
        }.getOrNull()
    }

    private val currentActivityThreadMethod: Method? by lazy {
        runCatching {
            Class.forName("android.app.ActivityThread").getDeclaredMethod("currentActivityThread").apply {
                isAccessible = true
            }
        }.getOrNull()
    }

    private val getSystemContextMethod: Method? by lazy {
        runCatching {
            Class.forName("android.app.ActivityThread").getDeclaredMethod("getSystemContext").apply {
                isAccessible = true
            }
        }.getOrNull()
    }

    private val sysPropGetMethod: Method? by lazy {
        runCatching {
            Class.forName("android.os.SystemProperties").getDeclaredMethod(
                "get",
                String::class.java,
                String::class.java,
            ).apply {
                isAccessible = true
            }
        }.getOrNull()
    }

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "OPG-HitReporter").apply { isDaemon = true }
    }

    private val pending = AtomicLong(0L)
    private val lastFlushMs = AtomicLong(0L)
    private val flushing = AtomicBoolean(false)

    @Volatile
    private var bootCompleted = false

    fun onBlocked(packageName: String, methodArgs: List<Any?>) {
        val queued = pending.incrementAndGet()
        if (packageName == ScopeCatalog.ANDROID_PACKAGE && !isBootCompleted()) {
            return
        }
        val ctx = resolveContext(methodArgs) ?: return

        val now = System.currentTimeMillis()
        val last = lastFlushMs.get()
        if (last != 0L && now - last < FLUSH_INTERVAL_MS && queued < BATCH_THRESHOLD) {
            return
        }

        if (!flushing.compareAndSet(false, true)) {
            return
        }

        executor.execute {
            try {
                val delta = pending.getAndSet(0L)
                if (delta > 0L) {
                    val extras = Bundle(1).apply {
                        putLong(HitCountProvider.EXTRA_DELTA, delta)
                    }
                    val ok = runCatching {
                        ctx.contentResolver.call(
                            providerUri,
                            HitCountProvider.METHOD_RECORD_HITS,
                            packageName,
                            extras,
                        )
                    }.isSuccess
                    lastFlushMs.set(System.currentTimeMillis())
                    if (!ok) {
                        pending.addAndGet(delta)
                    }
                }
            } finally {
                flushing.set(false)
            }
        }
    }

    private fun isBootCompleted(): Boolean {
        if (bootCompleted) {
            return true
        }
        val done = runCatching {
            sysPropGetMethod?.invoke(null, "sys.boot_completed", "") == "1"
        }.getOrDefault(false)
        if (done) {
            bootCompleted = true
        }
        return done
    }

    private fun resolveContext(args: List<Any?>): Context? {
        val app = runCatching {
            currentApplicationMethod?.invoke(null) as? Application
        }.getOrNull()
        if (app != null) {
            return app
        }
        for (arg in args) {
            if (arg is Context) {
                return arg.applicationContext ?: arg
            }
        }
        return runCatching {
            val activityThread = currentActivityThreadMethod?.invoke(null) ?: return@runCatching null
            getSystemContextMethod?.invoke(activityThread) as? Context
        }.getOrNull()
    }
}
