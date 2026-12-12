// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: CC0-1.0

package pl.gov.obywatel.android

import pl.gov.obywatel.android.network.tor.TorClientSettingsScreen
import pl.gov.obywatel.android.network.tor.StudiaOnlineBulkDownloadScreen

import android.os.Bundle
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.util.UUID
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.roundToInt
import kotlin.math.abs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Image as ImageIcon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.gov.obywatel.android.ui.theme.ObywatelTheme
import pl.gov.obywatel.android.ui.identity.IdentityDocumentsScreen
import pl.gov.obywatel.android.ui.documents.DocumentsScreen
import pl.gov.obywatel.android.ui.documents.CredentialEditorLayout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import pl.gov.obywatel.android.ui.services.PublicServicesScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext



@Composable
internal fun GeneralDocumentOcrEditor(
    categoryId: String, fields: MutableMap<String, String>, context: Context,
    saveMessage: (String) -> Unit
) {
    GeneralDocumentOcrEditor(categoryId, fields, context, extraContent = {}, saveMessage = saveMessage)
}

@Composable
internal fun GeneralDocumentOcrEditor(
    categoryId: String, fields: MutableMap<String, String>, context: Context,
    extraContent: @Composable () -> Unit,
    saveMessage: (String) -> Unit
) {
    var processing by remember { mutableStateOf(false) }
    var recognizedText by remember { mutableStateOf(fields["${categoryId}OcrText"].orEmpty()) }
    var mappedCount by remember { mutableIntStateOf(0) }
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }
    val key = "${categoryId}OcrText"

    fun applyRecognizedText(rawText: String) {
        val raw = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString("\n")
        recognizedText = raw
        fields[key] = raw
        val suggestions = DocumentOcrParser.extract(categoryId, raw)
        var applied = 0
        suggestions.forEach { (field, value) ->
            if (value.isNotBlank() && fields[field].isNullOrBlank()) { fields[field] = value; applied++ }
        }
        mappedCount = applied
        saveMessage(DocumentOcrParser.resultMessage(raw, applied))
    }

    fun recognizeImage(uri: Uri) {
        processing = true
        runCatching { InputImage.fromFilePath(context, uri) }.onSuccess { image ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image).addOnSuccessListener { applyRecognizedText(it.text) }
                .addOnFailureListener { saveMessage("OCR nie powiódł się: ${it.localizedMessage ?: "błąd odczytu"}") }
                .addOnCompleteListener { recognizer.close(); processing = false }
        }.onFailure { processing = false; saveMessage("Nie można otworzyć obrazu: ${it.localizedMessage ?: "błąd pliku"}") }
    }

    fun recognizeVideo(uri: Uri, deleteAfterProcessing: Boolean) {
        processing = true
        Thread {
            val frames = mutableListOf<Bitmap>()
            val extractionError = runCatching {
                val retriever = android.media.MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val durationMs = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    require(durationMs > 0L) { "Nagranie jest puste albo ma nieprawidłowy format." }
                    val sampleCount = minOf(24, maxOf(1, (durationMs / 650L).toInt() + 1))
                    for (index in 0 until sampleCount) {
                        val timeUs = ((durationMs * index / sampleCount).coerceAtLeast(0L)) * 1000L
                        val original = retriever.getFrameAtTime(timeUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST)
                        if (original != null) {
                            val bitmap = if (original.width > 1800) {
                                val scaled = Bitmap.createScaledBitmap(original, 1800, (original.height * 1800f / original.width).toInt(), true)
                                if (scaled !== original) original.recycle()
                                scaled
                            } else original
                            frames.add(bitmap)
                        }
                    }
                } finally { retriever.release() }
                require(frames.isNotEmpty()) { "Nie udało się pobrać klatek z nagrania." }
            }.exceptionOrNull()

            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (extractionError != null) {
                    frames.forEach { if (!it.isRecycled) it.recycle() }
                    processing = false
                    if (deleteAfterProcessing) runCatching { context.contentResolver.delete(uri, null, null) }
                    pendingVideoUri = null
                    saveMessage("Nie można odczytać filmu: ${extractionError.localizedMessage ?: "błąd nagrania"}")
                    return@post
                }
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val recognizedParts = mutableListOf<String>()
                lateinit var processNextFrame: (Int) -> Unit
                processNextFrame = { index ->
                    if (index >= frames.size) {
                        recognizer.close()
                        frames.forEach { if (!it.isRecycled) it.recycle() }
                        applyRecognizedText(recognizedParts.flatMap { it.lines() }.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString("\n"))
                        processing = false
                        if (deleteAfterProcessing) runCatching { context.contentResolver.delete(uri, null, null) }
                        pendingVideoUri = null
                    } else {
                        val frame = frames[index]
                        recognizer.process(InputImage.fromBitmap(frame, 0))
                            .addOnSuccessListener { if (it.text.isNotBlank()) recognizedParts.add(it.text) }
                            .addOnFailureListener { /* Pojedyncza nieczytelna klatka nie przerywa analizy. */ }
                            .addOnCompleteListener { if (!frame.isRecycled) frame.recycle(); processNextFrame(index + 1) }
                    }
                }
                processNextFrame(0)
            }
        }.start()
    }

    fun recognizeTextFile(uri: Uri) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 5 * 1024 * 1024) { "Plik tekstowy przekracza limit 5 MB." }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: error("Nie można otworzyć pliku tekstowego.")
            require(bytes.isNotEmpty()) { "Plik tekstowy jest pusty." }
            runCatching {
                Charsets.UTF_8.newDecoder()
                    .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                    .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                    .decode(java.nio.ByteBuffer.wrap(bytes)).toString()
            }.getOrElse { String(bytes, java.nio.charset.Charset.forName("windows-1250")) }
        }.onSuccess { applyRecognizedText(it) }
            .onFailure { saveMessage("Nie można odczytać pliku tekstowego: ${it.localizedMessage ?: "błąd pliku"}") }
    }

    fun recognizePdf(uri: Uri) {
        processing = true
        Thread {
            val pages = mutableListOf<Bitmap>()
            var totalPages = 0
            val error = runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                    val renderer = android.graphics.pdf.PdfRenderer(descriptor)
                    try {
                        totalPages = renderer.pageCount
                        require(totalPages > 0) { "Dokument PDF nie zawiera stron." }
                        val pageLimit = minOf(totalPages, 10)
                        for (pageIndex in 0 until pageLimit) {
                            val page = renderer.openPage(pageIndex)
                            try {
                                val scale = minOf(1f, 1400f / maxOf(page.width, page.height))
                                val width = (page.width * scale).toInt().coerceAtLeast(1)
                                val height = (page.height * scale).toInt().coerceAtLeast(1)
                                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                page.render(bitmap, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                pages.add(bitmap)
                            } finally { page.close() }
                        }
                    } finally { renderer.close() }
                } ?: error("Nie można otworzyć pliku PDF.")
            }.exceptionOrNull()
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (error != null) {
                    pages.forEach { if (!it.isRecycled) it.recycle() }
                    processing = false
                    saveMessage("Nie można przetworzyć PDF: ${error.localizedMessage ?: "błąd dokumentu"}")
                    return@post
                }
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val recognizedPages = mutableListOf<String>()
                lateinit var processPage: (Int) -> Unit
                processPage = { index ->
                    if (index >= pages.size) {
                        recognizer.close()
                        pages.forEach { if (!it.isRecycled) it.recycle() }
                        applyRecognizedText(recognizedPages.joinToString("\n"))
                        if (totalPages > pages.size) saveMessage("OCR przetworzył pierwsze ${pages.size} z ${totalPages} stron PDF. Sprawdź tekst i w razie potrzeby podziel dokument.")
                        processing = false
                    } else {
                        val bitmap = pages[index]
                        recognizer.process(InputImage.fromBitmap(bitmap, 0))
                            .addOnSuccessListener { if (it.text.isNotBlank()) recognizedPages.add(it.text) }
                            .addOnFailureListener { /* Pojedyncza strona bez czytelnego tekstu nie przerywa analizy. */ }
                            .addOnCompleteListener { if (!bitmap.isRecycled) bitmap.recycle(); processPage(index + 1) }
                    }
                }
                processPage(0)
            }
        }.start()
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) recognizeImage(it) }
    val documentOcrPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else "" }.orEmpty()
            when {
                mime == "application/pdf" || name.endsWith(".pdf", true) -> recognizePdf(uri)
                mime.startsWith("text/") || name.substringAfterLast('.', "").lowercase() in setOf("txt", "csv", "md", "rtf", "xml") -> recognizeTextFile(uri)
                mime.startsWith("image/") || name.substringAfterLast('.', "").lowercase() in setOf("jpg", "jpeg", "png", "webp") -> recognizeImage(uri)
                else -> saveMessage("Wybierz PDF, JPG/PNG/WebP albo plik tekstowy.")
            }
        }
    }
    val cameraPhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            processing = true
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { applyRecognizedText(it.text) }
                .addOnFailureListener { saveMessage("OCR zdjęcia nie powiódł się: ${it.localizedMessage ?: "błąd odczytu"}") }
                .addOnCompleteListener {
                    recognizer.close()
                    if (!bitmap.isRecycled) bitmap.recycle()
                    processing = false
                }
        } else saveMessage("Fotografowanie dokumentu anulowano.")
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) recognizeVideo(it, false) }
    val videoCamera = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { captured ->
        val uri = pendingVideoUri
        if (captured && uri != null) recognizeVideo(uri, true) else {
            uri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
            pendingVideoUri = null
            saveMessage("Nagrywanie filmu anulowano.")
        }
    }

    CollapsibleGraphicSettingsSection("Odczyt dokumentu przez OCR") {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Możesz rozpoznać tekst ze zdjęcia, fotografii wykonanej aparatem, pliku PDF, pliku tekstowego albo filmu. OCR proponuje uzupełnienie pasujących pól; sprawdź każdą wartość. Odczyt PDF obejmuje maksymalnie 10 pierwszych stron. OCR nie potwierdza autentyczności dokumentu.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                OcrRoundAction("Nagraj film", Icons.Filled.Videocam, enabled = !processing) {
                    runCatching {
                        val file = File.createTempFile("document-ocr-video-", ".mp4", context.cacheDir)
                        androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.ocrfiles", file)
                    }.onSuccess { pendingVideoUri = it; videoCamera.launch(it) }
                        .onFailure { saveMessage("Nie można uruchomić kamery wideo: ${it.localizedMessage ?: "błąd przygotowania nagrania"}") }
                }
                OcrRoundAction("Film", Icons.Filled.VideoLibrary, enabled = !processing) {
                    videoPicker.launch("video/*")
                }
                OcrRoundAction("Plik / PDF", Icons.Filled.PictureAsPdf, enabled = !processing) {
                    documentOcrPicker.launch(arrayOf("application/pdf", "image/*", "text/plain", "text/*"))
                }
                OcrRoundAction("Aparat", Icons.Filled.PhotoCamera, enabled = !processing) {
                    cameraPhoto.launch(null)
                }
                OcrRoundAction("Zdjęcie", Icons.Filled.ImageIcon, enabled = !processing) {
                    photoPicker.launch("image/*")
                }
            }
            if (processing) Text("Analiza klatek filmu i uzupełnianie pól…", color = MaterialTheme.colorScheme.primary)
            if (mappedCount > 0) Text("Wstępnie uzupełniono $mappedCount pustych pól", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            if (recognizedText.isNotBlank()) {
                Text("Tekst rozpoznany z nagrania — sprawdź", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                Text(recognizedText, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
        extraContent()
    }
}
@Composable
private fun LoyaltyCardsEditor(
    fields: MutableMap<String, String>,
    context: Context,
    saveMessage: (String) -> Unit
) {
    val existingCount = (1..25).lastOrNull { n -> fields.keys.any { it.startsWith("loyalty$n") && fields[it].orEmpty().isNotBlank() } } ?: 0
    var cardCount by remember { mutableIntStateOf(maxOf(1, fields["loyaltyCardCount"]?.toIntOrNull() ?: existingCount)) }
    var selectedCard by remember { mutableIntStateOf(1) }
    var processing by remember { mutableStateOf(false) }
    val prefix = "loyalty$selectedCard"
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            processing = true
            // Obraz jest czytany bezpośrednio z URI dostawcy treści i przekazywany ML Kit.
            // Nie kopiujemy go do filesDir/cacheDir ani nie zapisujemy jego bajtów w ewidencji.
            val image = runCatching { InputImage.fromFilePath(context, uri) }
            image.onSuccess { input ->
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val scanner = BarcodeScanning.getClient()
                recognizer.process(input)
                    .addOnSuccessListener { text ->
                        val lines = text.textBlocks.flatMap { it.lines }.map { it.text.trim() }.filter { it.isNotBlank() }
                        if (lines.isNotEmpty()) {
                            if (fields["${prefix}Store"].isNullOrBlank()) fields["${prefix}Store"] = lines.first()
                            val numberCandidate = lines.firstOrNull { it.filter(Char::isDigit).length >= 6 }
                            if (numberCandidate != null && fields["${prefix}Number"].isNullOrBlank()) fields["${prefix}Number"] = numberCandidate.filter { it.isLetterOrDigit() }
                            fields["${prefix}OcrText"] = text.text
                        }
                    }
                    .addOnFailureListener { saveMessage("OCR nie odczytał tekstu: ${it.localizedMessage ?: "błąd"}") }
                    .addOnCompleteListener {
                        scanner.process(input)
                            .addOnSuccessListener { codes ->
                                codes.firstOrNull { it.format == Barcode.FORMAT_QR_CODE }?.rawValue?.let { fields["${prefix}Qr"] = it }
                                codes.firstOrNull { it.format != Barcode.FORMAT_QR_CODE }?.rawValue?.let { fields["${prefix}Barcode"] = it }
                            }
                            .addOnFailureListener { saveMessage("Odczyt kodu nie powiódł się: ${it.localizedMessage ?: "błąd"}") }
                            .addOnCompleteListener {
                                recognizer.close()
                                scanner.close()
                                processing = false
                                saveMessage("Zakończono odczyt zdjęcia. Sprawdź rozpoznane pola i zapisz dane.")
                            }
                    }
            }.onFailure {
                processing = false
                saveMessage("Nie można otworzyć zdjęcia: ${it.localizedMessage ?: "błąd pliku"}")
            }
        }
    }
    val liveScanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let { value ->
            if (result.formatName == BarcodeFormat.QR_CODE.name) fields["${prefix}Qr"] = value
            else fields["${prefix}Barcode"] = value
            saveMessage("Odczytano kod. Sprawdź dane i zapisz kartę.")
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Karty lojalnościowe sklepów", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        Text("Można prowadzić maksymalnie 25 kart. Dane można ręcznie poprawiać. Zdjęcie jest przetwarzane bez zapisywania pliku w pamięci aplikacji; zapisujesz wyłącznie sprawdzone dane tekstowe.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                if (cardCount < 25) {
                    cardCount += 1
                    fields["loyaltyCardCount"] = cardCount.toString()
                    selectedCard = cardCount
                    saveMessage("Dodano miejsce na kartę nr $cardCount. Zapisz zmiany.")
                } else saveMessage("Osiągnięto limit 25 kart.")
            }, enabled = cardCount < 25, modifier = Modifier.weight(1f)) { Text("Dodaj kartę ($cardCount/25)") }
            OutlinedButton(onClick = {
                val hasData = fields.keys.any { it.startsWith(prefix) && fields[it].orEmpty().isNotBlank() }
                if (hasData) {
                    val keys = fields.keys.filter { it.startsWith(prefix) }
                    keys.forEach { fields.remove(it) }
                    if (selectedCard == cardCount && cardCount > 1) {
                        cardCount -= 1
                        fields["loyaltyCardCount"] = cardCount.toString()
                        selectedCard = cardCount
                    }
                    saveMessage("Usunięto dane wybranej karty. Zapisz zmiany, aby zatwierdzić usunięcie.")
                } else saveMessage("Wybrana karta jest już pusta.")
            }, enabled = selectedCard <= cardCount, modifier = Modifier.weight(1f)) { Text("Usuń wybraną") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            (1..cardCount).forEach { n ->
                androidx.compose.material3.FilterChip(selected = selectedCard == n, onClick = { selectedCard = n }, label = { Text(n.toString()) })
            }
        }
        Text("Karta $selectedCard z $cardCount", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
        DemoDataField("${prefix}Store", "Sklep / marka", fields)
        DemoDataField("${prefix}Program", "Nazwa programu lojalnościowego", fields)
        DemoDataField("${prefix}Number", "Numer karty nadany przez sklep", fields)
        DemoDataField("${prefix}LocalId", "Lokalny numer ewidencyjny", fields)
        if (fields["${prefix}LocalId"].isNullOrBlank()) {
            OutlinedButton(onClick = {
                fields["${prefix}LocalId"] = "LOK-" + UUID.randomUUID().toString().replace("-", "").take(12).uppercase()
            }, modifier = Modifier.fillMaxWidth()) { Text("Wygeneruj lokalny numer ewidencyjny") }
        }
        DemoDataField("${prefix}Barcode", "Treść kodu kreskowego", fields)
        DemoDataField("${prefix}Qr", "Treść kodu QR", fields)
        DemoDataField("${prefix}Status", "Status karty", fields, "aktywna / nieaktywna")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { photoPicker.launch("image/*") }, modifier = Modifier.weight(1f)) { Text("OCR ze zdjęcia") }
            OutlinedButton(onClick = {
                val options = ScanOptions().setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
                    .setPrompt("Zeskanuj kod karty lojalnościowej").setBeepEnabled(false)
                liveScanner.launch(options)
            }, modifier = Modifier.weight(1f)) { Text("Skanuj kod") }
        }
        if (processing) Text("Odczytywanie obrazu…", color = MaterialTheme.colorScheme.primary)
        val barcodePayload = fields["${prefix}Barcode"].orEmpty().ifBlank { fields["${prefix}Number"].orEmpty() }
        val qrPayload = fields["${prefix}Qr"].orEmpty().ifBlank { fields["${prefix}Number"].orEmpty() }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val payload = fields["${prefix}Number"].orEmpty().ifBlank { fields["${prefix}LocalId"].orEmpty() }
                if (payload.isNotBlank()) fields["${prefix}Barcode"] = payload
                else saveMessage("Wpisz numer karty lub wygeneruj lokalny numer ewidencyjny.")
            }, modifier = Modifier.weight(1f)) { Text("Utwórz kod kreskowy") }
            OutlinedButton(onClick = {
                val payload = fields["${prefix}Number"].orEmpty().ifBlank { fields["${prefix}LocalId"].orEmpty() }
                if (payload.isNotBlank()) fields["${prefix}Qr"] = payload
                else saveMessage("Wpisz numer karty lub wygeneruj lokalny numer ewidencyjny.")
            }, modifier = Modifier.weight(1f)) { Text("Utwórz kod QR") }
        }
        LoyaltyGeneratedCodes(barcodePayload, qrPayload)
        if (fields["${prefix}OcrText"].orEmpty().isNotBlank()) {
            Text("Pełny tekst rozpoznany przez OCR", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            Text(fields["${prefix}OcrText"].orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        AdditionalInformationSection("Źródło i weryfikacja danych karty", fields, "loyaltyExtra",
            "OCR i skaner dostarczają propozycję danych, a nie potwierdzenie ich poprawności. Numer lokalny jest identyfikatorem tej ewidencji i nie jest numerem wydanym przez sklep.")
    }
}






@Composable
private fun ApplicationEntryFlow(onAppearanceChange: (ApplicationAppearance) -> Unit) {
    // Never persist an unlocked stage in the saved-state Bundle. A newly created
    // activity must re-enter the local access flow; handled configuration changes
    // continue to preserve the existing composition.
    var stage by remember { mutableIntStateOf(0) }
    // The welcome screen is the first in-app screen; do not show a separate
    // timed emblem-only intro before it.
    when (stage) {
        0 -> EntryWelcomeScreen(
            onStart = { stage = 1 },
            onSkip = { stage = 1 }
        )
        1 -> EntryLoginScreen(
            onDemo = { stage = 2 },
            onBack = { stage = 0 }
        )
        else -> HomeScreen(onAppearanceChange = onAppearanceChange)
    }
}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val launchTiming = DiagnosticUiTiming(DiagnosticStage.APP_ACTIVITY_COMPOSITION)
        launchTiming.begin()
        super.onCreate(savedInstanceState)
        // All routes share this window and may render personal information.
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            setRecentsScreenshotEnabled(false)
        }
        CommonsSvgRetryScheduler.ensureScheduled(this)
        runCatching { DocumentCatalogUpdateScheduler.schedule(this) }
        runCatching { AutomaticRecoveryStore.schedule(this); AutomaticRecoveryStore.request(this) }
        // Recover the persisted opt-in schedule after process/device restart.
        runCatching { LocalExpiryReminderScheduler.ensureScheduled(this) }
        lifecycleScope.launch(Dispatchers.IO) { reconcileCommonsDownloadState(applicationContext) }
        lifecycleScope.launch(Dispatchers.IO) { runCatching { JsonDocumentCatalog.synchronizeBuiltins(applicationContext) } }
        // Ten sam znak i tło są wyświetlane przez okno startowe oraz ekran powitalny.
        window.setBackgroundDrawableResource(R.drawable.splash_screen)
        ApplicationAppearanceStore.applyLauncherIcon(this, ApplicationAppearanceStore.load(this).launcherIcon)
        setContent {
            SideEffect { launchTiming.complete() }
            var appearance by remember { mutableStateOf(ApplicationAppearanceStore.load(this@MainActivity)) }
            ObywatelTheme(themeMode = appearance.theme) {
                CompositionLocalProvider(LocalApplicationAppearance provides appearance) {
                    ApplicationEntryFlow(onAppearanceChange = { updated ->
                        ApplicationAppearanceStore.save(this@MainActivity, updated)
                        appearance = updated
                    })
                }
            }
        }
    }
}

internal data class ServiceItem(
    val title: String,
    val subtitle: String,
    val icon: Int? = null,
    val fallbackIcon: ImageVector? = null,
    val category: String = "Pozostałe"
)

private val services = listOf(
    ServiceItem("Ewidencja QR przesyłek VAT", "Kody QR, skanowanie odbioru, raporty i eksport list", fallbackIcon = Icons.Filled.Description, category = "Dokumenty"),
    ServiceItem("Portfel", "Wszystkie dokumenty i ewidencje", icon = R.drawable.service_folder, fallbackIcon = Icons.Filled.CreditCard, category = "Dokumenty"),
    ServiceItem("Odpis z rejestru podmiotów", "Dane spółki, fundacji, kościoła i instytucji szkoleniowej", fallbackIcon = Icons.Filled.AccountBalance, category = "Rejestry"),
    ServiceItem("Polak za granicą", "Informacje konsularne", icon = R.drawable.mob_abroad, fallbackIcon = Icons.Filled.Public, category = "Transport"),
    ServiceItem("Płatności", "Usługi i opłaty", icon = R.drawable.mob_payments, fallbackIcon = Icons.Filled.Payments, category = "Sprawy urzędowe"),
    ServiceItem("Zdrowie", "Informacje zdrowotne", icon = R.drawable.mob_health, fallbackIcon = Icons.Filled.LocalHospital, category = "Zdrowie"),
    ServiceItem("eKarta Szczepień", "Książeczka szczepień i historia dawek", icon = R.drawable.service_prescription, fallbackIcon = Icons.Filled.HealthAndSafety, category = "Zdrowie"),
    ServiceItem("Dane dzieci", "Rodzinny rejestr danych i dokumentacji dzieci", fallbackIcon = Icons.Filled.AccountCircle, category = "Rodzina"),
    ServiceItem("Formularze dokumentów", "Akty i dokumenty cywilne — ewidencja i załączniki", icon = R.drawable.mob_document_check, fallbackIcon = Icons.Filled.Description, category = "Dokumenty"),
    ServiceItem("Dokumenty Rodowe", "Księgi, akty, rejestry i dokumenty Rodu", fallbackIcon = Icons.Filled.Fingerprint, category = "Rodzina"),
    ServiceItem("Dokumenty rejestru podmiotów", "Dokumenty firmowe i organizacyjne", fallbackIcon = Icons.Filled.AccountBalance, category = "Rejestry"),
    ServiceItem("Dokumenty Kościelne", "Dokumenty kościelne, liturgiczne i organizacyjne", fallbackIcon = Icons.Filled.AccountBalance, category = "Kościół i wspólnoty"),
    ServiceItem("Zasoby identyfikacji dokumentów", "Logo, godła, flagi, pieczęcie i tła dokumentów", fallbackIcon = Icons.Filled.Description, category = "Dokumenty"),
    ServiceItem("Dokumenty PDF i podpisy elektroniczne", "Import, przechowywanie i podgląd dokumentów PDF", fallbackIcon = Icons.Filled.Description, category = "Dokumenty"),
    ServiceItem("Transport", "Podróże i przejazdy", icon = R.drawable.mob_transport, fallbackIcon = Icons.Filled.Train, category = "Podróże"),
    ServiceItem("Mandaty", "Ewidencja i informacje", icon = R.drawable.mob_penalties, fallbackIcon = Icons.Filled.Description, category = "Kierowca i pojazdy"),
    ServiceItem("Sprawdź PESEL", "Informacje o numerze PESEL", icon = R.drawable.mob_pesel_check, fallbackIcon = Icons.Filled.Fingerprint, category = "Bezpieczeństwo"),
    ServiceItem("Zastrzeż PESEL", "Informacje o zastrzeżeniu", icon = R.drawable.mob_pesel_lock, fallbackIcon = Icons.Filled.Security, category = "Bezpieczeństwo"),
    ServiceItem("Bilety", "Bilety i przejazdy", icon = R.drawable.mob_ticket, fallbackIcon = Icons.Filled.ConfirmationNumber, category = "Podróże"),
    ServiceItem("Bezpieczeństwo", "Prywatność i ochrona", icon = R.drawable.mob_cyber_safety, fallbackIcon = Icons.Filled.Shield, category = "Bezpieczeństwo"),
    ServiceItem("Środowisko", "Informacje środowiskowe", icon = R.drawable.mob_environment, fallbackIcon = Icons.Filled.Public, category = "Środowisko"),
    ServiceItem("Ustawienia", "Preferencje i dane ewidencyjne", fallbackIcon = Icons.Filled.Settings),
    ServiceItem("Zaświadczenia", "Dokumenty i dane o uprawnieniach", fallbackIcon = Icons.Filled.Description),
    ServiceItem("Sprawy rodzinne", "Dane dotyczące spraw rodzinnych", fallbackIcon = Icons.Filled.AccountCircle, category = "Rodzina"),
    ServiceItem("Edukacja", "Ewidencja nauki i dokumentów edukacyjnych", fallbackIcon = Icons.Filled.Description, category = "Edukacja"),
    ServiceItem("Praca", "Informacje i dokumenty związane z pracą", fallbackIcon = Icons.Filled.Badge, category = "Praca"),
    ServiceItem("Finanse i podatki", "Informacje dotyczące finansów i podatków", fallbackIcon = Icons.Filled.Payments, category = "Finanse i podatki"),
    ServiceItem("Nieruchomości", "Ewidencja nieruchomości użytkownika", fallbackIcon = Icons.Filled.Home, category = "Nieruchomości"),
    ServiceItem("Prawo i obywatel", "Informacje obywatelskie i prawne", fallbackIcon = Icons.Filled.AccountBalance, category = "Prawo i obywatel"),
    ServiceItem("Kultura i dziedzictwo", "Katalog instytucji i wydarzeń", fallbackIcon = Icons.Filled.Public, category = "Kultura i dziedzictwo"),
    ServiceItem("Sport", "Aktywność i lokalne obiekty sportowe", fallbackIcon = Icons.Filled.HealthAndSafety, category = "Sport"),
    ServiceItem("Organizacje społeczne", "Katalog organizacji i inicjatyw", fallbackIcon = Icons.Filled.AccountCircle, category = "Organizacje społeczne"),
    ServiceItem("Kościół i wspólnoty", "Katalog wspólnot i instytucji religijnych", fallbackIcon = Icons.Filled.AccountBalance, category = "Kościół i wspólnoty"),
    ServiceItem("Pozostałe", "Więcej modułów", fallbackIcon = Icons.Filled.MoreHoriz)
)

private const val DOCUMENT_DISPLAY_PREFS = "document_display_preferences"
private const val DOCUMENT_DISPLAY_KEY_PREFIX = "placement_"
internal val documentDisplayOptions = (listOf(
    Triple("profile", "Dane osobowe profilu", R.drawable.lib_ic_account),
    Triple("contact_business_card", "Wizytówka kontaktowa z kodem QR", R.drawable.lib_ic_account),
    Triple("identity", "Dowód tożsamości", R.drawable.documents_identity_card),
    Triple("passport", "Dane paszportowe", R.drawable.documents_passport),
    Triple("registry", "Odpis z rejestru podmiotów", R.drawable.court_registry_icon),
    Triple("family", "Dokument rodowy", R.drawable.documents_family_record),
    Triple("parliament", "Legitymacja poselska", R.drawable.documents_deputy_legitimacy),
    Triple("fund_purpose_disposition", "Akt powierzenia środków Dyspozytorowi Celu", R.drawable.lib_ic_wallet),
    Triple("training", "Legitymacja kursanta", R.drawable.documents_course_legitimacy),
    Triple("student", "Legitymacja ucznia/studenta", R.drawable.tile_ic_student_outline),
    Triple("disability", "Orzeczenia i zaświadczenia", R.drawable.tile_ic_disability_outline),
    Triple("church", "Dokumenty kościelne", R.drawable.tile_ic_church_outline),
    Triple("civil", "Dokumenty cywilne", R.drawable.tile_ic_civil_outline),
    Triple("business", "Dokumenty firmowe i podmiotowe", R.drawable.tile_ic_business_outline),
    Triple("bank_accounts", "Konta bankowe", R.drawable.lib_ic_wallet),
    Triple("rod_bank_accounts", "Rachunki bankowe Rodu", R.drawable.lib_ic_wallet),
    Triple("entity_bank_accounts", "Rachunki bankowe podmiotów", R.drawable.lib_ic_wallet),
    ) + paymentAccountDocumentTargets().map { (id, title, _) -> Triple(id, title, R.drawable.lib_ic_wallet) } + listOf(
    Triple("vaccines", "Książeczka szczepień WHO", R.drawable.lib_ic_medical_record),
    Triple("signed_pdf", "Dokumenty PDF i podpisy", R.drawable.lib_ic_document_signed),
    Triple("receipts", "Rachunki", R.drawable.lib_ic_document_signed),
    Triple("payment_transactions", "Rachunki płatnicze", R.drawable.lib_ic_wallet),
    Triple("imported", "Dokumenty własne — pliki", R.drawable.lib_ic_folder),
    Triple("children", "Dokumentacja dzieci", R.drawable.family),
    Triple("branding", "Zasoby identyfikacji dokumentów", R.drawable.lib_ic_image),
    Triple("loyalty", "Karty lojalnościowe sklepów", R.drawable.lib_ic_credit_card),
    Triple("birth_extract", "Akt urodzenia", R.drawable.civic_service_illustration),
    Triple("marriage_extract", "Akt małżeństwa", R.drawable.civic_service_illustration),
    Triple("death_extract", "Odpis aktu zgonu", R.drawable.civic_service_illustration),
    Triple("large_family", "Karta Dużej Rodziny", R.drawable.family),
    Triple("blood_donor", "Legitymacja Honorowego Dawcy Krwi", R.drawable.lib_ic_medical_record),
    Triple("disability_card", "Legitymacja osoby z niepełnosprawnością", R.drawable.documents_medical_certificates),
    Triple("international_medical_certificate", "International Medical Certificate", R.drawable.documents_medical_certificates),
    Triple("foreign_prescription", "Recepta zagraniczna", R.drawable.documents_medical_certificates),
    Triple(INTERNATIONAL_DONATION_WORSHIP_ID, "Międzynarodowa darowizna na cele kultu religijnego", R.drawable.tile_ic_church_outline),
    Triple(INTERNATIONAL_DONATION_NGO_ID, "Międzynarodowa darowizna na rzecz organizacji pozarządowej", R.drawable.lib_ic_building),
    Triple(INTERNATIONAL_DONATION_PERSON_ID, "Międzynarodowa darowizna na rzecz osoby fizycznej", R.drawable.lib_ic_account),
    Triple(DonationLedgerCatalog.PERSON, "Ewidencja darowizn osoby fizycznej", R.drawable.lib_ic_account),
    Triple(DonationLedgerCatalog.FOUNDATION, "Ewidencja darowizn fundacji", R.drawable.lib_ic_building),
    Triple(DonationLedgerCatalog.ASSOCIATION, "Ewidencja darowizn stowarzyszenia", R.drawable.lib_ic_building),
    Triple(DonationLedgerCatalog.CHURCH, "Ewidencja darowizn Kościoła", R.drawable.tile_ic_church_outline),
    Triple("vehicle_registration", "Dowód rejestracyjny pojazdu", R.drawable.mob_transport),
    Triple("insurance_vehicle", "Ubezpieczenie OC pojazdu", R.drawable.lib_ic_document),
    Triple("insurance_professional", "Ubezpieczenie OC zawodowe", R.drawable.lib_ic_document),
    Triple("insurance_private", "Ubezpieczenie OC w życiu prywatnym", R.drawable.lib_ic_document),
    Triple("insurance_business", "Ubezpieczenie OC działalności", R.drawable.lib_ic_document),
    Triple("criminal_record", "Zaświadczenie o niekaralności", R.drawable.lib_ic_lock),
    Triple("mission_travel", "Dokument podróży służbowej / misyjnej", R.drawable.church_communities),
    Triple("ehic", "Europejska Karta Ubezpieczenia Zdrowotnego", R.drawable.lib_ic_medical_record),
    Triple("eu_education", "Zaświadczenie o zgodności kwalifikacji z UE", R.drawable.education),
    Triple("church_bishop", "Dokument godności biskupiej", R.drawable.church_communities),
    Triple("church_archbishop", "Dokument godności arcybiskupiej", R.drawable.church_communities),
    Triple("church_cardinal", "Dokument godności kardynalskiej", R.drawable.church_communities),
    Triple("church_abbot", "Dokument godności opackiej", R.drawable.church_communities),
    Triple("church_minister", "Dokument posługi kościelnej", R.drawable.church_communities),
    Triple("church_missionary", "Dokument posługi misyjnej", R.drawable.church_communities),
    Triple("professional", "Dokumenty kwalifikacji zawodowych", R.drawable.work),
    Triple("professional_medical", "Kwalifikacje medyczne", R.drawable.work),
    Triple("professional_education", "Kwalifikacje edukacyjne", R.drawable.education),
    Triple("professional_therapeutic", "Kwalifikacje terapeutyczne", R.drawable.work),
    Triple("professional_other", "Pozostałe kwalifikacje zawodowe", R.drawable.work),
    Triple("organization_foundation", "Dokumenty fundacji", R.drawable.lib_ic_building),
    Triple("organization_church", "Dokumenty Kościoła / wspólnoty", R.drawable.church_communities),
    Triple("organization_company", "Dokumenty przedsiębiorstwa", R.drawable.lib_ic_building),
    Triple("organization_association", "Dokumenty stowarzyszenia", R.drawable.lib_ic_building),
    Triple("entity", "Dokumenty organizacji i podmiotów", R.drawable.lib_ic_building),
    Triple("official", "Pozostałe dokumenty urzędowe", R.drawable.lib_ic_document),
    Triple("common_rights_statement", "Oświadczenie o korzystaniu ze wspólnych praw i wolności", R.drawable.lib_ic_document),
    Triple("common_rights_petition", "Petycja, wniosek lub skarga", R.drawable.lib_ic_document),
    Triple("common_rights_public_information", "Wniosek o udostępnienie informacji publicznej", R.drawable.lib_ic_document),
    Triple("common_rights_social_initiative", "Dokumentacja inicjatywy obywatelskiej lub społecznej", R.drawable.lib_ic_document),
    Triple("common_rights_cooperation", "Porozumienie lub deklaracja współpracy", R.drawable.lib_ic_document),
    Triple("common_rights_notice", "Zawiadomienie lub zgłoszenie", R.drawable.lib_ic_document),
    Triple("common_rights_self_determination_declaration", "Oświadczenie o samostanowieniu i odpowiedzialności cywilnej", R.drawable.lib_ic_document),
    Triple("common_rights_self_limitation", "Deklaracja dobrowolnego samoograniczenia", R.drawable.lib_ic_document),
    Triple("common_rights_third_party_safeguards", "Oświadczenie o poszanowaniu praw osób trzecich i bezpieczeństwa publicznego", R.drawable.lib_ic_document),
    Triple("common_rights_accessibility_needs", "Oświadczenie o szczególnych potrzebach i racjonalnych usprawnieniach", R.drawable.lib_ic_document),
    Triple("common_rights_faith_conscience_declaration", "Oświadczenie woli, sumienia i motywacji religijnej", R.drawable.lib_ic_document),
    Triple("common_rights_declaration_of_will", "Oświadczenie woli z klauzulą prawdziwości i odpowiedzialności", R.drawable.lib_ic_document),
    Triple("common_rights_nonparliamentary_mandate", "Zaświadczenie ewidencyjne o deklarowanym mandacie nieparlamentarnym", R.drawable.lib_ic_document),
    Triple("common_rights_civil_service_legitimacy", "Legitymacja uczestnika dobrowolnej służby cywilnej lub społecznej", R.drawable.lib_ic_document),
    Triple("common_rights_personal_integrity_certificate", "Zaświadczenie o przyjętych zasadach osobistej odpowiedzialności", R.drawable.lib_ic_document),
    Triple("common_rights_integrated_declaration_of_will", "Zintegrowane oświadczenie woli i odpowiedzialności cywilnej", R.drawable.lib_ic_document),
    Triple("common_rights_unified_family_and_civic_declaration", "Całościowe oświadczenie woli, tożsamości osobistej i rodowej oraz odpowiedzialności cywilnej", R.drawable.lib_ic_document),
    Triple("military_book", "Książeczka wojskowa", R.drawable.tile_ic_armed_service_outline),
    Triple("martial_arts", "Legitymacja sztuk walki", R.drawable.tile_ic_armed_service_outline),
    Triple("shooting_sport", "Legitymacja strzelecka i sportowa", R.drawable.tile_ic_armed_service_outline),
    Triple("archery", "Legitymacja łucznicza", R.drawable.tile_ic_armed_service_outline),
    Triple("tactical_training", "Certyfikaty szkolenia taktycznego", R.drawable.tile_ic_armed_service_outline),
    Triple("survival_training", "Certyfikaty surwiwalu i ratownictwa terenowego", R.drawable.tile_ic_armed_service_outline),
    Triple("security_guard", "Legitymacja i kwalifikacje ochroniarskie", R.drawable.tile_ic_armed_service_outline),
    Triple("defense_training", "Dokumenty szkolenia obronnego", R.drawable.tile_ic_armed_service_outline),
    Triple("historical_reenactment", "Legitymacja członka grupy rekonstrukcji historycznej", R.drawable.tile_ic_armed_service_outline),
    Triple("reenactment_qualification", "Certyfikat kwalifikacji rekonstruktora", R.drawable.tile_ic_armed_service_outline),
    Triple("reenactment_event", "Karta uczestnictwa w wydarzeniu historycznym", R.drawable.tile_ic_armed_service_outline)
) + documentBrandTargets
    .filterNot { (id, _) -> listOf(
        "profile", "identity", "passport", "registry", "family", "parliament", "training", "student",
        "disability", "church", "civil", "business", "bank_accounts", "vaccines", "signed_pdf",
        "imported", "children", "branding", "loyalty", "birth_extract", "marriage_extract",
        "death_extract", "large_family", "blood_donor", "disability_card", "vehicle_registration",
        "insurance_vehicle", "insurance_professional", "insurance_private", "insurance_business",
        "criminal_record", "mission_travel", "ehic", "eu_education", "church_bishop",
        "church_archbishop", "church_cardinal", "church_abbot", "church_minister",
        "church_missionary", "professional", "professional_medical", "professional_education",
        "professional_therapeutic", "professional_other", "organization_foundation",
        "organization_church", "organization_company", "organization_association", "entity", "official"
    ).contains(id) }
    .map { (id, title) ->
        val icon = when {
            id.startsWith("church_") || id == "church" -> R.drawable.tile_ic_church_outline
            id.startsWith("rod_") || id == "family" -> R.drawable.documents_family_record
            id.startsWith("entity_") || id.startsWith("organization_") || id == "entity" || id == "business" -> R.drawable.lib_ic_building
            id.startsWith("professional_") || id == "professional" -> R.drawable.work
            id.startsWith("insurance_") || id == "official" -> R.drawable.lib_ic_document
            else -> R.drawable.lib_ic_document
        }
        Triple(id, title, icon)
    }
 + churchGraphicDocumentTargets().map { (id, title) -> Triple(id, title, R.drawable.tile_ic_church_outline) } +
    familyEntityGraphicDocumentTargets().map { (id, title) ->
        Triple(id, title, if (id.startsWith("rod_")) R.drawable.documents_family_record else R.drawable.lib_ic_building)
    } +
    officialGraphicDocumentTargets().map { (id, title) -> Triple(id, title, R.drawable.lib_ic_document) } +
    privateSourceRecords.map { Triple(it.id, it.title, if (it.id == MINISTRY_RECORD_ID) R.drawable.tile_ic_church_outline else R.drawable.lib_ic_document) }
).distinctBy { it.first }

