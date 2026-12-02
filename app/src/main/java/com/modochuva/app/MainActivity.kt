package com.modochuva.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.modochuva.app.data.DatabaseHelper
import com.modochuva.app.databinding.ActivityMainBinding
import com.modochuva.app.service.RainOverlayService
import java.text.NumberFormat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var db: DatabaseHelper
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = DatabaseHelper(this)
        requestNotificationPermissionIfNeeded()
        setupListeners()
        refreshDashboard()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionStatus()
    }

    private fun setupListeners() {
        binding.btnOverlayPermission.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        binding.btnStartBubble.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(
                    this,
                    "Ative primeiro a permissão 'Sobrepor Apps'.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            val intent = Intent(this, RainOverlayService::class.java)
            ContextCompat.startForegroundService(this, intent)
            Toast.makeText(
                this,
                "Bolinha ativada! Agora pode abrir o Waze.",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.btnStopBubble.setOnClickListener {
            val intent = Intent(this, RainOverlayService::class.java).apply {
                action = RainOverlayService.ACTION_STOP_SERVICE
            }
            startService(intent)
        }

        binding.btnAddIncome.setOnClickListener { saveFinance("INCOME") }
        binding.btnAddExpense.setOnClickListener { saveFinance("EXPENSE") }

        binding.btnSaveOil.setOnClickListener {
            val kmNow = binding.etOilKmNow.text.toString().toIntOrNull()
            val kmNext = binding.etOilKmNext.text.toString().toIntOrNull()
            val note = binding.etOilNote.text.toString().trim().ifEmpty { "Troca padrão" }
            if (kmNow == null || kmNext == null) {
                Toast.makeText(this, "Informe a km atual e a próxima.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            db.addOilChange(kmNow, kmNext, note)
            binding.etOilKmNow.text.clear()
            binding.etOilKmNext.text.clear()
            binding.etOilNote.text.clear()
            refreshDashboard()
        }
    }

    private fun saveFinance(type: String) {
        val desc = binding.etFinanceDesc.text.toString().trim()
        val amount = binding.etFinanceAmount.text.toString().replace(",", ".").toDoubleOrNull()
        if (desc.isEmpty() || amount == null || amount <= 0.0) {
            Toast.makeText(this, "Preencha descrição e valor válido.", Toast.LENGTH_SHORT).show()
            return
        }
        db.addFinance(type, desc, amount)
        binding.etFinanceDesc.text.clear()
        binding.etFinanceAmount.text.clear()
        refreshDashboard()
    }

    private fun refreshDashboard() {
        val (income, expense, net) = db.getWeeklySummary()
        binding.tvWeeklySummary.text =
            "Ganhos: ${currencyFormat.format(income)} | Gastos: ${currencyFormat.format(expense)}\nLíquido: ${currencyFormat.format(net)}"

        val finances = db.getRecentFinances()
        binding.tvRecentFinances.text = if (finances.isEmpty()) {
            "Nenhum lançamento ainda."
        } else {
            finances.joinToString("\n") { entry ->
                val sign = if (entry.type == "INCOME") "+" else "-"
                "${DatabaseHelper.formatDate(entry.createdAt)} • $sign ${currencyFormat.format(entry.amount)} (${entry.description})"
            }
        }

        val oils = db.getRecentOilChanges()
        binding.tvOilHistory.text = if (oils.isEmpty()) {
            "Nenhuma troca registrada."
        } else {
            oils.joinToString("\n") { oil ->
                val diff = oil.kmNext - oil.kmCurrent
                "${DatabaseHelper.formatDate(oil.createdAt)} • ${oil.kmCurrent} km → Próx: ${oil.kmNext} km (falta $diff km) • ${oil.note}"
            }
        }
    }

    private fun updatePermissionStatus() {
        val overlayOk = Settings.canDrawOverlays(this)
        binding.tvPermissionsStatus.text =
            "Sobrepor apps: ${if (overlayOk) "OK" else "Pendente"} | Destravar: Central de Controle ou Notificação"
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    200
                )
            }
        }
    }
}
