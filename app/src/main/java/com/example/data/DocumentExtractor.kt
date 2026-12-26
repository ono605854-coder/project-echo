package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import kotlin.math.max

sealed interface ExtractedMaterial {
    data class Success(
        val fileName: String,
        val sourceType: String, // PDF, IMAGE, TXT, PASTE
        val textContent: String,
        val pageBitmaps: List<Bitmap>,
        val pageCount: Int,
        val sizeBytes: Long,
        val note: String? = null
    ) : ExtractedMaterial

    data class Failure(val message: String) : ExtractedMaterial
}

object DocumentExtractor {
    private const val MAX_FILE_BYTES = 20L * 1024L * 1024L // 20 MB limit
    private const val MAX_PDF_PAGES_RENDERED = 6
    private const val MAX_BITMAP_DIM = 1400

    suspend fun extractFromUri(context: Context, uri: Uri): ExtractedMaterial = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri).orEmpty().lowercase()
            val fileName = resolveFileName(context, uri)
            val ext = fileName.substringAfterLast('.', "").lowercase()
            val fileSize = resolveFileSize(context, uri)

            if (fileSize > MAX_FILE_BYTES) {
                return@withContext ExtractedMaterial.Failure(
                    "File is ${(fileSize / (1024 * 1024))} MB. Maximum supported upload size is 20 MB."
                )
            }

            when {
                mimeType == "application/pdf" || ext == "pdf" -> extractPdf(context, uri, fileName, fileSize)
                mimeType.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp") ->
                    extractImage(context, uri, fileName, fileSize)
                mimeType.startsWith("text/") || ext in setOf("txt", "md", "csv") ->
                    extractText(context, uri, fileName, fileSize)
                ext in setOf("doc", "docx", "ppt", "pptx") ->
                    ExtractedMaterial.Failure(
                        ".$ext files require server-side document conversion. Export your slides/document as PDF or PNG, or paste the lesson text directly below — Project Echo never pretends an unreadable file was processed."
                    )
                else -> ExtractedMaterial.Failure(
                    "Unsupported file format ($fileName). Supported formats: PDF, JPG/PNG images, TXT/MD, or pasted text."
                )
            }
        } catch (e: Exception) {
            ExtractedMaterial.Failure(
                "Could not read selected file: ${e.localizedMessage ?: "unknown read error"}."
            )
        }
    }

    private fun extractPdf(
        context: Context,
        uri: Uri,
        fileName: String,
        fileSize: Long
    ): ExtractedMaterial {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: return ExtractedMaterial.Failure("Unable to open PDF file descriptor.")
        pfd.use { descriptor ->
            val renderer = try {
                PdfRenderer(descriptor)
            } catch (e: SecurityException) {
                return ExtractedMaterial.Failure(
                    "This PDF is password-protected and cannot be rendered locally."
                )
            } catch (e: Exception) {
                return ExtractedMaterial.Failure(
                    "Corrupted or unreadable PDF: ${e.localizedMessage ?: "invalid PDF structure"}."
                )
            }
            renderer.use { pdf ->
                val totalPages = pdf.pageCount
                if (totalPages <= 0) {
                    return ExtractedMaterial.Failure("This PDF contains zero readable pages.")
                }
                val pagesToRender = minOf(totalPages, MAX_PDF_PAGES_RENDERED)
                val bitmaps = mutableListOf<Bitmap>()
                for (i in 0 until pagesToRender) {
                    val page = pdf.openPage(i)
                    page.use { p ->
                        val scale = minOf(1.6f, MAX_BITMAP_DIM.toFloat() / max(p.width, p.height).coerceAtLeast(1))
                        val w = (p.width * scale).toInt().coerceAtLeast(1)
                        val h = (p.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(compressBitmapIfNeeded(bmp))
                    }
                }
                val note = if (totalPages > MAX_PDF_PAGES_RENDERED) {
                    "Rendered first $pagesToRender of $totalPages pages for OCR & visual formula extraction."
                } else {
                    "Rendered all $totalPages pages for multimodal AI OCR & diagram reading."
                }
                return ExtractedMaterial.Success(
                    fileName = fileName,
                    sourceType = "PDF",
                    textContent = "",
                    pageBitmaps = bitmaps,
                    pageCount = totalPages,
                    sizeBytes = fileSize,
                    note = note
                )
            }
        }
    }

    private fun extractImage(
        context: Context,
        uri: Uri,
        fileName: String,
        fileSize: Long
    ): ExtractedMaterial {
        val stream = context.contentResolver.openInputStream(uri)
            ?: return ExtractedMaterial.Failure("Unable to open image stream.")
        val raw = stream.use { BitmapFactory.decodeStream(it) }
            ?: return ExtractedMaterial.Failure("Unable to decode image file. Please choose a valid JPG or PNG.")
        val scaled = compressBitmapIfNeeded(raw)
        return ExtractedMaterial.Success(
            fileName = fileName,
            sourceType = "IMAGE",
            textContent = "",
            pageBitmaps = listOf(scaled),
            pageCount = 1,
            sizeBytes = fileSize,
            note = "Ready for multimodal OCR, handwritten notes, and diagram extraction."
        )
    }

    private fun extractText(
        context: Context,
        uri: Uri,
        fileName: String,
        fileSize: Long
    ): ExtractedMaterial {
        val stream = context.contentResolver.openInputStream(uri)
            ?: return ExtractedMaterial.Failure("Unable to open text file.")
        val text = stream.use { InputStreamReader(it, Charsets.UTF_8).readText() }.trim()
        if (text.isEmpty()) {
            return ExtractedMaterial.Failure("The selected text file is empty.")
        }
        return ExtractedMaterial.Success(
            fileName = fileName,
            sourceType = "TXT",
            textContent = text.take(25_000),
            pageBitmaps = emptyList(),
            pageCount = 1,
            sizeBytes = fileSize,
            note = "Extracted ${text.length} characters directly from UTF-8 file."
        )
    }

    private fun compressBitmapIfNeeded(source: Bitmap): Bitmap {
        val maxSide = max(source.width, source.height)
        val resized = if (maxSide > MAX_BITMAP_DIM) {
            val ratio = MAX_BITMAP_DIM.toFloat() / maxSide
            Bitmap.createScaledBitmap(
                source,
                (source.width * ratio).toInt().coerceAtLeast(1),
                (source.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }
        val out = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 78, out)
        val bytes = out.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: resized
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val name = c.getString(0)
                if (!name.isNullOrBlank()) return name
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "study_document" } ?: "study_document"
    }

    private fun resolveFileSize(context: Context, uri: Uri): Long {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) {
                return c.getLong(0)
            }
        }
        return 0L
    }
}
