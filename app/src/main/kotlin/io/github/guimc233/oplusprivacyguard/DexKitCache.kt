package io.github.guimc233.oplusprivacyguard

import android.content.pm.ApplicationInfo
import android.os.Process
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Per-package disk cache for resolved DexKit method descriptors inside the target app's own cache directory,
 * allowing cached startups to skip loading `libdexkit.so` completely.
 */
object DexKitCache {

    private const val MAX_CACHE_BYTES = 2 * 1024 * 1024L
    private val unsafeChars = Regex("[^a-zA-Z0-9._-]")

    fun load(appInfo: ApplicationInfo, packageName: String, expectedFingerprint: String): Map<String, List<String>>? {
        val fileName = cacheFileName(packageName)
        for (dir in candidateCacheDirs(appInfo)) {
            val file = File(dir, fileName)
            if (!file.isFile) continue
            if (file.length() !in 1..MAX_CACHE_BYTES) {
                runCatching { file.delete() }
                continue
            }
            val parsed = parseCacheFile(file, packageName, expectedFingerprint)
            if (parsed != null) return parsed
            runCatching { file.delete() }
        }
        return null
    }

    fun save(
        appInfo: ApplicationInfo,
        packageName: String,
        fingerprint: String,
        entries: Map<String, List<String>>,
    ): Boolean {
        if (entries.isEmpty()) return false
        val payload = serializePayload(packageName, fingerprint, entries) ?: return false
        val fileName = cacheFileName(packageName)
        for (dir in candidateCacheDirs(appInfo)) {
            val written = runCatching {
                if (!dir.exists() && !dir.mkdirs()) return@runCatching false
                val target = File(dir, fileName)
                val tmp = File(dir, "$fileName.${Process.myPid()}.${System.nanoTime()}.tmp")
                tmp.writeText(payload, Charsets.UTF_8)
                if (tmp.renameTo(target)) true else {
                    tmp.delete()
                    false
                }
            }.getOrDefault(false)
            if (written) return true
        }
        return false
    }

    fun invalidate(appInfo: ApplicationInfo, packageName: String) {
        val fileName = cacheFileName(packageName)
        for (dir in candidateCacheDirs(appInfo)) {
            runCatching { File(dir, fileName).takeIf { it.exists() }?.delete() }
        }
    }

    private fun serializePayload(
        packageName: String,
        fingerprint: String,
        entries: Map<String, List<String>>,
    ): String? = runCatching {
        val entriesObj = JSONObject()
        for ((label, descriptors) in entries) {
            entriesObj.put(label, JSONArray().apply { descriptors.forEach(::put) })
        }
        JSONObject().apply {
            put("schema", DexKitFingerprint.CACHE_SCHEMA_VERSION)
            put("pkg", packageName)
            put("fp", fingerprint)
            put("savedAt", System.currentTimeMillis())
            put("entries", entriesObj)
        }.toString()
    }.getOrNull()

    private fun parseCacheFile(file: File, packageName: String, expectedFingerprint: String): Map<String, List<String>>? =
        runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            if (root.optInt("schema", -1) != DexKitFingerprint.CACHE_SCHEMA_VERSION ||
                root.optString("pkg", "") != packageName ||
                root.optString("fp", "") != expectedFingerprint
            ) {
                return@runCatching null
            }
            val entriesObj = root.optJSONObject("entries") ?: return@runCatching null
            val result = LinkedHashMap<String, List<String>>(entriesObj.length())
            val keys = entriesObj.keys()
            while (keys.hasNext()) {
                val label = keys.next()
                val array = entriesObj.optJSONArray(label) ?: return@runCatching null
                val descriptors = ArrayList<String>(array.length())
                for (i in 0 until array.length()) {
                    val desc = array.optString(i, "")
                    if (desc.isBlank() || !desc.contains("->") || !desc.contains("(")) return@runCatching null
                    descriptors.add(desc)
                }
                result[label] = descriptors
            }
            result.takeIf { it.isNotEmpty() }
        }.getOrNull()

    private fun cacheFileName(packageName: String): String =
        "opg_dexkit_cache_${packageName.replace(unsafeChars, "_")}.json"

    private fun candidateCacheDirs(appInfo: ApplicationInfo): List<File> {
        val seen = HashSet<String>()
        val dirs = ArrayList<File>(2)
        for (base in listOfNotNull(appInfo.deviceProtectedDataDir, appInfo.dataDir)) {
            if (base.isBlank()) continue
            val cacheDir = File(base, "cache")
            val key = runCatching { cacheDir.canonicalPath }.getOrDefault(cacheDir.absolutePath)
            if (seen.add(key)) dirs.add(cacheDir)
        }
        return dirs
    }
}
