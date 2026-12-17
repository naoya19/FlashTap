package com.example.flashtap

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity() {

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)

        val time = EditText(this).apply {
            hint = "เวลาเริ่ม HH:mm:ss เช่น 20:00:00"
            setText("20:00:00")
        }
        val words = EditText(this).apply {
            hint = "คำบนปุ่มที่จะกด คั่นด้วยจุลภาค ตามลำดับขั้น"
            setText("ซื้อเลย,ซื้อทันที,Buy Now,ยืนยัน,สั่งสินค้า")
        }
        val status = TextView(this)

        fun button(label: String, onClick: () -> Unit) = Button(this).apply {
            text = label
            setOnClickListener { onClick() }
        }

        val arm = button("เริ่มรอเวลา") {
            val svc = FlashTapService.instance
            val at = parse(time.text.toString())
            if (svc == null) {
                Toast.makeText(this, "ยังไม่ได้เปิดบริการ FlashTap ในตั้งค่าการช่วยเหลือพิเศษ", Toast.LENGTH_LONG).show()
            } else if (at == null) {
                Toast.makeText(this, "รูปแบบเวลาไม่ถูกต้อง", Toast.LENGTH_LONG).show()
            } else {
                val kw = words.text.toString().split(",").map { it.trim() }.filter { it.isNotEmpty() }
                svc.arm(at, kw)
                status.text = "รอเวลา " + SimpleDateFormat("HH:mm:ss", Locale.US).format(at) +
                    "\nสลับไปแอป Shopee เปิดหน้าสินค้าค้างไว้"
            }
        }
        val stop = button("ยกเลิก") {
            FlashTapService.instance?.disarm()
            status.text = "ยกเลิกแล้ว"
        }
        val settings = button("เปิดตั้งค่าการช่วยเหลือพิเศษ") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            listOf(settings, time, words, arm, stop, status).forEach { addView(it) }
        })
    }

    // Time today at HH:mm:ss; if already passed, tomorrow. Null if malformed.
    private fun parse(s: String): Long? {
        val p = s.trim().split(":").map { it.toIntOrNull() ?: return null }
        if (p.size != 3 || p[0] !in 0..23 || p[1] !in 0..59 || p[2] !in 0..59) return null
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, p[0]); set(Calendar.MINUTE, p[1]); set(Calendar.SECOND, p[2])
            set(Calendar.MILLISECOND, 0)
        }
        if (c.timeInMillis < System.currentTimeMillis()) c.add(Calendar.DAY_OF_MONTH, 1)
        return c.timeInMillis
    }
}
