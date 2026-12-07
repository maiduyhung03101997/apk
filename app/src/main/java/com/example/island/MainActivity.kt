package com.example.island

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER
        root.setPadding((24 * d).toInt(), 0, (24 * d).toInt(), 0)

        status = TextView(this)
        status.textSize = 16f
        status.gravity = Gravity.CENTER

        val b1 = Button(this)
        b1.text = "1. Cấp quyền hiển thị trên ứng dụng khác"
        b1.setOnClickListener {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }

        val b2 = Button(this)
        b2.text = "2. Cấp quyền truy cập thông báo"
        b2.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        val b3 = Button(this)
        b3.text = "3. Thử hiển thị"
        b3.setOnClickListener {
            val s = IslandService.instance
            if (s == null) {
                Toast.makeText(this, "Hãy cấp đủ 2 quyền trước", Toast.LENGTH_SHORT).show()
            } else {
                s.demo()
            }
        }

        root.addView(status)
        root.addView(b1)
        root.addView(b2)
        root.addView(b3)
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        val overlay = Settings.canDrawOverlays(this)
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        val notif = enabled != null && enabled.contains(packageName)
        status.text = "Hiển thị trên ứng dụng khác: " + (if (overlay) "✅" else "❌") + "\n" +
            "Truy cập thông báo: " + (if (notif) "✅" else "❌") + "\n\n" +
            (if (overlay && notif) "Xong! Bấm nút 3 để thử." else "Hãy cấp đủ 2 quyền bên dưới.")
    }
}
