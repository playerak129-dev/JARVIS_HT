package com.jarvis.assistant.voice

import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ModelDownloaderTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun tarBz2(vararg entries: Pair<String, String?>): File {
        val f = tmp.newFile("model.tar.bz2")
        TarArchiveOutputStream(BZip2CompressorOutputStream(f.outputStream())).use { tar ->
            for ((name, content) in entries) {
                val bytes = content?.toByteArray() ?: ByteArray(0)
                tar.putArchiveEntry(TarArchiveEntry(name).apply { size = bytes.size.toLong() })
                tar.write(bytes)
                tar.closeArchiveEntry()
            }
        }
        return f
    }

    @Test
    fun sha256MatchesKnownDigest() {
        val file = tmp.newFile("digest.bin").apply { writeText("abc") }
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            ModelDownloader.sha256(file),
        )
    }

    @Test
    fun resumesOnlyWithMatchingStrongEtag() {
        MockWebServer().use { server ->
            val etag = "\"" + "v1" + "\""
            server.enqueue(MockResponse().setResponseCode(206).setHeader("ETag", etag)
                .setHeader("Content-Range", "bytes 3-5/6").setBody("def"))
            val url = server.url("/model").toString()
            val file = tmp.newFile("partial.bin").apply { writeText("abc") }
            val metadata = tmp.newFile("partial.meta").apply { writeText(url + "\n" + etag) }
            ModelDownloader.downloadArchive(OkHttpClient(), url, file, metadata)
            assertEquals("abcdef", file.readText())
            assertFalse(metadata.exists())
            val request = server.takeRequest()
            assertEquals("bytes=3-", request.getHeader("Range"))
            assertEquals(etag, request.getHeader("If-Range"))
        }
    }

    @Test
    fun restartsWhenServerIgnoresRange() {
        MockWebServer().use { server ->
            val oldTag = "\"" + "v1" + "\""
            val newTag = "\"" + "v2" + "\""
            server.enqueue(MockResponse().setResponseCode(200).setHeader("ETag", newTag).setBody("fresh-content"))
            val url = server.url("/model").toString()
            val file = tmp.newFile("partial.bin").apply { writeText("stale") }
            val metadata = tmp.newFile("partial.meta").apply { writeText(url + "\n" + oldTag) }
            ModelDownloader.downloadArchive(OkHttpClient(), url, file, metadata)
            assertEquals("fresh-content", file.readText())
            assertFalse(metadata.exists())
            assertEquals("bytes=5-", server.takeRequest().getHeader("Range"))
        }
    }

    @Test
    fun retriesFromZeroAfterRangeNotSatisfiable() {
        MockWebServer().use { server ->
            val etag = "\"v1\""
            server.enqueue(MockResponse().setResponseCode(416))
            server.enqueue(MockResponse().setResponseCode(200).setHeader("ETag", etag).setBody("complete"))
            val url = server.url("/model").toString()
            val file = tmp.newFile("partial.bin").apply { writeText("stale-partial") }
            val metadata = tmp.newFile("partial.meta").apply { writeText(url + "\n" + etag) }

            ModelDownloader.downloadArchive(OkHttpClient(), url, file, metadata)

            assertEquals("complete", file.readText())
            assertFalse(metadata.exists())
            assertEquals("bytes=13-", server.takeRequest().getHeader("Range"))
            assertEquals(null, server.takeRequest().getHeader("Range"))
        }
    }

    @Test
    fun rejectsInvalidContentRangeAndDiscardsPartialArchive() {
        MockWebServer().use { server ->
            val etag = "\"v1\""
            server.enqueue(MockResponse().setResponseCode(206).setHeader("ETag", etag)
                .setHeader("Content-Range", "bytes 3-5/6").setBody("def"))
            val url = server.url("/model").toString()
            val file = tmp.newFile("partial.bin").apply { writeText("ab") }
            val metadata = tmp.newFile("partial.meta").apply { writeText(url + "\n" + etag) }

            val failure = runCatching {
                ModelDownloader.downloadArchive(OkHttpClient(), url, file, metadata)
            }.exceptionOrNull()

            assertTrue(failure is java.net.ProtocolException)
            assertFalse(file.exists())
            assertFalse(metadata.exists())
            assertEquals("bytes=2-", server.takeRequest().getHeader("Range"))
        }
    }

    @Test
    fun deletesArchiveWhenExpectedChecksumDoesNotMatch() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody("not-the-expected-content"))
            val url = server.url("/model").toString()
            val file = tmp.newFile("archive.bin")
            val metadata = tmp.newFile("archive.meta")

            val failure = runCatching {
                ModelDownloader.downloadArchive(
                    OkHttpClient(), url, file, metadata, expectedSha256 = "0".repeat(64),
                )
            }.exceptionOrNull()

            assertTrue(failure is java.io.IOException)
            assertFalse("mismatched archive removed", file.exists())
            assertFalse("resume metadata removed", metadata.exists())
        }
    }

    @Test
    fun rejectsMalformedExpectedChecksumBeforeNetworkRequest() {
        MockWebServer().use { server ->
            val url = server.url("/model").toString()
            val file = File(tmp.root, "archive.bin")
            val metadata = File(tmp.root, "archive.meta")

            val failure = runCatching {
                ModelDownloader.downloadArchive(
                    OkHttpClient(), url, file, metadata, expectedSha256 = "not-a-digest",
                )
            }.exceptionOrNull()

            assertTrue(failure is IllegalArgumentException)
            assertEquals(0, server.requestCount)
            assertFalse(file.exists())
        }
    }

    @Test
    fun rejectsWeakEtagsForResume() {
        assertFalse(ModelDownloader.isStrongEtag("W/weak"))
        assertTrue(ModelDownloader.isStrongEtag("\"" + "strong" + "\""))
    }

    @Test
    fun unpacksKokoroLayoutWithoutTopFolder() {
        val archive = tarBz2(
            "kokoro-int8-en-v0_19/" to null,
            "kokoro-int8-en-v0_19/voices.bin" to "v",
            "kokoro-int8-en-v0_19/model.int8.onnx" to "m",
            "kokoro-int8-en-v0_19/espeak-ng-data/" to null,
            "kokoro-int8-en-v0_19/espeak-ng-data/en_dict" to "d",
        )
        val target = File(tmp.root, "kokoro").apply { mkdirs(); resolve("old.txt").writeText("stale") }
        ModelDownloader.unpack(archive, target, ModelDownloader::openTarBz2)
        assertEquals("v", target.resolve("voices.bin").readText())
        assertEquals("d", target.resolve("espeak-ng-data/en_dict").readText())
        assertFalse("old install replaced", target.resolve("old.txt").exists())
        assertFalse("staging cleaned up", File(tmp.root, "kokoro.new").exists())
    }

    @Test
    fun rejectsPathTraversal() {
        val archive = tarBz2("top/../../evil.txt" to "x")
        val target = File(tmp.root, "kokoro").apply { mkdirs(); resolve("keep.txt").writeText("keep") }
        val failed = runCatching { ModelDownloader.unpack(archive, target, ModelDownloader::openTarBz2) }.isFailure
        assertTrue(failed)
        assertFalse(File(tmp.root.parentFile, "evil.txt").exists())
        assertTrue("existing install untouched", target.resolve("keep.txt").exists())
    }

    @Test
    fun recoversBackupAfterInterruptedDirectorySwap() {
        val archive = tarBz2(
            "model/" to null,
            "model/new.bin" to "new",
        )
        val target = File(tmp.root, "kokoro")
        val backup = File(tmp.root, "kokoro.old").apply {
            mkdirs()
            resolve("previous.bin").writeText("previous")
        }

        ModelDownloader.unpack(archive, target, ModelDownloader::openTarBz2)

        assertEquals("new", target.resolve("new.bin").readText())
        assertFalse("recovered backup is no longer needed", backup.exists())
        assertFalse("staging directory cleaned up", File(tmp.root, "kokoro.new").exists())
    }
}
