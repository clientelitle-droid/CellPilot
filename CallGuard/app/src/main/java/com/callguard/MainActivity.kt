package com.callguard

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(12, 17, 27)
    private val surface = Color.rgb(27, 36, 51)
    private val muted = Color.rgb(155, 169, 188)
    private val green = Color.rgb(38, 190, 117)
    private lateinit var number: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        home()
        permissions()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Float = 24f): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

    private fun home() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(10))
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }
        val appIcon = ImageView(this).apply { setImageResource(R.mipmap.ic_launcher); scaleType = ImageView.ScaleType.FIT_CENTER }
        header.addView(appIcon, LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(10) })
        header.addView(label("CallGuard", 22f, Color.WHITE, true),
            LinearLayout.LayoutParams(0, dp(54), 1f))
        val shield = TextView(this).apply {
            text = "⚙"; textSize = 25f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = shape(surface, 50f)
            setOnClickListener { spam() }
        }
        header.addView(shield, LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(header)

        root.addView(label("Teclado", 14f, muted), LinearLayout.LayoutParams(-1, dp(26)))
        val entryRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }
        number = EditText(this).apply {
            hint = "Ingresa un número"
            textSize = 29f; setTextColor(Color.WHITE); setHintTextColor(muted)
            gravity = Gravity.CENTER
            setSingleLine(true); inputType = android.text.InputType.TYPE_CLASS_PHONE
            showSoftInputOnFocus = false
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(0, 4, 0, 4)
        }
        entryRow.addView(number, LinearLayout.LayoutParams(0, dp(58), 1f))
        val erase = TextView(this).apply {
            text = "⌫"; textSize = 27f; setTextColor(muted); gravity = Gravity.CENTER
            setOnClickListener {
                val s = number.text
                if (s.isNotEmpty()) s.delete(s.length - 1, s.length)
            }
            setOnLongClickListener { number.text.clear(); true }
        }
        entryRow.addView(erase, LinearLayout.LayoutParams(dp(44), dp(54)))
        root.addView(entryRow)

        val grid = GridLayout(this).apply { columnCount = 3; rowCount = 4; alignmentMode = GridLayout.ALIGN_BOUNDS }
        val keys = listOf("1" to "", "2" to "ABC", "3" to "DEF",
            "4" to "GHI", "5" to "JKL", "6" to "MNO",
            "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
            "*" to "", "0" to "+", "#" to "")
        keys.forEachIndexed { index, (digit, letters) ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = shape(surface, 30f)
                isClickable = true
                isFocusable = true
                isSoundEffectsEnabled = true
                contentDescription = if (letters.isEmpty()) digit else "$digit, $letters"
                setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    number.append(digit)
                }
            }
            cell.addView(label(digit, 27f, Color.WHITE, true))
            if (letters.isNotEmpty()) cell.addView(label(letters, 9f, muted, true))
            val lp = GridLayout.LayoutParams(
                GridLayout.spec(index / 3, 1f),
                GridLayout.spec(index % 3, 1f)
            ).apply { width = 0; height = dp(64); setMargins(dp(4), dp(4), dp(4), dp(4)) }
            grid.addView(cell, lp)
        }
        root.addView(grid, LinearLayout.LayoutParams(-1, dp(288)))

        val callRow = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, 8, 0, 10) }
        val call = TextView(this).apply {
            text = "☎"; textSize = 29f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = shape(green, 50f)
            setOnClickListener { dial() }
        }
        callRow.addView(call, LinearLayout.LayoutParams(dp(68), dp(58)))
        root.addView(callRow)

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 0)
        }
        nav.addView(navItem("☷", "Recientes") { recents() }, LinearLayout.LayoutParams(0, dp(54), 1f))
        nav.addView(navItem("⌕", "Contactos") { contacts() }, LinearLayout.LayoutParams(0, 58, 1f))
        nav.addView(navItem("▦", "Teclado") { home() }, LinearLayout.LayoutParams(0, 58, 1f))
        root.addView(nav)
        setContentView(root)
    }

    private fun navItem(icon: String, title: String, action: () -> Unit): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            addView(label(icon, 22f, Color.WHITE))
            addView(label(title, 11f, muted))
            setOnClickListener { action() }
        }

    private fun permissions() {
        val required = arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG,
            Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE)
        val missing = required.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 10)
    }

    private fun dialerRole() {
        if (Build.VERSION.SDK_INT >= 29) {
            val manager = getSystemService(RoleManager::class.java)
            if (manager.isRoleAvailable(RoleManager.ROLE_DIALER) && !manager.isRoleHeld(RoleManager.ROLE_DIALER))
                startActivityForResult(manager.createRequestRoleIntent(RoleManager.ROLE_DIALER), 11)
            else Toast.makeText(this, "CallGuard ya es el marcador predeterminado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun dial() {
        val n = number.text.toString().trim()
        if (n.isBlank()) { Toast.makeText(this, "Ingresa un número", Toast.LENGTH_SHORT).show(); return }
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), 12); return
        }
        try { startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(n)))) }
        catch (_: Exception) { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(n)))) }
    }

    private fun contacts() {
        val items = mutableListOf<String>()
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf("display_name", "data1"), null, null, "display_name ASC")?.use { c ->
                while (c.moveToNext() && items.size < 150)
                    items.add((c.getString(0) ?: "Contacto") + "\n" + c.getString(1))
            }
        }
        list("Contactos", items.ifEmpty { listOf("No hay contactos disponibles") })
    }

    private fun recents() {
        val items = mutableListOf<String>()
        if (checkSelfPermission(Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED) {
            contentResolver.query(CallLog.Calls.CONTENT_URI, arrayOf("name", "number", "type"),
                null, null, "date DESC")?.use { c ->
                while (c.moveToNext() && items.size < 100) {
                    val type = when (c.getInt(2)) { 1 -> "Entrante"; 2 -> "Saliente"; 3 -> "Perdida"; else -> "Llamada" }
                    items.add((c.getString(0) ?: c.getString(1)) + " · " + type)
                }
            }
        }
        list("Llamadas recientes", items.ifEmpty { listOf("No hay llamadas recientes") })
    }

    private fun spam() {
        val prefs = getSharedPreferences("callguard", 0)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(22, 24, 22, 20); setBackgroundColor(bg)
        }
        page.addView(label("Protección antispam", 24f, Color.WHITE, true))
        fun toggle(title: String, key: String, default: Boolean) {
            page.addView(CheckBox(this).apply {
                text = title; setTextColor(Color.WHITE); buttonTintList =
                    android.content.res.ColorStateList.valueOf(green)
                isChecked = prefs.getBoolean(key, default)
                setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
            })
        }
        toggle("Bloquear números privados u ocultos", "block_private", true)
        toggle("Bloquear números fuera de contactos", "block_unknown", false)
        toggle("Bloquear números de lista negra", "block_reported", true)
        val blocked = EditText(this).apply { hint = "Número a bloquear"; setTextColor(Color.WHITE); setHintTextColor(muted) }
        page.addView(blocked)
        page.addView(actionButton("Añadir a lista negra") { saveNum("blocked", blocked.text.toString()); blocked.text.clear() })
        val allowed = EditText(this).apply { hint = "Número permitido"; setTextColor(Color.WHITE); setHintTextColor(muted) }
        page.addView(allowed)
        page.addView(actionButton("Añadir a lista permitida") { saveNum("allowed", allowed.text.toString()); allowed.text.clear() })
        page.addView(actionButton("Volver al teclado") { home() })
        setContentView(page)
    }

    private fun actionButton(title: String, action: () -> Unit) = Button(this).apply {
        text = title; isAllCaps = false; setOnClickListener { action() }
    }

    private fun saveNum(key: String, value: String) {
        val n = value.filter { it.isDigit() || it == '+' }
        if (n.isNotBlank()) {
            val prefs = getSharedPreferences("callguard", 0)
            val set = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
            set.add(n); prefs.edit().putStringSet(key, set).apply()
            Toast.makeText(this, "Número guardado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun list(title: String, items: List<String>) {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(20, 20, 20, 20); setBackgroundColor(bg)
        }
        page.addView(label(title, 24f, Color.WHITE, true), LinearLayout.LayoutParams(-1, 56))
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        items.forEach { item ->
            content.addView(TextView(this).apply {
                text = item; textSize = 16f; setTextColor(Color.WHITE); setPadding(14, 15, 14, 15)
                background = shape(surface, 16f)
            }, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 4, 0, 4) })
        }
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        page.addView(actionButton("Volver al teclado") { home() })
        setContentView(page)
    }
}