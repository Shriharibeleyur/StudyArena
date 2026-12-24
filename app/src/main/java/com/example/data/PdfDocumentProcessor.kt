package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.model.PdfDocumentMeta
import com.example.model.PdfImportCatalog
import com.example.model.PdfImportLogic
import com.example.model.PdfValidationOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Real Android PdfRenderer-based document validator, page renderer, and diagram cropper.
 * Stores uploaded PDFs and cropped diagrams inside private internal app storage
 * (`filesDir/admin_pdf_imports/`) so student accounts and other apps cannot read them.
 */
object PdfDocumentProcessor {

    private const val ROOT_DIR = "admin_pdf_imports"
    private const val PAPERS_DIR = "question_papers"
    private const val KEYS_DIR = "answer_keys"
    private const val DIAGRAMS_DIR = "extracted_diagrams"

    private fun getSubDir(context: Context, subDir: String): File {
        val dir = File(File(context.applicationContext.filesDir, ROOT_DIR), subDir)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun sanitizeFileName(raw: String, fallbackExt: String = ".pdf"): String {
        val cleaned = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_')
        val base = cleaned.ifBlank { "document$fallbackExt" }
        return if (base.length > 96) base.takeLast(96) else base
    }

    fun resolveDisplayNameAndSize(context: Context, uri: Uri): Pair<String, Long> {
        var name = "question_paper.pdf"
        var size = 0L
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }

    private fun hasPdfMagicHeader(file: File): Boolean {
        return try {
            file.inputStream().use { input ->
                val buf = ByteArray(1024)
                val read = input.read(buf)
                if (read < 5) return false
                val header = String(buf, 0, read, Charsets.ISO_8859_1)
                header.contains("%PDF-")
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun importAndValidatePdf(
        context: Context,
        uri: Uri,
        isAnswerKey: Boolean = false,
        maxSizeMb: Int = PdfImportCatalog.DEFAULT_MAX_FILE_MB
    ): Result<PdfDocumentMeta> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val (displayName, reportedSize) = resolveDisplayNameAndSize(appCtx, uri)
        val mimeType = appCtx.contentResolver.getType(uri)

        if (reportedSize > 0L) {
            val preCheck = PdfImportLogic.validatePdfFileMeta(displayName, mimeType, reportedSize, maxSizeMb)
            if (preCheck is PdfValidationOutcome.Invalid) {
                return@withContext Result.failure(IllegalArgumentException(preCheck.message))
            }
        }

        val targetDir = getSubDir(appCtx, if (isAnswerKey) KEYS_DIR else PAPERS_DIR)
        val storedName = "${UUID.randomUUID().toString().take(8)}_${sanitizeFileName(displayName)}"
        val destFile = File(targetDir, storedName)
        val maxBytes = maxSizeMb.coerceIn(1, 100) * 1024L * 1024L

        try {
            val input = appCtx.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IOException("Unable to open the selected file."))

            var totalBytes = 0L
            input.use { src ->
                FileOutputStream(destFile).use { out ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = src.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > maxBytes) {
                            throw IllegalArgumentException(
                                "File size exceeds the ${maxSizeMb} MB limit. Please select a smaller PDF."
                            )
                        }
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
            }

            val metaCheck = PdfImportLogic.validatePdfFileMeta(displayName, mimeType, totalBytes, maxSizeMb)
            if (metaCheck is PdfValidationOutcome.Invalid) {
                destFile.delete()
                return@withContext Result.failure(IllegalArgumentException(metaCheck.message))
            }

            if (!hasPdfMagicHeader(destFile)) {
                destFile.delete()
                return@withContext Result.failure(
                    IllegalArgumentException("Unsupported or corrupted file. The selected file is not a valid PDF document.")
                )
            }

            val pageCount = openAndCountPages(destFile)
            if (pageCount <= 0) {
                destFile.delete()
                return@withContext Result.failure(
                    IllegalArgumentException("This PDF has no readable pages. It may be empty or corrupted.")
                )
            }

            Result.success(
                PdfDocumentMeta(
                    fileName = displayName,
                    sizeBytes = totalBytes,
                    pageCount = pageCount,
                    localPath = destFile.absolutePath,
                    mimeType = mimeType ?: "application/pdf",
                    isAnswerKey = isAnswerKey
                )
            )
        } catch (e: SecurityException) {
            destFile.delete()
            Result.failure(
                IllegalArgumentException("This PDF is password-protected or encrypted. Remove the password and try again.")
            )
        } catch (e: IllegalArgumentException) {
            destFile.delete()
            Result.failure(e)
        } catch (e: IOException) {
            destFile.delete()
            Result.failure(
                IllegalArgumentException("This PDF appears corrupted or unreadable (${e.message ?: "IO error"}). Please try another file.")
            )
        } catch (e: Exception) {
            destFile.delete()
            Result.failure(IllegalArgumentException("Failed to validate PDF: ${e.message ?: "unknown error"}"))
        }
    }

    private fun openAndCountPages(file: File): Int {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                return renderer.pageCount
            }
        }
    }

