package com.saklaz.konumwifi

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.ContactsContract
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.saklaz.konumwifi.data.EventLog
import com.saklaz.konumwifi.data.Place
import com.saklaz.konumwifi.data.Settings
import com.saklaz.konumwifi.databinding.ActivityMainBinding
import com.saklaz.konumwifi.databinding.SectionPlaceBinding
import com.saklaz.konumwifi.geo.GeofenceHelper
import com.saklaz.konumwifi.net.ShizukuHelper
import com.saklaz.konumwifi.whatsapp.WhatsAppSender
import rikka.shizuku.Shizuku
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var settings: Settings
    /** Hızlı ayar kutucuğu takibi değiştirdiyse anahtarı dinleyiciyi tetiklemeden güncellemek için. */
    private var syncingActive = false

    private val locationPermission =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh() }

    private val backgroundPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) openAppSettings("İzinler > Konum > \"Her zaman izin ver\" seçin")
            refresh()
        }

    private val contactPicker =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            res.data?.data?.let { readContact(it) }
        }

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { _, _ ->
        runOnUiThread { refresh() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        settings = Settings(this)

        try { Shizuku.addRequestPermissionResultListener(shizukuListener) } catch (_: Throwable) {}

        loadIntoUi()
        wireButtons()
    }

    override fun onDestroy() {
        try { Shizuku.removeRequestPermissionResultListener(shizukuListener) } catch (_: Throwable) {}
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    // ---------------- UI <-> ayarlar ----------------

    private fun placeViews(id: String): SectionPlaceBinding =
        if (id == Settings.HOME) b.home else b.work

    private fun loadIntoUi() {
        b.active.isChecked = settings.active
        b.contactName.setText(settings.contactName)
        b.contactPhone.setText(settings.contactPhone)
        b.autoSend.isChecked = settings.autoSend
        b.weekdaysOnly.isChecked = settings.weekdaysOnly
        b.controlWifi.isChecked = settings.controlWifi
        b.controlData.isChecked = settings.controlMobileData
        settings.places.filter { it.id == Settings.HOME || it.id == Settings.WORK }.forEach { p ->
            val v = placeViews(p.id)
            v.title.text = p.name
            v.saveLocation.text = "Şu anki konumu \"${p.name}\" olarak kaydet"
            v.radius.setText(p.radiusMeters.toInt().toString())
            v.wifiMode.isChecked = p.wifiMode
            v.arriveMessage.setText(p.arriveMessage)
            v.leaveMessage.setText(p.leaveMessage)
        }
    }

    private fun readPlaceFromUi(p: Place): Place {
        val v = placeViews(p.id)
        val radius = v.radius.text.toString().toFloatOrNull()?.coerceIn(50f, 5000f) ?: p.radiusMeters
        return p.copy(
            radiusMeters = radius,
            wifiMode = v.wifiMode.isChecked,
            arriveMessage = v.arriveMessage.text.toString().trim(),
            leaveMessage = v.leaveMessage.text.toString().trim(),
        )
    }

    private fun saveUi() {
        settings.active = b.active.isChecked
        settings.contactName = b.contactName.text.toString().trim()
        settings.contactPhone = normalizePhone(b.contactPhone.text.toString())
        b.contactPhone.setText(settings.contactPhone)
        settings.autoSend = b.autoSend.isChecked
        settings.weekdaysOnly = b.weekdaysOnly.isChecked
        settings.controlWifi = b.controlWifi.isChecked
        settings.controlMobileData = b.controlData.isChecked
        settings.places = settings.places.map {
            if (it.id == Settings.HOME || it.id == Settings.WORK) readPlaceFromUi(it) else it
        }
    }

    private fun wireButtons() {
        b.permLocation.setOnClickListener {
            locationPermission.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
        b.permBackground.setOnClickListener {
            if (!GeofenceHelper.hasLocationPermission(this)) {
                toast("Önce konum iznini verin")
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                backgroundPermission.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            }
        }
        b.permBattery.setOnClickListener { requestBatteryExemption() }
        b.permAccessibility.setOnClickListener {
            toast("Listede \"Konum Wi-Fi\" hizmetini bulup açın")
            startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        b.permShizuku.setOnClickListener {
            when {
                ShizukuHelper.hasPermission() -> toast("Shizuku bağlı")
                ShizukuHelper.isRunning() -> ShizukuHelper.requestPermission()
                else -> toast("Önce Shizuku uygulamasını kurup başlatın (README'de anlatılıyor)")
            }
        }

        for (id in listOf(Settings.HOME, Settings.WORK)) {
            placeViews(id).saveLocation.setOnClickListener { saveCurrentLocation(id) }
        }

        b.pickContact.setOnClickListener {
            contactPicker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
        }
        b.testMessage.setOnClickListener {
            saveUi()
            Thread { WhatsAppSender.send(applicationContext, "Deneme mesajı (Konum Wi-Fi)") }.start()
            toast("Deneme mesajı hazırlanıyor")
        }
        b.testWifiMode.setOnClickListener { testNetwork(true) }
        b.testMobileMode.setOnClickListener { testNetwork(false) }

        b.save.setOnClickListener {
            saveUi()
            GeofenceHelper.registerAll(this) { _, msg -> runOnUiThread { toast(msg); refresh() } }
        }
        b.active.setOnCheckedChangeListener { _, _ ->
            if (syncingActive) return@setOnCheckedChangeListener
            saveUi()
            GeofenceHelper.registerAll(this) { _, msg -> runOnUiThread { toast(msg); refresh() } }
        }
        b.clearLog.setOnClickListener { EventLog.clear(this); refresh() }
    }

    private fun testNetwork(wifiMode: Boolean) {
        saveUi()
        toast(if (wifiMode) "Wi-Fi modu deneniyor..." else "Mobil mod deneniyor...")
        Thread {
            val r = com.saklaz.konumwifi.net.NetworkController.apply(applicationContext, wifiMode)
            EventLog.add(applicationContext, "Deneme (${if (wifiMode) "Wi-Fi" else "mobil"}): $r")
            runOnUiThread { toast(r); refresh() }
        }.start()
    }

    // ---------------- Konum ----------------

    @SuppressLint("MissingPermission")
    private fun saveCurrentLocation(id: String) {
        if (!GeofenceHelper.hasLocationPermission(this)) {
            toast("Önce konum iznini verin")
            return
        }
        toast("Konum alınıyor...")
        val client = LocationServices.getFusedLocationProviderClient(this)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { loc ->
                if (loc == null) {
                    toast("Konum alınamadı. Konum (GPS) açık mı?")
                    return@addOnSuccessListener
                }
                saveUi()
                val p = settings.place(id) ?: return@addOnSuccessListener
                settings.updatePlace(p.copy(latitude = loc.latitude, longitude = loc.longitude))
                // Şu an buradayız; ilk "giriş" bildirimi mesaj göndermesin
                settings.setInside(id, true)
                EventLog.add(this, "${p.name} konumu kaydedildi (±${loc.accuracy.toInt()} m)")
                toast("${p.name} kaydedildi (doğruluk ±${loc.accuracy.toInt()} m)")
                GeofenceHelper.registerAll(this) { _, _ -> runOnUiThread { refresh() } }
            }
            .addOnFailureListener { e -> toast("Konum alınamadı: ${e.message}") }
    }

    // ---------------- Rehber ----------------

    private fun readContact(uri: Uri) {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        )
        try {
            contentResolver.query(uri, projection, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val number = c.getString(0) ?: ""
                    val name = c.getString(1) ?: ""
                    b.contactPhone.setText(normalizePhone(number))
                    if (b.contactName.text.isNullOrBlank()) b.contactName.setText(name.split(" ").first())
                }
            }
        } catch (e: Exception) {
            toast("Kişi okunamadı")
        }
    }

    /** 0532..., +90 532..., 532... gibi yazımları 90532... biçimine çevirir. */
    private fun normalizePhone(raw: String): String {
        var d = raw.filter { it.isDigit() }
        if (d.startsWith("00")) d = d.drop(2)
        if (d.startsWith("0") && d.length == 11) d = "9$d"
        if (d.length == 10 && d.startsWith("5")) d = "90$d"
        return d
    }

    // ---------------- İzinler ----------------

    @SuppressLint("BatteryLife")
    private fun requestBatteryExemption() {
        try {
            startActivity(
                Intent(AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData(Uri.parse("package:$packageName"))
            )
        } catch (e: Exception) {
            startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun isBatteryExempt(): Boolean =
        (getSystemService(POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(packageName)

    private fun openAppSettings(hint: String) {
        toast(hint)
        startActivity(
            Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:$packageName"))
        )
    }

    private fun refresh() {
        if (b.active.isChecked != settings.active) {
            syncingActive = true
            b.active.isChecked = settings.active
            syncingActive = false
        }
        val loc = GeofenceHelper.hasLocationPermission(this)
        val bg = GeofenceHelper.hasBackgroundPermission(this)
        val bat = isBatteryExempt()
        val acc = WhatsAppSender.isAccessibilityEnabled(this)
        val shz = ShizukuHelper.hasPermission()

        fun mark(ok: Boolean, label: String) = (if (ok) "✅ " else "⚠️ ") + label
        b.permLocationText.text = mark(loc, "Konum izni")
        b.permBackgroundText.text = mark(bg, "Konum: Her zaman izin ver")
        b.permBatteryText.text = mark(bat, "Pil kısıtlaması kaldırıldı")
        b.permAccessibilityText.text = mark(acc, "WhatsApp'ta Gönder'e otomatik bas")
        b.permShizukuText.text = mark(shz, "Mobil veriyi kapatabilme (Shizuku, isteğe bağlı)")
        b.permLocation.isEnabled = !loc
        b.permBackground.isEnabled = loc && !bg
        b.permBattery.isEnabled = !bat
        b.permShizuku.isEnabled = !shz

        for (id in listOf(Settings.HOME, Settings.WORK)) {
            val p = settings.place(id) ?: continue
            val v = placeViews(id)
            v.status.text = if (p.isSet) {
                String.format(Locale.US, "Kayıtlı: %.5f, %.5f", p.latitude, p.longitude) +
                    if (settings.isInside(id)) "  •  şu an buradasınız" else ""
            } else "Konum kaydedilmedi"
        }

        val missing = mutableListOf<String>()
        if (!loc || !bg) missing += "konum izni"
        if (!bat) missing += "pil ayarı"
        if (settings.places.none { it.isSet }) missing += "ev/iş konumu"
        if (settings.contactPhone.isBlank()) missing += "telefon numarası"
        b.summary.text = when {
            !settings.active -> "Takip kapalı."
            missing.isEmpty() -> "Her şey hazır. Uygulamayı kapatabilirsiniz, arka planda çalışır."
            else -> "Eksik: " + missing.joinToString(", ")
        }
        b.log.text = EventLog.read(this).ifBlank { "Henüz olay yok." }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
