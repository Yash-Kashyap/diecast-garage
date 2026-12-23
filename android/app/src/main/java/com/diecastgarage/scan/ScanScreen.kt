package com.diecastgarage.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.diecastgarage.net.NetError
import com.diecastgarage.net.ScanResult
import com.diecastgarage.ui.theme.Ground
import com.diecastgarage.ui.theme.Ink
import com.diecastgarage.ui.theme.Ink2
import com.diecastgarage.ui.theme.OutlineSoft
import com.diecastgarage.ui.theme.SurfaceWhite
import com.diecastgarage.ui.theme.Track
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

/**
 * Full-screen scanner. [onConfirmed] gets the name of the car the person confirmed; [onClose] leaves the scanner.
 */
@Composable
fun ScanScreen(onClose: () -> Unit, onConfirmed: (String) -> Unit, vm: ScanViewModel = viewModel()) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var asked by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        asked = true
    }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }

    val state by vm.state.collectAsStateWithLifecycle()
    val close = { vm.reset(); onClose() }
    BackHandler(onBack = close)
    Box(Modifier.fillMaxSize().background(Ground)) {
        when {
            !granted -> PermissionPanel(
                permanentlyDenied = asked,
                onAsk = { launcher.launch(Manifest.permission.CAMERA) },
                onSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                },
                onClose = close,
            )
            state is ScanState.Done -> ResultPanel(
                result = (state as ScanState.Done).result,
                onConfirm = { name -> vm.reset(); onConfirmed(name) },
                onAgain = vm::reset,
                onClose = close,
            )
            state is ScanState.Failed -> FailedPanel(
                state as ScanState.Failed,
                onAgain = vm::reset,
                onClose = close,
            )
            else -> CameraPanel(
                working = (state as? ScanState.Working)?.step,
                onBarcode = vm::onBarcode,
                onPhoto = vm::onPhoto,
                onClose = close,
            )
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraPanel(
    working: String?,
    onBarcode: (String) -> Unit,
    onPhoto: (ByteArray, Int) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
                .build(),
        )
    }
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    // Callbacks change on every recomposition; the analyzer must always call the newest ones.
    val latestOnBarcode by androidx.compose.runtime.rememberUpdatedState(onBarcode)
    val busy = working != null
    val busyNow by androidx.compose.runtime.rememberUpdatedState(busy)

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(executor) { proxy: ImageProxy ->
                val media = proxy.image
                if (media == null || busyNow) {
                    proxy.close()
                    return@setAnalyzer
                }
                scanner.process(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees))
                    .addOnSuccessListener { codes ->
                        val value = codes.firstNotNullOfOrNull { it.rawValue }
                        if (value != null && !busyNow) ContextCompat.getMainExecutor(context).execute { latestOnBarcode(value) }
                    }
                    .addOnCompleteListener { proxy.close() }
            }
            try {
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture, analysis)
            } catch (_: Exception) {
                // No back camera or it is in use: the preview simply stays blank and the person can close.
            }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { providerFuture.get().unbindAll() }
            executor.shutdown()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        // Framing guide.
        Box(
            Modifier.align(Alignment.Center).fillMaxWidth(0.82f).height(190.dp)
                .border(3.dp, Track.copy(alpha = 0.9f), RoundedCornerShape(16.dp)),
        )

        Row(Modifier.statusBarsPadding().fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close scanner", tint = Color.White) }
            Text("SCAN A CAR", style = MaterialTheme.typography.titleLarge, color = Color.White)
        }

        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 28.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (busy) working!! else "Hold the barcode inside the frame, or take a photo of the car and card.",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 32.dp).padding(bottom = 18.dp),
            )
            if (busy) {
                CircularProgressIndicator(color = Track, modifier = Modifier.size(64.dp))
            } else {
                Box(
                    Modifier.size(72.dp).clip(CircleShape).background(Color.White).border(4.dp, Track, CircleShape)
                        .clickable(onClickLabel = "Take photo") {
                            imageCapture.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        val buffer = image.planes[0].buffer
                                        val bytes = ByteArray(buffer.remaining()).also { buffer.get(it) }
                                        val rotation = image.imageInfo.rotationDegrees
                                        image.close()
                                        onPhoto(bytes, rotation)
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        // Ignore: the person can tap again.
                                    }
                                },
                            )
                        },
                )
            }
        }
    }
}

@Composable
private fun PermissionPanel(permanentlyDenied: Boolean, onAsk: () -> Unit, onSettings: () -> Unit, onClose: () -> Unit) {
    Centered {
        Text("CAMERA NEEDED", style = MaterialTheme.typography.titleLarge, color = Ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "The scanner uses the camera to read a car's barcode and card. Photos are only sent when you take one.",
            style = MaterialTheme.typography.bodyMedium, color = Ink2,
        )
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Allow camera", if (permanentlyDenied) onSettings else onAsk)
        if (permanentlyDenied) {
            Spacer(Modifier.height(8.dp))
            Text("If no prompt appears, open settings and allow Camera.", style = MaterialTheme.typography.bodySmall, color = Ink2)
        }
        Spacer(Modifier.height(8.dp))
        SecondaryButton("Not now", onClose)
    }
}

