package com.cellpilot

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telephony.CellInfo
import android.telephony.TelephonyManager
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color

class MainActivity : Activity() {
    private lateinit var output: TextView
    private lateinit var telephony: TelephonyManager
    private val requestCode = 71

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        telephony = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
            setBackgroundColor(Color.rgb(12, 16, 29))
        }
        val title = TextView(this).apply {
            text = "CELLPILOT  •  DIAGNÓSTICO MÓVIL"
            textSize = 21f
            setTextColor(Color.rgb(80, 225, 235))
        }
        output = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.rgb(230, 235, 245))
            text = "Panel preparado. Pulsa «Escanear red» y concede los permisos necesarios.\n"
        }
        val scan = Button(this).apply {
            text = "ESCANEAR RED MÓVIL"
            setOnClickListener { scanNetwork() }
        }
        val info = Button(this).apply {
            text = "LIMITACIONES Y OPTIMIZACIÓN"
            setOnClickListener {
                output.text = "CONTROL DE CELDAS\nAndroid normalmente no permite a aplicaciones comunes fijar una celda o banda LTE/5G. Depende del fabricante, módem, operador y permisos privilegiados. CellPilot no simulará cambios.\n\nRENDIMIENTO\nLa app evita servicios permanentes y escaneos en segundo plano. Para ahorrar batería, realiza escaneos solo cuando los solicites."
            }
        }
        root.addView(title)
        root.addView(scan)
        root.addView(info)
        val scroll = ScrollView(this)
        scroll.addView(output)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun scanNetwork() {
        val needed = arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.ACCESS_FINE_LOCATION)
        if (needed.any { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) {
            requestPermissions(needed, requestCode)
            output.text = "Se necesitan permisos de teléfono y ubicación para consultar las celdas. La ubicación del sistema también debe estar activada."
            return
        }
        try {
            val type = telephony.dataNetworkType
            val network = when (type) {
                TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
                TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
                TelephonyManager.NETWORK_TYPE_UMTS, TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_HSPAP -> "3G"
                TelephonyManager.NETWORK_TYPE_GSM, TelephonyManager.NETWORK_TYPE_EDGE,
                TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
                else -> "Desconocida (código $type)"
            }
            val cells: List<CellInfo> = telephony.allCellInfo ?: emptyList()
            val text = StringBuilder()
            text.append("RED ACTUAL\nTecnología: $network\nCeldas detectadas: ${cells.size}\n\n")
            if (cells.isEmpty()) text.append("Android no entregó información de celdas. Comprueba ubicación, permisos, SIM y soporte del operador.\n")
            cells.forEachIndexed { index, cell ->
                text.append("CELDA ${index + 1}\n")
                text.append("Registrada: ${cell.isRegistered}\n")
                text.append("Tipo: ${cell.javaClass.simpleName}\n")
                if (Build.VERSION.SDK_INT >= 29) {
                    val signal = cell.cellSignalStrength
                    text.append("Nivel: ${signal.level}/4\n")
                    text.append("ASU: ${signal.asuLevel}\n")
                    text.append("dBm: ${signal.dbm}\n")
                    if (Build.VERSION.SDK_INT >= 30) text.append("Medición: ${signal}\n")
                }
                text.append("\n")
            }
            text.append("Nota: las bandas e identificadores detallados dependen de lo que exponga el módem. Esta primera versión es de lectura; no cambia ni bloquea celdas.")
            output.text = text.toString()
        } catch (e: SecurityException) {
            output.text = "Permiso insuficiente. Concede los permisos y vuelve a escanear.\nDetalle: ${e.message}"
        } catch (e: Exception) {
            output.text = "No fue posible consultar la red: ${e.localizedMessage}"
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode && grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) scanNetwork()
        else output.text = "Permisos no concedidos. Puedes concederlos desde Ajustes > Aplicaciones > CellPilot > Permisos."
    }
}
