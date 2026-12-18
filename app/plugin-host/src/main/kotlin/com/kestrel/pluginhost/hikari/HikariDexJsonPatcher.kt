// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.pluginhost.hikari

import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.Adler32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * ART loads `org.json.JSONObject` parent-first from `/apex/com.android.art/javalib/core-libart.jar`.
 * Some Hikari `.hiki` plugins (such as `51CG`) call a non-standard overload
 * `Lorg/json/JSONObject;->put(Ljava/lang/Object;Ljava/lang/String;)V`, triggering `NoSuchMethodError`.
 *
 * Replacing `"Lorg/json/JSONObject;"` in-place with `"Lorg/json/JSONObjecu;"` uses an identical
 * 21-byte MUTF-8 descriptor while preserving ART DEX `string_ids` / `type_ids` sort order.
 */
internal object HikariDexJsonPatcher {
    private const val TAG = "HikariDexJsonPatcher"
    private val OLD_DESC = "Lorg/json/JSONObject;".toByteArray(Charsets.US_ASCII)
    private val NEW_DESC = "Lorg/json/JSONObjecu;".toByteArray(Charsets.US_ASCII)

    fun prepareLoadableArchive(sourceArchive: File, dexOutDir: File, stamp: String): File {
        val cachedPatched = File(dexOutDir, "patched_${stamp.hashCode().toUInt()}.hiki")
        if (cachedPatched.exists() && cachedPatched.length() > 0L) {
            runCatching { cachedPatched.setReadOnly() }
            return cachedPatched
        }

        val needsPatch = runCatching { archiveNeedsPatch(sourceArchive) }.getOrDefault(false)
        if (!needsPatch) {
            runCatching { sourceArchive.setReadOnly() }
            return sourceArchive
        }

        return runCatching {
            val tmpOut = File(dexOutDir, "${cachedPatched.name}.tmp")
            ZipFile(sourceArchive).use { zipIn ->
                ZipOutputStream(tmpOut.outputStream().buffered()).use { zipOut ->
                    val entries = zipIn.entries()
                    while (entries.hasMoreElements()) {
                        val entry = entries.nextElement()
                        val rawBytes = zipIn.getInputStream(entry).use { it.readBytes() }
                        val outBytes = if (isDexEntry(entry.name)) {
                            patchDexBytes(rawBytes)
                        } else {
                            rawBytes
                        }
                        val nextEntry = ZipEntry(entry.name)
                        zipOut.putNextEntry(nextEntry)
                        zipOut.write(outBytes)
                        zipOut.closeEntry()
                    }
                }
            }
            if (cachedPatched.exists()) {
                cachedPatched.setWritable(true)
                cachedPatched.delete()
            }
            check(tmpOut.renameTo(cachedPatched)) { "Failed to stage patched Hikari DEX archive" }
            runCatching { cachedPatched.setReadOnly() }
            Log.i(TAG, "Applied ART-safe JSONObjecu shim to ${sourceArchive.name}")
            cachedPatched
        }.getOrElse { err ->
            Log.w(TAG, "Falling back to unpatched ${sourceArchive.name}: ${err.message}")
            runCatching { sourceArchive.setReadOnly() }
            sourceArchive
        }
    }

    private fun isDexEntry(name: String): Boolean =
        name.startsWith("classes") && name.endsWith(".dex", ignoreCase = true)

    private fun archiveNeedsPatch(file: File): Boolean {
        ZipFile(file).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (!isDexEntry(entry.name)) continue
                val dex = zip.getInputStream(entry).use { it.readBytes() }
                if (indexOfBytes(dex, OLD_DESC) >= 0) {
                    return true
                }
            }
        }
        return false
    }

    private fun patchDexBytes(dex: ByteArray): ByteArray {
        if (dex.size < 0x70) return dex
        if (dex[0] != 'd'.code.toByte() || dex[1] != 'e'.code.toByte() || dex[2] != 'x'.code.toByte()) {
            return dex
        }

        val stringIdsSize = readLeInt(dex, 0x38)
        val stringIdsOff = readLeInt(dex, 0x3C)
        if (stringIdsSize <= 0 || stringIdsOff <= 0 || stringIdsOff + stringIdsSize * 4 > dex.size) {
            return dex
        }

        var targetIndex = -1
        var targetDataOff = -1
        for (idx in 0 until stringIdsSize) {
            val strDataOff = readLeInt(dex, stringIdsOff + idx * 4)
            if (strDataOff <= 0 || strDataOff >= dex.size) continue
            val (strLen, payloadStart) = readUleb128(dex, strDataOff)
            if (strLen == OLD_DESC.size && matchesAt(dex, payloadStart, OLD_DESC)) {
                targetIndex = idx
                targetDataOff = payloadStart
                break
            }
        }

        if (targetIndex < 0 || targetDataOff < 0) return dex

        // Ensure strict UTF-16 lexicographical sort order inside DEX string_ids table.
        val nextStr = if (targetIndex + 1 < stringIdsSize) {
            readDexStringAt(dex, readLeInt(dex, stringIdsOff + (targetIndex + 1) * 4))
        } else null
        val prevStr = if (targetIndex - 1 >= 0) {
            readDexStringAt(dex, readLeInt(dex, stringIdsOff + (targetIndex - 1) * 4))
        } else null

        val patchedStr = "Lorg/json/JSONObjecu;"
        if (prevStr != null && prevStr >= patchedStr) return dex
        if (nextStr != null && patchedStr >= nextStr) return dex

        val copy = dex.copyOf()
        System.arraycopy(NEW_DESC, 0, copy, targetDataOff, NEW_DESC.size)

        // Recompute DEX SHA-1 signature (bytes 32..end -> bytes 12..31)
        val sha1 = MessageDigest.getInstance("SHA-1").apply {
            update(copy, 32, copy.size - 32)
        }.digest()
        System.arraycopy(sha1, 0, copy, 12, 20)

        // Recompute DEX Adler32 checksum (bytes 12..end -> bytes 8..11)
        val adler = Adler32().apply {
            update(copy, 12, copy.size - 12)
        }.value.toInt()
        writeLeInt(copy, 8, adler)
        return copy
    }

    private fun readDexStringAt(dex: ByteArray, offset: Int): String? {
        if (offset <= 0 || offset >= dex.size) return null
        val (_, payloadStart) = readUleb128(dex, offset)
        var end = payloadStart
        while (end < dex.size && dex[end] != 0.toByte()) end++
        return String(dex, payloadStart, (end - payloadStart).coerceAtLeast(0), Charsets.UTF_8)
    }

    private fun readUleb128(data: ByteArray, start: Int): Pair<Int, Int> {
        var result = 0
        var shift = 0
        var pos = start
        while (pos < data.size) {
            val b = data[pos].toInt() and 0xFF
            pos++
            result = result or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) break
            shift += 7
        }
        return result to pos
    }

    private fun readLeInt(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)

    private fun writeLeInt(data: ByteArray, offset: Int, value: Int) {
        data[offset] = (value and 0xFF).toByte()
        data[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        data[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        data[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun matchesAt(haystack: ByteArray, offset: Int, needle: ByteArray): Boolean {
        if (offset < 0 || offset + needle.size > haystack.size) return false
        for (i in needle.indices) {
            if (haystack[offset + i] != needle[i]) return false
        }
        return true
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray): Int {
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
