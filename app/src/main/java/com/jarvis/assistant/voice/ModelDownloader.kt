package com.jarvis.assistant.voice

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.ArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.ProtocolException

/** Downloads and unpacks the on-device voice models. */
object ModelDownloader {

    /** The "Hey Jarvis" keyword model: a 17 MB download, of which only ~5 MB of int8 files are kept. */
    fun downloadWakeWord(context: Context, progress: (Int) -> Unit) {
        download(context, WakeModel.URL, WakeModel.dir(context), progress, ::openTarBz2)
        prune(WakeModel.dir(context), WakeModel.KEEP_FILES)
    }

    /** Offline speech recognition for commands (57 MB download). */
    fun downloadSpeech(context: Context, progress: (Int) -> Unit) {
        download(context, SpeechModel.URL, SpeechModel.dir(context), progress, ::openTarBz2)
        prune(SpeechModel.dir(context), SpeechModel.KEEP_FILES)
    }

    /** Deletes everything in [dir] except [keep] (sample audio, unused model variants). */
    internal fun prune(dir: File, keep: Set<String>) =
        dir.walkBottomUp().filter { it != dir && it.name !in keep }.forEach { it.delete() }

    /** The ~100 MB Kokoro voice. */
    fun downloadKokoro(context: Context, progress: (Int) -> Unit) =
        download(context, Kokoro.MODEL_URL, Kokoro.modelDir(context), progress, ::openTarBz2)

    private fun download(
        context: Context,
        url: String,
        target: File,
        progress: (Int) -> Unit,
        open: (InputStream) -> ArchiveInputStream<*>,
    ) {
        val tmp = File(context.cacheDir, target.name + ".download")
        val metadata = File(context.cacheDir, target.name + ".download.meta")
        try {
            downloadArchive(OkHttpClient(), url, tmp, metadata, progress)
            unpack(tmp, target, open)
            progress(100)
        } catch (error: Exception) {
            // A network interruption may keep a resumable partial archive. Invalid responses,
            // checksum failures and extraction failures must never be reused.
            if (error !is IOException || !metadata.exists()) {
                tmp.delete()
                metadata.delete()
            }
            throw error
        } finally {
            if (!tmp.exists() || !metadata.exists()) metadata.delete()
        }
        tmp.delete()
        metadata.delete()
    }

    /**
     * Downloads an archive, resuming only when the server supplied a strong ETag.
     * The sidecar binds the partial bytes to both the exact URL and entity validator.
     */
    internal fun downloadArchive(
        client: OkHttpClient,
        url: String,
        file: File,
        metadata: File,
        progress: (Int) -> Unit = {},
        expectedSha256: String? = null,
    ) {
        if (expectedSha256 != null) {
            require(expectedSha256.matches(Regex("[0-9a-fA-F]{64}"))) { "Invalid expected SHA-256" }
        }
        file.parentFile?.mkdirs()
        metadata.parentFile?.mkdirs()
        var offset = file.takeIf { it.exists() }?.length() ?: 0L
        var validator: String? = null
        if (offset > 0 && metadata.exists()) {
            val fields = metadata.readLines()
            if (fields.size == 2 && fields[0] == url && isStrongEtag(fields[1])) {
                validator = fields[1]
            }
        }
        if (offset == 0L || validator == null) {
            file.delete()
            metadata.delete()
            offset = 0L
        }

        var restartedAfterRangeFailure = false
        while (true) {
            val requestBuilder = Request.Builder().url(url)
            if (offset > 0 && validator != null) {
                requestBuilder.header("Range", "bytes=$offset-")
                requestBuilder.header("If-Range", validator)
            }
            try {
                client.newCall(requestBuilder.build()).execute().use { response ->
                    if (response.code == 416 && offset > 0 && !restartedAfterRangeFailure) {
                        file.delete()
                        metadata.delete()
                        offset = 0L
                        validator = null
                        restartedAfterRangeFailure = true
                        return@use
                    }
                    var expectedRangeBytes = -1L
                    if (offset > 0 && response.code == 206) {
                        val currentEtag = response.header("ETag")
                        val range = response.header("Content-Range").orEmpty()
                        val match = Regex("bytes (\\d+)-(\\d+)/(\\d+)").matchEntire(range)
                        val start = match?.groupValues?.get(1)?.toLongOrNull()
                        val end = match?.groupValues?.get(2)?.toLongOrNull()
                        val entityLength = match?.groupValues?.get(3)?.toLongOrNull()
                        if (currentEtag != validator || start != offset || end == null ||
                            entityLength == null || end < start || end >= entityLength
                        ) {
                            throw ProtocolException("Invalid range response; refusing to combine archive bytes")
                        }
                        expectedRangeBytes = end - start + 1L
                    } else if (response.code == 200) {
                        // Server ignored Range or the entity changed: replace, never append.
                        offset = 0L
                        validator = response.header("ETag")?.takeIf(::isStrongEtag)
                        if (validator != null) metadata.writeText("$url\n$validator")
                        else metadata.delete()
                    } else {
                        throw ProtocolException("Download failed: HTTP ${response.code}")
                    }

                    val body = response.body ?: throw IOException("Empty download")
                    val total = if (response.code == 206) {
                        response.header("Content-Range")?.substringAfterLast('/')?.toLongOrNull()
                            ?: -1L
                    } else body.contentLength()
                    body.byteStream().use { input ->
                        FileOutputStream(file, response.code == 206).use { out ->
                            val buffer = ByteArray(64 * 1024)
                            var received = offset
                            var bodyBytes = 0L
                            var last = -1
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                out.write(buffer, 0, count)
                                bodyBytes += count
                                received += count
                                val pct = if (total > 0) (received * 90 / total).toInt().coerceIn(0, 90) else 0
                                if (pct != last) { last = pct; progress(pct) }
                            }
                            if (expectedRangeBytes >= 0 && bodyBytes != expectedRangeBytes) {
                                throw ProtocolException("Range body length does not match Content-Range")
                            }
                        }
                    }
                    if (validator == null) metadata.delete()
                }
            } catch (error: IOException) {
                // Keep partial bytes only when a strong ETag and matching URL are recorded.
                if (error is ProtocolException || validator == null || !metadata.exists()) {
                    file.delete()
                    metadata.delete()
                }
                throw error
            }
            if (offset == 0L && restartedAfterRangeFailure) {
                restartedAfterRangeFailure = false
                continue
            }
            break
        }

