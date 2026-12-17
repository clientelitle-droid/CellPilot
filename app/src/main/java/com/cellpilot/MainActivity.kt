package com.cellpilot

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import android.provider.Settings
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.TelephonyManager
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var output: TextView
    private lateinit var telephony: TelephonyManager
    private val worker = Executors.newSingleThreadExecutor()
    private val requestCode = 71

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        telephony = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 20)
            setBackgroundColor(Color.rgb(12, 16, 29))
        }
        val title = TextView(this).apply {
            text = "CELLPILOT"
            textSize = 26f
            setTextColor(Color.rgb(80, 225, 235))
        }
        val subtitle = TextView(this).apply {
            text = "RED MÓVIL • CONECTIVIDAD • RENDIMIENTO"
            textSize = 12f
            setTextColor(Color.LTGRAY)
        }
        output = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(230, 235, 245))
            text = "Centro de herramientas listo.\n\nElige una acción. Los cambios de red se realizan desde los ajustes oficiales de Android."
            setPadding(4, 16, 4, 24)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(actionButton("ESCANEAR RED Y CELDAS") { scanNetwork() })
        root.addView(actionButton("PRIORIZAR RED MÁS RÁPIDA (5G / 4G)") { openFastNetworkSettings() })
        root.addView(actionButton("ABRIR SELECCIÓN DE OPERADOR") { openNetworkSettings() })
        root.addView(actionButton("PROBAR CONEXIÓN A INTERNET") { testConnection() })
        root.addView(actionButton("ANALIZAR RENDIMIENTO Y MEMORIA") { showPerformance() })
        root.addView(actionButton("AJUSTES DE AHORRO DE BATERÍA") { openBatterySettings() })
        root.addView(actionButton("GESTIONAR CELL PILOT") { openAppSettings() })
        root.addView(actionButton("LIMPIAR CACHÉ DE CELLPILOT") { clearOwnCache() })

        val scroll = ScrollView(this)
        scroll.addView(output)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun actionButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 3 }
        }
    }

    private fun show(text: String) {
        output.text = text
    }

    private fun openFastNetworkSettings() {
        val message = "SELECCIÓN DE RED MÁS RÁPIDA\n\nEn los ajustes de SIM o Red móvil, busca ‘Tipo de red preferido’ y elige 5G/4G/3G automático o la opción equivalente más rápida que ofrezca tu operador.\n\nSi 5G no está disponible o es inestable, 4G/LTE puede ofrecer mejor velocidad y estabilidad.\n\nCellPilot no cambia la red por sí solo: Android y el operador controlan esos permisos."
        try {
            startActivity(Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS))
            show(message)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                show(message)
            } catch (_: Exception) {
                try {
                    startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                    show(message)
                } catch (e: Exception) {
                    show("No se pudieron abrir los ajustes de red: ${e.localizedMessage}\n\nAbre Ajustes > Red e Internet > SIM > Tipo de red preferido.")
                }
            }
        }
    }

    private fun openNetworkSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS))
            show("SELECCIÓN DE OPERADOR\n\nSe abrió el panel oficial del teléfono. La búsqueda o selección manual de operador depende de tu SIM y proveedor.")
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                show("Se abrió la configuración de conexiones. Busca Red móvil o SIM.")
            } catch (e: Exception) {
                show("No se pudo abrir la configuración de red: ${e.localizedMessage}")
            }
        }
    }

    private fun testConnection() {
        show("PRUEBA DE CONECTIVIDAD\n\nComprobando DNS y conexión HTTPS. Espera unos segundos…")
        worker.execute {
            val result = try {
                val start = System.currentTimeMillis()
                val connection = URL("https://connectivitycheck.gstatic.com/generate_204")
                    .openConnection() as HttpURLConnection
                connection.connectTimeout = 6000
                connection.readTimeout = 6000
                connection.instanceFollowRedirects = false
                connection.requestMethod = "GET"
                val code = connection.responseCode
                val elapsed = System.currentTimeMillis() - start
                connection.disconnect()
                if (code == 204 || code in 200..299) {
                    "RESULTADO: CONEXIÓN DISPONIBLE\nRespuesta HTTPS: correcta (HTTP $code)\nTiempo de establecimiento y respuesta: ${elapsed} ms\n\nEste tiempo es una comprobación práctica de conectividad, no un ping ICMP ni una medición de velocidad."
                } else {
                    "RESULTADO: RESPUESTA INESPERADA\nHTTP $code\nTiempo: ${elapsed} ms\n\nLa red respondió, pero el servicio de comprobación no devolvió el código esperado."
                }
            } catch (e: Exception) {
                "RESULTADO: SIN CONEXIÓN VERIFICADA\n${e.javaClass.simpleName}: ${e.localizedMessage}\n\nComprueba datos móviles/Wi-Fi, señal y DNS."
            }
            runOnUiThread { show("PRUEBA DE CONECTIVIDAD\n\n$result") }
        }
    }

    private fun showPerformance() {
        val manager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        val runtime = Runtime.getRuntime()
        val appUsed = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)
        val appMax = runtime.maxMemory() / (1024 * 1024)
        val stat = StatFs(filesDir.absolutePath)
        val freeStorage = stat.availableBytes / (1024 * 1024)
        val totalStorage = stat.totalBytes / (1024 * 1024)
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else -1

        val report = buildString {
            append("ANÁLISIS DEL DISPOSITIVO\n\n")
            append("RAM disponible: ${memory.availMem / (1024 * 1024)} MB\n")
            append("RAM total: ${memory.totalMem / (1024 * 1024)} MB\n")
            append("Sistema con poca memoria: ${if (memory.lowMemory) "SÍ" else "NO"}\n")
            append("Memoria usada por CellPilot: $appUsed MB\n")
            append("Límite de memoria de CellPilot: $appMax MB\n")
            append("Almacenamiento libre: $freeStorage MB de $totalStorage MB\n")
            append("Batería: ${if (batteryPct >= 0) "$batteryPct%" else "no disponible"}\n\n")
            append("ACCIONES SEGURAS\n")
            append("• Android administra la RAM; cerrar procesos a la fuerza suele empeorar el consumo.\n")
            append("• Usa el botón de ahorro de batería para activar el modo del sistema.\n")
            append("• CellPilot puede limpiar únicamente su propia caché, no los datos privados de otras apps.\n")
            append("• No se aplican cambios ocultos ni se desactivan servicios esenciales.")
        }
        show(report)
    }

    private fun openBatterySettings() {
        try {
            startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
            show("Se abrió el ajuste de ahorro de batería de Android. Activa el modo según tus necesidades; el sistema puede limitar actividad en segundo plano.")
        } catch (_: Exception) {
            show("Este dispositivo no ofrece un panel específico de ahorro de batería.")
        }
    }

    private fun openAppSettings() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        } catch (e: Exception) {
            show("No se pudieron abrir los ajustes de CellPilot: ${e.localizedMessage}")
        }
    }

    private fun clearOwnCache() {
        val before = cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val cleared = cacheDir.deleteRecursively()
        val after = cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val freed = ((before - after).coerceAtLeast(0)) / 1024
        show("LIMPIEZA DE CACHÉ\n\nResultado: ${if (cleared) "completada" else "parcial"}\nEspacio liberado: $freed KB\n\nSolo se borró la caché propia de CellPilot. No se tocaron fotos, archivos personales ni datos de otras aplicaciones.")
    }

    private fun scanNetwork() {
        val needed = arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.ACCESS_FINE_LOCATION)
        if (needed.any { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) {
            requestPermissions(needed, requestCode)
            show("Se necesitan permisos de teléfono y ubicación para consultar las celdas. Activa también la ubicación del sistema y vuelve a escanear.")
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
            val report = StringBuilder()
            report.append("RED ACTUAL\nTecnología: $network\nCeldas detectadas: ${cells.size}\n\n")
            if (cells.isEmpty()) report.append("Android no entregó información de celdas. Comprueba ubicación, permisos, SIM y soporte del operador.\n")
            cells.forEachIndexed { index, cell ->
                report.append("CELDA ${index + 1}${if (cell.isRegistered) " • EN SERVICIO" else ""}\n")
                report.append("Tipo: ${cell.javaClass.simpleName}\n")
                if (Build.VERSION.SDK_INT >= 29) {
                    val signal = cell.cellSignalStrength
                    report.append("Nivel: ${signal.level}/4 • ASU: ${signal.asuLevel} • dBm: ${signal.dbm}\n")
                }
                when (cell) {
                    is CellInfoLte -> {
                        val id = cell.cellIdentity
                        val sig = cell.cellSignalStrength
                        report.append("LTE: PCI ${id.pci} • TAC ${id.tac} • CI ${id.ci} • EARFCN ${id.earfcn}\n")
                        report.append("RSRP ${sig.rsrp} dBm • RSRQ ${sig.rsrq} dB • RSSNR ${sig.rssnr} dB\n")
                    }
                    is CellInfoNr -> if (Build.VERSION.SDK_INT >= 29) {
                        // Use public getters reflectively to remain compatible with SDK stubs.
                        val identity = cell.cellIdentity
                        val signal = cell.cellSignalStrength
                        fun read(target: Any, getter: String): String = try {
                            target.javaClass.getMethod(getter).invoke(target)?.toString() ?: "no disponible"
                        } catch (_: Exception) {
                            "no disponible"
                        }
                        report.append("5G NR: PCI ${read(identity, "getPci")} • TAC ${read(identity, "getTac")} • NCI ${read(identity, "getNci")} • NRARFCN ${read(identity, "getNrarfcn")}\\n")
                        report.append("SS-RSRP ${read(signal, "getSsRsrp")} dBm • SS-RSRQ ${read(signal, "getSsRsrq")} dB • SS-SINR ${read(signal, "getSsSinr")} dB\\n")
                    }
                    is CellInfoWcdma -> report.append("WCDMA: LAC ${cell.cellIdentity.lac} • CID ${cell.cellIdentity.cid}\n")
                    is CellInfoGsm -> report.append("GSM: LAC ${cell.cellIdentity.lac} • CID ${cell.cellIdentity.cid}\n")
                }
                report.append("\n")
            }
            report.append("Los valores no disponibles pueden aparecer como Int.MAX_VALUE. Las bandas y controles dependen del módem y del fabricante.")
            show(report.toString())
        } catch (e: SecurityException) {
            show("Permiso insuficiente. Concede los permisos y vuelve a escanear.\nDetalle: ${e.message}")
        } catch (e: Exception) {
            show("No fue posible consultar la red: ${e.localizedMessage}")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode && grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) scanNetwork()
        else show("Permisos no concedidos. Puedes concederlos desde Ajustes > Aplicaciones > CellPilot > Permisos.")
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
