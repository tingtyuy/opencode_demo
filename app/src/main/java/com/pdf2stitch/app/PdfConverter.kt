package com.pdf2stitch.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri

object PdfConverter {

    fun convert(context: Context, uri: Uri, densityDpi: Int): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        try {
            val fd = context.contentResolver.openFileDescriptor(uri, "r") ?: return bitmaps
            val renderer = PdfRenderer(fd)
            try {
                for (i in 0 until renderer.pageCount) {
                    val page = renderer.openPage(i)
                    try {
                        val width = (page.width * densityDpi / 72f).toInt()
                        val height = (page.height * densityDpi / 72f).toInt()
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bitmap)
                    } finally {
                        page.close()
                    }
                }
            } finally {
                renderer.close()
                fd.close()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return bitmaps
    }

    fun convertSelected(context: Context, uri: Uri, densityDpi: Int, selectedIndices: List<Int>): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        if (selectedIndices.isEmpty()) return bitmaps
        try {
            val fd = context.contentResolver.openFileDescriptor(uri, "r") ?: return bitmaps
            val renderer = PdfRenderer(fd)
            try {
                for (i in selectedIndices.sorted()) {
                    val page = renderer.openPage(i)
                    try {
                        val width = (page.width * densityDpi / 72f).toInt()
                        val height = (page.height * densityDpi / 72f).toInt()
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bitmap)
                    } finally {
                        page.close()
                    }
                }
            } finally {
                renderer.close()
                fd.close()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return bitmaps
    }
}
