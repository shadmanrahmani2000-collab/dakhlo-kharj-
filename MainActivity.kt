package ir.dakhlokharj.app

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.content.Context
import android.content.pm.PackageManager
import android.widget.*
import android.view.Gravity
import android.graphics.Typeface
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private val categories = listOf("خوراک و رستوران", "خرید شخصی", "ماشین و کسب‌وکار", "خانه و قبض‌ها", "خانواده", "درمان", "تفریح", "سرمایه‌گذاری", "سایر")
    private lateinit var root: LinearLayout
    private val prefs by lazy { getSharedPreferences("transactions", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNeededPermissions()
        showHome()
        intent.getStringExtra("pending_id")?.let { showPending(it) }
    }

    private fun requestNeededPermissions() {
        val wanted = mutableListOf(Manifest.permission.RECEIVE_SMS)
        if (Build.VERSION.SDK_INT >= 33) wanted.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = wanted.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) ActivityCompat.requestPermissions(this, missing.toTypedArray(), 40)
    }

    private fun setup(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.RIGHT
            layoutDirection = LinearLayout.LAYOUT_DIRECTION_RTL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFFF7F8FA.toInt())
        }
        val heading = TextView(this).apply {
            text = title; textSize = 25f; setTextColor(0xFF182230.toInt())
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.RIGHT
        }
        root.addView(heading)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun addText(text: String, size: Float = 16f) {
        root.addView(TextView(this).apply {
            this.text = text; textSize = size; setTextColor(0xFF344054.toInt())
            gravity = Gravity.RIGHT; setPadding(0, 14, 0, 14)
        })
    }

    private fun addButton(label: String, action: () -> Unit) {
        root.addView(Button(this).apply {
            text = label; isAllCaps = false; setOnClickListener { action() }
        })
    }

    private fun showHome() {
        setup("دخل‌وخرج من")
        addText("مدیریت ساده هزینه‌ها؛ هر تراکنش را با دلیلش ثبت کن.")
        addButton("ثبت دستی هزینه") { showManualEntry() }
        addButton("هزینه‌های ثبت‌شده") { showExpenses() }
        addButton("راهنمای اتصال پیامک بانک") { showHelp() }
        addText("توجه: این نسخه پیامک تراکنش را تشخیص می‌دهد؛ اتصال مستقیم به حساب بانکی ندارد.", 13f)
    }

    private fun showPending(id: String) {
        val raw = prefs.getString("pending_$id", null) ?: return
        val parts = raw.split("|", limit = 2)
        val sender = parts.getOrNull(0) ?: "بانک"
        val sms = parts.getOrNull(1) ?: ""
        setup("این پول بابت چی بود؟")
        addText("پیامک از: $sender")
        addText(sms, 14f)
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories)
        root.addView(spinner)
        val note = EditText(this).apply { hint = "توضیح اختیاری؛ مثلاً خرید مواد غذایی"; textSize = 15f }
        root.addView(note)
        addButton("ثبت هزینه") {
            saveExpense(sender, sms, spinner.selectedItem.toString(), note.text.toString())
            prefs.edit().remove("pending_$id").apply()
            Toast.makeText(this, "هزینه ثبت شد", Toast.LENGTH_SHORT).show()
            showHome()
        }
        addButton("بعداً ثبت می‌کنم") { showHome() }
    }

    private fun showManualEntry() {
        setup("ثبت دستی هزینه")
        val amount = EditText(this).apply { hint = "مبلغ به تومان"; inputType = 2 }
        root.addView(amount)
        val category = Spinner(this)
        category.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories)
        root.addView(category)
        val note = EditText(this).apply { hint = "توضیح هزینه" }
        root.addView(note)
        addButton("ذخیره") {
            if (amount.text.isNullOrBlank()) { amount.error = "مبلغ را وارد کن"; return@addButton }
            saveExpense("ثبت دستی", amount.text.toString(), category.selectedItem.toString(), note.text.toString())
            showExpenses()
        }
        addButton("بازگشت") { showHome() }
    }

    private fun saveExpense(source: String, sms: String, category: String, note: String) {
        val arr = JSONArray(prefs.getString("saved", "[]"))
        arr.put(JSONObject().put("source", source).put("sms", sms).put("category", category)
            .put("note", note).put("date", System.currentTimeMillis()))
        prefs.edit().putString("saved", arr.toString()).apply()
    }

    private fun showExpenses() {
        setup("هزینه‌های ثبت‌شده")
        val arr = JSONArray(prefs.getString("saved", "[]"))
        if (arr.length() == 0) addText("هنوز هزینه‌ای ثبت نکرده‌ای.")
        for (i in arr.length() - 1 downTo 0) {
            val item = arr.getJSONObject(i)
            addText("${item.optString("category")} — ${item.optString("source")}")
            addText(item.optString("sms") + if (item.optString("note").isNotBlank()) "\nیادداشت: ${item.optString("note")}" else "", 13f)
            root.addView(android.view.View(this).apply { setBackgroundColor(0xFFD0D5DD.toInt()); layoutParams = LinearLayout.LayoutParams(-1, 1) })
        }
        addButton("بازگشت") { showHome() }
    }

    private fun showHelp() {
        setup("راهنمای راه‌اندازی")
        addText("۱) مجوز دریافت پیامک و اعلان را فعال کن.\n۲) پیامک‌های بانک تجارت و رفاه باید روی همین سیم‌کارت و همین گوشی دریافت شوند.\n۳) با رسیدن پیامک حاوی واژه‌هایی مثل خرید، برداشت یا کسر، اعلان ثبت علت نمایش داده می‌شود.\n۴) برنامه رمز کارت، رمز اینترنت‌بانک یا اطلاعات ورود بانکی نمی‌خواهد.")
        addText("این نسخه آزمایشی است. قالب پیامک بانک‌ها ممکن است متفاوت باشد و تشخیص مبلغ/تراکنش باید با پیامک واقعی هر بانک آزمایش و تنظیم شود.", 13f)
        addButton("بازگشت") { showHome() }
    }
}
