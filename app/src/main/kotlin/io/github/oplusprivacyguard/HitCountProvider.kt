package io.github.oplusprivacyguard

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.Process
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Snapshot of accumulated privacy interception counts across all hooked target packages.
 */
data class HitStats(
    val totalHits: Long = 0L,
    val perPackage: Map<String, Long> = emptyMap(),
)

/**
 * Thread-safe persistent store backing [HitCountProvider] and reactive UI counters.
 */
object HitCountStore {
    private const val PREFS_NAME = "hit_stats"
    private const val KEY_TOTAL = "total"
    private const val PREFIX_PKG = "pkg_"

    private val lock = Any()
    private val _statsFlow = MutableStateFlow(HitStats())
    val statsFlow: StateFlow<HitStats> = _statsFlow.asStateFlow()

    fun reload(context: Context) {
        val snapshot = synchronized(lock) {
            readLocked(context.applicationContext)
        }
        _statsFlow.value = snapshot
    }

    fun recordDelta(context: Context, packageName: String, delta: Long) {
        if (delta <= 0L || packageName.isBlank()) {
            return
        }
        val appCtx = context.applicationContext
        val snapshot = synchronized(lock) {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val newTotal = prefs.getLong(KEY_TOTAL, 0L) + delta
            val pkgKey = PREFIX_PKG + packageName
            val newPkg = prefs.getLong(pkgKey, 0L) + delta
            prefs.edit()
                .putLong(KEY_TOTAL, newTotal)
                .putLong(pkgKey, newPkg)
                .apply()
            readLocked(appCtx)
        }
        _statsFlow.value = snapshot
    }

    fun reset(context: Context) {
        val appCtx = context.applicationContext
        synchronized(lock) {
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
        _statsFlow.value = HitStats()
    }

    private fun readLocked(appCtx: Context): HitStats {
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val all = prefs.all
        val total = (all[KEY_TOTAL] as? Number)?.toLong() ?: 0L
        val perPkg = LinkedHashMap<String, Long>()
        for ((k, v) in all) {
            if (k.startsWith(PREFIX_PKG) && v is Number) {
                perPkg[k.removePrefix(PREFIX_PKG)] = v.toLong()
            }
        }
        return HitStats(totalHits = total, perPackage = perPkg)
    }
}

/**
 * Exported ContentProvider receiving throttled interception hit batches from hooked processes.
 */
class HitCountProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        context?.let { HitCountStore.reload(it) }
        return true
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        return when (method) {
            METHOD_RECORD_HITS -> {
                val pkg = arg?.take(128).orEmpty()
                val delta = (extras?.getLong(EXTRA_DELTA, 1L) ?: 1L).coerceIn(1L, 100_000L)
                HitCountStore.recordDelta(ctx, pkg, delta)
                Bundle.EMPTY
            }

            METHOD_RESET_HITS -> {
                if (Binder.getCallingUid() == Process.myUid()) {
                    HitCountStore.reset(ctx)
                }
                Bundle.EMPTY
            }

            else -> null
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    companion object {
        const val METHOD_RECORD_HITS = "record_hits"
        const val METHOD_RESET_HITS = "reset_hits"
        const val EXTRA_DELTA = "delta"
    }
}
