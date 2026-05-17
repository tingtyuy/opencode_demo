package com.pdf2stitch.app

import android.graphics.Bitmap
import android.graphics.Canvas

object ImageStitcher {

    const val A4_WIDTH = 2480
    const val A4_HEIGHT = 3508
    const val GAP = 20

    data class ScaledSize(val width: Int, val height: Int)

    fun stitchToA4(images: List<Bitmap>): List<Bitmap> {
        if (images.isEmpty()) return emptyList()
        val scaledSizes = images.map { scaleSize(it.width, it.height, A4_WIDTH) }
        val pageLayouts = computePageLayouts(scaledSizes, A4_WIDTH, A4_HEIGHT, GAP)
        return renderPages(images, scaledSizes, pageLayouts)
    }

    fun computePageLayouts(
        scaledSizes: List<ScaledSize>,
        pageWidth: Int = A4_WIDTH,
        pageHeight: Int = A4_HEIGHT,
        gap: Int = GAP
    ): List<List<Int>> {
        val pages = mutableListOf<MutableList<Int>>()
        var currentPage = mutableListOf<Int>()
        var currentY = 0

        for ((i, size) in scaledSizes.withIndex()) {
            if (currentY + size.height > pageHeight) {
                if (currentPage.isNotEmpty()) {
                    pages.add(currentPage)
                }
                currentPage = mutableListOf()
                currentY = 0
            }
            currentPage.add(i)
            currentY += size.height + gap
        }

        if (currentPage.isNotEmpty()) {
            pages.add(currentPage)
        }

        return pages
    }

    private fun renderPages(
        images: List<Bitmap>,
        scaledSizes: List<ScaledSize>,
        pageLayouts: List<List<Int>>
    ): List<Bitmap> {
        return pageLayouts.map { indices ->
            var currentY = 0
            val page = Bitmap.createBitmap(A4_WIDTH, A4_HEIGHT, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(page)
            canvas.drawColor(android.graphics.Color.WHITE)
            for (i in indices) {
                val scaled = Bitmap.createScaledBitmap(
                    images[i], scaledSizes[i].width, scaledSizes[i].height, true
                )
                canvas.drawBitmap(scaled, 0f, currentY.toFloat(), null)
                currentY += scaledSizes[i].height + GAP
            }
            page
        }
    }

    fun scaleSize(srcWidth: Int, srcHeight: Int, targetWidth: Int): ScaledSize {
        val ratio = targetWidth.toFloat() / srcWidth
        return ScaledSize(targetWidth, (srcHeight * ratio).toInt())
    }
}
