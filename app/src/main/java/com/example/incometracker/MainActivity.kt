package com.example.incometracker

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class Income(val id: Long, val amount: Long, val createdAt: Long)

class IncomeDb(context: android.content.Context) : SQLiteOpenHelper(context, "income_tracker.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE incomes (id INTEGER PRIMARY KEY AUTOINCREMENT, amount INTEGER NOT NULL CHECK(amount > 0), created_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun add(amount: Long) {
    val values = android.content.ContentValues().apply {
        put("amount", amount)
        put("created_at", System.currentTimeMillis())
    }

    val result = writableDatabase.insert(
        "incomes",
        null,
        values
    )

    if (result == -1L) {
        throw Exception("ไม่สามารถบันทึกข้อมูลได้")
    }
}
    fun deleteAll() { writableDatabase.delete("incomes", null, null) }
    fun all(): List<Income> {
        val items = mutableListOf<Income>()
        readableDatabase.rawQuery("SELECT id, amount, created_at FROM incomes ORDER BY created_at DESC, id DESC", null).use { c ->
            while (c.moveToNext()) items.add(Income(c.getLong(0), c.getLong(1), c.getLong(2)))
        }
        return items
    }
}

class MainActivity : Activity() {
    private lateinit var db: IncomeDb
    private lateinit var content: LinearLayout
    private var page = 0
    private val green = Color.rgb(22, 131, 74)
    private val dark = Color.rgb(31, 41, 35)
    private val muted = Color.rgb(105, 117, 110)
    private val money = NumberFormat.getNumberInstance(Locale("th", "TH"))

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = IncomeDb(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(246,249,247)) }
        root.addView(TextView(this).apply {
            text = "บันทึกรายได้"; textSize = 24f; setTextColor(dark); setTypeface(null, Typeface.BOLD)
            setPadding(dp(18), dp(18), dp(18), dp(12))
        })
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), 0, dp(16), dp(8)) }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply { setBackgroundColor(Color.WHITE); setPadding(dp(8), dp(5), dp(8), dp(5)) }
        nav.addView(Button(this).apply { text = "หน้าแรก"; setOnClickListener { page = 0; render() } }, LinearLayout.LayoutParams(0, dp(50), 1f))
        nav.addView(Button(this).apply { text = "สรุปยอด"; setOnClickListener { page = 1; render() } }, LinearLayout.LayoutParams(0, dp(50), 1f))
        root.addView(nav)
        setContentView(root)
        render()
    }

    private fun label(s: String, size: Float = 15f) = TextView(this).apply { text = s; textSize = size; setTextColor(muted) }

    private fun render() {
        content.removeAllViews()
        if (page == 0) renderHome() else renderSummary()
    }

    private fun renderHome() {
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE); setPadding(dp(14), dp(12), dp(14), dp(14)) }
        val input = EditText(this).apply {
            hint = "กรอกจำนวนเงิน"; textSize = 24f; inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(dark); setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        card.addView(input, LinearLayout.LayoutParams(-1, dp(58)))
        card.addView(Button(this).apply {
            text = "บันทึก"; setTextColor(Color.WHITE); setBackgroundColor(green)
            setOnClickListener {
                val n = input.text.toString().toLongOrNull()
                if (n == null || n <= 0) input.error = "กรุณากรอกตัวเลขมากกว่า 0"
                else {
                    db.add(n)
                    Toast.makeText(this@MainActivity, "บันทึกแล้ว", Toast.LENGTH_SHORT).show()
                    render()
                }
            }
        }, LinearLayout.LayoutParams(-1, dp(50)))
        content.addView(card)
        content.addView(TextView(this).apply {
            text = "ตารางรายการที่บันทึกแล้ว"; textSize = 18f; setTextColor(dark); setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(16), 0, dp(8))
        })

        val scroll = ScrollView(this)
        val table = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE) }
        val header = LinearLayout(this).apply { setBackgroundColor(Color.rgb(230,240,233)); setPadding(dp(10),dp(10),dp(10),dp(10)) }
        header.addView(cell("วันที่ / เวลา", true), LinearLayout.LayoutParams(0,-2,1.4f))
        header.addView(cell("จำนวนเงิน (บาท)", true), LinearLayout.LayoutParams(0,-2,1f))
        table.addView(header)
        val entries = db.all()
        if (entries.isEmpty()) {
            table.addView(TextView(this).apply { text = "ยังไม่มีข้อมูล"; gravity = Gravity.CENTER; setTextColor(muted); setPadding(dp(8),dp(28),dp(8),dp(28)) })
        } else entries.forEach { item ->
            val row = LinearLayout(this).apply { setPadding(dp(10),dp(11),dp(10),dp(11)) }
            val date = SimpleDateFormat("dd/MM/yyyy\\nHH:mm", Locale("th","TH")).format(Date(item.createdAt))
            row.addView(cell(date), LinearLayout.LayoutParams(0,-2,1.4f))
            row.addView(cell(money.format(item.amount)), LinearLayout.LayoutParams(0,-2,1f))
            table.addView(row)
            table.addView(android.view.View(this).apply { setBackgroundColor(Color.rgb(235,239,236)) }, LinearLayout.LayoutParams(-1,dp(1)))
        }
        scroll.addView(table)
        content.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        content.addView(Button(this).apply {
            text = "ลบข้อมูลทั้งหมด"; setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(190,48,48))
            isEnabled = entries.isNotEmpty(); alpha = if (entries.isEmpty()) 0.45f else 1f
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity).setTitle("ยืนยันการลบข้อมูลทั้งหมด")
                    .setMessage("รายการรายได้ทั้งหมดจะถูกลบและไม่สามารถเรียกคืนได้")
                    .setNegativeButton("ยกเลิก", null)
                    .setPositiveButton("ลบทั้งหมด") { _, _ -> db.deleteAll(); render(); Toast.makeText(this@MainActivity,"ลบข้อมูลแล้ว",Toast.LENGTH_SHORT).show() }
                    .show()
            }
        }, LinearLayout.LayoutParams(-1,dp(50)).apply { topMargin = dp(10) })
    }

    private fun cell(s: String, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = 14f; setTextColor(dark); if (bold) setTypeface(null,Typeface.BOLD)
    }

    private fun startDay(t: Long): Long {
        val c = Calendar.getInstance().apply { timeInMillis = t }
        c.set(Calendar.HOUR_OF_DAY,0); c.set(Calendar.MINUTE,0); c.set(Calendar.SECOND,0); c.set(Calendar.MILLISECOND,0)
        return c.timeInMillis
    }
    // Calendar.SUNDAY is the first day of the week.
    private fun startWeekSunday(t: Long): Long {
        val c = Calendar.getInstance().apply { timeInMillis = startDay(t) }
        c.add(Calendar.DAY_OF_MONTH, -(c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY))
        return c.timeInMillis
    }
    private fun startMonth(t: Long): Long {
        val c = Calendar.getInstance().apply { timeInMillis = t }
        c.set(Calendar.DAY_OF_MONTH,1); c.set(Calendar.HOUR_OF_DAY,0); c.set(Calendar.MINUTE,0)
        c.set(Calendar.SECOND,0); c.set(Calendar.MILLISECOND,0)
        return c.timeInMillis
    }
    private fun renderSummary() {
        val now = System.currentTimeMillis()
        val rows = db.all()
        val today = rows.filter { it.createdAt >= startDay(now) && it.createdAt <= now }.sumOf { it.amount }
        val week = rows.filter { it.createdAt >= startWeekSunday(now) && it.createdAt <= now }.sumOf { it.amount }
        content.addView(TextView(this).apply { text = "สรุปรายได้"; textSize = 21f; setTextColor(dark); setTypeface(null,Typeface.BOLD); setPadding(0,dp(8),0,dp(16)) })
        summaryCard("รายวัน", today, "ยอดรวมตั้งแต่เที่ยงคืนวันนี้")
        summaryCard("รายสัปดาห์", week, "เริ่มต้นสัปดาห์ในวันอาทิตย์")
    }
    private fun summaryCard(title: String, total: Long, note: String) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE); setPadding(dp(16),dp(14),dp(16),dp(14)) }
        box.addView(label(title))
        box.addView(TextView(this).apply { text = "${money.format(total)} บาท"; textSize = 26f; setTextColor(green); setTypeface(null,Typeface.BOLD); setPadding(0,dp(5),0,dp(4)) })
        box.addView(label(note,12f))
        content.addView(box, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(12) })
    }

    override fun onDestroy() { db.close(); super.onDestroy() }
}