internal fun documentVisibilityGroup(id: String): String = when {
    id == "civic_intervention_cost_agreement" -> "Służba społeczna"
    id == MINISTRY_RECORD_ID -> "Służba kościelna"
    id.startsWith("migration_") -> MIGRATION_GROUP
    id.startsWith("construction_") -> "służba budownictwu"
    id.startsWith("higher_ed_") -> HIGHER_EDUCATION_GROUP
    id.startsWith("vat_") -> "Służba VAT"
    id.startsWith("un_") || id.startsWith("who_") || id.startsWith("ohchr_") || id.startsWith("nations_") -> "Służba międzynarodowa"
    id.startsWith("common_rights_") -> "Bez szczególnej formy prawnej"
    id == "contact_business_card" -> "Służba zawodowa"
    id == "fund_purpose_disposition" -> "Służba państwowa"
    id == "financial_service" || DonationLedgerCatalog.find(id) != null -> "Służba finansowa"
    id == "payment_account_foundation" -> "Służba fundacyjna"
    id == "payment_account_association" -> "Służba stowarzyszeniowa"
    id == "payment_account_church" -> "Służba kościelna"
    id == "payment_account_business" -> "Służba gospodarcza"
    id == "payment_account_person" -> "Służba osobista"
    id == INTERNATIONAL_DONATION_WORSHIP_ID -> "Służba kościelna"
    id == INTERNATIONAL_DONATION_NGO_ID -> "Służba społeczna"
    id == INTERNATIONAL_DONATION_PERSON_ID -> "Służba cywilna"
    DonationLedgerCatalog.find(id) != null -> DonationLedgerCatalog.find(id)!!.group
    id == "icvp" -> "Służba zdrowotna"
    id == "medical_summary" -> "Służba zdrowotna"
    id == "allergy_card" -> "Służba zdrowotna"
    id == "medication_card" -> "Służba zdrowotna"
    id == "fit_to_travel" -> "Służba zdrowotna"
    id == "fit_to_fly" -> "Służba zdrowotna"
    id == "rehabilitation_report" -> "Służba zdrowotna"
    id == "functional_report" -> "Służba zdrowotna"
    id == "disability_opinion" -> "Służba zdrowotna"
    id == "eu_parking_card" -> "Służba zdrowotna"
    id == "prc" -> "Służba zdrowotna"
    id == "s1" -> "Służba zdrowotna"
    id == "s2" -> "Służba zdrowotna"
    id == "s3" -> "Służba zdrowotna"
    id == "da1" -> "Służba zdrowotna"
    id == "cross_border_prescription" -> "Służba zdrowotna"
    id == "refund_claim" -> "Służba zdrowotna"
    id == "a1" -> "Służba finansowa"
    id == "u1" -> "Służba finansowa"
    id == "u2" -> "Służba finansowa"
    id == "epc" -> "Służba zawodowa"
    id == "good_standing" -> "Służba zawodowa"
    id == "professional_status" -> "Służba zawodowa"
    id == "qualification_recognition" -> "Służba zawodowa"
    id == "diploma" -> "Służba zawodowa"
    id == "education_certificate" -> "Służba zawodowa"
    id == "diploma_supplement" -> "Służba zawodowa"
    id == "birth_certificate" -> "Służba cywilna"
    id == "marriage_certificate" -> "Służba cywilna"
    id == "death_certificate" -> "Służba cywilna"
    id == "marital_status" -> "Służba cywilna"
    id == "capacity_to_marry" -> "Służba cywilna"
    id == "residence_certificate" -> "Służba cywilna"
    id == "citizenship_certificate" -> "Służba cywilna"
    id == "life_certificate" -> "Służba cywilna"
    id == "criminal_record_foreign" -> "Służba cywilna"
    id == "divorce_decree" -> "Służba cywilna"
    id == "adoption_certificate" -> "Służba cywilna"
    id == "parentage_certificate" -> "Służba cywilna"
    id == "international_driving_permit" -> "Służba osobista"
    id == "travel_document" -> "Służba osobista"
    id == "residence_card" -> "Służba osobista"
    id == "passport_record" -> "Służba osobista"
    id == "vatican_passport_ordinary" -> "Służba osobista"
    id == "holy_see_passport_diplomatic" -> "Służba osobista"
    id == "holy_see_passport_service" -> "Służba osobista"
    id == "holy_see_passport_temporary_service" -> "Służba osobista"
    id == "vatican_citizenship_certificate" -> "Służba cywilna"
    id == "ecclesiastical_baptism_certificate" -> "Służba kościelna"
    id == "ecclesiastical_marriage_certificate" -> "Służba kościelna"
    id == "ecclesiastical_death_certificate" -> "Służba kościelna"
    id == "canonical_status_certificate" -> "Służba kościelna"
    id == "clerical_ordination_certificate" -> "Służba kościelna"
    id == "apostolic_nunciature_credential" -> "Służba kościelna"
    id in armedServiceDocumentIds || id == "military" || id.startsWith("military_") -> "Służba zbrojna"
    id.startsWith("service_record_") || id.startsWith("police_") || id.startsWith("fire_") ||
        id.startsWith("border_") || id.startsWith("prison_") || id.startsWith("customs_") ||
        id.startsWith("special_") || id.startsWith("protective_") || id.startsWith("local_") ||
        id.startsWith("constitutional_") || id.startsWith("diplomatic_") -> "Służba państwowa"
    id.startsWith("civil_service_") || id.startsWith("civil_tax_") ||
        id.startsWith("civil_government_") || id.startsWith("civil_voivodeship_") ||
        id.startsWith("justice_") || id.startsWith("inspection_") -> "Służba cywilna"
    id.startsWith("rescue_") -> "Służba zdrowotna"
    id.startsWith("education_") -> "Służba zawodowa"
    id in setOf("profile", "identity", "passport") -> "Służba osobista"
    id == "church" || id.startsWith("church_") || id == "organization_church" ||
        id == "mission_travel" || churchGraphicDocumentTargets().any { it.first == id } -> "Służba kościelna"
    id == "family" || (id.startsWith("rod_") && id != "rod_bank_accounts") || id == "large_family" -> "Służba rodowa"
    id in setOf("financial_service", "bank_accounts", "rod_bank_accounts", "entity_bank_accounts", "payment_transactions") ||
        id.startsWith("payment_account_") || id.startsWith("insurance_") || id.startsWith("donation_ledger_") ||
        id in setOf(INTERNATIONAL_DONATION_WORSHIP_ID, INTERNATIONAL_DONATION_NGO_ID, INTERNATIONAL_DONATION_PERSON_ID) -> "Służba finansowa"
    id.startsWith("service_foundation_") -> "Służba fundacyjna"
    id.startsWith("service_business_") -> "Służba gospodarcza"
    id.startsWith("service_association_") -> "Służba stowarzyszeniowa"
    id in setOf("org_president", "org_general_director", "org_regional_director", "org_county_director", "org_local_representative", "org_general_secretary", "org_treasurer", "org_ambassador", "org_foreign_representative", "org_proxy", "org_delegate") -> "Służba gospodarcza"
    id in setOf("org_members_rights_ombudsman", "org_patient_ombudsman", "org_family_ombudsman", "civil_mediator", "civil_arbitrator", "civil_social_caretaker", "civil_org_curator") -> "Służba cywilna"
    id in setOf("civil_expert", "civil_appraiser", "civil_auditor", "civil_internal_inspector", "civil_controller", "civil_consultant") -> "Służba zawodowa"
    id == "civil_rescuer" -> "Służba zdrowotna"
    id == "parliament" || id in setOf("mayor", "village_head", "county_starosta", "citizen_record", "ombudsman", "children_ombudsman", "patient_ombudsman", "pretrial_mediator", "milicja_officer", "foreign_service_member", "diplomat", "consul", "ambassador", "foreign_mission_head", "consular_employee", "inspector") -> "Służba państwowa"
    id.startsWith("foundation_care_") || id == "foundation_farm_work_incapacity_certificate" || id == "organization_foundation" -> "Służba fundacyjna"
    id == "organization_association" -> "Służba stowarzyszeniowa"
    id == "organization_company" || id == "business" || id == "entity" || id == "registry" ||
        id.startsWith("entity_") || id.startsWith("organization_") -> "Służba gospodarcza"
    id == "professional" || id.startsWith("professional_") ||
        id in setOf("training", "student", "eu_education") -> "Służba zawodowa"
    id in setOf("disability", "disability_card", "blood_donor", "ehic", "vaccines", "children", "international_medical_certificate", "foreign_prescription") -> "Służba zdrowotna"
    id == "civil" || id in setOf(
        "birth_extract", "marriage_extract", "death_extract", "criminal_record",
        "vehicle_registration", "official"
    ) || officialGraphicDocumentTargets().any { it.first == id } -> "Służba cywilna"
    id in setOf("imported", "signed_pdf", "receipts", "branding", "loyalty", "loyalty_cards") ||
        documentBrandTargets.any { it.first == id } -> "Zasoby i dokumenty własne"
    else -> "Służba osobista"
}
internal val documentVisibilityGroupOrder = listOf(
    "Bez szczególnej formy prawnej", "Służba osobista", "Służba rodowa", "Służba cywilna", "Służba państwowa",
    "Służba kościelna", "Służba międzynarodowa", MIGRATION_GROUP, "Służba zbrojna", "Służba zawodowa", HIGHER_EDUCATION_GROUP, "służba budownictwu",
    "Służba fundacyjna", "Służba gospodarcza", "Służba stowarzyszeniowa", "Służba społeczna",
    "Służba finansowa", "Służba VAT", "Służba zdrowotna", "Zasoby i dokumenty własne"
)
private fun documentGroupIconResource(group: String): Int = when (group) {
    "Bez szczególnej formy prawnej" -> R.drawable.lib_ic_document
    "Służba osobista" -> R.drawable.lib_ic_account
    "Służba rodowa" -> R.drawable.lib_ic_group
    "Służba cywilna", "Służba państwowa" -> R.drawable.tile_ic_civil_outline
    "Służba kościelna" -> R.drawable.tile_ic_church_outline
    "Służba zbrojna" -> R.drawable.tile_ic_armed_service_outline
    "służba budownictwu" -> R.drawable.tile_ic_business_outline
    "Służba zawodowa", HIGHER_EDUCATION_GROUP -> R.drawable.tile_ic_student_outline
    "Służba fundacyjna", "Służba gospodarcza", "Służba stowarzyszeniowa", "Służba społeczna" -> R.drawable.tile_ic_business_outline
    "Służba finansowa" -> R.drawable.lib_ic_wallet
    "Służba zdrowotna" -> R.drawable.tile_ic_disability_outline
    "Służba międzynarodowa", MIGRATION_GROUP -> R.drawable.lib_ic_document
    "Zasoby i dokumenty własne" -> R.drawable.lib_ic_folder
    else -> R.drawable.lib_ic_document
}
private val armedServiceDocumentIds = setOf(
    "military_book", "martial_arts", "shooting_sport", "archery",
    "tactical_training", "survival_training", "security_guard", "defense_training",
    "historical_reenactment", "reenactment_qualification", "reenactment_event"
)
internal val defaultDocumentPlacements = documentDisplayOptions.associate { (id, _, _) ->
    id to when {
        id in setOf("identity", MINISTRY_RECORD_ID, "payment_transactions", "receipts") -> "dashboard"
        else -> "hidden"
    }
}
private const val DOCUMENT_VISIBILITY_MIGRATION_KEY = "minimal_dashboard_visibility_v2"
private const val DOCUMENT_CARD_STYLE_KEY = "document_card_style"
private fun loadDocumentCardStyle(context: Context): String =
    context.getSharedPreferences(DOCUMENT_DISPLAY_PREFS, Context.MODE_PRIVATE)
        .getString(DOCUMENT_CARD_STYLE_KEY, "large")?.takeIf { it in setOf("large", "small", "list") } ?: "large"
private fun saveDocumentCardStyle(context: Context, style: String) {
    require(style in setOf("large", "small", "list")) { "Nieprawidłowy układ kafelków dokumentów." }
    check(context.getSharedPreferences(DOCUMENT_DISPLAY_PREFS, Context.MODE_PRIVATE)
        .edit().putString(DOCUMENT_CARD_STYLE_KEY, style).commit()) {
        "Nie udało się zapisać układu kafelków dokumentów."
    }
}

private const val DOCUMENT_DEFAULT_ICON_KEY = "default_document_icon"
private const val DOCUMENT_ICON_OVERRIDE_PREFIX = "document_icon_"
private val documentIconChoices = listOf(
    "lib_ic_document" to "Dokument",
    "lib_ic_account" to "Osoba",
    "lib_ic_credit_card" to "Karta",
    "lib_ic_folder" to "Folder",
    "lib_ic_medical_record" to "Dokument medyczny",
    "lib_ic_school" to "Edukacja",
    "lib_ic_building" to "Budynek",
    "lib_ic_wallet" to "Portfel",
    "lib_ic_fingerprint" to "Odcisk palca",
    "lib_ic_flag" to "Flaga",
    "documents_identity_card" to "Dowód tożsamości",
    "documents_passport" to "Paszport",
    "documents_family_record" to "Dokument rodowy",
    "documents_student_legitimacy" to "Legitymacja uczniowska",
    "tile_ic_student_outline" to "Legitymacja ucznia/studenta",
    "tile_ic_disability_outline" to "Orzeczenia i zaświadczenia",
    "tile_ic_church_outline" to "Dokumenty kościelne",
    "tile_ic_civil_outline" to "Dokumenty cywilne",
    "tile_ic_business_outline" to "Dokumenty firmowe i podmiotowe",
    "tile_ic_armed_service_outline" to "Służba zbrojna"
)
private fun loadDefaultDocumentIcon(context: Context): String =
    context.getSharedPreferences(DOCUMENT_DISPLAY_PREFS, Context.MODE_PRIVATE)
        .getString(DOCUMENT_DEFAULT_ICON_KEY, "automatic")
        ?.takeIf { it == "automatic" || documentIconChoices.any { choice -> choice.first == it } }
        ?: "automatic"
private fun saveDefaultDocumentIcon(context: Context, value: String) {
    require(value == "automatic" || documentIconChoices.any { it.first == value })
    check(context.getSharedPreferences(DOCUMENT_DISPLAY_PREFS, Context.MODE_PRIVATE)
        .edit().putString(DOCUMENT_DEFAULT_ICON_KEY, value).commit()) {
        "Nie udało się zapisać domyślnej ikony dokumentów."
    }
}
private fun loadDocumentIconOverrides(context: Context): Map<String, String> {
    val prefs = context.getSharedPreferences(DOCUMENT_DISPLAY_PREFS, Context.MODE_PRIVATE)
    return documentDisplayOptions.mapNotNull { (id, _, _) ->
        prefs.getString(DOCUMENT_ICON_OVERRIDE_PREFIX + id, null)
            ?.takeIf { selected -> documentIconChoices.any { it.first == selected } }
            ?.let { id to it }
    }.toMap()
}
private fun saveDocumentIconOverrides(context: Context, values: Map<String, String>) {
    val editor = context.getSharedPreferences(DOCUMENT_DISPLAY_PREFS, Context.MODE_PRIVATE).edit()
    documentDisplayOptions.forEach { (id, _, _) ->
        val value = values[id]
        if (value.isNullOrBlank()) editor.remove(DOCUMENT_ICON_OVERRIDE_PREFIX + id)
        else {
            require(documentIconChoices.any { it.first == value }) { "Nieprawidłowa ikona dokumentu: $id" }
            editor.putString(DOCUMENT_ICON_OVERRIDE_PREFIX + id, value)
        }
    }
    check(editor.commit()) { "Nie udało się zapisać indywidualnych ikon dokumentów." }
}
private fun resolveDocumentIconResource(
    context: Context,
    documentId: String,
    defaultIcon: String,
    overrides: Map<String, String>
): Int {
    val selected = overrides[documentId] ?: defaultIcon
    if (selected != "automatic") {
        context.resources.getIdentifier(selected, "drawable", context.packageName)
            .takeIf { it != 0 }?.let { return it }
    }
    return documentDisplayOptions.firstOrNull { it.first == documentId }?.third
        ?: R.drawable.lib_ic_document
}
private fun loadDocumentPlacements(context: Context): Map<String, String> {
    val prefs = context.getSharedPreferences(DOCUMENT_DISPLAY_PREFS, Context.MODE_PRIVATE)
    if (!prefs.getBoolean(DOCUMENT_VISIBILITY_MIGRATION_KEY, false)) {
        // One-time reset of visibility only; stored document data is untouched.
        // Subsequent manual visibility choices are preserved.
        val editor = prefs.edit()
        defaultDocumentPlacements.forEach { (id, placement) ->
            editor.putString(DOCUMENT_DISPLAY_KEY_PREFIX + id, placement)
        }
        editor.putBoolean(DOCUMENT_VISIBILITY_MIGRATION_KEY, true)
        check(editor.commit()) { "Nie udało się zastosować domyślnej widoczności dokumentów." }
    }
    return documentDisplayOptions.associate { (id, _, _) ->
        val savedPlacement = prefs.getString(DOCUMENT_DISPLAY_KEY_PREFIX + id, null)
            ?: if (id == "loyalty") prefs.getString(DOCUMENT_DISPLAY_KEY_PREFIX + "loyalty_cards", null) else null
        id to (savedPlacement ?: defaultDocumentPlacements[id] ?: "hidden")
    }
}
private fun saveDocumentPlacements(context: Context, placements: Map<String, String>) {
    val editor = context.getSharedPreferences(DOCUMENT_DISPLAY_PREFS, Context.MODE_PRIVATE).edit()
    documentDisplayOptions.forEach { (id, _, _) ->
        val placement = placements[id] ?: "hidden"
        require(placement in setOf("dashboard", "other", "hidden")) { "Nieprawidłowe miejsce wyświetlania dokumentu: $id" }
        editor.putString(DOCUMENT_DISPLAY_KEY_PREFIX + id, placement)
    }
    check(editor.commit()) { "Nie udało się zapisać ustawień widoczności dokumentów." }
}

