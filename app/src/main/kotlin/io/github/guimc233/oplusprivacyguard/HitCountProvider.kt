package io.github.guimc233.oplusprivacyguard

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.Process
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * Snapshot of daily and cumulative privacy interception counts across all hooked target packages.
 */
data class HitStats(
    val todayHits: Long = 0L,
    val totalHits: Long = 0L,
    val todayPerPackage: Map<String, Long> = emptyMap(),
    val perPackage: Map<String, Long> = emptyMap(),
)

/**
 * Thread-safe persistent store backing [HitCountProvider] and reactive UI counters.
 */
object HitCountStore {
    private const val PREFS_NAME = "hit_stats"
    private const val KEY_DAY = "day"
    private const val KEY_TODAY_TOTAL = "today_total"
    private const val KEY_TOTAL = "total"
    private const val PREFIX_TODAY_PKG = "today_pkg_"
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
            ensureDayLocked(prefs)
            val newTodayTotal = prefs.getLong(KEY_TODAY_TOTAL, 0L) + delta
            val newTotal = prefs.getLong(KEY_TOTAL, 0L) + delta
            val todayPkgKey = PREFIX_TODAY_PKG + packageName
            val pkgKey = PREFIX_PKG + packageName
            val newTodayPkg = prefs.getLong(todayPkgKey, 0L) + delta
            val newPkg = prefs.getLong(pkgKey, 0L) + delta
            prefs.edit()
                .putLong(KEY_TODAY_TOTAL, newTodayTotal)
                .putLong(KEY_TOTAL, newTotal)
                .putLong(todayPkgKey, newTodayPkg)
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
                .putString(KEY_DAY, LocalDate.now().toString())
                .apply()
        }
        _statsFlow.value = HitStats()
    }

    private fun ensureDayLocked(prefs: SharedPreferences): String {
        val today = LocalDate.now().toString()
        if (prefs.getString(KEY_DAY, null) != today) {
            val ed = prefs.edit()
                .putString(KEY_DAY, today)
                .putLong(KEY_TODAY_TOTAL, 0L)
            for (k in prefs.all.keys) {
                if (k.startsWith(PREFIX_TODAY_PKG)) {
                    ed.remove(k)
                }
            }
            ed.commit()
        }
        return today
    }

    private fun readLocked(appCtx: Context): HitStats {
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        ensureDayLocked(prefs)
        val all = prefs.all
        val todayTotal = (all[KEY_TODAY_TOTAL] as? Number)?.toLong() ?: 0L
        val total = (all[KEY_TOTAL] as? Number)?.toLong() ?: 0L
        val todayPerPkg = LinkedHashMap<String, Long>()
        val perPkg = LinkedHashMap<String, Long>()
        for ((k, v) in all) {
            if (v !is Number) continue
            when {
                k.startsWith(PREFIX_TODAY_PKG) -> {
                    todayPerPkg[k.removePrefix(PREFIX_TODAY_PKG)] = v.toLong()
                }
                k.startsWith(PREFIX_PKG) -> {
                    perPkg[k.removePrefix(PREFIX_PKG)] = v.toLong()
                }
            }
        }
        return HitStats(
            todayHits = todayTotal,
            totalHits = total,
            todayPerPackage = todayPerPkg,
            perPackage = perPkg,
        )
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
