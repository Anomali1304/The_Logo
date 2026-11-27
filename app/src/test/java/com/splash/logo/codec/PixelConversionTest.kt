package com.splash.logo.codec

import org.junit.Assert.assertEquals
import org.junit.Test

class PixelConversionTest {

  @Test
  fun `round trips BGRA BGR and RGB565 LE byte layouts accurately`() {
    // ARGB: A=0xFF, R=0x20, G=0xA0, B=0xE0
    val argb = IntArray(4) { (0xFF shl 24) or (0x20 shl 16) or (0xA0 shl 8) or 0xE0 }

    // BGRA: [B, G, R, A]
    val bgra = PixelBitmapConverter.argbToRawBytes(argb, PixelFormat.BGRA)
    assertEquals(16, bgra.size)
    assertEquals(0xE0.toByte(), bgra[0])
    assertEquals(0xA0.toByte(), bgra[1])
    assertEquals(0x20.toByte(), bgra[2])
    assertEquals(0xFF.toByte(), bgra[3])
    val decodedBgra = PixelBitmapConverter.rawToArgb(bgra, 2, 2, PixelFormat.BGRA)
    assertEquals(argb[0], decodedBgra[0])

    // BGR: [B, G, R]
    val bgr = PixelBitmapConverter.argbToRawBytes(argb, PixelFormat.BGR)
    assertEquals(12, bgr.size)
    assertEquals(0xE0.toByte(), bgr[0])
    assertEquals(0xA0.toByte(), bgr[1])
    assertEquals(0x20.toByte(), bgr[2])
    val decodedBgr = PixelBitmapConverter.rawToArgb(bgr, 2, 2, PixelFormat.BGR)
    assertEquals(argb[0], decodedBgr[0])

    // RGB565 LE
    val rgb565 = PixelBitmapConverter.argbToRawBytes(argb, PixelFormat.RGB565_LE)
    assertEquals(8, rgb565.size)
    val decoded565 = PixelBitmapConverter.rawToArgb(rgb565, 2, 2, PixelFormat.RGB565_LE)
    val r = (decoded565[0] ushr 16) and 0xFF
    val g = (decoded565[0] ushr 8) and 0xFF
    val b = decoded565[0] and 0xFF
    assertEquals(0x21, r) // 5-bit quantized 0x20 -> (4<<3)|(4>>2) = 0x21
    assertEquals(0xA2, g) // 6-bit quantized 0xA0 -> (40<<2)|(40>>4) = 0xA2
    assertEquals(0xE7, b) // 5-bit quantized 0xE0 -> (28<<3)|(28>>2) = 0xE7
  }
}