        if (expectedSha256 != null) {
            val actual = sha256(file)
            if (!actual.equals(expectedSha256, ignoreCase = true)) {
                file.delete()
                metadata.delete()
                throw IOException("Downloaded archive SHA-256 mismatch")
            }
        }
        // A completed archive no longer needs resume metadata. Extraction failure must not
        // accidentally preserve a fully downloaded but unusable archive as a resumable partial.
        metadata.delete()
    }

    internal fun isStrongEtag(etag: String): Boolean =
        etag.length >= 2 && !etag.startsWith("W/") && etag.first() == '"' && etag.last() == '"'

    internal fun sha256(file: File): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** Unpacks [file] into [target], dropping the archive's top-level folder. */
    internal fun unpack(file: File, target: File, open: (InputStream) -> ArchiveInputStream<*>) {
        // Unpack next to the target, then swap in, so a failed unpack never leaves a half-installed model.
        target.parentFile?.mkdirs()
        val staging = File(target.parentFile, target.name + ".new").apply { deleteRecursively(); mkdirs() }
        val backup = File(target.parentFile, target.name + ".old")
        val root = staging.canonicalPath + File.separator
        try {
            open(file.inputStream()).use { archive ->
                while (true) {
                    val entry = archive.nextEntry ?: break
                    // Strip the archive's top-level folder.
                    val relative = entry.name.substringAfter('/', "")
                    if (relative.isEmpty()) continue
                    val output = File(staging, relative)
                    if (!output.canonicalPath.startsWith(root)) throw IOException("Bad archive entry ${entry.name}")
                    if (entry.isDirectory) output.mkdirs()
                    else {
                        output.parentFile?.mkdirs()
                        output.outputStream().use { archive.copyTo(it) }
                    }
                }
            }

            // Keep the previous installation recoverable until the new directory is in place.
            // Recover a previous install if the process was killed between the two directory renames.
            if (!target.exists() && backup.exists() && !backup.renameTo(target)) {
                throw IOException("Could not restore previous model")
            }
            if (backup.exists() && !backup.deleteRecursively()) {
                throw IOException("Could not clear previous model backup")
            }
            val hadTarget = target.exists()
            if (hadTarget && !target.renameTo(backup)) {
                throw IOException("Could not preserve existing model")
            }
            if (!staging.renameTo(target)) {
                if (hadTarget && backup.exists() && !backup.renameTo(target)) {
                    throw IOException("Install failed and previous model could not be restored")
                }
                throw IOException("Could not install model")
            }
            // The new model is now in place. Remove the old copy when possible;
            // if cleanup fails, retain it for recovery rather than risking the install. 
            if (backup.exists()) backup.deleteRecursively()
        } finally {
            staging.deleteRecursively()
            if (!target.exists() && backup.exists()) backup.renameTo(target)
        }
    }

    internal fun openTarBz2(input: InputStream): ArchiveInputStream<*> =
        TarArchiveInputStream(BZip2CompressorInputStream(input.buffered()))
}
