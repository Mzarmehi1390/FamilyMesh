package com.familymesh.app.ui.qr

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter

/**
 * The QR bridge for the pairing transfers: a signed text block becomes a
 * picture the other phone's camera reads, in place of the copy-paste relay.
 * The payloads themselves do not change — encoding and decoding are all this
 * does.
 */
object QrCodec {
    /**
     * Draws [text] as a square QR bitmap [size] pixels on a side. The text is
     * written as UTF-8: the payloads carry Persian, and ZXing's default
     * ISO-8859-1 would replace every Persian character with a question mark.
     */
    fun encode(text: String, size: Int): Bitmap {
        val matrix = QRCodeWriter().encode(
            text,
            BarcodeFormat.QR_CODE,
            size,
            size,
            mapOf(
                com.google.zxing.EncodeHintType.MARGIN to 2,
                com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8",
            ),
        )
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                pixels[y * width + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}

/**
 * One camera frame: if a QR fills it, [onQrText] carries its text; a frame
 * without a code, or one the camera turned, is simply dropped.
 */
class QrFrameReader : ImageAnalysis.Analyzer {
    var onQrText: ((String) -> Unit)? = null

    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                // The payloads ride UTF-8; the default would mojibake Persian.
                DecodeHintType.CHARACTER_SET to "UTF-8",
            ),
        )
    }

    override fun analyze(image: ImageProxy) {
        try {
            var bitmap = image.toBitmap()
            val rotation = image.imageInfo.rotationDegrees
            if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                bitmap = Bitmap.createBitmap(
                    bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true,
                )
            }
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
            val result = reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
            onQrText?.invoke(result.text)
        } catch (_: Exception) {
        } finally {
            reader.reset()
            image.close()
        }
    }
}
