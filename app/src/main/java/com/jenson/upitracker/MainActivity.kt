package com.jenson.upitracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.tabs.TabLayoutMediator
import com.jenson.upitracker.databinding.ActivityMainBinding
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
            tab.text = if (position == 0) {
                getString(R.string.tab_received)
            } else {
                getString(R.string.tab_sent)
            }
        }.attach()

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

    private fun checkPermissions() {
        val required = arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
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
}
