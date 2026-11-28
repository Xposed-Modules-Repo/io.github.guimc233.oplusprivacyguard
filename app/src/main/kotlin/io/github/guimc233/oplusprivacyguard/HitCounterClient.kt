package io.github.guimc233.oplusprivacyguard

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Bundle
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

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "OPG-HitReporter").apply { isDaemon = true }
    }

    private val pending = AtomicLong(0L)
    private val lastFlushMs = AtomicLong(0L)
    private val flushing = AtomicBoolean(false)

    fun onBlocked(packageName: String, methodArgs: List<Any?>) {
        val queued = pending.incrementAndGet()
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
                    if (ok) {
                        lastFlushMs.set(System.currentTimeMillis())
                    } else {
                        pending.addAndGet(delta)
                    }
                }
            } finally {
                flushing.set(false)
            }
        }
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
        return null
    }
}
