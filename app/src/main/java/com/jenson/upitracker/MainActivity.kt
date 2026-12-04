package com.jenson.upitracker

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.tabs.TabLayoutMediator
import com.jenson.upitracker.databinding.ActivityMainBinding
import com.jenson.upitracker.service.UpiMonitorService
import com.jenson.upitracker.sms.SmsReader
import com.jenson.upitracker.ui.ReportPagerAdapter
import com.jenson.upitracker.ui.SyncSignal
import com.jenson.upitracker.util.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val syncSignal: SyncSignal by viewModels()

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            if (results.values.all { it }) {
                onPermissionsGranted()
            } else {
                Toast.makeText(
                    this,
                    getString(R.string.permission_required_message),
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        binding.viewPager.adapter = ReportPagerAdapter(this)
        binding.viewPager.offscreenPageLimit = 1
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> getString(R.string.tab_received)
                1 -> getString(R.string.tab_sent)
                else -> getString(R.string.tab_balance)
            }
        }.attach()

        setupMonitoringSwitches()
        checkPermissions()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_sync) {
            syncSms(showToast = true)
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    // ---- SMS / read permissions --------------------------------------------------

    private fun checkPermissions() {
        val required = mutableListOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            required.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = required.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            onPermissionsGranted()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun onPermissionsGranted() {
        if (!Prefs.isInitialScanDone(this)) {
            syncSms(showToast = false)
        }
    }

    private fun syncSms(showToast: Boolean) {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            val count = withContext(Dispatchers.IO) {
                SmsReader.scanInbox(applicationContext)
            }
            Prefs.setInitialScanDone(this@MainActivity, true)
            binding.progressBar.visibility = View.GONE
            if (showToast) {
                Toast.makeText(
                    this@MainActivity,
                    getString(R.string.sync_complete_message, count),
                    Toast.LENGTH_SHORT
                ).show()
            }
            syncSignal.notifySynced()
        }
    }

    // ---- Background monitoring + voice toggles -----------------------------------

    private fun setupMonitoringSwitches() {
        val monitoringOn = Prefs.isMonitoringEnabled(this)
        binding.switchMonitoring.isChecked = monitoringOn
        updateMonitoringStatusText(monitoringOn)

        val voiceOn = Prefs.isVoiceEnabled(this)
        binding.switchVoice.isChecked = voiceOn
        updateVoiceStatusText(voiceOn)

        binding.switchMonitoring.setOnCheckedChangeListener { _, checked ->
            Prefs.setMonitoringEnabled(this, checked)
            updateMonitoringStatusText(checked)
            if (checked) {
                UpiMonitorService.start(applicationContext)
                maybeRequestIgnoreBatteryOptimizations()
            } else {
                UpiMonitorService.stop(applicationContext)
            }
        }

        binding.switchVoice.setOnCheckedChangeListener { _, checked ->
            Prefs.setVoiceEnabled(this, checked)
            updateVoiceStatusText(checked)
        }
    }

    private fun updateMonitoringStatusText(on: Boolean) {
        binding.textMonitoringStatus.text = getString(
            if (on) R.string.monitoring_on_desc else R.string.monitoring_off_desc
        )
    }

    private fun updateVoiceStatusText(on: Boolean) {
        binding.textVoiceStatus.text = getString(
            if (on) R.string.voice_on_desc else R.string.voice_off_desc
        )
    }

    /**
     * Asks the user to exempt this app from battery optimizations, so OEM
     * battery-savers (and Doze) are far less likely to kill the monitoring
     * service while the shop owner is out and about with the phone.
     */
    private fun maybeRequestIgnoreBatteryOptimizations() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        if (powerManager.isIgnoringBatteryOptimizations(packageName)) return

        AlertDialog.Builder(this)
            .setTitle(R.string.battery_optimization_title)
            .setMessage(R.string.battery_optimization_message)
            .setPositiveButton(R.string.battery_optimization_allow) { _, _ ->
                try {
                    startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:$packageName")
                        )
                    )
                } catch (_: Exception) {
                    // Some OEM ROMs don't implement this action; nothing more we can do here.
                }
            }
            .setNegativeButton(R.string.battery_optimization_later, null)
            .show()
    }
}
