package com.example.ui.components

import android.Manifest
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.EkipTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QRScannerOverlay(
    onQRDetected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var hasCameraPermission by remember { mutableStateOf(false) }

    // Permission handling
    val permissionState = androidx.compose.material3.rememberPermissionState(Manifest.permission.CAMERA)

    DisposableEffect(permissionState.status) {
        if (permissionState.status.isGranted) {
            hasCameraPermission = true
        } else if (permissionState.status.isGranted == false) {
            // Request permission
        }
        onDispose {}
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Camera preview (or placeholder)
        if (hasCameraPermission) {
            CameraPreview(modifier = Modifier.fillMaxSize())
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF111113)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Camera permission required",
                    color = EkipTheme.colors.t3,
                    fontSize = 16.sp
                )
            }
        }

        // Semi-transparent overlay with viewfinder cutout
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val viewfinderSize = minOf(canvasWidth, canvasHeight) * 0.6f
            val left = (canvasWidth - viewfinderSize) / 2f
            val top = (canvasHeight - viewfinderSize) / 2f

            // Draw semi-transparent edges
            // Top
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(0f, 0f),
                size = Size(canvasWidth, top)
            )
            // Bottom
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(0f, top + viewfinderSize),
                size = Size(canvasWidth, canvasHeight - top - viewfinderSize)
            )
            // Left
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(0f, top),
                size = Size(left, viewfinderSize)
            )
            // Right
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(left + viewfinderSize, top),
                size = Size(canvasWidth - left - viewfinderSize, viewfinderSize)
            )

            // Corner decoration (4 colored corners)
            val cornerLength = viewfinderSize * 0.12f
            val strokeWidth = 4f
            val cornerColor = androidx.compose.ui.graphics.Color(0xFF4D96FF)

            // Top-left corner
            drawLine(
                color = cornerColor,
                start = Offset(left, top + cornerLength),
                end = Offset(left, top),
                strokeWidth = strokeWidth
            )
            drawLine(
                color = cornerColor,
                start = Offset(left, top),
                end = Offset(left + cornerLength, top),
                strokeWidth = strokeWidth
            )

            // Top-right corner
            drawLine(
                color = cornerColor,
                start = Offset(left + viewfinderSize - cornerLength, top),
                end = Offset(left + viewfinderSize, top),
                strokeWidth = strokeWidth
            )
            drawLine(
                color = cornerColor,
                start = Offset(left + viewfinderSize, top),
                end = Offset(left + viewfinderSize, top + cornerLength),
                strokeWidth = strokeWidth
            )

            // Bottom-left corner
            drawLine(
                color = cornerColor,
                start = Offset(left, top + viewfinderSize - cornerLength),
                end = Offset(left, top + viewfinderSize),
                strokeWidth = strokeWidth
            )
            drawLine(
                color = cornerColor,
                start = Offset(left, top + viewfinderSize),
                end = Offset(left + cornerLength, top + viewfinderSize),
                strokeWidth = strokeWidth
            )

            // Bottom-right corner
            drawLine(
                color = cornerColor,
                start = Offset(left + viewfinderSize - cornerLength, top + viewfinderSize),
                end = Offset(left + viewfinderSize, top + viewfinderSize),
                strokeWidth = strokeWidth
            )
            drawLine(
                color = cornerColor,
                start = Offset(left + viewfinderSize, top + viewfinderSize - cornerLength),
                end = Offset(left + viewfinderSize, top + viewfinderSize),
                strokeWidth = strokeWidth
            )
        }

        // Close button
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f))
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close scanner",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        // Scanning text
        Text(
            text = "Scan QR Code",
            color = Color.White,
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp)
        )
    }
}

@Composable
private fun CameraPreview(modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            androidx.camera.view.PreviewView(ctx).apply {
                val controller = LifecycleCameraController(ctx).apply {
                    bindToLifecycle(lifecycleOwner)
                }
                // TODO: integrate MLKit BarcodeScanner
                // barcodeScanner.setProcessor(object : BarcodeScanningProcessor {
                //     override fun onBarcodeDetected(barcode: Barcode) {
                //         onQRDetected(barcode.rawValue ?: return)
                //     }
                // })
                this.controller = controller
            }
        }
    )
}
