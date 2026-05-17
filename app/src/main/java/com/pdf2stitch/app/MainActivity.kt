package com.pdf2stitch.app

import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.pdf2stitch.app.databinding.ActivityMainBinding
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var pdfUri: Uri? = null
    private var thumbnailBitmaps: List<Bitmap> = emptyList()
    private var selectedPages: BooleanArray = booleanArrayOf()
    private lateinit var pageAdapter: PageAdapter

    private val pdfPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { loadPdf(it) }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) performStitch()
        else Toast.makeText(this, "需要存储权限才能保存文件", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        binding.btnSelectPdf.setOnClickListener { pdfPicker.launch("application/pdf") }
        binding.btnStitch.setOnClickListener { onStitchClicked() }
        binding.recyclerView.layoutManager = GridLayoutManager(this, 2)

        val testUri = intent.getStringExtra("pdf_uri")?.let { Uri.parse(it) }
        if (testUri != null) {
            binding.btnStitch.postDelayed({
                loadPdf(testUri)
                if (intent.getBooleanExtra("auto_stitch", false)) {
                    binding.btnStitch.postDelayed({ performStitch() }, 1000)
                }
            }, 500)
        }
    }

    private fun loadPdf(uri: Uri) {
        pdfUri = uri

        var fileName = "PDF"
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0) fileName = cursor.getString(nameIndex)
            }
        }
        binding.tvFileName.text = "文件: $fileName"

        thumbnailBitmaps = PdfConverter.convert(this, uri, 72)
        if (thumbnailBitmaps.isEmpty()) {
            Toast.makeText(this, "无法加载PDF或PDF为空", Toast.LENGTH_SHORT).show()
            return
        }

        selectedPages = BooleanArray(thumbnailBitmaps.size) { true }
        pageAdapter = PageAdapter(thumbnailBitmaps, selectedPages)
        binding.recyclerView.adapter = pageAdapter
        binding.tvStatus.text = "共 ${thumbnailBitmaps.size} 页，全部已选"
        binding.btnStitch.isEnabled = true
    }

    private fun onStitchClicked() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                return
            }
        }
        performStitch()
    }

    private fun performStitch() {
        val selectedIndices = selectedPages.indices.filter { selectedPages[it] }
        if (selectedIndices.isEmpty()) {
            Toast.makeText(this, "请至少选择一页", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnStitch.isEnabled = false
        binding.tvStatus.text = "正在拼图处理中..."
        binding.progressBar.visibility = android.view.View.VISIBLE

        Thread {
            try {
                val highResBitmaps = PdfConverter.convertSelected(
                    this@MainActivity, pdfUri!!, 300, selectedIndices
                )
                val a4Pages = ImageStitcher.stitchToA4(highResBitmaps)

                runOnUiThread {
                    savePages(a4Pages)
                    highResBitmaps.forEach { it.recycle() }
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnStitch.isEnabled = true
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "处理失败: ${e.message}", Toast.LENGTH_LONG).show()
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnStitch.isEnabled = true
                }
            }
        }.start()
    }

    private fun savePages(pages: List<Bitmap>) {
        try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val savedFiles = mutableListOf<String>()

            pages.forEachIndexed { index, bitmap ->
                val fileName = "stitch_${timestamp}_p${index + 1}.png"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val contentValues = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PDF2Stitch")
                    }
                    val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    uri?.let {
                        contentResolver.openOutputStream(it)?.use { out ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                        contentValues.clear()
                        contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                        contentResolver.update(it, contentValues, null, null)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "PDF2Stitch")
                    if (!dir.exists()) dir.mkdirs()
                    FileOutputStream(File(dir, fileName)).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                }
                bitmap.recycle()
                savedFiles.add(fileName)
            }

            val msg = if (savedFiles.size == 1) "已保存: ${savedFiles[0]}"
            else "已保存 ${savedFiles.size} 个文件到 Pictures/PDF2Stitch"
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            binding.tvStatus.text = "导出完成: ${savedFiles.size} 个A4页面"
        } catch (e: Exception) {
            Toast.makeText(this, "保存失败: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        thumbnailBitmaps.forEach { it.recycle() }
    }
}
