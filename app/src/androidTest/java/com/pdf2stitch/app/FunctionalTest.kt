package com.pdf2stitch.app

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class FunctionalTest {

    private lateinit var context: Context
    private lateinit var pdfFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        pdfFile = File(context.cacheDir, "test.pdf")
        if (!pdfFile.exists()) {
            FileOutputStream(pdfFile).use { it.write(createTestPdf()) }
        }
    }

    @Test
    fun testPdfToA4FullPipeline() {
        val uri = Uri.fromFile(pdfFile)
        val densityDpi = 72

        val pages = PdfConverter.convert(context, uri, densityDpi)
        assertTrue("PdfConverter must return at least 1 page", pages.isNotEmpty())
        assertEquals("Test PDF has 3 pages", 3, pages.size)

        for ((i, page) in pages.withIndex()) {
            assertNotNull("Page $i bitmap should not be null", page)
            assertFalse("Page $i bitmap should not be recycled", page.isRecycled)
            assertTrue("Page $i bitmap width > 0", page.width > 0)
            assertTrue("Page $i bitmap height > 0", page.height > 0)
        }

        val highRes = PdfConverter.convertSelected(context, uri, 300, listOf(0, 2))
        assertEquals("Should have 2 selected pages", 2, highRes.size)

        val a4Pages = ImageStitcher.stitchToA4(highRes)
        assertTrue("stitchToA4 must return at least 1 A4 page", a4Pages.isNotEmpty())

        for ((i, page) in a4Pages.withIndex()) {
            assertEquals("A4 page $i width", ImageStitcher.A4_WIDTH, page.width)
            assertEquals("A4 page $i height", ImageStitcher.A4_HEIGHT, page.height)
            assertFalse("A4 page $i should not be recycled", page.isRecycled)
        }

        highRes.forEach { it.recycle() }
        a4Pages.forEach { it.recycle() }
        pages.forEach { it.recycle() }
    }

    @Test
    fun testEmptySelectedReturnsEmpty() {
        val uri = Uri.fromFile(pdfFile)
        val result = PdfConverter.convertSelected(context, uri, 300, emptyList())
        assertTrue("Empty selection should return empty list", result.isEmpty())
    }

    @Test
    fun testStitchSinglePage() {
        val uri = Uri.fromFile(pdfFile)
        val bitmaps = PdfConverter.convertSelected(context, uri, 300, listOf(0))
        val a4Pages = ImageStitcher.stitchToA4(bitmaps)
        assertEquals("Single page should produce 1 A4 page", 1, a4Pages.size)
        bitmaps.forEach { it.recycle() }
        a4Pages.forEach { it.recycle() }
    }

    private fun createTestPdf(): ByteArray {
        val pages = 3
        val sb = StringBuilder()
        sb.append("%PDF-1.4\n")
        sb.append("1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n")
        val kids = (0 until pages).joinToString(" ") { "${3 + it * 2} 0 R" }
        sb.append("2 0 obj<</Type/Pages/Kids[$kids]/Count $pages>>endobj\n")
        for (i in 0 until pages) {
            val text = "Page ${i + 1} of PDF2Stitch Test"
            val stream = "BT /F1 24 Tf 100 700 Td($text)Tj ET"
            sb.append("${3 + i * 2} 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 612 792]/Contents ${4 + i * 2} 0 R/Resources<</Font<</F1 5 0 R>>>>>>endobj\n")
            sb.append("${4 + i * 2} 0 obj<</Length ${stream.length}>>stream$stream endstream endobj\n")
        }
        sb.append("5 0 obj<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>endobj\n")

        val body = sb.toString().toByteArray()
        val offsets = mutableListOf<Int>()
        val pdf = StringBuilder()
        pdf.append("%PDF-1.4\n")
        offsets.add(pdf.length)
        pdf.append("1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n")
        offsets.add(pdf.length)
        pdf.append("2 0 obj<</Type/Pages/Kids[$kids]/Count $pages>>endobj\n")
        for (i in 0 until pages) {
            val text = "Page ${i + 1} of PDF2Stitch Test"
            val stream = "BT /F1 24 Tf 100 700 Td($text)Tj ET"
            offsets.add(pdf.length)
            pdf.append("${3 + i * 2} 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 612 792]/Contents ${4 + i * 2} 0 R/Resources<</Font<</F1 5 0 R>>>>>>endobj\n")
            offsets.add(pdf.length)
            pdf.append("${4 + i * 2} 0 obj<</Length ${stream.length}>>stream$stream endstream endobj\n")
        }
        offsets.add(pdf.length)
        pdf.append("5 0 obj<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>endobj\n")

        val xrefOffset = pdf.length
        val numObjs = offsets.size + 1
        pdf.append("xref\n0 $numObjs\n")
        pdf.append("0000000000 65535 f \n")
        for (off in offsets) {
            pdf.append(String.format("%010d 00000 n \n", off))
        }
        pdf.append("trailer<</Size $numObjs/Root 1 0 R>>\nstartxref\n$xrefOffset\n%%EOF")
        return pdf.toString().toByteArray()
    }
}
