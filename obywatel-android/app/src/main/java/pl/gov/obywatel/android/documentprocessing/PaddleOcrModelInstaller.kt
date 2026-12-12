// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: CC0-1.0

package pl.gov.obywatel.android.documentprocessing

import android.content.Context
import com.paddle.ocr.EngineConfig
import com.paddle.ocr.PaddleOCR
import com.paddle.ocr.PaddleOCRConfig
import com.paddle.ocr.util.OpenCVUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import pl.gov.obywatel.android.DiagnosticComponent
import pl.gov.obywatel.android.DiagnosticProtocol
import pl.gov.obywatel.android.DiagnosticStage
import pl.gov.obywatel.android.observeCommunication

/**
 * Installs the optional PP-OCRv6 small model into app-private storage.
 *
 * ONNX weights are pinned to RapidOCR v3.10.0 and verified by SHA-256.
 * The recognition YAML is fetched from an immutable PaddlePaddle model
 * revision and structurally validated before it can be used by the SDK.
 * No model binaries are packaged in the APK.
 */
internal class PaddleOcrModelInstaller(
    context: Context,
    private val client: OkHttpClient = defaultClient()
) {
    private val modelDirectory = File(context.applicationContext.filesDir, "ocr/ppocrv6-small")

    data class InstalledModels(
        val detection: File,
        val recognition: File,
        val recognitionConfig: File
    )

    suspend fun install(): InstalledModels = withContext(Dispatchers.IO) {
        observeCommunication(DiagnosticComponent.OCR, DiagnosticProtocol.LOCAL, DiagnosticStage.OCR_MODEL_INSTALL) { installModels() }
    }

    private fun installModels(): InstalledModels {
        if (!modelDirectory.exists() && !modelDirectory.mkdirs()) {
            error("Nie można utworzyć katalogu modeli OCR.")
        }
        val detection = downloadVerified(
            DETECTION_URL,
            DETECTION_SHA256,
            File(modelDirectory, "detection.onnx"),
            MAX_MODEL_BYTES
        )
        val recognition = downloadVerified(
            RECOGNITION_URL,
            RECOGNITION_SHA256,
            File(modelDirectory, "recognition.onnx"),
            MAX_MODEL_BYTES
        )
        val config = downloadConfig(
            RECOGNITION_CONFIG_URL,
            File(modelDirectory, "recognition.yml")
        )
        return InstalledModels(detection, recognition, config)
    }

    suspend fun installedModels(): InstalledModels? = withContext(Dispatchers.IO) {
        val detection = File(modelDirectory, "detection.onnx")
        val recognition = File(modelDirectory, "recognition.onnx")
        val config = File(modelDirectory, "recognition.yml")
        if (!isVerified(detection, DETECTION_SHA256) ||
            !isVerified(recognition, RECOGNITION_SHA256) ||
            !isValidConfig(config)
        ) null else InstalledModels(detection, recognition, config)
    }

    suspend fun createRecognizer(): PaddleOcrTextRecognizerEngine = withContext(Dispatchers.IO) {
        val models = installedModels()
            ?: throw IllegalStateException("Najpierw pobierz i zainstaluj modele PP-OCRv6.")
        observeCommunication(DiagnosticComponent.OCR, DiagnosticProtocol.LOCAL, DiagnosticStage.OCR_MODEL_INIT) {
        check(OpenCVUtils.init(modelContext)) { "Nie udało się uruchomić biblioteki OpenCV." }
        val sdk = PaddleOCR.createFromFiles(
            context = modelContext,
            config = PaddleOCRConfig(
                detLimitSideLen = 736,
                detLimitType = "max",
                detMaxSideLimit = 1800,
                recBatchSize = 1
            ),
            engineConfig = EngineConfig(numThreads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)),
            detModelFile = models.detection,
            recModelFile = models.recognition,
            recConfigFile = models.recognitionConfig
        )
        PaddleOcrTextRecognizerEngine(sdk)
        }
    }

    private val modelContext: Context = context.applicationContext

    private fun downloadVerified(
        url: String,
        expectedSha256: String,
        destination: File,
        maxBytes: Long
    ): File {
        if (isVerified(destination, expectedSha256)) return destination
        val temporary = File(destination.parentFile, destination.name + ".part")
        temporary.delete()
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Pobranie modelu OCR nie powiodło się: HTTP ${response.code}." }
            val body = response.body ?: error("Serwer nie zwrócił danych modelu OCR.")
            val declaredLength = body.contentLength()
            require(declaredLength == -1L || declaredLength in 1..maxBytes) { "Model OCR ma nieprawidłowy lub zbyt duży rozmiar." }
            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            try {
                body.byteStream().use { input ->
                    FileOutputStream(temporary).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= maxBytes) { "Pobrany model OCR przekracza limit rozmiaru." }
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                        }
                        output.fd.sync()
                    }
                }
                require(declaredLength < 0L || total == declaredLength) { "Pobrany model OCR jest niekompletny." }
                val actual = digest.digest().toHex()
                require(actual.equals(expectedSha256, ignoreCase = true)) {
                    "Suma kontrolna modelu OCR jest nieprawidłowa."
                }
                replaceAtomically(temporary, destination)
            } catch (failure: Throwable) {
                temporary.delete()
                throw failure
            }
        }
        return destination
    }

    private fun downloadConfig(url: String, destination: File): File {
        if (isValidConfig(destination)) return destination
        val temporary = File(destination.parentFile, destination.name + ".part")
        temporary.delete()
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Pobranie konfiguracji OCR nie powiodło się: HTTP ${response.code}." }
            val body = response.body ?: error("Serwer nie zwrócił konfiguracji OCR.")
            val declaredLength = body.contentLength()
            require(declaredLength == -1L || declaredLength in 1..MAX_CONFIG_BYTES) { "Konfiguracja OCR ma nieprawidłowy rozmiar." }
            try {
                body.byteStream().use { input ->
                    FileOutputStream(temporary).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= MAX_CONFIG_BYTES) { "Konfiguracja OCR przekracza limit rozmiaru." }
                            output.write(buffer, 0, count)
                        }
                        output.fd.sync()
                        require(declaredLength < 0L || total == declaredLength) { "Konfiguracja OCR jest niekompletna." }
                    }
                }
                require(isValidConfig(temporary)) { "Konfiguracja modelu OCR ma nieoczekiwany format." }
                replaceAtomically(temporary, destination)
            } catch (failure: Throwable) {
                temporary.delete()
                throw failure
            }
        }
        return destination
    }

    private fun isVerified(file: File, expectedSha256: String): Boolean =
        file.isFile && file.length() in 1..MAX_MODEL_BYTES &&
            sha256(file).equals(expectedSha256, ignoreCase = true)

    private fun isValidConfig(file: File): Boolean {
        if (!file.isFile || file.length() !in 1..MAX_CONFIG_BYTES) return false
        val content = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return false
        return content.contains("PostProcess:") &&
            content.contains("character_dict:") &&
            content.contains("PP-OCRv6")
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

    private fun replaceAtomically(source: File, destination: File) {
        try {
            java.nio.file.Files.move(
                source.toPath(),
                destination.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE
            )
        } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
            if (!source.renameTo(destination)) {
                destination.delete()
                check(source.renameTo(destination)) { "Nie można zapisać modelu OCR." }
            }
        }
    }

    private companion object {
        const val MAX_MODEL_BYTES = 128L * 1024L * 1024L
        const val MAX_CONFIG_BYTES = 512L * 1024L
        const val DETECTION_SHA256 = "090f04abcd9d9a7498bc4ebf677e4cb9bdce1fe4197ddb7e529f1ef44e1ff94f"
        const val RECOGNITION_SHA256 = "6f327246b50388f3c176ae304bd95767ea6dc0c9ae92153ef8cbe210b3c14884"
        const val DETECTION_URL = "https://www.modelscope.cn/models/RapidAI/RapidOCR/resolve/v3.10.0/onnx/PP-OCRv6/det/PP-OCRv6_det_small.onnx"
        const val RECOGNITION_URL = "https://www.modelscope.cn/models/RapidAI/RapidOCR/resolve/v3.10.0/onnx/PP-OCRv6/rec/PP-OCRv6_rec_small.onnx"
        const val RECOGNITION_CONFIG_URL = "https://huggingface.co/PaddlePaddle/PP-OCRv6_small_rec_onnx/resolve/b8f84f0/inference.yml"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.MINUTES)
            .build()
    }
}
