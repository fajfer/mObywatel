// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2

package pl.gov.obywatel.android.documentprocessing

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.contentstream.PDFStreamEngine
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.ByteArrayOutputStream
import java.io.IOException
import pl.gov.obywatel.android.DiagnosticComponent
import pl.gov.obywatel.android.DiagnosticProtocol
import pl.gov.obywatel.android.DiagnosticStage
import pl.gov.obywatel.android.observeCommunication

/**
 * Reads the PDF text layer and page image XObjects before raster OCR.
 *
 * PDFBox image XObjects are decoded at their embedded pixel dimensions and
 * re-encoded losslessly as PNG for the DOCX package. Text is not OCR'd again.
 * Image placement is captured from the active graphics transformation matrix
 * while processing page content. Form XObjects are traversed by PDFStreamEngine,
 * so nested image invocations are included with their effective transformation.
 */
internal class PdfNativeLayerExtractor(
    context: Context,
    private val contentResolver: ContentResolver
) {
    private val appContext = context.applicationContext

    fun extract(uri: Uri, displayName: String?): EditableDocument {
        require(uri.scheme == "content") { "PDF musi pochodzić z importu SAF." }
        PDFBoxResourceLoader.init(appContext)
        val descriptor = observeCommunication(DiagnosticComponent.PDF, DiagnosticProtocol.LOCAL, DiagnosticStage.PDF_OPEN) {
            contentResolver.openInputStream(uri) ?: throw IOException("Nie można otworzyć źródłowego PDF.")
        }
        descriptor.use { input ->
            observeCommunication(DiagnosticComponent.PDF, DiagnosticProtocol.LOCAL, DiagnosticStage.PDF_OPEN) { PDDocument.load(input) }.use { pdf ->
                require(!pdf.isEncrypted) { "Zaszyfrowany PDF wymaga wcześniejszego odblokowania." }
                var totalExtractedImageBytes = 0L
                val pages = pdf.pages.mapIndexed { index, page ->
                    val pageNumber = index + 1
                    val cropBox = page.cropBox
                    val pageMapper = PdfPageCoordinateMapper(
                        cropBox = PdfPageRect(
                            left = cropBox.lowerLeftX,
                            bottom = cropBox.lowerLeftY,
                            right = cropBox.upperRightX,
                            top = cropBox.upperRightY
                        ),
                        rotationDegrees = page.rotation
                    )
                    val pageWidth = pageMapper.displayWidthPoints
                    val pageHeight = pageMapper.displayHeightPoints
                    val textStripper = PositionedPageTextStripper(
                        pageWidth = pageWidth,
                        pageHeight = pageHeight,
                        pageNumber = pageNumber
                    ).apply {
                        startPage = pageNumber
                        endPage = pageNumber
                        sortByPosition = true
                    }
                    observeCommunication(DiagnosticComponent.PDF, DiagnosticProtocol.LOCAL, DiagnosticStage.PDF_TEXT_LAYER) { textStripper.getText(pdf) }

                    val blocks = mutableListOf<DocumentBlock>()
                    blocks += textStripper.blocks

                    var order = blocks.size
                    var extractedImageBytes = 0L
                    val imageScanner = PageImagePlacementScanner(
                        pageMapper = pageMapper
                    ) { xObject, resourceName, bounds, quadrilateral ->
                        val bitmap = xObject.image
                        require(bitmap.width.toLong() * bitmap.height.toLong() <= MAX_IMAGE_PIXELS) {
                            "Obraz osadzony w PDF przekracza limit rozdzielczości."
                        }
                        val png = ByteArrayOutputStream().use { output ->
                            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                                "Nie udało się zakodować obrazu PDF."
                            }
                            output.toByteArray()
                        }
                        require(png.size <= MAX_IMAGE_BYTES) {
                            "Obraz osadzony w PDF przekracza limit 30 MB."
                        }
                        extractedImageBytes += png.size
                        totalExtractedImageBytes += png.size
                        require(extractedImageBytes <= MAX_PAGE_IMAGE_BYTES) {
                            "Łączny rozmiar grafik strony przekracza limit 50 MB."
                        }
                        require(totalExtractedImageBytes <= MAX_DOCUMENT_IMAGE_BYTES) {
                            "Łączny rozmiar grafik dokumentu przekracza limit 100 MB."
                        }
                        val id = "pdf-image-$pageNumber-$order"
                        blocks += ImageDocumentBlock(
                            id = id,
                            asset = DocumentImageAsset(
                                id = id,
                                fileName = "strona-$pageNumber-obraz-$order.png",
                                contentType = "image/png",
                                bytes = png,
                                pixelWidth = bitmap.width,
                                pixelHeight = bitmap.height
                            ),
                            bounds = bounds,
                            readingOrder = order,
                            quadrilateral = quadrilateral,
                            provenance = BlockProvenance(
                                origin = BlockOrigin.PDF_IMAGE,
                                provider = "pdfbox-android",
                                sourceObjectId = resourceName
                            )
                        )
                        order++
                    }
                    observeCommunication(DiagnosticComponent.PDF, DiagnosticProtocol.LOCAL, DiagnosticStage.PDF_IMAGE_LAYER) { imageScanner.processPage(page) }

                    EditablePage(
                        number = pageNumber,
                        widthPoints = pageWidth,
                        heightPoints = pageHeight,
                        blocks = blocks
                    )
                }
                return EditableDocument(
                    id = "pdf-${uri.lastPathSegment ?: "import"}",
                    title = displayName?.takeIf { it.isNotBlank() } ?: "Dokument PDF",
                    pages = pages
                )
            }
        }
    }
}


