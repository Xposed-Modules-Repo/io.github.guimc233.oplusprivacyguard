package io.github.guimc233.oplusprivacyguard

import android.content.pm.ApplicationInfo
import android.os.Build
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * Computes a multi-factor cache fingerprint binding cached DexKit descriptors
 * to the exact schema, module build, ROM fingerprint, and base/split APK DEX entries.
 */
object DexKitFingerprint {

    const val CACHE_SCHEMA_VERSION = 1
    private const val HEX_CHARS = "0123456789abcdef"

    fun compute(moduleInfo: ApplicationInfo, targetInfo: ApplicationInfo): String? {
        val targetSource = targetInfo.sourceDir
        if (targetSource.isNullOrEmpty()) {
            return null
        }

        val targetApks = buildList {
            add(targetSource)
            targetInfo.splitSourceDirs?.sorted()?.forEach { split ->
                if (split.isNotEmpty()) {
                    add(split)
                }
            }
        }

        val payload = buildString {
            append("schema=").append(CACHE_SCHEMA_VERSION).append('\n')
            append("modVer=").append(BuildConfig.VERSION_CODE).append(':').append(BuildConfig.VERSION_NAME).append('\n')
            append("rom=").append(Build.FINGERPRINT).append('|').append(Build.VERSION.INCREMENTAL).append('\n')
            append("modApk=").append(digestApk(moduleInfo.sourceDir)).append('\n')
            for (apk in targetApks) {
                append("tgtApk=").append(digestApk(apk)).append('\n')
            }
        }

        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                val value = b.toInt() and 0xFF
                append(HEX_CHARS[value ushr 4])
                append(HEX_CHARS[value and 0x0F])
            }
        }
    }

    private fun digestApk(apkPath: String?): String {
        if (apkPath.isNullOrEmpty()) {
            return "missing"
        }
        val file = File(apkPath)
        if (!file.isFile) {
            return "absent:$apkPath"
        }
        val dexEntries = runCatching {
            ZipFile(file).use { zip ->
                val entries = zip.entries()
                val dexList = ArrayList<String>()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (!entry.isDirectory &&
                        entry.name.startsWith("classes") &&
                        entry.name.endsWith(".dex")
                    ) {
                        dexList.add("${entry.name}:${entry.crc}:${entry.size}")
                    }
                }
                dexList.sort()
                dexList.joinToString(",")
            }
        }.getOrDefault("zip-err")
        return "${file.path}|${file.length()}|${file.lastModified()}|$dexEntries"
    }
}
