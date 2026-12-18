package com.twinchat.app

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.util.UUID
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private val appName = "TwinChat"
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var serverSocket: BluetoothServerSocket? = null
    private var clientSocket: BluetoothSocket? = null
    private var writer: PrintWriter? = null
    private lateinit var logView: TextView
    private lateinit var input: EditText
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 7)
        } else {
            showBluetoothAddress()
        }
    }

    private fun buildUi() {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 28, 20, 20)
            setBackgroundColor(0xFFF5F6FA.toInt())
        }
        val heading = TextView(this).apply {
            text = "TwinChat"
            textSize = 28f
            setTextColor(0xFF26345C.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "جاهز لبدء الاتصال"
            textSize = 15f
            setPadding(4, 16, 4, 12)
        }
        val start = Button(this).apply {
            text = "تشغيل استقبال Bluetooth"
            setOnClickListener { startServer() }
        }
        val scroll = ScrollView(this)
        logView = TextView(this).apply {
            text = "رسائلك ستظهر هنا.\\n"
            textSize = 16f
            setTextColor(0xFF202124.toInt())
            setPadding(12, 12, 12, 12)
        }
        scroll.addView(logView)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        input = EditText(this).apply {
            hint = "اكتب رسالة..."
            textSize = 16f
            setSingleLine(true)
        }
        val send = Button(this).apply {
            text = "إرسال"
            setOnClickListener { sendMessage() }
        }
        row.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(send)
        outer.addView(heading)
        outer.addView(status)
        outer.addView(start)
        outer.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        outer.addView(row)
        setContentView(outer)
    }

    private fun showBluetoothAddress() {
        val adapter = BluetoothAdapter.getDefaultAdapter()
        status.text = if (adapter == null) "هذا الهاتف لا يدعم Bluetooth" else
            "فعّلي Bluetooth ثم اقرني الهاتف بالكمبيوتر من إعدادات Bluetooth."
    }

    private fun startServer() {
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 7)
            return
        }
        thread {
            try {
                val adapter = BluetoothAdapter.getDefaultAdapter()
                    ?: throw IllegalStateException("Bluetooth غير مدعوم")
                if (!adapter.isEnabled) throw IllegalStateException("فعّلي Bluetooth أولاً")
                serverSocket = adapter.listenUsingRfcommWithServiceRecord(appName, sppUuid)
                runOnUiThread { status.text = "بانتظار اتصال الكمبيوتر عبر Bluetooth..." }
                clientSocket = serverSocket!!.accept()
                serverSocket?.close()
                writer = PrintWriter(clientSocket!!.outputStream, true, Charsets.UTF_8)
                runOnUiThread { status.text = "تم الاتصال بالكمبيوتر" }
                val reader = BufferedReader(InputStreamReader(clientSocket!!.inputStream, Charsets.UTF_8))
                while (true) {
                    val line = reader.readLine() ?: break
                    runOnUiThread { appendMessage("الكمبيوتر: $line") }
                }
                runOnUiThread { status.text = "انقطع الاتصال" }
            } catch (e: Exception) {
                runOnUiThread { status.text = "تعذر الاتصال: ${e.message}" }
            }
        }
    }

    private fun sendMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        val currentWriter = writer
        if (currentWriter == null) {
            appendMessage("لم يتم الاتصال بالكمبيوتر بعد.")
            return
        }
        currentWriter.println(message)
        appendMessage("أنا: $message")
        input.setText("")
    }

    private fun appendMessage(message: String) {
        logView.append("$message\\n")
    }

    override fun onDestroy() {
        try { writer?.close() } catch (_: Exception) {}
        try { clientSocket?.close() } catch (_: Exception) {}
        try { serverSocket?.close() } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 7 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            showBluetoothAddress()
        } else if (requestCode == 7) {
            status.text = "يجب السماح بصلاحية Bluetooth للمتابعة."
        }
    }
}
