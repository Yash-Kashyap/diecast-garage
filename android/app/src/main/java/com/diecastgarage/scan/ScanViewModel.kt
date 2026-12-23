package com.diecastgarage.scan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.diecastgarage.net.AuthClient
import com.diecastgarage.net.NetError
import com.diecastgarage.net.NetException
import com.diecastgarage.net.ScanApi
import com.diecastgarage.net.ScanResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

sealed interface ScanState {
    /** Camera is live and waiting for a barcode or a photo. */
    data object Ready : ScanState
    data class Working(val step: String) : ScanState
    data class Done(val result: ScanResult) : ScanState
    data class Failed(val error: NetError?, val canRetryWithPhoto: Boolean) : ScanState
}

class ScanViewModel(app: Application) : AndroidViewModel(app) {
    private val api = ScanApi(AuthClient(app))
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private val _state = MutableStateFlow<ScanState>(ScanState.Ready)
    val state: StateFlow<ScanState> = _state

    /** Barcode seen by the live preview, sent along with the photo if the person takes one. */
    private var lastBarcode: String? = null
    private var job: Job? = null

    /** The last barcode looked up, so the same code still in frame doesn't re-trigger straight after "scan again". */
    private var recentBarcode: String? = null
    private var recentBarcodeAt = 0L

    /** Back to the live camera. Also cancels any scan still in flight so its result can't appear later. */
    fun reset() {
        job?.cancel()
        lastBarcode = null
        _state.value = ScanState.Ready
    }

    /** The live preview found a barcode: look it up straight away, no photo needed. */
    fun onBarcode(value: String) {
        if (_state.value !is ScanState.Ready) return
        val now = System.currentTimeMillis()
        if (value == recentBarcode && now - recentBarcodeAt < 10_000) return
        recentBarcode = value
        recentBarcodeAt = now
        lastBarcode = value
        _state.value = ScanState.Working("Looking up barcode")
        job = viewModelScope.launch {
            run(jpeg = null, ocr = "", barcode = value, canRetryWithPhoto = true)
        }
    }

    /** The person took a photo: read the printed text on-device, then send photo, text and any barcode. */
    fun onPhoto(jpegFromCamera: ByteArray, rotationDegrees: Int) {
        if (_state.value !is ScanState.Ready) return
        _state.value = ScanState.Working("Reading the card")
        job = viewModelScope.launch {
            val photo = withContext(Dispatchers.Default) { preparePhoto(jpegFromCamera, rotationDegrees) }
            if (photo == null) {
                _state.value = ScanState.Failed(null, canRetryWithPhoto = true)
                return@launch
            }
            val ocr = recognise(photo)
            photo.bitmap.recycle()
            _state.value = ScanState.Working("Finding your car")
            run(jpeg = photo.jpeg, ocr = ocr, barcode = lastBarcode, canRetryWithPhoto = true)
        }
    }

    private suspend fun run(jpeg: ByteArray?, ocr: String, barcode: String?, canRetryWithPhoto: Boolean) {
        _state.value = try {
            ScanState.Done(api.scan(jpeg, ocr, barcode))
        } catch (e: NetException) {
            ScanState.Failed(e.error, canRetryWithPhoto)
        } catch (e: Exception) {
            ScanState.Failed(NetError.Server, canRetryWithPhoto)
        }
    }

    /** On-device text recognition. Any failure just means "no text": the Worker can still use the photo. */
    private suspend fun recognise(photo: PreparedPhoto): String = suspendCoroutine { cont ->
        recognizer.process(InputImage.fromBitmap(photo.bitmap, 0))
            .addOnSuccessListener { cont.resume(it.text) }
            .addOnFailureListener { cont.resume("") }
    }

    override fun onCleared() {
        recognizer.close()
    }
}