@Composable
private fun HomeScreen(onAppearanceChange: (ApplicationAppearance) -> Unit) {
    val context = LocalContext.current
    var pendingImport by remember { mutableStateOf<Map<String, String>?>(null) }
    var recoveryRestored by remember { mutableStateOf<Uri?>(null) }
    var pendingRecoveryFolder by remember { mutableStateOf<Uri?>(null) }
    var importStatus by remember { mutableStateOf("") }
    var exportSnapshot by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var importBusy by remember { mutableStateOf(false) }
    var exportBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var pendingExportPassword by remember { mutableStateOf(false) }
    var exportEnvelope by remember { mutableStateOf<ByteArray?>(null) }
    var exportPlainVcard by remember { mutableStateOf(false) }
    val exportVCardLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val envelope = exportEnvelope
        val plainVcard = exportPlainVcard
        exportPlainVcard = false
        exportEnvelope = null
        if (uri == null) {
            envelope?.fill(0)
            importStatus = "Eksport anulowany — nie zapisano archiwum."
        } else if (envelope == null) {
            importStatus = "Brak przygotowanego archiwum. Rozpocznij eksport ponownie."
        } else {
            exportBusy = true
            scope.launch {
                val result = try {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val output = context.contentResolver.openOutputStream(uri, "wt")
                                ?: error("Nie można otworzyć strumienia zapisu.")
                            output.use { it.write(envelope); it.flush() }
                            val saved = context.contentResolver.openInputStream(uri)?.use {
                                PortableArchiveIO.readBounded(it, envelope.size)
                            } ?: error("Nie można odczytać zapisanego pliku.")
                            try {
                                require(saved.contentEquals(envelope)) { "Weryfikacja zapisu nie powiodła się." }
                            } finally {
                                saved.fill(0)
                            }
                            ActivityHistoryStore.record(context, "Import i eksport",
                                if (plainVcard) "Zapisano jawne archiwum vCard" else "Zapisano szyfrowane archiwum", details = "Rozmiar: ${envelope.size} bajtów")
                            if (plainVcard) "Zapisano jawne archiwum vCard (.vcf). Chroń plik — zawiera dane i PIN." else "Zapisano i zweryfikowano szyfrowane archiwum (.owdb)."
                        }
                    }
                } finally {
                    envelope.fill(0)
                }
                result.onSuccess { importStatus = it }.onFailure {
                    importStatus = "Błąd zapisu lub weryfikacji. Nie używaj niepełnego pliku."
                }
                exportBusy = false
            }
        }
    }
    var pendingEncryptedImport by remember { mutableStateOf<ByteArray?>(null) }
    val importVCardLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                importBusy = true
                importStatus = "Odczytywanie archiwum…"
                pendingImport = null
                pendingEncryptedImport?.fill(0)
                pendingEncryptedImport = null
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use(PortableArchiveIO::readForImport)
                            ?: error("Nie można otworzyć wybranego pliku.")
                        require(bytes.isNotEmpty()) { "Wybrany plik jest pusty." }
                        if (PortableArchiveIO.hasEncryptedMagic(bytes)) {
                            bytes to null
                        } else {
                            val fields = try {
                                PortableArchiveIO.decodeLegacy(bytes)
                            } finally {
                                bytes.fill(0)
                            }
                            require(fields.isNotEmpty()) { "Archiwum nie zawiera danych." }
                            null to fields
                        }
                    }
                }
                result.onSuccess { (encrypted, fields) ->
                    pendingEncryptedImport = encrypted
                    pendingImport = fields
                    importStatus = if (encrypted != null) "Archiwum chronione wymaga hasła."
                        else "Plik odczytany. Sprawdź zakres danych przed zatwierdzeniem."
                }.onFailure {
                    pendingImport = null
                    importStatus = "Błąd odczytu archiwum. Sprawdź format i rozmiar pliku."
                }
                importBusy = false
            }
        } else {
            importStatus = "Import anulowany — dane lokalne pozostają bez zmian."
        }
    }
    var documentPlacements by remember(context) { mutableStateOf(loadDocumentPlacements(context)) }
    var documentCardStyle by remember(context) { mutableStateOf(loadDocumentCardStyle(context)) }
    var defaultDocumentIcon by remember(context) { mutableStateOf(loadDefaultDocumentIcon(context)) }
    var documentIconOverrides by remember(context) { mutableStateOf(loadDocumentIconOverrides(context)) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTiming = remember { DiagnosticUiTiming(DiagnosticStage.APP_TAB_COMPOSITION) }
    SideEffect { tabTiming.complete() }
    var activeService by remember { mutableStateOf<String?>(null) }
    var showAssistantPopup by remember { mutableStateOf(false) }
    var showDemoDocuments by remember { mutableStateOf(false) }
    var showDocumentsEditor by remember { mutableStateOf(false) }
    var selectedEditorCategory by remember { mutableStateOf("all") }
    var showSettingsMenu by remember { mutableStateOf(false) }
    var showTorClientSettings by remember { mutableStateOf(false) }
    var showStudiaOnlineBulkDownload by remember { mutableStateOf(false) }
    var showDocumentEditorCatalog by remember { mutableStateOf(false) }
    var showApplicationAppearanceSettings by remember { mutableStateOf(false) }
    var showTranslationLanguageSettings by remember { mutableStateOf(false) }
    var showDocumentVisibilitySettings by remember { mutableStateOf(false) }
    var showDocumentBrandAssets by remember { mutableStateOf(false) }
    var documentBrandTarget by remember { mutableStateOf<String?>(null) }
    var showRegistryEditor by remember { mutableStateOf(false) }
    var settingsDocumentEditor by remember { mutableStateOf<String?>(null) }
    var graphicEditorReturnTarget by remember { mutableStateOf("graphic_catalog") }
    var credentialAppearanceTarget by remember { mutableStateOf<String?>(null) }
    var selectedDocumentId by remember { mutableStateOf<String?>(null) }
    var selectedMedicalCertificateRecordId by remember { mutableStateOf<String?>(null) }
    var showDisabilitySettings by remember { mutableStateOf(false) }
    var showCertificates by remember { mutableStateOf(false) }
    var showIdentityDesigner by remember { mutableStateOf(false) }
    var showCredentialAppearanceEditor by remember { mutableStateOf(false) }
    var showImportedDocuments by remember { mutableStateOf(false) }
    var showReceipts by remember { mutableStateOf(false) }
    var showPaymentLedger by remember { mutableStateOf(false) }
    var activeDonationLedgerId by remember { mutableStateOf<String?>(null) }
    var showBankAccounts by remember { mutableStateOf(false) }
    var showPublicServicesBrowser by remember { mutableStateOf(false) }
    var showVatQrRegistry by remember { mutableStateOf(false) }
    var serviceSearch by remember { mutableStateOf("") }
    var serviceCategory by remember { mutableStateOf("Wszystkie") }
    val favoriteServices = remember { mutableStateMapOf("Zastrzeż PESEL" to true, "Zdrowie" to true, "Transport" to true) }

    // Wszystkie wejścia do dodawania i zarządzania dokumentami kierują do jednego katalogu.
    fun openDocumentVisibilityCatalog() {
        showDemoDocuments = false
        showSettingsMenu = false
        showDocumentVisibilitySettings = true
    }

    fun openSettingsDocumentEditor(documentId: String) {
        showDocumentEditorCatalog = false
        showSettingsMenu = false
        showDemoDocuments = false
        selectedDocumentId = null
        activeService = null
        when {
            privateSourceRecord(documentId) != null -> settingsDocumentEditor = "private_source:$documentId"
            documentId == "contact_business_card" -> settingsDocumentEditor = "contact_business_card"
            documentId == "profile" -> { selectedEditorCategory = "profile"; showDocumentsEditor = true }
            documentId == "identity" -> { selectedEditorCategory = "identity_card"; showDocumentsEditor = true }
            documentId == "passport" -> { selectedEditorCategory = "passport"; showDocumentsEditor = true }
            documentId == "parliament" -> { selectedEditorCategory = "parliament"; showDocumentsEditor = true }
            documentId == "training" -> { selectedEditorCategory = "training"; showDocumentsEditor = true }
            documentId == "student" -> { selectedEditorCategory = "student"; showDocumentsEditor = true }
            documentId == "loyalty" || documentId == "loyalty_cards" -> { selectedEditorCategory = "loyalty_cards"; showDocumentsEditor = true }
            documentId == "disability" -> showDisabilitySettings = true
            documentId == "registry" -> showRegistryEditor = true
            documentId == "bank_accounts" -> settingsDocumentEditor = "bank_accounts:rod_bank_accounts"
            documentId == "rod_bank_accounts" -> settingsDocumentEditor = "bank_accounts:rod_bank_accounts"
            documentId == "entity_bank_accounts" -> settingsDocumentEditor = "entity_bank_accounts:entity_bank_accounts"
            documentId == "family" -> settingsDocumentEditor = "family"
            documentId.startsWith("rod_") -> settingsDocumentEditor = "family:$documentId"
            documentId == "church" -> settingsDocumentEditor = "church"
            documentId == "mission_travel" -> { selectedEditorCategory = "catalog:mission_travel"; showDocumentsEditor = true }
            documentId.startsWith("church_") || churchGraphicDocumentTargets().any { it.first == documentId } -> {
                if (churchGraphicDocumentTargets().any { it.first == documentId }) {
                    settingsDocumentEditor = "church:$documentId"
                } else {
                    // Category aliases such as church_bishop have their own
                    // schema-backed form; they must not fall back to the group list.
                    selectedEditorCategory = "catalog:$documentId"
                    showDocumentsEditor = true
                }
            }
            documentId == "civil" -> settingsDocumentEditor = "civil"
            documentId in setOf("birth_extract", "marriage_extract", "death_extract", "vehicle_registration", "official") ||
                officialGraphicDocumentTargets().any { it.first == documentId } -> settingsDocumentEditor = "civil:$documentId"
            documentId == "business" || documentId == "entity" -> settingsDocumentEditor = "business"
            documentId.startsWith("organization_") -> { selectedEditorCategory = "catalog:$documentId"; showDocumentsEditor = true }
            documentId.startsWith("service_") -> settingsDocumentEditor = "service:$documentId"
                        documentId.startsWith("entity_") -> settingsDocumentEditor = "business:$documentId"
            DonationLedgerCatalog.find(documentId) != null -> settingsDocumentEditor = "donation_ledger:$documentId"
            documentId in InternationalDonationDocumentCatalog.all.keys -> selectedDocumentId = documentId
            documentId == "vaccines" -> settingsDocumentEditor = "vaccines"
            documentId == "children" -> settingsDocumentEditor = "children_health"
            documentId == "signed_pdf" -> settingsDocumentEditor = "signed_pdf"
            documentId == "receipts" -> showReceipts = true
            documentId == "payment_transactions" -> showPaymentLedger = true
            documentId == "imported" -> settingsDocumentEditor = "imported"
            documentId == "professional" -> settingsDocumentEditor = "professional"
            documentId == "branding" -> settingsDocumentEditor = "graphic_catalog"
            else -> { selectedEditorCategory = "catalog:$documentId"; showDocumentsEditor = true }
        }
    }

    fun handleSystemBack() {
        when {
            selectedMedicalCertificateRecordId != null -> selectedMedicalCertificateRecordId = null
            credentialAppearanceTarget != null -> credentialAppearanceTarget = null
            showCredentialAppearanceEditor -> { showCredentialAppearanceEditor = false; showSettingsMenu = true }
            showTranslationLanguageSettings -> { showTranslationLanguageSettings = false; showSettingsMenu = true }
            showTorClientSettings -> { showTorClientSettings = false; showSettingsMenu = true }
            showStudiaOnlineBulkDownload -> { showStudiaOnlineBulkDownload = false; showSettingsMenu = true }
            showApplicationAppearanceSettings -> { showApplicationAppearanceSettings = false; showSettingsMenu = true }
            showIdentityDesigner -> { showIdentityDesigner = false; showSettingsMenu = true }
            showPublicServicesBrowser -> { showPublicServicesBrowser = false }
            showVatQrRegistry -> { showVatQrRegistry = false }
            showImportedDocuments -> { showImportedDocuments = false; showSettingsMenu = true }
            showReceipts -> showReceipts = false
            activeDonationLedgerId != null -> { activeDonationLedgerId = null; showPaymentLedger = true }
            showPaymentLedger -> { showPaymentLedger = false; showSettingsMenu = true }
            showBankAccounts -> showBankAccounts = false
            showDocumentsEditor -> { showDocumentsEditor = false; showSettingsMenu = true }
            showRegistryEditor -> { showRegistryEditor = false; showSettingsMenu = true }
            settingsDocumentEditor != null -> { settingsDocumentEditor = null; showSettingsMenu = true }
            showDocumentVisibilitySettings -> { showDocumentVisibilitySettings = false; showSettingsMenu = true }
            documentBrandTarget != null -> { documentBrandTarget = null; showSettingsMenu = true }
            showDocumentBrandAssets -> { showDocumentBrandAssets = false; showSettingsMenu = true }
            showDocumentEditorCatalog -> { showDocumentEditorCatalog = false; showSettingsMenu = true }
            showSettingsMenu -> showSettingsMenu = false
            selectedDocumentId != null -> selectedDocumentId = null
            showDemoDocuments -> showDemoDocuments = false
            showDisabilitySettings -> { showDisabilitySettings = false; showSettingsMenu = true }
            showCertificates -> { showCertificates = false; showSettingsMenu = true }
            AiToolEntry.fromRoute(activeService) != null || activeService in setOf("Ustawienia AI", "Nextcloud", "Ustawienia poczty", "Ustawienia powiadomień", "Baza dokumentów JSON", "Korespondencja urzędowa") -> { activeService = null; showSettingsMenu = true }
            activeService != null -> activeService = null
            selectedTab == 1 || selectedTab == 2 || selectedTab == 3 || selectedTab == 4 -> selectedTab = 0
            // Na ekranie głównym pozostawiamy domyślne zachowanie Androida.
        }
    }

    BackHandler(
        enabled = credentialAppearanceTarget != null || showCredentialAppearanceEditor || showApplicationAppearanceSettings || showTranslationLanguageSettings || showTorClientSettings || showStudiaOnlineBulkDownload || showIdentityDesigner || showPublicServicesBrowser || showVatQrRegistry || showImportedDocuments || showReceipts || activeDonationLedgerId != null || showPaymentLedger || showBankAccounts || showDocumentsEditor || showSettingsMenu || showDocumentEditorCatalog || showDocumentVisibilitySettings || showDocumentBrandAssets || documentBrandTarget != null || showRegistryEditor || settingsDocumentEditor != null || selectedDocumentId != null ||
            showDemoDocuments || showDisabilitySettings || showCertificates ||
            activeService != null || selectedTab != 0,
        onBack = ::handleSystemBack
    )

    fun openService(title: String) {
        ActivityHistoryStore.record(
            context = context,
            category = "Nawigacja",
            action = "Otwarto usługę",
            details = title
        )
        when (title) {
            "Ewidencja QR przesyłek VAT" -> showVatQrRegistry = true
            "Służba finansowa" -> showPaymentLedger = true
            "Portfel" -> showDemoDocuments = true
            "Ustawienia" -> {
                selectedTab = 4
                showSettingsMenu = false
                showDemoDocuments = false
                selectedDocumentId = null
            }
            "Zaświadczenia" -> showCertificates = true
            else -> activeService = title
        }
    }

    fun openDocumentCard(documentId: String) {
        if (documentId == "vat_group") { activeService = "Służba VAT"; return }
        ActivityHistoryStore.record(
            context = context,
            category = "Dokumenty",
            action = "Otwarto dokument",
            details = documentId
        )
        // The same route is used from both home sections and the wallet.
        // Keep the source ID intact unless the registry declares a legacy alias.
        val route = DocumentRouteRegistry.find(documentId)
        if (route == null) {
            openSettingsDocumentEditor(documentId)
            return
        }
        when (route.type) {
            DocumentRouteType.GROUP -> {
                if (route.destination == "Służba finansowa") showPaymentLedger = true
                else activeService = requireNotNull(route.destination)
            }
            DocumentRouteType.DOCUMENT -> {
                // Kafelek dokumentu służy do podglądu; edycja pozostaje dostępna
                // wyłącznie z ustawień dokumentu.
                showDocumentEditorCatalog = false
                showSettingsMenu = false
                showDemoDocuments = false
                showDocumentsEditor = false
                showRegistryEditor = false
                showDisabilitySettings = false
                showBankAccounts = false
                settingsDocumentEditor = null
                activeService = null
                selectedDocumentId = route.documentId
            }
            DocumentRouteType.SPECIALIZED -> when (route.destination) {
                "registry_extract" -> openSettingsDocumentEditor("registry")
                "children" -> openSettingsDocumentEditor("children")
                "bank_accounts" -> showBankAccounts = true
                "vaccines" -> openSettingsDocumentEditor("vaccines")
                "foreign_prescription" -> selectedDocumentId = route.documentId
                "signed_pdf" -> openSettingsDocumentEditor("signed_pdf")
                "receipts" -> showReceipts = true
                "imported" -> openSettingsDocumentEditor("imported")
                "branding" -> activeService = "Zasoby identyfikacji dokumentów"
                else -> openSettingsDocumentEditor(route.documentId)
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                when {
                    credentialAppearanceTarget != null -> CredentialAppearanceSettingsScreen(
                        documentKey = credentialAppearanceTarget!!,
                        onBack = { credentialAppearanceTarget = null },
                        onOpenSharedAppearance = {
                            credentialAppearanceTarget = null
                            showCredentialAppearanceEditor = true
                        }
                    )
                    showCredentialAppearanceEditor -> CredentialAppearanceDefaultsScreen(onBack = {
                        showCredentialAppearanceEditor = false
                        if (!showDocumentsEditor && settingsDocumentEditor == null && !showRegistryEditor && !showDisabilitySettings) {
                            showSettingsMenu = true
                        }
                    })
                    showTranslationLanguageSettings -> MedicalTranslationLanguagesSettingsScreen(onBack = { showTranslationLanguageSettings = false; showSettingsMenu = true })
                    showTorClientSettings -> TorClientSettingsScreen(onBack = { showTorClientSettings = false; showSettingsMenu = true })
                    showStudiaOnlineBulkDownload -> StudiaOnlineBulkDownloadScreen(
                        onBack = { showStudiaOnlineBulkDownload = false; showSettingsMenu = true }
                    )
                    showApplicationAppearanceSettings -> ApplicationAppearanceSettingsScreen(
                        appearance = LocalApplicationAppearance.current,
                        onChange = onAppearanceChange,
                        documentCardStyle = documentCardStyle,
                        onDocumentCardStyleChange = { style ->
                            saveDocumentCardStyle(context, style)
                            documentCardStyle = style
                        },
                        onBack = { showApplicationAppearanceSettings = false; showSettingsMenu = true }
                    )
                    showIdentityDesigner -> IdentityDocumentsScreen(onBack = { showIdentityDesigner = false; showSettingsMenu = true })
                    showPublicServicesBrowser -> PublicServicesScreen(onBack = { showPublicServicesBrowser = false })
                    showVatQrRegistry -> VatQrInventoryScreen(onBack = { showVatQrRegistry = false })
                    showImportedDocuments -> DocumentsScreen(onBack = { showImportedDocuments = false; showSettingsMenu = true }, readOnly = true)
                    showReceipts -> ReceiptDocumentsScreen(onBack = { showReceipts = false })
                    activeDonationLedgerId != null -> DonationLedgerScreen(
                        documentId = activeDonationLedgerId!!,
                        readOnly = false,
                        onBack = { activeDonationLedgerId = null; showPaymentLedger = true }
                    )
                    showPaymentLedger -> PaymentLedgerScreen(
                        onBack = { showPaymentLedger = false; showSettingsMenu = true },
                        onOpenDonationLedger = { id ->
                            activeDonationLedgerId = id
                            showPaymentLedger = false
                        }
                    )
                    settingsDocumentEditor == "receipts" -> ReceiptTemplateSettingsScreen(onBack = { settingsDocumentEditor = null; showSettingsMenu = true })
                    settingsDocumentEditor?.startsWith("donation_ledger:") == true -> DonationLedgerScreen(
                        documentId = settingsDocumentEditor!!.substringAfter("donation_ledger:"), readOnly = false,
                        onBack = { settingsDocumentEditor = null; showSettingsMenu = true }
                    )
                    showBankAccounts -> FamilyEntityDocumentsScreen(entityMode = false, bankAccountsOnly = true, readOnly = true, onBack = { showBankAccounts = false })
                    showDocumentsEditor -> DemoDocumentsScreen(
                        categoryId = selectedEditorCategory,
                        onBack = { showDocumentsEditor = false; showSettingsMenu = true },
                        onOpenDocumentAppearance = { key -> credentialAppearanceTarget = key }
                    )
                    showRegistryEditor -> CredentialAppearanceEditorEntry("entity", onOpenAppearance = { credentialAppearanceTarget = it }, showOriginalAttachment = true) {
                        EntityRegistryExtractScreen(onBack = { showRegistryEditor = false; showSettingsMenu = true }, editable = true)
                    }
                    settingsDocumentEditor == "imported" -> CredentialAppearanceEditorEntry("imported", onOpenAppearance = { credentialAppearanceTarget = it }) {
                        DocumentsScreen(onBack = { settingsDocumentEditor = null; showSettingsMenu = true }, readOnly = false)
                    }
                    settingsDocumentEditor == "signed_pdf" -> SignedPdfDocumentsScreen(onBack = { settingsDocumentEditor = null; showCertificates = true }, allowImport = true, readOnly = false)
                    settingsDocumentEditor == "professional" -> CredentialAppearanceEditorEntry("professional", onOpenAppearance = { credentialAppearanceTarget = it }) {
                        ProfessionalQualificationsScreen(onBack = { settingsDocumentEditor = null; showSettingsMenu = true }, readOnly = false)
                    }
                    (settingsDocumentEditor == "family" || settingsDocumentEditor?.startsWith("family:") == true) -> CredentialAppearanceEditorEntry(settingsDocumentEditor?.substringAfter("family:", "")?.ifBlank { "family" } ?: "family", onOpenAppearance = { credentialAppearanceTarget = it }, showAppearanceAction = true, showOcrStage = true, showOriginalAttachment = true) {
                        FamilyEntityDocumentsScreen(entityMode = false, initialDocumentId = settingsDocumentEditor?.substringAfter("family:", "")?.ifBlank { null },
                            onBack = { settingsDocumentEditor = null; showSettingsMenu = true },
                            onEditGraphic = { key -> credentialAppearanceTarget = key })
                    }
                    (settingsDocumentEditor == "business" || settingsDocumentEditor?.startsWith("business:") == true) -> CredentialAppearanceEditorEntry(settingsDocumentEditor?.substringAfter("business:", "")?.ifBlank { "business" } ?: "business", onOpenAppearance = { credentialAppearanceTarget = it }, showAppearanceAction = true, showOcrStage = true, showOriginalAttachment = true) {
                        FamilyEntityDocumentsScreen(entityMode = true, initialDocumentId = settingsDocumentEditor?.substringAfter("business:", "")?.ifBlank { null },
                            onBack = { settingsDocumentEditor = null; showSettingsMenu = true },
                            onEditGraphic = { key -> credentialAppearanceTarget = key })
                    }
                    settingsDocumentEditor?.startsWith("service:") == true -> {
                        val serviceDocumentId = settingsDocumentEditor!!.substringAfter("service:")
                        val serviceKey = serviceDocumentId.removePrefix("service_").substringBefore("_")
                        CredentialAppearanceEditorEntry(serviceDocumentId, onOpenAppearance = { credentialAppearanceTarget = it },
                            showAppearanceAction = true, showOcrStage = true, showOriginalAttachment = true) {
                            FamilyEntityDocumentsScreen(entityMode = true, serviceKey = serviceKey, initialDocumentId = serviceDocumentId,
                                onBack = { settingsDocumentEditor = null; showSettingsMenu = true },
                                onEditGraphic = { key -> credentialAppearanceTarget = key })
                        }
                    }
                    (settingsDocumentEditor == "bank_accounts" || settingsDocumentEditor?.startsWith("bank_accounts:") == true) ->
                        CredentialAppearanceEditorEntry(
                            settingsDocumentEditor?.substringAfter("bank_accounts:", "")?.ifBlank { "rod_bank_accounts" } ?: "rod_bank_accounts",
                            onOpenAppearance = { credentialAppearanceTarget = it },
                            showAppearanceAction = true, showOcrStage = true, showOriginalAttachment = true
                        ) {
                            FamilyEntityDocumentsScreen(entityMode = false, bankAccountsOnly = true, initialDocumentId = settingsDocumentEditor?.substringAfter("bank_accounts:", "")?.ifBlank { null },
                                onBack = { settingsDocumentEditor = null; showSettingsMenu = true },
                                onEditGraphic = { key -> credentialAppearanceTarget = key })
                        }
                    settingsDocumentEditor?.startsWith("entity_bank_accounts:") == true ->
                        CredentialAppearanceEditorEntry(
                            settingsDocumentEditor?.substringAfter("entity_bank_accounts:", "")?.ifBlank { "entity_bank_accounts" } ?: "entity_bank_accounts",
                            onOpenAppearance = { credentialAppearanceTarget = it },
                            showAppearanceAction = true, showOcrStage = true, showOriginalAttachment = true
                        ) {
                            FamilyEntityDocumentsScreen(entityMode = true, bankAccountsOnly = true, initialDocumentId = settingsDocumentEditor?.substringAfter("entity_bank_accounts:", "")?.ifBlank { null },
                                onBack = { settingsDocumentEditor = null; showSettingsMenu = true },
                                onEditGraphic = { key -> credentialAppearanceTarget = key })
                        }
                    settingsDocumentEditor?.startsWith("private_source:") == true -> PrivateSourceRecordScreen(
                        record = requireNotNull(privateSourceRecord(settingsDocumentEditor?.substringAfter("private_source:"))), edit = true,
                        onBack = { settingsDocumentEditor = null; showSettingsMenu = true })
                    (settingsDocumentEditor == "church" || settingsDocumentEditor?.startsWith("church:") == true) -> CredentialAppearanceEditorEntry(settingsDocumentEditor?.substringAfter("church:", "")?.ifBlank { "church" } ?: "church", onOpenAppearance = { credentialAppearanceTarget = it }, showAppearanceAction = true, showOcrStage = true, showOriginalAttachment = true) {
                        ChurchDocumentsScreen(onBack = { settingsDocumentEditor = null; showSettingsMenu = true },
                            initialDocumentId = settingsDocumentEditor?.substringAfter("church:", "")?.ifBlank { null },
                            onEditGraphic = { key -> credentialAppearanceTarget = key })
                    }
                    (settingsDocumentEditor == "civil" || settingsDocumentEditor?.startsWith("civil:") == true) -> CredentialAppearanceEditorEntry(settingsDocumentEditor?.substringAfter("civil:", "")?.ifBlank { "civil" } ?: "civil", onOpenAppearance = { credentialAppearanceTarget = it }, showAppearanceAction = true, showOcrStage = true, showOriginalAttachment = true) {
                        OfficialDocumentsScreen(onBack = { settingsDocumentEditor = null; showSettingsMenu = true },
                            initialDocumentId = settingsDocumentEditor?.substringAfter("civil:", "")?.ifBlank { null },
                            onEditGraphic = { key -> credentialAppearanceTarget = key })
                    }
                    settingsDocumentEditor == "contact_business_card" -> ContactBusinessCardScreen(
                        onBack = { settingsDocumentEditor = null; showSettingsMenu = true }
                    )
                    settingsDocumentEditor == "children_health" -> CredentialAppearanceEditorEntry("children", onOpenAppearance = { credentialAppearanceTarget = it }) {
                        FamilyHealthRecordsScreen(initialSection = "children", onBack = { settingsDocumentEditor = null; showSettingsMenu = true })
                    }
                    settingsDocumentEditor == "vaccines" -> CredentialAppearanceEditorEntry("vaccines", onOpenAppearance = { credentialAppearanceTarget = it }) {
                        FamilyHealthRecordsScreen(initialSection = "vaccines", onBack = { settingsDocumentEditor = null; showSettingsMenu = true })
                    }
                    settingsDocumentEditor == "graphic_catalog" -> DocumentGraphicCatalogScreen(
                        onBack = { settingsDocumentEditor = null; showSettingsMenu = true },
                        onSelect = { key -> graphicEditorReturnTarget = "graphic_catalog"; settingsDocumentEditor = "graphic:$key" }
                    )
                    settingsDocumentEditor?.startsWith("graphic:") == true -> DocumentGraphicEditorScreen(
                        documentKey = settingsDocumentEditor!!.substringAfter("graphic:"),
                        onBack = {
                            if (graphicEditorReturnTarget == "disability") {
                                settingsDocumentEditor = null
                                showDisabilitySettings = true
                            } else settingsDocumentEditor = graphicEditorReturnTarget
                        }
                    )
                    documentBrandTarget != null -> DocumentBrandAssetsScreen(onBack = { documentBrandTarget = null; showSettingsMenu = true }, fixedTarget = documentBrandTarget!!)
                    showDocumentBrandAssets -> DocumentBrandAssetsScreen(onBack = { showDocumentBrandAssets = false; showSettingsMenu = true })
                    showDocumentVisibilitySettings -> DocumentVisibilitySettingsScreen(
                        documentPlacements = documentPlacements,
                        onDocumentPlacementsChange = { updated ->
                            saveDocumentPlacements(context, updated)
                            documentPlacements = updated
                        },
                        documentCardStyle = documentCardStyle,
                        onDocumentCardStyleChange = { style ->
                            saveDocumentCardStyle(context, style)
                            documentCardStyle = style
                        },
                        defaultDocumentIcon = defaultDocumentIcon,
                        onDefaultDocumentIconChange = { selected ->
                            saveDefaultDocumentIcon(context, selected)
                            defaultDocumentIcon = selected
                        },
                        documentIconOverrides = documentIconOverrides,
                        onDocumentIconOverridesChange = { updated ->
                            saveDocumentIconOverrides(context, updated)
                            documentIconOverrides = updated
                        },
                        onBack = { showDocumentVisibilitySettings = false; showSettingsMenu = true }
                    )
                    showDocumentEditorCatalog -> DocumentEditorCatalogScreen(
                        onOpenDocument = ::openSettingsDocumentEditor,
                        onBack = { showDocumentEditorCatalog = false; showSettingsMenu = true }
                    )
                    showSettingsMenu -> SettingsMenuScreen(
                        documentPlacements = documentPlacements,
                        onDocumentPlacementsChange = { updated ->
                            saveDocumentPlacements(context, updated)
                            documentPlacements = updated
                        },
                        onBack = { showSettingsMenu = false },
                        onManageApplicationAppearance = { showSettingsMenu = false; showApplicationAppearanceSettings = true },
                        inlineAppearance = { collapse ->
                            ApplicationAppearanceSettingsScreen(
                                embedded = true,
                                appearance = LocalApplicationAppearance.current,
                                onChange = onAppearanceChange,
                                documentCardStyle = documentCardStyle,
                                onDocumentCardStyleChange = { style ->
                                    saveDocumentCardStyle(context, style)
                                    documentCardStyle = style
                                },
                                onBack = collapse
                            )
                        },
                        inlineVisibility = { collapse ->
                            DocumentVisibilitySettingsScreen(
                                embedded = true,
                                documentPlacements = documentPlacements,
                                onDocumentPlacementsChange = { updated ->
                                    saveDocumentPlacements(context, updated)
                                    documentPlacements = updated
                                },
                                documentCardStyle = documentCardStyle,
                                onDocumentCardStyleChange = { style ->
                                    saveDocumentCardStyle(context, style)
                                    documentCardStyle = style
                                },
                                defaultDocumentIcon = defaultDocumentIcon,
                                onDefaultDocumentIconChange = { selected ->
                                    saveDefaultDocumentIcon(context, selected)
                                    defaultDocumentIcon = selected
                                },
                                documentIconOverrides = documentIconOverrides,
                                onDocumentIconOverridesChange = { updated ->
                                    saveDocumentIconOverrides(context, updated)
                                    documentIconOverrides = updated
                                },
                                onBack = collapse
                            )
                        },
                        onOpenSettingsDocument = ::openSettingsDocumentEditor,
                        onOpenSignedPdf = { showSettingsMenu = false; settingsDocumentEditor = "signed_pdf" },
                        onOpenDonationLedger = { id -> showSettingsMenu = false; activeDonationLedgerId = id },
                        onManageAi = { showSettingsMenu = false; activeService = "Ustawienia AI" },
                        onOpenAiTool = { tool -> showSettingsMenu = false; activeService = tool.route },
                        onManageMail = { showSettingsMenu = false; activeService = "Ustawienia poczty" },
                        onOpenOfficialMail = { showSettingsMenu = false; activeService = "Korespondencja urzędowa" },
                        onManageNotifications = { showSettingsMenu = false; activeService = "Ustawienia powiadomień" },
                        onManageNextcloud = { showSettingsMenu = false; activeService = "Nextcloud" },
                        onManageTranslationLanguages = { showSettingsMenu = false; showTranslationLanguageSettings = true },
                        onManageTorClients = { showSettingsMenu = false; showTorClientSettings = true },
                        onOpenStudiaOnlineArchive = { showSettingsMenu = false; showStudiaOnlineBulkDownload = true },
                        onManageCredentialAppearance = { showSettingsMenu = false; showCredentialAppearanceEditor = true },
                        onManageDocumentEditing = { showSettingsMenu = false; showDocumentEditorCatalog = true },
                        onOpenCertificates = { showSettingsMenu = false; showCertificates = true },
                        onOpenIdentityDesigner = { showSettingsMenu = false; showIdentityDesigner = true },
                        onOpenImportedDocuments = { showSettingsMenu = false; showImportedDocuments = true },
                        onOpenPaymentLedger = { showSettingsMenu = false; showPaymentLedger = true },
                        onManageDocumentVisibility = { openDocumentVisibilityCatalog() },
                        onManageDocumentBrandAssets = { showSettingsMenu = false; showDocumentBrandAssets = true },
                        onManageJsonCatalog = { showSettingsMenu = false; activeService = "Baza dokumentów JSON" },
                        onEditDocumentBranding = { target -> showSettingsMenu = false; documentBrandTarget = target },
                        onEditDocuments = { category -> selectedEditorCategory = category; showSettingsMenu = false; showDocumentsEditor = true },
                        onEditDisability = { showSettingsMenu = false; showDisabilitySettings = true },
                        onEditRegistry = { showSettingsMenu = false; showRegistryEditor = true },
                        onEditReceipts = { showSettingsMenu = false; settingsDocumentEditor = "receipts" },
                        onEditOtherDocuments = { key -> settingsDocumentEditor = key; showSettingsMenu = false },
                        onExportAll = {
                            if (!exportBusy && !importBusy && !pendingExportPassword && exportEnvelope == null && pendingEncryptedImport == null && pendingImport == null) scope.launch {
                                exportBusy = true
                                importStatus = "Przygotowywanie kopii danych…"
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        collectAutomaticRecoveryFields(context).filterKeys { it !in setOf("privateSourceRecordArchive", "applicationAppearanceArchive", "recoveryProfileArchive") }
                                    }
                                }
                                result.onSuccess {
                                    exportSnapshot = it
                                    importStatus = "Archiwum przygotowane. Ustaw hasło ochrony."
                                    pendingExportPassword = true
                                }.onFailure {
                                    importStatus = "Nie można przygotować eksportu: ${it.message ?: "nieznany błąd"}"
                                }
                                exportBusy = false
                            }
                        },
                        onAutomaticRestore = { fields, folder -> if (!importBusy && !exportBusy && pendingImport == null && pendingEncryptedImport == null) { pendingRecoveryFolder = folder; pendingImport = fields } },
                        recoveryRestored = recoveryRestored,
                        onImportAll = {
                            if (!exportBusy && !importBusy && !pendingExportPassword && exportEnvelope == null && pendingEncryptedImport == null && pendingImport == null) {
                                pendingRecoveryFolder = null
                        importVCardLauncher.launch(arrayOf("application/octet-stream", "text/vcard", "text/x-vcard", "text/plain", "*/*"))
                            }
                        },
                        importStatus = listOfNotNull(RestoreProgressJournal.warning(context),
                            importStatus.takeIf { it.isNotBlank() }).joinToString("\n\n")
                    )
                    selectedDocumentId == FOREIGN_PRESCRIPTION_ID -> ForeignPrescriptionEditorScreen(
                        onBack = { selectedDocumentId = null }
                    )
                    selectedDocumentId?.let { DonationLedgerCatalog.find(it) != null } == true -> DonationLedgerScreen(
                        documentId = selectedDocumentId!!,
                        readOnly = true,
                        onBack = { selectedDocumentId = null },
                        onEdit = {
                            activeDonationLedgerId = selectedDocumentId
                            selectedDocumentId = null
                        }
                    )
                    selectedDocumentId?.let { it in InternationalDonationDocumentCatalog.all.keys } == true ->
                        InternationalDonationDocumentEditorScreen(
                            documentId = selectedDocumentId!!,
                            onBack = { selectedDocumentId = null }
                        )
                    selectedDocumentId == INTERNATIONAL_MEDICAL_CERTIFICATE_ID && selectedMedicalCertificateRecordId != null ->
                        InternationalMedicalCertificateEditorScreen(
                            recordId = selectedMedicalCertificateRecordId!!,
                            onBack = { selectedMedicalCertificateRecordId = null }
                        )
                    selectedDocumentId == INTERNATIONAL_MEDICAL_CERTIFICATE_ID ->
                        InternationalMedicalCertificateManagerScreen(
                            onBack = { selectedDocumentId = null },
                            onEdit = { selectedMedicalCertificateRecordId = it }
                        )
                    privateSourceRecord(selectedDocumentId) != null -> PrivateSourceRecordScreen(
                        record = requireNotNull(privateSourceRecord(selectedDocumentId)), edit = false,
                        onBack = { selectedDocumentId = null })
                    selectedDocumentId != null -> DocumentDetailsScreen(
                        documentId = selectedDocumentId!!,
                        onBack = { selectedDocumentId = null }
                    )
                    showDemoDocuments -> DocumentsWalletScreen(
                        onBack = { showDemoDocuments = false },
                        onAddDocuments = { openDocumentVisibilityCatalog() },
                        documentPlacements = documentPlacements,
                        documentCardStyle = documentCardStyle,
                        defaultDocumentIcon = defaultDocumentIcon,
                        documentIconOverrides = documentIconOverrides,
                        onOpenDetails = { openDocumentCard(it) },
                        onOpenService = { title ->
                            when (title) { "Konta bankowe" -> showBankAccounts = true; "Dokumenty własne — pliki" -> showImportedDocuments = true; else -> activeService = title }
                        }
                    )
                    showDisabilitySettings -> CredentialAppearanceEditorEntry("disability", onOpenAppearance = { credentialAppearanceTarget = it }) {
                        CompositionLocalProvider(LocalDocumentScreenMode provides DocumentScreenMode.EDITOR) {
                            DisabilitySettingsScreen(
                                onBack = { showDisabilitySettings = false; showSettingsMenu = true },
                                onEditGraphic = {
                                    graphicEditorReturnTarget = "disability"
                                    showDisabilitySettings = false
                                    settingsDocumentEditor = "graphic:disability"
                                }
                            )
                        }
                    }
                    showCertificates -> CertificateStudioScreen(onBack = { showCertificates = false; showSettingsMenu = true }, onOpenDigitalCertificates = { settingsDocumentEditor = "signed_pdf" })
                    activeService == "Powiadomienia" -> LocalExpiryRemindersScreen(onBack = { activeService = null }, onOpenModule = { activeService = it.route })
                    activeService == "Ostatnie powiadomienia" -> RecentNotificationsScreen(onBack = { activeService = null }, onOpenModule = { activeService = it.route })
                    activeService == "Ustawienia powiadomień" -> LocalExpiryRemindersScreen(onBack = { activeService = null; showSettingsMenu = true }, onOpenModule = { activeService = it.route })
                    activeService == "Wiadomości" -> MailInboxScreen(onBack = { activeService = null })
                    activeService == "Ustawienia poczty" -> MailSettingsScreen(onBack = { activeService = null; showSettingsMenu = true })
                    activeService == "Korespondencja urzędowa" -> OfficialMailNotificationScreen(
                        onBack = { activeService = null; showSettingsMenu = true },
                        onOpenMailSettings = { activeService = "Ustawienia poczty" }
                    )
                    activeService == "Baza dokumentów JSON" -> DocumentCatalogUpdateScreen(onBack = { activeService = null; showSettingsMenu = true })
                    activeService == "Historia działań" -> ActivityHistoryScreen(
                        onBack = { activeService = null }
                    )
                    activeService == "Asystent" -> AssistantConversationScreen(onBack = { activeService = null })
                    activeService == "Ustawienia AI" -> AiSettingsScreen(onBack = { activeService = null; showSettingsMenu = true })
                    AiToolEntry.fromRoute(activeService) != null -> AiToolScreen(requireNotNull(AiToolEntry.fromRoute(activeService)), onBack = { activeService = null; showSettingsMenu = true })
                    activeService == "Nextcloud" -> NextcloudSettingsScreen(onBack = { activeService = null; showSettingsMenu = true })
                    activeService == "Pomoc i informacje" -> AppHelpScreen(onBack = { activeService = null })
                    activeService == "Informacje prawne" -> LegalInformationScreen(
                        onBack = { activeService = null }
                    )
                    activeService == "Odpis z rejestru podmiotów" -> EntityRegistryExtractScreen(
                        onBack = { activeService = null }
                    )
                    activeService == "Dokumenty Kościelne" -> ChurchDocumentsScreen(onBack = { activeService = null }, readOnly = true)
                    activeService == "Dokumenty kwalifikacji zawodowych" -> ProfessionalQualificationsScreen(onBack = { activeService = null }, readOnly = true)
                    activeService == "Pozostałe dokumenty" -> ServiceDetailScreen(title = activeService!!, onBack = { activeService = null }, onOpenDocuments = { activeService = null; showDemoDocuments = true })
                    activeService == "Służba fundacyjna" -> FamilyEntityDocumentsScreen(entityMode = true, serviceKey = "foundation", readOnly = true, onBack = { activeService = null })
                    activeService == "Służba gospodarcza" -> FamilyEntityDocumentsScreen(entityMode = true, serviceKey = "business", readOnly = true, onBack = { activeService = null })
                    activeService == "Służba stowarzyszeniowa" -> FamilyEntityDocumentsScreen(entityMode = true, serviceKey = "association", readOnly = true, onBack = { activeService = null })
                    activeService == "Dokumenty rejestru podmiotów" -> FamilyEntityDocumentsScreen(entityMode = true, readOnly = true, onBack = { activeService = null })
                    activeService == "Formularze dokumentów" -> OfficialDocumentsScreen(onBack = { activeService = null }, readOnly = false)
                    activeService == "Zasoby identyfikacji dokumentów" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { InstitutionalSymbolCatalogPanel(context = LocalContext.current, onSaved = { }); DocumentBrandAssetsScreen(onBack = { activeService = null }, readOnly = true) }
                    activeService == "Dokumenty PDF i podpisy elektroniczne" -> SignedPdfDocumentsScreen(onBack = { activeService = null }, allowImport = false, readOnly = true)
                    activeService == "Dane dzieci" -> FamilyHealthRecordsScreen(initialSection = "children", onBack = { activeService = null }, readOnly = true)
                    activeService == "eKarta Szczepień" -> FamilyHealthRecordsScreen(initialSection = "vaccines", onBack = { activeService = null }, readOnly = true)
                    activeService == "Dokumenty Rodowe" -> FamilyEntityDocumentsScreen(entityMode = false, readOnly = true, onBack = { activeService = null })
                    activeService == "Służba VAT" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = { activeService = null }) { Text("Wstecz") }
                        Text("Służba VAT", style = MaterialTheme.typography.headlineSmall)
                        DashboardDocumentGrid(documentDisplayOptions.distinctBy { it.first }.filter { it.first.startsWith("vat_") && documentPlacements[it.first] != "hidden" }, documentCardStyle, ::openDocumentCard)
                    }
                    activeService != null -> ServiceDetailScreen(
                        title = activeService!!,
                        onBack = { activeService = null },
                        onOpenDocuments = { activeService = null; showDemoDocuments = true }
                    )
                    selectedTab == 1 -> {
                        val query = serviceSearch.trim()
                        val matchingDocuments = if (query.isBlank()) emptyList() else
                            documentDisplayOptions.filter { (id, title, _) ->
                                title.contains(query, ignoreCase = true) ||
                                    id.contains(query, ignoreCase = true)
                            }
                        val matchingServices = if (query.isBlank()) emptyList() else
                            services.filter { item ->
                                item.title.contains(query, ignoreCase = true) ||
                                    item.subtitle.contains(query, ignoreCase = true) ||
                                    item.category.contains(query, ignoreCase = true)
                            }
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Szukaj", color = MaterialTheme.colorScheme.onBackground,
                                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = serviceSearch,
                                onValueChange = { serviceSearch = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Szukaj dokumentu, usługi lub funkcji") },
                                leadingIcon = { Icon(painterResource(R.drawable.nav_search), contentDescription = null) },
                                trailingIcon = {
                                    if (serviceSearch.isNotEmpty()) {
                                        IconButton(onClick = { serviceSearch = "" }) {
                                            Icon(painterResource(R.drawable.lib_ic_close), contentDescription = "Wyczyść wyszukiwanie")
                                        }
                                    }
                                }
                            )
                            if (query.isBlank()) {
                                Text(
                                    "Wpisz nazwę dokumentu, usługi, modułu lub kategorii. Wyniki obejmują dokumenty i funkcje dostępne w aplikacji.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            } else {
                                Text("Dokumenty (" + matchingDocuments.size + ")",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                if (matchingDocuments.isEmpty()) {
                                    Text("Brak pasujących dokumentów.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall)
                                } else matchingDocuments.forEach { (id, title, iconRes) ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth().clickable { openDocumentCard(id) },
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Image(painter = painterResource(documentTileIconResource(context, id, iconRes)), contentDescription = null,
                                                modifier = Modifier.size(38.dp), contentScale = ContentScale.Fit)
                                            Text(title, modifier = Modifier.weight(1f).padding(start = 12.dp),
                                                color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                            Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Text("Usługi i funkcje (" + matchingServices.size + ")",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                if (matchingServices.isEmpty()) {
                                    Text("Brak pasujących usług i funkcji.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall)
                                } else matchingServices.forEach { item ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth().clickable { openService(item.title) },
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (item.icon != null) {
                                                Icon(painterResource(item.icon), contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(26.dp))
                                            } else {
                                                Icon(item.fallbackIcon ?: Icons.Filled.Description, contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(26.dp))
                                            }
                                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                                Text(item.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                                Text(item.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    style = MaterialTheme.typography.bodySmall, maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis)
                                            }
                                            Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    selectedTab == 3 -> QrToolsScreen()
                    selectedTab == 4 -> MoreMenuScreen(
                        onOpenSettings = { showSettingsMenu = true },
                        onOpenHelp = { activeService = "Pomoc i informacje" },
                        onOpenNotifications = { activeService = "Powiadomienia" },
                        onOpenHistory = { activeService = "Historia działań" },
                        onOpenLegalInformation = { activeService = "Informacje prawne" }
                    )
                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (selectedTab == 0) {
                                Header(
                                    onOpenAssistant = { showAssistantPopup = true },
                                    onOpenMessages = { activeService = "Wiadomości" },
                                    onOpenNotifications = { activeService = "Ostatnie powiadomienia" }
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                                    .padding(horizontal = 18.dp)
                            ) {
                                Spacer(Modifier.height(18.dp))
                                if (selectedTab == 0) {
                                    val dashboardDocuments = documentDisplayOptions.filter {
                                        !it.first.startsWith("vat_") && it.first != "identity" && documentPlacements[it.first] == "dashboard"
                                    } + listOfNotNull(documentDisplayOptions.firstOrNull {
                                        it.first.startsWith("vat_") && documentPlacements[it.first] != "hidden"
                                    }?.let { Triple("vat_group", "Służba VAT", it.third) })
                                    if (dashboardDocuments.isNotEmpty() || documentPlacements["identity"] == "dashboard") {
                                        Text("Dokumenty", color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.testTag("dashboard-documents-heading"))
                                        if (documentPlacements["identity"] == "dashboard") {
                                            DashboardIdentityPlacementCard(documentCardStyle) { openDocumentCard("identity") }
                                            Spacer(Modifier.height(8.dp))
                                        }
                                        if (dashboardDocuments.isNotEmpty()) DashboardDocumentGrid(dashboardDocuments, documentCardStyle, ::openDocumentCard)
                                    }
                                    val otherDashboardDocuments = documentDisplayOptions.filter {
                                        !it.first.startsWith("vat_") && it.first != "identity" && documentPlacements[it.first] == "other"
                                    }
                                    if (otherDashboardDocuments.isNotEmpty() || documentPlacements["identity"] == "other") {
                                        Text("Inne dokumenty", color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.testTag("dashboard-other-documents-heading"))
                                        if (documentPlacements["identity"] == "other") {
                                            DashboardIdentityPlacementCard(documentCardStyle) { openDocumentCard("identity") }
                                            Spacer(Modifier.height(8.dp))
                                        }
                                        if (otherDashboardDocuments.isNotEmpty()) DashboardDocumentGrid(otherDashboardDocuments, documentCardStyle, ::openDocumentCard)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Zarządzaj",
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clickable { showDemoDocuments = true }
                                            .padding(vertical = 4.dp)
                                    )
                                    Button(
                                        onClick = { openDocumentVisibilityCatalog() },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    ) {
                                        Icon(painter = painterResource(R.drawable.lib_ic_plus),
                                            contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Dodaj dokument", style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    CivicIllustrationBanner(
                                        imageRes = R.drawable.header_poland_banner,
                                        description = "Baner informacyjny Polski"
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    SectionHeading("Usługi", "Katalog usług według kategorii")
                                    Card(
                                        modifier = Modifier.fillMaxWidth()
                                            .clickable { showPublicServicesBrowser = true },
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Public, contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(26.dp))
                                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                                Text("Przeglądarka usług publicznych",
                                                    color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                                Text("Otwieraj portale gov.pl i inne serwisy wewnątrz aplikacji",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    style = MaterialTheme.typography.bodySmall)
                                            }
                                            Text("Otwórz", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = serviceSearch,
                                        onValueChange = { serviceSearch = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        label = { Text("Szukaj usługi") },
                                        leadingIcon = { Icon(painterResource(R.drawable.nav_search), contentDescription = null) }
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            "Wszystkie", "Zdrowie", "Kierowca i pojazdy", "Sprawy urzędowe",
                                            "Rodzina", "Edukacja", "Praca", "Finanse i podatki", "Transport",
                                            "Nieruchomości", "Środowisko", "Bezpieczeństwo", "Prawo i obywatel",
                                            "Kultura i dziedzictwo", "Sport", "Organizacje społeczne",
                                            "Kościół i wspólnoty", "Rejestry", "Dokumenty", "Podróże", "Pozostałe"
                                        ).forEach { category ->
                                            val active = serviceCategory == category
                                            Box(
                                                modifier = Modifier.clip(RoundedCornerShape(18.dp))
                                                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                                    .border(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                        RoundedCornerShape(18.dp))
                                                    .clickable { serviceCategory = category }
                                                    .padding(horizontal = 11.dp, vertical = 8.dp)
                                            ) {
                                                Text(category,
                                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    val visibleServices = services.filter { service ->
                                        (serviceCategory == "Wszystkie" || service.category == serviceCategory) &&
                                            (serviceSearch.isBlank() ||
                                                service.title.contains(serviceSearch, ignoreCase = true) ||
                                                service.subtitle.contains(serviceSearch, ignoreCase = true))
                                    }
                                    if (visibleServices.isEmpty()) {
                                        Text("Nie znaleziono usług. Zmień wyszukiwaną frazę lub kategorię.",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
                                    } else {
                                        visibleServices.forEach { service ->
                                            ServiceCard(
                                                item = service,
                                                tileStyle = documentCardStyle,
                                                isFavorite = favoriteServices[service.title] == true,
                                                onFavorite = {
                                                    favoriteServices[service.title] = favoriteServices[service.title] != true
                                                },
                                                onClick = { openService(service.title) }
                                            )
                                            Spacer(Modifier.height(4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            BottomNavigation(
                selectedTab = selectedTab,
                onSelect = {
                    // Nawigacja dolna zawsze wraca do wybranego ekranu głównego.
                    if (selectedTab != it) tabTiming.begin()
                    selectedTab = it
                    activeService = null
                    showDemoDocuments = false
                    showDocumentsEditor = false
                    showSettingsMenu = false
                    showDocumentEditorCatalog = false
                    showApplicationAppearanceSettings = false
                    showDocumentVisibilitySettings = false
                    showDocumentBrandAssets = false
                    documentBrandTarget = null
                    showRegistryEditor = false
                    settingsDocumentEditor = null
                    credentialAppearanceTarget = null
                    selectedDocumentId = null
                    showDisabilitySettings = false
                    showCertificates = false
                    showIdentityDesigner = false
                    showCredentialAppearanceEditor = false
                    showImportedDocuments = false
                    showBankAccounts = false
                    showPublicServicesBrowser = false
                }
            )
        }
        if (showAssistantPopup) {
            AssistantConversationPopup(onDismiss = { showAssistantPopup = false })
        }
        if (pendingExportPassword) {
            var password by remember { mutableStateOf("") }
            var confirmation by remember { mutableStateOf("") }
            var allowPlainVcard by remember { mutableStateOf(false) }
            val validPassword = password.length >= PortableArchiveIO.MIN_NEW_PASSWORD_LENGTH &&
                password.any { !it.isWhitespace() } && password == confirmation
            AlertDialog(
                onDismissRequest = {
                    if (!exportBusy) {
                        password = ""
                        confirmation = ""
                        pendingExportPassword = false
                        exportSnapshot = emptyMap()
                    }
                },
                title = { Text("Szyfrowana kopia danych") },
                properties = androidx.compose.ui.window.DialogProperties(securePolicy = androidx.compose.ui.window.SecureFlagPolicy.SecureOn),
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Archiwum obejmuje dane osobowe, zdrowotne i dosłowną wartość PIN-u aplikacji. Domyślnie jest szyfrowane. Jawny vCard ujawnia te dane każdemu, kto odczyta plik.")
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Checkbox(checked = allowPlainVcard, onCheckedChange = { allowPlainVcard = it }, enabled = !exportBusy)
                            Text("Akceptuję ryzyko zapisu jawnego vCard wraz z PIN-em")
                        }
                        if (allowPlainVcard) OutlinedButton(enabled = !exportBusy, onClick = {
                            val result = runCatching { VCardCodec.encodeArchive(exportSnapshot).toByteArray(Charsets.UTF_8) }
                            result.onSuccess { bytes ->
                                exportSnapshot = emptyMap(); pendingExportPassword = false
                                exportEnvelope?.fill(0); exportEnvelope = bytes; exportPlainVcard = true
                                importStatus = "Wybierz miejsce zapisu jawnego vCard."
                                exportVCardLauncher.launch("obywatel-archiwum.vcf")
                            }.onFailure { importStatus = "Nie przygotowano jawnego vCard." }
                        }) { Text("Zapisz jawny vCard z PIN-em") }
                        OutlinedTextField(
                            value = password, onValueChange = { password = it.take(1024) },
                            label = { Text("Hasło (co najmniej 12 znaków)") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                            ), enabled = !exportBusy,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmation, onValueChange = { confirmation = it.take(1024) },
                            label = { Text("Powtórz hasło") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                            ), enabled = !exportBusy,
                            isError = confirmation.isNotEmpty() && password != confirmation,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(enabled = !exportBusy && validPassword, onClick = {
                        val secret = password.toCharArray()
                        password = ""
                        confirmation = ""
                        exportBusy = true
                        val snapshot = exportSnapshot
                        scope.launch {
                            importStatus = "Szyfrowanie i sprawdzanie archiwum…"
                            val result = try {
                                withContext(Dispatchers.IO) {
                                    runCatching { PortableArchiveIO.encodeProtected(snapshot, secret) }
                                }
                            } finally {
                                secret.fill(0.toChar())
                            }
                            exportBusy = false
                            result.onSuccess {
                                exportSnapshot = emptyMap()
                                pendingExportPassword = false
                                exportEnvelope?.fill(0)
                                exportEnvelope = it
                                importStatus = "Wybierz miejsce zapisu zaszyfrowanego pliku."
                                exportVCardLauncher.launch("obywatel-archiwum.owdb")
                            }.onFailure {
                                importStatus = "Nie można zaszyfrować archiwum. Sprawdź rozmiar danych i spróbuj ponownie."
                            }
                        }
                    }) { Text(if (exportBusy) "Szyfrowanie…" else "Zaszyfruj i zapisz") }
                },
                dismissButton = {
                    TextButton(enabled = !exportBusy, onClick = {
                        password = ""
                        confirmation = ""
                        pendingExportPassword = false
                        exportSnapshot = emptyMap()
                        importStatus = "Eksport anulowany."
                    }) { Text("Anuluj") }
                }
            )
        }
        pendingEncryptedImport?.let { envelope ->
            var password by remember(envelope) { mutableStateOf("") }
            var passwordError by remember(envelope) { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = {
                    if (!importBusy) {
                        password = ""
                        envelope.fill(0)
                        pendingEncryptedImport = null
                    }
                },
                title = { Text("Otwórz szyfrowane archiwum") },
                properties = androidx.compose.ui.window.DialogProperties(securePolicy = androidx.compose.ui.window.SecureFlagPolicy.SecureOn),
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Podaj hasło archiwum. Dane zostaną odczytane dopiero po sprawdzeniu integralności.")
                        OutlinedTextField(
                            value = password, onValueChange = { password = it.take(1024); passwordError = false },
                            label = { Text("Hasło archiwum") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                            ), enabled = !importBusy,
                            isError = passwordError, modifier = Modifier.fillMaxWidth()
                        )
                        if (passwordError) Text("Nieprawidłowe hasło, uszkodzony plik lub nieobsługiwana wersja.",
                            color = MaterialTheme.colorScheme.error)
                    }
                },
                confirmButton = {
                    TextButton(enabled = !importBusy && password.isNotEmpty(), onClick = {
                        val secret = password.toCharArray()
                        password = ""
                        importBusy = true
                        scope.launch {
                            val result = try {
                                withContext(Dispatchers.IO) {
                                    runCatching { PortableArchiveIO.decodeProtected(envelope, secret) }
                                }
                            } finally {
                                secret.fill(0.toChar())
                            }
                            result.onSuccess { fields ->
                                pendingImport = fields
                                envelope.fill(0)
                                pendingEncryptedImport = null
                                importStatus = "Archiwum odszyfrowane i uwierzytelnione. Sprawdź zakres importu."
                            }.onFailure {
                                passwordError = true
                                importStatus = "Nie udało się otworzyć archiwum."
                            }
                            importBusy = false
                        }
                    }) { Text(if (importBusy) "Odszyfrowywanie…" else "Otwórz") }
                },
                dismissButton = {
                    TextButton(enabled = !importBusy, onClick = {
                        password = ""
                        envelope.fill(0)
                        pendingEncryptedImport = null
                        importStatus = "Import anulowany."
                    }) { Text("Anuluj") }
                }
            )
        }
        pendingImport?.let { incoming ->
            AlertDialog(
                onDismissRequest = { if (!importBusy) { pendingImport = null; pendingRecoveryFolder = null } },
                title = { Text(if (pendingRecoveryFolder != null) "Potwierdzenie odzyskiwania danych" else "Potwierdzenie importu danych") },
                text = {
                    val current = remember { DemoIdentityStore.load(context) }
                    val supportedProfileKeys = current.keys + documentEditorImportableFieldKeys()
                    val supportedArchiveKeys = documentArchiveImportKeys()
                    val recognizedIncoming = incoming.keys.count { it in supportedProfileKeys || it in supportedArchiveKeys || it.startsWith("cs_") || it.startsWith("dp_") || isSupportedDynamicDocumentField(it) }
                    val overwritten = incoming.keys.count { it in supportedProfileKeys && current.containsKey(it) }
                    val added = recognizedIncoming - overwritten
                    Text(
                        listOfNotNull(
                            RestoreProgressJournal.warning(context),
                            "Plik zawiera ${incoming.size} pól. Nowe: ${added}; zastąpią istniejące: ${overwritten}. " +
                                "Dane zostaną połączone z profilem. Import kilku magazynów nie jest jedną transakcją; w razie błędu część danych może pozostać zmieniona." +
                                if (incoming.containsKey(LocalAccessCredentialStore.ARCHIVE_PIN)) " Archiwum zawiera PIN. Przywróci blokadę na czystej instalacji; istniejący PIN musi być zgodny." else ""
                        ).joinToString("\n\n")
                    )
                },
                confirmButton = {
                    TextButton(enabled = !importBusy, onClick = {
                        importBusy = true
                        scope.launch {
                            importStatus = "Zapisywanie i weryfikowanie zaimportowanych danych…"
                            val result = withContext(Dispatchers.IO) {
                                var placementUpdate: Map<String, String>? = null
                                val outcome = runCatching {
                            val current = DemoIdentityStore.loadStrict(context)
                            val importedSchemaVersion = incoming["documentEditorSchemaVersion"]?.let { raw ->
                                raw.toIntOrNull() ?: error("Archiwum zawiera nieprawidłową wersję schematu dokumentów.")
                            } ?: 1
                            require(importedSchemaVersion in 1..DOCUMENT_EDITOR_SCHEMA_VERSION.toInt()) {
                                "Archiwum używa nieobsługiwanej wersji schematu dokumentów: $importedSchemaVersion."
                            }
                            val automaticProfile = if (pendingRecoveryFolder != null) incoming["recoveryProfileArchive"]?.let { raw ->
                                val json = JSONObject(raw)
                                json.keys().asSequence().associateWith { key ->
                                    require(isValidProfileFieldKey(key))
                                    json.get(key) as? String ?: error("Nieprawidłowa wartość profilu.")
                                }
                            } else null
                            val profileValues = automaticProfile ?: incoming.filterKeys {
                                // Importuj wyłącznie pola należące do aktualnego modelu profilu.
                                // Nieznane lub wycofane nazwy pól ze starszych archiwów vCard
                                // są pomijane — nie tworzymy przez nie osieroconych wpisów.
                                (it in current.keys || it in documentEditorImportableFieldKeys() || isSupportedDynamicDocumentField(it)) &&
                                    !it.startsWith("cs_") && !it.startsWith("dp_")
                            }
                            // Validate catalog and placements against the prospective configuration
                            // before any profile, group or auxiliary store is modified.
                            val prospectiveGroups = incoming["documentGroupConfiguration"]
                                ?.let { parseDocumentGroupConfiguration(it).groups }
                                ?: loadDocumentGroupConfiguration(context).groups
                            val knownDocumentIds = documentDisplayOptions.map { it.first }.toSet()
                            val importedCatalogIds = incoming["documentCatalogManifest"]?.let { rawManifest ->
                                val manifest = org.json.JSONArray(rawManifest)
                                buildSet {
                                    for (index in 0 until manifest.length()) {
                                        val item = manifest.optJSONObject(index)
                                            ?: error("Nieprawidłowy wpis katalogu dokumentów w archiwum.")
                                        val id = item.optString("id").trim()
                                        val title = item.optString("title").trim()
                                        val group = item.optString("group").trim()
                                        require(
                                            id.isNotBlank() && title.isNotBlank() &&
                                                migrateDocumentGroupName(group) in prospectiveGroups
                                        ) {
                                            "Archiwum zawiera nieprawidłowy opis dokumentu: $id."
                                        }
                                        require(add(id)) { "Archiwum zawiera powtórzony identyfikator dokumentu: $id." }
                                    }
                                }
                            } ?: knownDocumentIds
                            val importedPlacements = incoming.filterKeys {
                                it.startsWith("dp_") &&
                                    it.removePrefix("dp_") in knownDocumentIds &&
                                    it.removePrefix("dp_") in importedCatalogIds
                            }.mapKeys { it.key.removePrefix("dp_") }
                            require(importedPlacements.values.all { it in setOf("dashboard", "other", "hidden") }) {
                                "Archiwum zawiera nieprawidłowe ustawienie widoczności dokumentu."
                            }
                            // Validate every known auxiliary section before the first persistent write.
                            // Individual stores still perform content and device-specific validation.
                            RestoreArchivePreflight.validate(incoming)
                            incoming[LocalAccessCredentialStore.ARCHIVE_PIN]?.let { LocalAccessCredentialStore.preflightArchivePin(context, it) }
                            incoming["privateSourceRecordArchive"]?.let { RestoreArchivePreflight.parseDocumentFields(it) }
                            val restoredAppearance = incoming["applicationAppearanceArchive"]?.let(RecoveryAppearanceCodec::decode)
                            val mergedProfile = mergeProfileForRestore(current, profileValues)
                            RestoreProgressJournal.begin(context)
                            DemoIdentityStore.save(context, mergedProfile)
                            RestoreProgressJournal.mark(context, RestoreProgressJournal.Phase.AUXILIARY_STORES)
                            incoming["documentGroupConfiguration"]?.let { importDocumentGroupConfiguration(context, it) }
                            incoming["churchDocumentArchive"]?.let { ChurchDocumentStore.importArchive(context, it) }
                            incoming["familyEntityDocumentArchive"]?.let { FamilyEntityDocumentStore.importArchive(context, it) }
                            incoming["officialDocumentArchive"]?.let { OfficialDocumentStore.importArchive(context, it) }
                            incoming["privateSourceRecordArchive"]?.let { PrivateSourceRecordStore.importArchive(context, it) }
                            restoredAppearance?.let { ApplicationAppearanceStore.save(context, it) }
                            incoming["signedPdfArchive"]?.let { importSignedPdfArchive(context, it) }
                            incoming["brandAssetArchive"]?.let { DocumentBrandStore.importArchive(context, it) }
                            incoming["professionalQualificationArchive"]?.let { importProfessionalQualificationArchive(context, it) }
                            incoming["familyHealthArchive"]?.let { importFamilyHealthArchive(context, it) }
                            incoming["medicalHistoryArchive"]?.let { importMedicalHistoryArchive(context, it) }
                            incoming["importedAttachmentArchive"]?.let { pl.gov.obywatel.android.data.ImportedDocumentStore.importArchive(context, it) }
                            incoming["originalAttachmentArchive"]?.let { importOriginalAttachmentArchive(context, it) }
                            incoming["identityDocumentsArchive"]?.let { pl.gov.obywatel.android.ui.identity.importIdentityDocumentsArchive(context, it) }
                            incoming["localRegistryArchive"]?.let { pl.gov.obywatel.android.ui.registry.importLocalRegistryArchive(context, it) }
                            incoming["activityHistoryArchive"]?.let { importActivityHistoryArchive(context, it) }
                            RestoreProgressJournal.mark(context, RestoreProgressJournal.Phase.PRESENTATION)
                            LegitimacyPreviewSettingsStore.importAll(context, incoming)
                            if (importedPlacements.isNotEmpty()) {
                                // Ustawienia z jawnie wskazanego archiwum mają pierwszeństwo
                                // przed wartościami lokalnymi, również dla służby zbrojnej.
                                val mergedPlacements = loadDocumentPlacements(context).toMutableMap().apply {
                                    putAll(importedPlacements)
                                }
                                saveDocumentPlacements(context, mergedPlacements)
                                val verifiedPlacements = loadDocumentPlacements(context)
                                require(importedPlacements.all { (id, placement) -> verifiedPlacements[id] == placement }) {
                                    "Weryfikacja importu nie potwierdziła wszystkich ustawień widoczności dokumentów."
                                }
                                placementUpdate = verifiedPlacements
                            }
                            RestoreProgressJournal.mark(context, RestoreProgressJournal.Phase.VERIFICATION)
                            if (pendingRecoveryFolder != null) {
                                incoming["churchDocumentArchive"]?.let { require(ChurchDocumentStore.loadStrict(context) == RestoreArchivePreflight.parseDocumentFields(it)) }
                                incoming["familyEntityDocumentArchive"]?.let { require(FamilyEntityDocumentStore.loadStrict(context) == RestoreArchivePreflight.parseDocumentFields(it)) }
                                incoming["officialDocumentArchive"]?.let { require(OfficialDocumentStore.loadStrict(context) == RestoreArchivePreflight.parseDocumentFields(it)) }
                                incoming["privateSourceRecordArchive"]?.let { require(RestoreArchivePreflight.parseDocumentFields(PrivateSourceRecordStore.exportArchive(context)) == RestoreArchivePreflight.parseDocumentFields(it)) }
                                restoredAppearance?.let { require(ApplicationAppearanceStore.load(context) == it) }
                            }
                            val persisted = DemoIdentityStore.loadStrict(context)
                            require(persisted == mergedProfile) {
                                "Weryfikacja zapisu nie powiodła się. Dane profilu nie odpowiadają importowi."
                            }
                            val auxiliaryCount = incoming.keys.count {
                                it.startsWith("cs_") || it.startsWith("dp_") ||
                                    it in setOf(
                                        "documentCatalogManifest", "documentCatalogGroupOrder", "documentGroupConfiguration", "documentEditorSchemaVersion", "churchDocumentArchive", "familyEntityDocumentArchive", "officialDocumentArchive",
                                        "signedPdfArchive", "brandAssetArchive", "professionalQualificationArchive",
                                        "familyHealthArchive", "medicalHistoryArchive", "importedAttachmentArchive", "originalAttachmentArchive",
                                        "identityDocumentsArchive", "localRegistryArchive", "activityHistoryArchive"
                                    )
                            }
                            // Auxiliary sections are not independently read back here.
                            // Count only profile values and placements actually checked above.
                            incoming[LocalAccessCredentialStore.ARCHIVE_PIN]?.let { LocalAccessCredentialStore.restoreArchivePin(context, it) }
                            RestoreProgressJournal.complete(context)
                            "Potwierdzono ${profileValues.size} pól profilu oraz ${importedPlacements.size} ustawień widoczności. " +
                                "Archiwum zawierało $auxiliaryCount pól pomocniczych; zakończono wywołania ich importu, ale nie wykonano pełnego niezależnego odczytu wszystkich magazynów. " +
                                "Łącznie profil zawiera ${persisted.size} pól."
                                }
                                outcome to placementUpdate
                            }
                            result.first.onSuccess { message ->
                                pendingRecoveryFolder?.let { recoveryRestored = it }
                                pendingRecoveryFolder = null
                                result.second?.let { documentPlacements = it }
                                importStatus = message
                            }.onFailure {
                                importStatus = if (RestoreProgressJournal.warning(context) != null)
                                    "Import przerwany. Sprawdź ostrzeżenie o możliwym częściowym zapisie."
                                else "Import nie został rozpoczęty. Sprawdź strukturę i zgodność archiwum."
                            }
                            pendingImport = null
                            pendingRecoveryFolder = null
                            importBusy = false
                        }
                    }) { Text(if (importBusy) "Importowanie…" else "Importuj i zweryfikuj") }
                },
                dismissButton = { TextButton(enabled = !importBusy, onClick = { pendingImport = null; pendingRecoveryFolder = null }) { Text("Anuluj") } }
            )
        }
    }
}




@Composable
private fun MoreMenuScreen(
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenLegalInformation: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Więcej", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Informacje, bezpieczeństwo i ustawienia", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        ProfileActionCard("Historia działań", "Lista czynności w aplikacji", Icons.Filled.CalendarMonth, onOpenHistory)
        val diagnosticState by AppDiagnostics.log.state.collectAsState()
        val diagnosticCount = unreadDiagnosticCount(diagnosticState)
        ProfileActionCard("Powiadomienia",
            if (diagnosticCount > 0) "Ustawienia, historia i przypomnienia · nowe DEBUG/ERROR: $diagnosticCount"
            else "Ustawienia, historia i przypomnienia", Icons.Filled.NotificationsNone, onOpenNotifications)
        ProfileActionCard("Ustawienia", "Dane, wygląd i preferencje", Icons.Filled.Settings, onOpenSettings)
        ProfileActionCard("Informacje prawne", "Podstawy prawne, prawa obywatelskie i zasady działania aplikacji", Icons.Filled.Description, onOpenLegalInformation)
        ProfileActionCard("Pomoc i informacje", "Instrukcje korzystania z aplikacji", Icons.Filled.Info, onOpenHelp)
    }
}

@Composable
private fun ProfileLandingScreen(
    onOpenDocuments: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCertificates: () -> Unit
) {
    val context = LocalContext.current
    val fields = remember { DemoIdentityStore.load(context) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Więcej", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        CivicIllustrationBanner(
            imageRes = R.drawable.header_logo_panel,
            description = "Panel znaku i identyfikacji aplikacji"
        )
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        listOf(fields["firstNames"], fields["lastName"]).filterNot { it.isNullOrBlank() }.joinToString(" ").ifBlank { "Użytkownik" },
                        color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold
                    )
                    Text("Profil użytkownika", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        ProfileActionCard("Dokumenty i dane", "Przeglądaj dane i oświadczenia", Icons.Filled.CreditCard, onOpenDocuments)
        ProfileActionCard("Certyfikaty", "Generowanie certyfikatów oraz zarządzanie wzorami, podpisami i pieczęciami", Icons.Filled.Description, onOpenCertificates)
        ProfileActionCard("Ustawienia", "Otwórz menu zarządzania danymi", Icons.Filled.Settings, onOpenSettings)
        Text(
            "Dane profilu możesz uzupełniać i aktualizować w ustawieniach.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall
        )
    }
}


@Composable
private fun ServiceDetailScreen(title: String, onBack: () -> Unit, onOpenDocuments: () -> Unit) {
    val descriptions = mapOf(
        "Polak za granicą" to "Informacje dla obywateli przebywających poza granicami kraju.",
        "Płatności" to "Informacje o opłatach i usługach płatniczych.",
        "Zdrowie" to "Informacje zdrowotne i odnośniki do usług związanych ze zdrowiem.",
        "Transport" to "Informacje transportowe i dane związane z podróżą.",
        "Mandaty" to "Informacje dotyczące mandatów i dane związane ze sprawami kierowcy.",
        "Sprawdź PESEL" to "Informacje dotyczące numeru PESEL.",
        "Zastrzeż PESEL" to "Informacje dotyczące zastrzeżenia numeru PESEL.",
        "Bilety" to "Informacje i dane dotyczące biletów.",
        "Bezpieczeństwo" to "Ustawienia prywatności, wskazówki bezpieczeństwa i informacje o ochronie danych.",
        "Środowisko" to "Informacje środowiskowe i lokalne materiały edukacyjne.",
        "Pozostałe" to "Katalog dodatkowych modułów i informacji."
    )
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("‹  Powrót do usług", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 6.dp))
        Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        CivicIllustrationBanner(
            imageRes = when (title) {
                "Zdrowie" -> R.drawable.navigation_help
                "Polak za granicą", "Transport", "Bilety" -> R.drawable.navigation_mountain_landscape
                "Środowisko" -> R.drawable.navigation_services
                else -> R.drawable.navigation_profile
            },
            description = "Ilustracja tematyczna modułu $title"
        )
        if (title == "Asystent") {
            pl.gov.obywatel.android.ai.speech.dictation.LocalDictationPanel()
        } else {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(descriptions[title] ?: "Moduł informacyjny.", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        if (title == "Bezpieczeństwo") {
            ProfileActionCard("Dane i dokumenty", "Otwórz formularz danych", Icons.Filled.Security, onOpenDocuments)
        }
        if (title == "Zdrowie") {
            ProfileActionCard("Dane o niepełnosprawności", "Otwórz ewidencję dokumentów i wskazań", Icons.Filled.HealthAndSafety, onOpenDocuments)
        }
        Text("Dostępne funkcje i zakres danych są opisane bezpośrednio w poszczególnych modułach.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}


@Composable
internal fun BrandMark() {
    val context = LocalContext.current
    val appearance = LocalApplicationAppearance.current
    Image(
        painter = painterResource(applicationDrawable(context, appearance.headerEmblem,
            R.drawable.file_00000000532082108d561dcd2385f8f9)),
        contentDescription = "Godło aplikacji",
        modifier = Modifier.size(48.dp),
        contentScale = ContentScale.Fit
    )
}






internal fun documentSearchMatches(query: String, id: String, title: String, group: String): Boolean {
    fun normalize(value: String): String = java.text.Normalizer.normalize(
        value.lowercase(java.util.Locale.ROOT).replace('ł', 'l'),
        java.text.Normalizer.Form.NFD
    ).replace(Regex("\\p{M}+"), "")
    val searchable = normalize("$title $group " + id.replace('_', ' '))
    return normalize(query).trim().split(Regex("\\s+")).all { it in searchable }
}

@Composable
private fun DocumentVisibilitySettingsScreen(
    documentPlacements: Map<String, String>,
    onDocumentPlacementsChange: (Map<String, String>) -> Unit,
    documentCardStyle: String,
    onDocumentCardStyleChange: (String) -> Unit,
    defaultDocumentIcon: String,
    onDefaultDocumentIconChange: (String) -> Unit,
    documentIconOverrides: Map<String, String>,
    onDocumentIconOverridesChange: (Map<String, String>) -> Unit,
    embedded: Boolean = false,
    onBack: () -> Unit
) {
    BackHandler(enabled = embedded, onBack = onBack)
    var defaultIconMenu by remember { mutableStateOf(false) }
    var expandedDocumentIcon by remember { mutableStateOf<String?>(null) }
    var documentQuery by rememberSaveable { mutableStateOf("") }
    var expandedVisibilityGroups by remember(documentQuery) {
        mutableStateOf(if (documentQuery.isNotBlank()) documentVisibilityGroupOrder.toSet() else emptySet())
    }
    Column(
        modifier = if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("‹  Powrót do ustawień", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 5.dp))
        Text("Widoczność dokumentów", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text("Dla każdego dokumentu wybierz miejsce wyświetlania. Ukrycie dokumentu nie usuwa jego danych ani załączników.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = documentQuery, onValueChange = { documentQuery = it },
            label = { Text("Szukaj dokumentu") }, singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("visibility-document-search"),
            trailingIcon = {
                if (documentQuery.isNotEmpty()) TextButton(onClick = { documentQuery = "" }) { Text("Wyczyść") }
            }
        )
        CollapsibleGraphicSettingsSection("Wygląd kafelków w oknie Dokumenty") {
        Text("Wybierz sposób prezentacji dokumentów.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text("Domyślna ikona dokumentów", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        Text("Ustawienie obejmuje wszystkie dokumenty. Ikona indywidualna wybrana niżej ma pierwszeństwo.", color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
        Box {
            OutlinedButton(onClick = { defaultIconMenu = true }, modifier = Modifier.fillMaxWidth().testTag("document-default-icon-selector")) {
                Text(if (defaultDocumentIcon == "automatic") "Automatycznie — ikona przypisana do dokumentu"
                    else documentIconChoices.firstOrNull { it.first == defaultDocumentIcon }?.second ?: "Wybierz ikonę")
            }
            DropdownMenu(expanded = defaultIconMenu, onDismissRequest = { defaultIconMenu = false }) {
                DropdownMenuItem(text = { Text("Automatycznie — ikona przypisana do dokumentu") }, onClick = {
                    onDefaultDocumentIconChange("automatic"); defaultIconMenu = false
                }, modifier = Modifier.testTag("document-default-icon-option-automatic"))
                documentIconChoices.forEach { (resource, label) ->
                    DropdownMenuItem(text = { Text(label) }, onClick = {
                        onDefaultDocumentIconChange(resource); defaultIconMenu = false
                    }, modifier = Modifier.testTag("document-default-icon-option-$resource"))
                }
            }
        }
        listOf("large" to "Duże kafelki", "small" to "Małe kafelki", "list" to "Kafelki listy").forEach { (value, label) ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(if (documentCardStyle == value) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                    .clickable { onDocumentCardStyleChange(value) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = documentCardStyle == value, onClick = { onDocumentCardStyleChange(value) })
                Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
            }
        }
        }
        val groupedVisibilityDocuments = documentDisplayOptions
            .distinctBy { it.first }
            .filter { (id, title, _) -> documentSearchMatches(documentQuery, id, title, documentVisibilityGroup(id)) }
            .groupBy { (id, _, _) -> documentVisibilityGroup(id) }
        if (groupedVisibilityDocuments.isEmpty()) {
            Text("Nie znaleziono dokumentów. Zmień wyszukiwaną frazę.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val visibilityGroupOrder = documentVisibilityGroupOrder
        visibilityGroupOrder.forEach { groupTitle ->
            val groupDocuments = groupedVisibilityDocuments[groupTitle].orEmpty()
            if (groupDocuments.isEmpty()) return@forEach
            val expanded = groupTitle in expandedVisibilityGroups
            MoreResourceTile(groupTitle, "${groupDocuments.size} dokumentów", documentGroupIconResource(groupTitle),
                if (expanded) "Zwiń  ⌃" else "Rozwiń  ⌄") {
                expandedVisibilityGroups = if (expanded) expandedVisibilityGroups - groupTitle else expandedVisibilityGroups + groupTitle
            }
            if (expanded) {
                Column(Modifier.fillMaxWidth().padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    groupDocuments.forEach { (id, title, _) ->
                        MoreTileSurface(Modifier.testTag("visibility-document-$id")) {
                            val context = LocalContext.current
                            MoreTileHeading(title, "Widoczność i ikona", leading = {
                                Image(
                                    painter = painterResource(resolveDocumentIconResource(context, id, defaultDocumentIcon, documentIconOverrides)),
                                    contentDescription = "Ikona: $title",
                                    modifier = Modifier.size(32.dp),
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.primary)
                                )
                            }, trailing = {
                                Box {
                                    TextButton(
                                        onClick = { expandedDocumentIcon = if (expandedDocumentIcon == id) null else id },
                                        modifier = Modifier.testTag("document-icon-selector-$id")
                                    ) {
                                        val selectedIconLabel = documentIconChoices.firstOrNull {
                                            it.first == documentIconOverrides[id]
                                        }?.second
                                        Text(selectedIconLabel ?: "Ikona", style = MaterialTheme.typography.labelSmall)
                                    }
                                    DropdownMenu(
                                        expanded = expandedDocumentIcon == id,
                                        onDismissRequest = { expandedDocumentIcon = null }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Automatycznie — ikona przypisana do dokumentu") },
                                            onClick = {
                                                onDocumentIconOverridesChange(documentIconOverrides - id)
                                                expandedDocumentIcon = null
                                            },
                                            modifier = Modifier.testTag("document-icon-option-$id-automatic")
                                        )
                                        documentIconChoices.forEach { (resource, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                onClick = {
                                                    onDocumentIconOverridesChange(documentIconOverrides + (id to resource))
                                                    expandedDocumentIcon = null
                                                },
                                                modifier = Modifier.testTag("document-icon-option-$id-$resource")
                                            )
                                        }
                                    }
                                }
                            })
                            Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 8.dp)) {
                                listOf("dashboard" to "Dokument", "other" to "Inny dokument", "hidden" to "Ukryj").forEach { (value, label) ->
                                    Row(
                                        modifier = Modifier.testTag("document-placement-$id-$value")
                                            .clickable { onDocumentPlacementsChange(documentPlacements + (id to value)) },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        RadioButton(
                                            selected = documentPlacements[id] == value,
                                            onClick = { onDocumentPlacementsChange(documentPlacements + (id to value)) },
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ContactBusinessCardScreen(embedded: Boolean = false, onBack: () -> Unit) {
    val context = LocalContext.current
    val fields = remember { mutableStateMapOf<String, String>().apply {
        putAll(OfficialDocumentStore.load(context)["contact_business_card"].orEmpty())
    } }
    var status by remember { mutableStateOf("") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageQrFrames by remember { mutableStateOf<List<ContactImageQrFrame>>(emptyList()) }
    var imageQrIndex by remember { mutableIntStateOf(0) }
    var imageQrMode by remember { mutableStateOf("logo_photo") }
    val scannedImageQrFrames = remember { mutableStateListOf<String>() }
    val logoBytes = remember(fields["companyLogo"]) {
        fields["companyLogo"]?.takeIf { it.isNotBlank() }?.let { runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull() }
    }
    var logoBitmap by remember(logoBytes) { mutableStateOf(logoBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }) }
    var qrBranding by remember { mutableStateOf(if (logoBitmap == null) QR_BRAND_NONE else QR_BRAND_FILE) }
    var showQr by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Nie można odczytać zdjęcia.")
        }.onSuccess { bytes ->
            if (bytes.size > 5 * 1024 * 1024) status = "Zdjęcie przekracza limit 5 MB."
            else fields["photo"] = Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.onFailure { status = it.message ?: "Błąd zdjęcia." }
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Nie można odczytać logo.")
        }.onSuccess { bytes ->
            if (bytes.size > 2 * 1024 * 1024) status = "Logo przekracza limit 2 MB."
            else {
                fields["companyLogo"] = Base64.encodeToString(bytes, Base64.NO_WRAP)
                logoBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                qrBranding = QR_BRAND_FILE
            }
        }.onFailure { status = it.message ?: "Nie można odczytać logo." }
    }
    val imageQrScanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let { raw ->
            runCatching {
                require(raw.startsWith("BCARDIMG1|")) { "Zeskanowany kod nie należy do transferu obrazu wizytówki." }
                val parts = raw.split("|", limit = 5)
                require(parts.size == 5) { "Nieprawidłowa klatka QR." }
                val expected = parts[3].toIntOrNull() ?: error("Nieprawidłowa liczba klatek.")
                require(expected in 1..16) { "Nieprawidłowa liczba klatek." }
                val existing = scannedImageQrFrames.filter { it.split("|", limit = 5).getOrNull(1) == parts[1] }
                if (existing.none { it.split("|", limit = 5).getOrNull(2) == parts[2] }) scannedImageQrFrames.add(raw)
                val received = scannedImageQrFrames.filter { it.split("|", limit = 5).getOrNull(1) == parts[1] }
                if (received.size == expected) {
                    val images = ContactImageQrTransfer.assemble(received)
                    images["logo"]?.let { fields["companyLogo"] = Base64.encodeToString(it, Base64.NO_WRAP) }
                    images["photo"]?.let { fields["photo"] = Base64.encodeToString(it, Base64.NO_WRAP) }
                    images["logo"]?.let { logoBitmap = BitmapFactory.decodeByteArray(it, 0, it.size); qrBranding = QR_BRAND_FILE }
                    OfficialDocumentStore.save(context, OfficialDocumentStore.load(context) +
                        ("contact_business_card" to fields.toMap()))
                    scannedImageQrFrames.clear()
                    status = "Odtworzono i zapisano obrazy wizytówki z kodów QR."
                } else {
                    status = "Odebrano część ${parts[2]} z ${expected}. Zeskanuj kolejną część."
                }
            }.onFailure { status = "Nie udało się odczytać klatki QR: ${it.message}" }
        }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Nie można odczytać pliku.")
                    require(bytes.size <= 10 * 1024 * 1024) { "Plik VCF przekracza limit 10 MB." }
                    val raw = Charsets.UTF_8.newDecoder()
                        .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                        .decode(java.nio.ByteBuffer.wrap(bytes)).toString()
                    ContactBusinessCardCodec.decode(raw)
                }
            }
            result.onSuccess { imported ->
                fields.clear(); fields.putAll(imported)
                qrBitmap = null; showQr = false
                status = "Zaimportowano wizytówkę. Sprawdź dane i zapisz zmiany."
            }.onFailure { status = "Import nie powiódł się: ${it.message}" }
        }
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/vcard")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val bytes = ContactBusinessCardCodec.encode(fields.toMap()).toByteArray(Charsets.UTF_8)
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("Nie można zapisać pliku.")
                ActivityHistoryStore.record(context, "Import i eksport", "Wyeksportowano wizytówkę vCard")
            }.onSuccess { status = "Wizytówka została wyeksportowana do pliku VCF." }
                .onFailure {
                    ActivityHistoryStore.record(context, "Import i eksport", "Eksport wizytówki vCard", outcome = "Błąd")
                    status = "Eksport nie powiódł się: ${it.message}"
                }
        }
    }
    val photoBytes = remember(fields["photo"]) {
        fields["photo"]?.takeIf { it.isNotBlank() }?.let { runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull() }
    }
    val photoBitmap = remember(photoBytes) {
        photoBytes?.let { bytes ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 900 || bounds.outHeight / sample > 900) sample *= 2
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }
    Column(if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!embedded) Text("‹  Powrót", color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 5.dp))
        Text("Wizytówka kontaktowa", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Edytowalna wizytówka osoby, specjalisty lub organizacji. Dane są przechowywane lokalnie. Kod QR nie potwierdza tożsamości, kwalifikacji ani umocowania.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Fotografia i logo", fontWeight = FontWeight.Bold)
                if (photoBitmap != null) Image(photoBitmap.asImageBitmap(), contentDescription = "Zdjęcie wizytówki",
                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { photoPicker.launch("image/*") }) { Text(if (photoBitmap == null) "Dodaj zdjęcie" else "Zmień zdjęcie") }
                    if (fields["photo"].orEmpty().isNotBlank()) TextButton(onClick = { fields["photo"] = "" }) { Text("Usuń") }
                }
                DemoDataField("logoUrl", "Adres logo (opcjonalny)", fields)
                if (logoBitmap != null) Image(logoBitmap!!.asImageBitmap(), contentDescription = "Logo firmy",
                    modifier = Modifier.size(96.dp), contentScale = ContentScale.Fit)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { logoPicker.launch("image/*") }) { Text(if (logoBitmap == null) "Dodaj logo firmy" else "Zmień logo firmy") }
                    if (logoBitmap != null) TextButton(onClick = {
                        fields["companyLogo"] = ""; logoBitmap = null; qrBranding = QR_BRAND_NONE
                    }) { Text("Usuń logo") }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dane osoby i organizacji", fontWeight = FontWeight.Bold)
                listOf(
                    "firstNames" to "Imię / imiona", "lastName" to "Nazwisko",
                    "honorificPrefix" to "Tytuły i formy grzecznościowe przed nazwiskiem",
                    "honorificSuffix" to "Tytuły, stopnie i oznaczenia po nazwisku",
                    "contactTitle" to "Stanowisko / funkcja", "contactOrganization" to "Organizacja / firma / instytucja",
                    "department" to "Dział / jednostka", "roleDescription" to "Opis roli zawodowej lub społecznej",
                    "contactPhone" to "Telefon główny", "phoneMobile" to "Telefon komórkowy",
                    "phoneWork" to "Telefon służbowy", "contactEmail" to "Adres poczty elektronicznej",
                    "contactAddress" to "Adres kontaktowy", "contactUrl" to "Strona internetowa",
                    "socialFacebook" to "Facebook", "socialInstagram" to "Instagram",
                    "socialLinkedin" to "LinkedIn", "socialYoutube" to "YouTube",
                    "socialX" to "X / Twitter", "socialOther" to "Pozostałe media społecznościowe",
                    "competencies" to "Kompetencje, specjalizacje i obszary wiedzy",
                    "qualifications" to "Kwalifikacje, wykształcenie, certyfikaty i uprawnienia",
                    "services" to "Oferowane usługi i zakres współpracy",
                    "languages" to "Języki komunikacji", "availability" to "Godziny / sposób dostępności",
                    "contactNotes" to "Dodatkowe informacje"
                ).forEach { (key, label) -> DemoDataField(key, label, fields) }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Przenoszenie logo i zdjęcia przez QR", fontWeight = FontWeight.Bold)
                Text("Program automatycznie zmniejsza obrazy do miniatur JPEG 128 × 128 i dzieli dane na kolejne, ponumerowane kody QR. Oryginalne zdjęcie i logo pozostają bez zmian w zapisanej wizytówce.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = imageQrMode == "logo", onClick = { imageQrMode = "logo" })
                    Text("Samo logo")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = imageQrMode == "logo_photo", onClick = { imageQrMode = "logo_photo" })
                    Text("Logo razem ze zdjęciem")
                }
                Button(onClick = {
                    scope.launch {
                        val result = withContext(Dispatchers.Default) {
                            runCatching {
                                val logo = logoBytes ?: error("Dodaj logo firmy.")
                                val photo = if (imageQrMode == "logo_photo") photoBytes
                                    ?: error("Dodaj zdjęcie albo wybierz opcję «Samo logo».") else null
                                ContactImageQrTransfer.createFrames(logo, photo)
                            }
                        }
                        result.onSuccess { frames ->
                            imageQrFrames = frames
                            imageQrIndex = 0
                            status = "Przygotowano ${frames.size} kodów QR. Zeskanuj wszystkie po kolei."
                        }.onFailure { status = it.message ?: "Nie udało się przygotować obrazów do QR." }
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (imageQrMode == "logo") "Konwertuj logo na kod QR" else "Konwertuj logo i zdjęcie na kody QR")
                }
                OutlinedButton(onClick = {
                    val options = ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                        .setPrompt("Zeskanuj kolejną część obrazu wizytówki").setBeepEnabled(false)
                    imageQrScanner.launch(options)
                }, modifier = Modifier.fillMaxWidth()) { Text("Odbierz obrazy z kodów QR") }
                if (scannedImageQrFrames.isNotEmpty()) {
                    Text("Odebrane części: ${scannedImageQrFrames.size}. Skanuj kolejne kody z tego samego transferu.",
                        style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { scannedImageQrFrames.clear(); status = "Wyczyszczono nieukończony transfer." }) {
                        Text("Anuluj odbieranie")
                    }
                }
                if (imageQrFrames.isNotEmpty()) {
                    val frame = imageQrFrames[imageQrIndex]
                    Text("Część ${frame.index} z ${frame.total} · identyfikator ${frame.transferId}",
                        style = MaterialTheme.typography.titleSmall)
                    Image(frame.bitmap.asImageBitmap(), contentDescription = "Klatka QR ${frame.index} z ${frame.total}",
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { imageQrIndex = (imageQrIndex - 1).coerceAtLeast(0) },
                            enabled = imageQrIndex > 0) { Text("Poprzedni kod") }
                        Text("${frame.index}/${frame.total}", style = MaterialTheme.typography.labelLarge)
                        OutlinedButton(onClick = { imageQrIndex = (imageQrIndex + 1).coerceAtMost(imageQrFrames.lastIndex) },
                            enabled = imageQrIndex < imageQrFrames.lastIndex) { Text("Następny kod") }
                    }
                    Text("Odbiorca musi zeskanować każdą część tego transferu. Oryginalne zdjęcie nie jest przesyłane — kod zawiera skompresowaną miniaturę. Maksymalnie 16 części na transfer.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Zapis i wymiana danych", fontWeight = FontWeight.Bold)
                Button(onClick = {
                    runCatching {
                        require(fields["firstNames"].orEmpty().isNotBlank() || fields["lastName"].orEmpty().isNotBlank() ||
                            fields["contactOrganization"].orEmpty().isNotBlank()) { "Uzupełnij imię i nazwisko albo nazwę organizacji." }
                        ContactBusinessCardCodec.encode(fields.toMap())
                        OfficialDocumentStore.save(context, OfficialDocumentStore.load(context) +
                            ("contact_business_card" to fields.toMap()))
                    }.onSuccess { status = "Zapisano wizytówkę lokalnie." }
                        .onFailure { status = it.message ?: "Błąd zapisu." }
                }, modifier = Modifier.fillMaxWidth()) { Text("Zapisz wizytówkę") }
                OutlinedButton(onClick = { exportPicker.launch("wizytowka-kontaktowa.vcf") },
                    modifier = Modifier.fillMaxWidth()) { Text("Eksportuj wizytówkę do VCF") }
                OutlinedButton(onClick = { importPicker.launch(arrayOf("text/vcard", "text/x-vcard", "text/vcf", "text/plain", "*/*")) },
                    modifier = Modifier.fillMaxWidth()) { Text("Importuj wizytówkę z VCF") }
                OutlinedButton(onClick = {
                    runCatching {
                        val vcard = ContactBusinessCardCodec.encode(fields.toMap())
                        generateBrandedQr(context, vcard, qrBranding, if (qrBranding == QR_BRAND_FILE) logoBitmap else null)
                    }.onSuccess { bitmap -> qrBitmap = bitmap; showQr = true; status = "Wygenerowano kod QR z treścią wizytówki." }
                        .onFailure { status = it.message ?: "Nie udało się wygenerować QR." }
                }, modifier = Modifier.fillMaxWidth()) { Text("Generuj kod QR z wizytówką") }
                Text("Oznaczenie kodu QR", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = qrBranding == QR_BRAND_NONE, onClick = { qrBranding = QR_BRAND_NONE })
                    Text("Bez logo")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = qrBranding == QR_BRAND_FILE, onClick = {
                        if (logoBitmap != null) qrBranding = QR_BRAND_FILE else logoPicker.launch("image/*")
                    })
                    Text("Logo własne")
                }
                if (showQr && qrBitmap != null) {
                    Image(qrBitmap!!.asImageBitmap(), contentDescription = "Kod QR wizytówki",
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(8.dp))
                    Text("QR zawiera pełną treść wizytówki. Rozbudowane wizytówki mogą przekroczyć pojemność pojedynczego kodu; wtedy użyj eksportu VCF albo umieść w QR wyłącznie adres strony wizytówki.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DocumentEditorCatalogScreen(
    onOpenDocument: (String) -> Unit,
    embedded: Boolean = false,
    onBack: () -> Unit
) {
    BackHandler(enabled = embedded, onBack = onBack)
    var documentQuery by rememberSaveable { mutableStateOf("") }
    var expandedGroups by remember(documentQuery) {
        mutableStateOf(if (documentQuery.isNotBlank()) documentVisibilityGroupOrder.toSet() else emptySet())
    }
    val documents = documentDisplayOptions.distinctBy { it.first }
        .filter { (id, title, _) -> documentSearchMatches(documentQuery, id, title, documentVisibilityGroup(id)) }
    Column(
        modifier = if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("‹  Powrót do ustawień", color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 5.dp))
        Text("Edytuj dane dokumentów", style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        Text("Dokumenty są uporządkowane według ich przeznaczenia. Każdy dokument ma przypisaną stałą grupę.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = documentQuery, onValueChange = { documentQuery = it },
            label = { Text("Szukaj dokumentu") }, singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("editor-document-search"),
            trailingIcon = {
                if (documentQuery.isNotEmpty()) TextButton(onClick = { documentQuery = "" }) { Text("Wyczyść") }
            }
        )
        if (documents.isEmpty()) Text("Nie znaleziono dokumentów. Zmień wyszukiwaną frazę.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        documentVisibilityGroupOrder.forEach { group ->
            val entries = documents.filter { documentVisibilityGroup(it.first) == group }
                .sortedBy { it.second.lowercase(java.util.Locale("pl", "PL")) }
            if (entries.isNotEmpty()) {
                val expanded = group in expandedGroups
                MoreResourceTile(group, "${entries.size} dokumentów", documentGroupIconResource(group),
                    if (expanded) "Zwiń  ⌃" else "Rozwiń  ⌄") {
                    expandedGroups = if (expanded) expandedGroups - group else expandedGroups + group
                }
                if (expanded) {
                    Column(Modifier.fillMaxWidth().padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        entries.forEach { (id, title, iconRes) ->
                            MoreResourceTile(title, "Dane i dokument", iconRes, "Edytuj  ›",
                                modifier = Modifier.testTag("settings-document-$id")) { onOpenDocument(id) }
                        }
                    }
                }
            }
        }
        Text("Liczba dokumentów: ${documents.size}. Każdy dokument jest przypisany do jednej grupy.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SettingsMenuScreen(
    documentPlacements: Map<String, String>,
    onManageApplicationAppearance: () -> Unit,
    inlineAppearance: @Composable (collapse: () -> Unit) -> Unit,
    inlineVisibility: @Composable (collapse: () -> Unit) -> Unit,
    onOpenSettingsDocument: (String) -> Unit,
    onOpenSignedPdf: () -> Unit,
    onOpenDonationLedger: (String) -> Unit,
    onManageAi: () -> Unit,
    onOpenAiTool: (AiToolEntry) -> Unit,
    onManageMail: () -> Unit,
    onOpenOfficialMail: () -> Unit,
    onManageNotifications: () -> Unit,
    onManageNextcloud: () -> Unit,
    onManageTranslationLanguages: () -> Unit,
    onManageTorClients: () -> Unit,
    onOpenStudiaOnlineArchive: () -> Unit,
    onManageCredentialAppearance: () -> Unit,
    onManageDocumentEditing: () -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenIdentityDesigner: () -> Unit,
    onOpenImportedDocuments: () -> Unit,
    onOpenPaymentLedger: () -> Unit,
    onDocumentPlacementsChange: (Map<String, String>) -> Unit,
    onBack: () -> Unit,
    onManageDocumentVisibility: () -> Unit,
    onManageDocumentBrandAssets: () -> Unit,
    onManageJsonCatalog: () -> Unit,
    onEditDocumentBranding: (String) -> Unit,
    onEditDocuments: (String) -> Unit,
    onEditDisability: () -> Unit,
    onEditRegistry: () -> Unit,
    onEditReceipts: () -> Unit,
    onEditOtherDocuments: (String) -> Unit,
    onExportAll: () -> Unit,
    onImportAll: () -> Unit,
    onAutomaticRestore: (Map<String, String>, Uri) -> Unit,
    recoveryRestored: Uri?,
    importStatus: String
) {

    val settingsScrollState = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(settingsScrollState)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("‹  Powrót do ekranu głównego", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 5.dp))
        Text("Ustawienia", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text("Zarządzanie danymi", color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium)
        CollapsibleGraphicSettingsSection("Komunikacja i integracje") {
            InlineMenuEntry("Ustawienia AI", "Tryb pracy, rozmowy i modele", "settings-inline-ai") { collapse ->
                InlineMenuViewport { AiSettingsScreen(onBack = collapse) }
            }
            InlineMenuEntry("Poczta elektroniczna", "Konto, IMAP, POP3 i SMTP", "settings-inline-mail") { collapse ->
                InlineMenuViewport { MailSettingsScreen(onBack = collapse) }
            }
            InlineMenuEntry("Powiadomienia", "Ustawienia i historia powiadomień", "settings-inline-notifications") { collapse ->
                InlineMenuViewport { LocalExpiryRemindersScreen(onBack = collapse) }
            }
            InlineMenuEntry("Ustawienia serwera Nextcloud", "Hasła, pliki, kalendarz, sprawy, notatki i tabele", "settings-inline-nextcloud") { collapse ->
                NextcloudSettingsScreen(onBack = collapse, embedded = true)
            }
            InlineMenuEntry("Klienci sieci Tor", "Wybór i zarządzanie klientami", "settings-inline-tor") { collapse ->
                InlineMenuViewport { TorClientSettingsScreen(onBack = collapse) }
            }
            InlineMenuEntry("Języki i tłumaczenia", "Modele, pobieranie i Wi-Fi", "settings-inline-translation") { collapse ->
                InlineMenuViewport { MedicalTranslationLanguagesSettingsScreen(onBack = collapse) }
            }
        }
        CollapsibleGraphicSettingsSection("Funkcje w przygotowaniu") {
            DevelopmentMenuScreen(onBack = {}, embedded = true)
        }
        AndroidIntegrationPlanSection(inlineDetails = true)
        CollapsibleGraphicSettingsSection("Bezpieczeństwo") {
            LocalAccessSettings()
        }
        CollapsibleGraphicSettingsSection("Wygląd aplikacji") {
            InlineMenuEntry("Ustawienia aplikacji", "Motyw, tła, ikony i animacja kafelków", "settings-inline-appearance") { collapse ->
                inlineAppearance(collapse)
            }
            InlineMenuEntry("Widoczność dokumentów", "Wybierz: Dokumenty, Inne dokumenty albo Ukryj", "settings-inline-visibility") { collapse ->
                inlineVisibility(collapse)
            }
            InlineMenuEntry("Wspólny wygląd legitymacji", "Wspólne ustawienia wyglądu i układu dokumentów", "settings-inline-credential-appearance") { collapse ->
                CredentialAppearanceDefaultsScreen(onBack = collapse, embedded = true)
            }
            InlineMenuEntry("Zasoby graficzne dokumentów", "Biblioteka i przypisywanie zasobów graficznych", "settings-inline-brand-assets") { collapse ->
                InlineMenuViewport { DocumentBrandAssetsScreen(onBack = collapse) }
            }
            InlineMenuEntry("Rachunki", "Wzór papierowego rachunku i pole Uwagi", "settings-inline-receipts") { collapse ->
                InlineMenuViewport { ReceiptTemplateSettingsScreen(onBack = collapse) }
            }
        }
        CollapsibleGraphicSettingsSection("Narzędzia") {
            AiToolEntry.entries.forEach { tool ->
                androidx.compose.runtime.key(tool.name) {
                    InlineMenuEntry(tool.title, tool.description, "settings-ai-tool-${tool.name.lowercase(java.util.Locale.ROOT)}") { collapse ->
                        AiToolScreen(tool, onBack = collapse, embedded = true)
                    }
                }
            }
            InlineMenuEntry("Korespondencja urzędowa — ePUAP i e-Doręczenia", "Integracja IMAP i rejestr powiadomień", "settings-official-mail") { collapse ->
                InlineMenuViewport { OfficialMailNotificationScreen(onBack = collapse, onOpenMailSettings = onManageMail) }
            }
            InlineMenuEntry("Edytuj dane dokumentów", "Wszystkie grupy i formularze dokumentów", "settings-edit-all-documents") { collapse ->
                DocumentEditorCatalogScreen(onOpenDocument = onOpenSettingsDocument, embedded = true, onBack = collapse)
            }
            InlineMenuEntry("Baza dokumentów JSON", "Aktualizacja z GitHub, wersja i przywracanie", "settings-inline-json") { collapse ->
                InlineMenuViewport { DocumentCatalogUpdateScreen(onBack = collapse) }
            }
            InlineMenuEntry("Archiwum materiałów – pobierz moje pliki", "Pobieranie materiałów i wybór folderu", "settings-inline-archive") { collapse ->
                InlineMenuViewport { StudiaOnlineBulkDownloadScreen(onBack = collapse) }
            }
            InlineMenuEntry("Certyfikaty", "Biblioteka, podpisy i pieczęcie", "settings-inline-certificates") { collapse ->
                InlineMenuViewport { CertificateStudioScreen(onBack = collapse, onOpenDigitalCertificates = onOpenSignedPdf) }
            }
            InlineMenuEntry("Projektant dokumentów", "Tworzenie dokumentów, podgląd i eksport PDF", "settings-inline-designer") { collapse ->
                InlineMenuViewport { IdentityDocumentsScreen(onBack = collapse) }
            }
            InlineMenuEntry("Pliki i załączniki", "Import i podgląd PDF, DOCX oraz obrazów", "settings-inline-files") { collapse ->
                InlineMenuViewport { DocumentsScreen(onBack = collapse, readOnly = true) }
            }
        }
        CollapsibleGraphicSettingsSection("Kopie zapasowe i przenoszenie danych") {
        InlineMenuEntry("Automatyczna kopia zaszyfrowana", "3 poddokumenty", "settings-automatic-recovery") { collapse ->
            InlineMenuViewport { AutomaticRecoverySettingsScreen(onAutomaticRestore, recoveryRestored, onBack = collapse) }
        }
        Text("Kopia danych vCard", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        Text("Eksport obejmuje pola profilu i ewidencji, w tym załączone dane tekstowe. Plik może zawierać dane wrażliwe — przechowuj go bezpiecznie.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        InlineMenuEntry("Eksportuj wszystkie dane", "Zapisz szyfrowane archiwum .owdb", "settings-inline-export") {
            Button(onClick = onExportAll, modifier = Modifier.fillMaxWidth()) { Text("Wybierz miejsce eksportu") }
        }
        InlineMenuEntry("Importuj dane z pliku", "Otwórz .owdb z hasłem lub starszy plik .vcf", "settings-inline-import") {
            Button(onClick = onImportAll, modifier = Modifier.fillMaxWidth()) { Text("Wybierz plik do importu") }
        }
        if (importStatus.isNotBlank()) Text(importStatus, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }
        CollapsibleGraphicSettingsSection("Finanse") {
            InlineMenuEntry("Rachunki płatnicze", "Rejestr transakcji, walut, kruszców i darowizn", "settings-inline-payment") { collapse ->
                InlineMenuViewport { PaymentLedgerScreen(onBack = collapse, onOpenDonationLedger = onOpenDonationLedger) }
            }
        }
        Text("Dane możesz uzupełniać własnym oświadczeniem, wskazując ich źródło, podstawę i zakres odpowiedzialności.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DisabilitySettingsScreen(onBack: () -> Unit, onEditGraphic: () -> Unit = {}) {
    val context = LocalContext.current
    val fields = remember {
        mutableStateMapOf<String, String>().apply { putAll(DemoIdentityStore.load(context)) }
    }
    val appearance = rememberLegitimacyPreviewSettings("disability")
    var saveMessage by remember { mutableStateOf("") }
    CompositionLocalProvider(
        LocalCredentialFieldVisibility provides CredentialFieldVisibilityBinding("disability", appearance, fields)
    ) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("‹  Powrót", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 6.dp))
        Text("Ustawienia danych o niepełnosprawności", color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Uzupełnij dane zgodnie z posiadanym dokumentem lub informacją źródłową.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onEditGraphic, modifier = Modifier.fillMaxWidth()) {
            Text("Edytuj wygląd graficzny i podgląd orzeczenia / zaświadczenia")
        }
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                CollapsibleGraphicSettingsSection("Źródło dokumentu") {
                val options = listOf(
                    "powiat" to "Zespół powiatowy / miejski",
                    "other_law" to "Inny organ — odrębna podstawa prawna",
                    "foundation" to "Zespół medyczny fundacji",
                    "medical_opinion" to "Opinia / zaświadczenie medyczne",
                    "self_declaration" to "Własne oświadczenie"
                )
                options.forEach { (value, label) ->
                    val selected = (fields["disabilityAuthorityType"] ?: "powiat") == value
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
                            .clickable { fields["disabilityAuthorityType"] = value }
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(label, modifier = Modifier.padding(start = 9.dp), color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                DemoDataField("disabilityAuthorityName", "Nazwa organu / podmiotu / wystawcy", fields)
                DemoDataField("disabilityIssuerName", "Imię, nazwisko lub nazwa wystawcy", fields)
                DemoDataField("disabilityLegalBasis", "Podstawa prawna / cel wydania", fields)
                DemoDataField("disabilityFoundationStatute", "Podstawa statutowa / uchwała fundacji", fields)
                }
                CollapsibleGraphicSettingsSection("Dane osoby i dokumentu") {
                DemoDataField("disabilityPersonName", "Osoba, której dotyczy orzeczenie", fields)
                DemoDataField("disabilityBirthDate", "Data urodzenia", fields, "DD-MM-RRRR")
                DemoDataField("disabilityPeselOrId", "PESEL / identyfikator", fields)
                DemoDataField("disabilityDecisionNumber", "Numer orzeczenia / rozstrzygnięcia", fields)
                DemoDataField("disabilityDecisionDate", "Data wydania", fields, "DD-MM-RRRR")
                DemoDataField("disabilityDecisionPlace", "Miejsce wydania", fields)
                }
                CollapsibleGraphicSettingsSection("Ustalony stopień i okres") {
                DemoDataField("disabilityCategory", "Kategoria", fields)
                DemoDataField("disabilityDegree", "Stopień niepełnosprawności", fields, "znaczny / umiarkowany / lekki")
                DemoDataField("disabilityCauseCodes", "Symbole / przyczyny", fields)
                DemoDataField("disabilityValidity", "Okres, na jaki ustalono status", fields, "na stałe / do DD-MM-RRRR")
                DemoDataField("disabilityFromDate", "Data ustalenia niepełnosprawności", fields, "DD-MM-RRRR")
                }
                CollapsibleGraphicSettingsSection("Wskazania i potrzeby wsparcia") {
                DemoDataField("disabilityEmployment", "Zatrudnienie", fields)
                DemoDataField("disabilityTraining", "Szkolenie", fields)
                DemoDataField("disabilityTherapy", "Terapia / rehabilitacja", fields)
                DemoDataField("disabilityAssistiveDevices", "Sprzęt i środki pomocnicze", fields)
                DemoDataField("disabilityCare", "Opieka / pomoc innej osoby", fields)
                DemoDataField("disabilityMobility", "Wsparcie środowiskowe", fields)
                DemoDataField("disabilityParking", "Karta parkingowa — wskazania", fields)
                }
                CollapsibleGraphicSettingsSection("Metodologia i ocena funkcjonalna (opcjonalnie)") {
                DemoDataField("disabilityAssessmentMethod", "Metoda oceny (np. ICF)", fields)
                DemoDataField("disabilityWhodasScore", "WHODAS 2.0 — wynik / data oceny", fields)
                DemoDataField("disabilityMedicalQualification", "Zawód / kwalifikacje osoby wystawiającej", fields)
                DemoDataField("disabilityAppealInfo", "Tryb odwołania / weryfikacji", fields)
                }
                androidx.compose.material3.Button(
                    onClick = {
                        runCatching { DemoIdentityStore.save(context, fields.toMap()) }
                            .onSuccess { saveMessage = "Zapisano i zabezpieczono dane." }
                            .onFailure { saveMessage = "Błąd zapisu: ${it.localizedMessage ?: "nieznany błąd"}" }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Zapisz dane") }
                if (saveMessage.isNotBlank()) Text(saveMessage, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    }
}

@Composable
private fun CertificatesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val fields = remember {
        mutableStateMapOf<String, String>().apply { putAll(DemoIdentityStore.load(context)) }
    }
    val hasDisabilityData = listOf("disabilityPersonName", "disabilityDecisionNumber", "disabilityDecisionDate",
        "disabilityDegree", "disabilityAuthorityName").any { !fields[it].isNullOrBlank() }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("‹  Powrót", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 6.dp))
        Text("Zaświadczenia", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text("Zapisane dane dokumentów i zaświadczeń", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (hasDisabilityData) {
            Text("Orzeczenie / zaświadczenie o niepełnosprawności", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            DisabilityDecisionPreview(fields)
            listOf(
                "Organ / wystawca" to "disabilityAuthorityName",
                "Numer dokumentu" to "disabilityDecisionNumber",
                "Data wydania" to "disabilityDecisionDate",
                "Stopień" to "disabilityDegree",
                "Okres obowiązywania" to "disabilityValidity",
                "Podstawa prawna / regulacyjna" to "disabilityLegalBasis"
            ).forEach { (label, key) ->
                val value = fields[key].orEmpty()
                if (value.isNotBlank()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.width(190.dp))
                    }
                }
            }
        } else {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                    Text("Brak zapisanych danych", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Text("Dodaj dane o niepełnosprawności w Ustawieniach. Po zapisaniu pojawią się tutaj.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
     }
}

@Composable
private fun DocumentsWalletScreen(
    onBack: () -> Unit,
    onAddDocuments: () -> Unit,
    documentPlacements: Map<String, String>,
    documentCardStyle: String,
    defaultDocumentIcon: String,
    documentIconOverrides: Map<String, String>,
    onOpenDetails: (String) -> Unit,
    onOpenService: (String) -> Unit
) {
    val context = LocalContext.current
    data class CatalogDocument(
        val id: String,
        val title: String,
        val subtitle: String,
        val categories: List<String>,
        val detailsIndex: String? = null,
        val service: String? = null,
        val icon: ImageVector = Icons.Filled.Description
    )

    val catalogGroupOrder = documentVisibilityGroupOrder + "Inne dokumenty"
    val documents = documentDisplayOptions.distinctBy { it.first }.map { (id, title, _) ->
        val group = documentVisibilityGroup(id)
        val service = when {
            id == "financial_service" -> "Służba finansowa"
            id == "bank_accounts" || id == "rod_bank_accounts" || id == "entity_bank_accounts" -> "Konta bankowe"
            id == "imported" -> "Dokumenty własne — pliki"
            id == "signed_pdf" -> "Dokumenty PDF i podpisy elektroniczne"
            id == "receipts" -> "Rachunki"
            id == "branding" -> "Zasoby identyfikacji dokumentów"
            id == "children" -> "Dane dzieci"
            id == "vaccines" -> "eKarta Szczepień"
            id == "church" || id.startsWith("church_") || id == "organization_church" -> "Dokumenty Kościelne"
            id == "professional" || id.startsWith("professional_") -> "Dokumenty kwalifikacji zawodowych"
            id == "business" || id == "entity" || id.startsWith("organization_") || id.startsWith("entity_") -> "Dokumenty rejestru podmiotów"
            id == "civil" || id == "official" || id in setOf("birth_extract", "marriage_extract", "death_extract") -> "Formularze dokumentów"
            else -> "Pozostałe dokumenty"
        }
        val icon = when (group) {
            "Służba kościelna" -> Icons.Filled.AccountBalance
            "Służba rodowa" -> Icons.Filled.Fingerprint
            "Służba gospodarcza" -> Icons.Filled.Business
            "służba budownictwu" -> Icons.Filled.Business
            "Służba zawodowa" -> Icons.Filled.Badge
            "Służba zdrowotna" -> Icons.Filled.HealthAndSafety
            "Zasoby i dokumenty własne" -> Icons.Filled.Description
            "Służba cywilna" -> Icons.Filled.Description
            "Służba zbrojna" -> Icons.Filled.Shield
            "Służba finansowa" -> Icons.Filled.Payments
            "Służba państwowa" -> Icons.Filled.Public
            else -> Icons.Filled.CreditCard
        }
        CatalogDocument(
            id = id,
            title = title,
            subtitle = "Dane dokumentu i ewidencja: $title",
            categories = listOf(group),
            service = service,
            icon = icon
        )
    }
    val allDocuments = documents
    val visibleDocuments = allDocuments.filter { !it.id.startsWith("vat_") && documentPlacements[it.id] != "hidden" }
    val categories = catalogGroupOrder

    fun openDocument(document: CatalogDocument) {
        onOpenDetails(document.id)
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("‹  Pulpit", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 5.dp))
        Text("Dokumenty", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Wybierz dokument. Grupy porządkują katalog, a każda pozycja otwiera bezpośrednio formularz edycji. Podgląd i edycja graficzna są dostępne w formularzu.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall
        )
        VatDocumentGroupTile(documentPlacements, onOpenDetails)
        categories.forEach { category ->
            val entries = if (category == "Inne dokumenty") {
                visibleDocuments.filter { documentPlacements[it.id] == "other" }
            } else {
                visibleDocuments.filter { documentPlacements[it.id] == "dashboard" && category in it.categories }
            }
            if (entries.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (category == "Służba zbrojna") {
                        Image(painterResource(R.drawable.tile_ic_armed_service_outline),
                            contentDescription = null, modifier = Modifier.size(34.dp))
                    }
                    Text(category, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 5.dp))
                }
                if (documentCardStyle == "list") {
                    entries.forEach { document ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { openDocument(document) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp, if (documentPlacements[document.id] == "dashboard") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Box(Modifier.fillMaxWidth()) {
                                DocumentTileArtwork(document.id, Modifier.matchParentSize())
                                Row(
                                    Modifier.fillMaxWidth().padding(13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                                ) {
                                    Image(
                                        painter = painterResource(documentTileIconResource(context, document.id, resolveDocumentIconResource(context, document.id, defaultDocumentIcon, documentIconOverrides))),
                                        contentDescription = document.title,
                                        modifier = Modifier.size(30.dp),
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White)
                                    )
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(document.title, color = Color.White, fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium)
                                        Text(document.subtitle, color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("Edytuj  ›", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                } else {
                    val columns = if (documentCardStyle == "small") 3 else 2
                    entries.chunked(columns).forEach { rowDocuments ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowDocuments.forEach { document ->
                                Card(
                                    modifier = Modifier.weight(1f)
                                        .height(if (documentCardStyle == "small") 112.dp else 148.dp)
                                        .clickable { openDocument(document) },
                                    shape = RoundedCornerShape(13.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp, if (documentPlacements[document.id] == "dashboard") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Box(Modifier.fillMaxSize()) {
                                        DocumentTileArtwork(document.id, Modifier.fillMaxSize())
                                        Text(
                                            document.title,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            style = if (documentCardStyle == "small") MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.align(Alignment.TopStart)
                                                .fillMaxWidth(0.78f).padding(10.dp)
                                        )
                                        if (documentCardStyle == "large") {
                                            Text(
                                                document.subtitle,
                                                color = Color.White.copy(alpha = 0.84f),
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                                            )
                                        }
                                        Image(
                                            painter = painterResource(documentTileIconResource(context, document.id, resolveDocumentIconResource(context, document.id, defaultDocumentIcon, documentIconOverrides))),
                                            contentDescription = "Ikona wektorowa: " + document.title,
                                            modifier = Modifier.align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(if (documentCardStyle == "small") 22.dp else 26.dp),
                                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White)
                                        )
                                    }
                                }
                            }
                            repeat(columns - rowDocuments.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onAddDocuments, modifier = Modifier.fillMaxWidth()) {
            Icon(painter = painterResource(R.drawable.lib_ic_plus), contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Dodaj dokument")
        }
    }
}


@Composable
private fun VatDocumentGroupTile(
    placements: Map<String, String>,
    onOpen: (String) -> Unit
) {
    val entries = documentDisplayOptions.distinctBy { it.first }
        .filter { it.first.startsWith("vat_") && placements[it.first] != "hidden" }
    if (entries.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().testTag("vat-document-group"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth().height(96.dp).clickable { expanded = !expanded }) {
                DocumentTileArtwork(entries.first().first, Modifier.fillMaxSize())
                Row(
                    Modifier.fillMaxSize().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Text("Służba VAT", modifier = Modifier.weight(1f), color = Color.White,
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(if (expanded) "−" else "+", color = Color.White)
                }
            }
            if (expanded) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entries.forEach { (id, title, _) ->
                        OutlinedButton(onClick = { onOpen(id) }, modifier = Modifier.fillMaxWidth().testTag("vat-group-$id")) {
                            Text(title)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardIdentityPlacementCard(documentCardStyle: String, onOpen: () -> Unit) {
        if (documentCardStyle == "small") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IdentityDashboardCard(
                    onOpen = onOpen,
                    tileStyle = documentCardStyle,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
            }
        } else {
            IdentityDashboardCard(
                onOpen = onOpen,
                tileStyle = documentCardStyle
            )
        }

}

@Composable
private fun DashboardDocumentGrid(
    documents: List<Triple<String, String, Int>>,
    tileStyle: String,
    onOpen: (String) -> Unit
) {
    val context = LocalContext.current
    val motionEnabled = LocalApplicationAppearance.current.documentTileMotionEnabled
    val columns = when (tileStyle) {
        "small" -> 3
        "list" -> 1
        else -> 2
    }
    val preferences = remember(context) {
        context.getSharedPreferences("dashboard_document_preferences", Context.MODE_PRIVATE)
    }
    val orderedDocuments = remember(documents) {
        val savedOrder = preferences.getString("document_order", "").orEmpty()
            .split("|").filter { it.isNotBlank() }
        val byId = documents.associateBy { it.first }
        val restored = savedOrder.mapNotNull { byId[it] }
        mutableStateListOf<Triple<String, String, Int>>().apply {
            addAll(restored + documents.filterNot { item -> restored.any { it.first == item.first } })
        }
    }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var splitIndex by remember { mutableIntStateOf(0) }
    var splitTargetId by remember { mutableStateOf<String?>(null) }
    var splitAfterTarget by remember { mutableStateOf(true) }
    var dragTouchX by remember { mutableFloatStateOf(0f) }
    var dragTouchY by remember { mutableFloatStateOf(0f) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dropTargetId by remember { mutableStateOf<String?>(null) }
    var previewOrder by remember { mutableStateOf<List<String>>(emptyList()) }
    var gridOrigin by remember { mutableStateOf(Offset.Zero) }
    var splitOrigin by remember { mutableStateOf(Offset.Zero) }
    var splitSize by remember { mutableStateOf(IntSize.Zero) }
    var splitPreview by remember { mutableStateOf<Triple<String, String, Int>?>(null) }
    val availableDocumentIds = remember(documents) { documents.map { it.first }.toSet() }
    val stacks = remember(preferences, availableDocumentIds) {
        mutableStateMapOf<String, List<String>>().apply {
            putAll(DocumentTileStackState.decode(
                preferences.getString("document_stacks", "").orEmpty(),
                availableDocumentIds
            ))
        }
    }
    // Tylko elementy podrzędne są ukryte. Pierwszy identyfikator pozostaje
    // widocznym reprezentantem stosu, dzięki czemu stos można zawsze otworzyć i rozdzielić.
    val stackChildIds = DocumentTileStackState.childIds(stacks.toMap())
    val visibleDocuments = orderedDocuments.filter { it.first !in stackChildIds }

    fun persistStacks() {
        val merged = DocumentTileStackState.mergeSection(
            preferences.getString("document_stacks", "").orEmpty(),
            availableDocumentIds,
            stacks.toMap()
        )
        preferences.edit().putString("document_stacks", merged).apply()
    }

    fun persistOrder() {
        val previous = preferences.getString("document_order", "").orEmpty()
            .split("|").filter { it.isNotBlank() }
        val currentIds = orderedDocuments.map { it.first }
        val merged = currentIds + previous.filterNot { it in currentIds }
        preferences.edit().putString("document_order", merged.joinToString("|")).apply()
    }

    fun persistVisibleOrder(ids: List<String>) {
        val byId = orderedDocuments.associateBy { it.first }
        val placedIds = mutableSetOf<String>()
        val reordered = buildList {
            ids.forEach { root ->
                val group = stacks[root].orEmpty().ifEmpty { listOf(root) }
                group.forEach { member ->
                    byId[member]?.let { if (placedIds.add(member)) add(it) }
                }
            }
            orderedDocuments.filterNot { it.first in placedIds }.forEach(::add)
        }
        orderedDocuments.clear()
        orderedDocuments.addAll(reordered)
        persistOrder()
    }

    fun resetDrag() {
        draggedId = null
        dragStartIndex = -1
        splitIndex = 0
        splitPreview = null
        splitTargetId = null
        splitAfterTarget = true
        dropTargetId = null
        previewOrder = emptyList()
        dragOffsetX = 0f
        dragOffsetY = 0f
    }

    val baseTileHeight = when (tileStyle) { "list" -> 68.dp; "small" -> 92.dp; else -> 116.dp }
    val memberStripHeight = 44.dp
    val preferredStackStepX = when (tileStyle) { "small" -> 6.dp; "list" -> 10.dp; else -> 8.dp }

    // Jeden nasłuch czujnika na całą siatkę, zamiast osobnego listenera dla każdego kafelka.
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val rotationSensor = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }
    var sensorPitch by remember { mutableFloatStateOf(0f) }
    var sensorRoll by remember { mutableFloatStateOf(0f) }
    DisposableEffect(motionEnabled, rotationSensor, sensorManager) {
        if (motionEnabled && rotationSensor != null) {
            val rotationMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.sensor.type != rotationSensor.type) return
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    val targetPitch = orientation[1].coerceIn(-0.20f, 0.20f)
                    val targetRoll = orientation[2].coerceIn(-0.20f, 0.20f)
                    sensorPitch += (targetPitch - sensorPitch) * 0.18f
                    sensorRoll += (targetRoll - sensorRoll) * 0.18f
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sensorManager.unregisterListener(listener) }
        } else {
            sensorPitch = 0f
            sensorRoll = 0f
            onDispose { }
        }
    }
    val targetRotationX = if (motionEnabled) (-sensorPitch * 8.5f).coerceIn(-1.7f, 1.7f) else 0f
    val targetRotationY = if (motionEnabled) (sensorRoll * 8.5f).coerceIn(-1.7f, 1.7f) else 0f
    val animatedRotationX by animateFloatAsState(targetRotationX, tween(180), label = "document-tile-pitch")
    val animatedRotationY by animateFloatAsState(targetRotationY, tween(180), label = "document-tile-roll")
    val rows = visibleDocuments.chunked(columns)
    Box(Modifier.fillMaxWidth().onGloballyPositioned { gridOrigin = it.positionInRoot() }) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (id, title, iconRes) ->
                    val currentIndex = visibleDocuments.indexOfFirst { it.first == id }
                    val stackMembers = stacks[id].orEmpty().mapNotNull { memberId -> orderedDocuments.firstOrNull { it.first == memberId } }
                    val isStack = stackMembers.size >= 2
                    val isDragged = draggedId == id
                    val isSplitting = isDragged && splitIndex > 0
                    val previewTargetIndex = previewOrder.indexOf(id).takeIf { it >= 0 } ?: currentIndex
                    val previewProgress by animateFloatAsState(
                        targetValue = if (previewOrder.isNotEmpty() && !isDragged && previewTargetIndex != currentIndex) 1f else 0f,
                        animationSpec = tween(durationMillis = 520),
                        label = "document-tile-live-reorder"
                    )
                    val previewColumnDelta = (previewTargetIndex % columns - currentIndex % columns).toFloat()
                    val previewRowDelta = (previewTargetIndex / columns - currentIndex / columns).toFloat()
                    var tileOrigin by remember(id) { mutableStateOf(Offset.Zero) }
                    val interactionSource = remember(id) { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (dropTargetId == id) 1.075f else if (motionEnabled && pressed) 0.975f else if (isDragged) 1.035f else 1f,
                        animationSpec = tween(durationMillis = 115),
                        label = "document-tile-press-scale"
                    )
                    val elevation by animateDpAsState(
                        targetValue = if (isDragged) 10.dp else if (motionEnabled && !pressed) 3.dp else 1.dp,
                        animationSpec = tween(durationMillis = 140),
                        label = "document-tile-elevation"
                    )
                    Card(
                        modifier = Modifier.weight(1f)
                            .height(baseTileHeight + memberStripHeight * (if (isStack) stackMembers.size - 1 else 0))
                            .onGloballyPositioned { tileOrigin = it.positionInRoot() }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                rotationX = if (motionEnabled) animatedRotationX else 0f
                                rotationY = if (motionEnabled) animatedRotationY else 0f
                                cameraDistance = 28f * density
                                shadowElevation = if (!isStack && (motionEnabled || isDragged)) elevation.toPx() else 0f
                                val cellWidth = size.width + 8.dp.toPx()
                                val cellHeight = size.height + 8.dp.toPx()
                                translationX = if (isDragged && !isSplitting) dragOffsetX else previewColumnDelta * cellWidth * previewProgress
                                translationY = if (isDragged && !isSplitting) dragOffsetY else previewRowDelta * cellHeight * previewProgress
                                alpha = if (isDragged && !isSplitting) 0.92f else 1f
                            }
                            .pointerInput(id, columns, tileStyle, stackMembers.map { it.first }, visibleDocuments.map { it.first }) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { touch ->
                                        resetDrag()
                                        val geometry = if (isStack) DocumentTileStackState.staggeredGeometry(
                                            size.width.toFloat(), size.height.toFloat(), memberStripHeight.toPx(),
                                            preferredStackStepX.toPx(), stackMembers.size
                                        ) else null
                                        val selected = if (isStack) geometry?.memberAt(touch.x, touch.y) else 0
                                        if (selected != null) {
                                            draggedId = id
                                            dragStartIndex = visibleDocuments.indexOfFirst { it.first == id }
                                            splitIndex = selected
                                            dragTouchX = touch.x
                                            dragTouchY = touch.y
                                            if (selected > 0 && geometry != null) {
                                                splitOrigin = tileOrigin - gridOrigin + Offset(geometry.left(selected), geometry.top(selected))
                                                splitSize = IntSize(geometry.cardWidth.roundToInt(), geometry.cardHeight.roundToInt())
                                                splitPreview = stackMembers[selected]
                                            }
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (draggedId == id && dragStartIndex >= 0) {
                                            dragOffsetX += dragAmount.x
                                            dragOffsetY += dragAmount.y
                                            val heights = visibleDocuments.map { item ->
                                                baseTileHeight.toPx() + memberStripHeight.toPx() *
                                                    (stacks[item.first]?.size?.minus(1) ?: 0)
                                            }
                                            val hit = DocumentTileStackState.hitVariableGrid(
                                                startIndex = dragStartIndex,
                                                deltaX = dragOffsetX,
                                                deltaY = dragOffsetY,
                                                columns = columns,
                                                tileWidth = size.width.toFloat(),
                                                tileHeights = heights,
                                                gap = 8.dp.toPx(),
                                                sourceCenterX = if (splitIndex > 0) dragTouchX else size.width / 2f,
                                                sourceCenterY = if (splitIndex > 0) dragTouchY else size.height / 2f
                                            )
                                            val target = hit?.index?.let(visibleDocuments::getOrNull)?.first
                                                ?.takeIf { it != id }
                                            if (splitIndex > 0) {
                                                // A split never silently merges the foreground with a third stack.
                                                splitTargetId = target
                                                splitAfterTarget = hit == null || if (columns == 1)
                                                    hit.centerFractionY >= 0f else hit.centerFractionX >= 0f
                                                dropTargetId = null
                                                previewOrder = emptyList()
                                            } else {
                                                val mergeZone = !isStack && hit != null &&
                                                    abs(hit.centerFractionX) < 0.38f && abs(hit.centerFractionY) < 0.38f
                                                dropTargetId = target?.takeIf { mergeZone }
                                                previewOrder = if (target != null && !mergeZone && hit != null)
                                                    DocumentTileStackState.previewMove(visibleDocuments.map { it.first }, id, hit.index)
                                                else emptyList()
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (draggedId == id && splitIndex in 1 until stackMembers.size) {
                                            // A completed long press splits at the selected strip even
                                            // without additional movement; a cancelled gesture does not.
                                            val foregroundRoot = stackMembers[splitIndex].first
                                            val nextStacks = DocumentTileStackState.splitAt(stacks.toMap(), id, splitIndex)
                                            val nextOrder = DocumentTileStackState.orderAfterSplit(
                                                visibleDocuments.map { it.first }, id, foregroundRoot,
                                                splitTargetId, splitAfterTarget
                                            )
                                            stacks.clear()
                                            stacks.putAll(nextStacks)
                                            persistStacks()
                                            persistVisibleOrder(nextOrder)
                                        } else if (draggedId == id) {
                                            val targetId = dropTargetId
                                            if (targetId != null && targetId != id) {
                                                val merged = DocumentTileStackState.merge(stacks.toMap(), id, targetId)
                                                stacks.clear()
                                                stacks.putAll(merged)
                                                persistStacks()
                                            } else if (previewOrder.isNotEmpty()) {
                                                persistVisibleOrder(previewOrder)
                                            }
                                        }
                                        resetDrag()
                                    },
                                    onDragCancel = { resetDrag() }
                                )
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                if (draggedId == null) {
                                    if (!isStack) onOpen(id)
                                }
                            }
                            .testTag("dashboard-document-$id"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isStack) Color.Transparent else MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isStack) 0.dp else elevation),
                        border = if (isStack) null else androidx.compose.foundation.BorderStroke(
                            if (dropTargetId == id) 2.dp else 1.dp,
                            if (dropTargetId == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        if (isStack) {
                            BoxWithConstraints(Modifier.fillMaxSize()) {
                                val density = LocalDensity.current
                                val geometry = with(density) {
                                    DocumentTileStackState.staggeredGeometry(
                                        constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(),
                                        memberStripHeight.toPx(), preferredStackStepX.toPx(), stackMembers.size
                                    )
                                } ?: return@BoxWithConstraints
                                val memberWidth = with(density) { geometry.cardWidth.toDp() }
                                val memberHeight = with(density) { geometry.cardHeight.toDp() }
                                stackMembers.forEachIndexed { index, (memberId, memberTitle, memberIcon) ->
                                    val x = with(density) { geometry.left(index).toDp() }
                                    val y = with(density) { geometry.top(index).toDp() }
                                    Box(Modifier.align(Alignment.TopStart)
                                        .absoluteOffset(x = x, y = y)
                                        .width(memberWidth).height(memberHeight)
                                        .graphicsLayer {
                                            if (isSplitting && index >= splitIndex) {
                                                alpha = 0.15f
                                            }
                                        }
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                        .clickable { onOpen(memberId) }
                                        .testTag("stack-card-$memberId")) {
                                        DocumentTileArtwork(memberId, Modifier.fillMaxSize())
                                        Row(Modifier.fillMaxWidth().height(memberStripHeight).padding(horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Text(memberTitle, color = Color.White, maxLines = 2,
                                                style = if (tileStyle == "small") MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Image(painter = painterResource(documentTileIconResource(context, memberId, memberIcon)),
                                                contentDescription = null, modifier = Modifier.size(18.dp),
                                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White))
                                        }
                                    }
                                }
                            }
                        } else if (tileStyle == "list") {
                            Box(Modifier.fillMaxSize()) {
                                if (isStack) {
                                    val layers = stackMembers.map { it.first }.filterNot { it == id }.take(3)
                                    layers.reversed().forEachIndexed { index, member ->
                                        val inset = (layers.size - index) * 5
                                        Box(Modifier.fillMaxSize().padding(start = inset.dp, top = inset.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(10.dp))) {
                                            DocumentTileArtwork(member, Modifier.fillMaxSize())
                                        }
                                    }
                                    DocumentTileArtwork(id, Modifier.fillMaxSize()
                                        .padding(end = (layers.size * 5).dp, bottom = (layers.size * 5).dp)
                                        .clip(RoundedCornerShape(10.dp)))
                                } else {
                                    DocumentTileArtwork(id, Modifier.fillMaxSize())
                                }
                                if (motionEnabled) {
                                    Box(Modifier.fillMaxSize().background(
                                        Brush.radialGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.13f), Color.Transparent),
                                            center = Offset(180f + animatedRotationY * 75f, 90f - animatedRotationX * 45f),
                                            radius = 360f
                                        )
                                    ))
                                }
                                Row(Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(title, color = Color.White,
                                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp))
                                    Image(
                                        painter = painterResource(documentTileIconResource(context, id, iconRes)),
                                        contentDescription = "Ikona wektorowa: " + title,
                                        modifier = Modifier.size(22.dp),
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White)
                                    )
                                }
                                if (isStack) {
                                    Text("▤ ${stackMembers.size}", Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 3.dp),
                                        color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        } else {
                            Box(Modifier.fillMaxSize()) {
                                if (isStack) {
                                    val layers = stackMembers.map { it.first }.filterNot { it == id }.take(3)
                                    layers.reversed().forEachIndexed { index, member ->
                                        val inset = (layers.size - index) * 5
                                        Box(Modifier.fillMaxSize().padding(start = inset.dp, top = inset.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(10.dp))) {
                                            DocumentTileArtwork(member, Modifier.fillMaxSize())
                                        }
                                    }
                                    DocumentTileArtwork(id, Modifier.fillMaxSize()
                                        .padding(end = (layers.size * 5).dp, bottom = (layers.size * 5).dp)
                                        .clip(RoundedCornerShape(10.dp)))
                                } else {
                                    DocumentTileArtwork(id, Modifier.fillMaxSize())
                                }
                                if (motionEnabled) {
                                    Box(Modifier.fillMaxSize().background(
                                        Brush.radialGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.13f), Color.Transparent),
                                            center = Offset(180f + animatedRotationY * 75f, 90f - animatedRotationX * 45f),
                                            radius = 360f
                                        )
                                    ))
                                }
                                Text(title, color = Color.White,
                                    style = if (tileStyle == "small") MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.TopStart).fillMaxWidth(0.78f).padding(10.dp))
                                Image(
                                    painter = painterResource(documentTileIconResource(context, id, iconRes)),
                                    contentDescription = "Ikona wektorowa: " + title,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                                        .size(if (tileStyle == "small") 20.dp else 24.dp),
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White)
                                )
                                if (isStack) {
                                    Text("▤ ${stackMembers.size}", Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 3.dp),
                                        color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    splitPreview?.let { (memberId, memberTitle, memberIcon) ->
        val density = LocalDensity.current
        Box(Modifier.zIndex(10f)
            .absoluteOffset { IntOffset((splitOrigin.x + dragOffsetX).roundToInt(), (splitOrigin.y + dragOffsetY).roundToInt()) }
            .width(with(density) { splitSize.width.toDp() })
            .height(with(density) { splitSize.height.toDp() })
            .clip(RoundedCornerShape(12.dp))
            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
            .testTag("dashboard-split-drag-preview")) {
            DocumentTileArtwork(memberId, Modifier.fillMaxSize())
            Text(memberTitle, color = Color.White, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.TopStart).fillMaxWidth(0.78f).padding(10.dp))
            Image(painter = painterResource(documentTileIconResource(context, memberId, memberIcon)),
                contentDescription = null, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White))
        }
    }
    }

}
private fun documentTileIconResource(context: Context, documentKey: String, fallback: Int): Int {
    val selected = context.getSharedPreferences("legitimacy_preview_preferences", Context.MODE_PRIVATE)
        .getString("${documentKey}_tile_icon", "").orEmpty()
    if (selected.isNotBlank()) context.resources.getIdentifier(selected, "drawable", context.packageName)
        .takeIf { it != 0 }?.let { return it }
    return when (documentKey) {
    "training", "student" -> R.drawable.tile_ic_student_outline
    "disability", "disability_card" -> R.drawable.tile_ic_disability_outline
    "church", "church_bishop", "church_archbishop", "church_cardinal", "church_abbot",
    "church_minister", "church_missionary", "organization_church" -> R.drawable.tile_ic_church_outline
    "civil", "birth_extract", "marriage_extract", "death_extract" -> R.drawable.tile_ic_civil_outline
    "business", "entity", "official", "organization_foundation", "organization_company",
    "organization_association" -> R.drawable.tile_ic_business_outline
    in armedServiceDocumentIds -> R.drawable.tile_ic_armed_service_outline
    // Każdy typ dokumentu otrzymuje wektorową ikonę, także gdy nie ma
    // dedykowanego piktogramu dla konkretnej kategorii.
    else -> fallback
    }
}

private fun documentTileWatermarkResource(documentKey: String): Int = when {
    // Sakralne i misyjne dokumenty Kościoła oraz wspólnot.
    documentKey.startsWith("church_") || documentKey in setOf("church", "organization_church") ->
        R.drawable.tile_watermark_sacred

    // Tożsamość, profil i dokumenty identyfikacyjne.
    documentKey in setOf("identity", "identity_card", "profile", "parliament") ->
        R.drawable.tile_watermark_identity

    // Paszporty, podróże, dokumenty zagraniczne i komunikacyjne.
    documentKey in setOf("passport", "mission_travel") ->
        R.drawable.tile_watermark_travel
    documentKey in setOf("vehicle_registration", "insurance_vehicle") ->
        R.drawable.tile_watermark_transport

    // Finanse, rachunki i ubezpieczenia.
    documentKey in setOf("bank_accounts", "insurance_business", "insurance_private") ||
        (documentKey.startsWith("insurance_") && documentKey != "insurance_professional") ->
        R.drawable.tile_watermark_finance

    // Dokumenty elektroniczne, importowane i karty handlowe.
    documentKey in setOf("signed_pdf", "imported", "branding", "loyalty", "loyalty_cards") ->
        R.drawable.tile_watermark_digital

    // Kwalifikacje, zawody, uprawnienia i dokumenty służbowe.
    documentKey in setOf("student", "training", "eu_education") ->
        R.drawable.tile_watermark_education

    // Zdrowie, opieka, szczepienia i orzeczenia, także kwalifikacje medyczne.
    documentKey in setOf("disability", "vaccines", "ehic", "blood_donor", "disability_card",
        "professional_medical", "professional_therapeutic") || documentKey.startsWith("medical_") ->
        R.drawable.tile_watermark_medical

    // Kwalifikacje zawodowe i dokumenty uprawnień.
    documentKey.startsWith("professional_") || documentKey in setOf("professional", "insurance_professional") ->
        R.drawable.tile_watermark_professional

    // Rodzina, Ród i akty stanu cywilnego.
    documentKey.startsWith("rod_") || documentKey in setOf(
        "family", "children", "birth_extract", "marriage_extract", "death_extract",
        "large_family"
    ) ->
        R.drawable.tile_watermark_family

    // Rejestry, podmioty prawne, fundacje, stowarzyszenia i dokumenty urzędowe.
    documentKey.startsWith("organization_") || documentKey.startsWith("entity_") ||
        documentKey in setOf(
            "civil", "official", "registry", "business", "entity",
            "organization_foundation", "organization_company",
            "organization_association", "parliament", "criminal_record"
        ) ->
        R.drawable.tile_watermark_civic

    // Każdy pozostały typ ma czytelny, neutralny znak zabezpieczający.
    else -> R.drawable.tile_watermark_security
}

@Composable
internal fun DocumentTileArtwork(documentKey: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tilePreferences = context.getSharedPreferences("legitimacy_preview_preferences", Context.MODE_PRIVATE)
    val tileBackgroundAssetId = tilePreferences.getString("${documentKey}_tile_background", "").orEmpty()
    val tileVectorBackgroundAssetId = tilePreferences.getString("${documentKey}_tile_vector_background", null)
        ?.takeIf { it.isNotBlank() }
        ?: tilePreferences.getString(
            "credential_template_global_tile_vector_background",
            tilePreferences.getString("global_document_tile_vector_background", "")
        ).orEmpty()
    val tileVectorBackgroundBitmap = remember(documentKey, tileVectorBackgroundAssetId) { tileVectorBackgroundAssetId.takeIf { it.isNotBlank() }?.let { DocumentBrandStore.preview(context, it) } }
    val tileBackgroundBitmap = remember(documentKey, tileBackgroundAssetId) {
        when {
            tileBackgroundAssetId.isBlank() -> null
            tileBackgroundAssetId.startsWith("builtin:") -> {
                val resourceName = tileBackgroundAssetId.removePrefix("builtin:")
                val resourceId = context.resources.getIdentifier(resourceName, "drawable", context.packageName)
                resourceId.takeIf { it != 0 }?.let { BitmapFactory.decodeResource(context.resources, it) }
            }
            else -> DocumentBrandStore.preview(context, tileBackgroundAssetId)
        }
    }
    val defaultPalette = when {
        documentKey.startsWith("church_") || documentKey in setOf("church", "organization_church") ->
            listOf(Color(0xFF4A145F), Color(0xFF762B83), Color(0xFFB27BB5))
        documentKey.startsWith("rod_") || documentKey in setOf(
            "family", "children", "birth_extract", "marriage_extract", "death_extract",
            "large_family"
        ) -> listOf(Color(0xFF9B315D), Color(0xFFD45B83), Color(0xFFF0A0B4))
        documentKey in setOf("disability", "disability_card", "vaccines", "ehic", "blood_donor",
            "professional_medical", "professional_therapeutic") || documentKey.startsWith("medical_") -> listOf(Color(0xFF064B35), Color(0xFF167A50), Color(0xFF71A878))
        documentKey in setOf("student", "training", "eu_education") ||
            documentKey.startsWith("professional_education") -> listOf(Color(0xFF25205F), Color(0xFF4D4696), Color(0xFF9994D0))
        documentKey in setOf("bank_accounts", "insurance_business", "insurance_vehicle", "insurance_professional", "insurance_private") ||
            documentKey.startsWith("insurance_") || documentKey.startsWith("entity_") ->
            listOf(Color(0xFF003F87), Color(0xFF1769AA), Color(0xFF5AA6D1))
        documentKey in setOf("vehicle_registration", "mission_travel", "passport") ->
            listOf(Color(0xFF176B83), Color(0xFF3C9FB0), Color(0xFF9AD5D4))
        documentKey in setOf("signed_pdf", "imported", "branding", "loyalty", "loyalty_cards") ->
            listOf(Color(0xFF171717), Color(0xFF424242), Color(0xFF777777))
        documentKey.startsWith("professional_") || documentKey == "professional" ->
            listOf(Color(0xFF003F87), Color(0xFF1769AA), Color(0xFF5AA6D1))
        documentKey.startsWith("organization_") || documentKey in setOf("registry", "business", "entity") ->
            listOf(Color(0xFF064B35), Color(0xFF167A50), Color(0xFF71A878))
        documentKey in setOf("identity", "identity_card", "profile", "parliament") ->
            listOf(Color(0xFF003F87), Color(0xFF1769AA), Color(0xFF5AA6D1))
        documentKey in setOf("civil", "official", "criminal_record", "registry_extract") ->
            listOf(Color(0xFF790018), Color(0xFFB5122B), Color(0xFFE36A72))
        else -> listOf(Color(0xFF46515B), Color(0xFF89949E), Color(0xFFD5DCE2))
    }
    val selectedPaletteId = tilePreferences.getString("${documentKey}_tile_gradient_palette", "auto").orEmpty()
    val palette = tileGradientPaletteOptions.firstOrNull { it.id == selectedPaletteId && it.id != "auto" }
        ?.colors?.map { Color(android.graphics.Color.parseColor(it)) } ?: defaultPalette
    val motif = when {
        documentKey.startsWith("church_") || documentKey in setOf("church", "organization_church") -> 3
        documentKey.startsWith("rod_") || documentKey in setOf(
            "family", "children", "birth_extract", "marriage_extract", "death_extract", "large_family"
        ) -> 4
        documentKey in setOf("disability", "disability_card", "vaccines", "blood_donor", "ehic",
            "professional_medical", "professional_therapeutic") || documentKey.startsWith("medical_") -> 7
        documentKey in setOf("student", "training", "eu_education") ||
            documentKey.startsWith("professional_education") -> 6
        documentKey in setOf("passport", "mission_travel", "vehicle_registration") -> 5
        documentKey.startsWith("professional_") || documentKey == "professional" -> 6
        documentKey.startsWith("organization_") || documentKey.startsWith("entity_") ||
            documentKey in setOf("registry", "business", "entity", "parliament", "bank_accounts") -> 2
        documentKey in setOf("identity", "identity_card", "profile", "official", "criminal_record") -> 0
        else -> 1
    }
    val selectedMotif = tilePreferences.getString("${documentKey}_tile_vector_motif", "auto").orEmpty()
    val activeMotif = selectedMotif.toIntOrNull()?.takeIf { it in 0..7 } ?: motif
    Box(modifier.clip(RoundedCornerShape(13.dp))) {
    if (tileBackgroundBitmap != null) {
        Image(tileBackgroundBitmap.asImageBitmap(), contentDescription = "Indywidualne tło kafelka dokumentu",
            modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
    }
    if (tileVectorBackgroundBitmap != null) {
        Image(tileVectorBackgroundBitmap.asImageBitmap(), contentDescription = "Wektorowe tło kafelka dokumentu", modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop, alpha = 0.24f)
    }
    ComposeCanvas(Modifier.matchParentSize()) {
        drawRect(brush = Brush.linearGradient(
            colors = palette,
            start = Offset(0f, size.height),
            end = Offset(size.width, 0f)
        ), alpha = if (tileBackgroundBitmap != null || tileVectorBackgroundBitmap != null) 0.22f else 1f)
        val cx = size.width * 0.82f
        val cy = size.height * 0.28f
        val radius = maxOf(size.width, size.height) * 0.34f
        val watermark = Color.White.copy(alpha = 0.13f)
        val fine = Color.White.copy(alpha = 0.09f)
        drawCircle(watermark, radius, Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
        drawCircle(fine, radius * 0.76f, Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
        drawArc(watermark, -28f, 238f, false,
            topLeft = Offset(cx - radius * 0.88f, cy - radius * 0.88f),
            size = Size(radius * 1.76f, radius * 1.76f),
            style = Stroke(width = 3.dp.toPx())
        )
        val stroke = Stroke(width = maxOf(1.5.dp.toPx(), size.minDimension * 0.012f))
        when (activeMotif) {
            0 -> {
                drawLine(watermark, Offset(cx, cy - radius * 0.48f), Offset(cx, cy + radius * 0.48f), strokeWidth = stroke.width)
                drawLine(watermark, Offset(cx - radius * 0.42f, cy), Offset(cx + radius * 0.42f, cy), strokeWidth = stroke.width)
                drawCircle(watermark, radius * 0.24f, Offset(cx, cy), style = stroke)
            }
            1 -> {
                val left = cx - radius * 0.32f
                val top = cy - radius * 0.42f
                drawRoundRect(watermark, Offset(left, top), Size(radius * 0.64f, radius * 0.84f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius * 0.12f), style = stroke)
                drawLine(watermark, Offset(left + radius * 0.13f, cy - radius * 0.12f),
                    Offset(left + radius * 0.51f, cy - radius * 0.12f), strokeWidth = stroke.width)
                drawLine(watermark, Offset(left + radius * 0.13f, cy + radius * 0.10f),
                    Offset(left + radius * 0.45f, cy + radius * 0.10f), strokeWidth = stroke.width)
            }
            2 -> {
                drawLine(watermark, Offset(cx - radius * 0.46f, cy + radius * 0.34f),
                    Offset(cx + radius * 0.46f, cy + radius * 0.34f), strokeWidth = stroke.width)
                drawLine(watermark, Offset(cx - radius * 0.36f, cy + radius * 0.34f),
                    Offset(cx - radius * 0.36f, cy - radius * 0.20f), strokeWidth = stroke.width)
                drawLine(watermark, Offset(cx + radius * 0.36f, cy + radius * 0.34f),
                    Offset(cx + radius * 0.36f, cy - radius * 0.20f), strokeWidth = stroke.width)
                drawLine(watermark, Offset(cx - radius * 0.46f, cy - radius * 0.20f),
                    Offset(cx + radius * 0.46f, cy - radius * 0.20f), strokeWidth = stroke.width)
                drawLine(watermark, Offset(cx - radius * 0.50f, cy - radius * 0.20f),
                    Offset(cx, cy - radius * 0.48f), strokeWidth = stroke.width)
                drawLine(watermark, Offset(cx, cy - radius * 0.48f),
                    Offset(cx + radius * 0.50f, cy - radius * 0.20f), strokeWidth = stroke.width)
            }
            3 -> {
                drawLine(watermark, Offset(cx, cy - radius * 0.52f),
                    Offset(cx, cy + radius * 0.48f), strokeWidth = stroke.width * 1.25f)
                drawLine(watermark, Offset(cx - radius * 0.32f, cy - radius * 0.20f),
                    Offset(cx + radius * 0.32f, cy - radius * 0.20f), strokeWidth = stroke.width * 1.25f)
                drawArc(watermark, 205f, 130f, false,
                    topLeft = Offset(cx - radius * 0.44f, cy + radius * 0.05f),
                    size = Size(radius * 0.88f, radius * 0.70f), style = stroke)
            }
            4 -> {
                drawLine(watermark, Offset(cx, cy - radius * 0.36f),
                    Offset(cx, cy + radius * 0.43f), strokeWidth = stroke.width)
                drawLine(watermark, Offset(cx, cy - radius * 0.08f),
                    Offset(cx - radius * 0.34f, cy - radius * 0.34f), strokeWidth = stroke.width)
                drawLine(watermark, Offset(cx, cy - radius * 0.08f),
                    Offset(cx + radius * 0.34f, cy - radius * 0.34f), strokeWidth = stroke.width)
                drawCircle(watermark, radius * 0.13f, Offset(cx, cy - radius * 0.42f), style = stroke)
                drawCircle(watermark, radius * 0.12f, Offset(cx - radius * 0.38f, cy - radius * 0.38f), style = stroke)
                drawCircle(watermark, radius * 0.12f, Offset(cx + radius * 0.38f, cy - radius * 0.38f), style = stroke)
                drawArc(watermark, 190f, 160f, false,
                    Offset(cx - radius * 0.42f, cy + radius * 0.10f),
                    Size(radius * 0.84f, radius * 0.62f), style = stroke)
            }
            5 -> {
                drawCircle(watermark, radius * 0.46f, Offset(cx, cy), style = stroke)
                drawOval(watermark, Offset(cx - radius * 0.23f, cy - radius * 0.46f),
                    Size(radius * 0.46f, radius * 0.92f), style = stroke)
                drawLine(watermark, Offset(cx - radius * 0.43f, cy),
                    Offset(cx + radius * 0.43f, cy), strokeWidth = stroke.width)
                drawArc(watermark, 0f, 180f, false,
                    Offset(cx - radius * 0.43f, cy - radius * 0.22f),
                    Size(radius * 0.86f, radius * 0.44f), style = stroke)
                drawArc(watermark, 180f, 180f, false,
                    Offset(cx - radius * 0.43f, cy - radius * 0.22f),
                    Size(radius * 0.86f, radius * 0.44f), style = stroke)
            }
            6 -> {
                val book = Path().apply {
                    moveTo(cx, cy + radius * 0.38f)
                    cubicTo(cx - radius * 0.20f, cy + radius * 0.22f, cx - radius * 0.38f, cy + radius * 0.28f, cx - radius * 0.48f, cy + radius * 0.20f)
                    lineTo(cx - radius * 0.48f, cy - radius * 0.36f)
                    cubicTo(cx - radius * 0.28f, cy - radius * 0.46f, cx - radius * 0.12f, cy - radius * 0.30f, cx, cy - radius * 0.18f)
                    cubicTo(cx + radius * 0.12f, cy - radius * 0.30f, cx + radius * 0.28f, cy - radius * 0.46f, cx + radius * 0.48f, cy - radius * 0.36f)
                    lineTo(cx + radius * 0.48f, cy + radius * 0.20f)
                    cubicTo(cx + radius * 0.28f, cy + radius * 0.28f, cx + radius * 0.20f, cy + radius * 0.22f, cx, cy + radius * 0.38f)
                    close()
                }
                drawPath(book, watermark, style = stroke)
                drawLine(watermark, Offset(cx, cy - radius * 0.18f),
                    Offset(cx, cy + radius * 0.36f), strokeWidth = stroke.width)
            }
            7 -> {
                drawRoundRect(watermark, Offset(cx - radius * 0.15f, cy - radius * 0.48f),
                    Size(radius * 0.30f, radius * 0.96f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius * 0.08f), style = stroke)
                drawRoundRect(watermark, Offset(cx - radius * 0.48f, cy - radius * 0.15f),
                    Size(radius * 0.96f, radius * 0.30f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius * 0.08f), style = stroke)
                drawCircle(fine, radius * 0.58f, Offset(cx, cy), style = stroke)
            }
        }
        // Decorative navigation artwork: simple, density-independent geometry.
        // Avoid security-print effects on navigation tiles.
        val minSide = size.minDimension
        val inset = 0.8.dp.toPx()
        drawRoundRect(
            color = Color.White.copy(alpha = 0.24f),
            topLeft = Offset(inset, inset),
            size = Size((size.width - inset * 2f).coerceAtLeast(0f), (size.height - inset * 2f).coerceAtLeast(0f)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.88f),
                radius = maxOf(1f, minSide * 0.76f)
            ),
            radius = minSide * 0.76f,
            center = Offset(size.width * 0.88f, size.height * 0.88f)
        )
    }
        Image(
            painter = painterResource(documentTileWatermarkResource(documentKey)),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Fit,
            alpha = 0.24f,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White)
        )
        // A uniform contrast layer keeps white labels readable even on custom light artwork.
        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.58f)))
        Box(Modifier.matchParentSize().background(
            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.Transparent))
        ))
    }
}

@Composable
private fun DocumentCardEmblem(documentKey: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settings = remember(documentKey) { LegitimacyPreviewSettingsStore.load(context, documentKey) }
    val documentTitle = documentBrandTargets.firstOrNull { it.first == documentKey }?.second ?: documentKey
    val assigned = remember(documentKey, settings.crestAssetId) {
        settings.crestAssetId.takeIf { it.isNotBlank() }?.let { DocumentBrandStore.preview(context, it) }
            ?: DocumentBrandStore.imageForDocument(context, documentKey, documentTitle, "Godło")
            ?: DocumentBrandStore.imageForDocument(context, documentKey, documentTitle, "Herb")
    }
    val selected = assigned ?: remember {
        BitmapFactory.decodeResource(context.resources, R.drawable.a_clean_vector_style_emblem_on_a_transparent_backg)
    }
    if (selected != null) {
        Box(
            modifier.clip(RoundedCornerShape(5.dp))
                .background(if (assigned == null) Color.White.copy(alpha = 0.16f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Image(
                selected.asImageBitmap(),
                contentDescription = "Indywidualne godło dokumentu",
                modifier = Modifier.fillMaxSize().padding(2.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun OwdDocumentArtworkCard(
    imageRes: Int,
    title: String,
    subtitle: String,
    holder: String,
    details: String,
    privateRecord: Boolean,
    credentialFields: List<Triple<String, String, String>> = emptyList(),
    validity: Boolean? = null
) {
    if (LocalDocumentScreenMode.current == DocumentScreenMode.EDITOR) return
    val documentKey = when {
        title.contains("rodow", true) -> "family"
        title.contains("tożsamo", true) || title.contains("tozsamos", true) -> "identity"
        title.contains("paszport", true) -> "passport"
        title.contains("niepełnospraw", true) || title.contains("orzeczen", true) -> "disability"
        title.contains("kościel", true) || title.contains("kosciel", true) -> "church"
        title.contains("cywil", true) -> "civil"
        title.contains("podmiot", true) || title.contains("firm", true) -> "entity"
        else -> "official"
    }
    val settings = rememberLegitimacyPreviewSettings(documentKey).value
    val resolvedValidity = validity ?: credentialValidityForDocument(
        documentKey, credentialFields.associate { it.first to it.third }
    )
    if (settings.showCard) {
        UnifiedCredentialCard(
            documentKey = documentKey, title = title, subtitle = subtitle, holderName = holder,
            fields = credentialFields.ifEmpty { listOf(Triple("details", "DANE DOKUMENTU", details)) }, settings = settings,
            fallbackBackgroundRes = imageRes,
            validity = resolvedValidity
        )
    }
}


@Composable
private fun ReadOnlyAdditionalInformationSection(fields: Map<String, String>, prefix: String) {
    val rows = listOf(
        "Źródło danych / dokument źródłowy" to prefix + "Source",
        "Podstawa prawna / regulaminowa" to prefix + "LegalBasis",
        "Data ostatniej weryfikacji" to prefix + "VerifiedAt",
        "Podmiot / osoba potwierdzająca dane" to prefix + "VerifiedBy",
        "Adnotacje i informacje uzupełniające" to prefix + "Notes"
    )
    val populated = rows.filter { !fields[it.second].isNullOrBlank() }
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F5F8))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Źródła i informacje dodatkowe", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            if (populated.isEmpty()) {
                Text("Brak wpisów dotyczących źródła, podstawy, weryfikacji lub adnotacji.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            } else {
                populated.forEach { (label, key) ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        Text(fields[key].orEmpty(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Text("Oświadczenie użytkownika opisuje dane zgodnie z jego wiedzą oraz wskazaną podstawą i źródłem.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
    }
}

private enum class DocumentScreenMode { PREVIEW, EDITOR }
private val LocalDocumentScreenMode = androidx.compose.runtime.compositionLocalOf { DocumentScreenMode.PREVIEW }

private data class CredentialFieldVisibilityBinding(
    val documentKey: String,
    val settings: MutableState<LegitimacyPreviewSettings>,
    val fields: MutableMap<String, String>
)
private val LocalCredentialFieldVisibility = androidx.compose.runtime.compositionLocalOf<CredentialFieldVisibilityBinding?> { null }
internal val LocalDocumentOcrStageRendered = androidx.compose.runtime.compositionLocalOf { false }

@Composable
private fun DemoDocumentsScreen(
    categoryId: String = "all",
    onBack: () -> Unit,
    onOpenDocumentAppearance: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val fields = remember {
        mutableStateMapOf<String, String>().apply { putAll(DemoIdentityStore.load(context)) }
    }
    var photoBase64 by remember { mutableStateOf(fields["photo"] ?: "") }
    var selectedPhotoField by remember { mutableStateOf("photo") }
    var saveMessage by remember { mutableStateOf("") }
    val editorTitle = when (categoryId) {
        "profile" -> "Dane osobowe i zdjęcie profilowe"
        "family" -> "Dokument rodowy"
        "identity_card" -> "Dowód tożsamości"
        "parliament" -> "Legitymacja poselska"
        "training" -> "Legitymacja ucznia/studenta"
        "student" -> "Legitymacja ucznia/studenta"
        "disability" -> "Orzeczenia i zaświadczenia"
        "loyalty_cards" -> "Karty lojalnościowe"
        "passport" -> "Dane paszportowe"
        else -> if (categoryId.startsWith("catalog:")) {
            documentDisplayOptions.firstOrNull { it.first == categoryId.removePrefix("catalog:") }?.second ?: "Dane dokumentu"
        } else "Wszystkie dane i dokumenty"
    }
    val credentialKey = when (categoryId) {
        "identity_card" -> "identity"
        "profile" -> "profile"
        "family" -> "family"
        "parliament" -> "parliament"
        "training" -> "training"
        "student" -> "student"
        "disability" -> "disability"
        "passport" -> "passport"
        "loyalty_cards" -> "loyalty_cards"
        else -> if (categoryId.startsWith("catalog:")) categoryId.removePrefix("catalog:") else categoryId
    }
    val appearance = rememberLegitimacyPreviewSettings(credentialKey)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Nie można odczytać wybranego zdjęcia")
            }.onSuccess { bytes ->
                if (bytes.size > 5 * 1024 * 1024) {
                    saveMessage = "Zdjęcie przekracza limit 5 MB. Wybierz mniejszy plik."
                } else {
                    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    fields[selectedPhotoField] = encoded
                    if (selectedPhotoField == "photo") photoBase64 = encoded
                    saveMessage = "Zdjęcie zapisane w polu: $selectedPhotoField. Zapisz zmiany."
                }
            }.onFailure { saveMessage = "Nie udało się wczytać zdjęcia: ${it.localizedMessage ?: "błąd odczytu"}" }
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalDocumentScreenMode provides DocumentScreenMode.EDITOR,
        LocalCredentialFieldVisibility provides if (categoryId == "all") null
            else CredentialFieldVisibilityBinding(credentialKey, appearance, fields)
    ) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "‹  Powrót do ustawień",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 6.dp)
        )
        Text(
            editorTitle,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        if (categoryId != "all") {
            GeneralDocumentOcrEditor(credentialKey, fields, context) { message ->
                saveMessage = message
                DemoIdentityStore.save(context, fields.toMap())
            }
            DocumentOriginalAttachments(credentialKey)
        }
        if (categoryId.startsWith("catalog:")) {
            val documentId = categoryId.removePrefix("catalog:")
            val definitions = remember(context, documentId) { JsonDocumentCatalog.profileFields(context, documentId, editorTitle) }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Dane właściwe dla dokumentu", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    definitions.forEach { definition ->
                        DemoDataField("doc_${documentId}_${definition.key}", definition.label, fields, definition.placeholder)
                    }
                }
            }
        }
         if (categoryId == "all" || categoryId == "profile") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Zdjęcie profilowe", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF0F3F6))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoBase64.isNotBlank()) {
                        val bytes = remember(photoBase64) { runCatching { Base64.decode(photoBase64, Base64.DEFAULT) }.getOrNull() }
                        val bitmap = remember(bytes) {
                            bytes?.let {
                                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                BitmapFactory.decodeByteArray(it, 0, it.size, bounds)
                                var sample = 1
                                while (bounds.outWidth / sample > 900 || bounds.outHeight / sample > 900) sample *= 2
                                BitmapFactory.decodeByteArray(it, 0, it.size, BitmapFactory.Options().apply { inSampleSize = sample })
                            }
                        }
                        if (bitmap != null) Image(bitmap.asImageBitmap(), contentDescription = "Zdjęcie profilowe", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else Text("Nie można wyświetlić zdjęcia", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(42.dp))
                            Text("MIEJSCE NA ZDJĘCIE", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                            Text("Nie wybrano fotografii", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Wybierz zdjęcie", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { selectedPhotoField = "photo"; photoPicker.launch("image/*") }.padding(vertical = 8.dp))
                    if (photoBase64.isNotBlank()) Text("Usuń zdjęcie", color = Color(0xFF9B2C2C), fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { photoBase64 = ""; fields["photo"] = "" }.padding(vertical = 8.dp))
                }
                Text("Pozostałe fotografie", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                listOf(
                    "photoAlternative1" to "Zdjęcie alternatywne 1",
                    "photoAlternative2" to "Zdjęcie alternatywne 2",
                    "wifePhoto" to "Zdjęcie żony",
                    "child1Photo" to "Zdjęcie dziecka 1",
                    "child2Photo" to "Zdjęcie dziecka 2",
                    "familyMember1Photo" to "Zdjęcie członka rodziny 1",
                    "familyMember2Photo" to "Zdjęcie członka rodziny 2"
                ).forEach { (photoKey, photoLabel) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(photoLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { selectedPhotoField = photoKey; photoPicker.launch("image/*") }) {
                            Text(if (fields[photoKey].isNullOrBlank()) "Dodaj" else "Zmień")
                        }
                        if (!fields[photoKey].isNullOrBlank()) {
                            TextButton(onClick = { fields[photoKey] = "" }) { Text("Usuń") }
                        }
                    }
                }
                Text("Dane osobowe", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                DemoDataField("firstNames", "Imię / imiona", fields)
                DemoDataField("lastName", "Nazwisko", fields)
                DemoDataField("contactPhone", "Telefon kontaktowy", fields)
                DemoDataField("contactEmail", "Adres poczty elektronicznej", fields)
                DemoDataField("contactOrganization", "Organizacja", fields)
                DemoDataField("contactTitle", "Stanowisko", fields)
                DemoDataField("contactUrl", "Strona internetowa", fields)
                DemoDataField("contactAddress", "Adres kontaktowy", fields)
                DemoDataField("fatherNames", "Imiona ojca", fields)
                DemoDataField("fatherSurname", "Nazwisko ojca", fields)
                DemoDataField("motherNames", "Imiona matki", fields)
                DemoDataField("motherSurname", "Nazwisko rodowe matki", fields)
                AdditionalInformationSection("Informacje dodatkowe — dane osobowe", fields, "personExtra", "Uzupełnij dane zgodnie z aktualnym dokumentem źródłowym.")
            }
        }
        }
        if (categoryId == "all" || categoryId == "family") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Rodowy dokument tożsamości — dane dokumentu", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                DemoDataField("familyDocNumber", "Numer rodowego dokumentu", fields)
                DemoDataField("familyName", "Nazwa rodu", fields)
                DemoDataField("familyLine", "Linia / gałąź rodu", fields)
                DemoDataField("familyRole", "Miejsce w strukturze rodu", fields)
                DemoDataField("familyRegistry", "Osoba lub organ prowadzący ewidencję", fields)
                DemoDataField("familyIssueDate", "Data sporządzenia", fields, "DD-MM-RRRR")
                DemoDataField("familyExpiryDate", "Data przeglądu / aktualizacji wpisu", fields, "DD-MM-RRRR")
                DemoDataField("familySource", "Podstawa wpisu / dokument źródłowy", fields)
                DemoDataField("familyRegistryPlace", "Miejsce prowadzenia ewidencji", fields)
                DemoDataField("familyResidence", "Miejsce zamieszkania (wpis dobrowolny)", fields)
                DemoDataField("familyFatherLine", "Linia rodowa ojca", fields)
                DemoDataField("familyMotherLine", "Linia rodowa matki", fields)
                DemoDataField("familyNotes", "Uwagi ewidencyjne", fields)
                DemoDataField("familyHolderSignature", "Imię i nazwisko posiadacza / podpis", fields)
                DemoDataField("familyRegistrarSignature", "Imię i nazwisko wystawcy / podpis", fields)
                OwdDocumentArtworkCard(
                    imageRes = R.drawable.documents_family_record,
                    title = "Dokument rodowy",
                    subtitle = "Ewidencja rodowa",
                    holder = listOf(fields["firstNames"], fields["lastName"]).filterNot { it.isNullOrBlank() }.joinToString(" ").ifBlank { "Dane posiadacza" },
                    details = "Nr: ${fields["familyDocNumber"].orEmpty().ifBlank { "—" }} • Ród: ${fields["familyName"].orEmpty().ifBlank { "—" }}",
                    privateRecord = true,
                    credentialFields = listOf(
                        Triple("familyName", "NAZWA RODU", fields["familyName"].orEmpty()),
                        Triple("familyRole", "MIEJSCE W RODZIE", fields["familyRole"].orEmpty()),
                        Triple("familyDocNumber", "NUMER DOKUMENTU", fields["familyDocNumber"].orEmpty()),
                        Triple("familyIssueDate", "DATA SPORZĄDZENIA", fields["familyIssueDate"].orEmpty()),
                        Triple("familyExpiryDate", "DATA AKTUALIZACJI", fields["familyExpiryDate"].orEmpty())
                    )
                )
            }
        }
        }
        if (categoryId == "all" || categoryId == "identity_card") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Podstawowe dane identyfikacyjne", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                DemoDataField("firstNames", "Imię / imiona", fields)
                DemoDataField("lastName", "Nazwisko", fields)
                DemoDataField("birthDate", "Data urodzenia", fields, "DD-MM-RRRR")
                DemoDataField("birthPlace", "Miejsce urodzenia", fields)
                DemoDataField("citizenship", "Obywatelstwo", fields)
                DemoDataField("sex", "Płeć (dane deklarowane)", fields)
                DemoDataField("birthSurname", "Nazwisko rodowe", fields)
                DemoDataField("pesel", "Numer PESEL", fields)
                Text("Dane samego dokumentu", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                DemoDataField("idNumber", "Numer dokumentu tożsamości", fields)
                DemoDataField("idIssueDate", "Data wydania", fields, "DD-MM-RRRR")
                DemoDataField("idExpiryDate", "Data ważności", fields, "DD-MM-RRRR")
                DemoDataField("idIssuer", "Organ wydający", fields)
                DemoDataField("idStatus", "Status dokumentu", fields, "ważny / utracony / unieważniony / wymieniony")
                DemoDataField("idPreviousNumber", "Numer poprzedniego dokumentu (jeśli dotyczy)", fields)
                DemoDataField("idLossOrInvalidationDate", "Data utraty / unieważnienia", fields, "DD-MM-RRRR")
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF2D9))) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Dane identyfikacyjne i dokumentowe", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text("Uzupełnij dane zgodnie z dokumentem źródłowym, w tym numer, organ wydający i terminy ważności.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
                OwdDocumentArtworkCard(
                    imageRes = R.drawable.karta_rodowa_jasna,
                    title = "Karta danych tożsamości",
                    subtitle = "Dane identyfikacyjne",
                    holder = listOf(fields["firstNames"], fields["lastName"]).filterNot { it.isNullOrBlank() }.joinToString(" ").ifBlank { "Dane użytkownika" },
                    details = "Nr: ${fields["idNumber"].orEmpty().ifBlank { "—" }}",
                    privateRecord = true,
                    credentialFields = listOf(
                        Triple("firstNames", "IMIONA", fields["firstNames"].orEmpty()),
                        Triple("lastName", "NAZWISKO", fields["lastName"].orEmpty()),
                        Triple("birthDate", "DATA URODZENIA", fields["birthDate"].orEmpty()),
                        Triple("pesel", "PESEL", fields["pesel"].orEmpty()),
                        Triple("idNumber", "NUMER DOKUMENTU", fields["idNumber"].orEmpty()),
                        Triple("idIssueDate", "DATA WYDANIA", fields["idIssueDate"].orEmpty()),
                        Triple("idExpiryDate", "DATA WAŻNOŚCI", fields["idExpiryDate"].orEmpty())
                    ),
                    validity = when (fields["idStatus"].orEmpty().trim().lowercase()) {
                        "nieważny", "nieważna", "unieważniony", "unieważniona", "utracony", "utracona", "expired", "invalid" -> false
                        "ważny", "ważna", "aktywny", "aktywna", "valid" -> true
                        else -> fields["idExpiryDate"].orEmpty().takeIf { it.isNotBlank() }
                            ?.let(::isCredentialValidByExpiry)
                    }
                )
                AdditionalInformationSection("Źródła i weryfikacja danych identyfikacyjnych", fields, "idExtra", "Wskaż dokument źródłowy i datę jego sprawdzenia. Sam wpis użytkownika nie stanowi potwierdzenia urzędowego.")
            }
        }
        }
        if (categoryId == "all" || categoryId == "parliament") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Legitymacja poselska — dane ewidencyjne", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                DemoDataField("mpCardNumber", "Numer ewidencyjny legitymacji", fields)
                DemoDataField("mpTerm", "Kadencja", fields)
                DemoDataField("mpDistrict", "Okręg wyborczy", fields)
                DemoDataField("mpStart", "Data rozpoczęcia mandatu", fields, "DD-MM-RRRR")
                DemoDataField("mpEnd", "Data zakończenia mandatu", fields, "DD-MM-RRRR")
                DemoDataField("mpCardIssueDate", "Data wydania legitymacji", fields, "DD-MM-RRRR")
                DemoDataField("mpIssuer", "Organ / osoba wystawiająca", fields)
                DemoDataField("mpStatus", "Status legitymacji", fields, "aktywna / zwrócona / unieważniona")
                DemoDataField("mpMandateSource", "Źródło potwierdzenia mandatu", fields)
                Text("Dane dotyczące ślubowania — oświadczenie własne", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                DemoDataField("mpOathDate", "Data złożenia ślubowania", fields, "DD-MM-RRRR")
                DemoDataField("mpOathPlace", "Miejsce / okoliczności wypowiedzenia ślubowania", fields)
                DemoDataField("mpOathEvidence", "Źródło potwierdzenia (np. protokół, nagranie, publikacja)", fields)
                if (LocalDocumentScreenMode.current == DocumentScreenMode.PREVIEW) {
                    Text("Podgląd cyfrowej legitymacji", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    ParliamentaryCredentialPreview(fields)
                }
                AdditionalInformationSection("Informacje dodatkowe — legitymacja poselska", fields, "mpExtra", "Art. 104 Konstytucji RP określa wolny mandat poselski oraz obowiązek złożenia ślubowania przed Sejmem przed rozpoczęciem sprawowania mandatu. Odmowa ślubowania oznacza zrzeczenie się mandatu. Sam wpis ewidencyjny nie potwierdza uzyskania mandatu ani prawa do reprezentowania Sejmu.")
            }
        }
        }
        if (categoryId == "all" || categoryId == "training") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Legitymacja uczestnika kursu — instytucja szkoleniowa", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                DemoDataField("trainingInstitution", "Nazwa instytucji szkoleniowej", fields)
                DemoDataField("trainingInstitutionAddress", "Adres instytucji", fields)
                DemoDataField("trainingInstitutionRegistry", "Numer wpisu / rejestru instytucji (jeśli dotyczy)", fields)
                DemoDataField("trainingCardNumber", "Numer legitymacji uczestnika", fields)
                DemoDataField("trainingCourseName", "Nazwa kursu / kierunek kształcenia", fields)
                DemoDataField("trainingCourseCode", "Symbol lub numer kursu", fields)
                DemoDataField("trainingStartDate", "Data rozpoczęcia kursu", fields, "DD-MM-RRRR")
                DemoDataField("trainingEndDate", "Planowana data zakończenia kursu", fields, "DD-MM-RRRR")
                DemoDataField("trainingIssueDate", "Data wydania legitymacji", fields, "DD-MM-RRRR")
                DemoDataField("trainingValidUntil", "Ważna do", fields, "DD-MM-RRRR")
                DemoDataField("trainingStatus", "Status uczestnictwa", fields, "np. aktywny / ukończony / zawieszony")
                DemoDataField("trainingIssuer", "Osoba upoważniona do wystawienia", fields)
                DemoDataField("trainingSignature", "Imię i nazwisko / podpis wystawcy", fields)
                DemoDataField("trainingCompletionDate", "Rzeczywista data ukończenia kursu", fields, "DD-MM-RRRR")
                DemoDataField("trainingHours", "Liczba godzin kształcenia", fields)
                DemoDataField("trainingAssessment", "Zaliczenie / egzamin / wynik", fields)
                DemoDataField("trainingCertificateNumber", "Numer zaświadczenia o ukończeniu", fields)
                DemoDataField("trainingForm", "Forma kształcenia", fields, "stacjonarna / zdalna / hybrydowa")
                if (LocalDocumentScreenMode.current == DocumentScreenMode.PREVIEW) {
                    Text("Podgląd legitymacji", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    SchoolLegitimacyPreview(fields, photoBase64, student = false)
                }
                AdditionalInformationSection("Informacje dodatkowe — legitymacja ucznia/studenta", fields, "trainingExtra", "Legitymacja instytucji szkoleniowej potwierdza status w ewidencji wystawcy w granicach regulaminu i właściwej podstawy działania. Nie jest legitymacją studencką i sama nie nadaje statusu studenta uczelni.")
            }
        }
        }
        if (categoryId == "all" || categoryId == "student") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Legitymacja ucznia/studenta — dane ewidencyjne", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                DemoDataField("studentUniversity", "Nazwa uczelni", fields)
                DemoDataField("studentUniversityAddress", "Adres uczelni", fields)
                DemoDataField("studentUniversityId", "Identyfikator uczelni / jednostki", fields)
                DemoDataField("studentCardNumber", "Numer legitymacji / numer albumu", fields)
                DemoDataField("studentNames", "Imię i nazwisko studenta zapisane w dokumencie", fields)
                DemoDataField("studentFaculty", "Wydział / jednostka organizacyjna", fields)
                DemoDataField("studentProgramme", "Kierunek studiów", fields)
                DemoDataField("studentLevel", "Poziom studiów", fields, "I stopnia / II stopnia / jednolite magisterskie")
                DemoDataField("studentProfile", "Profil / forma studiów", fields, "ogólnoakademicki / praktyczny; stacjonarne / niestacjonarne")
                DemoDataField("studentYear", "Rok i semestr studiów", fields)
                DemoDataField("studentAcademicYear", "Rok akademicki", fields)
                DemoDataField("studentIssueDate", "Data wydania dokumentu", fields, "DD-MM-RRRR")
                DemoDataField("studentValidity", "Termin ważności / aktualizacji", fields, "DD-MM-RRRR")
                DemoDataField("studentStatus", "Status studenta", fields, "aktywny / urlop / skreślony / ukończony")
                DemoDataField("studentIssuer", "Osoba / jednostka wydająca", fields)
                Text("Podgląd legitymacji", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                if (LocalDocumentScreenMode.current == DocumentScreenMode.PREVIEW) {
                    Text("Podgląd legitymacji", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    SchoolLegitimacyPreview(fields, photoBase64, student = true)
                }
                AdditionalInformationSection("Informacje dodatkowe — legitymacja ucznia/studenta", fields, "studentExtra", "")
            }
        }
        }
        if (categoryId == "loyalty_cards") {
            LoyaltyCardsEditor(fields = fields, context = context, saveMessage = { saveMessage = it })
        }
        if (categoryId == "all" || categoryId == "disability") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Orzeczenie o niepełnosprawności — dane ewidencyjne", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text("Źródło ustalenia / dokumentu", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                val authorityOptions = listOf(
                    "powiat" to "Zespół powiatowy / miejski",
                    "other_law" to "Orzeczenie na podstawie innych przepisów",
                    "foundation" to "Zespół medyczny fundacji",
                    "medical_opinion" to "Opinia lub zaświadczenie medyczne",
                    "self_declaration" to "Własne oświadczenie"
                )
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    authorityOptions.forEach { (value, label) ->
                        val selected = (fields["disabilityAuthorityType"] ?: "powiat") == value
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                                .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
                                .clickable { fields["disabilityAuthorityType"] = value }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(label, modifier = Modifier.padding(start = 9.dp), color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                val authorityType = fields["disabilityAuthorityType"] ?: "powiat"
                if (authorityType != "self_declaration") {
                    DemoDataField("disabilityAuthorityName", "Nazwa organu / podmiotu / wystawcy", fields)
                    DemoDataField("disabilityIssuerName", "Imię, nazwisko lub nazwa wystawcy", fields)
                }
                when (authorityType) {
                    "powiat" -> {
                        DemoDataField("disabilityCounty", "Powiat / miasto na prawach powiatu", fields)
                        DemoDataField("disabilityLegalBasis", "Podstawa prawna / cel wydania", fields, "Ustawa z 27.08.1997 r. i przepisy wykonawcze")
                    }
                    "other_law" -> {
                        DemoDataField("disabilityLegalBasis", "Podstawa prawna / cel wydania", fields)
                        DemoDataField("disabilityLegalProvision", "Przepis określający skutki lub równoważność", fields)
                        DemoDataField("disabilityEquivalentEffect", "Zakres uznania / równoważności", fields)
                    }
                    "foundation" -> {
                        DemoDataField("disabilityFoundationName", "Fundacja / podmiot prowadzący", fields)
                        DemoDataField("disabilityFoundationStatute", "Podstawa statutowa / uchwała fundacji", fields)
                        DemoDataField("disabilityFoundationLegalBasis", "Podstawa prawna i regulacyjna wskazana przez wystawcę", fields)
                    }
                    "medical_opinion" -> {
                        DemoDataField("disabilityMedicalQualification", "Zawód / kwalifikacje osoby wystawiającej", fields)
                        DemoDataField("disabilityLegalBasis", "Podstawa prawna / cel wydania", fields)
                    }
                    "self_declaration" -> {
                        DemoDataField("disabilitySelfDeclarationDate", "Data złożenia oświadczenia", fields, "DD-MM-RRRR")
                        DemoDataField("disabilitySelfDeclarationBasis", "Podstawa i cel oświadczenia", fields)
                        Text("Oświadczenie własne zapisuje deklarację osoby. Samo w sobie nie jest orzeczeniem ustawowym; jego znaczenie zależy od przepisu lub procedury, w której jest składane.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Dane osoby i rozstrzygnięcia", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                DemoDataField("disabilityDecisionNumber", "Numer orzeczenia / rozstrzygnięcia", fields)
                DemoDataField("disabilityDecisionDate", "Data wydania", fields, "DD-MM-RRRR")
                DemoDataField("disabilityDecisionPlace", "Miejsce wydania", fields)
                DemoDataField("disabilityPersonName", "Osoba, której dotyczy orzeczenie", fields, "Imię i nazwisko")
                DemoDataField("disabilityBirthDate", "Data urodzenia", fields, "DD-MM-RRRR")
                DemoDataField("disabilityPeselOrId", "PESEL / identyfikator ewidencyjny", fields)
                Text("Ustalony status / stopień", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                DemoDataField("disabilityCategory", "Kategoria", fields, "np. osoba do 16 lat / osoba powyżej 16 lat")
                DemoDataField("disabilityDegree", "Stopień niepełnosprawności", fields, "znaczny / umiarkowany / lekki / nie dotyczy")
                DemoDataField("disabilityCauseCodes", "Symbole przyczyn (maks. 3 w orzeczeniu powiatowym)", fields, "np. 05-R, 10-N")
                DemoDataField("disabilityValidity", "Okres, na jaki ustalono status", fields, "na stałe / do DD-MM-RRRR")
                DemoDataField("disabilityFromDate", "Data, od której ustalono niepełnosprawność", fields, "DD-MM-RRRR")
                Text("Wskazania i potrzeby wsparcia", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                DemoDataField("disabilityEmployment", "Wskazania dotyczące zatrudnienia", fields)
                DemoDataField("disabilityTraining", "Wskazania dotyczące szkolenia", fields)
                DemoDataField("disabilityTherapy", "Terapia zajęciowa / rehabilitacja", fields)
                DemoDataField("disabilityAssistiveDevices", "Przedmioty ortopedyczne / środki pomocnicze", fields)
                DemoDataField("disabilityCare", "Opieka / pomoc innej osoby", fields)
                DemoDataField("disabilityMobility", "Środowiskowy system wsparcia", fields)
                DemoDataField("disabilityParking", "Wskazania dotyczące karty parkingowej", fields)
                Text("Skład i podpisy", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                DemoDataField("disabilityMedicalAssessment", "Lekarz / osoba dokonująca oceny", fields)
                DemoDataField("disabilityPanelMembers", "Skład zespołu / osoby uczestniczące w ocenie", fields)
                DemoDataField("disabilityChairperson", "Przewodniczący zespołu", fields)
                DemoDataField("disabilitySignature", "Osoba podpisująca / zatwierdzająca", fields)
                DemoDataField("disabilityAppealInfo", "Tryb odwołania / weryfikacji", fields)
                DemoDataField("disabilityApplicationDate", "Data złożenia wniosku", fields, "DD-MM-RRRR")
                DemoDataField("disabilityCaseNumber", "Numer sprawy", fields)
                DemoDataField("disabilityDeliveryDate", "Data doręczenia rozstrzygnięcia", fields, "DD-MM-RRRR")
                DemoDataField("disabilityDecisionType", "Rodzaj rozstrzygnięcia", fields)
                DemoDataField("disabilityAppealOutcome", "Wynik odwołania / sprzeciwu", fields)
                DemoDataField("disabilityDuplicateInfo", "Duplikat / zmiana dokumentu", fields)
                DemoDataField("disabilitySourceAttachment", "Nazwa / opis dokumentu źródłowego", fields)
                if (LocalDocumentScreenMode.current == DocumentScreenMode.PREVIEW) {
                    Text("Podgląd dokumentu", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    DisabilityDecisionPreview(fields)
                }
                AdditionalInformationSection("Informacje dodatkowe — orzeczenie / zaświadczenie", fields, "disabilityExtra", when (fields["disabilityAuthorityType"] ?: "powiat") {
                    "foundation" -> "Dokument fundacji opisuje się zgodnie z rzeczywistą podstawą działania, kwalifikacjami wystawców i zakresem przeznaczenia. Nie przypisujemy mu automatycznie skutków orzeczenia ustawowego."
                    "other_law" -> "Skutki dokumentu z odrębnego systemu wynikają z konkretnego przepisu. Należy wskazać podstawę i zakres równoważności."
                    "medical_opinion" -> "Opinia lub zaświadczenie medyczne dokumentuje ocenę albo stan zdrowia w zakresie wskazanym przez wystawcę."
                    "self_declaration" -> "Oświadczenie własne jest deklaracją osoby. Jego znaczenie zależy od procedury, w której jest składane; samo nie ustanawia ustawowego stopnia niepełnosprawności."
                    else -> "Karta ewidencyjna porządkuje dane wpisane przez użytkownika."
                })
            }
        }
        }
        if (categoryId == "all" || categoryId == "passport") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Dane paszportowe", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                DemoDataField("passportNumber", "Numer dokumentu paszportowego", fields)
                DemoDataField("passportCountry", "Państwo wydania", fields)
                DemoDataField("passportIssueDate", "Data wydania", fields, "DD-MM-RRRR")
                DemoDataField("passportExpiryDate", "Data ważności", fields, "DD-MM-RRRR")
                DemoDataField("passportIssuer", "Organ wydający", fields)
                DemoDataField("passportType", "Rodzaj dokumentu podróży", fields, "zwykły / tymczasowy / inny")
                DemoDataField("passportHolderNames", "Imiona i nazwisko zapisane w paszporcie", fields)
                DemoDataField("passportBirthPlace", "Miejsce urodzenia", fields)
                DemoDataField("passportCitizenship", "Obywatelstwo w dokumencie", fields)
                DemoDataField("passportSex", "Płeć w dokumencie", fields)
                DemoDataField("passportStatus", "Status dokumentu", fields, "ważny / utracony / unieważniony / wymieniony")
                DemoDataField("passportLossDate", "Data utraty / unieważnienia", fields, "DD-MM-RRRR")
                OwdDocumentArtworkCard(
                    imageRes = R.drawable.paszport_rodowy_jasny,
                    title = "Dane paszportowe",
                    subtitle = "Dane dokumentu podróży",
                    holder = fields["passportHolderNames"].orEmpty().ifBlank { "Dane posiadacza" },
                    details = "Nr paszportu: ${fields["passportNumber"].orEmpty().ifBlank { "—" }}",
                    privateRecord = true,
                    credentialFields = listOf(
                        Triple("passportHolderNames", "IMIĘ I NAZWISKO", fields["passportHolderNames"].orEmpty()),
                        Triple("passportNumber", "NUMER PASZPORTU", fields["passportNumber"].orEmpty()),
                        Triple("passportCitizenship", "OBYWATELSTWO", fields["passportCitizenship"].orEmpty()),
                        Triple("birthDate", "DATA URODZENIA", fields["birthDate"].orEmpty()),
                        Triple("passportIssueDate", "DATA WYDANIA", fields["passportIssueDate"].orEmpty()),
                        Triple("passportExpiryDate", "DATA WAŻNOŚCI", fields["passportExpiryDate"].orEmpty())
                    )
                )
                AdditionalInformationSection("Informacje dodatkowe — dane paszportowe", fields, "passportExtra", "Jest to ewidencja danych wpisanych przez użytkownika, a nie dokument paszportowy ani jego cyfrowy odpowiednik. Nie odtwarzamy strefy MRZ, kodów ani zabezpieczeń dokumentu.")
            }
        }
        }
        if (categoryId != "all") {
            Text("Wygląd dokumentu", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        }
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Zapis dokumentu", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text("Dane i zdjęcie są zabezpieczane przed nieuprawnionym dostępem.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                androidx.compose.material3.Button(
                    onClick = {
                        runCatching {
                            val snapshot = fields.toMutableMap()
                            snapshot["photo"] = photoBase64
                            DemoIdentityStore.save(context, snapshot)
                        }.onSuccess { saveMessage = "Zapisano i zabezpieczono dane oraz zdjęcie." }
                            .onFailure { saveMessage = "Błąd zapisu: ${it.localizedMessage ?: "nieznany błąd"}" }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Zapisz dane") }
                if (saveMessage.isNotBlank()) Text(saveMessage, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (categoryId != "all") {
            OutlinedButton(
                onClick = { onOpenDocumentAppearance(credentialKey) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Przejdź do edycji graficznej") }
            CredentialTemplatePreview(credentialKey, appearance.value, values = fields.toMap())
            DocumentPdfExportButton(editorTitle, fields.toMap(), documentType = credentialKey)
        }
        Text(
            "Dane są zabezpieczane z użyciem mechanizmów systemu Android. Zachowaj ostrożność: mogą zawierać informacje wrażliwe.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(12.dp))
    }
    }
}

@Composable
private fun CredentialAppearanceEditorEntry(
    documentKey: String,
    onOpenAppearance: (String) -> Unit,
    showAppearanceAction: Boolean = true,
    showOcrStage: Boolean = true,
    showOriginalAttachment: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    var ocrStatus by remember(documentKey) { mutableStateOf("") }
    val ocrStorageKey = "groupedOcr_${documentKey.hashCode().toUInt().toString(16)}"
    val ocrFields = remember(documentKey) {
        mutableStateMapOf<String, String>().apply {
            val encoded = DemoIdentityStore.load(context)[ocrStorageKey]
            runCatching {
                val saved = JSONObject(encoded ?: "{}")
                saved.keys().forEach { key -> put(key, saved.optString(key)) }
            }
        }
    }
    CredentialEditorLayout(
        header = if (showOcrStage || showOriginalAttachment) {
            {
                // OCR jest renderowany w jednym, stałym miejscu nad edytorem dokumentu.
                // Formularz potomny nie może dodawać kolejnego panelu OCR do nagłówka.
                if (showOcrStage) {
                    GeneralDocumentOcrEditor(documentKey, ocrFields, context, extraContent = {
                    if (ocrStatus.isNotBlank()) {
                        Text(ocrStatus, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite })
                    }
                    val suggestions = ocrFields.filterKeys { it != "${documentKey}OcrText" && it.isNotBlank() }
                    if (suggestions.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Propozycje odczytane przez OCR — do ręcznej weryfikacji",
                                    color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
                                suggestions.forEach { (key, value) ->
                                    Text("${key}: ${value}", color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    }) { message ->
                        ocrStatus = message
                        val snapshot = DemoIdentityStore.load(context).toMutableMap()
                        val savedOcr = JSONObject()
                        ocrFields.forEach { (key, value) -> savedOcr.put(key, value) }
                        snapshot[ocrStorageKey] = savedOcr.toString()
                        DemoIdentityStore.save(context, snapshot)
                    }

                }
                if (showOriginalAttachment) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        DocumentOriginalAttachments(documentKey)
                    }
                }
            }
        } else null,
        body = {
            CompositionLocalProvider(LocalDocumentOcrStageRendered provides showOcrStage) { content() }
        },
        footer = if (showAppearanceAction) {
            {
            OutlinedButton(
                onClick = { onOpenAppearance(documentKey) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Edytuj wygląd graficzny")
            }
            }
        } else null
    )
}

@Composable
private fun CredentialAppearanceSettingsScreen(
    documentKey: String,
    onBack: () -> Unit,
    onOpenSharedAppearance: () -> Unit
) {
    val context = LocalContext.current
    val state = rememberLegitimacyPreviewSettings(documentKey)
    val options = remember(documentKey) { credentialFieldOptions(documentKey) }
    val savedValues = remember(documentKey) {
        mutableStateMapOf<String, String>().apply { putAll(DemoIdentityStore.load(context)) }
    }
    val documentPhotoKey = "credentialPhoto_$documentKey"
    var photoMessage by remember(documentKey) { mutableStateOf("") }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Nie można odczytać wybranego zdjęcia.")
                require(bytes.isNotEmpty() && bytes.size <= 5 * 1024 * 1024) {
                    "Zdjęcie przekracza limit 5 MB albo jest puste."
                }
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            }.onSuccess { encoded ->
                savedValues[documentPhotoKey] = encoded
                DemoIdentityStore.save(context, savedValues.toMap())
                photoMessage = "Zapisano osobne zdjęcie dla dokumentu."
            }.onFailure { error ->
                photoMessage = error.localizedMessage ?: "Nie udało się wczytać zdjęcia."
            }
        }
    }
    val title = documentDisplayOptions.firstOrNull { it.first == documentKey }?.second
        ?: documentKey.replace('_', ' ').replaceFirstChar { it.uppercase() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("‹  Powrót do edycji dokumentu", color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 5.dp))
        Text("Wygląd podglądu — $title", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text("Zaznacz pola, które mają być widoczne na karcie. Herby, flagi, logo, tło i kolor tekstu przypisujesz osobno do tego dokumentu. Orientacja, filtry zdjęcia, widoczność całej karty oraz rozmieszczenie i rozmiar elementów pozostają wspólne dla wszystkich legitymacji.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = onOpenSharedAppearance, modifier = Modifier.fillMaxWidth()) {
            Text("Edytuj wspólny wygląd wszystkich legitymacji")
        }
        CollapsibleGraphicSettingsSection("Miejsce wyświetlania każdego pola") {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Wybierz osobno dla każdej danej: brak, awers albo rewers. Rewers pozostaje pusty, dopóki go nie włączysz.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                options.forEach { (key, label) ->
                    val side = credentialFieldSide(key, state.value.visibleFieldsConfigured, state.value.visibleFields, state.value.fieldSides)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        DocumentFieldSideSelector(side) { target ->
                            val current = state.value
                            val updated = current.copy(
                                fieldSides = current.fieldSides + (key to target),
                                visibleFields = if (target == CREDENTIAL_FIELD_HIDDEN) current.visibleFields - key
                                    else current.visibleFields + key,
                                visibleFieldsConfigured = true
                            )
                            LegitimacyPreviewSettingsStore.save(context, documentKey, updated)
                            state.value = updated
                        }
                    }
                }
            }
        }
        CollapsibleGraphicSettingsSection("Fotografia dokumentu") {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (savedValues[documentPhotoKey].isNullOrBlank())
                        "Dla tego dokumentu używana jest fotografia profilu, dopóki nie wybierzesz osobnego zdjęcia."
                    else "Wybrano osobną fotografię dla tego dokumentu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (photoMessage.isNotBlank()) {
                    Text(photoMessage, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary)
                }
                OutlinedButton(
                    onClick = { photoPicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Wybierz zdjęcie dokumentu") }
                if (!savedValues[documentPhotoKey].isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            savedValues.remove(documentPhotoKey)
                            DemoIdentityStore.save(context, savedValues.toMap())
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Użyj ponownie zdjęcia profilu") }
                }
            }
        }
        LegitimacyPreviewSettingsPanel(
            documentKey = documentKey,
            settings = state.value,
            onChange = { state.value = it },
            assetSelectionOnly = false,
            showCredentialPreview = false
        )
        val previewValues = savedValues.toMap() + (
            "photo" to (savedValues[documentPhotoKey] ?: savedValues["photo"].orEmpty())
        )
        CollapsibleGraphicSettingsSection("Podgląd dokumentu") {
            CredentialTemplatePreview(documentKey, state.value, values = previewValues)
        }
    }
}

@Composable
private fun DisabilityDecisionPreview(fields: Map<String, String>) {
    if (LocalDocumentScreenMode.current == DocumentScreenMode.EDITOR) return
    val settings = rememberLegitimacyPreviewSettings("disability").value
    CredentialTemplatePreview(
        documentKey = "disability",
        settings = settings,
        values = fields
    )
}

@Composable
private fun SchoolLegitimacyPreview(fields: Map<String, String>, photoBase64: String, student: Boolean) {
    if (LocalDocumentScreenMode.current == DocumentScreenMode.EDITOR) return
    val documentKey = if (student) "student" else "training"
    val settingsState = rememberLegitimacyPreviewSettings(documentKey)
    val settings = settingsState.value
    val context = LocalContext.current
    val photoBitmap = remember(photoBase64) {
        runCatching {
            if (photoBase64.isBlank()) null else {
                val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 500 || bounds.outHeight / sample > 500) sample *= 2
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        }.getOrNull()
    }
    val name = if (student) fields["studentNames"].orEmpty().ifBlank {
        listOf(fields["firstNames"], fields["lastName"]).filterNot { it.isNullOrBlank() }.joinToString(" ")
    } else listOf(fields["firstNames"], fields["lastName"]).filterNot { it.isNullOrBlank() }.joinToString(" ")
    val institution = if (student) fields["studentUniversity"].orEmpty() else fields["trainingInstitution"].orEmpty()
    val validity = if (student) fields["studentValidity"].orEmpty() else fields["trainingValidUntil"].orEmpty()
    val valid = credentialValidityForDocument(documentKey, fields)
    val cardFields = credentialFieldOptions(documentKey).map { (key, label) ->
        Triple(key, label, fields[key].orEmpty().ifBlank { "—" })
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (settings.showCard) {
            CredentialCardSides(
                documentKey = documentKey,
                title = if (student) "LEGITYMACJA UCZNIA / STUDENTA" else "LEGITYMACJA KURSANTA",
                subtitle = institution,
                holderName = name,
                fields = cardFields,
                settings = settings,
                photo = photoBitmap,
                fallbackBackgroundRes = if (student) R.drawable.tlo_legitymacji_niebieskie else R.drawable.tlo_legitymacji_brazowe,
                validity = valid
            )
        }
    }
}

@Composable
private fun ParliamentaryCredentialPreview(fields: Map<String, String>) {
    if (LocalDocumentScreenMode.current == DocumentScreenMode.EDITOR) return
    val documentKey = "parliament"
    val settingsState = rememberLegitimacyPreviewSettings(documentKey)
    val settings = settingsState.value
    val photoBase64 = fields["photo"].orEmpty()
    val photoBitmap = remember(photoBase64) {
        runCatching {
            if (photoBase64.isBlank()) null else {
                val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 500 || bounds.outHeight / sample > 500) sample *= 2
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        }.getOrNull()
    }
    val fullName = listOf(fields["firstNames"], fields["lastName"])
        .filterNot { it.isNullOrBlank() }.joinToString(" ")
    val issuer = fields["mpIssuer"].orEmpty()
    val number = fields["mpCardNumber"].orEmpty()
    val term = fields["mpTerm"].orEmpty()
    val expiry = fields["mpEnd"].orEmpty()
    val valid = credentialValidityForDocument(documentKey, fields)
    val cardFields = credentialFieldOptions(documentKey).map { (key, label) ->
        Triple(key, label, fields[key].orEmpty().ifBlank { "—" })
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (settings.showCard) {
            CredentialCardSides(
                documentKey = documentKey,
                title = "LEGITYMACJA POSELSKA",
                subtitle = "SEJM RZECZYPOSPOLITEJ POLSKIEJ",
                holderName = fullName,
                fields = cardFields,
                settings = settings,
                photo = photoBitmap,
                fallbackBackgroundRes = R.drawable.tlo_legitymacji_szare,
                validity = valid
            )
        }
    }
}

@Composable
private fun CivicDocumentStatusTile(fields: Map<String, String>, documentId: String) {
    val documentKey = when (documentId) {
        "1" -> "identity"
        "2" -> "passport"
        "4" -> "parliament"
        "5" -> "training"
        "6" -> "student"
        "7" -> "disability"
        else -> "family"
    }
    CredentialValidityTile(credentialValidityForDocument(documentKey, fields))
}

@Composable
private fun EntityRegistryExtractScreen(onBack: () -> Unit, editable: Boolean = false) {
    val context = LocalContext.current
    val fields = remember {
        mutableStateMapOf<String, String>().apply { putAll(DemoIdentityStore.load(context)) }
    }
    var selectedEntity by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    val sections = listOf(
        "company" to "Spółka z ograniczoną odpowiedzialnością — KRS",
        "foundation" to "Fundacja — KRS",
        "church" to "Kościół / związek wyznaniowy — rejestr poza KRS",
        "training" to "Instytucja szkoleniowa — rejestr poza KRS",
        "legalUnit" to "Jednostka lokalna osoby prawnej — REGON",
        "naturalUnit" to "Jednostka lokalna osoby fizycznej — REGON",
        "soleTrader" to "Firma osoby fizycznej — CEIDG / REGON"
    )
    val fieldSets = mapOf(
        "company" to listOf(
            Triple("registryCompanyName", "Pełna firma spółki", "Nazwa zgodna z odpisem"),
            Triple("registryCompanyKrs", "Numer KRS", "0000000000"),
            Triple("registryCompanyNip", "NIP", "0000000000"),
            Triple("registryCompanyRegon", "REGON", "000000000"),
            Triple("registryCompanySeat", "Siedziba", "Miejscowość"),
            Triple("registryCompanyAddress", "Adres siedziby", "Ulica, numer, kod, miejscowość"),
            Triple("registryCompanyCourt", "Sąd rejestrowy", "Nazwa sądu"),
            Triple("registryCompanyDate", "Data wpisu / odpisu", "DD-MM-RRRR"),
            Triple("registryCompanyCapital", "Kapitał zakładowy", "Kwota i waluta"),
            Triple("registryCompanyRepresentation", "Sposób reprezentacji", "Zasady reprezentacji"),
            Triple("registryCompanyBoard", "Zarząd", "Imiona, nazwiska, funkcje"),
            Triple("registryCompanyActivity", "Przedmiot działalności / PKD", "Opis lub kody PKD")
        ),
        "foundation" to listOf(
            Triple("registryFoundationName", "Nazwa fundacji", "Nazwa zgodna z odpisem"),
            Triple("registryFoundationKrs", "Numer KRS", "0000000000"),
            Triple("registryFoundationNip", "NIP", "0000000000"),
            Triple("registryFoundationRegon", "REGON", "000000000"),
            Triple("registryFoundationSeat", "Siedziba", "Miejscowość"),
            Triple("registryFoundationAddress", "Adres", "Ulica, numer, kod, miejscowość"),
            Triple("registryFoundationCourt", "Sąd rejestrowy", "Nazwa sądu"),
            Triple("registryFoundationDate", "Data wpisu / odpisu", "DD-MM-RRRR"),
            Triple("registryFoundationPurpose", "Cele statutowe", "Cele fundacji"),
            Triple("registryFoundationBoard", "Zarząd fundacji", "Imiona, nazwiska, funkcje"),
            Triple("registryFoundationRepresentation", "Sposób reprezentacji", "Zasady reprezentacji"),
            Triple("registryFoundationPublicBenefit", "Status OPP", "Tak / nie / data")
        ),
        "church" to listOf(
            Triple("registryChurchName", "Pełna nazwa kościoła / związku", "Nazwa"),
            Triple("registryChurchRegister", "Nazwa właściwego rejestru", "Rejestr kościołów i innych związków wyznaniowych lub inny właściwy rejestr"),
            Triple("registryChurchNumber", "Numer wpisu / pozycja rejestru", "Numer"),
            Triple("registryChurchAuthority", "Organ prowadzący rejestr", "Nazwa organu"),
            Triple("registryChurchDate", "Data wpisu / zaświadczenia", "DD-MM-RRRR"),
            Triple("registryChurchSeat", "Siedziba", "Miejscowość"),
            Triple("registryChurchAddress", "Adres", "Adres"),
            Triple("registryChurchLegalBasis", "Podstawa prawna / status", "Podstawa"),
            Triple("registryChurchRepresentation", "Osoby uprawnione do reprezentacji", "Imiona, nazwiska, funkcje"),
            Triple("registryChurchDocument", "Dokument źródłowy", "Nazwa i data dokumentu")
        ),
        "training" to listOf(
            Triple("registryTrainingName", "Pełna nazwa instytucji szkoleniowej", "Nazwa"),
            Triple("registryTrainingRegister", "Rejestr / ewidencja", "Np. RIS, BUR lub inny właściwy rejestr"),
            Triple("registryTrainingNumber", "Numer wpisu / identyfikator", "Numer"),
            Triple("registryTrainingAuthority", "Organ / operator rejestru", "Nazwa"),
            Triple("registryTrainingNip", "NIP", "0000000000"),
            Triple("registryTrainingRegon", "REGON", "000000000"),
            Triple("registryTrainingSeat", "Siedziba i adres", "Adres"),
            Triple("registryTrainingDate", "Data wpisu / aktualizacji", "DD-MM-RRRR"),
            Triple("registryTrainingScope", "Zakres działalności szkoleniowej", "Zakres"),
            Triple("registryTrainingAccreditation", "Akredytacje / uprawnienia", "Nazwa, zakres, numer, data"),
            Triple("registryTrainingDocument", "Dokument źródłowy", "Nazwa i data dokumentu")
        ),
        "legalUnit" to listOf(
            Triple("registryLegalUnitParentName", "Nazwa osoby prawnej — jednostki nadrzędnej", "Pełna nazwa"),
            Triple("registryLegalUnitParentKrs", "KRS jednostki nadrzędnej (jeśli dotyczy)", "0000000000"),
            Triple("registryLegalUnitParentRegon", "REGON jednostki nadrzędnej", "000000000"),
            Triple("registryLegalUnitName", "Nazwa jednostki lokalnej", "Nazwa oddziału / zakładu / placówki"),
            Triple("registryLegalUnitRegon", "REGON jednostki lokalnej", "000000000"),
            Triple("registryLegalUnitNip", "NIP jednostki lokalnej (jeśli nadany)", "0000000000"),
            Triple("registryLegalUnitType", "Rodzaj jednostki lokalnej", "Oddział, zakład, placówka, filia"),
            Triple("registryLegalUnitAddress", "Adres jednostki lokalnej", "Ulica, numer, kod, miejscowość"),
            Triple("registryLegalUnitStart", "Data rozpoczęcia działalności", "DD-MM-RRRR"),
            Triple("registryLegalUnitEnd", "Data zakończenia działalności (jeśli dotyczy)", "DD-MM-RRRR"),
            Triple("registryLegalUnitActivity", "Przeważający rodzaj działalności / PKD", "Kod i opis"),
            Triple("registryLegalUnitContact", "Dane kontaktowe", "Telefon, e-mail, strona")
        ),
        "naturalUnit" to listOf(
            Triple("registryNaturalUnitPerson", "Imię i nazwisko osoby fizycznej", "Dane osoby prowadzącej"),
            Triple("registryNaturalUnitParentRegon", "REGON podmiotu nadrzędnego (jeśli dotyczy)", "000000000"),
            Triple("registryNaturalUnitName", "Nazwa jednostki lokalnej", "Nazwa placówki / zakładu"),
            Triple("registryNaturalUnitRegon", "REGON jednostki lokalnej", "000000000"),
            Triple("registryNaturalUnitNip", "NIP (jeśli nadany)", "0000000000"),
            Triple("registryNaturalUnitType", "Rodzaj jednostki lokalnej", "Zakład, placówka, punkt"),
            Triple("registryNaturalUnitAddress", "Adres jednostki lokalnej", "Ulica, numer, kod, miejscowość"),
            Triple("registryNaturalUnitStart", "Data rozpoczęcia działalności", "DD-MM-RRRR"),
            Triple("registryNaturalUnitEnd", "Data zakończenia działalności (jeśli dotyczy)", "DD-MM-RRRR"),
            Triple("registryNaturalUnitActivity", "Rodzaj działalności / PKD", "Kod i opis"),
            Triple("registryNaturalUnitContact", "Dane kontaktowe", "Telefon, e-mail, strona")
        ),
        "soleTrader" to listOf(
            Triple("registrySoleTraderName", "Firma przedsiębiorcy", "Imię i nazwisko oraz ewentualne dodatki"),
            Triple("registrySoleTraderFirstName", "Imię", "Imię"),
            Triple("registrySoleTraderLastName", "Nazwisko", "Nazwisko"),
            Triple("registrySoleTraderNip", "NIP", "0000000000"),
            Triple("registrySoleTraderRegon", "REGON", "000000000"),
            Triple("registrySoleTraderCeidg", "Identyfikator / wpis CEIDG", "Numer lub identyfikator"),
            Triple("registrySoleTraderStatus", "Status działalności", "Aktywna, zawieszona, zakończona"),
            Triple("registrySoleTraderAddress", "Adres do doręczeń", "Adres"),
            Triple("registrySoleTraderPlace", "Stałe miejsce wykonywania działalności", "Adres lub informacja o braku stałego miejsca"),
            Triple("registrySoleTraderStart", "Data rozpoczęcia działalności", "DD-MM-RRRR"),
            Triple("registrySoleTraderSuspension", "Data zawieszenia / wznowienia", "Daty"),
            Triple("registrySoleTraderEnd", "Data zakończenia działalności", "DD-MM-RRRR"),
            Triple("registrySoleTraderActivity", "Przeważający rodzaj działalności / PKD", "Kod i opis"),
            Triple("registrySoleTraderProxy", "Pełnomocnik / prokurent (jeśli wpisany)", "Imię, nazwisko, zakres umocowania"),
            Triple("registrySoleTraderContact", "Dane kontaktowe", "Telefon, e-mail, strona")
        )
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("‹  Menu główne", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 5.dp))
        Text("Odpis z rejestru podmiotów", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text(if (editable) "Wprowadzanie i aktualizacja danych podmiotów. Wybierz rodzaj podmiotu i uzupełnij dane na podstawie właściwego dokumentu lub rejestru." else "Podgląd zapisanych danych identyfikacyjnych i rejestrowych podmiotów. Wybierz kafelek, aby wyświetlić szczegóły.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF2EC))) {
            Text(if (editable) "Wpisy są przechowywane lokalnie jako dane wprowadzone przez użytkownika. Podaj źródło i datę sprawdzenia." else "Dane zapisane w ustawieniach. W razie potrzeby porównaj je z właściwym rejestrem; aplikacja nie pobiera urzędowego odpisu.",
                Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall)
        }
        if (selectedEntity == null) {
            Text("Wybierz rodzaj podmiotu", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth().height(440.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(sections) { (key, label) ->
                    Card(
                        modifier = Modifier.fillMaxWidth().height(142.dp).clickable { selectedEntity = key },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                            Text(label, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium)
                            Text("Otwórz dokument  ›", color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            val entityKey = selectedEntity!!
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹  Wszystkie rodzaje podmiotów", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { selectedEntity = null }.padding(vertical = 5.dp))
            }
            val entityTitle = sections.first { it.first == entityKey }.second
            val entityFields = fieldSets[entityKey].orEmpty()
            val entityValues = entityFields.associate { (key, label, _) -> label to fields[key].orEmpty() } +
                mapOf(
                    "Źródło danych / adres rejestru" to fields["registry_${entityKey}_source"].orEmpty(),
                    "Data sprawdzenia" to fields["registry_${entityKey}_checked"].orEmpty(),
                    "Data sporządzenia dokumentu" to fields["registry_${entityKey}_documentDate"].orEmpty()
                )
            Text(entityTitle, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!editable) {
                val previewSettings = rememberLegitimacyPreviewSettings("entity").value.copy(visibleFieldsConfigured = false)
                val previewFields = entityValues.entries.take(12).mapIndexed { index, entry ->
                    Triple("registryField_$index", entry.key.uppercase(), entry.value.ifBlank { "—" })
                }
                UnifiedCredentialCard(
                    documentKey = "entity",
                    title = entityTitle.uppercase(),
                    subtitle = "PODGLĄD DANYCH REJESTROWYCH",
                    holderName = entityFields.firstOrNull()?.let { fields[it.first].orEmpty() }.orEmpty().ifBlank { "DANE PODMIOTU" },
                    fields = previewFields,
                    settings = previewSettings
                )
            }
            entityFields.forEach { (key, label, placeholder) ->
                if (editable) DemoDataField(key, label, fields, placeholder)
                else RegistryReadOnlyField(label, fields[key])
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
            Text("Źródło i kontrola aktualności", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            if (editable) {
                DemoDataField("registry_${entityKey}_source", "Źródło danych / adres rejestru", fields, "Adres strony lub nazwa dokumentu")
                DemoDataField("registry_${entityKey}_checked", "Data sprawdzenia", fields, "DD-MM-RRRR")
                DemoDataField("registry_${entityKey}_documentDate", "Data sporządzenia odpisu / dokumentu", fields, "DD-MM-RRRR")
                DemoDataField("registry_${entityKey}_notes", "Uwagi", fields, "Informacje uzupełniające")
                Button(onClick = {
                    runCatching { DemoIdentityStore.save(context, fields.toMap()) }
                        .onSuccess { status = "Zapisano i zabezpieczono dane." }
                        .onFailure { status = "Nie udało się zapisać danych: ${it.message}" }
                }, modifier = Modifier.fillMaxWidth()) { Text("Zapisz dane podmiotu") }
                if (status.isNotBlank()) Text(status, color = if (status.startsWith("Zapisano")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            } else {
                RegistryReadOnlyField("Źródło danych / adres rejestru", fields["registry_${entityKey}_source"])
                RegistryReadOnlyField("Data sprawdzenia", fields["registry_${entityKey}_checked"])
                RegistryReadOnlyField("Data sporządzenia odpisu / dokumentu", fields["registry_${entityKey}_documentDate"])
                RegistryReadOnlyField("Uwagi", fields["registry_${entityKey}_notes"])
            }
            DocumentPdfExportButton(entityTitle, entityValues)
        }
    }
}

@Composable
private fun RegistryReadOnlyField(label: String, value: String?) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        Text(value?.takeIf { it.isNotBlank() } ?: "Brak zapisanego wpisu", color = if (value.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (value.isNullOrBlank()) FontWeight.Normal else FontWeight.SemiBold)
    }
}

@Composable
private fun AdditionalInformationSection(
    title: String,
    fields: MutableMap<String, String>,
    prefix: String,
    explanation: String
) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F5F8)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, modifier = Modifier.weight(1f).padding(start = 9.dp),
                    color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall)
                Text(if (expanded) "Zwiń" else "Rozwiń", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            if (expanded) {
                if (explanation.isNotBlank()) Text(explanation, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall)
                DemoDataField("${prefix}Source", "Źródło danych / dokument źródłowy", fields)
                DemoDataField("${prefix}LegalBasis", "Podstawa prawna / regulaminowa", fields)
                DemoDataField("${prefix}VerifiedAt", "Data ostatniej weryfikacji danych", fields, "DD-MM-RRRR")
                DemoDataField("${prefix}VerifiedBy", "Podmiot / osoba potwierdzająca dane", fields)
                DemoDataField("${prefix}Notes", "Adnotacje i informacje uzupełniające", fields)
                Text(
                    "Informacje dodatkowe uzupełniają zapis danych o źródło, podstawę i datę weryfikacji.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun DemoDataField(
    key: String,
    label: String,
    fields: MutableMap<String, String>,
    placeholder: String = "Wpisz dane",
    storageKey: String = key
) {
    val binding = LocalCredentialFieldVisibility.current
    val settings = binding?.settings?.value
    val selectableKeys = binding?.let { credentialFieldOptions(it.documentKey).map { option -> option.first }.toSet() }.orEmpty()
    val side = settings?.let {
        credentialFieldSide(key, it.visibleFieldsConfigured, it.visibleFields, it.fieldSides)
    } ?: CREDENTIAL_FIELD_FRONT
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = fields[storageKey] ?: "",
            onValueChange = { updated ->
                fields[storageKey] = if (isIsoDateField(key, label, placeholder)) formatIsoDateInput(updated) else updated
            },
            modifier = Modifier.weight(1f),
            label = { Text(label) },
            placeholder = { Text(if (isIsoDateField(key, label, placeholder)) isoDateInputPlaceholder(placeholder) else placeholder) },
            singleLine = true
        )
        if (binding != null && binding.documentKey.isNotBlank() && key in selectableKeys) {
            DocumentFieldSideSelector(side) { target ->
                val current = binding.settings.value
                val updated = current.copy(
                    fieldSides = current.fieldSides + (key to target),
                    visibleFields = if (target == CREDENTIAL_FIELD_HIDDEN) current.visibleFields - key else current.visibleFields + key,
                    visibleFieldsConfigured = true
                )
                LegitimacyPreviewSettingsStore.save(context, binding.documentKey, updated)
                binding.settings.value = updated
            }
        }
    }
}


/** Recovery snapshot uses the existing archive collection, without the vCard wire format. */
internal fun collectAutomaticRecoveryFields(context: Context): Map<String, String> {
    val groupConfiguration = loadDocumentGroupConfiguration(context)
    val catalogManifest = org.json.JSONArray().apply {
        documentDisplayOptions.distinctBy { it.first }.forEach { (id, title, _) ->
            put(org.json.JSONObject().apply {
                put("id", id)
                put("title", title)
                put("group", groupConfiguration.assignments[id] ?: documentVisibilityGroup(id))
            })
        }
    }.toString()
    val placements = loadDocumentPlacements(context)
    val allCatalogPlacements = documentDisplayOptions.distinctBy { it.first }.associate { (id, _, _) ->
        id to (placements[id] ?: if (id == "identity") "dashboard" else "hidden")
    }
    val profile = DemoIdentityStore.loadStrict(context)
    val snapshot = profile +
        LegitimacyPreviewSettingsStore.exportAll(context) +
        allCatalogPlacements.mapKeys { "dp_${it.key}" } +
        mapOf(
            "documentCatalogManifest" to catalogManifest,
            "documentCatalogGroupOrder" to org.json.JSONArray(groupConfiguration.groups).toString(),
            "documentGroupConfiguration" to exportDocumentGroupConfiguration(context),
            "documentEditorSchemaVersion" to DOCUMENT_EDITOR_SCHEMA_VERSION,
            "churchDocumentArchive" to ChurchDocumentStore.exportArchive(context),
            "familyEntityDocumentArchive" to FamilyEntityDocumentStore.exportArchive(context),
            "officialDocumentArchive" to OfficialDocumentStore.exportArchive(context),
            "signedPdfArchive" to exportSignedPdfArchive(context),
            "brandAssetArchive" to DocumentBrandStore.exportArchive(context),
            "professionalQualificationArchive" to exportProfessionalQualificationArchive(context),
            "familyHealthArchive" to exportFamilyHealthArchive(context),
            "medicalHistoryArchive" to exportMedicalHistoryArchive(context),
            "importedAttachmentArchive" to pl.gov.obywatel.android.data.ImportedDocumentStore.exportArchive(context),
            "originalAttachmentArchive" to exportOriginalAttachmentArchive(context),
            "identityDocumentsArchive" to pl.gov.obywatel.android.ui.identity.exportIdentityDocumentsArchive(context),
            "localRegistryArchive" to pl.gov.obywatel.android.ui.registry.exportLocalRegistryArchive(context),
            "activityHistoryArchive" to exportActivityHistoryArchive(context)
        )
    require(snapshot.isNotEmpty()) {
        "Brak danych do eksportu. Najpierw uzupełnij i zapisz dane w ustawieniach."
    }
    val pin = requireNotNull(LocalAccessCredentialStore.archivePin(context)) { "Potwierdź aktualny PIN w aplikacji (1–8 cyfr)." }
    return snapshot + mapOf(
        LocalAccessCredentialStore.ARCHIVE_PIN to pin,
        "recoveryProfileArchive" to org.json.JSONObject(profile).toString(),
        "privateSourceRecordArchive" to PrivateSourceRecordStore.exportArchive(context),
        "applicationAppearanceArchive" to RecoveryAppearanceCodec.encode(ApplicationAppearanceStore.load(context))
    )
}

internal object DemoIdentityStore {
    private const val KEY_ALIAS = "obywatel_demo_identity_aes"
    private const val FILE_NAME = "identity_profile.enc"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"

    fun load(context: Context): Map<String, String> = runCatching { loadStrict(context) }.getOrElse { emptyMap() }

    @Synchronized
    fun loadStrict(context: Context): Map<String, String> {
        val file = File(context.noBackupFilesDir, FILE_NAME)
        val atomic = android.util.AtomicFile(file)
        val encrypted = try {
            atomic.readFully()
        } catch (missing: java.io.FileNotFoundException) {
            if (file.exists() || File(file.path + ".bak").exists()) throw missing
            return emptyMap()
        }
        require(encrypted.size > 12) { "Nieprawidłowy zaszyfrowany plik profilu." }
        val iv = encrypted.copyOfRange(0, 12)
        val ciphertext = encrypted.copyOfRange(12, encrypted.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getExistingKey(), GCMParameterSpec(128, iv))
        val json = JSONObject(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
        val result = mutableMapOf<String, String>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            require(isValidProfileFieldKey(key)) { "Nieprawidłowa nazwa pola profilu." }
            require(!json.isNull(key)) { "Pole profilu zawiera wartość pustą typu null." }
            result[key] = json.getString(key)
        }
        return result
    }

    @Synchronized
    fun save(context: Context, values: Map<String, String>) {
        require(values.keys.all(::isValidProfileFieldKey)) { "Nieprawidłowa nazwa pola profilu." }
        val json = JSONObject()
        values.forEach { (key, value) -> json.put(key, value) }
        val file = File(context.noBackupFilesDir, FILE_NAME)
        val hasProfile = file.exists() || File(file.path + ".bak").exists()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, if (hasProfile) getExistingKey() else getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8))
        val target = android.util.AtomicFile(file)
        val stream = target.startWrite()
        try {
            stream.write(encrypted)
            target.finishWrite(stream)
        } catch (failure: Exception) {
            target.failWrite(stream)
            throw failure
        }
        check(target.readFully().contentEquals(encrypted)) {
            "Nie udało się potwierdzić atomowego zapisu profilu."
        }
        runCatching { AutomaticRecoveryStore.request(context) }
    }

    private fun getExistingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            ?: error("Brak klucza szyfrowania istniejącego profilu. Nie nadpisano danych.")
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
