package com.coafina.glamscanner.utils

import android.content.Context
import android.widget.Toast
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

object MuseumQRScanner {

    /**
     * Inicia el escáner de código QR nativo de Google Play Services.
     * Funciona sin requerir permisos de cámara en tiempo de ejecución
     * y ofrece visor con auto-zoom y linterna integrada.
     */
    fun startScan(
        context: Context,
        onSuccess: (String) -> Unit,
        onCanceled: () -> Unit = {},
        onFailure: (Exception) -> Unit = { e ->
            Toast.makeText(context, "Error al escanear QR: ${e.localizedMessage ?: "Cámara no disponible"}", Toast.LENGTH_SHORT).show()
        }
    ) {
        try {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build()

            val scanner = GmsBarcodeScanning.getClient(context, options)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val rawValue = barcode.rawValue?.trim().orEmpty()
                    if (rawValue.isNotBlank()) {
                        onSuccess(rawValue)
                    } else {
                        Toast.makeText(context, "Código QR vacío o no legible", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnCanceledListener {
                    onCanceled()
                }
                .addOnFailureListener { exception ->
                    onFailure(exception)
                }
        } catch (e: Exception) {
            onFailure(e)
        }
    }
}
