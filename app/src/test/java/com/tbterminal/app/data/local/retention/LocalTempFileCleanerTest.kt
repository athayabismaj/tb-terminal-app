package com.tbterminal.app.data.local.retention

import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LocalTempFileCleanerTest {
    private lateinit var tempRoot: File
    private lateinit var cacheDir: File
    private lateinit var externalCacheDir: File
    private lateinit var filesDir: File

    private val nowMillis = 1_796_000_000_000L
    private val dayMillis = 24L * 60L * 60L * 1000L

    @Before
    fun setUp() {
        tempRoot = Files.createTempDirectory("b2f-temp-cleaner-test").toFile()
        cacheDir = File(tempRoot, "cache").apply { mkdirs() }
        externalCacheDir = File(tempRoot, "ext_cache").apply { mkdirs() }
        filesDir = File(tempRoot, "files").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        tempRoot.deleteRecursively()
    }

    @Test
    fun cleanExpiredTempFiles_deletesOnlyExpiredTempFilesAndPreservesImageCacheAndPendingRestore() {
        val oldTime = nowMillis - (4L * dayMillis)
        val freshTime = nowMillis - (2L * dayMillis)

        val cameraDir = File(cacheDir, "camera").apply { mkdirs() }
        val oldCamera = createSizedFile(File(cameraDir, "product_photo_old.jpg"), 128, oldTime)
        val freshCamera = createSizedFile(File(cameraDir, "product_photo_fresh.jpg"), 256, freshTime)

        val oldStaging = createSizedFile(File(cacheDir, "backup-staging-123.db"), 512, oldTime)
        val freshStaging = createSizedFile(File(cacheDir, "backup-staging-456.db"), 64, freshTime)

        val oldPdf = createSizedFile(File(File(cacheDir, "pdf").apply { mkdirs() }, "struk_old.pdf"), 300, oldTime)
        val oldExtTmp = createSizedFile(File(externalCacheDir, "receipt_export.tmp"), 90, oldTime)

        // Protected directories must never be deleted even when very old.
        val imageCacheFile = createSizedFile(
            File(File(cacheDir, "image_cache").apply { mkdirs() }, "cached_img.0"),
            400,
            nowMillis - (30L * dayMillis),
        )
        val pendingRestoreFile = createSizedFile(
            File(File(filesDir, "pending_local_restore").apply { mkdirs() }, "tb_terminal_local.db"),
            1024,
            nowMillis - (30L * dayMillis),
        )

        val cleaner = LocalTempFileCleaner(
            cacheDirProvider = { cacheDir },
            externalCacheDirProvider = { externalCacheDir },
        )

        val result = cleaner.cleanExpiredTempFiles(nowMillis)

        assertEquals(4, result.deletedFileCount)
        assertEquals(128L + 512L + 300L + 90L, result.reclaimedBytes)
        assertFalse(oldCamera.exists())
        assertTrue(freshCamera.exists())
        assertFalse(oldStaging.exists())
        assertTrue(freshStaging.exists())
        assertFalse(oldPdf.exists())
        assertFalse(oldExtTmp.exists())
        assertTrue(imageCacheFile.exists())
        assertTrue(pendingRestoreFile.exists())
    }

    private fun createSizedFile(file: File, bytes: Int, lastModifiedMillis: Long): File {
        file.parentFile?.mkdirs()
        file.writeBytes(ByteArray(bytes) { 1 })
        file.setLastModified(lastModifiedMillis)
        return file
    }
}