    suspend fun getPageCount(localPath: String): Int = withContext(Dispatchers.IO) {
        try {
            val file = File(localPath)
            if (!file.exists()) return@withContext 0
            openAndCountPages(file)
        } catch (_: Exception) {
            0
        }
    }

    /**
     * Renders a single 1-based page from a local PDF into a crisp white-backed ARGB_8888 Bitmap.
     */
    suspend fun renderPageBitmap(
        localPath: String,
        pageNumber1Based: Int,
        maxWidthPx: Int = 1280
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        val file = File(localPath)
        if (!file.exists() || !file.canRead()) {
            return@withContext Result.failure(IOException("Source PDF file is no longer available on this device."))
        }
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val index = pageNumber1Based - 1
                    if (index !in 0 until renderer.pageCount) {
                        return@withContext Result.failure(
                            IndexOutOfBoundsException("Page $pageNumber1Based is out of range (1..${renderer.pageCount}).")
                        )
                    }
                    renderer.openPage(index).use { page ->
                        val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val targetWidth = maxWidthPx.coerceIn(240, 2048)
                        val targetHeight = (targetWidth * aspect).roundToInt().coerceIn(240, 2800)
                        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        Result.success(bitmap)
                    }
                }
            }
        } catch (e: SecurityException) {
            Result.failure(IllegalStateException("PDF is encrypted or password-protected."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun compressBitmapToJpeg(bitmap: Bitmap, quality: Int = 82): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 95), out)
        return out.toByteArray()
    }

    /**
     * Crops a normalized region [0f..1f] from a rendered PDF page and saves it as a PNG asset
     * in private app storage under `extracted_diagrams/`.
     */
    suspend fun cropAndSaveDiagram(
        context: Context,
        localPdfPath: String,
        pageNumber1Based: Int,
        leftPct: Float,
        topPct: Float,
        rightPct: Float,
        bottomPct: Float,
        tag: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val fullRes = renderPageBitmap(localPdfPath, pageNumber1Based, maxWidthPx = 1600)
            .getOrElse { return@withContext Result.failure(it) }
        try {
            val l = (leftPct.coerceIn(0f, 0.95f) * fullRes.width).roundToInt()
            val t = (topPct.coerceIn(0f, 0.95f) * fullRes.height).roundToInt()
            val r = (rightPct.coerceIn(0.05f, 1f) * fullRes.width).roundToInt()
            val b = (bottomPct.coerceIn(0.05f, 1f) * fullRes.height).roundToInt()
            val cropW = (r - l).coerceAtLeast(32).coerceAtMost(fullRes.width - l)
            val cropH = (b - t).coerceAtLeast(32).coerceAtMost(fullRes.height - t)

            val cropped = Bitmap.createBitmap(fullRes, l, t, cropW, cropH)
            val dir = getSubDir(context.applicationContext, DIAGRAMS_DIR)
            val safeTag = tag.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32).ifBlank { "diag" }
            val outFile = File(dir, "${safeTag}_p${pageNumber1Based}_${UUID.randomUUID().toString().take(6)}.png")
            FileOutputStream(outFile).use { fos ->
                cropped.compress(Bitmap.CompressFormat.PNG, 95, fos)
                fos.flush()
            }
            if (cropped !== fullRes) cropped.recycle()
            fullRes.recycle()
            Result.success(outFile.absolutePath)
        } catch (e: Exception) {
            fullRes.recycle()
            Result.failure(e)
        }
    }

    /**
     * Copies a diagram image picked via zero-permission Android Photo Picker into private storage.
     */
    suspend fun importDiagramImage(
        context: Context,
        uri: Uri,
        tag: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val appCtx = context.applicationContext
            val input = appCtx.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IOException("Unable to open selected image."))
            val dir = getSubDir(appCtx, DIAGRAMS_DIR)
            val safeTag = tag.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32).ifBlank { "diag" }
            val outFile = File(dir, "${safeTag}_rep_${UUID.randomUUID().toString().take(6)}.png")
            var totalBytes = 0L
            val maxBytes = 8L * 1024L * 1024L
            input.use { src ->
                FileOutputStream(outFile).use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = src.read(buf)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > maxBytes) {
                            throw IllegalArgumentException("Diagram image exceeds the 8 MB limit.")
                        }
                        out.write(buf, 0, read)
                    }
                    out.flush()
                }
            }
            if (totalBytes <= 0L) {
                outFile.delete()
                return@withContext Result.failure(IllegalArgumentException("Selected image file is empty."))
            }
            Result.success(outFile.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteLocalFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return try {
            val file = File(path)
            if (file.exists()) file.delete() else false
        } catch (_: Exception) {
            false
        }
    }
}