@Composable
private fun FailedPanel(state: ScanState.Failed, onAgain: () -> Unit, onClose: () -> Unit) {
    val message = when (state.error) {
        NetError.NotConfigured -> "The scanner isn't set up in this build."
        NetError.Network -> "Can't reach the scan service. Check your connection and try again."
        NetError.RateLimited -> "You've used today's scans. Come back tomorrow."
        NetError.TooLarge -> "That photo was too large. Try again."
        NetError.Auth -> "Couldn't sign in to the scan service. Try again in a moment."
        NetError.Server, null -> "Something went wrong reading that. Try again."
    }
    Centered {
        Text("SCAN FAILED", style = MaterialTheme.typography.titleLarge, color = Ink)
        Spacer(Modifier.height(8.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = Ink2)
        Spacer(Modifier.height(20.dp))
        if (state.error != NetError.RateLimited && state.error != NetError.NotConfigured) PrimaryButton("Try again", onAgain)
        Spacer(Modifier.height(8.dp))
        SecondaryButton("Close", onClose)
    }
}

@Composable
private fun ResultPanel(result: ScanResult, onConfirm: (String) -> Unit, onAgain: () -> Unit, onClose: () -> Unit) {
    val match = result.match
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close scanner", tint = Ink) }
            Text("SCAN RESULT", style = MaterialTheme.typography.titleLarge, color = Ink)
        }
        Spacer(Modifier.height(12.dp))

        when (result.notice) {
            "vision_limit" -> Note("Photo matching is busy for today, so this used the barcode and printed text only.")
            "vision_unavailable" -> Note("Photo matching is unavailable right now, so this used the barcode and printed text only.")
            "no_image" -> Note("No photo was sent. Take one if this isn't right.")
        }

        if (match != null) {
            Card {
                Text(
                    when (result.source) {
                        "barcode" -> "MATCHED BY BARCODE"
                        "text" -> "MATCHED BY CARD TEXT"
                        else -> "MATCHED BY PHOTO"
                    },
                    style = MaterialTheme.typography.labelSmall, color = Ink2,
                )
                Spacer(Modifier.height(6.dp))
                Text(match.name.uppercase(), style = MaterialTheme.typography.headlineSmall, color = Ink, fontWeight = FontWeight.Black)
                val facts = listOfNotNull(match.year?.toString(), match.series, match.toyNumber?.let { "No. $it" })
                if (facts.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(facts.joinToString("  ·  "), style = MaterialTheme.typography.bodyMedium, color = Ink2)
                }
                if (result.source == "vision" || result.needsConfirmation) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (result.source == "vision") "A best guess from the photo (${match.confidence}% sure). Please check it."
                        else "Please check this is your car.",
                        style = MaterialTheme.typography.bodySmall, color = Ink2,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            PrimaryButton("Yes, that's it", { onConfirm(match.name) })
            Spacer(Modifier.height(8.dp))
            SecondaryButton(if (result.alternatives.isNotEmpty()) "Not it, scan again" else "Scan again", onAgain)
        } else {
            Card {
                Text("NO MATCH", style = MaterialTheme.typography.titleLarge, color = Ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    result.guess?.let { "It looks like: $it. It isn't in our catalogue yet." }
                        ?: "We couldn't find this car. Try a clearer photo of the car and the card.",
                    style = MaterialTheme.typography.bodyMedium, color = Ink2,
                )
            }
            Spacer(Modifier.height(14.dp))
            PrimaryButton("Scan again", onAgain)
        }

        if (result.alternatives.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            Text("OR PICK THE RIGHT ONE", style = MaterialTheme.typography.labelSmall, color = Ink2)
            Spacer(Modifier.height(8.dp))
            result.alternatives.forEach { alt ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp))
                        .background(SurfaceWhite).border(1.dp, OutlineSoft, RoundedCornerShape(12.dp))
                        .clickable { onConfirm(alt.name) }.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(alt.name, style = MaterialTheme.typography.bodyLarge, color = Ink, fontWeight = FontWeight.Bold)
                    alt.year?.let { Text(it.toString(), style = MaterialTheme.typography.bodyMedium, color = Ink2) }
                }
            }
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SurfaceWhite)
            .border(1.dp, OutlineSoft, RoundedCornerShape(16.dp)).padding(18.dp),
    ) { content() }
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = Ink2, modifier = Modifier.padding(bottom = 12.dp))
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp),
        verticalArrangement = Arrangement.Center,
    ) { content() }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp)).background(Track).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label.uppercase(), style = MaterialTheme.typography.titleMedium, color = Ink) }
}

@Composable
private fun SecondaryButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).border(1.5.dp, Ink, RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label.uppercase(), style = MaterialTheme.typography.titleMedium, color = Ink) }
}
