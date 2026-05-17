package com.pdf2stitch.app

import android.app.Application
import android.os.Environment
import android.widget.Toast
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val dir = File(getExternalFilesDir(null), "crash_logs")
                dir.mkdirs()
                val file = File(dir, "crash_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.txt")
                FileWriter(file).use { writer ->
                    writer.write("Thread: ${thread.name}\n")
                    writer.write("Time: ${Date()}\n")
                    writer.write("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, SDK ${android.os.Build.VERSION.SDK_INT}\n")
                    writer.write("Error: ${throwable.message}\n")
                    throwable.printStackTrace(java.io.PrintWriter(writer))
                }
            } catch (_: Exception) {}
            android.os.Process.killProcess(android.os.Process.myPid())
        }
    }
}
