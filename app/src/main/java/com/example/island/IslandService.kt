package com.example.island

import android.animation.ValueAnimator
import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class IslandService : NotificationListenerService() {

    companion object {
        var instance: IslandService? = null
    }

    private var wm: WindowManager? = null
    private var holder: FrameLayout? = null
    private var pill: FrameLayout? = null
    private var content: LinearLayout? = null
    private var icon: ImageView? = null
    private var title: TextView? = null
    private var body: TextView? = null

    private val handler = Handler(Looper.getMainLooper())
    private val collapseTask = Runnable { setExpanded(false) }
    private var expanded = false
    private var action: PendingIntent? = null
    private var anim: ValueAnimator? = null
    private var receiverRegistered = false

    private val power = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            show(null, "Đang sạc ⚡", "Pin $level%", null)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onListenerConnected() {
        instance = this
        addOverlay()
        if (!receiverRegistered) {
            val f = IntentFilter(Intent.ACTION_POWER_CONNECTED)
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(power, f, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(power, f)
            }
            receiverRegistered = true
        }
    }

    override fun onListenerDisconnected() {
        cleanup()
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        instance = null
        if (receiverRegistered) {
            try { unregisterReceiver(power) } catch (e: Exception) { }
            receiverRegistered = false
        }
        val hv = holder
        if (hv != null) {
            try { wm?.removeView(hv) } catch (e: Exception) { }
        }
        holder = null
    }

    private fun addOverlay() {
        if (holder != null) return
        if (!Settings.canDrawOverlays(this)) return

        val manager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        wm = manager

        val ic = ImageView(this)
        val tt = TextView(this)
        tt.setTextColor(Color.WHITE)
        tt.textSize = 14f
        tt.setTypeface(null, Typeface.BOLD)
        tt.maxLines = 1
        tt.ellipsize = TextUtils.TruncateAt.END

        val bd = TextView(this)
        bd.setTextColor(0xFFBBBBBB.toInt())
        bd.textSize = 12f
        bd.maxLines = 1
        bd.ellipsize = TextUtils.TruncateAt.END

        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(tt)
        texts.addView(bd)

        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(16), 0, dp(16), 0)
        row.alpha = 0f
        row.addView(ic, LinearLayout.LayoutParams(dp(36), dp(36)))
        val textLp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        textLp.marginStart = dp(12)
        row.addView(texts, textLp)

        val bg = GradientDrawable()
        bg.setColor(Color.BLACK)
        bg.cornerRadius = dp(100).toFloat()

        val p = FrameLayout(this)
        p.background = bg
        p.addView(row, FrameLayout.LayoutParams(-1, -1))
        p.setOnClickListener {
            if (expanded) {
                try { action?.send() } catch (e: Exception) { }
                setExpanded(false)
            } else {
                setExpanded(true)
            }
        }

        val hv = FrameLayout(this)
        hv.addView(p, FrameLayout.LayoutParams(dp(110), dp(30)))

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        lp.y = dp(8)

        icon = ic; title = tt; body = bd; content = row; pill = p; holder = hv
        manager.addView(hv, lp)
    }

    fun demo() {
        show(null, "Dynamic Island", "Xin chào! Đây là bản thử nghiệm.", null)
    }

    fun show(d: Drawable?, t: String, b: String, pi: PendingIntent?) {
        addOverlay()
        val ic = icon ?: return
        ic.setImageDrawable(d)
        ic.visibility = if (d == null) View.GONE else View.VISIBLE
        title?.text = t
        body?.text = b
        action = pi
        if (expanded) {
            handler.removeCallbacks(collapseTask)
            handler.postDelayed(collapseTask, 4000)
        } else {
            setExpanded(true)
        }
    }

    private fun setExpanded(e: Boolean) {
        val p = pill ?: return
        val row = content ?: return
        expanded = e
        handler.removeCallbacks(collapseTask)

        val lp = p.layoutParams
        val w0 = lp.width
        val h0 = lp.height
        val w1 = dp(if (e) 340 else 110)
        val h1 = dp(if (e) 72 else 30)
        val a0 = row.alpha
        val a1 = if (e) 1f else 0f

        anim?.cancel()
        val va = ValueAnimator.ofFloat(0f, 1f)
        va.duration = 400
        va.interpolator = OvershootInterpolator(1.0f)
        va.addUpdateListener { animation ->
            val f = animation.animatedValue as Float
            lp.width = (w0 + (w1 - w0) * f).toInt()
            lp.height = (h0 + (h1 - h0) * f).toInt()
            p.layoutParams = lp
            row.alpha = a0 + (a1 - a0) * f.coerceIn(0f, 1f)
        }
        anim = va
        va.start()

        if (e) handler.postDelayed(collapseTask, 4000)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val ex = n.extras
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0 &&
            !ex.containsKey(Notification.EXTRA_MEDIA_SESSION)) return
        val t = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val b = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val ic: Drawable? = try {
            packageManager.getApplicationIcon(sbn.packageName)
        } catch (e: Exception) {
            null
        }
        val pi = n.contentIntent
        handler.post { show(ic, t, b, pi) }
    }
}
