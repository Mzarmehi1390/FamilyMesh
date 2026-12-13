package com.familymesh.app.ui.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.koin.core.context.stopKoin

/**
 * The QR bridge must carry a signed payload losslessly: what one phone draws,
 * the other phone's lens reads back exactly, including Persian text.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QrCodecTest {
    // Robolectric instantiates the manifest's application, which starts Koin;
    // the context is global to this JVM, so each test leaves it shut.
    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun encodeAndReadBackRoundTripsThePayload() {
        val payload = "FMER1.\u0002\u0004vQ7rG2aP8sL1mN4kJ9hD3fE6tY5wR0xZ\n" +
            "eyJyZXF1ZXN0SWQiOiJhYmNkMTIzNCJ9\n" +
            "\u0645\u0646 \u062f\u0631 \u062e\u0627\u0646\u0648\u0627\u062f\u0647\u0020\u0645\u0634\u06a9\u06cc\u0020\u0647\u0633\u062a\u0645"
        val bitmap = QrCodec.encode(payload, 480)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val reader = MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    DecodeHintType.CHARACTER_SET to "UTF-8",
                ),
            )
        }
        val result = reader.decode(
            BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width, bitmap.height, pixels))),
        )
        assertEquals(payload, result.text)
    }
}
