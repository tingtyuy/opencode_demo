package com.pdf2stitch.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageStitcherTest {

    @Test
    fun `scaleSize maintains aspect ratio`() {
        val result = ImageStitcher.scaleSize(100, 200, ImageStitcher.A4_WIDTH)
        assertEquals(ImageStitcher.A4_WIDTH, result.width)
        assertEquals(4960, result.height) // 200 * (2480/100)
    }

    @Test
    fun `scaleSize with square image`() {
        val result = ImageStitcher.scaleSize(500, 500, ImageStitcher.A4_WIDTH)
        assertEquals(ImageStitcher.A4_WIDTH, result.width)
        assertEquals(ImageStitcher.A4_WIDTH, result.height)
    }

    @Test
    fun `computePageLayouts empty list returns empty pages`() {
        val pages = ImageStitcher.computePageLayouts(emptyList())
        assertTrue(pages.isEmpty())
    }

    @Test
    fun `computePageLayouts single small image fits one page`() {
        val pages = ImageStitcher.computePageLayouts(
            listOf(ImageStitcher.ScaledSize(2480, 1000))
        )
        assertEquals(1, pages.size)
        assertEquals(1, pages[0].size)
        assertEquals(0, pages[0][0])
    }

    @Test
    fun `computePageLayouts image taller than page splits`() {
        val pages = ImageStitcher.computePageLayouts(
            listOf(ImageStitcher.ScaledSize(2480, 5000))
        )
        assertEquals(1, pages.size)
    }

    @Test
    fun `computePageLayouts two images fitting same page`() {
        val pages = ImageStitcher.computePageLayouts(
            listOf(
                ImageStitcher.ScaledSize(2480, 1500),
                ImageStitcher.ScaledSize(2480, 1500)
            )
        )
        assertEquals(1, pages.size)
        assertEquals(2, pages[0].size)
    }

    @Test
    fun `computePageLayouts two images split across pages`() {
        val pages = ImageStitcher.computePageLayouts(
            listOf(
                ImageStitcher.ScaledSize(2480, 3000),
                ImageStitcher.ScaledSize(2480, 3000)
            )
        )
        assertEquals(2, pages.size)
        assertEquals(1, pages[0].size)
        assertEquals(1, pages[1].size)
    }

    @Test
    fun `computePageLayouts three images 2+1 split`() {
        val pages = ImageStitcher.computePageLayouts(
            listOf(
                ImageStitcher.ScaledSize(2480, 1500),
                ImageStitcher.ScaledSize(2480, 1500),
                ImageStitcher.ScaledSize(2480, 2000)
            )
        )
        assertEquals(2, pages.size)
        assertEquals(2, pages[0].size)
        assertEquals(1, pages[1].size)
    }

    @Test
    fun `computePageLayouts respects custom page height`() {
        val pages = ImageStitcher.computePageLayouts(
            listOf(
                ImageStitcher.ScaledSize(100, 60),
                ImageStitcher.ScaledSize(100, 60)
            ),
            pageWidth = 100,
            pageHeight = 150,
            gap = 10
        )
        assertEquals(1, pages.size)
        assertEquals(2, pages[0].size)
    }

    @Test
    fun `computePageLayouts forces page break when image exceeds remaining space`() {
        val pages = ImageStitcher.computePageLayouts(
            listOf(
                ImageStitcher.ScaledSize(2480, 3400),
                ImageStitcher.ScaledSize(2480, 200)
            )
        )
        assertEquals(2, pages.size)
        assertEquals(0, pages[0][0])
        assertEquals(1, pages[1][0])
    }
}
