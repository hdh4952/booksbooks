package com.example.booksbooks.ui.add

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

object BarcodeImageScanner {

    private val scanner by lazy {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8)
                .build()
        )
    }

    fun scan(
        context: Context,
        uri: Uri,
        onResult: (String?) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        try {
            val input = InputImage.fromFilePath(context, uri)
            scanner.process(input)
                .addOnSuccessListener { codes ->
                    onResult(codes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue)
                }
                .addOnFailureListener(onError)
        } catch (t: Throwable) {
            onError(t)
        }
    }
}
