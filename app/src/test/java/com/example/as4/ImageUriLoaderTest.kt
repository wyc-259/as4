package com.example.as4

import com.example.as4.photo.ImageMetadata
import com.example.as4.photo.ImageUriLoader
import com.example.as4.photo.PixelSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageUriLoaderTest {

    @Test
    fun calculateTargetSize_keepsSmallImageUnchanged() {
        assertEquals(
            PixelSize(800, 600),
            ImageUriLoader.calculateTargetSize(800, 600, 2048)
        )
    }

    @Test
    fun calculateTargetSize_scalesLandscapeProportionally() {
        assertEquals(
            PixelSize(2048, 1024),
            ImageUriLoader.calculateTargetSize(4096, 2048, 2048)
        )
    }

    @Test
    fun calculateTargetSize_scalesPortraitProportionally() {
        assertEquals(
            PixelSize(1024, 2048),
            ImageUriLoader.calculateTargetSize(3000, 6000, 2048)
        )
    }

    @Test
    fun calculateTargetSize_clampsMinimumDimensionToOne() {
        val size = ImageUriLoader.calculateTargetSize(10000, 1, 100)
        assertEquals(100, size.width)
        assertEquals(1, size.height)
    }

    @Test
    fun calculateTargetSize_handlesInvalidDimensions() {
        assertEquals(
            PixelSize(1024, 1024),
            ImageUriLoader.calculateTargetSize(0, -5, 1024)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun calculateTargetSize_rejectsNonPositiveLimit() {
        ImageUriLoader.calculateTargetSize(100, 100, 0)
    }

    @Test
    fun calculateInSampleSize_returnsPowerOfTwoWithinBounds() {
        assertEquals(1, ImageUriLoader.calculateInSampleSize(1920, 1080, 2048))
        assertEquals(2, ImageUriLoader.calculateInSampleSize(4000, 3000, 2048))
        assertEquals(4, ImageUriLoader.calculateInSampleSize(8000, 6000, 2048))

        val sample = ImageUriLoader.calculateInSampleSize(5000, 4000, 1024)
        assertTrue(sample > 0 && (sample and (sample - 1)) == 0)
        assertTrue(5000 / sample <= 1024)
        assertTrue(4000 / sample <= 1024)
    }

    @Test
    fun calculateInSampleSize_returnsOneForInvalidDimensions() {
        assertEquals(1, ImageUriLoader.calculateInSampleSize(-1, 0, 2048))
    }

    @Test
    fun formatFileSize_formatsBytesKilobytesAndMegabytes() {
        assertEquals("0 B", ImageUriLoader.formatFileSize(-10))
        assertEquals("512 B", ImageUriLoader.formatFileSize(512))
        assertEquals("2.5 KB", ImageUriLoader.formatFileSize(2560))
        assertEquals("1.50 MB", ImageUriLoader.formatFileSize(1572864))
    }

    @Test
    fun imageMetadata_toSummaryLine_joinsNonBlankFields() {
        val full = ImageMetadata("demo.jpg", "image/jpeg", 2048L)
        assertEquals("demo.jpg · image/jpeg · 2.0 KB", full.toSummaryLine())

        val partial = ImageMetadata("  ", "image/png", null)
        assertEquals("image/png", partial.toSummaryLine())

        val empty = ImageMetadata(null, null, -1L)
        assertEquals("", empty.toSummaryLine())
    }
}
