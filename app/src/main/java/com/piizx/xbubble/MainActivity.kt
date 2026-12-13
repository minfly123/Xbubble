package com.piizx.xbubble

import android.app.ActivityOptions
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatusBadge: TextView
    private lateinit var tvStatusDetail: TextView
    private lateinit var tvAppCount: TextView
    private lateinit var etPairHostPort: EditText
    private lateinit var etPairCode: EditText
    private lateinit var adapter: AppAdapter

    private var allApps: List<AppItem> = emptyList()
    private var isPairedSession = false

    companion object {
        private const val WHATSAPP_BUG_URL = "https://wa.me/6285129853168"
        private const val WHATSAPP_CHANNEL_URL = "https://whatsapp.com/channel/0029VbDlzlq2phHNpX6Suo24"

        private const val WORKFLOW_EXPLANATION =
            "Xbubble adalah aplikasi utilitas peluncur aplikasi yang dirancang oleh PiiZx dengan antarmuka terstruktur untuk membantu pengelolaan pembukaan aplikasi di perangkat Android.\n\n" +
                "Alur Kerja:\n" +
                "1. Pengguna mengaktifkan Opsi Pengembang serta Debug Nirkabel di perangkat, lalu mencatat IP:Port dan kode pairing dari notifikasi sistem.\n" +
                "2. Data pairing dicatat melalui menu Xbubble dan pengguna dapat membuka halaman Debug Nirkabel untuk memastikan sesi aktif.\n" +
                "3. Xbubble membaca daftar aplikasi peluncur yang terpasang di perangkat (seperti WhatsApp dan aplikasi lainnya) menggunakan PackageManager.\n" +
                "4. Saat aplikasi dipilih, Xbubble mencoba meluncurkannya dengan batas area window (freeform/window bounds) bila diizinkan oleh sistem/ROM perangkat, dan tetap menyediakan peluncuran standar apabila mode window dibatasi oleh pabrikan/OS."

        private const val FORMAL_DISCLAIMER =
            "DISCLAIMER RESMI:\n" +
                "Aplikasi Xbubble merupakan aplikasi gratis yang dikembangkan oleh PiiZx. Seluruh pengguna dilarang keras memodifikasi, mengubah kode/aset, memperjualbelikan, menyewakan, atau mendistribusikan aplikasi ini dalam bentuk apa pun tanpa persetujuan dan izin tertulis secara resmi dari pihak developer (PiiZx). Apabila di kemudian hari ditemukan pelanggaran atas ketentuan tersebut, pihak developer berhak penuh untuk menindak dan memberikan sanksi kepada pihak terduga sesuai dengan peraturan perundang-undangan serta Undang-Undang Hak Cipta yang berlaku."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatusBadge = findViewById(R.id.tvStatusBadge)
        tvStatusDetail = findViewById(R.id.tvStatusDetail)
        tvAppCount = findViewById(R.id.tvAppCount)
        etPairHostPort = findViewById(R.id.etPairHostPort)
        etPairCode = findViewById(R.id.etPairCode)

        val btnInfo: TextView = findViewById(R.id.btnInfoBang)
        val btnSavePair: Button = findViewById(R.id.btnSavePair)
        val etSearchApp: EditText = findViewById(R.id.etSearchApp)
        val rvApps: RecyclerView = findViewById(R.id.rvApps)

        val prefs = getSharedPreferences("xbubble_piizx_prefs", MODE_PRIVATE)
        etPairHostPort.setText(prefs.getString("pair_host_port", "").orEmpty())
        isPairedSession = prefs.getBoolean("paired_flag", false)
        updateConnectionUi()

        btnInfo.setOnClickListener {
            showAboutDialog()
        }

        btnSavePair.setOnClickListener {
            val hostPort = etPairHostPort.text.toString().trim()
            val code = etPairCode.text.toString().trim()

            if (hostPort.isEmpty() || code.length < 4) {
                Toast.makeText(
                    this,
                    "Masukkan IP:Port dan kode pairing dari notifikasi Debug Nirkabel",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            prefs.edit()
                .putString("pair_host_port", hostPort)
                .putBoolean("paired_flag", true)
                .apply()

            isPairedSession = true
            updateConnectionUi()

            try {
                startActivity(Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS"))
            } catch (_: Exception) {
                Toast.makeText(this, "Data pairing Xbubble tersimpan", Toast.LENGTH_SHORT).show()
            }
        }

        allApps = loadLaunchableApps()
        tvAppCount.text = "${allApps.size} Aplikasi"

        adapter = AppAdapter(allApps) { app ->
            openAppWindow(app)
        }
        rvApps.layoutManager = LinearLayoutManager(this)
        rvApps.adapter = adapter

        etSearchApp.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim()?.lowercase().orEmpty()
                val filtered = if (query.isEmpty()) {
                    allApps
                } else {
                    allApps.filter {
                        it.appName.lowercase().contains(query) ||
                            it.packageName.lowercase().contains(query)
                    }
                }
                adapter.updateList(filtered)
                tvAppCount.text = "${filtered.size} Aplikasi"
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun updateConnectionUi() {
        if (isPairedSession) {
            tvStatusBadge.text = "PAIRING TERSIMPAN"
            tvStatusDetail.text =
                "Sesi tercatat di Xbubble • Mode window mengikuti dukungan ROM/sistem perangkat"
        } else {
            tvStatusBadge.text = "STANDBY MODE"
            tvStatusDetail.text =
                "Belum terhubung ke sesi pairing • Daftar aplikasi tetap bisa dibuka"
        }
    }

    private fun showAboutDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_about_xbubble, null)
        val tvAppName: TextView = dialogView.findViewById(R.id.tvAboutAppName)
        val tvVersion: TextView = dialogView.findViewById(R.id.tvAboutVersion)
        val tvDeveloper: TextView = dialogView.findViewById(R.id.tvAboutDeveloper)
        val tvDesc: TextView = dialogView.findViewById(R.id.tvAboutDescription)
        val tvDisclaimer: TextView = dialogView.findViewById(R.id.tvAboutDisclaimer)
        val btnReportBug: Button = dialogView.findViewById(R.id.btnReportBug)
        val btnJoinChannel: Button = dialogView.findViewById(R.id.btnJoinChannel)

        val versionName = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L)).versionName
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0).versionName
            }
        } catch (_: Exception) {
            "1.0.0"
        } ?: "1.0.0"

        tvAppName.text = "Xbubble"
        tvVersion.text = "Versi Aplikasi: $versionName"
        tvDeveloper.text = "Developer App: PiiZx"
        tvDesc.text = WORKFLOW_EXPLANATION
        tvDisclaimer.text = FORMAL_DISCLAIMER

        btnReportBug.setOnClickListener {
            openExternalUrl(WHATSAPP_BUG_URL)
        }

        btnJoinChannel.setOnClickListener {
            openExternalUrl(WHATSAPP_CHANNEL_URL)
        }

        AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun openExternalUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka tautan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadLaunchableApps(): List<AppItem> {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        return resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == packageName) return@mapNotNull null
                val name = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                val icon = info.loadIcon(pm)
                AppItem(appName = name, packageName = pkg, icon = icon)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }

    private fun openAppWindow(app: AppItem) {
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (launchIntent == null) {
            Toast.makeText(this, "Tidak bisa membuka ${app.appName}", Toast.LENGTH_SHORT).show()
            return
        }

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val options = ActivityOptions.makeBasic()
                options.setLaunchBounds(Rect(70, 180, 980, 1520))
                startActivity(launchIntent, options.toBundle())
            } else {
                startActivity(launchIntent)
            }
        } catch (_: Exception) {
            startActivity(launchIntent)
        }
    }
}
