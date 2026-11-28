package com.splash.logo.codec

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class MtkLogoCodecTest {

  private fun createSyntheticLogoImg(
    imagesRaw: List<ByteArray>,
    hdrDelta: Long = 512L,
    totalFileSize: Int = 8192,
  ): ByteArray {
    val n = imagesRaw.size
    val compressed = imagesRaw.map { MtkLogoCodec.deflateZlib(it) }
    val tableHeaderSize = 8L + n.toLong() * 4L
    val offsets = LongArray(n)
    var cursor = tableHeaderSize
    for (i in 0 until n) {
      offsets[i] = cursor
      cursor += compressed[i].size
    }
    val tot = cursor
    val buf = ByteArray(maxOf(totalFileSize, (512L + tot).toInt())) { 0xFF.toByte() }
    // Custom 512-byte header with magic and marker bytes at offset 16..19
    MtkLogoCodec.writeUInt32LE(buf, 0, MtkLogoCodec.MTK_LOGO_MAGIC)
    MtkLogoCodec.writeUInt32LE(buf, 4, tot + hdrDelta)
    buf[16] = 0x4D
    buf[17] = 0x54
    buf[18] = 0x4B
    buf[19] = 0x21

    MtkLogoCodec.writeUInt32LE(buf, 512, n.toLong())
    MtkLogoCodec.writeUInt32LE(buf, 516, tot)
    for (i in 0 until n) {
      MtkLogoCodec.writeUInt32LE(buf, 520 + i * 4, offsets[i])
      System.arraycopy(compressed[i], 0, buf, (512L + offsets[i]).toInt(), compressed[i].size)
    }
    return buf
  }

  @Test
  fun `rejects small file under 600 bytes`() {
    try {
      MtkLogoCodec.parse(ByteArray(599), "bad.img")
      fail("Expected InvalidFileSize")
    } catch (_: MtkLogoException.InvalidFileSize) {
      // expected
    }
  }

  @Test
  fun `rejects invalid magic`() {
    val bytes = ByteArray(1024)
    MtkLogoCodec.writeUInt32LE(bytes, 0, 0x12345678L)
    try {
      MtkLogoCodec.parse(bytes, "bad_magic.img")
      fail("Expected InvalidMagic")
    } catch (_: MtkLogoException.InvalidMagic) {
      // expected
    }
  }

  @Test
  fun `detects common resolutions and pixel formats`() {
    assertEquals(
      ImageSpec(720, 1600, PixelFormat.BGRA, true),
      MtkLogoCodec.detectSpec(720 * 1600 * 4),
    )
    assertEquals(
      ImageSpec(1080, 2400, PixelFormat.BGR, true),
      MtkLogoCodec.detectSpec(1080 * 2400 * 3),
    )
    assertEquals(
      ImageSpec(1080, 2408, PixelFormat.RGB565_LE, true),
      MtkLogoCodec.detectSpec(1080 * 2408 * 2),
    )
    assertEquals(
      ImageSpec(1080, 1920, PixelFormat.RGB565_LE, true),
      MtkLogoCodec.detectSpec(1080 * 1920 * 2),
    )
    assertEquals(
      ImageSpec(720, 1280, PixelFormat.BGRA, true),
      MtkLogoCodec.detectSpec(720 * 1280 * 4),
    )
    assertEquals(
      ImageSpec(720, 1612, PixelFormat.RGB565_LE, true),
      MtkLogoCodec.detectSpec(720 * 1612 * 2),
    )
    assertEquals(
      ImageSpec(1080, 2460, PixelFormat.BGRA, true),
      MtkLogoCodec.detectSpec(1080 * 2460 * 4),
    )
    assertNull(MtkLogoCodec.detectSpec(12345))
  }

  @Test
  fun `filters sensible screen resolutions and rejects tiny sub-assets`() {
    assertTrue(MtkLogoCodec.isSensibleResolution(1080, 2408))
    assertTrue(MtkLogoCodec.isSensibleResolution(1080, 1920))
    assertTrue(MtkLogoCodec.isSensibleResolution(720, 1280))
    assertFalse(MtkLogoCodec.isSensibleResolution(48, 64))
    assertFalse(MtkLogoCodec.isSensibleResolution(240, 320))
    assertFalse(MtkLogoCodec.isSensibleResolution(1080, 40))

    assertTrue(MtkLogoCodec.suggestDimensionCandidates(120 * 160 * 2).isEmpty())
    val candidates = MtkLogoCodec.suggestDimensionCandidates(1080 * 2300 * 4)
    assertTrue(candidates.any { it.width == 1080 && it.height == 2300 })
    assertTrue(candidates.all { MtkLogoCodec.isSensibleResolution(it.width, it.height) })
  }

  @Test
  fun `parses marks boot logos matching zero and preserves hdrDelta`() {
    val img0 = ByteArray(720 * 1600 * 2) { (it % 251).toByte() }
    val img1 = ByteArray(1024) { 0x11 }
    val img2 = img0.copyOf() // identical to #0

    val rawFile = createSyntheticLogoImg(listOf(img0, img1, img2), hdrDelta = 512L, totalFileSize = 65536)
    val parsed = MtkLogoCodec.parse(rawFile, "logo.img")

    assertEquals(3, parsed.entries.size)
    assertEquals(512L, parsed.hdrDelta)
    assertTrue(parsed.entries[0].isBootLogo)
    assertFalse(parsed.entries[1].isBootLogo)
    assertTrue(parsed.entries[2].isBootLogo)
    assertNotNull(parsed.entries[0].spec)
    assertNull(parsed.entries[1].spec)
  }

  @Test
  fun `rebuilds with hdrDelta offset4 update 0xFF padding and 512 trim`() {
    val img0 = ByteArray(4096) { (it * 3).toByte() }
    val img1 = ByteArray(4096) { (it * 7).toByte() }
    val original = createSyntheticLogoImg(listOf(img0, img1), hdrDelta = 1024L, totalFileSize = 16384)
    val parsed = MtkLogoCodec.parse(original, "logo.img")

    val modified0 = ByteArray(4096) { 0x42 }
    val newComp0 = MtkLogoCodec.deflateZlib(modified0)
    val updatedEntries =
      parsed.entries.mapIndexed { idx, e ->
        if (idx == 0) e.copy(compressedBytes = newComp0, isModified = true) else e
      }
    val updatedContainer = parsed.copy(entries = updatedEntries)

    val trimmed = MtkLogoCodec.build(updatedContainer, trimTo512 = true)
    assertEquals(0, trimmed.bytes.size % 512)
    assertTrue(trimmed.bytes.size < 16384)
    assertEquals(trimmed.totNew + 1024L, trimmed.newOffset4)
    assertEquals(trimmed.newOffset4, MtkLogoCodec.readUInt32LE(trimmed.bytes, 4))
    // Preserved custom marker bytes in 512-byte header
    assertEquals(0x4D.toByte(), trimmed.bytes[16])
    assertEquals(0xFF.toByte(), trimmed.bytes.last())

    // Re-parse rebuilt file to verify round-trip
    val reparsed = MtkLogoCodec.parse(trimmed.bytes, "new_logo.img")
    assertEquals(2, reparsed.entries.size)
    assertArrayEquals(modified0, MtkLogoCodec.inflateZlib(reparsed.entries[0].compressedBytes))
    assertArrayEquals(img1, MtkLogoCodec.inflateZlib(reparsed.entries[1].compressedBytes))

    val untrimmed = MtkLogoCodec.build(updatedContainer, trimTo512 = false)
    assertEquals(16384, untrimmed.bytes.size)
  }

  @Test
  fun `rejects rebuild when payload exceeds original file size`() {
    val img0 = ByteArray(256) { 0x01 }
    val original = createSyntheticLogoImg(listOf(img0), hdrDelta = 0L, totalFileSize = 600)
    val parsed = MtkLogoCodec.parse(original, "tiny.img")

    // Incompressible random-like data larger than 600 bytes
    val hugeIncompressible = ByteArray(2048) { ((it * 1103515245 + 12345) ushr 16).toByte() }
    val hugeComp = MtkLogoCodec.deflateZlib(hugeIncompressible)
    val oversized =
      parsed.copy(entries = listOf(parsed.entries[0].copy(compressedBytes = hugeComp)))

    try {
      MtkLogoCodec.build(oversized, trimTo512 = true)
      fail("Expected BuildSizeExceeded")
    } catch (_: MtkLogoException.BuildSizeExceeded) {
      // expected
    }
  }

  @Test
  fun `allows re-editing and expanding a previously trimmed logo img`() {
    val img0 = ByteArray(2048) { 0x11 }
    val original = createSyntheticLogoImg(listOf(img0), hdrDelta = 512L, totalFileSize = 16384)
    val parsedOriginal = MtkLogoCodec.parse(original, "dd_logo.img")
    assertFalse(parsedOriginal.isLikelyTrimmed)

    val trimmedBuild = MtkLogoCodec.build(parsedOriginal, trimTo512 = true)
    val reopenedTrimmed = MtkLogoCodec.parse(trimmedBuild.bytes, "new_logo.img")
    assertTrue(reopenedTrimmed.isLikelyTrimmed)

    // Replace with larger incompressible image that exceeds trimmed file size
    val largerRaw = ByteArray(2048) { ((it * 1103515245 + 12345) ushr 16).toByte() }
    val largerComp = MtkLogoCodec.deflateZlib(largerRaw)
    val reEdited =
      reopenedTrimmed.copy(
        entries =
          listOf(
            reopenedTrimmed.entries[0].copy(compressedBytes = largerComp, isModified = true)
          )
      )

    assertTrue(reEdited.currentPayloadEnd > reopenedTrimmed.originalFileSize.toLong())
    val rebuiltExpanded = MtkLogoCodec.build(reEdited, trimTo512 = true, maxFileSizeBytes = null)
    assertTrue(rebuiltExpanded.bytes.size > reopenedTrimmed.originalFileSize)

    val reparsedExpanded = MtkLogoCodec.parse(rebuiltExpanded.bytes, "new_logo_v2.img")
    assertArrayEquals(largerRaw, MtkLogoCodec.inflateZlib(reparsedExpanded.entries[0].compressedBytes))
  }
}