/**
 * Traverses page content streams (including nested Form XObjects) and captures
 * each image invocation with the active current transformation matrix.
 */
private class PageImagePlacementScanner(
    private val pageMapper: PdfPageCoordinateMapper,
    private val onImage: (PDImageXObject, String, DocumentBounds?, DocumentQuadrilateral?) -> Unit
) : PDFStreamEngine() {

    override fun processOperator(operator: Operator, operands: MutableList<COSBase>) {
        if (operator.name == "Do" && operands.isNotEmpty()) {
            val resourceName = operands[0] as? COSName
            val xObject = if (resourceName != null) getResources()?.getXObject(resourceName) else null
            if (xObject is PDImageXObject) {
                val corners = currentImageCorners()
                onImage(xObject, resourceName!!.name, pageMapper.bounds(corners), pageMapper.quadrilateral(corners))
            }
        }
        // The standard Do processor descends into Form XObjects. Keeping this
        // call is essential: it also discovers images nested inside forms.
        super.processOperator(operator, operands)
    }

    private fun currentImageCorners(): List<PdfPagePoint> = listOf(
        transformedPoint(0f, 0f),
        transformedPoint(1f, 0f),
        transformedPoint(0f, 1f),
        transformedPoint(1f, 1f)
    ).map { PdfPagePoint(it.x, it.y) }
}

/** Captures PDF text fragments with page-relative geometry for layout-aware export. */
private class PositionedPageTextStripper(
    private val pageWidth: Float,
    private val pageHeight: Float,
    private val pageNumber: Int
) : PDFTextStripper() {
    val blocks = mutableListOf<TextDocumentBlock>()

    override fun writeString(text: String, textPositions: MutableList<TextPosition>) {
        val value = text.trim()
        if (value.isEmpty() || textPositions.isEmpty()) return
        val left = textPositions.minOf { it.xDirAdj }.coerceIn(0f, pageWidth)
        val right = textPositions.maxOf { it.xDirAdj + it.widthDirAdj }.coerceIn(left, pageWidth)
        val top = textPositions.minOf { it.yDirAdj - it.heightDir }.coerceIn(0f, pageHeight)
        val bottom = textPositions.maxOf { it.yDirAdj }.coerceIn(top, pageHeight)
        val bounds = if (pageWidth > 0f && pageHeight > 0f) DocumentBounds(
            left = (left / pageWidth).coerceIn(0f, 1f),
            top = (top / pageHeight).coerceIn(0f, 1f),
            right = (right / pageWidth).coerceIn(0f, 1f),
            bottom = (bottom / pageHeight).coerceIn(0f, 1f)
        ) else null
        blocks += TextDocumentBlock(
            id = "pdf-text-$pageNumber-${blocks.size}",
            text = value,
            bounds = bounds,
            readingOrder = blocks.size,
            provenance = BlockProvenance(
                origin = BlockOrigin.PDF_TEXT_LAYER,
                provider = "pdfbox-android"
            )
        )
    }
}


private const val MAX_IMAGE_PIXELS = 40_000_000L
private const val MAX_IMAGE_BYTES = 30 * 1024 * 1024
private const val MAX_PAGE_IMAGE_BYTES = 50L * 1024L * 1024L
private const val MAX_DOCUMENT_IMAGE_BYTES = 100L * 1024L * 1024L
